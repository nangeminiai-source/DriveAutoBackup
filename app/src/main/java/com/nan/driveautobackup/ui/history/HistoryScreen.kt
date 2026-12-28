package com.nan.driveautobackup.ui.history

import androidx.core.net.toUri
import com.nan.driveautobackup.worker.Retention
import com.nan.driveautobackup.worker.retention

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nan.driveautobackup.R
import com.nan.driveautobackup.data.local.UploadLog
import com.nan.driveautobackup.data.local.UploadStatus
import com.nan.driveautobackup.ui.dashboard.DashboardViewModel
import com.nan.driveautobackup.util.FormatUtils
import com.nan.driveautobackup.ui.components.StatusBarScrollEffect
import com.nan.driveautobackup.ui.theme.*
import androidx.compose.foundation.lazy.rememberLazyListState
import java.text.SimpleDateFormat
import java.util.*

private val CardShape = RoundedCornerShape(8.dp)
private val CardBorder: androidx.compose.foundation.BorderStroke @Composable get() = androidx.compose.foundation.BorderStroke(0.5.dp, Border)
private val FilterTabShape = RoundedCornerShape(20.dp)
private val SubtitleWhite = Color.White.copy(alpha = 0.85f)

// Data class for grouped logs
data class DateGroup(
    val dateKey: String,        // "today", "yesterday", "2026-01-03"
    val displayName: String,    // "Hari ini", "Kemarin", "3 Jan 2026"
    val fullDate: String,       // "8 Jan 2026"
    val logs: List<UploadLog>,
    val successCount: Int,
    val failedCount: Int
)

// Enum for filter state (language-independent)
enum class HistoryFilter { ALL, SUCCESS, FAILED }

