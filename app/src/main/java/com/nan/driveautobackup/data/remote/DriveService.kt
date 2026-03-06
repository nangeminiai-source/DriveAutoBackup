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

    // Cached Drive client — avoids rebuilding on every API call
    @Volatile private var cachedDrive: Drive? = null
    @Volatile private var cachedAccountEmail: String? = null

    @Synchronized
    private fun getDriveService(): Drive? {
        val account = GoogleSignIn.getLastSignedInAccount(context)
        if (account == null) {
            // Logged out — clear cache
            cachedDrive = null
            cachedAccountEmail = null
            return null
        }
        
        val currentEmail = account.email
        // Reuse cached instance if same account
        if (cachedDrive != null && cachedAccountEmail == currentEmail) {
            return cachedDrive
        }
        
        val credential = GoogleAccountCredential.usingOAuth2(
            context, Collections.singleton(DriveScopes.DRIVE_FILE)
        )
        credential.selectedAccount = account.account
        
        // Configure HTTP transport
        val httpTransport = NetHttpTransport.Builder().build()

        val drive = Drive.Builder(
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
        
        cachedDrive = drive
        cachedAccountEmail = currentEmail
        return drive
    }

    /**
     * Invalidate the cached Drive client.
     * Called on sign-out to ensure stale credentials are not reused.
     */
    fun invalidateClient() {
        cachedDrive = null
        cachedAccountEmail = null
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
        val safeName = name.replace("'", "\\'")
        val query = if (parentId == null) {
            "mimeType = 'application/vnd.google-apps.folder' and name = '$safeName' and trashed = false"
        } else {
            "mimeType = 'application/vnd.google-apps.folder' and name = '$safeName' and '$parentId' in parents and trashed = false"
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
        val safeName = name.replace("'", "\\'")
        val query = if (parentId == null) {
            "mimeType = 'application/vnd.google-apps.folder' and name = '$safeName' and trashed = false"
        } else {
            "mimeType = 'application/vnd.google-apps.folder' and name = '$safeName' and '$parentId' in parents and trashed = false"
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
     * Update an existing file in Drive with new content.
     * Uses files().update() instead of create() — Google Drive keeps version history automatically.
     * 
     * @param existingFileId The Drive file ID to update
     * @param localFile The new content
     * @param mimeType MIME type of the file
     * @return The file ID on success, null on failure
     */
    suspend fun updateFile(
        existingFileId: String,
        localFile: File,
        mimeType: String
    ): String? = withContext(Dispatchers.IO) {
        val service = getDriveService() ?: return@withContext null

        val mediaContent = FileContent(mimeType, localFile)
        
        val maxRetries = 3
        var lastException: Exception? = null
        
        for (attempt in 0 until maxRetries) {
            try {
                val file = service.files().update(existingFileId, null, mediaContent)
                    .setFields("id, size, md5Checksum")
                    .execute()
                return@withContext file.id
            } catch (e: Exception) {
                lastException = e
                e.printStackTrace()
                if (attempt < maxRetries - 1) {
                    val delayMs = 5000L * (attempt + 1)
                    delay(delayMs)
                }
            }
        }
        return@withContext null
    }
    
    /**
     * Upload a file from an InputStream (no temp file needed).
     * Used for small files to avoid copying to cache dir first.
     */
    suspend fun uploadFileStream(
        inputStream: InputStream,
        fileName: String,
        fileSize: Long,
        mimeType: String,
        parentId: String?
    ): String? = withContext(Dispatchers.IO) {
        val service = getDriveService() ?: return@withContext null

        val fileMetadata = com.google.api.services.drive.model.File()
        fileMetadata.name = fileName
        if (parentId != null) {
            fileMetadata.parents = listOf(parentId)
        }

        val mediaContent = InputStreamContent(mimeType, inputStream).setLength(fileSize)
        
        val maxRetries = 3
        
        for (attempt in 0 until maxRetries) {
            try {
                val file = service.files().create(fileMetadata, mediaContent)
                    .setFields("id, size, md5Checksum")
                    .execute()
                return@withContext file.id
            } catch (e: Exception) {
                e.printStackTrace()
                if (attempt < maxRetries - 1) {
                    delay(5000L * (attempt + 1))
                }
            }
        }
        return@withContext null
    }
    
    /**
     * Update an existing file from an InputStream (no temp file needed).
     * Used for small files to avoid copying to cache dir first.
     */
    suspend fun updateFileStream(
        existingFileId: String,
        inputStream: InputStream,
        fileSize: Long,
        mimeType: String
    ): String? = withContext(Dispatchers.IO) {
        val service = getDriveService() ?: return@withContext null

        val mediaContent = InputStreamContent(mimeType, inputStream).setLength(fileSize)
        
        val maxRetries = 3
        
        for (attempt in 0 until maxRetries) {
            try {
                val file = service.files().update(existingFileId, null, mediaContent)
                    .setFields("id, size, md5Checksum")
                    .execute()
                return@withContext file.id
            } catch (e: Exception) {
                e.printStackTrace()
                if (attempt < maxRetries - 1) {
                    delay(5000L * (attempt + 1))
                }
            }
        }
        return@withContext null
    }
    
    /**
     * Update an existing file in Drive using resumable upload (for large files).
     * Creates a new session that targets the existing file via files().update().
     * 
     * @param existingFileId The Drive file ID to update
     * @param inputStream The new content stream
     * @param mimeType MIME type
     * @param fileSize Total size of new content
     * @param onProgress Progress callback
     * @return The file ID on success, null on failure
     * @throws java.io.IOException on network error
     */
    suspend fun updateFileResumable(
        existingFileId: String,
        inputStream: InputStream,
        mimeType: String,
        fileSize: Long,
        onProgress: ((bytesUploaded: Long, totalBytes: Long) -> Unit)? = null
    ): String? = withContext(Dispatchers.IO) {
        val service = getDriveService() ?: return@withContext null
        
        try {
            // Build update URL for resumable upload
            val updateUrl = com.google.api.client.http.GenericUrl(
                "https://www.googleapis.com/upload/drive/v3/files/$existingFileId?uploadType=resumable&fields=id,size,md5Checksum"
            )
            
            val httpRequestFactory = service.requestFactory
            // Use PATCH for update (not POST which is for create)
            val httpRequest = httpRequestFactory.buildPatchRequest(updateUrl, 
                com.google.api.client.http.ByteArrayContent.fromString("application/json; charset=UTF-8", "{}")
            )
            httpRequest.headers.set("X-Upload-Content-Type", mimeType)
            httpRequest.headers.set("X-Upload-Content-Length", fileSize)
            httpRequest.throwExceptionOnExecuteError = false
            
            val response = httpRequest.execute()
            
            if (response.statusCode == 200) {
                val sessionUri = response.headers.location
                response.disconnect()
                
                if (sessionUri != null) {
                    // Use resumeUpload to handle the actual chunked upload
                    return@withContext resumeUpload(sessionUri, inputStream, fileSize, onProgress)
                }
            }
            response.disconnect()
            return@withContext null
        } catch (e: java.io.IOException) {
            e.printStackTrace()
            throw e
        } catch (e: Exception) {
            e.printStackTrace()
            return@withContext null
        }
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
        } catch (e: java.io.IOException) {
            // Network error — re-throw so BackupWorker can detect and PAUSE
            // (SocketException, UnknownHostException, etc. are all IOException subclasses)
            e.printStackTrace()
            throw e
        } catch (e: Exception) {
            // Non-network error (auth, invalid file, etc.) — return null
            e.printStackTrace()
            return@withContext null
        } finally {
            // Always close the input stream
            try { inputStream.close() } catch (ignored: Exception) { }
        }
    }
    
    /**
     * Step 1: Initialize a resumable upload session.
     * Makes a POST to Google to get a session URI (ticket) that can be used to upload chunks.
     * The session URI is valid for 1 week.
     * 
     * @return Session URI string, or null on non-network failure
     * @throws java.io.IOException on network error (BackupWorker should pause)
     */
    suspend fun initResumableSession(
        fileName: String,
        mimeType: String,
        fileSize: Long,
        parentId: String?
    ): String? = withContext(Dispatchers.IO) {
        val service = getDriveService() ?: return@withContext null
        
        val fileMetadata = com.google.api.services.drive.model.File()
        fileMetadata.name = fileName
        if (parentId != null) {
            fileMetadata.parents = listOf(parentId)
        }
        
        try {
            // Build the initiation URL for resumable upload
            val initiationUrl = com.google.api.client.http.GenericUrl(
                "https://www.googleapis.com/upload/drive/v3/files?uploadType=resumable&fields=id,size,md5Checksum"
            )
            
            // Create JSON body with file metadata
            val jsonFactory = com.google.api.client.json.gson.GsonFactory.getDefaultInstance()
            val metadataJson = jsonFactory.toString(fileMetadata)
            val metadataContent = com.google.api.client.http.ByteArrayContent.fromString(
                "application/json; charset=UTF-8", metadataJson
            )
            
            // Build HTTP request manually to capture the session URI from response
            val httpRequestFactory = service.requestFactory
            val httpRequest = httpRequestFactory.buildPostRequest(initiationUrl, metadataContent)
            httpRequest.headers.set("X-Upload-Content-Type", mimeType)
            httpRequest.headers.set("X-Upload-Content-Length", fileSize)
            httpRequest.throwExceptionOnExecuteError = false
            
            val response = httpRequest.execute()
            
            android.util.Log.d("DriveService", "initResumableSession: status=${response.statusCode}")
            
            if (response.statusCode == 200) {
                // Session URI is in the Location header
                val sessionUri = response.headers.location
                response.disconnect()
                android.util.Log.d("DriveService", "initResumableSession: got sessionUri=$sessionUri")
                return@withContext sessionUri
            } else if (response.statusCode >= 500 || response.statusCode == 429) {
                // 5xx = Server Error (Blink/Proxy Issue), 429 = Rate Limit. These are TEMPORARY.
                val status = response.statusCode
                android.util.Log.e("DriveService", "initResumableSession: temporary server error=$status")
                response.disconnect()
                throw java.io.IOException("Google server temporary error: $status")
            } else {
                android.util.Log.e("DriveService", "initResumableSession: unexpected status=${response.statusCode}")
                response.disconnect()
                return@withContext null
            }
        } catch (e: java.io.IOException) {
            e.printStackTrace()
            throw e  // Let BackupWorker pause
        } catch (e: Exception) {
            e.printStackTrace()
            return@withContext null
        }
    }
    
    /**
     * Step 2: Resume an upload using a previously saved session URI.
     * Queries Google for how many bytes are already uploaded, then streams
     * the remaining bytes from the file.
     * 
     * @param sessionUri The saved session URI from initResumableSession()
     * @param inputStream InputStream positioned at byte 0 (will be skipped to correct offset)
     * @param fileSize Total file size
     * @param onProgress Progress callback
     * @return Drive file ID on success, null if session expired/invalid
     * @throws java.io.IOException on network error (BackupWorker should pause)
     */
    suspend fun resumeUpload(
        sessionUri: String,
        inputStream: InputStream,
        fileSize: Long,
        onProgress: ((bytesUploaded: Long, totalBytes: Long) -> Unit)? = null
    ): String? = withContext(Dispatchers.IO) {
        val service = getDriveService() ?: return@withContext null
        
        try {
            val sessionUrl = com.google.api.client.http.GenericUrl(sessionUri)
            val httpRequestFactory = service.requestFactory
            
            // Step 1: Query Google — "how far did we get?"
            val emptyContent = com.google.api.client.http.ByteArrayContent(
                "application/octet-stream", ByteArray(0)
            )
            val statusRequest = httpRequestFactory.buildPutRequest(sessionUrl, emptyContent)
            statusRequest.headers.set("Content-Range", "bytes */$fileSize")
            statusRequest.throwExceptionOnExecuteError = false
            
            val statusResponse = statusRequest.execute()
            val statusCode = statusResponse.statusCode
            
            android.util.Log.d("DriveService", "resumeUpload: status check returned code=$statusCode")
            
            val bytesAlreadyUploaded: Long
            
            if (statusCode == 200 || statusCode == 201) {
                // Upload was already completed in a previous attempt!
                val responseBody = statusResponse.parseAsString()
                statusResponse.disconnect()
                onProgress?.invoke(fileSize, fileSize)
                val jsonFactory = com.google.api.client.json.gson.GsonFactory.getDefaultInstance()
                val driveFile = jsonFactory.createJsonParser(responseBody)
                    .parseAndClose(com.google.api.services.drive.model.File::class.java)
                return@withContext driveFile.id
            } else if (statusCode == 308) {
                // Resume Incomplete — parse Range header to know bytes uploaded
                // Try multiple access methods (property, map key, lowercase key)
                val rangeHeader = statusResponse.headers.range
                    ?: statusResponse.headers["Range"] as? String
                    ?: statusResponse.headers["range"] as? String
                
                statusResponse.disconnect()
                bytesAlreadyUploaded = if (rangeHeader != null) {
                    // Range header format: "bytes=0-12345" (inclusive)
                    val lastByte = rangeHeader.substringAfter("-").toLongOrNull() ?: 0L
                    lastByte + 1
                } else {
                    0L // No bytes uploaded yet, start from beginning
                }
            } else {
                // 404/410 = session expired, others = unexpected error
                statusResponse.disconnect()
                return@withContext null  // BackupWorker will create a fresh session
            }
            
            // Step 2: Skip input stream to the correct offset
            onProgress?.invoke(bytesAlreadyUploaded, fileSize)
            var skipped = 0L
            while (skipped < bytesAlreadyUploaded) {
                val n = inputStream.skip(bytesAlreadyUploaded - skipped)
                if (n <= 0) break
                skipped += n
            }
            
            // Step 3: Upload remaining bytes in 5MB chunks
            val chunkSize = 5 * 1024 * 1024  // 5MB
            var totalUploaded = bytesAlreadyUploaded
            val buffer = ByteArray(chunkSize)
            
            while (totalUploaded < fileSize) {
                // Read a chunk
                var bytesRead = 0
                val maxToRead = minOf(chunkSize.toLong(), fileSize - totalUploaded).toInt()
                while (bytesRead < maxToRead) {
                    val n = inputStream.read(buffer, bytesRead, maxToRead - bytesRead)
                    if (n == -1) break
                    bytesRead += n
                }
                
                if (bytesRead == 0) break
                
                // Build Content-Range header: "bytes start-end/total"
                val chunkEnd = totalUploaded + bytesRead - 1
                val contentRange = "bytes $totalUploaded-$chunkEnd/$fileSize"
                
                val chunkContent = com.google.api.client.http.ByteArrayContent(
                    "application/octet-stream", buffer, 0, bytesRead
                )
                
                val uploadRequest = httpRequestFactory.buildPutRequest(sessionUrl, chunkContent)
                uploadRequest.headers.set("Content-Range", contentRange)
                uploadRequest.throwExceptionOnExecuteError = false
                
                val uploadResponse = uploadRequest.execute()
                val uploadStatusCode = uploadResponse.statusCode
                
                if (uploadStatusCode == 308) {
                    // Chunk accepted, not yet complete
                    totalUploaded += bytesRead
                    onProgress?.invoke(totalUploaded, fileSize)
                    uploadResponse.disconnect()
                } else if (uploadStatusCode == 200 || uploadStatusCode == 201) {
                    // Upload complete! Parse file ID from response
                    val responseBody = uploadResponse.parseAsString()
                    uploadResponse.disconnect()
                    onProgress?.invoke(fileSize, fileSize)
                    
                    val jsonFactory = com.google.api.client.json.gson.GsonFactory.getDefaultInstance()
                    val driveFile = jsonFactory.createJsonParser(responseBody)
                        .parseAndClose(com.google.api.services.drive.model.File::class.java)
                    return@withContext driveFile.id
                } else if (uploadStatusCode >= 500 || uploadStatusCode == 429) {
                    uploadResponse.disconnect()
                    throw java.io.IOException("Google server temporary error: $uploadStatusCode")
                } else {
                    // Unexpected error
                    uploadResponse.disconnect()
                    return@withContext null
                }
            }
            
            return@withContext null
        } catch (e: java.io.IOException) {
            e.printStackTrace()
            throw e  // Network error — BackupWorker should pause
        } catch (e: Exception) {
            e.printStackTrace()
            return@withContext null
        } finally {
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
