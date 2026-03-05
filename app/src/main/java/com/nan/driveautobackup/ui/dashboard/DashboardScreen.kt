package com.nan.driveautobackup.ui.dashboard

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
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
import com.nan.driveautobackup.data.local.BackupFolder
import com.nan.driveautobackup.data.local.UploadLog
import com.nan.driveautobackup.data.local.UploadStatus
import com.nan.driveautobackup.ui.auth.AuthViewModel
import com.nan.driveautobackup.ui.components.BatteryOptimizationCard
import com.nan.driveautobackup.ui.components.StatusBarScrollEffect
import com.nan.driveautobackup.ui.folders.FoldersViewModel
import com.nan.driveautobackup.ui.theme.*
import androidx.compose.foundation.lazy.rememberLazyListState
import com.nan.driveautobackup.util.BatteryOptimizationHelper

private val CardShape = RoundedCornerShape(8.dp)
private val IconShape = RoundedCornerShape(12.dp)
private val SmallIconShape = RoundedCornerShape(8.dp)
private val ProgressBarShape = RoundedCornerShape(4.dp)
private val CardBorder: androidx.compose.foundation.BorderStroke @Composable get() = androidx.compose.foundation.BorderStroke(0.5.dp, Border)
private val PrimaryLight20: Color @Composable get() = Primary.copy(alpha = 0.2f)
private val SubtitleWhite = Color.White.copy(alpha = 0.85f)