@Composable
fun HistoryScreen(
    dashboardViewModel: DashboardViewModel,
    modifier: Modifier = Modifier
) {
    var selectedFilter by remember { mutableStateOf(HistoryFilter.ALL) }
    var page by remember { mutableIntStateOf(0) }
    val rows by key(selectedFilter, page) { remember(selectedFilter, page) {
        dashboardViewModel.history(selectedFilter.takeUnless { it == HistoryFilter.ALL }?.name, page)
    }.collectAsState(initial = emptyList()) }
    val recentLogs = rows.take(50).map { it.log }
    val sources by dashboardViewModel.rules.collectAsState()
    val age by dashboardViewModel.autoDeleteAge.collectAsState()
    val since by dashboardViewModel.autoDeleteEnabledAt.collectAsState()
    val older by dashboardViewModel.autoDeleteApplyPrevious.collectAsState()
    val info = rows.associate { row ->
        val source = sources.find { it.uriString == row.log.sourceUri }
        val policy = source?.retention(Retention(age, since, older))
        val verified = row.verified
        val en = AppStrings.language == "en"
        val hint = when {
            row.log.status == UploadStatus.UNVERIFIED -> if (en) "Legacy record · not verified" else "Riwayat lama · belum diverifikasi"
            row.log.status == UploadStatus.FAILED -> row.log.errorMessage
            verified == null -> if (en) "Earlier record" else "Catatan terdahulu"
            row.removed != null -> if (en) "Local copy deleted" else "Salinan lokal dihapus"
            row.missing != null -> if (en) "Local copy not found" else "Salinan lokal tidak ditemukan"
            source?.isEnabled != true || policy == null || policy.delay == 0L -> null
            policy.since == 0L || (!policy.older && verified < policy.since) ->
                if (en) "Protected" else "Dilindungi"
            else -> {
                val day = SimpleDateFormat("dd MMM yyyy HH:mm", Locale.getDefault())
                    .format(Date(verified + policy.delay))
                if (en) "Deletion check from $day" else "Cek hapus mulai $day"
            }
        }
        row.log.id to Pair(hint, verified != null)
    }
    var selected by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<Long?>(null) }
    val saveCopy = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        val item = selected
        if (uri != null && item != null) dashboardViewModel.restore(item, uri)
        selected = null
    }
    val expandedGroups = remember { mutableStateMapOf<String, Boolean>() }

    // Cached counts
    val totalCount = remember(recentLogs) { recentLogs.size }
    val successCount = remember(recentLogs) { recentLogs.count { it.status == UploadStatus.SUCCESS } }
    val failedCount = remember(recentLogs) { recentLogs.count { it.status == UploadStatus.FAILED } }

    // Filter logs
    val filteredLogs = remember(selectedFilter, recentLogs) {
        when (selectedFilter) {
            HistoryFilter.SUCCESS -> recentLogs.filter { it.status == UploadStatus.SUCCESS }
            HistoryFilter.FAILED -> recentLogs.filter { it.status == UploadStatus.FAILED }
            HistoryFilter.ALL -> recentLogs
        }
    }
    
    // Group logs by date
    val groupedLogs = remember(filteredLogs) {
        groupLogsByDate(filteredLogs)
    }
    
    // Initialize expanded state - only "today" expanded by default
    LaunchedEffect(groupedLogs) {
        groupedLogs.forEach { group ->
            if (!expandedGroups.containsKey(group.dateKey)) {
                expandedGroups[group.dateKey] = group == groupedLogs.firstOrNull()
            }
        }
    }

    // Get responsive dimensions
    val dimens = AppDimens.get()
    val primaryColor = Primary
    val screenHeightDp = LocalConfiguration.current.screenHeightDp.dp
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val greenHeightDp = LocalConfiguration.current.screenHeightDp * 0.18f + statusBarTop.value
    val isDarkTheme = LocalAppColors.current == DarkAppColors
    val backgroundColor = Background
    val lazyListState = rememberLazyListState()
    LaunchedEffect(page, selectedFilter) { lazyListState.scrollToItem(0) }
    
    // Box wrapper for StatusBarScrollEffect overlay
    Box(modifier = modifier.fillMaxSize()) {
    // Disable overscroll glow effect (no top/bottom edge glow)
    @OptIn(ExperimentalFoundationApi::class)
    CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
    LazyColumn(
        state = lazyListState,
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor),
        contentPadding = PaddingValues(bottom = dimens.screenPaddingBottom)
    ) {
        // ============ GREEN HEADER SECTION (scrollable) ============
        item(key = "green_header") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .drawWithCache {
                        val greenHeight = (screenHeightDp * 0.18f).toPx() + statusBarTop.toPx()
                        val cornerRadiusPx = 32.dp.toPx()
                        val path = Path().apply {
                            addRoundRect(
                                RoundRect(
                                    rect = Rect(0f, 0f, size.width, greenHeight),
                                    topLeft = CornerRadius.Zero,
                                    topRight = CornerRadius.Zero,
                                    bottomLeft = CornerRadius(cornerRadiusPx),
                                    bottomRight = CornerRadius(cornerRadiusPx)
                                )
                            )
                        }
                        onDrawBehind {
                            drawPath(path, color = primaryColor)
                        }
                    }
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = dimens.screenPaddingHorizontal,
                            end = dimens.screenPaddingHorizontal,
                            top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + dimens.screenPaddingTop
                        )
                ) {
                    // Header
                    Column(modifier = Modifier.padding(bottom = dimens.sectionSpacing)) {
                        Text(
                            text = AppStrings.historyTitle,
                            fontSize = dimens.titleSize,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Text(
                            text = AppStrings.historySubtitle,
                            fontSize = dimens.bodySize,
                            fontWeight = FontWeight.Medium,
                            color = SubtitleWhite
                        )
                    }

                    // Summary Stats
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = dimens.sectionSpacing),
                        horizontalArrangement = Arrangement.spacedBy(dimens.itemSpacingSmall)
                    ) {
                        Card(
                            modifier = Modifier.weight(1f),
                            colors = CardDefaults.cardColors(containerColor = Card),
                            shape = CardShape,
                            border = CardBorder,
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Column(modifier = Modifier.padding(dimens.cardPaddingSmall), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(text = "$totalCount", fontSize = dimens.statNumberSize, fontWeight = FontWeight.Bold, color = Foreground)
                                Text(text = "Total File", fontSize = dimens.subtitleSize, color = MutedForeground)
                            }
                        }
                        Card(
                            modifier = Modifier.weight(1f),
                            colors = CardDefaults.cardColors(containerColor = Card),
                            shape = CardShape,
                            border = CardBorder,
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Column(modifier = Modifier.padding(dimens.cardPaddingSmall), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(text = "$successCount", fontSize = dimens.statNumberSize, fontWeight = FontWeight.Bold, color = Foreground)
                                Text(text = AppStrings.success, fontSize = dimens.subtitleSize, color = MutedForeground)
                            }
                        }
                        Card(
                            modifier = Modifier.weight(1f),
                            colors = CardDefaults.cardColors(containerColor = Card),
                            shape = CardShape,
                            border = CardBorder,
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Column(modifier = Modifier.padding(dimens.cardPaddingSmall), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(text = "$failedCount", fontSize = dimens.statNumberSize, fontWeight = FontWeight.Bold, color = Foreground)
                                Text(text = AppStrings.failed, fontSize = dimens.subtitleSize, color = MutedForeground)
                            }
                        }
                    }
                }
            }
        }

        // ============ FILTER TABS ============
        item(key = "filters") {
            Row(
                modifier = Modifier
                    .padding(horizontal = dimens.screenPaddingHorizontal)
                    .horizontalScroll(rememberScrollState())
                    .padding(bottom = dimens.sectionSpacing),
                horizontalArrangement = Arrangement.spacedBy(dimens.itemSpacingSmall)
            ) {
                val filters = listOf(
                    HistoryFilter.ALL to AppStrings.all,
                    HistoryFilter.SUCCESS to AppStrings.success,
                    HistoryFilter.FAILED to AppStrings.failed
                )
                filters.forEach { (filter, label) ->
                    val isSelected = selectedFilter == filter
                    Box(
                        modifier = Modifier
                            .clip(FilterTabShape)
                            .background(if (isSelected) Foreground else Card)
                            .clickable { page = 0; selectedFilter = filter }
                            .padding(horizontal = dimens.cardPadding, vertical = dimens.itemSpacingSmall)
                    ) {
                        Text(
                            text = label,
                            fontSize = dimens.bodySize,
                            fontWeight = FontWeight.Medium,
                            color = if (isSelected) Background else MutedForeground,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically) {
                TextButton(enabled = page > 0, onClick = { page-- }) { Text("‹") }
                Text(if (AppStrings.language == "en") "Page ${page + 1} · 50/page · 90 days"
                    else "Halaman ${page + 1} · 50/halaman · 90 hari", color = Foreground, fontSize = dimens.captionSize)
                TextButton(enabled = rows.size > 50, onClick = { page++ }) { Text("›") }
            }
        }
        // ============ GROUPED HISTORY ============
        groupedLogs.forEach { group ->
            item(key = "group_${group.dateKey}") {
                Box(modifier = Modifier.padding(horizontal = dimens.screenPaddingHorizontal)) {
                ExpandableDateCard(
                    group = group,
                    isExpanded = expandedGroups[group.dateKey] ?: false,
                    onToggle = {
                        expandedGroups[group.dateKey] = !(expandedGroups[group.dateKey] ?: false)
                    },
                    info = info,
                    retry = { dashboardViewModel.triggerBackup(it) },
                    restore = { selected = it.id; saveCopy.launch(it.fileName) }
                )
                }
            }
        }

        // ============ EMPTY STATE ============
        if (filteredLogs.isEmpty()) {
            item(key = "empty") {
                Box(
                    modifier = Modifier
                        .padding(horizontal = dimens.screenPaddingHorizontal)
                        .fillMaxWidth()
                        .padding(vertical = 40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_history),
                            contentDescription = null,
                            tint = MutedForeground,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = AppStrings.noHistory,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium,
                            color = MutedForeground
                        )
                    }
                }
            }
        }
    }
    } // CompositionLocalProvider
    
    // Status bar overlay — animates green → background based on scroll
    StatusBarScrollEffect(
        lazyListState = lazyListState,
        greenHeightDp = greenHeightDp,
        startColor = primaryColor,
        endColor = backgroundColor,
        isDarkTheme = isDarkTheme
    )
    } // Box
}

