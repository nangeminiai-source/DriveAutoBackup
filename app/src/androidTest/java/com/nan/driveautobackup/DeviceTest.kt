package com.nan.driveautobackup

import android.content.Context
import androidx.room.Room
import androidx.room.withTransaction
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.nan.driveautobackup.data.local.*
import com.nan.driveautobackup.di.DatabaseModule
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class DeviceTest {
    private val context get() = ApplicationProvider.getApplicationContext<Context>()

    @Test fun markMissingDoesNotLoseCloudEvidence() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        try {
            val dao = db.sync()
            val old = Proof("p","tree","parent","id","photo.jpg",2,"hash",4)
            dao.save(old)
            dao.save(old.copy(path="p2",driveId="id2"))
            dao.markMissing("other",listOf("p"),10)
            assertEquals(old,dao.proof("p"))
            dao.markMissing("tree",listOf("p"),12)
            assertEquals(listOf("p2"),dao.trackedPaths("tree"))
            assertEquals(old.copy(missingSince=12),dao.byId("id"))
            assertEquals(2,db.logDao().getSuccessCount().first())
        } finally {
            db.close()
        }
    }

    @Test fun largeScanKeepsHistoryBoundedDuringInsert() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        try {
            val logs = db.logDao()
            db.withTransaction {
                for (i in 1..2501) {
                    logs.insertLog(UploadLog(fileName="photo-$i", filePath="uri/$i", fileSize=42,
                        timestamp=i.toLong(), status=if (i % 2 == 0) UploadStatus.SUCCESS else UploadStatus.FAILED))
                }
            }
            assertEquals(2000, logs.getAllLogs().first().size)
            assertEquals(502L, logs.page(null,50,1950).first().last().log.id)
            val failures = logs.page("FAILED",51,0).first()
            assertEquals(51, failures.size)
            assertEquals(2501L, failures.first().log.id)
            assertEquals(2401L, failures.last().log.id)
        } finally {
            db.close()
        }
    }

    @Test fun launch() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { assertFalse(it.isFinishing) }
        }
    }

    @Test fun migrateWithoutTrustingLegacySuccessOrDeletion() {
        val name = "upgrade-test.db"
        context.deleteDatabase(name)
        context.openOrCreateDatabase(name, 0, null).use { db ->
            db.execSQL("CREATE TABLE IF NOT EXISTS `backup_folders` (`uriString` TEXT NOT NULL, `name` TEXT NOT NULL, `isEnabled` INTEGER NOT NULL, `totalFiles` INTEGER NOT NULL, `totalSize` INTEGER NOT NULL, `lastScanTime` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, `useGlobalSettings` INTEGER NOT NULL, `filterImages` INTEGER, `filterVideos` INTEGER, `filterDocuments` INTEGER, `filterAudio` INTEGER, `filterOthers` INTEGER, `minFileSize` INTEGER, `maxFileSize` INTEGER, `autoDeleteAge` INTEGER, PRIMARY KEY(`uriString`))")
            db.execSQL("CREATE TABLE IF NOT EXISTS `upload_logs` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `fileName` TEXT NOT NULL, `filePath` TEXT NOT NULL, `folderName` TEXT NOT NULL, `fileSize` INTEGER NOT NULL, `lastModified` INTEGER NOT NULL, `status` TEXT NOT NULL, `timestamp` INTEGER NOT NULL, `driveFileId` TEXT, `errorMessage` TEXT)")
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_upload_logs_filePath` ON `upload_logs` (`filePath`)")
            db.execSQL("CREATE TABLE IF NOT EXISTS `folder_cache` (`folderPath` TEXT NOT NULL, `driveId` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`folderPath`))")
            db.execSQL("CREATE TABLE IF NOT EXISTS `resume_sessions` (`filePath` TEXT NOT NULL, `sessionUri` TEXT NOT NULL, `fileName` TEXT NOT NULL, `mimeType` TEXT NOT NULL, `fileSize` INTEGER NOT NULL, `parentFolderId` TEXT, `bytesUploaded` INTEGER NOT NULL, `createdAt` INTEGER NOT NULL, PRIMARY KEY(`filePath`))")
            db.execSQL("INSERT INTO backup_folders VALUES ('tree','Camera',1,1,2,3,4,0,NULL,NULL,NULL,NULL,NULL,NULL,NULL,86400000)")
            db.execSQL("INSERT INTO upload_logs VALUES (1,'a','p','Camera',2,3,'SUCCESS',4,'id',NULL)")
            db.version = 6
        }
        val db = Room.databaseBuilder(context, AppDatabase::class.java, name)
            .addMigrations(DatabaseModule.MIGRATION_6_7, DatabaseModule.MIGRATION_7_8).build()
        try {
            runBlocking {
                assertEquals(0L,db.folderDao().find("tree")!!.autoDeleteAge)
                assertEquals(0,db.logDao().getSuccessCount().first())
                assertEquals(UploadStatus.UNVERIFIED,db.logDao().getAllLogs().first().single().status)
                val proof = Proof("p","tree","parent","id","a",2,"hash",4)
                db.sync().save(proof)
                db.logDao().insertLog(UploadLog(fileName = "a", filePath = "p", fileSize = 2,
                    status = UploadStatus.SUCCESS, timestamp = 4, driveFileId = "id"))
                assertEquals(4L,db.logDao().page("SUCCESS",50,0).first().single().verified)
                db.logDao().pruneOldLogs(Long.MAX_VALUE)
                assertEquals(proof,db.sync().proof("p"))
                db.folderDao().enable("tree",false)
                db.folderDao().stats("tree",5,7,9)
                assertFalse(db.folderDao().find("tree")!!.isEnabled)
            }
        } finally {
            db.close()
            context.deleteDatabase(name)
        }
    }
}
