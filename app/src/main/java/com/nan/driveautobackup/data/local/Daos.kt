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
    
    // Prune logs older than the given timestamp (to prevent unbounded DB growth)
    @Query("DELETE FROM upload_logs WHERE timestamp < :cutoffTimestamp")
    suspend fun pruneOldLogs(cutoffTimestamp: Long)
    
    // --- Aggregate queries (for Dashboard stats without loading all logs into memory) ---
    
    @Query("SELECT COUNT(*) FROM upload_logs WHERE status = 'SUCCESS'")
    fun getSuccessCount(): Flow<Int>
    
    @Query("SELECT COALESCE(SUM(fileSize), 0) FROM upload_logs WHERE status = 'SUCCESS'")
    fun getSuccessTotalSize(): Flow<Long>
    
    @Query("SELECT * FROM upload_logs ORDER BY timestamp DESC LIMIT :limit")
    fun getRecentLogs(limit: Int): Flow<List<UploadLog>>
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

/**
 * DAO for resumable upload sessions.
 * Manages session URIs for interrupted large file uploads.
 */
@Dao
interface ResumeSessionDao {
    // Find existing session for a file (to resume interrupted upload)
    @Query("SELECT * FROM resume_sessions WHERE filePath = :path LIMIT 1")
    suspend fun getByPath(path: String): ResumeSession?

    // Save or update session
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(session: ResumeSession)

    // Remove session (after successful upload or expired)
    @Query("DELETE FROM resume_sessions WHERE filePath = :path")
    suspend fun deleteByPath(path: String)

    // Clean up expired sessions (older than 7 days — Google's limit)
    @Query("DELETE FROM resume_sessions WHERE createdAt < :expiryTime")
    suspend fun deleteExpired(expiryTime: Long)

    // Clear all sessions (for logout cleanup)
    @Query("DELETE FROM resume_sessions")
    suspend fun deleteAll()
}