@Composable
fun ExpandableDateCard(
    group: DateGroup,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    info: Map<Long, Pair<String?,Boolean>>,
    retry: (UploadLog) -> Unit,
    restore: (UploadLog) -> Unit
) {
    val dimens = AppDimens.get()
    
    // Single Card containing header + expandable content
    // Always has 4 rounded corners (2 top + 2 bottom)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp), // Always 8dp gap between groups
        colors = CardDefaults.cardColors(containerColor = Card),
        shape = CardShape,
        border = CardBorder,
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column {
            // ============ HEADER (always visible, clickable) ============
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggle() }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Expand/Collapse arrow
                Icon(
                    imageVector = if (isExpanded) Icons.Default.KeyboardArrowDown else Icons.Default.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MutedForeground,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                
                // Date info
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = group.displayName,
                        fontSize = dimens.subtitleSize,
                        fontWeight = FontWeight.SemiBold,
                        color = Foreground
                    )
                    Text(
                        text = group.fullDate,
                        fontSize = dimens.subtitleSize,
                        color = MutedForeground
                    )
                }
                
                // Stats summary
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (group.successCount > 0) {
                        Text(
                            text = "${group.successCount} ${AppStrings.successLower}",
                            fontSize = dimens.subtitleSize,
                            color = Success,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    if (group.failedCount > 0) {
                        if (group.successCount > 0) {
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(
                            text = "${group.failedCount} ${AppStrings.failedLower}",
                            fontSize = dimens.subtitleSize,
                            color = Destructive,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "${group.logs.size} ${AppStrings.files}",
                        fontSize = dimens.subtitleSize,
                        color = MutedForeground
                    )
                }
            }
            
            // ============ EXPANDED CONTENT (animated) ============
            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically(),
                exit = shrinkVertically()
            ) {
                Column {
                    // Divider between header and items
                    Divider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = Border,
                        thickness = 0.5.dp
                    )
                    
                    // Log items
                    group.logs.forEachIndexed { index, log ->
                        val isLast = index == group.logs.lastIndex
                        CompactLogRowInCard(log = log, showDivider = !isLast, info = info[log.id], retry = retry, restore = restore)
                    }
                }
            }
        }
    }
}

