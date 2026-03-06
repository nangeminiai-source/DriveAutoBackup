package com.nan.driveautobackup.util

/**
 * Shared file type extension constants and filter logic.
 * Sets are allocated once at class load — no per-call allocation.
 */
object FileTypeUtils {
    
    val imageExtensions = setOf("jpg", "jpeg", "png", "gif", "webp", "bmp", "heic", "heif")
    val videoExtensions = setOf("mp4", "mov", "avi", "mkv", "3gp", "webm", "flv", "wmv")
    val documentExtensions = setOf("pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "rtf", "odt")
    val audioExtensions = setOf("mp3", "m4a", "wav", "aac", "ogg", "flac", "wma")
    
    fun isExtensionAllowed(
        extension: String,
        filterImages: Boolean,
        filterVideos: Boolean,
        filterDocuments: Boolean,
        filterAudio: Boolean,
        filterOthers: Boolean
    ): Boolean {
        return when {
            extension in imageExtensions    -> filterImages
            extension in videoExtensions    -> filterVideos
            extension in documentExtensions -> filterDocuments
            extension in audioExtensions    -> filterAudio
            else                            -> filterOthers
        }
    }
}
