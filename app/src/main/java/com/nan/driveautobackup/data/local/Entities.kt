package com.nan.driveautobackup.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.Date

@Entity(tableName = "backup_folders")
data class BackupFolder(
    @PrimaryKey val uriString: String, // Persisted URI permission string
    val name: String,
    val isEnabled: Boolean = true,
    val totalFiles: Int = 0,
    val totalSize: Long = 0,
    val lastScanTime: Long = 0,
    val createdAt: Long = System.currentTimeMillis(), // For stable ordering - newest first
    // Per-folder settings (null = use global from Settings page)
    val useGlobalSettings: Boolean = true,
    val filterImages: Boolean? = null,
    val filterVideos: Boolean? = null,
    val filterDocuments: Boolean? = null,
    val filterAudio: Boolean? = null,
    val filterOthers: Boolean? = null,
    val minFileSize: Long? = null,
    val maxFileSize: Long? = null,
    val autoDeleteAge: Long? = null,
    val deleteSince: Long? = null,
    val includeOlder: Boolean? = null
)

@Entity(
    tableName = "upload_logs",
    indices = [androidx.room.Index(value = ["filePath"], unique = false)]
)
data class UploadLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fileName: String,
    val filePath: String = "",          // Full path for unique identification
    val folderName: String = "",        // Folder name for organization
    val fileSize: Long,
    val lastModified: Long = 0,         // File's last modified time for change detection
    val status: UploadStatus,
    val timestamp: Long = System.currentTimeMillis(),
    val driveFileId: String? = null,
    val errorMessage: String? = null,
    val sourceUri: String? = null
)

enum class UploadStatus {
    UPLOADING, SUCCESS, FAILED, UNVERIFIED
}

/**
 * Local cache for folder Drive IDs.
 * Used to prevent duplicate folder creation during network errors or Drive sync delays.
 * 
 * Key: folderPath = "parentDriveId/folderName" (unique identifier)
 * Value: driveId = the Drive folder ID
 */
@Entity(tableName = "folder_cache")
data class FolderCache(
    @PrimaryKey val folderPath: String,  // Format: "parentId/folderName" or "root/folderName"
    val driveId: String,                  // Drive folder ID
    val createdAt: Long = System.currentTimeMillis()
)

// Durable state, independent of the rolling activity log.
@Entity(tableName = "proof", indices = [androidx.room.Index("driveId", unique = true)])
data class Proof(
    @PrimaryKey val path: String, val source: String, val parent: String,
    val driveId: String, val name: String, val bytes: Long, val sha256: String,
    val verifiedAt: Long, val deletedAt: Long? = null,
    val missingSince: Long? = null
)

// Persist the proposed Drive ID BEFORE create. A lost response can then be
// reconciled by ID instead of issuing another create under the same name.
@Entity(tableName = "pending")
data class Pending(
    @PrimaryKey val path: String, val target: String, val fingerprint: String,
    val session: String? = null, val created: Long = System.currentTimeMillis()
)

data class HistoryRow(
    @androidx.room.Embedded val log: UploadLog,
    val verified: Long?, val removed: Long?, val missing: Long?
)
