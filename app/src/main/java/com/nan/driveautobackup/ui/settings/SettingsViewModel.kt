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
    private val settingsRepository: SettingsRepository
) : ViewModel() {
    
    val wifiOnly = settingsRepository.wifiOnlyFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)
    
    val chargingOnly = settingsRepository.chargingOnlyFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)
    
    val notifications = settingsRepository.notificationsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)
    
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
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)
    
    val filterVideos = settingsRepository.filterVideosFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)
    
    val filterDocuments = settingsRepository.filterDocumentsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)
    
    val filterAudio = settingsRepository.filterAudioFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)
    
    val filterOthers = settingsRepository.filterOthersFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)
    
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
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0L)
    
    fun setMinFileSize(sizeBytes: Long) {
        viewModelScope.launch { settingsRepository.setMinFileSize(sizeBytes) }
    }
    
    fun getMinFileSizeDisplayText(sizeBytes: Long): String {
        return settingsRepository.getMinFileSizeDisplayText(sizeBytes)
    }
    
    // ============ MAXIMUM FILE SIZE ============
    val maxFileSize = settingsRepository.maxFileSizeFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0L)
    
    fun setMaxFileSize(sizeBytes: Long) {
        viewModelScope.launch { settingsRepository.setMaxFileSize(sizeBytes) }
    }
    
    fun getFileSizeFilterDisplayText(minBytes: Long, maxBytes: Long): String {
        return settingsRepository.getFileSizeFilterDisplayText(minBytes, maxBytes)
    }
    
    // ============ BACKUP INTERVAL ============
    val backupInterval = settingsRepository.backupIntervalFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, 360L)
    
    fun setBackupInterval(minutes: Long) {
        viewModelScope.launch { settingsRepository.setBackupInterval(minutes) }
    }
    
    fun getBackupIntervalDisplayText(minutes: Long): String {
        return settingsRepository.getBackupIntervalDisplayText(minutes)
    }
    
    // ============ AUTO DELETE ============
    val autoDelete = settingsRepository.autoDeleteFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0L)
    
    val autoDeleteEnabledAt = settingsRepository.autoDeleteEnabledAtFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0L)
    
    val autoDeleteApplyPrevious = settingsRepository.autoDeleteApplyPreviousFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, false)
    
    fun setAutoDelete(ageMillis: Long, applyToPrevious: Boolean = false) {
        viewModelScope.launch { settingsRepository.setAutoDelete(ageMillis, applyToPrevious) }
    }
    
    fun getAutoDeleteDisplayText(ageMillis: Long): String {
        return settingsRepository.getAutoDeleteDisplayText(ageMillis)
    }
    
    // ============ SAFETY CHECK ============
    val safetyCheck = settingsRepository.safetyCheckFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)
    
    fun setSafetyCheck(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setSafetyCheck(enabled) }
    }
    
    // ============ LANGUAGE ============
    val language = settingsRepository.languageFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, "id")
    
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
        .stateIn(viewModelScope, SharingStarted.Eagerly, "system")
    
    fun setTheme(mode: String) {
        viewModelScope.launch { settingsRepository.setTheme(mode) }
    }
}
