package com.nan.driveautobackup.ui.dashboard

import android.app.Application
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

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val application: Application,
    private val authRepository: AuthRepository,
    private val logDao: UploadLogDao,
    private val driveService: DriveService,
    private val settingsRepository: com.nan.driveautobackup.data.repository.SettingsRepository
) : ViewModel() {

    private val workManager = WorkManager.getInstance(application)

    val recentLogs = logDao.getAllLogs()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val totalBackedUpFiles: StateFlow<Int> = logDao.getLogsByStatus(UploadStatus.SUCCESS)
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    val totalSizeBackedUp: StateFlow<Long> = logDao.getLogsByStatus(UploadStatus.SUCCESS)
        .map { logs -> logs.sumOf { it.fileSize } }
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0L)

    val lastBackupSuccessTime: StateFlow<Long?> = logDao.getLogsByStatus(UploadStatus.SUCCESS)
        .map { logs -> logs.maxByOrNull { it.timestamp }?.timestamp }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val backupWorkInfo: StateFlow<WorkInfo?> = workManager
        .getWorkInfosByTagFlow("backup_job")
        .map { list -> 
            // Return the one that is RUNNING, or if none, the first one
            list.find { it.state == WorkInfo.State.RUNNING } ?: list.firstOrNull() 
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)
        
    val isBackupRunning: StateFlow<Boolean> = backupWorkInfo
        .map { it?.state == WorkInfo.State.RUNNING }
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)
        
    val backupInterval: StateFlow<Long> = settingsRepository.backupIntervalFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, 360L) // Default 6 hours
    
    // Last time BackupWorker ran (for accurate "Backup berikutnya" calculation)
    val lastJobRunTime: StateFlow<Long> = settingsRepository.lastJobRunTimeFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0L)
    
    // Auto-delete age settings (for debugging/display)
    val autoDeleteAge: StateFlow<Long> = settingsRepository.autoDeleteFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0L)
    
    // Auto-delete activation timestamp (for debugging/display)
    val autoDeleteEnabledAt: StateFlow<Long> = settingsRepository.autoDeleteEnabledAtFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0L)
    
    // Whether auto-delete applies to files uploaded before activation
    val autoDeleteApplyPrevious: StateFlow<Boolean> = settingsRepository.autoDeleteApplyPreviousFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)
    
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
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)
    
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

    fun triggerBackup() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val backupRequest = OneTimeWorkRequestBuilder<BackupWorker>()
            .setConstraints(constraints)
            .addTag("backup_job")
            .setBackoffCriteria(
                androidx.work.BackoffPolicy.LINEAR,
                15, java.util.concurrent.TimeUnit.SECONDS
            )
            .build()

        workManager.enqueueUniqueWork(
            "manual_backup",
            ExistingWorkPolicy.KEEP,  // If already running/queued, ignore new request
            backupRequest
        )
    }

    fun signOut() {
        // Handled in AuthViewModel mostly, but good to have ref if needed
    }
}
