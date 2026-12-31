package com.nan.driveautobackup

import com.nan.driveautobackup.worker.*
import com.nan.driveautobackup.data.remote.*
import com.nan.driveautobackup.data.local.*
import com.nan.driveautobackup.data.repository.SettingsRepository.BackupSettings
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.async
import kotlinx.coroutines.yield
import okhttp3.OkHttpClient
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.*
import org.junit.Test
import java.io.*

class BackupTest {
    @Test fun reusedPathsNeverOverwritePreviousBackup() {
        val old = Proof("p","s","folder","id","photo.jpg",42,"abc",10)
        assertTrue(old.canUpdate(9, 45))
        assertFalse(old.copy(deletedAt=12).canUpdate(9, 45))
        assertFalse(old.copy(missingSince=12).canUpdate(9, 45))
        assertFalse(old.canUpdate(11, 45))
        assertFalse(old.canUpdate(9, 0))
    }

    @Test fun scanTotalsIncludeExistingFilesAndExcludeLocalDeletions() {
        val totals = SourceTotals()
        listOf(440216L, 350000L, 340000L, 320000L, 310000L, 317941L).forEach { totals.record(it) }
        assertEquals(2078157L, totals.bytes)
        totals.record(12L * 1024 * 1024)
        totals.record(440216L, removed = true)
        totals.record(-1L)
        assertEquals(7, totals.count)
        assertEquals(14661069L, totals.bytes)
        totals.record(0L)
        assertEquals(8, totals.count)
    }

    @Test fun quotaRespectsLimitsAndMissingCapacity() {
        val unlimited = DriveService.StorageQuota(0, 100)
        assertNull(unlimited.remaining)
        assertEquals(0f, unlimited.fraction, 0f)
        val over = DriveService.StorageQuota(80,100)
        assertEquals(0L, over.remaining)
        assertEquals(1f, over.fraction, 0f)
        assertEquals(20L, DriveService.StorageQuota(100,80).remaining)
    }

    @Test fun quotaRequestsCoalesceAndExpirePerAccount() = runBlocking {
        var time = 0L
        val cache = QuotaCache { time }
        var calls = 0L
        suspend fun read(user: String) = cache.get(user) {
            yield()
            DriveService.StorageQuota(100, ++calls)
        }
        val first = async { read("a") }
        val second = async { read("a") }
        assertEquals(first.await(), second.await())
        assertEquals(1L, calls)
        time = 300_000_000_000L
        assertEquals(2L, read("a").usage)
        assertEquals(3L, read("b").usage)
    }

    @Test fun checkingDriveDoesNotReportAPause() {
        val strings = com.nan.driveautobackup.ui.theme.AppStrings
        val saved = strings.language
        try {
            strings.language = "id"
            assertTrue(strings.notifCheckingDrive.startsWith("Memeriksa"))
            strings.language = "en"
            assertTrue(strings.notifCheckingDrive.startsWith("Checking"))
        } finally {
            strings.language = saved
        }
    }

    @Test fun stalledDnsReturnsWithoutWaitingForAndroid() {
        val gate = java.util.concurrent.CountDownLatch(1)
        val dns = DriveDns(object : okhttp3.Dns {
            override fun lookup(hostname: String): List<java.net.InetAddress> {
                gate.await(5, java.util.concurrent.TimeUnit.SECONDS)
                return emptyList()
            }
        }, 100)
        try {
            val error = runCatching { dns.lookup("example.invalid") }.exceptionOrNull()
            assertTrue(error is java.net.UnknownHostException)
            assertTrue(error?.cause is java.util.concurrent.TimeoutException)
        } finally {
            gate.countDown()
        }
    }

    @Test fun dnsUsesSystemAnswersAndPreservesFailures() {
        val address = java.net.InetAddress.getByAddress(byteArrayOf(127,0,0,1))
        val expected = java.net.UnknownHostException("unavailable")
        val dns = DriveDns(object : okhttp3.Dns {
            override fun lookup(hostname: String): List<java.net.InetAddress> {
                if (hostname == "missing.invalid") throw expected
                return listOf(address)
            }
        })
        assertEquals(listOf(address), dns.lookup("example.invalid"))
        assertSame(expected, runCatching { dns.lookup("missing.invalid") }.exceptionOrNull())
    }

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

    private class TestCache : FolderCacheDao {
        val values = mutableMapOf<String,FolderCache>()
        override suspend fun getByPath(path: String) = values[path]
        override suspend fun insert(cache: FolderCache) { values[cache.folderPath] = cache }
        override suspend fun deleteByPath(path: String) { values.remove(path) }
        override suspend fun deleteAll() { values.clear() }
    }

