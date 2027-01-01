package com.nan.driveautobackup

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.nan.driveautobackup.data.local.*
import com.nan.driveautobackup.ui.history.*
import com.nan.driveautobackup.ui.main.TabContent
import com.nan.driveautobackup.ui.theme.DriveAutoBackupTheme
import com.nan.driveautobackup.worker.Retention
import org.junit.Rule
import org.junit.Test

class HistoryUiTest {
    @get:Rule val rule = createComposeRule()

    @Test fun sameDayEventsAreLazyAndTabRestoresPosition() {
        val tab = mutableStateOf(3)
        val now = System.currentTimeMillis()
        val rows = List(50) { i ->
            HistoryRow(UploadLog(id = i + 1L, fileName = "photo-$i", fileSize = 10,
                timestamp = now, status = UploadStatus.SUCCESS), now, null, null)
        }
        val data = buildHistoryPage(rows, emptyList(), Retention(0, 0, false), true, now)
        rule.setContent {
            DriveAutoBackupTheme {
                TabContent(tab.value) {
                    if (tab.value == 3) {
                        LazyColumn(Modifier.height(300.dp).testTag("logs")) {
                            historyRows(data.groups, emptyMap(), { _, _ -> }, {}, {})
                        }
                    }
                }
            }
        }
        rule.onNodeWithText("photo-0").assertExists()
        rule.onNodeWithText("photo-49").assertDoesNotExist()
        rule.onNodeWithTag("logs").performScrollToIndex(36)
        rule.onNodeWithText("photo-35").assertIsDisplayed()
        rule.runOnIdle { tab.value = 0 }
        rule.onNodeWithTag("logs").assertDoesNotExist()
        rule.runOnIdle { tab.value = 3 }
        rule.onNodeWithText("photo-35").assertIsDisplayed()
    }
}
