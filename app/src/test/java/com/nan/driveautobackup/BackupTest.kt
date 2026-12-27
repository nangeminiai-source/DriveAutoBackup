package com.nan.driveautobackup

import com.nan.driveautobackup.worker.*
import com.nan.driveautobackup.data.remote.*
import com.nan.driveautobackup.data.repository.SettingsRepository.BackupSettings
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.*
import org.junit.Test
import java.io.*

class BackupTest {
    @Test fun decisions() {
        assertEquals(Action.CREATE, decide(false, false, false))
        assertEquals(Action.CONFLICT, decide(true, false, false))
        assertEquals(Action.UNCHANGED, decide(true, true, false))
        assertEquals(Action.UPDATE, decide(true, false, true))
    }

    @Test fun fullVerificationRequired() = runBlocking {
        val hash = digest("abc".byteInputStream()) {}
        assertTrue(hash.matches(3,hash.sha,hash.md5))
        assertFalse(hash.matches(3,hash.sha,null))
        assertFalse(hash.matches(3,null,hash.md5))
        assertFalse(hash.matches(4,hash.sha,hash.md5))
        val other = digest("abd".byteInputStream()) {}
        assertFalse(hash.matches(3,other.sha,other.md5))
    }

    @Test fun deletionBoundaries() {
        assertFalse(Retention(0,1,true).due(1,91*DAY))
        assertFalse(Retention(1,1,true).due(1,91*DAY))
        assertFalse(Retention(DAY,0,true).due(1,91*DAY))
        assertFalse(Retention(DAY,3,false).due(2,91*DAY))
        assertTrue(Retention(DAY,3,true).due(2,91*DAY))
        assertFalse(Retention(DAY,1,false).due(2,DAY+1))
        assertTrue(Retention(DAY,1,false).due(2,DAY+2))
        assertTrue(Retention(365*DAY,1,false).due(2,366*DAY))
        assertFalse(Retention(366*DAY,1,true).due(2,367*DAY))
    }

    @Test fun nestedSources() {
        assertTrue(pathsOverlap("primary:DCIM", "primary:DCIM/Camera"))
        assertTrue(pathsOverlap("home:", "primary:Documents/Work"))
        assertFalse(pathsOverlap("primary:DCIM", "primary:DCIM2"))
        assertFalse(pathsOverlap("sd:DCIM", "primary:DCIM"))
    }

    @Test fun filterBoundaries() {
        val f = BackupSettings(true,true,true,false,false,1,100)
        assertTrue(f.allows("Photo.JPG",1))
        assertTrue(f.allows("test.pdf",100))
        assertFalse(f.allows("test.pdf",101))
        assertFalse(f.allows(".private.jpg",50))
        assertFalse(f.allows("audio.mp3",20))
        assertFalse(f.allows("audio.opus",20))
        assertTrue(f.copy(filterOthers=true).allows("audio.opus",20))
    }

    private fun testApi(block: suspend (MockWebServer, DriveApi) -> Unit) {
        MockWebServer().use { server ->
            server.start()
            val client = OkHttpClient.Builder().followRedirects(false).retryOnConnectionFailure(false).build()
            runBlocking { block(server, DriveApi(client, {"fake"}, server.url("/").toString().trimEnd('/'))) }
        }
    }

    private fun done() = MockResponse().setBody("""{"id":"f","name":"a"}""")
    private fun ack(n: Int) = MockResponse().setResponseCode(308).addHeader("Range", "bytes=0-$n")

    @Test fun realPatchAndCreate() = testApi { server, api ->
        val url = server.url("/ticket").toString()
        server.enqueue(MockResponse().addHeader("Location",url))
        server.enqueue(MockResponse().addHeader("Location",url))
        val remote = Remote("f","a","p",false,3,null,null,null,"12")
        assertEquals(url,api.start("f",remote,"a","p","video/mp4",12L*1024*1024))
        val patch = server.takeRequest()
        assertEquals("PATCH",patch.method)
        assertTrue(patch.path!!.startsWith("/upload/drive/v3/files/f?"))
        api.start("generated",null,"a","p","video/mp4",1)
        val create = server.takeRequest()
        assertEquals("POST",create.method)
        assertTrue(create.body.readUtf8().contains("generated"))
    }