// Log row inside the expandable card (no separate Card wrapper)
@Composable
fun CompactLogRowInCard(log: UploadLog, showDivider: Boolean, info: Pair<String?, Boolean>?, retry: (UploadLog) -> Unit, restore: (UploadLog) -> Unit) {
    val context = LocalContext.current
    val dimens = AppDimens.get()
    val isSuccess = log.status == UploadStatus.SUCCESS
    val isFailed = log.status == UploadStatus.FAILED
    
    // DEBUG: Auto Delete countdown logic
    val fileSizeText = remember(log.fileSize) { FormatUtils.formatSize(log.fileSize) }
    // Cached formatters
    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val timeText = remember(log.timestamp) { timeFormat.format(Date(log.timestamp)) }
    
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Filename + info
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = log.fileName,
                    fontSize = dimens.subtitleSize,
                    fontWeight = FontWeight.Medium,
                    color = Foreground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "$fileSizeText  •  $timeText",
                        fontSize = dimens.subtitleSize,
                        color = MutedForeground
                    )
                    
                }
                info?.first?.let { Text(it, color = if (isFailed) Destructive else MutedForeground, fontSize = dimens.captionSize) }

            }
            
            Spacer(modifier = Modifier.width(8.dp))
            
            // Status icon
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(if (isSuccess) SuccessLight else if (isFailed) DestructiveLight else PrimaryLight),
                contentAlignment = Alignment.Center
            ) {
                when {
                    log.status == UploadStatus.UNVERIFIED -> Icon(
                        painterResource(R.drawable.ic_info), "Belum diverifikasi", tint = Primary,
                        modifier = Modifier.size(14.dp)
                    )
                    isSuccess -> Icon(
                        painter = painterResource(id = R.drawable.ic_check_circle),
                        contentDescription = "Success",
                        tint = Success,
                        modifier = Modifier.size(14.dp)
                    )
                    isFailed -> Icon(
                        painter = painterResource(id = R.drawable.ic_close),
                        contentDescription = "Failed",
                        tint = Destructive,
                        modifier = Modifier.size(14.dp)
                    )
                    else -> CircularProgressIndicator(
                        modifier = Modifier.size(14.dp),
                        color = Primary,
                        strokeWidth = 1.5.dp
                    )
                }
            }
            
            Spacer(modifier = Modifier.width(8.dp))
            
            // Action icon: Drive link for success, Retry for failed
            if (isSuccess && log.driveFileId != null) {
                if (info?.second == true) IconButton(onClick = { restore(log) }) {
                    Icon(painterResource(R.drawable.ic_download), "Simpan salinan", tint = Primary)
                }
                Icon(
                    painter = painterResource(id = R.drawable.ic_external_link),
                    contentDescription = "Buka di Drive",
                    tint = Primary,
                    modifier = Modifier
                        .size(20.dp)
                        .clickable {
                            val driveUrl = "https://drive.google.com/file/d/${log.driveFileId}/view"
                            val intent = Intent(Intent.ACTION_VIEW, (driveUrl).toUri())
                            runCatching { context.startActivity(intent) }
                        }
                )
            } else if (isFailed && log.sourceUri != null) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_refresh),
                    contentDescription = "Coba Lagi",
                    tint = Primary,
                    modifier = Modifier
                        .size(20.dp)
                        .clickable { retry(log) }
                )
            } else {
                // Placeholder to maintain alignment
                Spacer(modifier = Modifier.size(20.dp))
            }
        }
        
        // Divider between items (not on last item)
        if (showDivider) {
            Divider(
                modifier = Modifier.padding(horizontal = 16.dp),
                color = Border,
                thickness = 0.5.dp
            )
        }
    }
}