@Composable
fun DashboardContent(
    viewModel: DashboardViewModel,
    foldersViewModel: FoldersViewModel,
    authViewModel: AuthViewModel,
    onNavigateToFolders: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    
    val account by authViewModel.user.collectAsState()
    val folders by foldersViewModel.folders.collectAsState()
    val recentLogs by viewModel.recentLogs.collectAsState()
    val totalFiles by viewModel.totalBackedUpFiles.collectAsState()
    val totalSize by viewModel.totalSizeBackedUp.collectAsState()
    val lastBackupTime by viewModel.lastBackupSuccessTime.collectAsState()
    val storageQuota by viewModel.storageQuota.collectAsState()
    val backupInterval by viewModel.backupInterval.collectAsState()
    val lastJobRunTime by viewModel.lastJobRunTime.collectAsState()
    val isBackupRunning by viewModel.isBackupRunning.collectAsState()
    
    // Battery optimization state - card shows until user actually disables optimization
    val isBatteryOptimized by viewModel.isBatteryOptimized.collectAsState()
    
    // Cache ONLY enabled folders for display (filter isEnabled = true first)
    val displayFolders = remember(folders) { folders.filter { it.isEnabled }.take(3) }
    
    // Cache recent logs for display
    val recentLogsToShow = remember(recentLogs) { recentLogs.take(5) }
    
    // Cache formatted values to reduce recomposition
    val formattedTotalSize = remember(totalSize) { formatSize(totalSize) }
    val totalFilesText = remember(totalFiles) { totalFiles.toString() }
    
    // Cache storage quota values
    val usageGB = remember(storageQuota) { storageQuota?.let { formatSize(it.usage) } ?: "..." }
    val limitGB = remember(storageQuota) { storageQuota?.let { formatSize(it.limit) } ?: "..." }
    val availableGB = remember(storageQuota) { storageQuota?.let { formatSize(it.limit - it.usage) } ?: "..." }
    val usageProgress = remember(storageQuota) { 
        storageQuota?.let { if (it.limit > 0) it.usage.toFloat() / it.limit.toFloat() else 0f } ?: 0f 
    }
    
    // Cache User Avatar string
    val avatarLetters = remember(account?.displayName) { account?.displayName?.take(2)?.uppercase() ?: "NA" }
    val displayUserName = remember(account?.displayName) { account?.displayName ?: "User" }

    // Cache Backup Button Colors
    val primaryColorValue = Primary 
    val buttonDisabledColor = remember(primaryColorValue) { primaryColorValue.copy(alpha = 0.7f) }

    // Get responsive dimensions
    val dimens = AppDimens.get()
    
    // Capture Primary color for drawBehind lambda
    val primaryColor = Primary
    val screenHeightDp = LocalConfiguration.current.screenHeightDp.dp
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val greenHeightDp = LocalConfiguration.current.screenHeightDp * 0.18f + statusBarTop.value
    val isDarkTheme = LocalAppColors.current == DarkAppColors
    val backgroundColor = Background
    val lazyListState = rememberLazyListState()

    // Box wrapper for StatusBarScrollEffect overlay
    Box(modifier = modifier.fillMaxSize()) {
    // Disable overscroll glow effect (no top/bottom edge glow)
    @OptIn(ExperimentalFoundationApi::class)
    CompositionLocalProvider(LocalOverscrollConfiguration provides null) {
    // LazyColumn - no horizontal/top padding so green background can go edge-to-edge
    LazyColumn(
        state = lazyListState,
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor),
        contentPadding = PaddingValues(bottom = dimens.screenPaddingBottom)
    ) {
        // ============ GREEN HEADER SECTION (scrollable) ============
        item(key = "header") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .drawWithCache {
                        // Draw green curved background — add statusBar height so visible area matches pre-edge-to-edge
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
                            text = "DriveAutoBackup",
                            fontSize = dimens.titleSize,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Text(
                            text = AppStrings.dashboardSubheader,
                            fontSize = dimens.bodySize,
                            fontWeight = FontWeight.Medium,
                            color = SubtitleWhite
                        )
                    }

                    // Battery Optimization Warning (conditional)
                    if (isBatteryOptimized) {
                        BatteryOptimizationCard(
                            onClick = {
                                BatteryOptimizationHelper.createRequestIgnoreBatteryOptimizationsIntent(context)?.let {
                                    context.startActivity(it)
                                }
                                viewModel.checkBatteryOptimization()
                            }
                        )
                    }

                    // Google Account Card
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = dimens.sectionSpacing),
                        colors = CardDefaults.cardColors(containerColor = Card),
                        shape = CardShape,
                        border = CardBorder,
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column(modifier = Modifier.padding(dimens.cardPadding)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(dimens.avatarSize)
                                        .clip(CircleShape)
                                        .background(Primary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = avatarLetters,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = dimens.bodySize
                                    )
                                }
                                Spacer(modifier = Modifier.width(dimens.iconTextSpacing))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = displayUserName,
                                        fontSize = dimens.sectionHeaderSize,
                                        fontWeight = FontWeight.Medium,
                                        color = Foreground
                                    )
                                    Text(
                                        text = AppStrings.googleDriveConnected,
                                        fontSize = dimens.subtitleSize,
                                        color = MutedForeground
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(dimens.sectionSpacing))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(text = "Storage Drive", fontSize = dimens.bodySize, color = MutedForeground)
                                Text(text = "$usageGB / $limitGB", fontSize = dimens.bodySize, fontWeight = FontWeight.SemiBold, color = Foreground)
                            }

                            Spacer(modifier = Modifier.height(dimens.itemSpacingSmall))

                            val (displayTotalProgress, displayBackupProgress) = remember(storageQuota, totalSize, usageProgress) {
                                val driveUsage = storageQuota?.usage ?: 0L
                                val minBarFraction = 0.03f
                                val minBackupFraction = 0.01f
                                val totalProg = if (usageProgress > 0f) usageProgress.coerceAtLeast(minBarFraction) else 0f
                                val backupRatioOfUsage = if (driveUsage > 0) totalSize.toFloat() / driveUsage.toFloat() else 0f
                                val calculatedBackupProgress = backupRatioOfUsage * totalProg
                                val backupProg = if (totalSize > 0) {
                                    calculatedBackupProgress.coerceAtLeast(minBackupFraction).coerceAtMost(totalProg)
                                } else 0f
                                Pair(totalProg, backupProg)
                            }

                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(dimens.progressBarHeight)
                                    .clip(ProgressBarShape)
                                    .background(Muted)
                            ) {
                                if (displayTotalProgress > 0f) {
                                    Box(modifier = Modifier.fillMaxWidth(displayTotalProgress.coerceIn(0f, 1f)).fillMaxHeight().background(MutedForeground))
                                }
                                if (displayBackupProgress > 0f) {
                                    Box(modifier = Modifier.fillMaxWidth(displayBackupProgress.coerceIn(0f, 1f)).fillMaxHeight().background(Primary))
                                }
                            }

                            Spacer(modifier = Modifier.height(dimens.itemSpacingSmall))
                            Text(text = "$availableGB ${AppStrings.available}", fontSize = dimens.subtitleSize, color = MutedForeground)
                        }
                    }
                }
            }
        }

        // ============ STATS CARDS ROW ============
        item(key = "stats_cards") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = dimens.screenPaddingHorizontal)
                    .padding(bottom = dimens.sectionSpacing),
                horizontalArrangement = Arrangement.spacedBy(dimens.itemSpacing)
            ) {
                // File di-backup
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = Card),
                    shape = CardShape,
                    border = CardBorder,
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(modifier = Modifier.padding(dimens.cardPadding)) {
                        Box(
                            modifier = Modifier
                                .size(dimens.iconContainerSizeSmall)
                                .clip(SmallIconShape)
                                .background(PrimaryLight20),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_cloud_upload),
                                contentDescription = null,
                                tint = Primary,
                                modifier = Modifier.size(dimens.iconSize)
                            )
                        }
                        Spacer(modifier = Modifier.height(dimens.itemSpacing))
                        Text(
                            text = totalFilesText,
                            fontSize = dimens.statNumberSize,
                            fontWeight = FontWeight.Bold,
                            color = Foreground
                        )
                        Text(
                            text = AppStrings.filesBackedUp,
                            fontSize = dimens.subtitleSize,
                            color = MutedForeground
                        )
                    }
                }

                // Storage dihemat
                Card(
                    modifier = Modifier.weight(1f),
                    colors = CardDefaults.cardColors(containerColor = Card),
                    shape = CardShape,
                    border = CardBorder,
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(modifier = Modifier.padding(dimens.cardPadding)) {
                        Box(
                            modifier = Modifier
                                .size(dimens.iconContainerSizeSmall)
                                .clip(SmallIconShape)
                                .background(PrimaryLight20),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_check_circle),
                                contentDescription = null,
                                tint = Primary,
                                modifier = Modifier.size(dimens.iconSize)
                            )
                        }
                        Spacer(modifier = Modifier.height(dimens.itemSpacing))
                        Text(
                            text = formattedTotalSize,
                            fontSize = dimens.statNumberSize,
                            fontWeight = FontWeight.Bold,
                            color = Foreground
                        )
                        Text(
                            text = AppStrings.storageSaved,
                            fontSize = dimens.subtitleSize,
                            color = MutedForeground
                        )
                    }
                }
            }
        }

        // ============ BACKUP BUTTON ============
        item(key = "backup_button") {
            Button(
                onClick = { 
                    if (!isBackupRunning) viewModel.triggerBackup() 
                },
                modifier = Modifier
                    .padding(horizontal = dimens.screenPaddingHorizontal)
                    .fillMaxWidth()
                    .height(dimens.buttonHeight),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isBackupRunning) buttonDisabledColor else Primary
                ),
                shape = CardShape,
                enabled = !isBackupRunning
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isBackupRunning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(dimens.iconSize),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(dimens.itemSpacingSmall))
                        Text(
                            text = AppStrings.processingBackup,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = dimens.buttonTextSize
                        )
                    } else {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_loading),
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(dimens.iconSize)
                        )
                        Spacer(modifier = Modifier.width(dimens.itemSpacingSmall))
                        Text(
                            text = AppStrings.backupNow,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = dimens.buttonTextSize
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.padding(horizontal = dimens.screenPaddingHorizontal).height(dimens.sectionSpacing))
        }

        // ============ BACKUP STATUS CARD ============
        if (lastBackupTime != null) {
            item(key = "backup_status") {
                val nextBackupTime = remember(lastJobRunTime, lastBackupTime, backupInterval) {
                    val now = System.currentTimeMillis()
                    val intervalMs = backupInterval * 60 * 1000
                    val baseTime = if (lastJobRunTime > 0) lastJobRunTime else lastBackupTime!!
                    
                    val expectedNext = baseTime + intervalMs
                    if (expectedNext > now) {
                        expectedNext
                    } else {
                        val timeSinceBase = now - baseTime
                        val cyclesMissed = timeSinceBase / intervalMs
                        baseTime + ((cyclesMissed + 1) * intervalMs)
                    }
                }
                
                val lastBackupFormatted = remember(lastBackupTime) { formatTimestamp(lastBackupTime!!) }
                
                Card(
                    modifier = Modifier
                        .padding(horizontal = dimens.screenPaddingHorizontal)
                        .fillMaxWidth()
                        .padding(bottom = dimens.sectionSpacing),
                    colors = CardDefaults.cardColors(containerColor = Card),
                    shape = CardShape,
                    border = CardBorder,
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(dimens.cardPadding),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(dimens.avatarSize)
                                .clip(CircleShape)
                                .background(SuccessLight),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_check_circle),
                                contentDescription = null,
                                tint = Success,
                                modifier = Modifier.size(dimens.iconSize)
                            )
                        }
                        Spacer(modifier = Modifier.width(dimens.iconTextSpacing))
                        Column {
                            Text(
                                text = AppStrings.lastBackupSuccess,
                                fontSize = dimens.sectionHeaderSize,
                                fontWeight = FontWeight.SemiBold,
                                color = Foreground
                            )
                            Text(
                                text = lastBackupFormatted,
                                fontSize = dimens.subtitleSize,
                                color = MutedForeground
                            )
                            
                            // Last Check Info - show when job last ran
                            if (lastJobRunTime > 0) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_loading),
                                        contentDescription = null,
                                        tint = MutedForeground,
                                        modifier = Modifier.size(dimens.iconSizeSmall)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    val lastJobRunFormatted = remember(lastJobRunTime) { formatTimestamp(lastJobRunTime) }
                                    Text(
                                        text = "${AppStrings.lastChecked}: $lastJobRunFormatted",
                                        fontSize = dimens.captionSize,
                                        lineHeight = dimens.subtitleLineHeight,
                                        color = MutedForeground
                                    )
                                }
                            }
                            
                            // Next Backup Info - ALWAYS show
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_history),
                                    contentDescription = null,
                                    tint = MutedForeground,
                                    modifier = Modifier.size(dimens.iconSizeSmall)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                val nextBackupFormatted = remember(nextBackupTime) { formatNextBackup(nextBackupTime) }
                                Text(
                                    text = "${AppStrings.nextBackup}: $nextBackupFormatted",
                                    fontSize = dimens.captionSize,
                                    lineHeight = dimens.subtitleLineHeight,
                                    color = MutedForeground
                                )
                            }
                        }
                    }
                }
            }
        }

        // ============ FOLDER AKTIF HEADER ============
        item(key = "folder_header") {
            Row(
                modifier = Modifier
                    .padding(horizontal = dimens.screenPaddingHorizontal)
                    .fillMaxWidth()
                    .padding(bottom = dimens.itemSpacing),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = AppStrings.activeFolders,
                    fontSize = dimens.sectionHeaderSize,
                    fontWeight = FontWeight.SemiBold,
                    color = Foreground
                )
                Text(
                    text = AppStrings.viewAll,
                    fontSize = dimens.bodySize,
                    color = Primary,
                    modifier = Modifier.clickable { onNavigateToFolders() }
                )
            }
        }

        // ============ FOLDER LIST - Each folder in its own Card ============
        items(displayFolders, key = { it.uriString }) { folder ->
            Box(modifier = Modifier.padding(horizontal = dimens.screenPaddingHorizontal)) {
                FolderCard(folder = folder)
            }
        }
        
        // ============ AKTIVITAS TERAKHIR ============
        if (recentLogsToShow.isNotEmpty()) {
            item(key = "activity_header") {
                Text(
                    text = AppStrings.recentActivity,
                    fontSize = dimens.sectionHeaderSize,
                    fontWeight = FontWeight.SemiBold,
                    color = Foreground,
                    modifier = Modifier.padding(horizontal = dimens.screenPaddingHorizontal).padding(top = dimens.sectionSpacing, bottom = dimens.itemSpacing)
                )
            }
            
            // Render all recent activities in a single Card to match AccountScreen styling
            item(key = "activity_list") {
                Card(
                    modifier = Modifier
                        .padding(horizontal = dimens.screenPaddingHorizontal)
                        .fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Card),
                    shape = CardShape,
                    border = CardBorder,
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column {
                        recentLogsToShow.forEachIndexed { index, log ->
                            ActivityRowInCard(log = log)
                            if (index < recentLogsToShow.lastIndex) {
                                Divider(
                                    modifier = Modifier.padding(horizontal = 16.dp),
                                    color = Border
                                )
                            }
                        }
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
fun FolderCard(folder: BackupFolder) {
    val dimens = AppDimens.get()
    
    // Cached icon styling - only recalculate when folder name changes
    val appColors = LocalAppColors.current
    val (iconBg, iconTint, iconRes) = remember(folder.name, appColors) {
        when {
            folder.name.contains("WhatsApp", ignoreCase = true) -> Triple(appColors.greenLight, appColors.greenDark, R.drawable.ic_whatsapp)
            folder.name.contains("Camera", ignoreCase = true) || folder.name.contains("DCIM", ignoreCase = true) -> Triple(appColors.blueLight, appColors.blueDark, R.drawable.ic_camera)
            folder.name.contains("Download", ignoreCase = true) -> Triple(appColors.purpleLight, appColors.purpleDark, R.drawable.ic_download)
            folder.name.contains("Video", ignoreCase = true) -> Triple(appColors.redLight, appColors.redDark, R.drawable.ic_video)
            else -> Triple(appColors.primaryLight, appColors.primary, R.drawable.ic_folder)
        }
    }

    val displayName = remember(folder.name) { 
        folder.name.substringAfterLast("/").substringAfterLast(":").ifEmpty { folder.name } 
    }
    val sizeText = remember(folder.totalSize) { formatSize(folder.totalSize) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = dimens.itemSpacing),
        colors = CardDefaults.cardColors(containerColor = Card),
        shape = CardShape,
        border = CardBorder,
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(dimens.cardPadding),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(dimens.avatarSize)
                    .clip(IconShape)
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = iconRes),
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(dimens.iconSize)
                )
            }
            Spacer(modifier = Modifier.width(dimens.iconTextSpacing))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = displayName,
                    fontSize = dimens.sectionHeaderSize,
                    fontWeight = FontWeight.Medium,
                    color = Foreground
                )
                Text(
                    text = "${folder.totalFiles} file • $sizeText",
                    fontSize = dimens.subtitleSize,
                    color = MutedForeground
                )
            }
            // Green dot indicator
            if (folder.isEnabled) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(Success, CircleShape)
                )
            }
        }
    }
}

