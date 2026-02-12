package com.nan.driveautobackup.worker

import android.content.Context
import androidx.work.*
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Utility class to schedule periodic backup work.
 * Handles re-scheduling when interval changes.
 */
@Singleton
class BackupScheduler @Inject constructor(
    private val context: Context
) {
    companion object {
        const val UNIQUE_WORK_NAME = "periodic_backup_work"
    }
    
    private val workManager = WorkManager.getInstance(context)
    
    /**
     * Schedule periodic backup with the specified interval.
     * If a periodic work already exists, it will be replaced.
     */
    fun schedulePeriodicBackup(intervalMinutes: Long) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        
        val periodicRequest = PeriodicWorkRequestBuilder<BackupWorker>(
            intervalMinutes, TimeUnit.MINUTES
        )
            .setConstraints(constraints)
            .addTag("backup_job")
            // Shorter backoff for faster retry when network is restored
            .setBackoffCriteria(
                BackoffPolicy.LINEAR,
                15, TimeUnit.SECONDS  // 15s, 30s, 45s... instead of default exponential
            )
            .build()
        
        workManager.enqueueUniquePeriodicWork(
            UNIQUE_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE, // Update existing work
            periodicRequest
        )
    }
    
    /**
     * Cancel periodic backup.
     */
    fun cancelPeriodicBackup() {
        workManager.cancelUniqueWork(UNIQUE_WORK_NAME)
    }
}
