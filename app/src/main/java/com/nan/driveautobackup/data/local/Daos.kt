package com.nan.driveautobackup.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BackupFolderDao {
    @Query("SELECT * FROM backup_folders ORDER BY createdAt DESC")
    fun getAllFolders(): Flow<List<BackupFolder>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFolder(folder: BackupFolder)

    @Delete
    suspend fun deleteFolder(folder: BackupFolder)
    
    @Update
    suspend fun updateFolder(folder: BackupFolder)
    
    @Query("DELETE FROM backup_folders")
    suspend fun deleteAllFolders()
}

@Dao
interface UploadLogDao {
    @Query("SELECT * FROM upload_logs ORDER BY timestamp DESC")
    fun getAllLogs(): Flow<List<UploadLog>>

    @Query("SELECT * FROM upload_logs WHERE status = :status ORDER BY timestamp DESC")
    fun getLogsByStatus(status: UploadStatus): Flow<List<UploadLog>>
    
    // For duplicate detection: find successful upload by file path
    @Query("SELECT * FROM upload_logs WHERE filePath = :path AND status = 'SUCCESS' ORDER BY timestamp DESC LIMIT 1")
    suspend fun getSuccessfulLogByPath(path: String): UploadLog?

    @Insert
    suspend fun insertLog(log: UploadLog)
    
    // Upsert: Update existing log or insert new (prevents duplicate entries)
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLog(log: UploadLog)
    
    // Delete log by file path (for cleanup)
    @Query("DELETE FROM upload_logs WHERE filePath = :path")
    suspend fun deleteLogByPath(path: String)
    
    @Query("DELETE FROM upload_logs")
    suspend fun deleteAllLogs()
}

/**
 * DAO for folder cache - stores Drive folder IDs locally.
 * Used to prevent duplicate folder creation.
 */
@Dao
interface FolderCacheDao {
    // Get cached folder ID by path
    @Query("SELECT * FROM folder_cache WHERE folderPath = :path LIMIT 1")
    suspend fun getByPath(path: String): FolderCache?
    
    // Save folder to cache
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(cache: FolderCache)
    
    // Remove folder from cache (e.g., if deleted from Drive)
    @Query("DELETE FROM folder_cache WHERE folderPath = :path")
    suspend fun deleteByPath(path: String)
    
    // Clear all cache (for debugging or reset)
    @Query("DELETE FROM folder_cache")
    suspend fun deleteAll()
}
