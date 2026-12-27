package com.nan.driveautobackup.ui.settings

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import com.nan.driveautobackup.R
import com.nan.driveautobackup.ui.components.CustomSwitch
import com.nan.driveautobackup.ui.components.FileTypeFilterDialog
import com.nan.driveautobackup.ui.components.StatusBarScrollEffect

import com.nan.driveautobackup.ui.theme.*
import androidx.compose.foundation.lazy.rememberLazyListState

// Pre-computed shapes to avoid recreation on every recomposition
private val CardShape = RoundedCornerShape(8.dp)
private val IconShape = RoundedCornerShape(12.dp)
private val CardBorder: androidx.compose.foundation.BorderStroke @Composable get() = androidx.compose.foundation.BorderStroke(0.5.dp, Border)
private val SubtitleWhite = Color.White.copy(alpha = 0.85f)

@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    modifier: Modifier = Modifier
) {
    // Collect persistent settings from ViewModel
    val wifiOnly by viewModel.wifiOnly.collectAsState()
    val chargingOnly by viewModel.chargingOnly.collectAsState()
    
    // File type filter states
    val filterImages by viewModel.filterImages.collectAsState()
    val filterVideos by viewModel.filterVideos.collectAsState()
    val filterDocuments by viewModel.filterDocuments.collectAsState()
    val filterAudio by viewModel.filterAudio.collectAsState()
    val filterOthers by viewModel.filterOthers.collectAsState()
    
    // Dialog state
    var showFilterDialog by remember { mutableStateOf(false) }
    var showMinSizeDialog by remember { mutableStateOf(false) }
    
    // Get display text for current filter selection
    val filterDisplayText = viewModel.getFilterDisplayText(
        filterImages, filterVideos, filterDocuments, filterAudio, filterOthers
    )
    
    // Min/Max file size
    val minFileSize by viewModel.minFileSize.collectAsState()
    val maxFileSize by viewModel.maxFileSize.collectAsState()
    val fileSizeFilterDisplayText = viewModel.getFileSizeFilterDisplayText(minFileSize, maxFileSize)
    
    // Show filter dialog if needed
    if (showFilterDialog) {
        FileTypeFilterDialog(
            images = filterImages,
            videos = filterVideos,
            documents = filterDocuments,
            audio = filterAudio,
            others = filterOthers,
            onFilterChanged = { img, vid, doc, aud, oth ->
                viewModel.filters(img, vid, doc, aud, oth)
            },
            onDismiss = { showFilterDialog = false }
        )
    }
    
    // Show file size filter dialog if needed
    if (showMinSizeDialog) {
        com.nan.driveautobackup.ui.components.FileSizeFilterDialog(
            currentMinSize = minFileSize,
            currentMaxSize = maxFileSize,
            onSizeSelected = { min, max ->
                viewModel.sizes(min, max)
            },
            onDismiss = { showMinSizeDialog = false }
        )
    }
    
    // Backup interval
    val backupInterval by viewModel.backupInterval.collectAsState()
    val backupIntervalDisplayText = viewModel.getBackupIntervalDisplayText(backupInterval)
    var showScheduleDialog by remember { mutableStateOf(false) }
    
    // Create scheduler
    val context = LocalContext.current
    val backupScheduler = remember { com.nan.driveautobackup.worker.BackupScheduler(context) }
    
    // Show schedule dialog if needed
    if (showScheduleDialog) {
        com.nan.driveautobackup.ui.components.BackupScheduleDialog(
            currentInterval = backupInterval,
            onIntervalSelected = { 
                viewModel.setBackupInterval(it)
                backupScheduler.schedulePeriodicBackup(it) // Re-schedule WorkManager
            },
            onDismiss = { showScheduleDialog = false }
        )
    }
    
    // Auto Delete
    val autoDelete by viewModel.autoDelete.collectAsState()
    val autoDeleteDisplayText = viewModel.getAutoDeleteDisplayText(autoDelete)
    var showAutoDeleteDialog by remember { mutableStateOf(false) }
    
    // Show auto delete dialog if needed
    if (showAutoDeleteDialog) {
        val autoDeleteApplyPrevious by viewModel.autoDeleteApplyPrevious.collectAsState()
        com.nan.driveautobackup.ui.components.AutoDeleteDialog(
            currentAge = autoDelete,
            currentApplyPrevious = autoDeleteApplyPrevious,
            onAgeSelected = { age, applyToPrevious -> viewModel.setAutoDelete(age, applyToPrevious) },
            onDismiss = { showAutoDeleteDialog = false }
        )
    }
    

    
    // Language Selector - from ViewModel (persisted)
    val language by viewModel.language.collectAsState()
    var showLanguageDialog by remember { mutableStateOf(false) }
    
    // Theme Selector - from ViewModel (persisted)
    val theme by viewModel.theme.collectAsState()
    var showThemeDialog by remember { mutableStateOf(false) }
    
    // Show language dialog if needed
    if (showLanguageDialog) {
        LanguageDialog(
            currentLanguage = language,
            onLanguageSelected = { viewModel.setLanguageAndWait(it) },
            onDismiss = { showLanguageDialog = false }
        )
    }
    
    // Show theme dialog if needed
    if (showThemeDialog) {
        com.nan.driveautobackup.ui.components.ThemeDialog(
            currentTheme = theme,
            onThemeSelected = { viewModel.setTheme(it) },
            onDismiss = { showThemeDialog = false }
        )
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
                            text = AppStrings.settingsTitle,
                            fontSize = dimens.titleSize,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Text(
                            text = AppStrings.settingsSubtitle,
                            fontSize = dimens.bodySize,
                            fontWeight = FontWeight.Medium,
                            color = SubtitleWhite
                        )
                    }



                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = dimens.sectionSpacing),
                        colors = CardDefaults.cardColors(containerColor = Card),
                        shape = CardShape,
                        border = CardBorder,
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                    ) {
                        Column {
                            SettingsToggleRow(
                                iconRes = R.drawable.ic_wifi,
                                iconBg = BlueLight,
                                iconTint = BlueDark,
                                title = AppStrings.wifiOnly,
                                subtitle = AppStrings.wifiOnlyDesc,
                                checked = wifiOnly,
                                onCheckedChange = { viewModel.setWifiOnly(it) }
                            )
                            Divider(modifier = Modifier.padding(horizontal = dimens.cardPadding), color = Border)
                            SettingsToggleRow(
                                iconRes = R.drawable.ic_lightning,
                                iconBg = YellowLight,
                                iconTint = YellowDark,
                                title = AppStrings.chargingOnly,
                                subtitle = AppStrings.chargingOnlyDesc,
                                checked = chargingOnly,
                                onCheckedChange = { viewModel.setChargingOnly(it) }
                            )
                        }
                    }
                }
            }
        }



        // ============ RULES BACKUP SECTION ============
        item(key = "backup_rules") {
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
                Column {
                    SettingsNavRow(
                        iconRes = R.drawable.ic_document,
                        iconBg = GreenLight,
                        iconTint = GreenDark,
                        title = AppStrings.fileTypeFilter,
                        subtitle = AppStrings.fileTypeFilterDesc,
                        value = filterDisplayText,
                        onClick = { showFilterDialog = true }
                    )
                    Divider(modifier = Modifier.padding(horizontal = dimens.cardPadding), color = Border)
                    SettingsNavRow(
                        iconRes = R.drawable.ic_info,
                        iconBg = BlueLight,
                        iconTint = BlueDark,
                        title = AppStrings.fileSizeFilterSetting,
                        subtitle = AppStrings.fileSizeFilterSettingDesc,
                        value = fileSizeFilterDisplayText,
                        onClick = { showMinSizeDialog = true }
                    )
                    Divider(modifier = Modifier.padding(horizontal = dimens.cardPadding), color = Border)
                    SettingsNavRow(
                        iconRes = R.drawable.ic_loading,
                        iconBg = PurpleLight,
                        iconTint = PurpleDark,
                        title = AppStrings.backupSchedule,
                        subtitle = AppStrings.backupScheduleDesc,
                        value = backupIntervalDisplayText,
                        onClick = { showScheduleDialog = true }
                    )
                }
            }
        }



        // ============ PENGATURAN HAPUS SECTION ============
        item(key = "delete_section") {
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
                SettingsNavRow(
                    iconRes = R.drawable.ic_trash,
                    iconBg = RedLight,
                    iconTint = RedDark,
                    title = AppStrings.autoDelete,
                    subtitle = AppStrings.autoDeleteDesc,
                    value = autoDeleteDisplayText,
                    onClick = { showAutoDeleteDialog = true }
                )
            }

            TextButton(
                onClick = { viewModel.disableAllDeletion() },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (AppStrings.language == "en") "Turn off deletion for all folders"
                    else "Matikan hapus otomatis di semua folder")
            }

            // Warning Card
            Card(
                modifier = Modifier
                    .padding(horizontal = dimens.screenPaddingHorizontal)
                    .fillMaxWidth()
                    .padding(bottom = dimens.sectionSpacing),
                colors = CardDefaults.cardColors(containerColor = WarningLight),
                shape = CardShape
            ) {
                Row(
                    modifier = Modifier.padding(dimens.cardPaddingSmall),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_warning),
                        contentDescription = null,
                        tint = Warning,
                        modifier = Modifier.size(dimens.iconSizeSmall)
                    )
                    Spacer(modifier = Modifier.width(dimens.iconTextSpacing))
                    Text(
                        text = AppStrings.autoDeleteWarning,
                        fontSize = dimens.subtitleSize,
                        lineHeight = dimens.subtitleLineHeight,
                        color = Foreground
                    )
                }
            }
        }



        // ============ LAINNYA SECTION ============
        item(key = "other_section") {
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
                Column {
                    SettingsNavRow(
                        iconRes = R.drawable.ic_globe,
                        iconBg = BlueLight,
                        iconTint = BlueDark,
                        title = AppStrings.languageLabel,
                        subtitle = AppStrings.languageDesc,
                        value = if (language == "en") "English" else "Indonesia",
                        onClick = { showLanguageDialog = true }
                    )
                    Divider(color = Border, thickness = 0.5.dp)
                    SettingsNavRow(
                        iconRes = R.drawable.ic_theme,
                        iconBg = PurpleLight,
                        iconTint = PurpleDark,
                        title = AppStrings.themeLabel,
                        subtitle = AppStrings.themeDesc,
                        value = when (theme) {
                            "light" -> AppStrings.themeLight
                            "dark" -> AppStrings.themeDark
                            else -> AppStrings.themeSystem
                        },
                        onClick = { showThemeDialog = true }
                    )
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
fun SettingsToggleRow(
    iconRes: Int,
    iconBg: Color,
    iconTint: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val dimens = AppDimens.get()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(dimens.rowPadding),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(dimens.iconContainerSize)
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
                text = title,
                fontSize = dimens.sectionHeaderSize,
                fontWeight = FontWeight.Medium,
                color = Foreground
            )
            Text(
                text = subtitle,
                fontSize = dimens.subtitleSize,
                lineHeight = dimens.subtitleLineHeight,
                color = MutedForeground
            )
        }
        CustomSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
fun SettingsNavRow(
    iconRes: Int,
    iconBg: Color,
    iconTint: Color,
    title: String,
    subtitle: String,
    value: String,
    valueColor: Color = Primary,
    onClick: () -> Unit = {}
) {
    val dimens = AppDimens.get()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(dimens.rowPadding),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(dimens.iconContainerSize)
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
                text = title,
                fontSize = dimens.sectionHeaderSize,
                fontWeight = FontWeight.Medium,
                color = Foreground
            )
            Text(
                text = subtitle,
                fontSize = dimens.subtitleSize,
                lineHeight = dimens.subtitleLineHeight,
                color = MutedForeground
            )
        }
        if (value.isNotEmpty()) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = value,
                fontSize = dimens.valueTextSize,
                color = valueColor,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.width(4.dp))
        }
        Icon(
            imageVector = Icons.Default.KeyboardArrowRight,
            contentDescription = null,
            tint = MutedForeground,
            modifier = Modifier.size(dimens.iconSize)
        )
    }
}

// For backward compatibility
@Composable
fun SettingsContent(
    viewModel: SettingsViewModel = hiltViewModel()
) = SettingsScreen(viewModel = viewModel)
