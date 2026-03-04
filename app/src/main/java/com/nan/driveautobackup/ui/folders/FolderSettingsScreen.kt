package com.nan.driveautobackup.ui.folders

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nan.driveautobackup.R
import com.nan.driveautobackup.data.local.BackupFolder
import com.nan.driveautobackup.data.repository.SettingsRepository
import com.nan.driveautobackup.ui.components.CustomSwitch
import com.nan.driveautobackup.ui.components.FileTypeFilterDialog
import com.nan.driveautobackup.ui.components.FileSizeFilterDialog
import com.nan.driveautobackup.ui.components.AutoDeleteDialog
import com.nan.driveautobackup.ui.legal.StickyLegalHeader
import com.nan.driveautobackup.ui.settings.SettingsNavRow
import com.nan.driveautobackup.ui.theme.*

/**
 * Folder Settings Screen - Full Screen (like SecurityPrivacyScreen)
 * Allows per-folder override of file type, file size, and auto-delete settings.
 * When "Use Global Settings" is ON, folder uses global settings from Settings page.
 * When OFF, user can customize per-folder.
 */
@Composable
fun FolderSettingsScreen(
    folder: BackupFolder,
    settingsRepository: SettingsRepository,
    onBack: () -> Unit,
    onSave: (BackupFolder) -> Unit
) {
    val dimens = AppDimens.get()
    
    // Local state - copy from folder
    var useGlobal by remember { mutableStateOf(folder.useGlobalSettings) }
    var filterImages by remember { mutableStateOf(folder.filterImages) }
    var filterVideos by remember { mutableStateOf(folder.filterVideos) }
    var filterDocuments by remember { mutableStateOf(folder.filterDocuments) }
    var filterAudio by remember { mutableStateOf(folder.filterAudio) }
    var filterOthers by remember { mutableStateOf(folder.filterOthers) }
    var minFileSize by remember { mutableStateOf(folder.minFileSize) }
    var maxFileSize by remember { mutableStateOf(folder.maxFileSize) }
    var autoDeleteAge by remember { mutableStateOf(folder.autoDeleteAge) }
    
    // Load global settings for display and defaults
    val globalFilterImages by settingsRepository.filterImagesFlow.collectAsState(initial = true)
    val globalFilterVideos by settingsRepository.filterVideosFlow.collectAsState(initial = true)
    val globalFilterDocuments by settingsRepository.filterDocumentsFlow.collectAsState(initial = true)
    val globalFilterAudio by settingsRepository.filterAudioFlow.collectAsState(initial = true)
    val globalFilterOthers by settingsRepository.filterOthersFlow.collectAsState(initial = true)
    val globalMinFileSize by settingsRepository.minFileSizeFlow.collectAsState(initial = 0L)
    val globalMaxFileSize by settingsRepository.maxFileSizeFlow.collectAsState(initial = 0L)
    val globalAutoDelete by settingsRepository.autoDeleteFlow.collectAsState(initial = 0L)
    
    // Effective values: per-folder if custom, global if global mode
    val effectiveImages = if (useGlobal) globalFilterImages else (filterImages ?: globalFilterImages)
    val effectiveVideos = if (useGlobal) globalFilterVideos else (filterVideos ?: globalFilterVideos)
    val effectiveDocs = if (useGlobal) globalFilterDocuments else (filterDocuments ?: globalFilterDocuments)
    val effectiveAudio = if (useGlobal) globalFilterAudio else (filterAudio ?: globalFilterAudio)
    val effectiveOthers = if (useGlobal) globalFilterOthers else (filterOthers ?: globalFilterOthers)
    val effectiveMinSize = if (useGlobal) globalMinFileSize else (minFileSize ?: globalMinFileSize)
    val effectiveMaxSize = if (useGlobal) globalMaxFileSize else (maxFileSize ?: globalMaxFileSize)
    val effectiveAutoDelete = if (useGlobal) globalAutoDelete else (autoDeleteAge ?: globalAutoDelete)
    
    // Display texts
    val filterDisplayText = settingsRepository.getFilterDisplayText(
        effectiveImages, effectiveVideos, effectiveDocs, effectiveAudio, effectiveOthers
    )
    val sizeDisplayText = settingsRepository.getFileSizeFilterDisplayText(effectiveMinSize, effectiveMaxSize)
    val autoDeleteDisplayText = settingsRepository.getAutoDeleteDisplayText(effectiveAutoDelete)
    
    // Dialog states
    var showFileTypeDialog by remember { mutableStateOf(false) }
    var showFileSizeDialog by remember { mutableStateOf(false) }
    var showAutoDeleteDialog by remember { mutableStateOf(false) }
    
    // Display name
    val displayName = remember(folder.name) {
        folder.name.substringAfterLast("/").substringAfterLast(":").ifEmpty { folder.name }
    }
    
    // Dialogs
    if (showFileTypeDialog && !useGlobal) {
        FileTypeFilterDialog(
            images = effectiveImages,
            videos = effectiveVideos,
            documents = effectiveDocs,
            audio = effectiveAudio,
            others = effectiveOthers,
            onFilterChanged = { img, vid, doc, aud, oth ->
                filterImages = img
                filterVideos = vid
                filterDocuments = doc
                filterAudio = aud
                filterOthers = oth
            },
            onDismiss = { showFileTypeDialog = false }
        )
    }
    
    if (showFileSizeDialog && !useGlobal) {
        FileSizeFilterDialog(
            currentMinSize = effectiveMinSize,
            currentMaxSize = effectiveMaxSize,
            onSizeSelected = { min, max ->
                minFileSize = min
                maxFileSize = max
            },
            onDismiss = { showFileSizeDialog = false }
        )
    }
    
    if (showAutoDeleteDialog && !useGlobal) {
        AutoDeleteDialog(
            currentAge = effectiveAutoDelete,
            currentApplyPrevious = false,
            onAgeSelected = { age, _ ->
                autoDeleteAge = age
            },
            onDismiss = { showAutoDeleteDialog = false }
        )
    }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
    ) {
        // Sticky header - same as SecurityPrivacyScreen
        StickyLegalHeader(
            title = "$displayName - ${AppStrings.folderSettings}",
            onBack = onBack,
            backgroundColor = Card
        )
        
        // Scrollable content
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(
                    horizontal = dimens.screenPaddingHorizontal,
                    vertical = 16.dp
                )
        ) {
            // Use Global Settings toggle card
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = dimens.sectionSpacing),
                colors = CardDefaults.cardColors(containerColor = Card),
                shape = RoundedCornerShape(8.dp),
                border = androidx.compose.foundation.BorderStroke(0.5.dp, Border),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(modifier = Modifier.padding(dimens.cardPadding)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = AppStrings.useGlobalSettings,
                                fontSize = dimens.sectionHeaderSize,
                                fontWeight = FontWeight.SemiBold,
                                color = Foreground
                            )
                            Text(
                                text = AppStrings.useGlobalSettingsDesc,
                                fontSize = dimens.subtitleSize,
                                lineHeight = dimens.subtitleLineHeight,
                                color = MutedForeground
                            )
                        }
                        CustomSwitch(
                            checked = useGlobal,
                            onCheckedChange = { 
                                useGlobal = it
                                if (it) {
                                    // Reset to null (will use global)
                                    filterImages = null
                                    filterVideos = null
                                    filterDocuments = null
                                    filterAudio = null
                                    filterOthers = null
                                    minFileSize = null
                                    maxFileSize = null
                                    autoDeleteAge = null
                                } else {
                                    // Initialize custom values from global
                                    filterImages = globalFilterImages
                                    filterVideos = globalFilterVideos
                                    filterDocuments = globalFilterDocuments
                                    filterAudio = globalFilterAudio
                                    filterOthers = globalFilterOthers
                                    minFileSize = globalMinFileSize
                                    maxFileSize = globalMaxFileSize
                                    autoDeleteAge = globalAutoDelete
                                }
                            }
                        )
                    }
                }
            }
            
            // Settings rows card (disabled when global)
            val contentAlpha = if (useGlobal) 0.4f else 1f
            
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = dimens.sectionSpacing),
                colors = CardDefaults.cardColors(containerColor = Card),
                shape = RoundedCornerShape(8.dp),
                border = androidx.compose.foundation.BorderStroke(0.5.dp, Border),
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(modifier = Modifier.alpha(contentAlpha)) {
                    // File Type Filter
                    SettingsNavRow(
                        iconRes = R.drawable.ic_document,
                        iconBg = GreenLight,
                        iconTint = GreenDark,
                        title = AppStrings.fileTypeFilter,
                        subtitle = AppStrings.fileTypeFilterDesc,
                        value = filterDisplayText,
                        onClick = { if (!useGlobal) showFileTypeDialog = true }
                    )
                    Divider(modifier = Modifier.padding(horizontal = dimens.cardPadding), color = Border)
                    // File Size Filter
                    SettingsNavRow(
                        iconRes = R.drawable.ic_info,
                        iconBg = BlueLight,
                        iconTint = BlueDark,
                        title = AppStrings.fileSizeFilterSetting,
                        subtitle = AppStrings.fileSizeFilterSettingDesc,
                        value = sizeDisplayText,
                        onClick = { if (!useGlobal) showFileSizeDialog = true }
                    )
                    Divider(modifier = Modifier.padding(horizontal = dimens.cardPadding), color = Border)
                    // Auto Delete
                    SettingsNavRow(
                        iconRes = R.drawable.ic_trash,
                        iconBg = RedLight,
                        iconTint = RedDark,
                        title = AppStrings.autoDelete,
                        subtitle = AppStrings.autoDeleteDesc,
                        value = autoDeleteDisplayText,
                        onClick = { if (!useGlobal) showAutoDeleteDialog = true }
                    )
                }
            }
            
            // Info card
            if (useGlobal) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = SuccessLight),
                    shape = RoundedCornerShape(8.dp),
                    border = androidx.compose.foundation.BorderStroke(0.5.dp, Border)
                ) {
                    Row(
                        modifier = Modifier.padding(dimens.cardPaddingSmall),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_check_circle),
                            contentDescription = null,
                            tint = Success,
                            modifier = Modifier.size(dimens.iconSizeSmall)
                        )
                        Spacer(modifier = Modifier.width(dimens.iconTextSpacing))
                        Text(
                            text = AppStrings.useGlobalSettingsDesc,
                            fontSize = dimens.subtitleSize,
                            lineHeight = dimens.subtitleLineHeight,
                            color = Foreground
                        )
                    }
                }
            }
        }
        
        // Save button (bottom, always visible)
        var isSaving by remember { mutableStateOf(false) }
        Button(
            onClick = {
                if (!isSaving) {
                    isSaving = true
                    val updated = folder.copy(
                        useGlobalSettings = useGlobal,
                        filterImages = if (useGlobal) null else filterImages,
                        filterVideos = if (useGlobal) null else filterVideos,
                        filterDocuments = if (useGlobal) null else filterDocuments,
                        filterAudio = if (useGlobal) null else filterAudio,
                        filterOthers = if (useGlobal) null else filterOthers,
                        minFileSize = if (useGlobal) null else minFileSize,
                        maxFileSize = if (useGlobal) null else maxFileSize,
                        autoDeleteAge = if (useGlobal) null else autoDeleteAge
                    )
                    onBack()  // Close first (smooth animation)
                    onSave(updated)  // Save in background
                }
            },
            enabled = !isSaving,
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = dimens.screenPaddingHorizontal,
                    vertical = 16.dp
                ),
            colors = ButtonDefaults.buttonColors(containerColor = Primary),
            shape = RoundedCornerShape(8.dp)
        ) {
            Text(
                text = AppStrings.save,
                fontSize = dimens.bodySize,
                fontWeight = FontWeight.SemiBold,
                color = androidx.compose.ui.graphics.Color.White,
                modifier = Modifier.padding(vertical = 4.dp)
            )
        }
    }
}