// Keep old functions for backward compatibility (can be removed later)
private fun groupLogsByDate(logs: List<UploadLog>): List<DateGroup> {
    val today = Calendar.getInstance()
    val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
    
    val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    val displayFormat = SimpleDateFormat("d MMM yyyy", Locale("id", "ID"))
    
    val todayKey = dateFormat.format(today.time)
    val yesterdayKey = dateFormat.format(yesterday.time)
    
    return logs
        .groupBy { log ->
            dateFormat.format(Date(log.timestamp))
        }
        .map { (dateKey, logsForDate) ->
            val displayName = when (dateKey) {
                todayKey -> AppStrings.today
                yesterdayKey -> AppStrings.yesterday
                else -> {
                    val date = dateFormat.parse(dateKey)
                    if (date != null) displayFormat.format(date) else dateKey
                }
            }
            
            val fullDate = try {
                val date = dateFormat.parse(dateKey)
                if (date != null) displayFormat.format(date) else dateKey
            } catch (e: Exception) {
                dateKey
            }
            
            DateGroup(
                dateKey = when (dateKey) {
                    todayKey -> "today"
                    yesterdayKey -> "yesterday"
                    else -> dateKey
                },
                displayName = displayName,
                fullDate = fullDate,
                logs = logsForDate.sortedByDescending { it.timestamp },
                successCount = logsForDate.count { it.status == UploadStatus.SUCCESS },
                failedCount = logsForDate.count { it.status == UploadStatus.FAILED }
            )
        }
        .sortedByDescending { group ->
            when (group.dateKey) {
                "today" -> Long.MAX_VALUE
                "yesterday" -> Long.MAX_VALUE - 1
                else -> try {
                    dateFormat.parse(group.dateKey)?.time ?: 0L
                } catch (e: Exception) { 0L }
            }
        }
}

// For backward compatibility
@Composable
fun HistoryContent(dashboardViewModel: DashboardViewModel = hiltViewModel()) =
    HistoryScreen(modifier = Modifier, dashboardViewModel = dashboardViewModel)

