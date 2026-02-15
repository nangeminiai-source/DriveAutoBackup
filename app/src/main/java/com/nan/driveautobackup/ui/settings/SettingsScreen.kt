package com.nan.driveautobackup.ui.settings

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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import com.nan.driveautobackup.R
import com.nan.driveautobackup.ui.components.CustomSwitch
import com.nan.driveautobackup.ui.components.FileTypeFilterDialog
import com.nan.driveautobackup.ui.components.SafetyCheckDialog
import com.nan.driveautobackup.ui.theme.*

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
            onImagesChange = { viewModel.setFilterImages(it) },
            onVideosChange = { viewModel.setFilterVideos(it) },
            onDocumentsChange = { viewModel.setFilterDocuments(it) },
            onAudioChange = { viewModel.setFilterAudio(it) },
            onOthersChange = { viewModel.setFilterOthers(it) },
            onDismiss = { showFilterDialog = false }
        )
    }
    
    // Show file size filter dialog if needed
    if (showMinSizeDialog) {
        com.nan.driveautobackup.ui.components.FileSizeFilterDialog(
            currentMinSize = minFileSize,
            currentMaxSize = maxFileSize,
            onSizeSelected = { min, max ->
                viewModel.setMinFileSize(min)
                viewModel.setMaxFileSize(max)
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
        com.nan.driveautobackup.ui.components.AutoDeleteDialog(
            currentAge = autoDelete,
            onAgeSelected = { viewModel.setAutoDelete(it) },
            onDismiss = { showAutoDeleteDialog = false }
        )
    }
    
    // Safety Check
    val safetyCheck by viewModel.safetyCheck.collectAsState()
    var showSafetyCheckDialog by remember { mutableStateOf(false) }
    
    // Show safety check dialog if needed
    if (showSafetyCheckDialog) {
        SafetyCheckDialog(
            isEnabled = safetyCheck,
            onEnabledChange = { viewModel.setSafetyCheck(it) },
            onDismiss = { showSafetyCheckDialog = false }
        )
    }
    
    // Language Selector - from ViewModel (persisted)
    val language by viewModel.language.collectAsState()
    var showLanguageDialog by remember { mutableStateOf(false) }
    
    // Show language dialog if needed
    if (showLanguageDialog) {
        LanguageDialog(
            currentLanguage = language,
            onLanguageSelected = { viewModel.setLanguageAndWait(it) },
            onDismiss = { showLanguageDialog = false }
        )
    }

    // Get responsive dimensions
    val dimens = AppDimens.get()
    
    // LazyColumn untuk performa optimal - hanya render item yang visible
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(Background),
        contentPadding = PaddingValues(
            start = dimens.screenPaddingHorizontal,
            end = dimens.screenPaddingHorizontal,
            top = dimens.screenPaddingTop,
            bottom = dimens.screenPaddingBottom
        )
    ) {
        // ============ HEADER ============
        item {
            Column(modifier = Modifier.padding(bottom = dimens.sectionSpacing)) {
                Text(
                    text = AppStrings.settingsTitle,
                    fontSize = dimens.titleSize,
                    fontWeight = FontWeight.ExtraBold,
                    color = Foreground
                )
                Text(
                    text = AppStrings.settingsSubtitle,
                    fontSize = dimens.bodySize,
                    fontWeight = FontWeight.Medium,
                    color = MutedForeground
                )
            }
        }

        // ============ KONDISI BACKUP SECTION ============
        item {
            Text(
                text = AppStrings.backupConditions,
                fontSize = dimens.captionSize,
                fontWeight = FontWeight.Medium,
                color = MutedForeground,
                modifier = Modifier.padding(bottom = dimens.itemSpacing)
            )

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = dimens.sectionSpacing),
                colors = CardDefaults.cardColors(containerColor = Card),
                shape = RoundedCornerShape(8.dp),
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

        // ============ RULES BACKUP SECTION ============
        item {
            Text(
                text = AppStrings.backupRules,
                fontSize = dimens.captionSize,
                fontWeight = FontWeight.Medium,
                color = MutedForeground,
                modifier = Modifier.padding(bottom = dimens.itemSpacing)
            )

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = dimens.sectionSpacing),
                colors = CardDefaults.cardColors(containerColor = Card),
                shape = RoundedCornerShape(8.dp),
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
        item {
            Text(
                text = AppStrings.deleteSettings,
                fontSize = dimens.captionSize,
                fontWeight = FontWeight.Medium,
                color = MutedForeground,
                modifier = Modifier.padding(bottom = dimens.itemSpacing)
            )

            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = dimens.itemSpacing),
                colors = CardDefaults.cardColors(containerColor = Card),
                shape = RoundedCornerShape(8.dp),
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

            // Warning Card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = dimens.sectionSpacing),
                colors = CardDefaults.cardColors(containerColor = WarningLight),
                shape = RoundedCornerShape(8.dp)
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
        item {
            Text(
                text = AppStrings.others,
                fontSize = dimens.captionSize,
                fontWeight = FontWeight.Medium,
                color = MutedForeground,
                modifier = Modifier.padding(bottom = dimens.itemSpacing)
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Card),
                shape = RoundedCornerShape(8.dp),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column {
                    SettingsNavRow(
                        iconRes = R.drawable.ic_check_circle,
                        iconBg = GreenLight,
                        iconTint = GreenDark,
                        title = AppStrings.safetyCheck,
                        subtitle = AppStrings.safetyCheckDesc,
                        value = if (safetyCheck) AppStrings.active else AppStrings.inactive,
                        valueColor = if (safetyCheck) Primary else RedDark,
                        onClick = { showSafetyCheckDialog = true }
                    )
                    Divider(modifier = Modifier.padding(horizontal = dimens.cardPadding), color = Border)
                    SettingsNavRow(
                        iconRes = R.drawable.ic_globe,
                        iconBg = BlueLight,
                        iconTint = BlueDark,
                        title = AppStrings.languageLabel,
                        subtitle = AppStrings.languageDesc,
                        value = if (language == "en") "English" else "Indonesia",
                        onClick = { showLanguageDialog = true }
                    )
                }
            }
        }
    }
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
                .clip(RoundedCornerShape(12.dp))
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
                .clip(RoundedCornerShape(12.dp))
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
