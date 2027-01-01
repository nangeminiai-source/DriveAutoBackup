package com.nan.driveautobackup.ui.history

import androidx.core.net.toUri
import androidx.hilt.navigation.compose.hiltViewModel

import android.content.Intent
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.nan.driveautobackup.R
import com.nan.driveautobackup.data.local.UploadLog
import com.nan.driveautobackup.data.local.UploadStatus
import com.nan.driveautobackup.ui.dashboard.DashboardViewModel
import com.nan.driveautobackup.ui.components.StatusBarScrollEffect
import com.nan.driveautobackup.ui.theme.*
import androidx.compose.foundation.lazy.rememberLazyListState

private val CardShape = RoundedCornerShape(8.dp)
private val CardBorder: androidx.compose.foundation.BorderStroke @Composable get() = androidx.compose.foundation.BorderStroke(0.5.dp, Border)
private val FilterTabShape = RoundedCornerShape(20.dp)
private val SubtitleWhite = Color.White.copy(alpha = 0.85f)

// Enum for filter state (language-independent)
enum class HistoryFilter { ALL, SUCCESS, FAILED }

@Composable
fun HistoryScreen(
    dashboardViewModel: DashboardViewModel,
    modifier: Modifier = Modifier
) {
    var selectedFilter by rememberSaveable { mutableStateOf(HistoryFilter.ALL) }
    var page by rememberSaveable { mutableIntStateOf(0) }
    val en = AppStrings.language == "en"
    val lazyListState = key(selectedFilter, page) { rememberLazyListState() }
    val result by key(selectedFilter, page, en) {
        remember(selectedFilter, page, en) {
            dashboardViewModel.history(selectedFilter.takeUnless { it == HistoryFilter.ALL }?.name, page, en)
        }.collectAsState(initial = null)
    }
    var selected by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<Long?>(null) }
    val saveCopy = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        val item = selected
        if (uri != null && item != null) dashboardViewModel.restore(item, uri)
        selected = null
    }
    var expanded by rememberSaveable { mutableStateOf(hashMapOf<String, Boolean>()) }
    val data = result ?: run {
        Box(modifier.fillMaxSize().background(Background), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = Primary)
        }
        return
    }
    val totalCount = data.count
    val successCount = data.successCount
    val failedCount = data.failedCount

    // Get responsive dimensions
    val dimens = AppDimens.get()
    val primaryColor = Primary
    val screenHeightDp = LocalConfiguration.current.screenHeightDp.dp
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val greenHeightDp = LocalConfiguration.current.screenHeightDp * 0.18f + statusBarTop.value
    val isDarkTheme = LocalAppColors.current == DarkAppColors
    val backgroundColor = Background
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
                TextButton(enabled = data.hasNext, onClick = { page++ }) { Text("›") }
            }
        }
        // ============ GROUPED HISTORY ============
        historyRows(data.groups, expanded,
            onToggle = { date, open -> expanded = HashMap(expanded).apply { put(date, open) } },
            retry = { dashboardViewModel.triggerBackup(it) },
            restore = { selected = it.id; saveCopy.launch(it.fileName) }
        )

        if (data.groups.isEmpty()) {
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

internal fun LazyListScope.historyRows(
    groups: List<DateGroup>, expanded: Map<String, Boolean>,
    onToggle: (String, Boolean) -> Unit,
    retry: (UploadLog) -> Unit,
    restore: (UploadLog) -> Unit
) {
    groups.forEachIndexed { index, group ->
        val open = expanded[group.dateKey] ?: (index == 0)
        item(key = "day-${group.dateKey}", contentType = "day") {
            val margin = AppDimens.get().screenPaddingHorizontal
            Box(Modifier.padding(horizontal = margin).padding(top = 8.dp)) {
                DateHeader(group, open) { onToggle(group.dateKey, !open) }
            }
        }
        if (open) {
            itemsIndexed(group.logs, key = { _, entry -> entry.log.id },
                contentType = { _, _ -> "event" }) { i, entry ->
                val last = i == group.logs.lastIndex
                Box(Modifier.padding(horizontal = AppDimens.get().screenPaddingHorizontal)
                    .background(Card, if (last) BottomShape else androidx.compose.ui.graphics.RectangleShape)) {
                    HistoryRowContent(entry, !last, retry, restore)
                }
            }
        }
    }
}

private val TopShape = RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp)
private val BottomShape = RoundedCornerShape(bottomStart = 8.dp, bottomEnd = 8.dp)

@Composable
private fun DateHeader(group: DateGroup, isExpanded: Boolean, onToggle: () -> Unit) {
    val dimens = AppDimens.get()
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Card),
        shape = if (isExpanded) TopShape else CardShape,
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
            
        }
    }
}

@Composable
private fun HistoryRowContent(
    entry: HistoryItem, showDivider: Boolean,
    retry: (UploadLog) -> Unit, restore: (UploadLog) -> Unit
) {
    val log = entry.log
    val context = LocalContext.current
    val dimens = AppDimens.get()
    val isSuccess = log.status == UploadStatus.SUCCESS
    val isFailed = log.status == UploadStatus.FAILED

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
                        text = entry.subtitle,
                        fontSize = dimens.subtitleSize,
                        color = MutedForeground
                    )
                    
                }
                entry.hint?.let { Text(it, color = if (isFailed) Destructive else MutedForeground, fontSize = dimens.captionSize) }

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
                if (entry.canRestore) IconButton(onClick = { restore(log) }) {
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

// For backward compatibility
@Composable
fun HistoryContent(dashboardViewModel: DashboardViewModel = hiltViewModel()) =
    HistoryScreen(modifier = Modifier, dashboardViewModel = dashboardViewModel)

