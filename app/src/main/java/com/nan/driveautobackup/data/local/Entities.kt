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
    val autoDeleteAge: Long? = null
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
    val errorMessage: String? = null
)

enum class UploadStatus {
    UPLOADING, SUCCESS, FAILED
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

/**
 * Stores resumable upload session URI for interrupted uploads.
 * When an upload is interrupted (network error), the session URI is saved here.
 * On next backup run, BackupWorker checks this table first to resume from progress.
 * 
 * Session URIs expire after 1 week (Google's limit).
 * Each entry is ~200 bytes — negligible storage impact.
 */
@Entity(tableName = "resume_sessions")
data class ResumeSession(
    @PrimaryKey val filePath: String,      // Unique key = full file path
    val sessionUri: String,                // Google's resumable session URL
    val fileName: String,
    val mimeType: String,
    val fileSize: Long,
    val parentFolderId: String?,
    val bytesUploaded: Long = 0,           // Last known uploaded bytes
    val createdAt: Long = System.currentTimeMillis()
)
