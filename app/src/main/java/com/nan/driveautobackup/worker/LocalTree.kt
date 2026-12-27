package com.nan.driveautobackup.worker

import android.content.ContentResolver
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import com.nan.driveautobackup.data.local.BackupFolder
import com.nan.driveautobackup.data.repository.SettingsRepository.BackupSettings
import com.nan.driveautobackup.util.FileTypeUtils

internal data class LocalEntry(
    val uri: Uri, val name: String, val mime: String, val bytes: Long, val modified: Long
) {
    val directory get() = mime == Document.MIME_TYPE_DIR
    val path get() = uri.toString()
}

internal fun BackupFolder.filters(defaults: BackupSettings) = if (useGlobalSettings) defaults else
    BackupSettings(filterImages ?: defaults.filterImages, filterVideos ?: defaults.filterVideos,
        filterDocuments ?: defaults.filterDocuments, filterAudio ?: defaults.filterAudio,
        filterOthers ?: defaults.filterOthers, minFileSize ?: defaults.minFileSize,
        maxFileSize ?: defaults.maxFileSize)

internal fun BackupSettings.allows(name: String, size: Long) = !name.startsWith(".") &&
    size >= minFileSize && (maxFileSize == 0L || size <= maxFileSize) &&
    FileTypeUtils.isExtensionAllowed(name.substringAfterLast(".", "").lowercase(),
        filterImages, filterVideos, filterDocuments, filterAudio, filterOthers)

internal class LocalTree(private val resolver: ContentResolver, val tree: Uri) {
    val root = DocumentsContract.getTreeDocumentId(tree)
    fun children(id: String): List<LocalEntry> {
        val uri = DocumentsContract.buildChildDocumentsUriUsingTree(tree, id)
        val columns = arrayOf(Document.COLUMN_DOCUMENT_ID, Document.COLUMN_DISPLAY_NAME,
            Document.COLUMN_MIME_TYPE, Document.COLUMN_SIZE, Document.COLUMN_LAST_MODIFIED)
        val cursor = resolver.query(uri, columns, null, null, null)
            ?: throw UnsafeTarget("Penyimpanan tidak tersedia")
        return cursor.use {
            val entries = mutableListOf<LocalEntry>()
            while (it.moveToNext()) {
                val name = it.getString(1) ?: throw UnsafeTarget("Nama file tidak tersedia")
                if (name.startsWith(".")) continue
                entries.add(LocalEntry(DocumentsContract.buildDocumentUriUsingTree(tree, it.getString(0)),
                    name, it.getString(2) ?: "application/octet-stream",
                    if (it.isNull(3)) -1 else it.getLong(3), it.getLong(4)))
            }
            if (it.extras.getBoolean(DocumentsContract.EXTRA_LOADING) ||
                it.extras.containsKey(DocumentsContract.EXTRA_ERROR)) throw UnsafeTarget("Folder belum siap")
            entries
        }
    }
}

internal fun BackupFolder.retention(defaults: Retention): Retention =
    if (useGlobalSettings) defaults else Retention(autoDeleteAge ?: 0L, deleteSince ?: 0L, includeOlder == true)
