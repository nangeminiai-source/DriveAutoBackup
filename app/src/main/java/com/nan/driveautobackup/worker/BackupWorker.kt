package com.nan.driveautobackup.worker

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.nan.driveautobackup.data.local.FolderCache
import com.nan.driveautobackup.data.local.FolderCacheDao
import com.nan.driveautobackup.data.local.ResumeSession
import com.nan.driveautobackup.data.local.ResumeSessionDao
import com.nan.driveautobackup.data.local.UploadLog
import com.nan.driveautobackup.data.local.UploadLogDao
import com.nan.driveautobackup.data.local.UploadStatus
import com.nan.driveautobackup.data.remote.DriveService
import com.nan.driveautobackup.data.local.BackupFolder
import com.nan.driveautobackup.data.repository.FolderRepository
import com.nan.driveautobackup.util.FileTypeUtils
import com.nan.driveautobackup.util.FormatUtils
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.ForegroundInfo
import com.nan.driveautobackup.R
import java.io.File
import java.io.InputStream
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.Calendar
import com.nan.driveautobackup.ui.theme.AppStrings

@HiltWorker
class BackupWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted workerParams: WorkerParameters,
    private val folderRepository: FolderRepository,
    private val driveService: DriveService,
    private val logDao: UploadLogDao,
    private val folderCacheDao: FolderCacheDao,
    private val resumeSessionDao: ResumeSessionDao,
    private val settingsRepository: com.nan.driveautobackup.data.repository.SettingsRepository
) : CoroutineWorker(appContext, workerParams) {

    // Progress tracking for notification
    private var totalFilesToUpload = 0
    private var currentFileIndex = 0

    override suspend fun doWork(): Result {
        // ============ CHECK LOGIN STATUS ============
        // If no user is signed in, skip backup silently (e.g. after logout)
        val account = com.google.android.gms.auth.api.signin.GoogleSignIn
            .getLastSignedInAccount(applicationContext)
        if (account == null) return Result.success()
        
        // ============ SYNC LANGUAGE FOR BILINGUAL NOTIFICATIONS ============
        AppStrings.language = settingsRepository.getLanguage()
        
        // ============ CREATE NOTIFICATION CHANNELS ONCE ============
        // Done here (not per-notification) to avoid redundant system calls
        ensureNotificationChannels()
        
        // ============ CLEANUP PAUSED NOTIFICATION ============
        // Cancel paused notification if exists (from previous interrupted run)
        val notificationManager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.cancel(3)
        
        // ============ CHECK CONDITIONS ============
        // Check WiFi-only setting
        val wifiOnly = settingsRepository.getWifiOnly()
        if (wifiOnly && !isConnectedToWiFi()) {
            // Not on WiFi, skip backup
            return Result.success()
        }
        
        // Check Charging-only setting
        val chargingOnly = settingsRepository.getChargingOnly()
        if (chargingOnly && !isCharging()) {
            // Not charging, skip backup
            return Result.success()
        }
        
        // ============ RECORD JOB RUN TIME ============
        // Track when this job runs (for accurate "Backup berikutnya" calculation)
        // Fire-and-forget: DataStore write runs in background so worker starts immediately
        val jobRunTime = System.currentTimeMillis()
        CoroutineScope(Dispatchers.IO).launch { settingsRepository.setLastJobRunTime(jobRunTime) }
        
        // ============ CLEANUP OLD CACHE ============
        // Delete any leftover temp files from previous runs (crash, force stop, etc.)
        cleanupTempFiles()
        
        setForeground(createForegroundInfo("Preparing backup..."))
        
        val folders = folderRepository.getAllFolders().first()
        val enabledFolders = folders.filter { it.isEnabled }

        if (enabledFolders.isEmpty()) return Result.success()

        // Ensure Root Folder
        val rootFolderId = getOrCreateRootFolder("DriveAutoBackup") ?: return Result.retry()

        var successCount = 0
        var failCount = 0
        
        // Prune upload logs older than 90 days to prevent unbounded DB growth
        val ninetyDaysAgo = System.currentTimeMillis() - (90L * 24 * 60 * 60 * 1000)
        logDao.pruneOldLogs(ninetyDaysAgo)
        
        // Auto Delete verification
        val autoDeleteAge = settingsRepository.getAutoDelete()
        val autoDeleteEnabledAt = settingsRepository.getAutoDeleteEnabledAt()
        val autoDeleteApplyPrevious = settingsRepository.getAutoDeleteApplyPrevious()
        
        // Safety Check setting
        // Safety Check is ALWAYS enabled (hardened for SaaS - never risk data loss)
        val safetyCheckEnabled = true
        
        // Read all global backup settings once (single DataStore read instead of 7 per folder)
        val globalSettings = settingsRepository.getAllBackupSettings()
        
        // Progress tracking: starts at 0, incremented dynamically as files are discovered
        totalFilesToUpload = 0
        currentFileIndex = 0
        
        // Fetch valid persisted URIs once before loop
        val persistedUris = applicationContext.contentResolver.persistedUriPermissions.map { it.uri.toString() }.toSet()
        // Build a stable remote-folder route per saved source folder.
        // This keeps existing names for non-conflicting folders, but disambiguates
        // folders that share the same leaf name (for example DCIM/Camera and Pictures/Camera).
        val folderRoutes = buildSourceFolderRoutes(folders)
        // Build lookup map once (avoid re-querying DB inside loop)
        val foldersByUri = folders.associateBy { it.uriString }
        
        for (folder in enabledFolders) {
            try {
                val folderRoute = folderRoutes[folder.uriString]
                    ?: SourceFolderRoute(
                        remoteFolderName = folder.name,
                        logFolderName = folder.name
                    )

                // Pre-check SAF permission
                if (!persistedUris.contains(folder.uriString)) {
                    // Log failure due to revoked permission
                    logDao.insertLog(
                        UploadLog(
                            fileName = "Folder: ${folderRoute.logFolderName}",
                            filePath = folder.uriString,
                            folderName = folderRoute.logFolderName,
                            fileSize = 0L,
                            status = UploadStatus.FAILED,
                            timestamp = System.currentTimeMillis(),
                            errorMessage = "Izin penyimpanan dicabut (Permission Revoked)"
                        )
                    )
                    // Auto-disable folder to prevent repeated failures
                    folderRepository.addFolder(folder.copy(isEnabled = false))
                    failCount++
                    continue
                }
                
                // Check current enabled state from cached map (no DB query)
                val refreshedFolder = foldersByUri[folder.uriString]
                if (refreshedFolder?.isEnabled != true) continue
                
                val uri = Uri.parse(folder.uriString)
                val docDir = DocumentFile.fromTreeUri(applicationContext, uri) ?: continue
                
                // Create Remote Folder for this source
                val remoteFolderId = getOrCreateSubFolder(folderRoute.remoteFolderName, rootFolderId) ?: continue

                // ============ RECURSIVE BACKUP ============
                // Resolve per-folder auto-delete: use folder's custom setting if not global
                val folderAutoDeleteAge = if (refreshedFolder.useGlobalSettings) autoDeleteAge else (refreshedFolder.autoDeleteAge ?: autoDeleteAge)
                val (s, f) = processFolder(docDir, remoteFolderId, folderRoute.logFolderName, folderAutoDeleteAge, autoDeleteEnabledAt, autoDeleteApplyPrevious, safetyCheckEnabled, refreshedFolder, globalSettings)
                
                // Check for pause signal (network went down)
                if (s == -1 && f == -1) {
                    // Network is down - show notification and retry later
                    showPausedNotification(successCount, failCount)
                    return Result.retry()
                }
                
                successCount += s
                failCount += f
                
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
        
        // Notification - always show completion notification
        if (successCount > 0 || failCount > 0) {
            showCompletionNotification(successCount, failCount)
        }

        return Result.success()
    }
    
    // ============ RECURSIVE FOLDER PROCESSING ============
    // This will process files in current folder and recursively process all subfolders
    private suspend fun processFolder(
        docDir: DocumentFile, 
        remoteFolderId: String,
        baseFolderName: String,
        autoDeleteAge: Long,
        autoDeleteEnabledAt: Long,
        autoDeleteApplyPrevious: Boolean,
        safetyCheckEnabled: Boolean,
        backupFolder: BackupFolder? = null,
        globalSettings: com.nan.driveautobackup.data.repository.SettingsRepository.BackupSettings? = null
    ): Pair<Int, Int> {
        val fileList = docDir.listFiles()
        var success = 0
        var failed = 0
        
        // Read filter settings using cached globalSettings (single DataStore read)
        val filterImages: Boolean
        val filterVideos: Boolean
        val filterDocuments: Boolean
        val filterAudio: Boolean
        val filterOthers: Boolean
        val minFileSize: Long
        val maxFileSize: Long
        
        val gs = globalSettings  // Local reference for smart cast
        if (backupFolder != null && !backupFolder.useGlobalSettings) {
            // Per-folder custom settings (fallback to global from cached settings)
            filterImages = backupFolder.filterImages ?: gs?.filterImages ?: true
            filterVideos = backupFolder.filterVideos ?: gs?.filterVideos ?: true
            filterDocuments = backupFolder.filterDocuments ?: gs?.filterDocuments ?: true
            filterAudio = backupFolder.filterAudio ?: gs?.filterAudio ?: false
            filterOthers = backupFolder.filterOthers ?: gs?.filterOthers ?: false
            minFileSize = backupFolder.minFileSize ?: gs?.minFileSize ?: 0L
            maxFileSize = backupFolder.maxFileSize ?: gs?.maxFileSize ?: 0L
        } else if (gs != null) {
            // Global settings from cached object (no DataStore read)
            filterImages = gs.filterImages
            filterVideos = gs.filterVideos
            filterDocuments = gs.filterDocuments
            filterAudio = gs.filterAudio
            filterOthers = gs.filterOthers
            minFileSize = gs.minFileSize
            maxFileSize = gs.maxFileSize
        } else {
            // Fallback (shouldn't happen when called from doWork)
            filterImages = settingsRepository.getFilterImages()
            filterVideos = settingsRepository.getFilterVideos()
            filterDocuments = settingsRepository.getFilterDocuments()
            filterAudio = settingsRepository.getFilterAudio()
            filterOthers = settingsRepository.getFilterOthers()
            minFileSize = settingsRepository.getMinFileSize()
            maxFileSize = settingsRepository.getMaxFileSize()
        }
        
        // Cache for Drive files in this folder (lazy loaded)
        var driveFilesCache: Map<String, DriveService.DriveFileInfo>? = null
        
        for (item in fileList) {
            val itemName = item.name ?: continue
            
            // Skip hidden files/folders (starting with .)
            if (itemName.startsWith(".")) continue
            
            if (item.isDirectory) {
                // ============ SUBFOLDER - RECURSIVE ============
                // Create corresponding folder in Drive
                val subFolderId = getOrCreateSubFolder(itemName, remoteFolderId)
                if (subFolderId != null) {
                    // Recursively process subfolder (pass backupFolder + globalSettings for per-folder settings)
                    val (s, f) = processFolder(item, subFolderId, baseFolderName, autoDeleteAge, autoDeleteEnabledAt, autoDeleteApplyPrevious, safetyCheckEnabled, backupFolder, globalSettings)
                    success += s
                    failed += f
                }
                continue
            } else if (item.isFile) {
                // ============ FILE - PROCESS WITH DUPLICATE DETECTION ============
                try {
                    val filePath = item.uri.toString()
                    val fileName = itemName
                    val fileSize = item.length()
                    val lastModified = item.lastModified()
                    
                    // Check file type filter (settings already read before loop)
                    val extension = fileName.substringAfterLast(".", "").lowercase()
                    if (!FileTypeUtils.isExtensionAllowed(extension, filterImages, filterVideos, filterDocuments, filterAudio, filterOthers)) {
                        continue // Skip this file type
                    }
                    
                    // Check minimum file size (setting already read before loop)
                    if (minFileSize > 0 && fileSize < minFileSize) {
                        continue // Skip file below minimum size
                    }
                    
                    // Check maximum file size (setting already read before loop)
                    if (maxFileSize > 0 && fileSize > maxFileSize) {
                        continue // Skip file above maximum size
                    }
                    
                    // Step 1: ALWAYS check Drive first (1 API call per folder, cached)
                    if (driveFilesCache == null) {
                        setForeground(createForegroundInfo(AppStrings.notifCheckingFiles))
                        val cacheResult = driveService.listFilesInFolder(remoteFolderId)
                        
                        // CRITICAL: If cache is null, network error occurred
                        // We MUST NOT continue - would cause duplicate uploads!
                        if (cacheResult == null) {
                            setForeground(createForegroundInfo(AppStrings.notifCheckingDrive))
                            return Pair(-1, -1) // Signal to pause and retry later
                        }
                        
                        driveFilesCache = cacheResult
                    }
                    
                    val driveFile = driveFilesCache[fileName]
                    
                    if (driveFile != null) {
                        // ============ FILE EXISTS IN DRIVE ============
                        // Check if local file changed
                        val existingLog = logDao.getSuccessfulLogByPath(filePath)
                        
                        if (existingLog != null && existingLog.fileSize == fileSize && existingLog.lastModified == lastModified) {
                            // Same file, not changed - SKIP
                            // Pass upload timestamp for time-based auto-delete
                            checkAndAutoDelete(item, autoDeleteAge, autoDeleteEnabledAt, autoDeleteApplyPrevious, driveFile, fileSize, safetyCheckEnabled, existingLog.timestamp)
                            continue
                        } else if (existingLog == null) {
                            // In Drive but not in DB (e.g. reinstall) - sync to DB, skip upload
                            logDao.insertLog(UploadLog(
                                fileName = fileName,
                                filePath = filePath,
                                folderName = baseFolderName,
                                fileSize = fileSize,
                                lastModified = lastModified,
                                status = UploadStatus.SUCCESS,
                                driveFileId = driveFile.id
                            ))
                            checkAndAutoDelete(item, autoDeleteAge, autoDeleteEnabledAt, autoDeleteApplyPrevious, driveFile, fileSize, safetyCheckEnabled, System.currentTimeMillis())
                            continue
                        }
                        // File changed locally - will UPDATE existing file (not create duplicate)
                    } else {
                        // ============ FILE NOT IN DRIVE ============
                        // Could be: (1) new file, (2) just uploaded but Drive not synced, (3) user deleted from Drive
                        val existingLog = logDao.getSuccessfulLogByPath(filePath)
                        
                        if (existingLog != null && existingLog.fileSize == fileSize && existingLog.lastModified == lastModified) {
                            // Same file was uploaded before - check WHEN
                            val timeSinceUpload = System.currentTimeMillis() - existingLog.timestamp
                            val FIVE_MINUTES = 5 * 60 * 1000L
                            
                            if (timeSinceUpload < FIVE_MINUTES) {
                                // Recently uploaded (< 5 min ago) - Drive might not have synced yet
                                // SKIP to prevent duplicate!
                                continue
                            }
                            // Uploaded > 5 min ago but not in Drive
                            // User probably deleted from Drive - RE-UPLOAD
                        }
                        // New file or re-upload needed - proceed
                    }
                    // File needs to be uploaded (new, changed, or re-upload after deletion)
                    // If file exists in Drive and was changed, use UPDATE instead of CREATE
                    val existingDriveFileId = driveFile?.id
                    
                    // ============ UPLOAD FILE ============
                    
                    // Check network BEFORE upload to avoid wasting time
                    if (!isNetworkAvailable()) {
                        setForeground(createForegroundInfo("Woops, Pause dulu! Nanti kita ulangi"))
                        // Return special signal to pause backup
                        return Pair(-1, -1) // Signal to retry later
                    }
                    
                    currentFileIndex++
                    // Update total dynamically (single-pass: count as we discover)
                    totalFilesToUpload = maxOf(totalFilesToUpload, currentFileIndex)
                    val mimeType = item.type ?: "application/octet-stream"
                    
                    // ============ THRESHOLD-BASED UPLOAD ============
                    // Large files (>10MB): Resumable chunked upload with streaming (no temp file)
                    // Small files (≤10MB): Existing simple upload (unchanged, battle-tested)
                    val LARGE_FILE_THRESHOLD = 10L * 1024 * 1024  // 10MB
                    
                    val fileId: String? = if (fileSize > LARGE_FILE_THRESHOLD) {
                        // ============ LARGE FILE: RESUMABLE UPLOAD WITH SESSION PERSISTENCE ============
                        val inputStream = applicationContext.contentResolver.openInputStream(item.uri)
                        if (inputStream != null) {
                            // Check for existing session FIRST (before showing notification)
                            val existingSession = resumeSessionDao.getByPath(filePath)
                            
                            // Clean up expired sessions (older than 7 days)
                            val oneWeekAgo = System.currentTimeMillis() - (7 * 24 * 60 * 60 * 1000L)
                            resumeSessionDao.deleteExpired(oneWeekAgo)
                            
                            val isResuming = existingSession != null && existingSession.createdAt > oneWeekAgo
                            
                            // Show initial notification (resume-aware)
                            val actionLabel = if (existingDriveFileId != null) "Updating" else "Uploading"
                            val initText = if (isResuming && existingSession!!.bytesUploaded > 0) {
                                AppStrings.notifResuming(fileName, FormatUtils.formatSize(existingSession.bytesUploaded), FormatUtils.formatSize(fileSize))
                            } else {
                                if (existingDriveFileId != null) AppStrings.notifUpdating(fileName) else AppStrings.notifUploading(fileName)
                            }
                            val initPercent = if (isResuming && existingSession!!.bytesUploaded > 0) {
                                (existingSession.bytesUploaded * 100 / fileSize).toInt()
                            } else 0
                            val initNotification = createProgressNotification(initText, initPercent, 100)
                            val initMgr = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                            initMgr.notify(1, initNotification)
                            
                            // Progress callback (reused by both fresh and resume paths)
                            val progressCallback = { bytesUploaded: Long, totalBytes: Long ->
                                if (bytesUploaded >= 0 && totalBytes > 0) {
                                    val percent = (bytesUploaded * 100 / totalBytes).toInt()
                                    val progressText = AppStrings.notifResuming(fileName, FormatUtils.formatSize(bytesUploaded), FormatUtils.formatSize(totalBytes))
                                    val notification = createProgressNotification(progressText, percent, 100)
                                    val mgr = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                                    mgr.notify(1, notification)
                                    
                                    // Persist progress to DB asynchronously (best-effort, non-blocking)
                                    // Resume system always queries Google for actual byte offset on restart,
                                    // so missing an update here is harmless.
                                    CoroutineScope(Dispatchers.IO + SupervisorJob()).launch {
                                        try {
                                            resumeSessionDao.getByPath(filePath)?.let { session ->
                                                resumeSessionDao.upsert(session.copy(bytesUploaded = bytesUploaded))
                                            }
                                        } catch (_: Exception) { }
                                    }
                                }
                            }
                            
                            try {
                                if (isResuming) {
                                    // ======== RESUME from saved session ========
                                    val resumeResult = driveService.resumeUpload(
                                        existingSession!!.sessionUri, inputStream, fileSize, progressCallback
                                    )
                                    
                                    if (resumeResult != null) {
                                        // Success — clean up session
                                        resumeSessionDao.deleteByPath(filePath)
                                        resumeResult
                                    } else {
                                        // Session expired/invalid — delete and start fresh
                                        resumeSessionDao.deleteByPath(filePath)
                                        // Re-open stream since the previous one was consumed
                                        val freshStream = applicationContext.contentResolver.openInputStream(item.uri)
                                        if (freshStream != null) {
                                            try {
                                                val sessionUri = driveService.initResumableSession(
                                                    fileName, mimeType, fileSize, remoteFolderId
                                                )
                                                if (sessionUri != null) {
                                                    // Save new session
                                                    resumeSessionDao.upsert(ResumeSession(
                                                        filePath = filePath, sessionUri = sessionUri,
                                                        fileName = fileName, mimeType = mimeType,
                                                        fileSize = fileSize, parentFolderId = remoteFolderId
                                                    ))
                                                    val result = driveService.resumeUpload(
                                                        sessionUri, freshStream, fileSize, progressCallback
                                                    )
                                                    if (result != null) resumeSessionDao.deleteByPath(filePath)
                                                    result
                                                } else null
                                            } finally {
                                                // Close freshStream to prevent file descriptor leak
                                                // (resumeUpload also closes it internally, but double-close is safe)
                                                try { freshStream.close() } catch (_: Exception) { }
                                            }
                                        } else null
                                    }
                                } else {
                                    // ======== FRESH upload or UPDATE ========
                                    if (existingDriveFileId != null) {
                                        // UPDATE existing file in Drive (resumable)
                                        android.util.Log.d("BackupWorker", "UPDATE PATH (large) for $fileName, driveId=$existingDriveFileId")
                                        try {
                                            driveService.updateFileResumable(
                                                existingDriveFileId, inputStream, mimeType, fileSize, progressCallback
                                            )
                                        } catch (e: java.io.IOException) {
                                            throw e // Re-throw for outer catch
                                        }
                                    } else {
                                        // CREATE new file
                                        val sessionUri = driveService.initResumableSession(
                                            fileName, mimeType, fileSize, remoteFolderId
                                        )
                                        if (sessionUri != null) {
                                            // Save session BEFORE upload (so we can resume if interrupted)
                                            resumeSessionDao.upsert(ResumeSession(
                                                filePath = filePath, sessionUri = sessionUri,
                                                fileName = fileName, mimeType = mimeType,
                                                fileSize = fileSize, parentFolderId = remoteFolderId
                                            ))
                                            val result = driveService.resumeUpload(
                                                sessionUri, inputStream, fileSize, progressCallback
                                            )
                                            if (result != null) {
                                                // Success — clean up session
                                                resumeSessionDao.deleteByPath(filePath)
                                            }
                                            result
                                        } else null
                                    }
                                }
                            } catch (e: java.io.IOException) {
                                // ============ NETWORK ERROR → PAUSE ============
                                android.util.Log.d("BackupWorker", "Upload interrupted: ${e.message}")
                                setForeground(createForegroundInfo(AppStrings.notifPauseText))
                                return Pair(-1, -1) // Pause — session is already saved in DB
                            } finally {
                                // ALWAYS close inputStream — prevents file descriptor leak
                                // (DriveService.resumeUpload already closes it on success paths,
                                //  but if session expired and freshStream fails to open, it would leak)
                                try { inputStream.close() } catch (_: Exception) { }
                            }
                        } else null
                    } else {
                        // ============ SMALL FILE: STREAM UPLOAD (no temp file copy) ============
                        val inputStream = applicationContext.contentResolver.openInputStream(item.uri)
                        if (inputStream != null) {
                            try {
                                if (existingDriveFileId != null) {
                                    // UPDATE existing file
                                    setForeground(createForegroundInfo(AppStrings.notifUpdating(fileName), currentFileIndex, totalFilesToUpload))
                                    driveService.updateFileStream(existingDriveFileId, inputStream, fileSize, mimeType)
                                } else {
                                    // CREATE new file
                                    setForeground(createForegroundInfo(AppStrings.notifUploading(fileName), currentFileIndex, totalFilesToUpload))
                                    driveService.uploadFileStream(inputStream, fileName, fileSize, mimeType, remoteFolderId)
                                }
                            } finally {
                                try { inputStream.close() } catch (_: Exception) { }
                            }
                        } else null
                    }
                    
                    // ============ POST-UPLOAD LOGIC (same for both paths) ============
                    if (fileId != null) {
                        // Delete any old log entry for this file (prevent duplicates)
                        logDao.deleteLogByPath(filePath)
                        
                        logDao.insertLog(UploadLog(
                            fileName = fileName,
                            filePath = filePath,
                            folderName = baseFolderName,
                            fileSize = fileSize,
                            lastModified = lastModified,
                            status = UploadStatus.SUCCESS,
                            driveFileId = fileId
                        ))
                        success++
                        
                        // Auto-delete is SKIPPED for freshly uploaded files.
                        // On the NEXT backup cycle, the file will be verified against
                        // real Drive API data (size + MD5) before any deletion.
                        // This prevents data loss if the upload was corrupt or incomplete.
                        
                    } else {
                        // Upload failed - check network immediately with strict ping
                        // Don't waste time on multiple retries if network is genuinely down or flaking
                        if (!isInternetReachable()) {
                            // Network is down or blinked - pause IMMEDIATELY
                            setForeground(createForegroundInfo(AppStrings.notifPauseText))
                            return Pair(-1, -1) // Signal to retry later
                        }
                        
                        // Network is up but upload still failed - log and continue
                        // (might be Drive issue, file issue, etc.)
                        logDao.insertLog(UploadLog(
                            fileName = fileName,
                            filePath = filePath,
                            folderName = baseFolderName,
                            fileSize = fileSize,
                            lastModified = lastModified,
                            status = UploadStatus.FAILED,
                            errorMessage = "Gagal menyimpan ke Drive. Coba lagi."
                        ))
                        failed++
                    }
                } catch (e: java.util.concurrent.CancellationException) {
                    // CRITICAL: WorkManager is asking us to stop (e.g. constraints lost)
                    // We must RETHROW this to stop immediately
                    throw e
                } catch (e: Exception) {
                    e.printStackTrace()
                    
                    // Check if exception was caused by network going down (strict ping)
                    if (!isInternetReachable()) {
                        // Network is down or blinked - pause backup instead of counting as failed
                        setForeground(createForegroundInfo(AppStrings.notifPauseText))
                        return Pair(-1, -1) // Signal to retry later
                    }
                    
                    // Network is up but file processing failed - log to history and continue
                    try {
                        logDao.insertLog(UploadLog(
                            fileName = itemName,
                            filePath = item.uri.toString(),
                            folderName = baseFolderName,
                            fileSize = item.length(),
                            lastModified = item.lastModified(),
                            status = UploadStatus.FAILED,
                            errorMessage = e.message?.take(200) ?: "Terjadi kesalahan"
                        ))
                    } catch (ignored: Exception) {
                        // If logging fails, just continue
                    }
                    failed++
                }
            }
        }
        return Pair(success, failed)
    }
    
    // Check and perform auto delete WITH SAFETY CHECK
    private fun checkAndAutoDelete(
        file: DocumentFile, 
        autoDeleteAge: Long,
        autoDeleteEnabledAt: Long,
        autoDeleteApplyPrevious: Boolean,
        driveFileInfo: DriveService.DriveFileInfo?,
        localFileSize: Long,
        safetyCheckEnabled: Boolean,
        uploadTimestamp: Long
    ) {
        if (autoDeleteAge == 0L) return
        
        // "Immediately" (1L) is no longer supported for SaaS safety.
        // Minimum grace period is 1 day. Treat legacy 1L as disabled.
        if (autoDeleteAge == 1L) return
        
        // Skip files uploaded BEFORE auto-delete was first activated,
        // UNLESS user explicitly checked "apply to previous files".
        if (!autoDeleteApplyPrevious && autoDeleteEnabledAt > 0L && uploadTimestamp < autoDeleteEnabledAt) return
        
        // Calculate age based on UPLOAD TIME, not file modification time.
        // This ensures "7 days" means "7 days after backup", not "7 days after file was created".
        val timeSinceUpload = System.currentTimeMillis() - uploadTimestamp
        
        if (timeSinceUpload > autoDeleteAge) {
            // ============ SAFETY CHECK VERIFICATION ============
            if (safetyCheckEnabled && driveFileInfo != null) {
                // Verify size
                if (driveFileInfo.size != localFileSize) {
                    // Size mismatch - DO NOT DELETE
                    return
                }
                
                // Verify MD5 (if available from Drive)
                if (driveFileInfo.md5Checksum != null) {
                    val localMd5 = calculateMd5(file)
                    if (localMd5 == null) {
                        // Could not compute local MD5 (file busy, SAF error) - DO NOT DELETE (fail-safe)
                        return
                    }
                    if (localMd5 != driveFileInfo.md5Checksum) {
                        // MD5 mismatch - DO NOT DELETE
                        return
                    }
                }
            }
            
            // All checks passed (or safety check disabled) - SAFE DELETE
            try {
                file.delete()
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
    
    // Calculate MD5 hash of a file
    private fun calculateMd5(file: DocumentFile): String? {
        return try {
            val inputStream = applicationContext.contentResolver.openInputStream(file.uri)
            inputStream?.use { stream ->
                val md = MessageDigest.getInstance("MD5")
                val buffer = ByteArray(8192)
                var bytesRead: Int
                while (stream.read(buffer).also { bytesRead = it } != -1) {
                    md.update(buffer, 0, bytesRead)
                }
                md.digest().joinToString("") { "%02x".format(it) }
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    private fun showCompletionNotification(success: Int, failed: Int) {
        val id = "backup_complete_channel"
        val title = if (failed == 0) AppStrings.notifCompleteTitle else AppStrings.notifCompleteWithErrorTitle
        val text = if (failed == 0) AppStrings.notifCompleteText(success) else AppStrings.notifCompleteWithErrorText(success, failed)

        val notification = NotificationCompat.Builder(applicationContext, id)
            .setContentTitle(title)
            .setContentText(text)
            .setSmallIcon(if (failed == 0) R.drawable.ic_check_circle else R.drawable.ic_warning)
            .setAutoCancel(true)
            .build()

        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(2, notification)
    }
    
    private fun showPausedNotification(successSoFar: Int, failedSoFar: Int) {
        val id = "backup_paused_channel"
        val title = AppStrings.notifPauseTitle
        val text = if (successSoFar > 0 || failedSoFar > 0) {
            AppStrings.notifWaitingNetWithProgress(successSoFar, failedSoFar)
        } else {
            AppStrings.notifWaitingNet
        }

        val notification = NotificationCompat.Builder(applicationContext, id)
            .setContentTitle(title)
            .setContentText(text)
            .setSmallIcon(R.drawable.ic_notification_upload)
            .setAutoCancel(true)
            .build()

        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(3, notification)
    }

    // ============ SUPER SECURE FOLDER CACHE SYSTEM ============
    // Prevents duplicate folders in ALL scenarios:
    // - Network errors
    // - Force stop
    // - Drive sync delays
    // - App reinstall
    // - User renames/moves folder in Drive
    // - User deletes folder from Drive
    
    companion object {
        // appProperties key/value used to tag the root folder in Drive
        // This is invisible to the user and survives rename/move
        private const val APP_PROPERTY_KEY = "app"
        private const val APP_PROPERTY_VALUE = "DriveAutoBackup"
    }

    private data class SourceFolderRoute(
        val remoteFolderName: String,
        val logFolderName: String
    )

    private data class SourceFolderContext(
        val folder: BackupFolder,
        val leafName: String,
        val readablePath: String,
        val pathSegments: List<String>,
        val rootLabel: String
    )

    private fun buildSourceFolderRoutes(folders: List<BackupFolder>): Map<String, SourceFolderRoute> {
        val contexts = folders.map { buildSourceFolderContext(it) }
        val contextsByUri = contexts.associateBy { it.folder.uriString }
        val routes = mutableMapOf<String, SourceFolderRoute>()

        contexts.groupBy { it.leafName }.forEach { (_, group) ->
            if (group.size == 1) {
                val context = group.first()
                routes[context.folder.uriString] = SourceFolderRoute(
                    remoteFolderName = context.leafName,
                    logFolderName = context.folder.name.ifBlank { context.readablePath }
                )
                return@forEach
            }

            val uniqueRemoteNames = buildDisambiguatedRemoteNames(group)
            group.forEach { context ->
                routes[context.folder.uriString] = SourceFolderRoute(
                    remoteFolderName = uniqueRemoteNames.getValue(context.folder.uriString),
                    logFolderName = context.readablePath
                )
            }
        }

        return ensureUniqueRemoteFolderNames(routes, contextsByUri)
    }

    private fun buildSourceFolderContext(folder: BackupFolder): SourceFolderContext {
        val rawPath = Uri.parse(folder.uriString).lastPathSegment.orEmpty()
        val readablePath = when {
            rawPath == "home:" -> "Documents"
            rawPath.startsWith("home:") -> "Documents/${rawPath.removePrefix("home:")}"
            rawPath.startsWith("primary:") -> rawPath.removePrefix("primary:")
            rawPath.contains(":") -> rawPath.replace(":", "/")
            rawPath.isNotBlank() -> rawPath
            else -> folder.name
        }
            .trim('/')
            .ifBlank { folder.name.ifBlank { "Folder" } }

        val pathSegments = readablePath
            .split("/")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .ifEmpty { listOf(folder.name.ifBlank { "Folder" }) }

        val leafName = pathSegments.last().ifBlank { folder.name.ifBlank { "Folder" } }
        val rootLabel = when {
            rawPath == "home:" || rawPath.startsWith("home:") -> "Documents"
            rawPath.startsWith("primary:") -> "Primary"
            rawPath.contains(":") -> rawPath.substringBefore(":").replaceFirstChar { firstChar ->
                if (firstChar.isLowerCase()) firstChar.uppercase() else firstChar.toString()
            }
            else -> pathSegments.first()
        }

        return SourceFolderContext(
            folder = folder,
            leafName = leafName,
            readablePath = readablePath,
            pathSegments = pathSegments,
            rootLabel = rootLabel
        )
    }

    private fun buildDisambiguatedRemoteNames(group: List<SourceFolderContext>): Map<String, String> {
        val maxDepth = group.maxOf { maxOf(1, it.pathSegments.size - 1) }

        for (depth in 1..maxDepth) {
            val candidates = group.associate { context ->
                context.folder.uriString to buildDisambiguatedFolderName(context, depth)
            }

            if (candidates.values.distinct().size == group.size) {
                return candidates
            }
        }

        return group.associate { context ->
            val baseName = buildDisambiguatedFolderName(context, maxDepth)
            context.folder.uriString to "$baseName [${buildStableFolderSuffix(context.folder.uriString)}]"
        }
    }

    private fun buildDisambiguatedFolderName(context: SourceFolderContext, depth: Int): String {
        val ancestors = context.pathSegments.dropLast(1)
        val suffix = if (ancestors.isNotEmpty()) {
            ancestors.takeLast(depth.coerceAtMost(ancestors.size)).joinToString(" > ")
        } else {
            context.rootLabel
        }

        return if (suffix.isBlank() || suffix.equals(context.leafName, ignoreCase = true)) {
            context.leafName
        } else {
            "${context.leafName} ($suffix)"
        }
    }

    private fun buildStableFolderSuffix(value: String): String {
        val digest = MessageDigest.getInstance("MD5")
            .digest(value.toByteArray(Charsets.UTF_8))

        return digest.joinToString("") { "%02x".format(it) }.take(6)
    }

    private fun ensureUniqueRemoteFolderNames(
        routes: Map<String, SourceFolderRoute>,
        contextsByUri: Map<String, SourceFolderContext>
    ): Map<String, SourceFolderRoute> {
        val resolvedRoutes = routes.toMutableMap()
        var hasDuplicates: Boolean

        do {
            hasDuplicates = false

            resolvedRoutes.entries
                .groupBy { it.value.remoteFolderName }
                .values
                .filter { it.size > 1 }
                .forEach { duplicates ->
                    hasDuplicates = true

                    duplicates.forEach { entry ->
                        val context = contextsByUri[entry.key]
                        val stableName = context?.let {
                            "${entry.value.remoteFolderName} [${buildStableFolderSuffix(it.folder.uriString)}]"
                        } ?: "${entry.value.remoteFolderName} [${buildStableFolderSuffix(entry.key)}]"

                        resolvedRoutes[entry.key] = entry.value.copy(remoteFolderName = stableName)
                    }
                }
        } while (hasDuplicates)

        return resolvedRoutes
    }
    
    /**
     * Get or create root folder with ID-BASED verification + appProperties fallback.
     * 
     * Flow (4 steps, each more expensive than the last):
     * 1. Check local cache → verify by ID (not by name!) → survives rename & move
     * 2. Search by appProperties → finds folder even after rename (reinstall safe)
     * 3. Search by name (legacy fallback) → tag with appProperties for next time
     * 4. Create new folder + tag with appProperties + cache ID
     */
    private suspend fun getOrCreateRootFolder(name: String): String? {
        val cachePath = "root/$name"
        val FIVE_MINUTES = 5 * 60 * 1000L
        
        // ============ STEP 1: CHECK LOCAL CACHE ============
        val cached = folderCacheDao.getByPath(cachePath)
        
        if (cached != null) {
            val timeSinceCreated = System.currentTimeMillis() - cached.createdAt
            
            // GRACE PERIOD: < 5 MINUTES → trust the cache
            if (timeSinceCreated < FIVE_MINUTES) {
                return cached.driveId
            }
            
            // > 5 MINUTES: VERIFY BY ID (not by name!)
            // This is the key change — folder survives rename & move
            when (val verifyResult = driveService.verifyFolderById(cached.driveId)) {
                is DriveService.FolderSearchResult.Found -> {
                    // Folder still exists (even if renamed/moved) → use it
                    return verifyResult.folderId
                }
                is DriveService.FolderSearchResult.NotFound -> {
                    // Folder trashed or deleted → clear cache, continue to step 2
                    folderCacheDao.deleteByPath(cachePath)
                }
                is DriveService.FolderSearchResult.Error -> {
                    // Network error → use cached ID (safer than creating duplicate)
                    return cached.driveId
                }
            }
        }
        
        // ============ STEP 2: SEARCH BY APP PROPERTIES ============
        // Handles reinstall + rename scenario (ID lost but appProperties survives)
        when (val appPropResult = driveService.searchFolderByAppProperty(APP_PROPERTY_KEY, APP_PROPERTY_VALUE)) {
            is DriveService.FolderSearchResult.Found -> {
                // Found via appProperties! Cache and use
                folderCacheDao.insert(FolderCache(cachePath, appPropResult.folderId))
                return appPropResult.folderId
            }
            is DriveService.FolderSearchResult.NotFound -> {
                // Not found via appProperties, continue to step 3
            }
            is DriveService.FolderSearchResult.Error -> {
                // Network error → cannot safely continue
                return null
            }
        }
        
        // ============ STEP 3: SEARCH BY NAME (LEGACY FALLBACK) ============
        // For existing users who haven't been tagged with appProperties yet
        when (val nameResult = driveService.searchFolderSafe(name, null)) {
            is DriveService.FolderSearchResult.Found -> {
                // Found by name → tag with appProperties for future lookups + cache
                driveService.tagFolderWithAppProperty(nameResult.folderId, APP_PROPERTY_KEY, APP_PROPERTY_VALUE)
                folderCacheDao.insert(FolderCache(cachePath, nameResult.folderId))
                return nameResult.folderId
            }
            is DriveService.FolderSearchResult.NotFound -> {
                // Continue to step 4
            }
            is DriveService.FolderSearchResult.Error -> {
                // Network error → cannot safely continue
                return null
            }
        }
        
        // ============ STEP 4: CREATE NEW FOLDER ============
        // Brand new user or folder was deleted from Drive
        val folderId = driveService.createFolder(name, null, mapOf(APP_PROPERTY_KEY to APP_PROPERTY_VALUE))
        if (folderId != null) {
            folderCacheDao.insert(FolderCache(cachePath, folderId))
        }
        return folderId
    }

    private suspend fun getOrCreateSubFolder(name: String, parentId: String): String? {
        val cachePath = "$parentId/$name"
        return getOrCreateFolderWithCache(name, parentId, cachePath)
    }
    
    /**
     * Smart folder get/create with local cache and GRACE PERIOD protection.
     * Used for SUBFOLDERS only (root folder has its own enhanced logic above).
     * 
     * Logic:
     * 1. Check local cache first (fast, survives force stop)
     * 2. If cached + created < 5 min ago → USE CACHED ID directly (no Drive check)
     * 3. If cached + created > 5 min ago → verify with Drive by name
     *    - Exists: use it ✓
     *    - Deleted by user: clear cache, create new ✓
     *    - Network error: use cached ID (safer than creating duplicate) ✓
     * 4. If not cached: search Drive
     *    - Found: save to cache, use it ✓
     *    - Not found: create new, save to cache ✓
     *    - Network error: skip (don't create = no duplicate) ✓
     */
    private suspend fun getOrCreateFolderWithCache(
        name: String, 
        parentId: String?, 
        cachePath: String
    ): String? {
        val FIVE_MINUTES = 5 * 60 * 1000L
        
        // ============ STEP 1: CHECK LOCAL CACHE ============
        val cached = folderCacheDao.getByPath(cachePath)
        
        if (cached != null) {
            val timeSinceCreated = System.currentTimeMillis() - cached.createdAt
            
            // ============ GRACE PERIOD: < 5 MINUTES ============
            if (timeSinceCreated < FIVE_MINUTES) {
                // Recently created - TRUST THE CACHE!
                // No need to verify with Drive (handles sync delay)
                return cached.driveId
            }
            
            // ============ > 5 MINUTES: VERIFY WITH DRIVE ============
            // User might have deleted the folder manually
            return when (val verifyResult = driveService.searchFolderSafe(name, parentId)) {
                is DriveService.FolderSearchResult.Found -> {
                    // Folder exists - use cached ID (should match, but use Drive's response)
                    if (verifyResult.folderId != cached.driveId) {
                        // ID changed somehow? Update cache
                        folderCacheDao.insert(FolderCache(cachePath, verifyResult.folderId))
                    }
                    verifyResult.folderId
                }
                is DriveService.FolderSearchResult.NotFound -> {
                    // User deleted folder from Drive - clear cache, create new
                    folderCacheDao.deleteByPath(cachePath)
                    createAndCacheFolder(name, parentId, cachePath)
                }
                is DriveService.FolderSearchResult.Error -> {
                    // Network error - USE CACHED ID (safer than creating duplicate!)
                    cached.driveId
                }
            }
        }
        
        // ============ STEP 2: NOT IN CACHE - SEARCH DRIVE ============
        return when (val searchResult = driveService.searchFolderSafe(name, parentId)) {
            is DriveService.FolderSearchResult.Found -> {
                // Folder exists in Drive - save to cache for next time
                folderCacheDao.insert(FolderCache(cachePath, searchResult.folderId))
                searchResult.folderId
            }
            is DriveService.FolderSearchResult.NotFound -> {
                // Folder doesn't exist - create new and cache immediately
                createAndCacheFolder(name, parentId, cachePath)
            }
            is DriveService.FolderSearchResult.Error -> {
                // Network error - SKIP (don't create = no duplicate)
                null
            }
        }
    }
    
    /**
     * Create subfolder and immediately cache the ID.
     */
    private suspend fun createAndCacheFolder(
        name: String, 
        parentId: String?, 
        cachePath: String
    ): String? {
        val folderId = driveService.createFolder(name, parentId)
        if (folderId != null) {
            // IMMEDIATELY save to cache - survives force stop!
            folderCacheDao.insert(FolderCache(cachePath, folderId))
        }
        return folderId
    }

    private fun copyToTempFile(uri: Uri, name: String): File? {
        try {
            // Use dedicated subfolder for backup temp files (easier cleanup)
            val tempDir = File(applicationContext.cacheDir, "backup_temp")
            if (!tempDir.exists()) tempDir.mkdirs()
            
            val inputStream: InputStream? = applicationContext.contentResolver.openInputStream(uri)
            val tempFile = File(tempDir, name)
            val outputStream = FileOutputStream(tempFile)
            inputStream?.use { input ->
                outputStream.use { output ->
                    input.copyTo(output)
                }
            }
            return tempFile
        } catch (e: Exception) {
            e.printStackTrace()
            return null
        }
    }
    
    // Cleanup all temp files from previous backups (crash recovery)
    private fun cleanupTempFiles() {
        try {
            val tempDir = File(applicationContext.cacheDir, "backup_temp")
            if (tempDir.exists() && tempDir.isDirectory) {
                val files = tempDir.listFiles()
                var deletedCount = 0
                var deletedSize = 0L
                files?.forEach { file ->
                    deletedSize += file.length()
                    if (file.delete()) deletedCount++
                }
                if (deletedCount > 0) {
                    android.util.Log.d("BackupWorker", "Cleaned up $deletedCount temp files (${deletedSize / 1024} KB)")
                }
            }
            
            // Also cleanup legacy temp files in cache root (from before this fix)
            // These are image/video files directly in cacheDir
            val legacyTempFiles = applicationContext.cacheDir.listFiles { file ->
                // Only delete media files that look like backup temp files
                val ext = file.extension.lowercase()
                file.isFile && (ext in listOf("jpg", "jpeg", "png", "gif", "webp", "mp4", "mov", "avi", "mkv", "3gp", "mp3", "m4a", "wav", "pdf", "doc", "docx"))
            }
            var legacyDeleted = 0
            var legacySize = 0L
            legacyTempFiles?.forEach { file ->
                legacySize += file.length()
                if (file.delete()) legacyDeleted++
            }
            if (legacyDeleted > 0) {
                android.util.Log.d("BackupWorker", "Cleaned up $legacyDeleted legacy temp files (${legacySize / 1024} KB)")
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    // Non-suspend notification builder — safe to call from progress callbacks (lambdas)
    // Returns Notification directly instead of ForegroundInfo
    private fun createProgressNotification(progress: String, current: Int, total: Int): Notification {
        val id = "backup_channel"
        val title = AppStrings.notifProgressTitle
        // Channel already created in ensureNotificationChannels() — no need to create here
        
        val bigTextStyle = NotificationCompat.BigTextStyle()
            .setBigContentTitle(title)
            .bigText(progress)
        
        return NotificationCompat.Builder(applicationContext, id)
            .setContentTitle(title)
            .setContentText(progress)
            .setStyle(bigTextStyle)
            .setSmallIcon(R.drawable.ic_notification_upload)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setProgress(total, current, false)
            .setSubText("$current%")
            .build()
    }

    private fun createForegroundInfo(progress: String, current: Int = 0, total: Int = 0): ForegroundInfo {
        val id = "backup_channel"
        val title = AppStrings.notifProgressTitle
        // Channel already created in ensureNotificationChannels() — no need to create here
        
        val builder = NotificationCompat.Builder(applicationContext, id)
            .setContentTitle(title)
            .setTicker(title)
            .setSmallIcon(R.drawable.ic_notification_upload)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
        
        if (total > 0) {
            val bigTextStyle = NotificationCompat.BigTextStyle()
                .setBigContentTitle(title)
                .bigText(progress)
            
            builder.setStyle(bigTextStyle)
            builder.setContentText(progress)
            builder.setProgress(total, current, false)
            builder.setSubText(AppStrings.notifProgressCounter(current, total))
        } else {
            builder.setContentText(progress)
            builder.setProgress(0, 0, true) // Indeterminate progress
        }
        
        return ForegroundInfo(1, builder.build())
    }
    
    // Create all notification channels once per Worker run (Android O+)
    private fun ensureNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(
                NotificationChannel("backup_channel", AppStrings.notifChannelName, NotificationManager.IMPORTANCE_LOW)
            )
            manager.createNotificationChannel(
                NotificationChannel("backup_complete_channel", AppStrings.notifChannelComplete, NotificationManager.IMPORTANCE_DEFAULT)
            )
            manager.createNotificationChannel(
                NotificationChannel("backup_paused_channel", AppStrings.notifChannelPaused, NotificationManager.IMPORTANCE_DEFAULT)
            )
        }
    }
    
    // Count files recursively for progress tracking (with filters for accuracy)
private fun countFilesRecursive(
    docDir: DocumentFile,
    filterImages: Boolean = true,
    filterVideos: Boolean = true,
    filterDocuments: Boolean = true,
    filterAudio: Boolean = true,
    filterOthers: Boolean = true,
    minFileSize: Long = 0L,
    maxFileSize: Long = 0L
): Int {
    var count = 0
    for (item in docDir.listFiles()) {
        val itemName = item.name ?: continue
        if (itemName.startsWith(".")) continue
        if (item.isDirectory) {
            count += countFilesRecursive(item, filterImages, filterVideos, filterDocuments, filterAudio, filterOthers, minFileSize, maxFileSize)
        } else if (item.isFile) {
            // Apply same filters as processFolder
            val extension = itemName.substringAfterLast(".", "").lowercase()
            if (!FileTypeUtils.isExtensionAllowed(extension, filterImages, filterVideos, filterDocuments, filterAudio, filterOthers)) continue
            val fileSize = item.length()
            if (minFileSize > 0 && fileSize < minFileSize) continue
            if (maxFileSize > 0 && fileSize > maxFileSize) continue
            count++
        }
    }
    return count
}
    
    // ============ CONDITION CHECK HELPERS ============
    
    // Check if network has VALIDATED internet access (not just interface exists)
    private fun isNetworkAvailable(): Boolean {
        val connectivityManager = applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
        
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val network = connectivityManager.activeNetwork ?: return false
            val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
            // NET_CAPABILITY_VALIDATED = Android has tested and confirmed internet works
            // NET_CAPABILITY_INTERNET = only means network CAN access internet (interface exists)
            capabilities.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        } else {
            @Suppress("DEPRECATION")
            val networkInfo = connectivityManager.activeNetworkInfo
            networkInfo != null && networkInfo.isConnected
        }
    }
    
    // Secondary strict network check for "blinks" by pinging Google directly
    private fun isInternetReachable(): Boolean {
        // If basic network connection is not even present, don't waste time pinging
        if (!isNetworkAvailable()) return false
        
        return try {
            val url = java.net.URL("https://www.googleapis.com")
            val connection = url.openConnection() as java.net.HttpURLConnection
            connection.connectTimeout = 2000
            connection.readTimeout = 2000
            connection.requestMethod = "HEAD"
            connection.responseCode in 200..399
        } catch (e: Exception) {
            false
        }
    }
    
    private fun isConnectedToWiFi(): Boolean {
        val connectivityManager = applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager
        
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val network = connectivityManager.activeNetwork ?: return false
            val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
            capabilities.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI)
        } else {
            @Suppress("DEPRECATION")
            val networkInfo = connectivityManager.activeNetworkInfo
            networkInfo != null && networkInfo.isConnected && networkInfo.type == android.net.ConnectivityManager.TYPE_WIFI
        }
    }
    
    private fun isCharging(): Boolean {
        val batteryManager = applicationContext.getSystemService(Context.BATTERY_SERVICE) as android.os.BatteryManager
        return batteryManager.isCharging
    }
    
}