    private class TestSync : SyncDao {
        val tickets = mutableMapOf<String,Pending>()
        override suspend fun proof(path: String): Proof? = null
        override suspend fun byId(id: String): Proof? = null
        override suspend fun save(proof: Proof) = Unit
        override suspend fun pending(path: String) = tickets[path]
        override suspend fun save(pending: Pending) { tickets[pending.path] = pending }
        override suspend fun done(path: String) { tickets.remove(path) }
        override suspend fun trackedPaths(source: String): List<String> = emptyList()
        override suspend fun markMissing(source: String, paths: List<String>, now: Long) = Unit
        override suspend fun clearProofs() = Unit
        override suspend fun clearPending() { tickets.clear() }
    }

    @Test fun recheckByIdAfterLostFolderResponse() = testApi { s, api ->
        val tickets = TestSync()
        val tree = DriveTree(api, TestCache(), tickets)
        s.enqueue(MockResponse().setBody("""{"ids":["reserved"]}"""))
        s.enqueue(MockResponse().setResponseCode(503))
        assertTrue(runCatching { tree.child("p","Camera",emptyList()) }.isFailure)
        assertEquals("reserved",tickets.tickets.values.single().target)
        s.enqueue(MockResponse().setBody("""{"id":"reserved","parents":["p"],"mimeType":"application/vnd.google-apps.folder","name":"Camera"}"""))
        assertEquals("reserved",tree.child("p","Camera",emptyList()).id)
        assertTrue(tickets.tickets.isEmpty())
        assertEquals(3,s.requestCount)
        assertEquals("GET",s.takeRequest().method)
        assertEquals("POST",s.takeRequest().method)
        assertEquals("GET",s.takeRequest().method)
    }

    @Test fun folderTagSurvivesNewSibling() = testApi { s, api ->
        val tree = DriveTree(api,TestCache(),TestSync())
        val old = Remote("id","Camera","root",true,-1,null,null,identity("uri"),"1")
        assertEquals("id",tree.source("root",listOf(old),"uri","Camera (DCIM)").id)
        assertEquals(0,s.requestCount)
    }

    @Test fun ambiguousFolderFailsClosed() = testApi { s, api ->
        val tree = DriveTree(api,TestCache(),TestSync())
        val first = Remote("a","Photos","root",true,-1,null,null,null,"1")
        assertTrue(runCatching { tree.child("root","Photos",listOf(first,first.copy(id="b"))) }
            .exceptionOrNull() is UnsafeTarget)
        assertEquals(0,s.requestCount)
    }

    @Test fun folderRetentionIsIndependent() {
        val global = Retention(0,0,false)
        val custom = BackupFolder("test","test",useGlobalSettings=false,autoDeleteAge=DAY,
            deleteSince=2,includeOlder=false)
        assertFalse(custom.retention(global).due(1,3*DAY))
        assertTrue(custom.copy(includeOlder=true).retention(global).due(1,3*DAY))
        assertFalse(custom.copy(useGlobalSettings=true).retention(global).due(1,3*DAY))
    }

    @Test fun cancelBeforeSendingData() = testApi { s, api ->
        val error = runCatching {
            api.transfer(s.url("/t").toString(),3,false,{"abc".byteInputStream()}) {
                throw kotlinx.coroutines.CancellationException()
            }
        }.exceptionOrNull()
        assertTrue(error is kotlinx.coroutines.CancellationException)
        assertEquals(0,s.requestCount)
    }

    @Test fun rejectForeignSessionHost() = testApi { s, api ->
        val failure = runCatching {
            api.transfer("https://example.invalid/ticket",3,true,{error("read")}) {}
        }.exceptionOrNull()
        assertTrue(failure is IllegalArgumentException)
        assertEquals(0,s.requestCount)
    }

    @Test fun zeroLengthFile() = testApi { s, api ->
        s.enqueue(done())
        assertEquals("f",api.transfer(s.url("/t").toString(),0,false,{error("read")}) {}.id)
        assertEquals(0L,s.takeRequest().bodySize)
    }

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