    @Test fun resumeWhenSkipFails() = testApi { s, api ->
        s.enqueue(ack(4))
        s.enqueue(done())
        api.transfer(s.url("/t").toString(),10,true,{
            object : ByteArrayInputStream("abcdefghij".toByteArray()) {
                override fun skip(n: Long) = 0L
            }
        }) {}
        assertEquals("bytes */10",s.takeRequest().getHeader("Content-Range"))
        val request = s.takeRequest()
        assertEquals("bytes 5-9/10",request.getHeader("Content-Range"))
        assertEquals("fghij",request.body.readUtf8())
    }

    @Test fun partialAckReopensStream() = testApi { s, api ->
        s.enqueue(ack(2))
        s.enqueue(done())
        api.transfer(s.url("/t").toString(),10,false,{"abcdefghij".byteInputStream()}) {}
        assertEquals("abcdefghij",s.takeRequest().body.readUtf8())
        assertEquals("defghij",s.takeRequest().body.readUtf8())
    }

    @Test fun chunkBoundary() = testApi { s, api ->
        val bytes = ByteArray(CHUNK+1) { it.toByte() }
        s.enqueue(ack(CHUNK-1))
        s.enqueue(done())
        api.transfer(s.url("/t").toString(),bytes.size.toLong(),false,{bytes.inputStream()}) {}
        assertEquals(CHUNK.toLong(),s.takeRequest().bodySize)
        assertEquals(1L,s.takeRequest().bodySize)
    }

    @Test fun completedSessionNeverReplays() = testApi { s, api ->
        s.enqueue(done())
        assertEquals("f",api.transfer(s.url("/t").toString(),10,true,{error("replay")}) {}.id)
        assertEquals(1,s.requestCount)
    }

    @Test fun badProbeIsNotExpiry() = testApi { s, api ->
        for (code in listOf(403,429,503)) {
            s.enqueue(MockResponse().setResponseCode(code))
            val error = runCatching { api.transfer(s.url("/t").toString(),10,true,{error("unexpected read")}) {} }.exceptionOrNull()
            assertEquals(code,(error as DriveError).code)
            assertEquals(code != 403, error.transient)
        }
    }

    @Test fun expired() = testApi { s, api ->
        s.enqueue(MockResponse().setResponseCode(404))
        val error = runCatching { api.transfer(s.url("/t").toString(),10,true,{error("unexpected")}) {} }.exceptionOrNull()
        assertTrue(error is DriveApi.Expired)
    }

    @Test fun rejectBadOffset() {
        for (range in listOf("abc","bytes=0-10","bytes=5-6","bytes=0--1"))
            assertTrue(runCatching { nextOffset(range,10) }.isFailure)
        assertEquals(0L,nextOffset(null,10))
    }

    @Test fun fileReplacedBeforeSend() = testApi { s, api ->
        val hashes = mutableListOf<ByteArray>()
        digest("abc".byteInputStream(), hashes) {}
        val failure = runCatching {
            api.transfer(s.url("/t").toString(), 3, false, { "xyz".byteInputStream() }, hashes) {}
        }.exceptionOrNull()
        assertTrue(failure is UnsafeTarget)
        assertEquals(0, s.requestCount)
    }

    @Test fun verifyUnalignedResume() = testApi { s, api ->
        val hashes = mutableListOf<ByteArray>()
        digest("abcdefghij".byteInputStream(), hashes) {}
        s.enqueue(ack(3))
        s.enqueue(done())
        api.transfer(s.url("/t").toString(),10,true,{"abcdefghij".byteInputStream()},hashes) {}
        s.takeRequest()
        assertEquals("efghij",s.takeRequest().body.readUtf8())
    }

    @Test fun earlyEof() = testApi { s, api ->
        val error = runCatching { api.transfer(s.url("/t").toString(),10,false,{"a".byteInputStream()}) {} }.exceptionOrNull()
        assertTrue(error is EOFException)
        assertEquals(0,s.requestCount)
    }

    @Test fun preserveDuplicateNamesAcrossPages() = testApi { s, api ->
        s.enqueue(MockResponse().setBody("""{"nextPageToken":"abc","files":[{"name":"a","id":"1"}]}"""))
        s.enqueue(MockResponse().setBody("""{"files":[{"name":"a","id":"2"}]}"""))
        assertEquals(listOf("1","2"),api.list("parent").map { it.id })
    }
}
