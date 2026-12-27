package com.nan.driveautobackup.util

/**
 * Shared file size formatting utility.
 * Uses 1024-based (binary) conversion for consistency with Google Drive and Android storage.
 */
object FormatUtils {
    
    fun formatSize(bytes: Long): String {
        val kb = bytes / 1024.0
        val mb = kb / 1024.0
        val gb = mb / 1024.0
        return when {
            gb >= 1.0 -> String.format(java.util.Locale.getDefault(), "%.1f GB", gb)
            mb >= 1.0 -> String.format(java.util.Locale.getDefault(), "%.1f MB", mb)
            kb >= 1.0 -> String.format(java.util.Locale.getDefault(), "%.1f KB", kb)
            else -> "$bytes B"
        }
    }
}