    @Test fun unalignedResumeAcrossBlocksPreservesBytesAndChunkSize() = testApi { s, api ->
        val data = ByteArray(2 * CHUNK + 123) { (it % 251).toByte() }
        val hashes = mutableListOf<ByteArray>()
        digest(data.inputStream(), hashes) {}
        s.enqueue(ack(42))
        s.enqueue(ack(42 + CHUNK))
        s.enqueue(ack(42 + 2 * CHUNK))
        s.enqueue(done())
        var opens = 0
        api.transfer(s.url("/t").toString(), data.size.toLong(), true, {
            opens++
            data.inputStream()
        }, hashes, "video/mp4") {}
        assertEquals(1, opens)
        assertEquals(4, s.requestCount)
        assertEquals(0L, s.takeRequest().bodySize)
        for (start in listOf(43, 43 + CHUNK, 43 + 2 * CHUNK)) {
            val end = minOf(data.size, start + CHUNK)
            val request = s.takeRequest()
            assertEquals("bytes $start-${end-1}/${data.size}", request.getHeader("Content-Range"))
            assertEquals("video/mp4", request.getHeader("Content-Type"))
            assertArrayEquals(data.copyOfRange(start, end), request.body.readByteArray())
        }
    }

    @Test fun partialAckAndChangedFollowingBlockCannotMixVersions() = testApi { s, api ->
        val data = ByteArray(CHUNK + 50)
        val hashes = mutableListOf<ByteArray>()
        digest(data.inputStream(), hashes) {}
        data[CHUNK] = 7
        s.enqueue(ack(5))
        s.enqueue(done())
        val failure = runCatching {
            api.transfer(s.url("/t").toString(), data.size.toLong(), false, { data.inputStream() }, hashes) {}
        }.exceptionOrNull()
        assertTrue(failure is UnsafeTarget)
        assertEquals(1, s.requestCount)
    }

    @Test fun refreshExpiredAccessTokenOnlyOnce() {
        MockWebServer().use { server ->
            server.start()
            val refreshes = mutableListOf<Boolean>()
            val api = DriveApi(OkHttpClient(), { refreshes.add(it); if (it) "new" else "old" },
                server.url("/").toString().trimEnd('/'))
            server.enqueue(MockResponse().setResponseCode(401))
            server.enqueue(done())
            assertEquals("f", api.get("f")?.id)
            assertEquals(listOf(false,true), refreshes)
            assertEquals("Bearer old",server.takeRequest().getHeader("Authorization"))
            assertEquals("Bearer new",server.takeRequest().getHeader("Authorization"))
        }
    }

    @Test fun quotaAndRateLimitAreDifferent() = testApi { s, api ->
        for (reason in listOf("storageQuotaExceeded", "userRateLimitExceeded")) {
            s.enqueue(MockResponse().setResponseCode(403).setBody(
                """{"error":{"errors":[{"reason":"$reason"}]}}"""))
            val error = runCatching { api.get("f") }.exceptionOrNull() as DriveError
            assertEquals(reason == "userRateLimitExceeded", error.transient)
        }
    }

    @Test fun twelveMiBUpdateRecoversAfterLostResponseOnSameSession() = testApi { s, api ->
        val content = ByteArray(6 * CHUNK) { (it % 199).toByte() }
        val hashes = mutableListOf<ByteArray>()
        digest(content.inputStream(), hashes) {}
        val file = Remote("f", "a", "p", false, 2, null, null, null, "v1", "tag")
        val location = s.url("/ticket").toString()
        s.enqueue(MockResponse().addHeader("Location", location))
        s.enqueue(ack(CHUNK - 1))
        s.enqueue(MockResponse().setResponseCode(503))
        val ticket = api.start("f",file,"a","p","video/mp4",content.size.toLong())
        val failure = runCatching {
            api.transfer(ticket,content.size.toLong(),false,{ content.inputStream() },hashes) {}
        }.exceptionOrNull()
        assertEquals(503,(failure as DriveError).code)
        val patch = s.takeRequest()
        assertEquals("PATCH",patch.method)
        assertEquals("tag",patch.getHeader("If-Match"))
        assertArrayEquals(content.copyOfRange(0,CHUNK), s.takeRequest().body.readByteArray())
        assertArrayEquals(content.copyOfRange(CHUNK,2*CHUNK), s.takeRequest().body.readByteArray())
        // The second block made it to Drive before the server returned an error.
        for (i in 2..5) s.enqueue(ack(i*CHUNK-1))
        s.enqueue(done())
        val result = api.transfer(ticket,content.size.toLong(),true,{ content.inputStream() },hashes) {}
        assertEquals("f",result.id)
        assertEquals(8,s.requestCount)
        assertEquals(0L,s.takeRequest().bodySize)
        for (i in 2..5) {
            val request = s.takeRequest()
            assertEquals("/ticket",request.path)
            assertArrayEquals(content.copyOfRange(i*CHUNK,(i+1)*CHUNK),request.body.readByteArray())
        }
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
