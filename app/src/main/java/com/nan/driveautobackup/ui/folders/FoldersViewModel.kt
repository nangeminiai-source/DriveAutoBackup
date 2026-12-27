package com.nan.driveautobackup.ui.folders

import androidx.core.net.toUri

import android.content.ContentResolver
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nan.driveautobackup.data.local.BackupFolder
import com.nan.driveautobackup.data.repository.FolderRepository
import com.nan.driveautobackup.data.repository.SettingsRepository
import com.nan.driveautobackup.util.FileTypeUtils
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlinx.coroutines.flow.first
import com.nan.driveautobackup.worker.*
import android.provider.DocumentsContract
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import android.widget.Toast

@HiltViewModel
class FoldersViewModel @Inject constructor(
    private val folderRepository: FolderRepository,
    val settingsRepository: com.nan.driveautobackup.data.repository.SettingsRepository,
    private val dao: com.nan.driveautobackup.data.local.BackupFolderDao,
    private val context: android.app.Application
) : ViewModel() {
    private val changes = Mutex()
    private val scans = mutableMapOf<String, Job>()
    val folders = folderRepository.getAllFolders().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    private val _validUris = MutableStateFlow<Set<String>>(emptySet())
    val validUris = _validUris.asStateFlow()
    init { refreshPermissions(context.contentResolver) }

    fun refreshPermissions(contentResolver: ContentResolver) {
        _validUris.value = contentResolver.persistedUriPermissions.filter { it.isReadPermission }
            .map { it.uri.toString() }.toSet()
    }

    private fun warn(text: String) = Toast.makeText(context, text, Toast.LENGTH_LONG).show()

    fun addFolder(uri: Uri, contentResolver: ContentResolver) {
        viewModelScope.launch {
            changes.withLock {
                try {
                    val id = DocumentsContract.getTreeDocumentId(uri)
                    val previous = dao.find(uri.toString())
                    val all = dao.getAllFolders().first()
                    if (all.any { entry ->
                        val other = (entry.uriString).toUri()
                        other != uri && other.authority == uri.authority &&
                            pathsOverlap(id, DocumentsContract.getTreeDocumentId(other))
                    }) {
                        warn("Folder tumpang tindih. Pilih induk atau anak saja.")
                        return@withLock
                    }
                    val read = Intent.FLAG_GRANT_READ_URI_PERMISSION
                    try {
                        contentResolver.takePersistableUriPermission(uri, read or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
                    } catch (_: SecurityException) {
                        contentResolver.takePersistableUriPermission(uri, read)
                        warn("Akses baca saja. Penghapusan lokal tidak tersedia.")
                    }
                    refreshPermissions(contentResolver)
                    if (uri.toString() !in validUris.value) throw SecurityException()
                    val name = id.substringAfterLast('/').substringAfterLast(':').ifBlank { "Documents" }
                    val folder = previous?.copy(isEnabled = true) ?: BackupFolder(uri.toString(), name)
                    folderRepository.addFolder(folder)
                    refreshFolder(folder)
                } catch (e: CancellationException) { throw e }
                catch (_: Exception) { warn("Tidak dapat memperoleh izin. Pilih ulang folder.") }
            }
        }
    }

    fun removeFolder(folder: BackupFolder, contentResolver: ContentResolver) {
        viewModelScope.launch {
            changes.withLock {
                scans.remove(folder.uriString)?.cancel()
                folderRepository.deleteFolder(folder)
                val uri = (folder.uriString).toUri()
                val flags = contentResolver.persistedUriPermissions.find { it.uri == uri }
                if (flags != null) runCatching {
                    contentResolver.releasePersistableUriPermission(uri,
                        (if (flags.isReadPermission) Intent.FLAG_GRANT_READ_URI_PERMISSION else 0) or
                            (if (flags.isWritePermission) Intent.FLAG_GRANT_WRITE_URI_PERMISSION else 0))
                }.onFailure { warn("Periksa izin penyimpanan di Android") }
                refreshPermissions(contentResolver)
            }
        }
    }

    fun toggleFolder(folder: BackupFolder) {
        viewModelScope.launch { changes.withLock { folderRepository.toggleFolder(folder) } }
    }

    fun updateFolderSettings(folder: BackupFolder) {
        viewModelScope.launch {
            changes.withLock {
                val current = dao.find(folder.uriString) ?: return@withLock
                folderRepository.updateFolderSettings(folder.copy(isEnabled = current.isEnabled))
                refreshFolder(folder)
            }
        }
    }

    fun refreshFolder(folder: BackupFolder) {
        val path = folder.uriString
        scans.remove(path)?.cancel()
        scans[path] = viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val filter = folder.filters(settingsRepository.getAllBackupSettings())
                    val tree = LocalTree(context.contentResolver, (path).toUri())
                    val stack = ArrayDeque<String>()
                    val seen = HashSet<String>()
                    stack.add(tree.root)
                    var count = 0
                    var bytes = 0L
                    while (stack.isNotEmpty()) {
                        ensureActive()
                        val id = stack.removeLast()
                        if (!seen.add(id)) continue
                        for (file in tree.children(id)) {
                            if (file.directory) stack.add(DocumentsContract.getDocumentId(file.uri))
                            else if (filter.allows(file.name, file.bytes)) {
                                count++
                                bytes += file.bytes
                            }
                        }
                    }
                    ensureActive()
                    dao.stats(path, count, bytes, System.currentTimeMillis())
                }
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { warn("Tidak dapat memindai folder") }
        }
    }
}
