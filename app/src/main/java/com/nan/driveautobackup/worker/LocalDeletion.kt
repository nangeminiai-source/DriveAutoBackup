package com.nan.driveautobackup.worker

import androidx.documentfile.provider.DocumentFile
import com.nan.driveautobackup.data.local.BackupFolder
import com.nan.driveautobackup.data.local.Proof
import com.nan.driveautobackup.data.local.SyncDao
import com.nan.driveautobackup.data.remote.Remote
import java.io.FileNotFoundException

// Invoked only for an unchanged file from a previous scan, never for retries.
internal class LocalDeletion(
    private val sync: SyncDao,
    private val policy: suspend () -> Retention,
    private val guard: suspend () -> Unit,
    private val writable: () -> Boolean,
    private val readLocal: suspend () -> Digest,
    private val getRemote: (String) -> Remote?,
    private val document: () -> DocumentFile?,
    private val now: () -> Long = { System.currentTimeMillis() }
) {
    suspend fun applyIfDue(source: BackupFolder, file: LocalEntry, proof: Proof, hash: Digest): Boolean {
        val rule = policy()
        if (!rule.due(proof.verifiedAt, now())) return false
        if (!source.isEnabled || file.directory || !proof.continuous(source.createdAt) ||
            proof.source != source.uriString || proof.path != file.path || proof.name != file.name ||
            proof.sha256 != hash.sha || proof.bytes != file.bytes || hash.bytes != file.bytes ||
            file.modified <= 0 || file.modified > proof.verifiedAt) return false
        if (file.uri.authority != "com.android.externalstorage.documents")
            throw UnsafeTarget("Hapus otomatis hanya untuk penyimpanan lokal Android")
        if (!writable()) throw UnsafeTarget("Tidak ada izin hapus lokal")
        if (readLocal() != hash) throw UnsafeTarget("Isi lokal berubah")
        val latest = getRemote(proof.driveId)
        if (latest == null || latest.id != proof.driveId || !latest.matches(hash) ||
            latest.parent != proof.parent || latest.name != file.name)
            throw UnsafeTarget("Verifikasi ulang Drive gagal, file lokal dipertahankan")
        guard()
        if (rule != policy() || sync.proof(file.path) != proof) return false
        val doc = document() ?: throw FileNotFoundException()
        if (!doc.isFile || doc.length() != file.bytes || doc.lastModified() != file.modified ||
            doc.name != file.name) return false
        guard()
        if (rule != policy() || !rule.due(proof.verifiedAt, now()) || sync.proof(file.path) != proof)
            return false
        if (!writable()) throw UnsafeTarget("Tidak ada izin hapus lokal")
        if (!doc.delete()) throw UnsafeTarget("Backup aman, penyimpanan menolak penghapusan")
        sync.save(proof.copy(deletedAt = now()))
        return true
    }
}