@Composable
fun ActivityRowInCard(log: UploadLog) {
    val dimens = AppDimens.get()
    
    // Cache icon styling to prevent recalculation on every recomposition
    val appColors = LocalAppColors.current
    val (iconBg, iconTint, iconRes) = remember(log.status, appColors) {
        when (log.status) {
            UploadStatus.SUCCESS -> Triple(appColors.successLight, appColors.success, R.drawable.ic_check_circle)
            UploadStatus.FAILED -> Triple(appColors.redLight, appColors.redDark, R.drawable.ic_warning)
            UploadStatus.UPLOADING -> Triple(appColors.blueLight, appColors.blueDark, R.drawable.ic_loading)
        }
    }
    
    // Cache formatted time to prevent recalculation
    val timeText = remember(log.status, log.timestamp) {
        if (log.status == UploadStatus.UPLOADING) AppStrings.uploading else formatRelativeTime(log.timestamp)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = dimens.cardPadding, vertical = dimens.itemSpacing),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(dimens.iconContainerSize)
                .clip(CircleShape)
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(dimens.iconSize)
            )
        }
        Spacer(modifier = Modifier.width(dimens.iconTextSpacing))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = log.fileName,
                fontSize = dimens.subtitleSize,
                fontWeight = FontWeight.SemiBold,
                color = Foreground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = timeText,
                fontSize = dimens.subtitleSize,
                color = MutedForeground
            )
        }
    }
}

