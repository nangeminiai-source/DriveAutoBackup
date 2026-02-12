package com.nan.driveautobackup.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings

/**
 * Helper class to manage battery optimization settings.
 * 
 * On Android 6.0+ (API 23+), the system has "Doze mode" which restricts background apps.
 * This helper checks if the app is exempted from battery optimization and provides
 * intent to request exemption.
 */
object BatteryOptimizationHelper {
    
    /**
     * Check if the app is currently ignoring battery optimizations.
     * 
     * @return true if:
     *   - Android version < 6.0 (no Doze mode, always allowed)
     *   - App is already whitelisted from battery optimization
     */
    fun isIgnoringBatteryOptimizations(context: Context): Boolean {
        // Android 5.x and below don't have Doze mode
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
            return true
        }
        
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            ?: return true // If we can't get PowerManager, assume it's OK
        
        return powerManager.isIgnoringBatteryOptimizations(context.packageName)
    }
    
    /**
     * Check if battery optimization is active (i.e., app is being optimized/restricted).
     * This is the inverse of isIgnoringBatteryOptimizations.
     */
    fun isBatteryOptimized(context: Context): Boolean {
        return !isIgnoringBatteryOptimizations(context)
    }
    
    /**
     * Create an intent to request battery optimization exemption.
     * This will show a system dialog asking user to whitelist the app.
     * 
     * @return Intent to start, or null if not supported (Android < 6.0)
     */
    fun createRequestIgnoreBatteryOptimizationsIntent(context: Context): Intent? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
            return null
        }
        
        return Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = Uri.parse("package:${context.packageName}")
        }
    }
    
    /**
     * Create an intent to open battery optimization settings page.
     * This is a fallback if the direct request intent is not available.
     */
    fun createBatteryOptimizationSettingsIntent(): Intent? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) {
            return null
        }
        
        return Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
    }
}
