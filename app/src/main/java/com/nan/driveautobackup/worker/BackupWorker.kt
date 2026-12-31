package com.nan.driveautobackup.worker

import androidx.core.net.toUri

import android.app.*
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.os.BatteryManager
import android.os.SystemClock
import android.provider.DocumentsContract
import androidx.core.app.NotificationCompat
import androidx.documentfile.provider.DocumentFile
import androidx.hilt.work.HiltWorker
import androidx.room.withTransaction
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import com.nan.driveautobackup.R
import com.nan.driveautobackup.data.local.*
import com.nan.driveautobackup.data.remote.*
import com.nan.driveautobackup.data.repository.SettingsRepository
import com.nan.driveautobackup.ui.theme.AppStrings
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import java.io.*
import java.security.MessageDigest

@HiltWorker
class BackupWorker @AssistedInject constructor(
    @Assisted appContext: Context,
    @Assisted params: WorkerParameters,
    private val db: AppDatabase,
    private val drive: DriveService,
    private val control: BackupControl,
    private val settings: SettingsRepository
) : CoroutineWorker(appContext, params) {
    private val resolver get() = applicationContext.contentResolver
    private val logs get() = db.logDao()
    private val sync get() = db.sync()
    private val folderDao get() = db.folderDao()
    private val manager get() = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    private lateinit var api: DriveApi
    private lateinit var tree: DriveTree
    private lateinit var owner: String
    private lateinit var global: SettingsRepository.BackupSettings
    private lateinit var active: BackupFolder
    private val retrySource = inputData.getString("retrySource")
    private val retryPath = inputData.getString("retryPath")
    private var foundRetry = false
    private var generation = 0L
    private var success = 0
    private var failed = 0
    private var skipped = 0
    private var deleted = 0
    private var notifyUser = true
    private var retryNeeded = false
    private var message = ""
    private var lastProgress = 0L
    private class Aborted(val error: Exception) : Exception(error)
    private class Stopped : Exception()
    private class Wait(val why: String) : Exception()

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        generation = control.generation.get()
        if (control.paused.value || control.signingOut) return@withContext Result.success()
        control.lock.lock()
        try {
            owner = drive.owner() ?: return@withContext Result.success()
            if (!control.bind(owner)) throw UnsafeTarget("Akun berubah. Logout sebelum memilih sumber lagi.")
            AppStrings.language = settings.getLanguage()
            notifyUser = settings.getNotifications()
            ensureNotificationChannels()
            manager.cancel(2)
            manager.cancel(3)
            guard()
            val sources = folderDao.getAllFolders().first()
            val enabled = sources.filter { it.isEnabled }
            if (enabled.isEmpty()) {
                control.status.value = "Belum ada folder aktif"
                return@withContext Result.success()
            }
            setForeground(createForegroundInfo(AppStrings.notifCheckingDrive))
            control.status.value = AppStrings.notifCheckingDrive
            settings.setLastJobRunTime(System.currentTimeMillis())
            logs.pruneOldLogs(System.currentTimeMillis() - 90 * DAY)
            logs.trim()
            global = settings.getAllBackupSettings()
            api = drive.api()
            tree = DriveTree(api, db.folderCacheDao(), sync)
            val root = tree.root()
            val routes = buildSourceFolderRoutes(sources)
            val siblings = api.list(root.id).toMutableList()
            for (folder in enabled) {
                if (retrySource != null && retrySource != folder.uriString) continue
                if (retryPath == folder.uriString) foundRetry = true
                active = folder
                val route = routes.getValue(folder.uriString)
                attempt(folder.uriString, route.logFolderName) {
                    guard(folder)
                    val local = LocalTree(resolver, (folder.uriString).toUri())
                    if (enabled.any { other ->
                        val uri = (other.uriString).toUri()
                        other.uriString != folder.uriString && uri.authority == local.tree.authority &&
                            pathsOverlap(local.root, DocumentsContract.getTreeDocumentId(uri))
                    }) throw UnsafeTarget("Folder tumpang tindih. Aktifkan satu sumber saja.")
                    val remote = tree.source(root.id, siblings, folder.uriString, route.remoteFolderName)
                    siblings.removeAll { it.id == remote.id }
                    siblings.add(remote)
                    scan(local, remote, route.logFolderName)
                }
            }
            logs.trim()
            if (retryPath != null && !foundRetry && failed == 0) throw UnsafeTarget("File tidak ditemukan atau dikecualikan oleh pengaturan")
            guard()
            control.status.value = (if (AppStrings.language == "en")
                "Verified $success · Skipped $skipped · Failed $failed · Deleted $deleted"
                else "Terverifikasi $success · Tetap $skipped · Gagal $failed · Dihapus $deleted") +
                if (message.isEmpty()) "" else "\n$message"
            if (notifyUser && settings.getNotifications() && (success + failed + deleted > 0)) showCompletionNotification(failed)
            when {
                retryNeeded -> retry()
                failed > 0 -> Result.failure()
                else -> Result.success()
            }
        } catch (_: Stopped) {
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            currentCoroutineContext().ensureActive()
            if (generation != control.generation.get()) return@withContext Result.success()
            val cause = (e as? Aborted)?.error ?: e
            control.status.value = describe(cause)
            if (notifyUser && settings.getNotifications()) showPausedNotification()
            if (cause is Wait || temporary(cause)) retry() else Result.failure()
        } finally {
            control.lock.unlock()
        }
    }

    private fun retry() = if (runAttemptCount < 6) Result.retry() else Result.failure()

    private fun temporary(e: Exception) = e is IOException && e !is FileNotFoundException ||
        e is DriveError && e.transient

    private fun describe(e: Exception) = when (e) {
        is Wait -> e.why
        is DriveError -> e.message
        is UnsafeTarget -> e.message ?: "Tujuan tidak aman"
        is SecurityException -> "Periksa izin akses folder"
        is FileNotFoundException -> "File tidak tersedia"
        is IOException -> "Gangguan transfer atau pembacaan file"
        else -> "Backup gagal (${e.javaClass.simpleName})"
    }

    private suspend fun attempt(path: String, name: String, bytes: Long = 0, work: suspend () -> Unit) {
        try {
            work()
        } catch (e: Exception) {
            if (e is CancellationException || e is Stopped || e is Wait || e is Aborted) throw e
            guard()
            message = describe(e)
            failed++
            logs.insertLog(UploadLog(fileName = name, filePath = path, folderName = active.name,
                fileSize = bytes.coerceAtLeast(0), sourceUri = active.uriString,
                status = UploadStatus.FAILED, errorMessage = message))
            if (temporary(e)) retryNeeded = true
            if (e is DriveError && (e.transient || e.code in listOf(401,403))) throw Aborted(e)
            if (e is IOException && e !is FileNotFoundException && e !is EOFException) throw Aborted(e)
        }
    }

    private suspend fun guard(folder: BackupFolder? = null) {
        currentCoroutineContext().ensureActive()
        if (isStopped || control.signingOut || control.paused.value ||
            generation != control.generation.get() || drive.owner() != owner) throw Stopped()
        if (settings.getWifiOnly() && !isConnectedToWiFi()) throw Wait(if (AppStrings.language == "en") "Waiting for Wi-Fi" else "Menunggu Wi-Fi")
        if (settings.getChargingOnly() && !isCharging()) throw Wait(if (AppStrings.language == "en") "Waiting for power" else "Menunggu pengisian daya")
        if (!isNetworkAvailable()) throw Wait(AppStrings.notifWaitingNet)
        if (Build.VERSION.SDK_INT >= 29 &&
            applicationContext.getSystemService(PowerManager::class.java).currentThermalStatus >= PowerManager.THERMAL_STATUS_SEVERE)
            throw Wait("Menunggu suhu HP turun")
        if (folder != null) {
            val now = folderDao.find(folder.uriString)
            if (now == null || !now.isEnabled || now.copy(totalFiles=folder.totalFiles,
                    totalSize=folder.totalSize,lastScanTime=folder.lastScanTime) != folder ||
                settings.getAllBackupSettings() != global) throw Wait("Pengaturan berubah, memindai ulang")
            if (resolver.persistedUriPermissions.none { it.uri.toString() == folder.uriString && it.isReadPermission }) {
                folderDao.enable(folder.uriString, false)
                throw UnsafeTarget("Izin dicabut. Pilih ulang folder ini.")
            }
        }
    }

    private suspend fun scan(local: LocalTree, remote: Remote, label: String) {
        val stack = ArrayDeque<Pair<String,Remote>>()
        stack.add(local.root to remote)
        val seen = hashSetOf<String>()
        val filters = active.filters(global)
        // Only a complete pass can establish absence. Retain proofs for recovery.
        val previousFailures = failed
        val totals = SourceTotals()
        val unseen = if (retryPath == null) sync.trackedPaths(active.uriString).toHashSet() else null
        while (stack.isNotEmpty()) {
            val (id, parent) = stack.removeLast()
            attempt(active.uriString, label) {
                guard(active)
                if (!seen.add(id)) throw UnsafeTarget("Folder berulang")
                val entries = local.children(id)
                if (entries.isEmpty()) return@attempt
                val byName = api.list(parent.id).groupBy { it.name }
                val counts = entries.groupingBy { it.name }.eachCount()
                for (entry in entries) {
                    if (!entry.directory) unseen?.remove(entry.path)
                    if (!entry.directory && retryPath != null && retryPath != active.uriString && retryPath != entry.path) continue
                    if (!entry.directory && entry.bytes >= 0 && !filters.allows(entry.name, entry.bytes)) continue
                    if (retryPath == entry.path) foundRetry = true
                    // A failed folder must retry its source, not compare a directory URI to file URIs.
                    attempt(if (entry.directory) active.uriString else entry.path, entry.name, entry.bytes) {
                        guard(active)
                        if (counts[entry.name] != 1) throw UnsafeTarget("Nama sumber ganda")
                        val candidates = byName[entry.name].orEmpty()
                        if (entry.directory) {
                            stack.add(DocumentsContract.getDocumentId(entry.uri) to
                                tree.child(parent.id, entry.name, candidates))
                        } else {
                            if (entry.bytes < 0) throw UnsafeTarget("Ukuran tidak diketahui")
                            if (candidates.size > 1 || candidates.any { it.folder })
                                throw UnsafeTarget("Nama ganda di Drive. Periksa salinan sebelum melanjutkan.")
                            val removedBefore = deleted
                            backup(entry, parent.id, candidates.singleOrNull(), label)
                            // Include unchanged files, but never count a file just deleted locally.
                            totals.record(entry.bytes, deleted != removedBefore)
                        }
                    }
                }
            }
        }
        // A retry only visits a subset. Keep the last complete snapshot on errors.
        if (unseen == null || failed != previousFailures) return
        guard(active)
        folderDao.stats(active.uriString, totals.count, totals.bytes, System.currentTimeMillis())
        if (unseen.isNotEmpty()) {
            val now = System.currentTimeMillis()
            for (batch in unseen.asSequence().chunked(400)) {
                guard(active)
                sync.markMissing(active.uriString, batch, now)
            }
        }
    }

    private fun open(file: LocalEntry) = resolver.openInputStream(file.uri) ?: throw FileNotFoundException()

    private suspend fun checksum(file: LocalEntry, blocks: MutableList<ByteArray>? = null): Digest {
        val hash = open(file).use { digest(it, blocks) { guard(active) } }
        if (hash.bytes != file.bytes) throw UnsafeTarget("File berubah ketika dibaca")
        return hash
    }

    private suspend fun backup(file: LocalEntry, parent: String, listed: Remote?, label: String) {
        val old = sync.proof(file.path)
        val pending = sync.pending(file.path)
        val blocks = mutableListOf<ByteArray>()
        val hash = checksum(file, blocks)
        if (pending == null && listed == null && old != null &&
            old.parent == parent && old.name == file.name && old.sha256 == hash.sha &&
            System.currentTimeMillis() - old.verifiedAt in 0 until 300_000L) {
            // A fast retry after upload must not create another copy during indexing.
            skipped++
            return
        }
        val existing = listed ?: (pending?.target ?: old?.driveId)?.let { api.get(it) }
            ?.takeIf { it.parent == parent && it.name == file.name }
        val sameTarget = old != null && old.source == active.uriString && old.parent == parent &&
            old.name == file.name && old.driveId == existing?.id
        val action = decide(existing != null, existing?.matches(hash) == true,
            sameTarget && old!!.canUpdate(active.createdAt, hash.bytes) &&
                old.sha256 == existing?.sha && existing.size == old.bytes && !existing.md5.isNullOrBlank())
        val verified = when (action) {
            Action.CONFLICT -> throw UnsafeTarget("Konflik isi dengan Drive. Ubah nama untuk menyimpan keduanya.")
            Action.UNCHANGED -> {
                if (sameTarget && old!!.sha256 == hash.sha && old.continuous(active.createdAt)) {
                    if (pending != null) sync.done(file.path)
                    skipped++
                    if (retryPath == null) checkDelete(file, old, hash)
                    return
                }
                existing!!
            }
            else -> transfer(file, parent, existing, hash, blocks)
        }
        guard(active)
        if (verified.parent != parent || verified.name != file.name || !verified.matches(hash))
            throw UnsafeTarget("Isi atau tujuan Drive belum terverifikasi")
        val stamp = System.currentTimeMillis()
        db.withTransaction {
            sync.save(Proof(file.path, active.uriString, parent, verified.id, file.name, file.bytes, hash.sha, stamp))
            sync.done(file.path)
            logs.insertLog(UploadLog(fileName = file.name, filePath = file.path, folderName = label,
                fileSize = file.bytes, lastModified = file.modified, status = UploadStatus.SUCCESS,
                driveFileId = verified.id, timestamp = stamp, sourceUri = active.uriString))
        }
        success++
    }

    private suspend fun transfer(file: LocalEntry, parent: String, remote: Remote?, hash: Digest, blocks: List<ByteArray>): Remote {
        val current = remote?.let {
            val latest = api.get(it.id)
            if (latest == null || latest.version != it.version || latest.parent != parent ||
                latest.name != file.name || latest.sha != it.sha) throw UnsafeTarget("Drive berubah saat diproses")
            latest
        }
        val key = identity(listOf(owner, active.uriString, parent, file.name, file.bytes, file.modified,
            hash.sha, file.mime, current?.id, current?.version).joinToString("\u0000"))
        var ticket = sync.pending(file.path)?.takeIf { it.fingerprint == key }
            ?: Pending(file.path, current?.id ?: api.generateId(), key).also { sync.save(it) }
        if (System.currentTimeMillis() - ticket.created !in 0 until 7 * DAY)
            ticket = ticket.copy(session = null)
        repeat(2) {
            guard(active)
            val resume = ticket.session != null
            val session = ticket.session ?: api.start(ticket.target, current, file.name, parent, file.mime, file.bytes)
                .also {
                    ticket = ticket.copy(session = it, created = System.currentTimeMillis())
                    sync.save(ticket)
                }
            try {
                val result = api.transfer(session, file.bytes, resume, { open(file) }, blocks, file.mime) { position ->
                    guard(active)
                    val now = SystemClock.elapsedRealtime()
                    if (now - lastProgress >= 750 || lastProgress == 0L) {
                        val percent = if (file.bytes == 0L) 0 else (100.0 * position / file.bytes).toInt()
                        val text = when {
                            resume -> AppStrings.notifResuming(file.name)
                            current != null -> AppStrings.notifUpdating(file.name)
                            else -> AppStrings.notifUploading(file.name)
                        }
                        control.status.value = "$text · $percent%"
                        setForeground(createForegroundInfo(text, percent, 100))
                        lastProgress = now
                    }
                }
                if (result.id != ticket.target || !result.matches(hash))
                    throw UnsafeTarget("Checksum hasil upload berbeda atau kosong")
                if (checksum(file) != hash) throw UnsafeTarget("File berubah selama upload")
                return api.get(result.id) ?: throw UnsafeTarget("Belum bisa memastikan hasil upload")
            } catch (e: DriveError) {
                // Never immediately replay a failed request. Discard a rejected session
                // while retaining its preallocated ID for reconciliation on the next pass.
                if (e.code in 400..499 && !e.transient) sync.save(ticket.copy(session = null))
                throw e
            } catch (_: DriveApi.Expired) {
                val found = api.get(ticket.target)
                if (found?.matches(hash) == true) return found
                if (found?.version != current?.version) throw UnsafeTarget("Tujuan sesi berubah")
                ticket = ticket.copy(session = null)
                sync.save(ticket)
            }
        }
        throw IOException("Expired session")
    }

    private suspend fun policy(): Retention = active.retention(settings.retention())

    private suspend fun checkDelete(file: LocalEntry, proof: Proof, hash: Digest) {
        val policy = this.policy()
        if (!policy.due(proof.verifiedAt, System.currentTimeMillis())) return
        // Only delete a previously verified, unchanged file, never on its first scan.
        if (!proof.continuous(active.createdAt) || proof.sha256 != hash.sha || proof.bytes != file.bytes ||
            file.modified <= 0 || file.modified > proof.verifiedAt) return
        if (resolver.persistedUriPermissions.none { it.isWritePermission && it.uri.toString() == active.uriString })
            throw UnsafeTarget("Tidak ada izin hapus lokal")
        if (file.uri.authority != "com.android.externalstorage.documents")
            throw UnsafeTarget("Hapus otomatis hanya untuk penyimpanan lokal Android")
        if (checksum(file) != hash) throw UnsafeTarget("Isi lokal berubah")
        val latest = api.get(proof.driveId)
        if (latest == null || !latest.matches(hash) || latest.parent != proof.parent || latest.name != file.name)
            throw UnsafeTarget("Verifikasi ulang Drive gagal, file lokal dipertahankan")
        guard(active)
        if (policy != this.policy() || sync.proof(file.path) != proof) return
        val doc = DocumentFile.fromSingleUri(applicationContext, file.uri) ?: throw FileNotFoundException()
        if (doc.length() != file.bytes || doc.lastModified() != file.modified || doc.name != file.name) return
        guard(active)
        if (policy != this.policy()) return
        if (!doc.delete()) throw UnsafeTarget("Backup aman, penyimpanan menolak penghapusan")
        sync.save(proof.copy(deletedAt = System.currentTimeMillis()))
        deleted++
    }

    private fun showCompletionNotification(failed: Int) {
        val id = "backup_complete_channel"
        val title = if (failed == 0) AppStrings.notifCompleteTitle else AppStrings.notifCompleteWithErrorTitle


        val notification = NotificationCompat.Builder(applicationContext, id)
            .setContentTitle(title)
            .setContentText(control.status.value)
            .setSmallIcon(if (failed == 0) R.drawable.ic_check_circle else R.drawable.ic_warning)
            .setAutoCancel(true)
            .build()

        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        runCatching { manager.notify(2, notification) }
    }

    private fun showPausedNotification() {
        val id = "backup_paused_channel"
        val title = AppStrings.notifPauseTitle
        val notification = NotificationCompat.Builder(applicationContext, id)
            .setContentTitle(title)
            .setContentText(control.status.value)
            .setSmallIcon(R.drawable.ic_notification_upload)
            .setAutoCancel(true)
            .build()

        val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        runCatching { manager.notify(3, notification) }
    }
    private data class SourceFolderRoute(
        val remoteFolderName: String,
        val logFolderName: String
    )

    private data class SourceFolderContext(
        val folder: BackupFolder,
        val leafName: String,
        val readablePath: String,
        val pathSegments: List<String>,
        val rootLabel: String
    )

    private fun buildSourceFolderRoutes(folders: List<BackupFolder>): Map<String, SourceFolderRoute> {
        val contexts = folders.map { buildSourceFolderContext(it) }

        val routes = mutableMapOf<String, SourceFolderRoute>()

        contexts.groupBy { it.leafName }.forEach { (_, group) ->
            if (group.size == 1) {
                val context = group.first()
                routes[context.folder.uriString] = SourceFolderRoute(
                    remoteFolderName = context.leafName,
                    logFolderName = context.folder.name.ifBlank { context.readablePath }
                )
                return@forEach
            }

            val uniqueRemoteNames = buildDisambiguatedRemoteNames(group)
            group.forEach { context ->
                routes[context.folder.uriString] = SourceFolderRoute(
                    remoteFolderName = uniqueRemoteNames.getValue(context.folder.uriString),
                    logFolderName = context.readablePath
                )
            }
        }

        val used = hashSetOf<String>()
        for ((key, route) in routes.toSortedMap()) {
            var candidate = route.remoteFolderName
            var index = 0
            while (!used.add(candidate)) {
                candidate = "${route.remoteFolderName} [${identity(key).take(12)}-${++index}]"
            }
            routes[key] = route.copy(remoteFolderName = candidate)
        }
        return routes
    }

    private fun buildSourceFolderContext(folder: BackupFolder): SourceFolderContext {
        val rawPath = (folder.uriString).toUri().lastPathSegment.orEmpty()
        val readablePath = when {
            rawPath == "home:" -> "Documents"
            rawPath.startsWith("home:") -> "Documents/${rawPath.removePrefix("home:")}"
            rawPath.startsWith("primary:") -> rawPath.removePrefix("primary:")
            rawPath.contains(":") -> rawPath.replace(":", "/")
            rawPath.isNotBlank() -> rawPath
            else -> folder.name
        }
            .trim('/')
            .ifBlank { folder.name.ifBlank { "Folder" } }

        val pathSegments = readablePath
            .split("/")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .ifEmpty { listOf(folder.name.ifBlank { "Folder" }) }

        val leafName = pathSegments.last().ifBlank { folder.name.ifBlank { "Folder" } }
        val rootLabel = when {
            rawPath == "home:" || rawPath.startsWith("home:") -> "Documents"
            rawPath.startsWith("primary:") -> "Primary"
            rawPath.contains(":") -> rawPath.substringBefore(":").replaceFirstChar { firstChar ->
                if (firstChar.isLowerCase()) firstChar.uppercase() else firstChar.toString()
            }
            else -> pathSegments.first()
        }

        return SourceFolderContext(
            folder = folder,
            leafName = leafName,
            readablePath = readablePath,
            pathSegments = pathSegments,
            rootLabel = rootLabel
        )
    }

    private fun buildDisambiguatedRemoteNames(group: List<SourceFolderContext>): Map<String, String> {
        val maxDepth = group.maxOf { maxOf(1, it.pathSegments.size - 1) }

        for (depth in 1..maxDepth) {
            val candidates = group.associate { context ->
                context.folder.uriString to buildDisambiguatedFolderName(context, depth)
            }

            if (candidates.values.distinct().size == group.size) {
                return candidates
            }
        }

        return group.associate { context ->
            val baseName = buildDisambiguatedFolderName(context, maxDepth)
            context.folder.uriString to "$baseName [${buildStableFolderSuffix(context.folder.uriString)}]"
        }
    }

    private fun buildDisambiguatedFolderName(context: SourceFolderContext, depth: Int): String {
        val ancestors = context.pathSegments.dropLast(1)
        val suffix = if (ancestors.isNotEmpty()) {
            ancestors.takeLast(depth.coerceAtMost(ancestors.size)).joinToString(" > ")
        } else {
            context.rootLabel
        }

        return if (suffix.isBlank() || suffix.equals(context.leafName, ignoreCase = true)) {
            context.leafName
        } else {
            "${context.leafName} ($suffix)"
        }
    }

    private fun buildStableFolderSuffix(value: String): String {
        val digest = MessageDigest.getInstance("MD5")
            .digest(value.toByteArray(Charsets.UTF_8))

        return digest.joinToString("") { "%02x".format(it) }.take(6)
    }

    private fun createForegroundInfo(progress: String, current: Int = 0, total: Int = 0): ForegroundInfo {
        val id = "backup_channel"
        val title = AppStrings.notifProgressTitle
        // Channel already created in ensureNotificationChannels() — no need to create here

        val builder = NotificationCompat.Builder(applicationContext, id)
            .setContentTitle(title)
            .setTicker(title)
            .setSmallIcon(R.drawable.ic_notification_upload)
            .setOngoing(true)
            .setOnlyAlertOnce(true)

        if (total > 0) {
            val bigTextStyle = NotificationCompat.BigTextStyle()
                .setBigContentTitle(title)
                .bigText(progress)

            builder.setStyle(bigTextStyle)
            builder.setContentText(progress)
            builder.setProgress(total, current, false)
            builder.setSubText("$current%")
        } else {
            builder.setContentText(progress)
            builder.setProgress(0, 0, true) // Indeterminate progress
        }

        return if (Build.VERSION.SDK_INT >= 29)
            ForegroundInfo(1, builder.build(), ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        else ForegroundInfo(1, builder.build())
    }

    // Create all notification channels once per Worker run (Android O+)
    private fun ensureNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(
                NotificationChannel("backup_channel", AppStrings.notifChannelName, NotificationManager.IMPORTANCE_LOW)
            )
            manager.createNotificationChannel(
                NotificationChannel("backup_complete_channel", AppStrings.notifChannelComplete, NotificationManager.IMPORTANCE_DEFAULT)
            )
            manager.createNotificationChannel(
                NotificationChannel("backup_paused_channel", AppStrings.notifChannelPaused, NotificationManager.IMPORTANCE_DEFAULT)
            )
        }
    }

    private fun isNetworkAvailable(): Boolean {
        val connectivityManager = applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val network = connectivityManager.activeNetwork ?: return false
            val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
            // NET_CAPABILITY_VALIDATED = Android has tested and confirmed internet works
            // NET_CAPABILITY_INTERNET = only means network CAN access internet (interface exists)
            capabilities.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        } else {
            @Suppress("DEPRECATION")
            val networkInfo = connectivityManager.activeNetworkInfo
            networkInfo != null && networkInfo.isConnected
        }
    }

    private fun isConnectedToWiFi(): Boolean {
        val connectivityManager = applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as android.net.ConnectivityManager

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val network = connectivityManager.activeNetwork ?: return false
            val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
            capabilities.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI)
        } else {
            @Suppress("DEPRECATION")
            val networkInfo = connectivityManager.activeNetworkInfo
            networkInfo != null && networkInfo.isConnected && networkInfo.type == android.net.ConnectivityManager.TYPE_WIFI
        }
    }

    private fun isCharging(): Boolean {
        val batteryManager = applicationContext.getSystemService(Context.BATTERY_SERVICE) as android.os.BatteryManager

        if (Build.VERSION.SDK_INT >= 23) return batteryManager.isCharging
        val intent = applicationContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        return (intent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0) != 0
    }
}