private fun formatSize(size: Long): String {
    val kb = size / 1024.0
    val mb = kb / 1024.0
    val gb = mb / 1024.0
    return when {
        gb >= 1.0 -> String.format("%.1f GB", gb)
        mb >= 1.0 -> String.format("%.1f MB", mb)
        kb >= 1.0 -> String.format("%.1f KB", kb)
        else -> "$size B"
    }
}

private val timeFormat = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
private val fullDateFormat = java.text.SimpleDateFormat("dd MMM yyyy, HH:mm", java.util.Locale.getDefault())
private val dateOnlyFormat = java.text.SimpleDateFormat("dd MMM yyyy", java.util.Locale.getDefault())

private fun formatTimestamp(timestamp: Long): String {
    val now = System.currentTimeMillis()
    val diff = now - timestamp
    
    val timeStr = timeFormat.format(java.util.Date(timestamp))
    
    return when {
        diff < 24 * 60 * 60 * 1000 -> "${AppStrings.today}, $timeStr"
        diff < 48 * 60 * 60 * 1000 -> "${AppStrings.yesterday}, $timeStr"
        else -> fullDateFormat.format(java.util.Date(timestamp))
    }
}

private fun formatNextBackup(timestamp: Long): String {
    val now = System.currentTimeMillis()
    val diff = timestamp - now
    val timeStr = timeFormat.format(java.util.Date(timestamp))

    if (diff < 0) return "$timeStr (${AppStrings.soon})"

    val hours = diff / (1000 * 60 * 60)
    val minutes = (diff / (1000 * 60)) % 60
    
    val durationStr = if (hours > 0) {
        AppStrings.hoursLater(hours)
    } else {
        AppStrings.minutesLater(minutes)
    }
    
    return "$timeStr ($durationStr)"
}

private fun formatRelativeTime(timestamp: Long): String {
    val now = System.currentTimeMillis()
    val diff = now - timestamp
    val seconds = diff / 1000
    val minutes = seconds / 60
    val hours = minutes / 60
    val days = hours / 24

    return when {
        minutes < 1 -> AppStrings.justNow
        minutes < 60 -> AppStrings.minutesAgo(minutes)
        hours < 24 -> AppStrings.hoursAgo(hours)
        days < 7 -> AppStrings.daysAgo(days)
        else -> dateOnlyFormat.format(java.util.Date(timestamp))
    }
}
