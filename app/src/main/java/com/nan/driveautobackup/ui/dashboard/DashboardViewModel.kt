package com.nan.driveautobackup.ui.dashboard

import android.app.Application
import androidx.core.net.toUri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import com.nan.driveautobackup.data.local.UploadLog
import com.nan.driveautobackup.data.local.UploadLogDao
import com.nan.driveautobackup.data.local.UploadStatus
import com.nan.driveautobackup.data.remote.DriveService
import com.nan.driveautobackup.data.repository.AuthRepository
import com.nan.driveautobackup.util.BatteryOptimizationHelper
import com.nan.driveautobackup.worker.BackupWorker
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.ensureActive

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val application: Application,
    val control: com.nan.driveautobackup.worker.BackupControl,
    private val folders: com.nan.driveautobackup.data.local.BackupFolderDao,
    private val sync: com.nan.driveautobackup.data.local.SyncDao,
    private val authRepository: AuthRepository,
    private val logDao: UploadLogDao,
    private val driveService: DriveService,
    private val settingsRepository: com.nan.driveautobackup.data.repository.SettingsRepository
) : ViewModel() {

    private val workManager = WorkManager.getInstance(application)

    // SQL aggregate queries — no in-memory loading of all logs
    val recentLogs = logDao.getRecentLogs(50)
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val totalBackedUpFiles: StateFlow<Int> = logDao.getSuccessCount()
        .stateIn(viewModelScope, SharingStarted.Lazily, 0)

    val totalSizeBackedUp: StateFlow<Long> = logDao.getSuccessTotalSize()
        .stateIn(viewModelScope, SharingStarted.Lazily, 0L)

    val lastBackupSuccessTime: StateFlow<Long?> = logDao.lastVerified()
        .stateIn(viewModelScope, SharingStarted.Lazily, null)

    val backupWorkInfo: StateFlow<WorkInfo?> = workManager
        .getWorkInfosByTagFlow("backup_job")
        .map { list -> 
            // Return the one that is RUNNING, or if none, the first one
            list.find { it.state == WorkInfo.State.RUNNING } ?: list.firstOrNull() 
        }
        .stateIn(viewModelScope, SharingStarted.Lazily, null)
        
    val isBackupRunning: StateFlow<Boolean> = backupWorkInfo
        .map { it?.state == WorkInfo.State.RUNNING }
        .stateIn(viewModelScope, SharingStarted.Lazily, false)
        
    val manualPending = workManager.getWorkInfosForUniqueWorkFlow("manual_backup")
        .map { items -> items.any { !it.state.isFinished } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val nextRun = workManager.getWorkInfosForUniqueWorkFlow(com.nan.driveautobackup.worker.BackupScheduler.UNIQUE_WORK_NAME)
        .map { infos -> infos.firstOrNull { it.state == WorkInfo.State.ENQUEUED }
            ?.nextScheduleTimeMillis?.takeIf { it > 0 && it < Long.MAX_VALUE } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val backupInterval: StateFlow<Long> = settingsRepository.backupIntervalFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, 360L) // Default 6 hours
    
    // Last time BackupWorker ran (for accurate "Backup berikutnya" calculation)
    val lastJobRunTime: StateFlow<Long> = settingsRepository.lastJobRunTimeFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, 0L)
    
    // Auto-delete age settings (for debugging/display)
    val autoDeleteAge: StateFlow<Long> = settingsRepository.autoDeleteFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, 0L)
    
    // Auto-delete activation timestamp (for debugging/display)
    val autoDeleteEnabledAt: StateFlow<Long> = settingsRepository.autoDeleteEnabledAtFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, 0L)
    
    // Whether auto-delete applies to files uploaded before activation
    val autoDeleteApplyPrevious: StateFlow<Boolean> = settingsRepository.autoDeleteApplyPreviousFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, false)
    
    // Storage quota from Google Drive
    private val _storageQuota = MutableStateFlow<DriveService.StorageQuota?>(null)
    val storageQuota: StateFlow<DriveService.StorageQuota?> = _storageQuota.asStateFlow()
    
    // Cache control for storageQuota - avoid unnecessary API calls
    private var lastQuotaFetchTime = 0L
    private val QUOTA_CACHE_TTL = 5 * 60 * 1000L  // 5 minutes TTL
    
    // ============ BATTERY OPTIMIZATION ============
    // Check if app is being battery optimized (restricted from background)
    private val _isBatteryOptimized = MutableStateFlow(false)
    val isBatteryOptimized: StateFlow<Boolean> = _isBatteryOptimized.asStateFlow()
    
    // User dismissed the battery optimization warning card
    val isBatteryCardDismissed: StateFlow<Boolean> = settingsRepository.batteryOptimizationDismissedFlow
        .stateIn(viewModelScope, SharingStarted.Lazily, false)
    
    init {
        // Delay storage quota fetch to let UI render first (eliminates first-load jank)
        viewModelScope.launch {
            kotlinx.coroutines.delay(500)
            loadStorageQuota()
        }
        
        // Check battery optimization status
        checkBatteryOptimization()
    }
    
    /**
     * Check if app is being battery optimized.
     * This is called on init and can be called again to refresh status.
     */
    fun checkBatteryOptimization() {
        _isBatteryOptimized.value = BatteryOptimizationHelper.isBatteryOptimized(application)
    }
    
    /**
     * Dismiss the battery optimization warning card.
     * User chose to not be reminded again.
     */
    fun dismissBatteryOptimizationCard() {
        viewModelScope.launch {
            settingsRepository.setBatteryOptimizationDismissed(true)
        }
    }
    
    fun loadStorageQuota() {
        val now = System.currentTimeMillis()
        
        // Skip if cache is still valid (but always fetch on first load when value is null)
        if (_storageQuota.value != null && (now - lastQuotaFetchTime) < QUOTA_CACHE_TTL) {
            return
        }
        
        viewModelScope.launch {
            _storageQuota.value = driveService.getStorageQuota()
            lastQuotaFetchTime = System.currentTimeMillis()
        }
    }

    val rules = folders.getAllFolders().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    fun history(filter: String?, page: Int) = logDao.page(filter, 51, page * 50)

    fun restore(eventId: Long, uri: android.net.Uri) {
        viewModelScope.launch {
            android.widget.Toast.makeText(application, "Menyiapkan salinan…", android.widget.Toast.LENGTH_SHORT).show()
            val result = try {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    control.lock.withLock {
                        val log = requireNotNull(logDao.event(eventId))
                        val id = requireNotNull(log.driveFileId)
                        val proof = requireNotNull(sync.byId(id))
                        require(proof.verifiedAt == log.timestamp && proof.path == log.filePath)
                        require(control.bind(requireNotNull(driveService.owner())) && !control.signingOut)
                        val api = driveService.api()
                        val file = requireNotNull(api.get(id))
                        require(file.sha == proof.sha256 && file.size == proof.bytes)
                        require(uri.toString() != proof.path)
                        val sourceUri = proof.path.toUri()
                        if (sourceUri.authority == uri.authority && android.provider.DocumentsContract.isDocumentUri(application, uri)) {
                            require(android.provider.DocumentsContract.getDocumentId(sourceUri) !=
                                android.provider.DocumentsContract.getDocumentId(uri))
                        }
                        val job = coroutineContext
                        val hash = requireNotNull(application.contentResolver.openOutputStream(uri,"w")).use { output ->
                            api.download(id, output) {
                                job.ensureActive()
                                check(!control.signingOut)
                            }
                        }
                        require(file.matches(hash))
                        // Verify the saved copy too. A provider can accept writes and still truncate on close.
                        val saved = requireNotNull(application.contentResolver.openInputStream(uri)).use { input ->
                            com.nan.driveautobackup.worker.digest(input) {
                                job.ensureActive()
                                check(!control.signingOut)
                            }
                        }
                        require(saved == hash)
                    }
                }
                "Salinan selesai dan terverifikasi"
            } catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (_: Exception) { "Pemulihan gagal. Periksa koneksi dan hapus salinan yang tidak lengkap." }
            android.widget.Toast.makeText(application, result, android.widget.Toast.LENGTH_LONG).show()
        }
    }

    fun triggerBackup(only: UploadLog? = null) {
        if (control.signingOut) return
        if (only != null && (only.sourceUri.isNullOrBlank() || only.filePath.isBlank())) return
        if (only != null && (control.paused.value || isBackupRunning.value || manualPending.value)) {
            android.widget.Toast.makeText(application, "Lanjutkan atau tunggu backup saat ini selesai", android.widget.Toast.LENGTH_SHORT).show()
            return
        }
        val paused = control.paused.value
        control.resume()
        control.status.value = "Backup dalam antrean"
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val data = androidx.work.Data.Builder()
        if (only != null) {
            data.putString("retryPath", only.filePath)
            data.putString("retrySource", only.sourceUri)
            android.widget.Toast.makeText(application, "Mengantrekan pemeriksaan ulang", android.widget.Toast.LENGTH_SHORT).show()
        }
        val backupRequest = OneTimeWorkRequestBuilder<BackupWorker>()
            .setInputData(data.build())
            .setConstraints(constraints)
            .addTag("backup_job")
            .setBackoffCriteria(
                androidx.work.BackoffPolicy.EXPONENTIAL,
                15, java.util.concurrent.TimeUnit.SECONDS
            )
            .build()

        workManager.enqueueUniqueWork(
            "manual_backup",
            if (paused) ExistingWorkPolicy.REPLACE else ExistingWorkPolicy.KEEP,
            backupRequest
        )
    }

}
