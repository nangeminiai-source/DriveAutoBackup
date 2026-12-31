package com.nan.driveautobackup

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.nan.driveautobackup.data.local.*
import com.nan.driveautobackup.data.remote.Remote
import com.nan.driveautobackup.worker.*
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import java.io.File

// Isolated, disposable file in the test app cache. No SAF grant, Google account or external file is used.
class LocalDeletionTest {
    private class Fixture(val db: AppDatabase, val temp: File, val hash: Digest) {
        val source = BackupFolder("test-source", "synthetic", createdAt = 1L)
        val local = LocalEntry(Uri.parse("content://com.android.externalstorage.documents/test"),
            temp.name, "text/plain", temp.length(), temp.lastModified())
        val original = Proof(local.path, source.uriString, "parent", "drive-id", temp.name,
            hash.bytes, hash.sha, local.modified + 1)
        val remote = Remote(original.driveId, temp.name, original.parent, false,
            hash.bytes, hash.sha, hash.md5, null, "1")
        var current: Remote? = remote
        var time = original.verifiedAt + DAY
        var rule = Retention(DAY, 1, false)
        var writable = true
        var onGuard: suspend () -> Unit = {}
        var checks = 0
        var remoteReads = 0
        val engine = LocalDeletion(db.sync(), { rule }, { checks++; onGuard() }, { writable },
            { temp.inputStream().use { digest(it) {} } },
            { id -> assertEquals(original.driveId,id); remoteReads++; current },
            { DocumentFile.fromFile(temp) }, { time })

        suspend fun apply(proof: Proof = original): Boolean =
            engine.applyIfDue(source, local, proof, hash)

        suspend fun retained() {
            assertTrue(temp.isFile)
            assertNull(db.sync().proof(local.path)!!.deletedAt)
        }

        suspend fun expectRejection() {
            assertTrue(runCatching { apply() }.exceptionOrNull() is UnsafeTarget)
            retained()
        }
    }

    private fun sample(test: suspend Fixture.() -> Unit) = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        val temp = File.createTempFile("synthetic-backup-", ".txt", context.cacheDir)
        try {
            temp.writeText("abc")
            val f = Fixture(db, temp, temp.inputStream().use { digest(it) {} })
            db.sync().save(f.original)
            test(f)
        } finally {
            db.close()
            if (temp.isFile) temp.delete()
        }
    }

    @Test fun onlyAtDeadlineAndOnlyOnce() = sample {
        time--
        assertFalse(apply())
        retained()
        assertEquals(0, remoteReads)
        time++
        assertTrue(apply())
        assertFalse(temp.exists())
        val proof = db.sync().proof(local.path)!!
        assertEquals(time, proof.deletedAt)
        assertEquals(original.driveId, proof.driveId)
        assertFalse(apply(proof))
        assertEquals(1, remoteReads)
    }

    @Test fun disabledAndOlderRecordsRequireOptIn() = sample {
        rule = Retention(0,0,false)
        assertFalse(apply())
        rule = Retention(DAY, original.verifiedAt + 1, false)
        assertFalse(apply())
        retained()
        assertEquals(0, remoteReads)
        rule = rule.copy(older = true)
        assertTrue(apply())
        assertFalse(temp.exists())
    }

    @Test fun localBytesChangedWithSameLength() = sample {
        temp.writeText("xyz")
        expectRejection()
        assertEquals(0, remoteReads)
    }

    @Test fun missingOrChangedCloudCopyIsProtected() = sample {
        for (candidate in listOf(null,remote.copy(md5=null),remote.copy(sha=null),
            remote.copy(size=4),remote.copy(sha="changed"),remote.copy(md5="changed"),
            remote.copy(parent="moved"),remote.copy(id="different"),remote.copy(name="new"))) {
            current = candidate
            expectRejection()
        }
    }

    @Test fun permissionRevokedBeforeOrDuringCheck() = sample {
        writable = false
        expectRejection()
        assertEquals(0, remoteReads)
        writable = true
        onGuard = { if (checks == 2) writable = false }
        expectRejection()
        assertEquals(2, checks)
    }

    @Test fun policyDisabledDuringLastCheck() = sample {
        onGuard = { if (checks == 2) rule = Retention(0,0,false) }
        assertFalse(apply())
        retained()
    }

    @Test fun proofReplacedDuringLastCheck() = sample {
        onGuard = { if (checks == 2) db.sync().save(original.copy(driveId="other")) }
        assertFalse(apply())
        retained()
    }

    @Test fun cancelledRunCannotDelete() = sample {
        onGuard = { throw kotlinx.coroutines.CancellationException() }
        assertTrue(runCatching { apply() }.exceptionOrNull() is kotlinx.coroutines.CancellationException)
        retained()
    }
}
