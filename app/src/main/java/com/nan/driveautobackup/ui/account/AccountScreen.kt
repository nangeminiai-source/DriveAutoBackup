package com.nan.driveautobackup.ui.account

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nan.driveautobackup.R
import com.nan.driveautobackup.ui.auth.AuthViewModel
import com.nan.driveautobackup.ui.components.*
import com.nan.driveautobackup.ui.dashboard.DashboardViewModel
import com.nan.driveautobackup.ui.settings.SettingsViewModel
import com.nan.driveautobackup.ui.main.MainScreenState
import com.nan.driveautobackup.ui.theme.*
import com.nan.driveautobackup.ui.legal.*
import androidx.compose.foundation.lazy.rememberLazyListState

private val CardShape = RoundedCornerShape(8.dp)
private val CardBorder: androidx.compose.foundation.BorderStroke @Composable get() = androidx.compose.foundation.BorderStroke(0.5.dp, Border)
private val ProgressBarShape = RoundedCornerShape(4.dp)
private val SubtitleWhite = Color.White.copy(alpha = 0.85f)

@Composable
fun AccountScreen(
    onLogout: () -> Unit,
    onNavigateToLegalScreen: (String) -> Unit,
    authViewModel: AuthViewModel,
    dashboardViewModel: DashboardViewModel,
    settingsViewModel: SettingsViewModel,
    modifier: Modifier = Modifier
) {
    val account by authViewModel.user.collectAsState()
    val totalFiles by dashboardViewModel.totalBackedUpFiles.collectAsState()
    val totalSize by dashboardViewModel.totalSizeBackedUp.collectAsState()
    val recentLogs by dashboardViewModel.recentLogs.collectAsState()
    val storageQuota by dashboardViewModel.storageQuota.collectAsState()
    
    // Dialog States (only for logout and rate - these stay as dialogs)
    var showRateDialog by remember { mutableStateOf(false) }
    var showLogoutDialog by remember { mutableStateOf(false) }
    
    // Dialogs (Rate and Logout only)
    if (showRateDialog) {
        RateAppDialog(onDismiss = { showRateDialog = false })
    }
    if (showLogoutDialog) {
        val dimens = AppDimens.get()
        Dialog(onDismissRequest = { showLogoutDialog = false }) {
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
                        text = AppStrings.logoutDialogTitle,
                        fontSize = dimens.dialogTitleSize,
                        fontWeight = FontWeight.Bold,
                        color = Foreground
                    )
                    Text(
                        text = AppStrings.logoutDialogMessage,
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
                            onClick = { showLogoutDialog = false },
                            modifier = Modifier.weight(1f).height(dimens.buttonHeight),
                            shape = CardShape,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MutedForeground)
                        ) {
                            Text(AppStrings.cancel, fontSize = dimens.buttonTextSize)
                        }
                        Button(
                            onClick = {
                                showLogoutDialog = false
                                MainScreenState.lastSelectedPage = 0
                                authViewModel.signOut()
                            },
                            modifier = Modifier.weight(1f).height(dimens.buttonHeight),
                            colors = ButtonDefaults.buttonColors(containerColor = Destructive),
                            shape = CardShape
                        ) {
                            Text(AppStrings.logout, color = Color.White, fontSize = dimens.buttonTextSize)
                        }
                    }
                }
            }
        }
    }
    
    // Calculate days active (simplified: just count unique days from logs)
    val daysActive = remember(recentLogs) {
        recentLogs.map { 
            java.text.SimpleDateFormat("yyyyMMdd", java.util.Locale.getDefault())
                .format(java.util.Date(it.timestamp)) 
        }.distinct().size
    }
    
    // Calculate success rate
    val successRate = remember(recentLogs) {
        val successCount = recentLogs.count { it.status == com.nan.driveautobackup.data.local.UploadStatus.SUCCESS }
        val totalCount = recentLogs.size
        if (totalCount > 0) {
            String.format("%.1f%%", (successCount.toFloat() / totalCount) * 100)
        } else "0%"
    }
    
    // Storage values from API
    val usageGB = remember(storageQuota?.usage) { storageQuota?.let { formatSize(it.usage) } ?: "..." }
    val limitGB = remember(storageQuota?.limit) { storageQuota?.let { formatSize(it.limit) } ?: "..." }
    val usageProgress = remember(storageQuota) {
        storageQuota?.let { 
            if (it.limit > 0) it.usage.toFloat() / it.limit.toFloat() else 0f 
        } ?: 0f
    }

    // Reactive Logout Navigation
    // When user state becomes null (after signOut), automatically navigate to login
    LaunchedEffect(account) {
        if (account == null) {
            onLogout()
        }
    }

    // Show main account content (no more internal navigation)
    AccountMainContent(
        account = account,
        totalFiles = totalFiles,
        totalSize = totalSize,
        daysActive = daysActive,
        successRate = successRate,
        usageGB = usageGB,
        limitGB = limitGB,
        usageProgress = usageProgress,
        driveUsage = storageQuota?.usage ?: 0L,
        onSecurityPrivacyClick = { onNavigateToLegalScreen("security_privacy") },
        onNotificationsClick = { onNavigateToLegalScreen("notifications") },
        onHelpSupportClick = { onNavigateToLegalScreen("help_support") },
        onAboutAppClick = { onNavigateToLegalScreen("about_app") },
        onRateClick = { showRateDialog = true },
        onLogoutClick = { showLogoutDialog = true },
        modifier = modifier
    )
}

