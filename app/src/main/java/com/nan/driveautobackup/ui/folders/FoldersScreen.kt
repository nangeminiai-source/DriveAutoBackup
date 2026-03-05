package com.nan.driveautobackup.ui.folders

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.nan.driveautobackup.R
import com.nan.driveautobackup.data.local.BackupFolder
import com.nan.driveautobackup.ui.components.CustomSwitch
import com.nan.driveautobackup.ui.components.StatusBarScrollEffect
import com.nan.driveautobackup.ui.theme.*
import androidx.compose.foundation.lazy.rememberLazyListState

// Pre-computed shapes to avoid recreation on every recomposition
private val CardShape = RoundedCornerShape(8.dp)
private val CardBorder: androidx.compose.foundation.BorderStroke @Composable get() = androidx.compose.foundation.BorderStroke(0.5.dp, Border)
private val IconShape = RoundedCornerShape(12.dp)
private val MenuShape = RoundedCornerShape(20.dp)
private val SubtitleWhite = Color.White.copy(alpha = 0.85f)

@Composable
fun FoldersScreen(
    viewModel: FoldersViewModel,
    modifier: Modifier = Modifier,
    onOpenFolderSettings: (BackupFolder) -> Unit = {}
) {
    val folders by viewModel.folders.collectAsState()
    val context = LocalContext.current
    
    // Cached computed values - only recalculate when folders change
    val enabledCount = remember(folders) { folders.count { it.isEnabled } }
    val totalCount = remember(folders) { folders.size }
    
    // Calculate total files across ALL folders
    val totalFiles = remember(folders) { folders.sumOf { it.totalFiles.coerceAtLeast(0) } }
    
    // Calculate total files ONLY in ENABLED folders
    val activeTotalFiles = remember(folders) { 
        folders.filter { it.isEnabled }.sumOf { it.totalFiles.coerceAtLeast(0) } 
    }
    
    val validUris by viewModel.validUris.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current

    // Refresh permissions when screen is visible
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissions(context.contentResolver)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Delete confirmation dialog state
    var folderToDelete by remember { mutableStateOf<BackupFolder?>(null) }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            viewModel.addFolder(uri, context.contentResolver)
        }
    }
    
    // Get responsive dimensions
    val dimens = AppDimens.get()

    // Delete Confirmation Dialog
    folderToDelete?.let { folder ->
        Dialog(onDismissRequest = { folderToDelete = null }) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(dimens.dialogPadding),
                shape = CardShape,
                colors = CardDefaults.cardColors(containerColor = Card),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
            ) {
                Column(
                    modifier = Modifier.padding(dimens.dialogPaddingInner)
                ) {
                    Text(
                        text = "Hapus Folder?",
                        fontSize = dimens.dialogTitleSize,
                        fontWeight = FontWeight.Bold,
                        color = Foreground
                    )
                    Text(
                        text = "Folder \"${folder.name.substringAfterLast("/").substringAfterLast(":")}\" akan dihapus dari daftar backup. File di folder tidak akan dihapus.",
                        fontSize = dimens.subtitleSize,
                        lineHeight = dimens.subtitleLineHeight,
                        color = MutedForeground,
                        modifier = Modifier.padding(top = 4.dp, bottom = dimens.sectionSpacing)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(dimens.itemSpacing)
                    ) {
                        OutlinedButton(
                            onClick = { folderToDelete = null },
                            modifier = Modifier.weight(1f).height(dimens.buttonHeight),
                            shape = CardShape,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MutedForeground)
                        ) {
                            Text("Batal", fontSize = dimens.buttonTextSize)
                        }
                        Button(
                            onClick = {
                                viewModel.removeFolder(folder, context.contentResolver)
                                folderToDelete = null
                            },
                            modifier = Modifier.weight(1f).height(dimens.buttonHeight),
                            colors = ButtonDefaults.buttonColors(containerColor = Destructive),
                            shape = CardShape
                        ) {
                            Text("Hapus", color = Color.White, fontSize = dimens.buttonTextSize)
                        }
                    }
                }
            }
        }
    }
    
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
                            text = AppStrings.foldersTitle,
                            fontSize = dimens.titleSize,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Text(
                            text = AppStrings.foldersSubtitle,
                            fontSize = dimens.bodySize,
                            fontWeight = FontWeight.Medium,
                            color = SubtitleWhite
                        )
                    }

                    // Stats Cards
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = dimens.sectionSpacing),
                        horizontalArrangement = Arrangement.spacedBy(dimens.itemSpacing)
                    ) {
                        Card(
                            modifier = Modifier.weight(1f),
                            colors = CardDefaults.cardColors(containerColor = Card),
                            shape = CardShape,
                            border = CardBorder,
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(dimens.cardPaddingSmall),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(text = AppStrings.activeFoldersLabel, fontSize = dimens.subtitleSize, color = MutedForeground)
                                Row(verticalAlignment = Alignment.Bottom) {
                                    Text(text = "$enabledCount", fontSize = dimens.statNumberSize, fontWeight = FontWeight.Bold, color = Foreground)
                                    Text(text = " / $totalCount", fontSize = dimens.bodySize, color = MutedForeground)
                                }
                            }
                        }

                        Card(
                            modifier = Modifier.weight(1f),
                            colors = CardDefaults.cardColors(containerColor = Card),
                            shape = CardShape,
                            border = CardBorder,
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(dimens.cardPaddingSmall),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(text = AppStrings.totalFile, fontSize = dimens.subtitleSize, color = MutedForeground)
                                Row(verticalAlignment = Alignment.Bottom) {
                                    Text(text = "$activeTotalFiles", fontSize = dimens.statNumberSize, fontWeight = FontWeight.Bold, color = Foreground)
                                    Text(text = " / $totalFiles", fontSize = dimens.bodySize, color = MutedForeground)
                                }
                            }
                        }
                    }
                }
            }
        }

        // ============ ADD FOLDER BUTTON ============
        item(key = "add_button") {
            Button(
                onClick = { launcher.launch(null) },
                modifier = Modifier
                    .padding(horizontal = dimens.screenPaddingHorizontal)
                    .fillMaxWidth()
                    .height(dimens.buttonHeight),
                colors = ButtonDefaults.buttonColors(containerColor = Primary),
                shape = CardShape
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_plus),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(dimens.iconSize)
                    )
                    Spacer(modifier = Modifier.width(dimens.itemSpacingSmall))
                    Text(
                        text = AppStrings.addFolder,
                        fontSize = dimens.buttonTextSize,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
            }
            Spacer(modifier = Modifier.height(dimens.sectionSpacing))
        }

        // ============ FOLDER LIST ============
        items(folders, key = { it.uriString }) { folder ->
            val isValid = validUris.contains(folder.uriString)
            Box(modifier = Modifier.padding(horizontal = dimens.screenPaddingHorizontal)) {
            FolderCard(
                folder = folder,
                isValid = isValid,
                onToggle = { viewModel.toggleFolder(folder) },
                onRefresh = { viewModel.refreshFolder(folder) },
                onDelete = { folderToDelete = folder },
                onSettings = { onOpenFolderSettings(folder) }
            )
            }
        }

        // ============ EMPTY STATE ============
        if (folders.isEmpty()) {
            item(key = "empty") {
                Box(
                    modifier = Modifier
                        .padding(horizontal = dimens.screenPaddingHorizontal)
                        .fillMaxWidth()
                        .padding(vertical = dimens.sectionSpacing * 2),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_folder),
                            contentDescription = null,
                            tint = MutedForeground,
                            modifier = Modifier.size(dimens.buttonHeight)
                        )
                        Spacer(modifier = Modifier.height(dimens.sectionSpacing))
                        Text(
                            text = AppStrings.noFolders,
                            fontSize = dimens.sectionHeaderSize,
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
fun FolderCard(
    folder: BackupFolder,
    isValid: Boolean,
    onToggle: () -> Unit,
    onRefresh: () -> Unit,
    onDelete: () -> Unit,
    onSettings: () -> Unit = {}
) {
    val dimens = AppDimens.get()
    var showMenu by remember { mutableStateOf(false) }
    
    // Cached icon styling - only recalculate when folder name changes
    val appColors = LocalAppColors.current
    val (iconBg, iconTint, iconRes) = remember(folder.name, appColors) {
        when {
            folder.name.contains("WhatsApp", ignoreCase = true) && folder.name.contains("Image", ignoreCase = true) ->
                Triple(appColors.greenLight, appColors.greenDark, R.drawable.ic_whatsapp)
            folder.name.contains("WhatsApp", ignoreCase = true) && folder.name.contains("Video", ignoreCase = true) ->
                Triple(appColors.redLight, appColors.redDark, R.drawable.ic_video)
            folder.name.contains("WhatsApp", ignoreCase = true) ->
                Triple(appColors.greenLight, appColors.greenDark, R.drawable.ic_whatsapp)
            folder.name.contains("Camera", ignoreCase = true) || folder.name.contains("DCIM", ignoreCase = true) ->
                Triple(appColors.blueLight, appColors.blueDark, R.drawable.ic_camera)
            folder.name.contains("Download", ignoreCase = true) ->
                Triple(appColors.purpleLight, appColors.purpleDark, R.drawable.ic_download)
            else -> Triple(appColors.primaryLight, appColors.primary, R.drawable.ic_folder)
        }
    }

    // Cached display name and path
    val displayName = remember(folder.name) { 
        folder.name.substringAfterLast("/").substringAfterLast(":").ifEmpty { folder.name } 
    }
    val pathDisplay = remember(folder.uriString) {
        val rawPath = android.net.Uri.parse(folder.uriString).lastPathSegment ?: ""
        when {
            // home: alone = Documents root
            rawPath == "home:" -> "Documents"
            // home:xxx = Documents/xxx
            rawPath.startsWith("home:") -> "Documents/${rawPath.removePrefix("home:")}"
            // primary:xxx = just xxx (e.g., DCIM/Camera, Download)
            rawPath.startsWith("primary:") -> rawPath.removePrefix("primary:")
            // fallback: just show as-is
            else -> rawPath.replace(":", "/")
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = dimens.itemSpacing)
            .clickable { onSettings() },
        colors = CardDefaults.cardColors(containerColor = Card),
        shape = CardShape,
        border = CardBorder,
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp) // No elevation for smooth scroll
    ) {
        Column(modifier = Modifier.padding(dimens.cardPadding)) {
            // Row 1: Icon + Folder name + 3-dot menu (top right)
            Row(verticalAlignment = Alignment.Top) {
                // Icon
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterVertically)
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
                // Folder name + path
                Column(modifier = Modifier.weight(1f).align(Alignment.CenterVertically)) {
                    Text(
                        text = displayName,
                        fontSize = dimens.sectionHeaderSize,
                        fontWeight = FontWeight.SemiBold,
                        color = Foreground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = pathDisplay,
                        fontSize = dimens.subtitleSize,
                        color = MutedForeground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                // 3-dot menu (top right, flush with corner)
                Box(
                    modifier = Modifier
                        .align(Alignment.Top)
                        .offset(x = 8.dp, y = (-8).dp),
                    contentAlignment = Alignment.TopEnd
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_more),
                        contentDescription = "Menu",
                        tint = MutedForeground,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(MenuShape)
                            .clickable { showMenu = true }
                            .padding(8.dp)
                    )
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false },
                        offset = androidx.compose.ui.unit.DpOffset(x = (-160).dp, y = 0.dp),
                        modifier = Modifier
                            .background(Card)
                            .sizeIn(minWidth = 200.dp)
                    ) {
                        DropdownMenuItem(
                            text = { Text(AppStrings.settings, color = Foreground) },
                            onClick = { showMenu = false; onSettings() },
                            leadingIcon = {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_settings),
                                    contentDescription = null,
                                    tint = MutedForeground,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(AppStrings.refresh, color = Foreground) },
                            onClick = { showMenu = false; onRefresh() },
                            leadingIcon = {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_refresh),
                                    contentDescription = null,
                                    tint = MutedForeground,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        )
                        DropdownMenuItem(
                            text = { Text(AppStrings.delete, color = Destructive) },
                            onClick = { showMenu = false; onDelete() },
                            leadingIcon = {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_trash),
                                    contentDescription = null,
                                    tint = Destructive,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Permission Warning Message
            if (!isValid) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(CardShape)
                        .background(Destructive.copy(alpha = 0.1f))
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "⚠️ " + AppStrings.permissionRevokedWarning,
                        color = Destructive,
                        fontSize = dimens.captionSize,
                        lineHeight = 16.sp
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            // Row 2: Settings summary with vector icons
            val isGlobal = folder.useGlobalSettings
            val summaryColor = if (isGlobal) MutedForeground else Primary
            val summaryWeight = if (isGlobal) FontWeight.Normal else FontWeight.Medium
            val iconSize = 14.dp
            
            if (isGlobal) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_settings),
                        contentDescription = null,
                        tint = summaryColor,
                        modifier = Modifier.size(12.dp).offset(y = (-1).dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = AppStrings.globalSettingsLabel,
                        fontSize = dimens.captionSize,
                        color = summaryColor,
                        fontWeight = summaryWeight,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                val typeText = remember(
                    folder.filterImages, folder.filterVideos,
                    folder.filterDocuments, folder.filterAudio, folder.filterOthers
                ) {
                    val types = listOfNotNull(
                        if (folder.filterImages != false) AppStrings.images else null,
                        if (folder.filterVideos != false) AppStrings.videos else null,
                        if (folder.filterDocuments != false) AppStrings.documents else null,
                        if (folder.filterAudio != false) AppStrings.audio else null,
                        if (folder.filterOthers != false) AppStrings.othersFiles else null
                    )
                    when (types.size) {
                        5 -> AppStrings.allTypes
                        1 -> types.first()
                        else -> AppStrings.typesCount(types.size)
                    }
                }
                val sizeText = remember(folder.minFileSize, folder.maxFileSize) {
                    val min = folder.minFileSize ?: 0L
                    val max = folder.maxFileSize ?: 0L
                    when {
                        min > 0 && max > 0 -> "${formatSize(min)}-${formatSize(max)}"
                        min > 0 -> ">${formatSize(min)}"
                        max > 0 -> "<${formatSize(max)}"
                        else -> AppStrings.allSizes
                    }
                }
                val deleteText = remember(folder.autoDeleteAge) {
                    val age = folder.autoDeleteAge ?: 0L
                    if (age > 0) {
                        val days = age / (24 * 60 * 60 * 1000L)
                        AppStrings.autoDeleteDays(days)
                    } else {
                        AppStrings.autoDeleteOff
                    }
                }
                
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "$typeText • $sizeText • ",
                        fontSize = dimens.captionSize,
                        color = summaryColor,
                        fontWeight = summaryWeight
                    )
                    Icon(
                        painter = painterResource(id = R.drawable.ic_trash),
                        contentDescription = null,
                        tint = summaryColor,
                        modifier = Modifier.size(12.dp).offset(y = (-1).dp)
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = deleteText,
                        fontSize = dimens.captionSize,
                        color = summaryColor,
                        fontWeight = summaryWeight,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))

            // Row 3: Stats + Toggle (bottom right)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Stats (left)
                if (folder.totalFiles == -1) {
                    var dots by remember { mutableStateOf("") }
                    LaunchedEffect(Unit) {
                        while (true) {
                            dots = ""
                            kotlinx.coroutines.delay(300)
                            dots = "."
                            kotlinx.coroutines.delay(300)
                            dots = ".."
                            kotlinx.coroutines.delay(300)
                            dots = "..."
                            kotlinx.coroutines.delay(300)
                        }
                    }
                    Text(
                        text = "Menghitung$dots",
                        fontSize = dimens.subtitleSize,
                        color = Primary
                    )
                } else {
                    val formattedSize = remember(folder.totalSize) { formatSize(folder.totalSize) }
                    Text(
                        text = "${folder.totalFiles} file  •  $formattedSize",
                        fontSize = dimens.subtitleSize,
                        color = MutedForeground
                    )
                }
                // Toggle (bottom right)
                CustomSwitch(
                    checked = if (isValid) folder.isEnabled else false,
                    onCheckedChange = { if (isValid) onToggle() }
                )
            }
        }
    }
}

// For backward compatibility
@Composable
fun FoldersContent(viewModel: FoldersViewModel = hiltViewModel()) = FoldersScreen(modifier = Modifier, viewModel = viewModel)

@Composable
fun PremiumFolderItem(folder: BackupFolder, isValid: Boolean, onToggle: () -> Unit, onRefresh: () -> Unit = {}, onDelete: () -> Unit) =
    FolderCard(folder, isValid, onToggle, onRefresh, onDelete)

private fun formatSize(size: Long): String {
    val kb = size / 1000.0
    val mb = kb / 1000.0
    val gb = mb / 1000.0
    return when {
        gb >= 1.0 -> String.format("%.1f GB", gb)
        mb >= 1.0 -> String.format("%.1f MB", mb)
        kb >= 1.0 -> String.format("%.1f KB", kb)
        else -> "$size B"
    }
}
