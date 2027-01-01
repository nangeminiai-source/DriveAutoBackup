package com.nan.driveautobackup.ui.history

import com.nan.driveautobackup.data.local.*
import com.nan.driveautobackup.util.FormatUtils
import com.nan.driveautobackup.worker.Retention
import com.nan.driveautobackup.worker.retention
import java.text.SimpleDateFormat
import java.util.*

internal const val PAGE_SIZE = 50

internal data class HistoryItem(
    val log: UploadLog,
    val subtitle: String,
    val hint: String?,
    val canRestore: Boolean
)

internal data class DateGroup(
    val dateKey: String,
    val displayName: String,
    val fullDate: String,
    val logs: List<HistoryItem>,
    val successCount: Int,
    val failedCount: Int
)

internal data class HistoryPage(
    val groups: List<DateGroup>,
    val hasNext: Boolean,
    val count: Int,
    val successCount: Int,
    val failedCount: Int
)

// Room already applies the filter and sorts by timestamp and id. Keep that order.
internal fun buildHistoryPage(
    rows: List<HistoryRow>, sources: List<BackupFolder>, global: Retention,
    en: Boolean, now: Long = System.currentTimeMillis()
): HistoryPage {
    val sourceById = sources.associateBy { it.uriString }
    val locale = if (en) Locale.ENGLISH else Locale("id", "ID")
    val key = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val date = SimpleDateFormat("d MMM yyyy", locale)
    val time = SimpleDateFormat("HH:mm", locale)
    val deadline by lazy { SimpleDateFormat("dd MMM yyyy HH:mm", locale) }
    val today = key.format(Date(now))
    val yesterday = key.format(Calendar.getInstance().apply {
        timeInMillis = now
        add(Calendar.DAY_OF_YEAR, -1)
    }.time)
    val page = rows.take(PAGE_SIZE)
    val groups = page.groupBy { key.format(Date(it.log.timestamp)) }.map { (day, entries) ->
        val fullDate = date.format(Date(entries.first().log.timestamp))
        val title = when (day) {
            today -> if (en) "Today" else "Hari ini"
            yesterday -> if (en) "Yesterday" else "Kemarin"
            else -> fullDate
        }
        val items = entries.map { row ->
            val log = row.log
            val source = sourceById[log.sourceUri]
            val policy = source?.retention(global)
            val verified = row.verified
            val hint = when {
                log.status == UploadStatus.UNVERIFIED -> if (en) "Legacy record · not verified" else "Riwayat lama · belum diverifikasi"
                log.status == UploadStatus.FAILED -> log.errorMessage
                verified == null -> if (en) "Earlier record" else "Catatan terdahulu"
                row.removed != null -> if (en) "Local copy deleted" else "Salinan lokal dihapus"
                row.missing != null -> if (en) "Local copy not found" else "Salinan lokal tidak ditemukan"
                source?.isEnabled != true || policy == null || policy.delay == 0L -> null
                policy.since == 0L || (!policy.older && verified < policy.since) ->
                    if (en) "Protected" else "Dilindungi"
                else -> {
                    val at = deadline.format(Date(verified + policy.delay))
                    if (en) "Deletion check from $at" else "Cek hapus mulai $at"
                }
            }
            HistoryItem(log, "${FormatUtils.formatSize(log.fileSize)}  •  ${time.format(Date(log.timestamp))}",
                hint, verified != null && log.status == UploadStatus.SUCCESS && log.driveFileId != null)
        }
        DateGroup(day, title, fullDate, items,
            entries.count { it.log.status == UploadStatus.SUCCESS },
            entries.count { it.log.status == UploadStatus.FAILED })
    }
    return HistoryPage(groups, rows.size > PAGE_SIZE, page.size,
        groups.sumOf { it.successCount }, groups.sumOf { it.failedCount })
}
