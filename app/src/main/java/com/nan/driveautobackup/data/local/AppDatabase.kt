package com.nan.driveautobackup.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import java.util.Date

@Database(
    entities = [BackupFolder::class, UploadLog::class, FolderCache::class, Pending::class, Proof::class],
    version = 7,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun folderDao(): BackupFolderDao
    abstract fun logDao(): UploadLogDao
    abstract fun folderCacheDao(): FolderCacheDao
    abstract fun sync(): SyncDao
}