@Composable
private fun AccountMainContent(
    account: com.google.android.gms.auth.api.signin.GoogleSignInAccount?,
    totalFiles: Int,
    totalSize: Long,
    daysActive: Int,
    successRate: String,
    usageGB: String,
    limitGB: String,
    usageProgress: Float,
    driveUsage: Long,
    onSecurityPrivacyClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onHelpSupportClick: () -> Unit,
    onAboutAppClick: () -> Unit,
    onRateClick: () -> Unit,
    onLogoutClick: () -> Unit,
    modifier: Modifier = Modifier
) {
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
                            text = AppStrings.accountTitle,
                            fontSize = dimens.titleSize,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Text(
                            text = AppStrings.accountSubtitle,
                            fontSize = dimens.bodySize,
                            fontWeight = FontWeight.Medium,
                            color = SubtitleWhite
                        )
                    }

                    // Profile Card
                    Card(
                        modifier = Modifier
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
                                    .size(dimens.avatarSizeLarge)
                                    .clip(CircleShape)
                                    .background(Primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = remember(account?.displayName) { account?.displayName?.take(2)?.uppercase() ?: "NA" },
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = dimens.sectionHeaderSize
                                )
                            }
                            Spacer(modifier = Modifier.width(dimens.sectionSpacing))
                            Column {
                                Text(
                                    text = remember(account?.displayName) { account?.displayName ?: "John Doe" },
                                    fontSize = dimens.bodySize,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Foreground
                                )
                                Text(
                                    text = remember(account?.email) { account?.email ?: "johndoe@gmail.com" },
                                    fontSize = dimens.subtitleSize,
                                    color = MutedForeground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .background(Success, CircleShape)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = AppStrings.connected,
                                        fontSize = dimens.subtitleSize,
                                        color = Primary,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // ============ GOOGLE DRIVE STORAGE CARD ============
        item {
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
                Column(modifier = Modifier.padding(dimens.cardPadding)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Google Drive Storage",
                            fontSize = dimens.sectionHeaderSize,
                            fontWeight = FontWeight.SemiBold,
                            color = Foreground
                        )
                        val context = androidx.compose.ui.platform.LocalContext.current
                        Row(
                            modifier = Modifier.clickable {
                                // Open Google Drive storage management in browser
                                val intent = android.content.Intent(
                                    android.content.Intent.ACTION_VIEW,
                                    android.net.Uri.parse("https://drive.google.com/settings/storage")
                                )
                                context.startActivity(intent)
                            },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = AppStrings.manage,
                                fontSize = dimens.bodySize,
                                color = Primary,
                                fontWeight = FontWeight.Medium
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                painter = painterResource(id = R.drawable.ic_external_link),
                                contentDescription = null,
                                tint = Primary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(dimens.sectionSpacing))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = AppStrings.usedStorage,
                            fontSize = dimens.bodySize,
                            color = MutedForeground
                        )
                        Text(
                            text = "$usageGB ${AppStrings.fromStorage} $limitGB",
                            fontSize = dimens.bodySize,
                            fontWeight = FontWeight.Medium,
                            color = Foreground
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    // Progress bar - segmented: Backup (green) + Otther (dark gray)
                    // driveUsage is a parameter of this function, use it directly
                    
                    val (displayTotalProgress, displayBackupProgress) = remember(usageProgress, driveUsage, totalSize) {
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
                            .height(8.dp)
                            .clip(ProgressBarShape)
                            .background(Muted)
                    ) {
                        // Layer 1: Total usage (Backup + Others) in dark gray
                        if (displayTotalProgress > 0f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(displayTotalProgress.coerceIn(0f, 1f))
                                    .fillMaxHeight()
                                    .background(MutedForeground)
                            )
                        }
                        // Layer 2: Backup portion in green (overlaid on left)
                        if (displayBackupProgress > 0f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(displayBackupProgress.coerceIn(0f, 1f))
                                    .fillMaxHeight()
                                    .background(Primary)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Storage breakdown - Backup vs Lainnya (calculated)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        // Cached values to avoid formatSize recomposition
                        val formattedTotalSizeText = remember(totalSize) { formatSize(totalSize) }
                        val formattedLainnyaSizeText = remember(driveUsage, totalSize) {
                            val lainnyaSize = if (driveUsage > totalSize) driveUsage - totalSize else 0L
                            formatSize(lainnyaSize)
                        }
                        
                        // Backup = file yang di-backup dari app ini
                        StorageItem(color = Primary, value = formattedTotalSizeText, label = "Backup")
                        // Lainnya = total Drive usage - Backup size (Drive, Gmail, dll)
                        StorageItem(color = MutedForeground, value = formattedLainnyaSizeText, label = AppStrings.other)
                    }
                }
            }
        }

        // ============ STATISTIK BACKUP CARD ============
        item(key = "backup_stats") {
            Card(
                modifier = Modifier
                    .padding(horizontal = dimens.screenPaddingHorizontal)
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                colors = CardDefaults.cardColors(containerColor = Card),
                shape = CardShape,
                border = CardBorder,
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column(modifier = Modifier.padding(dimens.cardPadding)) {
                    Text(
                        text = AppStrings.backupStats,
                        fontSize = dimens.sectionHeaderSize,
                        fontWeight = FontWeight.SemiBold,
                        color = Foreground,
                        modifier = Modifier.padding(bottom = dimens.cardPadding)
                    )

                    Row(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = totalFiles.toString(),
                                fontSize = dimens.statNumberSize,
                                fontWeight = FontWeight.Bold,
                                color = Foreground
                            )
                            Text(
                                text = AppStrings.totalBackupFiles,
                                fontSize = dimens.subtitleSize,
                                color = MutedForeground
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            val totalStatsText = remember(totalSize) { formatSize(totalSize) }
                            Text(
                                text = totalStatsText,
                                fontSize = dimens.statNumberSize,
                                fontWeight = FontWeight.Bold,
                                color = Foreground
                            )
                            Text(
                                text = AppStrings.storageSavedLabel,
                                fontSize = dimens.subtitleSize,
                                color = MutedForeground
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(dimens.cardPadding))

                    Row(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = daysActive.toString(),
                                fontSize = dimens.statNumberSize,
                                fontWeight = FontWeight.Bold,
                                color = Foreground
                            )
                            Text(
                                text = AppStrings.daysActive,
                                fontSize = dimens.subtitleSize,
                                color = MutedForeground
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = successRate,
                                fontSize = dimens.statNumberSize,
                                fontWeight = FontWeight.Bold,
                                color = Foreground
                            )
                            Text(
                                text = AppStrings.successRate,
                                fontSize = dimens.subtitleSize,
                                color = MutedForeground
                            )
                        }
                    }
                }
            }
        }

        // ============ MENU ITEMS CARD ============
        item(key = "menu_items") {
            Card(
                modifier = Modifier
                    .padding(horizontal = dimens.screenPaddingHorizontal)
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                colors = CardDefaults.cardColors(containerColor = Card),
                shape = CardShape,
                border = CardBorder,
                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
            ) {
                Column {
                    MenuRow(
                        iconRes = R.drawable.ic_shield,
                        iconBg = BlueLight,
                        iconTint = BlueDark,
                        title = AppStrings.securityPrivacy,
                        subtitle = AppStrings.securityPrivacyDesc,
                        onClick = onSecurityPrivacyClick
                    )
                    Divider(modifier = Modifier.padding(horizontal = 16.dp), color = Border)
                    MenuRow(
                        iconRes = R.drawable.ic_bell,
                        iconBg = YellowLight,
                        iconTint = YellowDark,
                        title = AppStrings.notifications,
                        subtitle = AppStrings.notificationsDesc,
                        onClick = onNotificationsClick
                    )
                    Divider(modifier = Modifier.padding(horizontal = 16.dp), color = Border)
                    MenuRow(
                        iconRes = R.drawable.ic_help,
                        iconBg = GreenLight,
                        iconTint = GreenDark,
                        title = AppStrings.helpSupport,
                        subtitle = AppStrings.helpSupportDesc,
                        onClick = onHelpSupportClick
                    )
                    Divider(modifier = Modifier.padding(horizontal = 16.dp), color = Border)
                    MenuRow(
                        iconRes = R.drawable.ic_info,
                        iconBg = PurpleLight,
                        iconTint = PurpleDark,
                        title = AppStrings.aboutApp,
                        subtitle = "${AppStrings.version} 1.0.0",
                        onClick = onAboutAppClick
                    )
                    Divider(modifier = Modifier.padding(horizontal = 16.dp), color = Border)
                    MenuRow(
                        iconRes = R.drawable.ic_star,
                        iconBg = RedLight,
                        iconTint = RedDark,
                        title = AppStrings.rateApp,
                        subtitle = AppStrings.rateAppDesc,
                        onClick = onRateClick
                    )
                }
            }
        }

        // ============ LOGOUT BUTTON ============
        item(key = "logout_button") {
            Card(
                modifier = Modifier
                    .padding(horizontal = dimens.screenPaddingHorizontal)
                    .fillMaxWidth()
                    .clickable { onLogoutClick() },
                colors = CardDefaults.cardColors(containerColor = Destructive),
                shape = CardShape
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_logout),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = AppStrings.logoutButton,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
            }
        }

        // ============ FOOTER ============
        item(key = "footer") {
            Spacer(modifier = Modifier.height(24.dp))
            Text(
                text = "DriveAutoBackup v1.0.0 • Made with ❤️",
                fontSize = 12.sp,
                color = MutedForeground,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = dimens.screenPaddingHorizontal).fillMaxWidth()
            )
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
fun StorageItem(color: Color, value: String, label: String) {
    val dimens = AppDimens.get()
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(color, CircleShape)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = value,
            fontSize = dimens.bodySize,
            fontWeight = FontWeight.SemiBold,
            color = Foreground
        )
        Text(
            text = label,
            fontSize = dimens.subtitleSize,
            color = MutedForeground
        )
    }
}

@Composable
fun MenuRow(
    iconRes: Int,
    iconBg: Color,
    iconTint: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit = {}
) {
    val dimens = AppDimens.get()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(dimens.cardPadding),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(dimens.avatarSize)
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
                text = title,
                fontSize = dimens.sectionHeaderSize,
                fontWeight = FontWeight.Medium,
                color = Foreground
            )
            Text(
                text = subtitle,
                fontSize = dimens.subtitleSize,
                color = MutedForeground
            )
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
fun AccountContent(
    onLogout: () -> Unit,
    onNavigateToLegalScreen: (String) -> Unit = {},
    authViewModel: AuthViewModel = hiltViewModel(),
    dashboardViewModel: DashboardViewModel = hiltViewModel(),
    settingsViewModel: SettingsViewModel = hiltViewModel()
) = AccountScreen(
    onLogout = onLogout,
    onNavigateToLegalScreen = onNavigateToLegalScreen,
    modifier = Modifier,
    authViewModel = authViewModel,
    dashboardViewModel = dashboardViewModel,
    settingsViewModel = settingsViewModel
)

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
