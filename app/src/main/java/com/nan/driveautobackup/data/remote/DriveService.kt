package com.nan.driveautobackup.data.remote

import android.content.Context
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.api.client.googleapis.extensions.android.gms.auth.GoogleAccountCredential
import com.google.api.client.http.FileContent
import com.google.api.client.http.InputStreamContent
import com.google.api.client.http.javanet.NetHttpTransport
import com.google.api.client.json.gson.GsonFactory
import com.google.api.services.drive.Drive
import com.google.api.services.drive.DriveScopes
import com.nan.driveautobackup.util.Constants
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.util.Collections
import javax.inject.Inject

class DriveService @Inject constructor(
    @ApplicationContext private val context: Context
) {

    private fun getDriveService(): Drive? {
        val account = GoogleSignIn.getLastSignedInAccount(context) ?: return null
        
        val credential = GoogleAccountCredential.usingOAuth2(
            context, Collections.singleton(DriveScopes.DRIVE_FILE)
        )
        credential.selectedAccount = account.account
        
        // Configure HTTP transport
        val httpTransport = NetHttpTransport.Builder().build()

        return Drive.Builder(
            httpTransport,
            GsonFactory.getDefaultInstance(),
            credential
        )
            .setApplicationName("DriveAutoBackup")
            // Set longer timeout for large files (5 minutes = 300,000 ms)
            .setHttpRequestInitializer { request ->
                credential.initialize(request)
                request.connectTimeout = 60 * 1000      // 60 seconds to connect
                request.readTimeout = 5 * 60 * 1000     // 5 minutes to read/upload
            }
            .build()
    }

    suspend fun createFolder(name: String, parentId: String? = null, appProperties: Map<String, String>? = null): String? = withContext(Dispatchers.IO) {
        val service = getDriveService() ?: return@withContext null
        
        val fileMetadata = com.google.api.services.drive.model.File()
        fileMetadata.name = name
        fileMetadata.mimeType = "application/vnd.google-apps.folder"
        fileMetadata.set("folderColorRgb", "#16a765") // Dark green - app brand color
        
        if (parentId != null) {
            fileMetadata.parents = listOf(parentId)
        }
        
        if (appProperties != null) {
            fileMetadata.appProperties = appProperties
        }

        try {
            val file = service.files().create(fileMetadata)
                .setFields("id")
                .execute()
            return@withContext file.id
        } catch (e: Exception) {
            e.printStackTrace()
            return@withContext null
        }
    }

    // Sealed class to distinguish between "folder not found" vs "network error"
    // This is CRITICAL to prevent duplicate folders!
    sealed class FolderSearchResult {
        data class Found(val folderId: String) : FolderSearchResult()
        object NotFound : FolderSearchResult()
        object Error : FolderSearchResult()  // Network error, auth error, etc.
    }

    suspend fun searchFolderSafe(name: String, parentId: String? = null): FolderSearchResult = withContext(Dispatchers.IO) {
        val service = getDriveService() ?: return@withContext FolderSearchResult.Error
        val query = if (parentId == null) {
            "mimeType = 'application/vnd.google-apps.folder' and name = '$name' and trashed = false"
        } else {
            "mimeType = 'application/vnd.google-apps.folder' and name = '$name' and '$parentId' in parents and trashed = false"
        }

        try {
            val result = service.files().list()
                .setQ(query)
                .setSpaces("drive")
                .setFields("files(id, name)")
                .execute()
            
            if (result.files.isNotEmpty()) {
                return@withContext FolderSearchResult.Found(result.files[0].id)
            }
            // Empty result = folder genuinely doesn't exist
            return@withContext FolderSearchResult.NotFound
        } catch (e: Exception) {
            e.printStackTrace()
            // Any exception = Error (network, auth, etc.) - DO NOT create folder!
            return@withContext FolderSearchResult.Error
        }
    }

    // Legacy function for backward compatibility (deprecated - will be removed)
    suspend fun searchFolder(name: String, parentId: String? = null): String? = withContext(Dispatchers.IO) {
        val service = getDriveService() ?: return@withContext null
        val query = if (parentId == null) {
            "mimeType = 'application/vnd.google-apps.folder' and name = '$name' and trashed = false"
        } else {
            "mimeType = 'application/vnd.google-apps.folder' and name = '$name' and '$parentId' in parents and trashed = false"
        }

        try {
            val result = service.files().list()
                .setQ(query)
                .setSpaces("drive")
                .setFields("files(id, name)")
                .execute()
            
            if (result.files.isNotEmpty()) {
                return@withContext result.files[0].id
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
        return@withContext null
    }
    
    // ============ ID-BASED FOLDER VERIFICATION ============
    // Verify folder exists by ID (not by name) — survives rename & move
    suspend fun verifyFolderById(folderId: String): FolderSearchResult = withContext(Dispatchers.IO) {
        val service = getDriveService() ?: return@withContext FolderSearchResult.Error
        
        try {
            val file = service.files().get(folderId)
                .setFields("id, trashed")
                .execute()
            
            if (file.getTrashed() == true) {
                return@withContext FolderSearchResult.NotFound
            }
            return@withContext FolderSearchResult.Found(file.id)
        } catch (e: com.google.api.client.googleapis.json.GoogleJsonResponseException) {
            // 404 = folder deleted permanently
            if (e.statusCode == 404) {
                return@withContext FolderSearchResult.NotFound
            }
            e.printStackTrace()
            return@withContext FolderSearchResult.Error
        } catch (e: Exception) {
            e.printStackTrace()
            return@withContext FolderSearchResult.Error
        }
    }
    
    // ============ APP PROPERTIES SEARCH ============
    // Search folder by hidden appProperties tag — works even after rename
    suspend fun searchFolderByAppProperty(key: String, value: String): FolderSearchResult = withContext(Dispatchers.IO) {
        val service = getDriveService() ?: return@withContext FolderSearchResult.Error
        
        val query = "mimeType = 'application/vnd.google-apps.folder' and appProperties has { key='$key' and value='$value' } and trashed = false"
        
        try {
            val result = service.files().list()
                .setQ(query)
                .setSpaces("drive")
                .setFields("files(id, name)")
                .execute()
            
            if (result.files.isNotEmpty()) {
                return@withContext FolderSearchResult.Found(result.files[0].id)
            }
            return@withContext FolderSearchResult.NotFound
        } catch (e: Exception) {
            e.printStackTrace()
            return@withContext FolderSearchResult.Error
        }
    }
    
    // ============ TAG FOLDER WITH APP PROPERTY ============
    // Set hidden appProperties on existing folder (for migrating old folders)
    suspend fun tagFolderWithAppProperty(folderId: String, key: String, value: String): Boolean = withContext(Dispatchers.IO) {
        val service = getDriveService() ?: return@withContext false
        
        try {
            val metadata = com.google.api.services.drive.model.File()
            metadata.appProperties = mapOf(key to value)
            service.files().update(folderId, metadata).execute()
            return@withContext true
        } catch (e: Exception) {
            e.printStackTrace()
            return@withContext false
        }
    }

    suspend fun uploadFile(
        localFile: File, 
        mimeType: String, 
        parentId: String?
    ): String? = withContext(Dispatchers.IO) {
        val service = getDriveService() ?: return@withContext null

        val fileMetadata = com.google.api.services.drive.model.File()
        fileMetadata.name = localFile.name
        if (parentId != null) {
            fileMetadata.parents = listOf(parentId)
        }

        val mediaContent = FileContent(mimeType, localFile)
        
        // Retry configuration
        val maxRetries = 3
        var lastException: Exception? = null
        
        // Retry loop with exponential backoff
        for (attempt in 0 until maxRetries) {
            try {
                val file = service.files().create(fileMetadata, mediaContent)
                    .setFields("id, size, md5Checksum")
                    .execute()
                return@withContext file.id
            } catch (e: Exception) {
                lastException = e
                e.printStackTrace()
                
                // Don't retry on last attempt
                if (attempt < maxRetries - 1) {
                    // Conservative backoff: 5s, 10s, 15s (battery-friendly)
                    val delayMs = 5000L * (attempt + 1)
                    delay(delayMs)
                }
            }
        }
        
        // All retries failed
        return@withContext null
    }
    
    /**
     * Resumable upload for large files.
     * Uses chunked upload (5MB per chunk) — if a chunk fails, only that chunk is retried.
     * Takes InputStream directly (no temp file copy needed = no 2x storage).
     * 
     * @param inputStream InputStream from ContentResolver (SAF URI)
     * @param fileName File name for Drive
     * @param mimeType MIME type of the file
     * @param fileSize Total file size in bytes (required for resumable upload)
     * @param parentId Drive folder ID to upload into
     * @param onProgress Optional callback: (bytesUploaded, totalBytes)
     * @return Drive file ID on success, null on failure
     */
    suspend fun uploadFileResumable(
        inputStream: InputStream,
        fileName: String,
        mimeType: String,
        fileSize: Long,
        parentId: String?,
        onProgress: ((bytesUploaded: Long, totalBytes: Long) -> Unit)? = null
    ): String? = withContext(Dispatchers.IO) {
        val service = getDriveService() ?: return@withContext null

        val fileMetadata = com.google.api.services.drive.model.File()
        fileMetadata.name = fileName
        if (parentId != null) {
            fileMetadata.parents = listOf(parentId)
        }

        // Use InputStreamContent instead of FileContent (no temp file!)
        val mediaContent = InputStreamContent(mimeType, inputStream)
        mediaContent.length = fileSize  // Required for resumable upload progress tracking

        try {
            val request = service.files().create(fileMetadata, mediaContent)
                .setFields("id, size, md5Checksum")

            // Configure the MediaHttpUploader for resumable chunked upload
            request.mediaHttpUploader.apply {
                isDirectUploadEnabled = false  // Force resumable upload (not simple)
                chunkSize = 5 * 1024 * 1024    // 5MB per chunk — safe for low-RAM devices
                
                // Progress listener — called after each chunk completes
                setProgressListener { uploader ->
                    when (uploader.uploadState) {
                        com.google.api.client.googleapis.media.MediaHttpUploader.UploadState.MEDIA_IN_PROGRESS -> {
                            onProgress?.invoke(uploader.numBytesUploaded, fileSize)
                        }
                        com.google.api.client.googleapis.media.MediaHttpUploader.UploadState.MEDIA_COMPLETE -> {
                            onProgress?.invoke(fileSize, fileSize)
                        }
                        else -> { /* INITIATION_STARTED, INITIATION_COMPLETE — ignore */ }
                    }
                }
            }

            val file = request.execute()
            return@withContext file.id
        } catch (e: Exception) {
            e.printStackTrace()
            return@withContext null
        } finally {
            // Always close the input stream
            try { inputStream.close() } catch (ignored: Exception) { }
        }
    }
    
    // Data class for Drive file info (for duplicate detection + safety check)
    data class DriveFileInfo(
        val id: String,
        val name: String,
        val size: Long,
        val md5Checksum: String? = null  // For Safety Check verification
    )
    
    // Batch query: Get ALL files in a folder with ONE API call
    // Returns map of filename -> file info for fast lookup
    // Returns NULL if network error (to prevent duplicate uploads)
    suspend fun listFilesInFolder(folderId: String): Map<String, DriveFileInfo>? = withContext(Dispatchers.IO) {
        val service = getDriveService() ?: return@withContext null
        val result = mutableMapOf<String, DriveFileInfo>()
        
        try {
            var pageToken: String? = null
            do {
                val request = service.files().list()
                    .setQ("'$folderId' in parents and trashed = false")
                    .setSpaces("drive")
                    .setFields("nextPageToken, files(id, name, size, md5Checksum)")
                    .setPageSize(1000) // Max allowed
                    .setPageToken(pageToken)
                
                val response = request.execute()
                
                for (file in response.files) {
                    result[file.name] = DriveFileInfo(
                        id = file.id,
                        name = file.name,
                        size = file.getSize() ?: 0L,
                        md5Checksum = file.md5Checksum
                    )
                }
                
                pageToken = response.nextPageToken
            } while (pageToken != null) // Handle pagination for > 1000 files
            
            return@withContext result
            
        } catch (e: Exception) {
            e.printStackTrace()
            // Return NULL on error - caller must handle this to prevent duplicates
            return@withContext null
        }
    }
    
    // Data class for storage quota
    data class StorageQuota(
        val limit: Long,  // Total storage (15 GB for free, or more for paid)
        val usage: Long   // Storage used
    )
    
    suspend fun getStorageQuota(): StorageQuota? = withContext(Dispatchers.IO) {
         val service = getDriveService() ?: return@withContext null
         try {
             val about = service.about().get().setFields("storageQuota").execute()
             return@withContext StorageQuota(
                 limit = about.storageQuota.limit ?: 0L,
                 usage = about.storageQuota.usage ?: 0L
             )
         } catch (e: Exception) {
             e.printStackTrace()
             return@withContext null
         }
    }
}
