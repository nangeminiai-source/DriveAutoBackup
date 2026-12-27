package com.nan.driveautobackup.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import com.nan.driveautobackup.ui.theme.AppStrings
import javax.inject.Inject
import javax.inject.Singleton

// Create DataStore extension
private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "backup_settings")

@Singleton
class SettingsRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    // Fast synchronous cache for language (avoids runBlocking on DataStore during cold start)
    private val langCache = context.getSharedPreferences("lang_cache", Context.MODE_PRIVATE)
    companion object {
        private val WIFI_ONLY_KEY = booleanPreferencesKey("wifi_only")
        private val CHARGING_ONLY_KEY = booleanPreferencesKey("charging_only")
        private val NOTIFICATIONS_KEY = booleanPreferencesKey("notifications")
        // File type filter keys
        private val FILTER_IMAGES_KEY = booleanPreferencesKey("filter_images")
        private val FILTER_VIDEOS_KEY = booleanPreferencesKey("filter_videos")
        private val FILTER_DOCUMENTS_KEY = booleanPreferencesKey("filter_documents")
        private val FILTER_AUDIO_KEY = booleanPreferencesKey("filter_audio")
        private val FILTER_OTHERS_KEY = booleanPreferencesKey("filter_others")
        // Minimum file size
        private val MIN_FILE_SIZE_KEY = longPreferencesKey("min_file_size")
        // Maximum file size
        private val MAX_FILE_SIZE_KEY = longPreferencesKey("max_file_size")
        // Backup interval
        private val BACKUP_INTERVAL_KEY = longPreferencesKey("backup_interval_minutes")
        // Auto Delete
        private val AUTO_DELETE_KEY = longPreferencesKey("v7_auto_delete_age")
        private val AUTO_DELETE_ENABLED_AT_KEY = longPreferencesKey("v7_auto_delete_enabled_at")
        private val AUTO_DELETE_APPLY_PREVIOUS_KEY = booleanPreferencesKey("v7_auto_delete_apply_previous")
        // Safety Check
        private val SAFETY_CHECK_KEY = booleanPreferencesKey("safety_check")
        // Last Job Run Time - tracks when BackupWorker last ran (for accurate next backup time)
        private val LAST_JOB_RUN_TIME_KEY = longPreferencesKey("last_job_run_time")
        // Battery Optimization - tracks if user dismissed the warning card
        private val BATTERY_OPTIMIZATION_DISMISSED_KEY = booleanPreferencesKey("battery_optimization_dismissed")
        // Language preference
        private val LANGUAGE_KEY = stringPreferencesKey("app_language")
        // Theme preference
        private val THEME_KEY = stringPreferencesKey("app_theme")
    }
    
    /**
     * All backup filter settings in one object.
     * Read once from DataStore instead of 7 individual reads.
     */
    data class BackupSettings(
        val filterImages: Boolean,
        val filterVideos: Boolean,
        val filterDocuments: Boolean,
        val filterAudio: Boolean,
        val filterOthers: Boolean,
        val minFileSize: Long,
        val maxFileSize: Long
    )
    
    /**
     * Read all backup-related settings in a single DataStore read.
     * Used by BackupWorker to avoid 7 separate dataStore.data.first() calls per folder.
     */
    suspend fun getAllBackupSettings(): BackupSettings {
        val prefs = context.dataStore.data.first()
        return BackupSettings(
            filterImages = prefs[FILTER_IMAGES_KEY] ?: true,
            filterVideos = prefs[FILTER_VIDEOS_KEY] ?: true,
            filterDocuments = prefs[FILTER_DOCUMENTS_KEY] ?: true,
            filterAudio = prefs[FILTER_AUDIO_KEY] ?: false,
            filterOthers = prefs[FILTER_OTHERS_KEY] ?: false,
            minFileSize = prefs[MIN_FILE_SIZE_KEY] ?: 0L,
            maxFileSize = prefs[MAX_FILE_SIZE_KEY] ?: 0L
        )
    }
    
    // ============ WIFI ONLY ============
    val wifiOnlyFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[WIFI_ONLY_KEY] ?: true // Default: true (safe default)
    }
    
    suspend fun setWifiOnly(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[WIFI_ONLY_KEY] = enabled
        }
    }
    
    suspend fun getWifiOnly(): Boolean {
        return context.dataStore.data.first()[WIFI_ONLY_KEY] ?: true
    }
    
    // ============ CHARGING ONLY ============
    val chargingOnlyFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[CHARGING_ONLY_KEY] ?: false // Default: false
    }
    
    suspend fun setChargingOnly(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[CHARGING_ONLY_KEY] = enabled
        }
    }
    
    suspend fun getChargingOnly(): Boolean {
        return context.dataStore.data.first()[CHARGING_ONLY_KEY] ?: false
    }
    
    // ============ NOTIFICATIONS ============
    val notificationsFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[NOTIFICATIONS_KEY] ?: true // Default: true
    }
    
    suspend fun setNotifications(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[NOTIFICATIONS_KEY] = enabled
        }
    }
    
    suspend fun getNotifications(): Boolean {
        return context.dataStore.data.first()[NOTIFICATIONS_KEY] ?: true
    }
    
    // ============ FILE TYPE FILTERS ============
    
    // Images (jpg, jpeg, png, gif, webp, bmp, heic)
    val filterImagesFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[FILTER_IMAGES_KEY] ?: true // Default: ON
    }
    suspend fun setFilterImages(enabled: Boolean) {
        context.dataStore.edit { prefs -> prefs[FILTER_IMAGES_KEY] = enabled }
    }
    suspend fun getFilterImages(): Boolean = context.dataStore.data.first()[FILTER_IMAGES_KEY] ?: true
    
    // Videos (mp4, mov, avi, mkv, 3gp, webm)
    val filterVideosFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[FILTER_VIDEOS_KEY] ?: true // Default: ON
    }
    suspend fun setFilterVideos(enabled: Boolean) {
        context.dataStore.edit { prefs -> prefs[FILTER_VIDEOS_KEY] = enabled }
    }
    suspend fun getFilterVideos(): Boolean = context.dataStore.data.first()[FILTER_VIDEOS_KEY] ?: true
    
    // Documents (pdf, doc, docx, xls, xlsx, ppt, pptx, txt)
    val filterDocumentsFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[FILTER_DOCUMENTS_KEY] ?: true // Default: ON
    }
    suspend fun setFilterDocuments(enabled: Boolean) {
        context.dataStore.edit { prefs -> prefs[FILTER_DOCUMENTS_KEY] = enabled }
    }
    suspend fun getFilterDocuments(): Boolean = context.dataStore.data.first()[FILTER_DOCUMENTS_KEY] ?: true
    
    // Audio (mp3, m4a, wav, aac, ogg, flac)
    val filterAudioFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[FILTER_AUDIO_KEY] ?: false // Default: OFF
    }
    suspend fun setFilterAudio(enabled: Boolean) {
        context.dataStore.edit { prefs -> prefs[FILTER_AUDIO_KEY] = enabled }
    }
    suspend fun getFilterAudio(): Boolean = context.dataStore.data.first()[FILTER_AUDIO_KEY] ?: false
    
    // Others (all other extensions)
    val filterOthersFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[FILTER_OTHERS_KEY] ?: false // Default: OFF
    }
    suspend fun setFilterOthers(enabled: Boolean) {
        context.dataStore.edit { prefs -> prefs[FILTER_OTHERS_KEY] = enabled }
    }
    suspend fun getFilterOthers(): Boolean = context.dataStore.data.first()[FILTER_OTHERS_KEY] ?: false
    
    // Helper: Get display text for current filter selection
    fun getFilterDisplayText(images: Boolean, videos: Boolean, documents: Boolean, audio: Boolean, others: Boolean): String {
        val all = images && videos && documents && audio && others
        val isEn = AppStrings.language == "en"
        if (all) return if (isEn) "All types" else "Semua tipe"
        
        val count = listOf(images, videos, documents, audio, others).count { it }
        
        return when (count) {
            0 -> if (isEn) "None" else "Tidak ada"
            1 -> {
                // Show single type name
                when {
                    images -> if (isEn) "Images" else "Gambar"
                    videos -> "Video"
                    documents -> if (isEn) "Documents" else "Dokumen"
                    audio -> "Audio"
                    else -> if (isEn) "Others" else "Lainnya"
                }
            }
            else -> if (isEn) "$count types selected" else "$count tipe dipilih"
        }
    }
    
    // ============ MINIMUM FILE SIZE ============
    val minFileSizeFlow: Flow<Long> = context.dataStore.data.map { prefs ->
        prefs[MIN_FILE_SIZE_KEY] ?: 0L // Default: 0 (no limit)
    }
    
    suspend fun setMinFileSize(sizeBytes: Long) {
        context.dataStore.edit { prefs -> prefs[MIN_FILE_SIZE_KEY] = sizeBytes }
    }
    
    suspend fun getMinFileSize(): Long = context.dataStore.data.first()[MIN_FILE_SIZE_KEY] ?: 0L
    
    // Helper: Get display text for min file size
    fun getMinFileSizeDisplayText(sizeBytes: Long): String {
        val isEn = AppStrings.language == "en"
        return when (sizeBytes) {
            0L -> if (isEn) "No limit" else "Tanpa batas"
            100 * 1000L -> "100 KB"
            500 * 1000L -> "500 KB"
            1000 * 1000L -> "1 MB"
            5 * 1000 * 1000L -> "5 MB"
            10 * 1000 * 1000L -> "10 MB"
            50 * 1000 * 1000L -> "50 MB"
            else -> "${sizeBytes / 1000 / 1000} MB"
        }
    }
    
    // ============ MAXIMUM FILE SIZE ============
    val maxFileSizeFlow: Flow<Long> = context.dataStore.data.map { prefs ->
        prefs[MAX_FILE_SIZE_KEY] ?: 0L // Default: 0 (no limit)
    }
    
    suspend fun setMaxFileSize(sizeBytes: Long) {
        context.dataStore.edit { prefs -> prefs[MAX_FILE_SIZE_KEY] = sizeBytes }
    }
    
    suspend fun getMaxFileSize(): Long = context.dataStore.data.first()[MAX_FILE_SIZE_KEY] ?: 0L
    
    // Helper: Get display text for file size filter (min + max combined)
    // Uses short labels for compact Settings display (full labels shown in dialog)
    fun getFileSizeFilterDisplayText(minBytes: Long, maxBytes: Long): String {
        val isEn = AppStrings.language == "en"
        
        // Semua ukuran (default)
        if (minBytes == 0L && maxBytes == 0L) {
            return AppStrings.allSizes
        }
        
        // Presets - short labels for Settings display
        if (minBytes == 0L && maxBytes == 10 * 1000 * 1000L) {
            return if (isEn) "Small" else "Kecil"
        }
        if (minBytes == 0L && maxBytes == 25 * 1000 * 1000L) {
            return if (isEn) "Medium" else "Sedang"
        }
        if (minBytes == 0L && maxBytes == 100 * 1000 * 1000L) {
            return if (isEn) "Large" else "Besar"
        }
        
        // Custom
        return AppStrings.custom
    }
    
    // ============ BACKUP INTERVAL ============
    val backupIntervalFlow: Flow<Long> = context.dataStore.data.map { prefs ->
        prefs[BACKUP_INTERVAL_KEY] ?: 360L // Default: 360 minutes (6 hours)
    }
    
    suspend fun setBackupInterval(minutes: Long) {
        context.dataStore.edit { prefs -> prefs[BACKUP_INTERVAL_KEY] = minutes }
    }
    
    suspend fun getBackupInterval(): Long = context.dataStore.data.first()[BACKUP_INTERVAL_KEY] ?: 360L
    
    // Helper: Get display text for backup interval
    fun getBackupIntervalDisplayText(minutes: Long): String {
        val isEn = AppStrings.language == "en"
        return when (minutes) {
            15L -> if (isEn) "Every 15 minutes" else "Setiap 15 menit"
            30L -> if (isEn) "Every 30 minutes" else "Setiap 30 menit"
            60L -> if (isEn) "Every 1 hour" else "Setiap 1 jam"
            180L -> if (isEn) "Every 3 hours" else "Setiap 3 jam"
            360L -> if (isEn) "Every 6 hours" else "Setiap 6 jam"
            720L -> if (isEn) "Every 12 hours" else "Setiap 12 jam"
            1440L -> if (isEn) "Every 24 hours" else "Setiap 24 jam"
            else -> if (isEn) "Every $minutes minutes" else "Setiap ${minutes} menit"
        }
    }
    
    // ============ AUTO DELETE ============
    val autoDeleteFlow: Flow<Long> = context.dataStore.data.map { prefs ->
        prefs[AUTO_DELETE_KEY] ?: 0L // Default: 0 (Never)
    }
    
    // When auto-delete was FIRST enabled (immutable until disabled)
    val autoDeleteEnabledAtFlow: Flow<Long> = context.dataStore.data.map { prefs ->
        prefs[AUTO_DELETE_ENABLED_AT_KEY] ?: 0L
    }
    
    // Whether to also delete files uploaded BEFORE auto-delete was enabled
    val autoDeleteApplyPreviousFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[AUTO_DELETE_APPLY_PREVIOUS_KEY] ?: false
    }
    
    suspend fun retention(): com.nan.driveautobackup.worker.Retention {
        val prefs = context.dataStore.data.first()
        return com.nan.driveautobackup.worker.Retention(
            prefs[AUTO_DELETE_KEY] ?: 0, prefs[AUTO_DELETE_ENABLED_AT_KEY] ?: 0,
            prefs[AUTO_DELETE_APPLY_PREVIOUS_KEY] ?: false
        )
    }

    suspend fun filters(images: Boolean, videos: Boolean, docs: Boolean, audio: Boolean, others: Boolean) {
        context.dataStore.edit {
            it[FILTER_IMAGES_KEY] = images
            it[FILTER_VIDEOS_KEY] = videos
            it[FILTER_DOCUMENTS_KEY] = docs
            it[FILTER_AUDIO_KEY] = audio
            it[FILTER_OTHERS_KEY] = others
        }
    }

    suspend fun sizes(min: Long, max: Long) {
        require(min >= 0 && (max == 0L || max > min))
        context.dataStore.edit {
            it[MIN_FILE_SIZE_KEY] = min
            it[MAX_FILE_SIZE_KEY] = max
        }
    }

    suspend fun setAutoDelete(ageMillis: Long, applyToPrevious: Boolean = false) {
        context.dataStore.edit { prefs ->
            prefs[AUTO_DELETE_KEY] = ageMillis
            prefs[AUTO_DELETE_APPLY_PREVIOUS_KEY] = applyToPrevious
            if (ageMillis > 0L && ageMillis != 1L) {
                // Enabling auto-delete — set firstEnabledAt ONLY if not already set
                // This timestamp NEVER changes until auto-delete is fully disabled
                if ((prefs[AUTO_DELETE_ENABLED_AT_KEY] ?: 0L) == 0L) {
                    prefs[AUTO_DELETE_ENABLED_AT_KEY] = System.currentTimeMillis()
                }
            } else {
                // Disabling auto-delete — clear everything
                prefs[AUTO_DELETE_ENABLED_AT_KEY] = 0L
                prefs[AUTO_DELETE_APPLY_PREVIOUS_KEY] = false
            }
        }
    }
    
    suspend fun getAutoDelete(): Long = context.dataStore.data.first()[AUTO_DELETE_KEY] ?: 0L
    
    suspend fun getAutoDeleteEnabledAt(): Long = context.dataStore.data.first()[AUTO_DELETE_ENABLED_AT_KEY] ?: 0L
    
    suspend fun getAutoDeleteApplyPrevious(): Boolean = context.dataStore.data.first()[AUTO_DELETE_APPLY_PREVIOUS_KEY] ?: false
    
    // Helper: Get display text for auto delete
    fun getAutoDeleteDisplayText(ageMillis: Long): String {
        val isEn = AppStrings.language == "en"
        val oneDayMs = 24 * 60 * 60 * 1000L
        return when (ageMillis) {
            0L -> if (isEn) "Never" else "Jangan pernah"
            1L -> if (isEn) "Never" else "Jangan pernah" // Legacy: "Immediately" no longer supported
            1 * oneDayMs -> if (isEn) "After 1 day" else "Setelah 1 hari"
            7 * oneDayMs -> if (isEn) "After 7 days" else "Setelah 7 hari"
            30 * oneDayMs -> if (isEn) "After 30 days" else "Setelah 30 hari"
            else -> {
                // Custom days
                val days = ageMillis / oneDayMs
                if (isEn) "After $days days" else "Setelah $days hari"
            }
        }
    }
    
    // ============ SAFETY CHECK ============
    val safetyCheckFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[SAFETY_CHECK_KEY] ?: true // Default: true (recommended)
    }
    
    suspend fun setSafetyCheck(enabled: Boolean) {
        context.dataStore.edit { prefs -> prefs[SAFETY_CHECK_KEY] = enabled }
    }
    
    suspend fun getSafetyCheck(): Boolean = context.dataStore.data.first()[SAFETY_CHECK_KEY] ?: true
    
    // ============ LAST JOB RUN TIME ============
    // Tracks when BackupWorker last ran (regardless of whether files were uploaded)
    val lastJobRunTimeFlow: Flow<Long> = context.dataStore.data.map { prefs ->
        prefs[LAST_JOB_RUN_TIME_KEY] ?: 0L // Default: 0 (never ran)
    }
    
    suspend fun setLastJobRunTime(timestamp: Long) {
        context.dataStore.edit { prefs -> prefs[LAST_JOB_RUN_TIME_KEY] = timestamp }
    }
    
    suspend fun getLastJobRunTime(): Long = context.dataStore.data.first()[LAST_JOB_RUN_TIME_KEY] ?: 0L
    
    // ============ BATTERY OPTIMIZATION DISMISSED ============
    // Tracks if user dismissed the battery optimization warning card
    val batteryOptimizationDismissedFlow: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[BATTERY_OPTIMIZATION_DISMISSED_KEY] ?: false // Default: false (show card)
    }
    
    suspend fun setBatteryOptimizationDismissed(dismissed: Boolean) {
        context.dataStore.edit { prefs -> prefs[BATTERY_OPTIMIZATION_DISMISSED_KEY] = dismissed }
    }
    
    suspend fun getBatteryOptimizationDismissed(): Boolean = 
        context.dataStore.data.first()[BATTERY_OPTIMIZATION_DISMISSED_KEY] ?: false
    
    // ============ LANGUAGE ============
    val languageFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[LANGUAGE_KEY] ?: "id" // Default: Indonesian
    }
    
    suspend fun setLanguage(langCode: String) {
        context.dataStore.edit { prefs -> prefs[LANGUAGE_KEY] = langCode }
        // Mirror to SharedPreferences for fast synchronous reads on cold start
        langCache.edit().putString("lang", langCode).apply()
    }
    
    suspend fun getLanguage(): String = context.dataStore.data.first()[LANGUAGE_KEY] ?: "id"
    
    /**
     * Fast synchronous language read from SharedPreferences (~0ms, memory-mapped).
     * Used by MainActivity.onCreate() to avoid runBlocking on DataStore.
     * Falls back to "id" if cache is empty (first install).
     */
    fun getLanguageFast(): String = langCache.getString("lang", "id") ?: "id"
    
    // ============ THEME ============
    val themeFlow: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[THEME_KEY] ?: "system" // Default: follow system
    }
    
    suspend fun setTheme(mode: String) {
        context.dataStore.edit { prefs -> prefs[THEME_KEY] = mode }
    }
    
    suspend fun getTheme(): String = context.dataStore.data.first()[THEME_KEY] ?: "system"
    
    // ============ CLEAR ALL SETTINGS (FOR LOGOUT) ============
    suspend fun clearAllSettings() {
        context.dataStore.edit { prefs ->
            prefs.clear()
        }
        langCache.edit().clear().apply()
    }
}
