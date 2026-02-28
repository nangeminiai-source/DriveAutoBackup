package com.nan.driveautobackup.ui.folders

import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nan.driveautobackup.data.local.BackupFolder
import com.nan.driveautobackup.data.repository.FolderRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class FoldersViewModel @Inject constructor(
    private val folderRepository: FolderRepository,
    val settingsRepository: com.nan.driveautobackup.data.repository.SettingsRepository,
    @dagger.hilt.android.qualifiers.ApplicationContext private val context: android.content.Context
) : ViewModel() {

    val folders = folderRepository.getAllFolders()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _validUris = MutableStateFlow<Set<String>>(emptySet())
    val validUris: StateFlow<Set<String>> = _validUris.asStateFlow()

    init {
        // Pre-populate with current permissions immediately (synchronous, ~0ms)
        // This prevents the red alert from flickering on first render
        val uris = context.contentResolver.persistedUriPermissions.map { it.uri.toString() }.toSet()
        _validUris.value = uris
    }

    fun refreshPermissions(contentResolver: ContentResolver) {
        val uris = contentResolver.persistedUriPermissions.map { it.uri.toString() }.toSet()
        _validUris.value = uris
    }

    fun addFolder(uri: Uri, contentResolver: ContentResolver) {
        // Persist permission
        val takeFlags: Int = Intent.FLAG_GRANT_READ_URI_PERMISSION or
                Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        contentResolver.takePersistableUriPermission(uri, takeFlags)

        // First, insert folder with -1 values to indicate "calculating"
        // Extract folder name from URI - handle both primary: and home: formats
        val lastSegment = uri.lastPathSegment ?: "Unknown Folder"
        val folderName = when {
            // home: alone means Documents root
            lastSegment == "home:" -> "Documents"
            // home:xxx means subfolder inside Documents
            lastSegment.startsWith("home:") -> lastSegment.removePrefix("home:").ifEmpty { "Documents" }
            // primary:xxx/yyy - get last part after /
            lastSegment.contains("/") -> lastSegment.substringAfterLast("/")
            // primary:xxx - get part after :
            lastSegment.contains(":") -> lastSegment.substringAfter(":")
            // fallback
            else -> lastSegment
        }
        val folder = BackupFolder(
            uriString = uri.toString(),
            name = folderName,
            totalFiles = -1,   // -1 means "calculating..."
            totalSize = -1L,   // -1 means "calculating..."
            lastScanTime = System.currentTimeMillis()
        )
        
        viewModelScope.launch {
            // Insert immediately so user sees the folder with "Menghitung..." 
            folderRepository.addFolder(folder)
            
            // Calculate in background (Dispatchers.IO for file I/O)
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                var fileCount = 0
                var totalSize = 0L
                try {
                    val docDir = androidx.documentfile.provider.DocumentFile.fromTreeUri(context, uri)
                    if (docDir != null && docDir.canRead()) {
                        val (count, size) = calculateFolderStats(docDir)
                        fileCount = count
                        totalSize = size
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
                
                // Update folder with calculated values
                val updatedFolder = folder.copy(
                    totalFiles = fileCount,
                    totalSize = totalSize,
                    lastScanTime = System.currentTimeMillis()
                )
                folderRepository.addFolder(updatedFolder) // Uses REPLACE strategy
            }
        }
    }
    
    // Recursive function to calculate file count and total size
    private fun calculateFolderStats(docDir: androidx.documentfile.provider.DocumentFile): Pair<Int, Long> {
        var count = 0
        var size = 0L
        
        for (file in docDir.listFiles()) {
            if (file.isFile) {
                count++
                size += file.length()
            } else if (file.isDirectory) {
                val (subCount, subSize) = calculateFolderStats(file)
                count += subCount
                size += subSize
            }
        }
        
        return Pair(count, size)
    }

    fun removeFolder(folder: BackupFolder, contentResolver: ContentResolver) {
        viewModelScope.launch {
            folderRepository.deleteFolder(folder)
            try {
                // Release SAF permission (prevents permission accumulation toward Android's ~128 limit)
                val takeFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION or
                        Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                contentResolver.releasePersistableUriPermission(Uri.parse(folder.uriString), takeFlags)
            } catch (e: Exception) {
                // Ignore if permission already lost
            }
        }
    }
    
    fun toggleFolder(folder: BackupFolder) {
        viewModelScope.launch {
            folderRepository.toggleFolder(folder)
        }
    }
    
    fun updateFolderSettings(folder: BackupFolder) {
        viewModelScope.launch {
            folderRepository.updateFolderSettings(folder)
        }
    }
    
    fun refreshFolder(folder: BackupFolder) {
        viewModelScope.launch {
            // Set to "calculating" state first
            val calculatingFolder = folder.copy(totalFiles = -1, totalSize = -1L)
            folderRepository.addFolder(calculatingFolder) // Uses REPLACE strategy
            
            // Calculate in background
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                var fileCount = 0
                var totalSize = 0L
                try {
                    val uri = android.net.Uri.parse(folder.uriString)
                    val docDir = androidx.documentfile.provider.DocumentFile.fromTreeUri(context, uri)
                    if (docDir != null && docDir.canRead()) {
                        val (count, size) = calculateFolderStats(docDir)
                        fileCount = count
                        totalSize = size
                    }
                } catch (e: Exception) {
                    e.printStackTrace()
                }
                
                // Update folder with calculated values
                val updatedFolder = folder.copy(
                    totalFiles = fileCount,
                    totalSize = totalSize,
                    lastScanTime = System.currentTimeMillis()
                )
                folderRepository.addFolder(updatedFolder) // Uses REPLACE strategy
            }
        }
    }
}
