package com.nan.driveautobackup

import com.nan.driveautobackup.data.local.*
import com.nan.driveautobackup.ui.history.buildHistoryPage
import com.nan.driveautobackup.worker.Retention
import org.junit.Assert.*
import org.junit.Test

class HistoryPageTest {
    private val now = 1700000000000L
    private fun row(id: Long, status: UploadStatus = UploadStatus.SUCCESS) = HistoryRow(
        UploadLog(id = id, fileName = "same.pdf", fileSize = 42, status = status,
            timestamp = now, driveFileId = "file-$id", errorMessage = "offline"),
        verified = now, removed = null, missing = null
    )
    private fun page(rows: List<HistoryRow>, en: Boolean = false) =
        buildHistoryPage(rows, emptyList(), Retention(0, 0, false), en, now)

    @Test fun pageKeepsDaoOrderAndExcludesLookahead() {
        val rows = (51L downTo 1L).map { row(it) }
        val data = page(rows)
        assertTrue(data.hasNext)
        assertEquals(50, data.count)
        assertEquals(50, data.successCount)
        assertEquals("Hari ini", data.groups.single().displayName)
        assertEquals((51L downTo 2L).toList(), data.groups.single().logs.map { it.log.id })
        assertFalse(page(rows.dropLast(1)).hasNext)
        assertTrue(page(emptyList()).groups.isEmpty())
    }

    @Test fun actionsAndWarningsRemainBoundToEvidence() {
        val data = page(listOf(row(6).copy(removed = now), row(5).copy(missing = now),
            row(4).copy(verified = null), row(3, UploadStatus.UNVERIFIED),
            row(2, UploadStatus.FAILED), row(1).let { it.copy(log = it.log.copy(driveFileId = null)) }), true)
        val group = data.groups.single()
        assertEquals("Today", group.displayName)
        assertEquals(4, data.successCount)
        assertEquals(1, data.failedCount)
        assertEquals(listOf(6L, 5L), group.logs.filter { it.canRestore }.map { it.log.id })
        assertEquals("Local copy deleted", group.logs[0].hint)
        assertEquals("Local copy not found", group.logs[1].hint)
        assertEquals("Earlier record", group.logs[2].hint)
        assertEquals("offline", group.logs[4].hint)
    }
}
