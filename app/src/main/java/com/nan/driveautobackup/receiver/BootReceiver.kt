package com.nan.driveautobackup.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.work.*
import com.nan.driveautobackup.worker.BackupWorker
import java.util.concurrent.TimeUnit

/**
 * BroadcastReceiver that listens for device boot completion.
 * Re-schedules the periodic backup work after device reboot.
 * 
 * This ensures that backup jobs continue to run even after:
 * - Device restart
 * - Device power off/on
 * - System updates (which trigger reboot)
 */
class BootReceiver : BroadcastReceiver() {
    
    companion object {
        private const val TAG = "BootReceiver"
        const val UNIQUE_WORK_NAME = "periodic_backup_work"
        
        // Default interval (6 hours) - used after reboot
        // The actual scheduled interval will be picked up from the existing work if any
        private const val DEFAULT_INTERVAL_MINUTES = 360L
    }
    
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == "android.intent.action.QUICKBOOT_POWERON" || // Some devices use this
            intent.action == "com.htc.intent.action.QUICKBOOT_POWERON") { // HTC devices
            
            Log.d(TAG, "Boot completed detected, re-scheduling backup...")
            
            // Schedule backup immediately
            // WorkManager handles persistence, but we need to ensure it's running after boot
            scheduleBackupAfterBoot(context)
        }
    }
    
    /**
     * Schedule periodic backup work after boot.
     * Uses default interval - if user has a custom interval, it will be applied
     * when they open the app and BackupScheduler runs.
     */
    private fun scheduleBackupAfterBoot(context: Context) {
        try {
            val workManager = WorkManager.getInstance(context)
            
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            
            val periodicRequest = PeriodicWorkRequestBuilder<BackupWorker>(
                DEFAULT_INTERVAL_MINUTES, TimeUnit.MINUTES
            )
                .setConstraints(constraints)
                .addTag("backup_job")
                .setBackoffCriteria(
                    BackoffPolicy.EXPONENTIAL,
                    15, TimeUnit.SECONDS
                )
                .build()
            
            // KEEP existing work if already scheduled (don't override user's interval)
            workManager.enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                periodicRequest
            )
            
            Log.d(TAG, "Backup work scheduled successfully after boot")
            
        } catch (e: Exception) {
            Log.e(TAG, "Error scheduling backup after boot", e)
        }
    }
}
