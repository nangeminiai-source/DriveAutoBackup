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
    val createdAt: Long = System.currentTimeMillis() // For stable ordering - newest first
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
