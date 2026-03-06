package com.nan.driveautobackup.ui.account

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nan.driveautobackup.data.local.UploadLog
import com.nan.driveautobackup.data.local.UploadLogDao
import com.nan.driveautobackup.data.remote.DriveService
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Lightweight ViewModel for AccountScreen.
 * Provides only the stats and storage quota that AccountScreen needs,
 * without requiring DashboardViewModel to stay active.
 */
@HiltViewModel
class AccountViewModel @Inject constructor(
    private val logDao: UploadLogDao,
    private val driveService: DriveService
) : ViewModel() {
    
    val totalBackedUpFiles: StateFlow<Int> = logDao.getSuccessCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)
    
    val totalSizeBackedUp: StateFlow<Long> = logDao.getSuccessTotalSize()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0L)
    
    val recentLogs: StateFlow<List<UploadLog>> = logDao.getRecentLogs(50)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    
    // Storage quota from Google Drive
    private val _storageQuota = MutableStateFlow<DriveService.StorageQuota?>(null)
    val storageQuota: StateFlow<DriveService.StorageQuota?> = _storageQuota.asStateFlow()
    
    private var lastQuotaFetchTime = 0L
    private val QUOTA_CACHE_TTL = 5 * 60 * 1000L  // 5 minutes TTL
    
    init {
        viewModelScope.launch {
            kotlinx.coroutines.delay(300)
            loadStorageQuota()
        }
    }
    
    fun loadStorageQuota() {
        val now = System.currentTimeMillis()
        if (_storageQuota.value != null && (now - lastQuotaFetchTime) < QUOTA_CACHE_TTL) return
        
        viewModelScope.launch {
            _storageQuota.value = driveService.getStorageQuota()
            lastQuotaFetchTime = System.currentTimeMillis()
        }
    }
}
