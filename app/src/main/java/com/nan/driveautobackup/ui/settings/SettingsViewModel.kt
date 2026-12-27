package com.nan.driveautobackup.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nan.driveautobackup.data.repository.SettingsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val folderDao: com.nan.driveautobackup.data.local.BackupFolderDao,
    private val settingsRepository: SettingsRepository
) : ViewModel() {
    
    val wifiOnly = settingsRepository.wifiOnlyFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)
    
    val chargingOnly = settingsRepository.chargingOnlyFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)
    
    val notifications = settingsRepository.notificationsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)
    
    fun setWifiOnly(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setWifiOnly(enabled)
        }
    }
    
    fun setChargingOnly(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setChargingOnly(enabled)
        }
    }
    
    fun setNotifications(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setNotifications(enabled)
        }
    }
    
    // ============ FILE TYPE FILTERS ============
    val filterImages = settingsRepository.filterImagesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)
    
    val filterVideos = settingsRepository.filterVideosFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)
    
    val filterDocuments = settingsRepository.filterDocumentsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)
    
    val filterAudio = settingsRepository.filterAudioFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)
    
    val filterOthers = settingsRepository.filterOthersFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)
    
    fun filters(images: Boolean, videos: Boolean, docs: Boolean, audio: Boolean, others: Boolean) {
        viewModelScope.launch { settingsRepository.filters(images, videos, docs, audio, others) }
    }

    fun sizes(min: Long, max: Long) {
        viewModelScope.launch { settingsRepository.sizes(min, max) }
    }

    fun setFilterImages(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setFilterImages(enabled) }
    }
    
    fun setFilterVideos(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setFilterVideos(enabled) }
    }
    
    fun setFilterDocuments(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setFilterDocuments(enabled) }
    }
    
    fun setFilterAudio(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setFilterAudio(enabled) }
    }
    
    fun setFilterOthers(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setFilterOthers(enabled) }
    }
    
    // Helper for display text
    fun getFilterDisplayText(images: Boolean, videos: Boolean, documents: Boolean, audio: Boolean, others: Boolean): String {
        return settingsRepository.getFilterDisplayText(images, videos, documents, audio, others)
    }
    
    // ============ MINIMUM FILE SIZE ============
    val minFileSize = settingsRepository.minFileSizeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0L)
    
    fun setMinFileSize(sizeBytes: Long) {
        viewModelScope.launch { settingsRepository.setMinFileSize(sizeBytes) }
    }
    
    fun getMinFileSizeDisplayText(sizeBytes: Long): String {
        return settingsRepository.getMinFileSizeDisplayText(sizeBytes)
    }
    
    // ============ MAXIMUM FILE SIZE ============
    val maxFileSize = settingsRepository.maxFileSizeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0L)
    
    fun setMaxFileSize(sizeBytes: Long) {
        viewModelScope.launch { settingsRepository.setMaxFileSize(sizeBytes) }
    }
    
    fun getFileSizeFilterDisplayText(minBytes: Long, maxBytes: Long): String {
        return settingsRepository.getFileSizeFilterDisplayText(minBytes, maxBytes)
    }
    
    // ============ BACKUP INTERVAL ============
    val backupInterval = settingsRepository.backupIntervalFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 360L)
    
    fun setBackupInterval(minutes: Long) {
        viewModelScope.launch { settingsRepository.setBackupInterval(minutes) }
    }
    
    fun getBackupIntervalDisplayText(minutes: Long): String {
        return settingsRepository.getBackupIntervalDisplayText(minutes)
    }
    
    // ============ AUTO DELETE ============
    val autoDelete = settingsRepository.autoDeleteFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0L)
    
    val autoDeleteEnabledAt = settingsRepository.autoDeleteEnabledAtFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0L)
    
    val autoDeleteApplyPrevious = settingsRepository.autoDeleteApplyPreviousFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)
    
    fun disableAllDeletion() {
        viewModelScope.launch {
            folderDao.disableDeletion()
            settingsRepository.setAutoDelete(0L)
        }
    }

    fun setAutoDelete(ageMillis: Long, applyToPrevious: Boolean = false) {
        viewModelScope.launch { settingsRepository.setAutoDelete(ageMillis, applyToPrevious) }
    }
    
    fun getAutoDeleteDisplayText(ageMillis: Long): String {
        return settingsRepository.getAutoDeleteDisplayText(ageMillis)
    }
    
    // ============ SAFETY CHECK ============
    val safetyCheck = settingsRepository.safetyCheckFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)
    
    fun setSafetyCheck(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setSafetyCheck(enabled) }
    }
    
    // ============ LANGUAGE ============
    val language = settingsRepository.languageFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "id")
    
    fun setLanguage(langCode: String) {
        viewModelScope.launch { settingsRepository.setLanguage(langCode) }
    }
    
    /**
     * Suspend version that awaits the DataStore save.
     * Used by LanguageDialog to ensure the preference is saved BEFORE restarting the app.
     */
    suspend fun setLanguageAndWait(langCode: String) {
        settingsRepository.setLanguage(langCode)
    }
    
    // ============ THEME ============
    val theme = settingsRepository.themeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), "system")
    
    fun setTheme(mode: String) {
        viewModelScope.launch { settingsRepository.setTheme(mode) }
    }
}
