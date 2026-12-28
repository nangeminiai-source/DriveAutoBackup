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

    @Query("SELECT * FROM backup_folders WHERE uriString=:uri")
    suspend fun find(uri: String): BackupFolder?

    @Query("UPDATE backup_folders SET totalFiles=:count, totalSize=:size, lastScanTime=:now WHERE uriString=:uri")
    suspend fun stats(uri: String, count: Int, size: Long, now: Long)

    @Query("UPDATE backup_folders SET isEnabled=:enabled WHERE uriString=:uri")
    suspend fun enable(uri: String, enabled: Boolean)

    @Delete
    suspend fun deleteFolder(folder: BackupFolder)
    
    @Update
    suspend fun updateFolder(folder: BackupFolder)
    
    @Query("UPDATE backup_folders SET autoDeleteAge=0, deleteSince=NULL, includeOlder=0 WHERE useGlobalSettings=0")
    suspend fun disableDeletion()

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
    
    @Query("SELECT COUNT(*) FROM proof")
    fun getSuccessCount(): Flow<Int>
    
    @Query("SELECT COALESCE(SUM(bytes), 0) FROM proof")
    fun getSuccessTotalSize(): Flow<Long>
    
    @Query("SELECT * FROM upload_logs WHERE id=:id")
    suspend fun event(id: Long): UploadLog?

    @Query("SELECT MAX(verifiedAt) FROM proof")
    fun lastVerified(): Flow<Long?>

    @Query("""
        SELECT l.*, p.verifiedAt AS verified, p.deletedAt AS removed, p.missingSince AS missing
        FROM upload_logs AS l LEFT JOIN proof AS p
        ON p.path=l.filePath AND p.driveId=l.driveFileId AND p.verifiedAt=l.timestamp
        WHERE (:filter IS NULL OR l.status=:filter)
        ORDER BY l.timestamp DESC, l.id DESC LIMIT :limit OFFSET :offset
    """)
    fun page(filter: String?, limit: Int, offset: Int): Flow<List<HistoryRow>>

    @Query("DELETE FROM upload_logs WHERE id NOT IN (SELECT id FROM upload_logs ORDER BY id DESC LIMIT 2000)")
    suspend fun trim()

    @Query("SELECT * FROM upload_logs ORDER BY timestamp DESC,id DESC LIMIT :limit")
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

@Dao
interface SyncDao {
    @Query("SELECT * FROM proof WHERE path=:path")
    suspend fun proof(path: String): Proof?

    @Query("SELECT * FROM proof WHERE driveId=:id")
    suspend fun byId(id: String): Proof?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(proof: Proof)

    @Query("SELECT * FROM pending WHERE path=:path")
    suspend fun pending(path: String): Pending?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(pending: Pending)

    @Query("DELETE FROM pending WHERE path=:path")
    suspend fun done(path: String)

    @Query("SELECT path FROM proof WHERE source=:source AND deletedAt IS NULL AND missingSince IS NULL")
    suspend fun trackedPaths(source: String): List<String>

    @Query("UPDATE proof SET missingSince=:now WHERE source=:source AND path IN (:paths) AND deletedAt IS NULL AND missingSince IS NULL")
    suspend fun markMissing(source: String, paths: List<String>, now: Long)

    @Query("DELETE FROM proof")
    suspend fun clearProofs()

    @Query("DELETE FROM pending")
    suspend fun clearPending()
}
