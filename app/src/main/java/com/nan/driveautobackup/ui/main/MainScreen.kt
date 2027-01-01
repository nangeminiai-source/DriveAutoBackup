package com.nan.driveautobackup.ui.main

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow

import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.nan.driveautobackup.R
import com.nan.driveautobackup.ui.auth.AuthViewModel
import com.nan.driveautobackup.ui.dashboard.DashboardContent
import com.nan.driveautobackup.ui.folders.FoldersScreen
import com.nan.driveautobackup.ui.settings.SettingsScreen
import com.nan.driveautobackup.ui.dashboard.DashboardViewModel
import com.nan.driveautobackup.ui.folders.FoldersViewModel
import com.nan.driveautobackup.ui.settings.SettingsViewModel
import com.nan.driveautobackup.ui.history.HistoryScreen
import com.nan.driveautobackup.ui.account.AccountScreen
import androidx.compose.ui.graphics.Color
import com.nan.driveautobackup.ui.theme.*
import com.nan.driveautobackup.ui.legal.*
import com.nan.driveautobackup.ui.folders.FolderSettingsScreen
import com.nan.driveautobackup.data.local.BackupFolder
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollState

data class NavItem(
    val label: String,
    val iconRes: Int
)

// ============ RESPONSIVE BREAKPOINTS (like Tailwind) ============
// sm: < 360dp (small phones, Android 5 era)
// md: 360-400dp (medium phones)
// lg: > 400dp (large phones, Android 10+)

data class ResponsiveNavSizes(
    val iconSize: Dp,
    val fontSize: TextUnit,
    val horizontalPadding: Dp,
    val verticalPadding: Dp,
    val spacerHeight: Dp,
    val navbarVerticalPadding: Dp,
    val cornerRadius: Dp
)

@Composable
fun getResponsiveNavSizes(): ResponsiveNavSizes {
    val configuration = LocalConfiguration.current
    val screenWidth = configuration.screenWidthDp
    
    return when {
        screenWidth < 360 -> ResponsiveNavSizes(
            iconSize = 22.dp,
            fontSize = 11.sp,
            horizontalPadding = 4.dp,
            verticalPadding = 4.dp,
            spacerHeight = 2.dp,
            navbarVerticalPadding = 6.dp,
            cornerRadius = 16.dp
        )
        screenWidth < 400 -> ResponsiveNavSizes(
            iconSize = 24.dp,
            fontSize = 12.sp,
            horizontalPadding = 4.dp,
            verticalPadding = 5.dp,
            spacerHeight = 3.dp,
            navbarVerticalPadding = 7.dp,
            cornerRadius = 18.dp
        )
        else -> ResponsiveNavSizes(
            iconSize = 26.dp,
            fontSize = 12.sp,
            horizontalPadding = 8.dp,
            verticalPadding = 6.dp,
            spacerHeight = 4.dp,
            navbarVerticalPadding = 8.dp,
            cornerRadius = 20.dp
        )
    }
}

@Composable
fun MainScreen(
    onLogout: () -> Unit,
    authViewModel: AuthViewModel = hiltViewModel(),
    dashboardViewModel: DashboardViewModel = hiltViewModel(),
    foldersViewModel: FoldersViewModel = hiltViewModel(),
    settingsViewModel: SettingsViewModel = hiltViewModel()
) {
    // ============ LEGAL SCREEN OVERLAY STACK ============
    var legalScreenStack by remember { mutableStateOf<List<String>>(emptyList()) }
    
    // Track which folder is being configured
    var selectedFolderForSettings by remember { mutableStateOf<BackupFolder?>(null) }
    
    // Get responsive sizes based on screen width
    val sizes = getResponsiveNavSizes()
    
    val navItems = remember { listOf(
        NavItem("Home", R.drawable.ic_home),
        NavItem("Folders", R.drawable.ic_folder),
        NavItem("Settings", R.drawable.ic_settings),
        NavItem("History", R.drawable.ic_history),
        NavItem("Account", R.drawable.ic_account)
    ) }

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    // ============ BACK HANDLER ============
    val isNotOnHomePage by remember { derivedStateOf { selectedTab != 0 } }
    
    // BackHandler for overlay (highest priority)
    BackHandler(enabled = legalScreenStack.isNotEmpty()) {
        legalScreenStack = legalScreenStack.dropLast(1)
    }
    
    // BackHandler for tabs: back goes to Home first
    BackHandler(enabled = isNotOnHomePage && legalScreenStack.isEmpty()) {
        selectedTab = 0
    }

    // Main content wrapped in Box for overlay support
    Box(modifier = Modifier.fillMaxSize()) {
        // Layer 1: Main Scaffold with navbar
        Scaffold(
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .background(Card)
                    .padding(horizontal = 4.dp) // NO vertical padding here — handled inside NavBarItem
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    navItems.forEachIndexed { index, item ->
                        NavBarItem(
                            item = item,
                            isSelected = selectedTab == index,
                            onClick = { selectedTab = index },
                            sizes = sizes,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    ) { paddingValues ->
        // ============ INSTANT TAB SWITCH (no Pager, no animation) ============
        // Only apply BOTTOM padding (for bottom nav bar).
        // Skip top padding so green headers can extend behind transparent status bar.
        // Each screen handles its own status bar inset internally.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = paddingValues.calculateBottomPadding())
        ) {
            TabContent(selectedTab) {
                when (selectedTab) {
                    0 -> DashboardContent(
                        viewModel = dashboardViewModel,
                        foldersViewModel = foldersViewModel,
                        authViewModel = authViewModel,
                        onNavigateToFolders = { selectedTab = 1 },
                        modifier = Modifier.fillMaxSize()
                    )
                    1 -> FoldersScreen(
                        viewModel = foldersViewModel,
                        modifier = Modifier.fillMaxSize(),
                        onOpenFolderSettings = { folder ->
                            selectedFolderForSettings = folder
                            legalScreenStack = listOf("folder_settings")
                        }
                    )
                    2 -> SettingsScreen(
                        viewModel = settingsViewModel,
                        modifier = Modifier.fillMaxSize()
                    )
                    3 -> HistoryScreen(
                        dashboardViewModel = dashboardViewModel,
                        modifier = Modifier.fillMaxSize()
                    )
                    4 -> AccountScreen(
                        onLogout = onLogout,
                        onNavigateToLegalScreen = { route -> legalScreenStack = listOf(route) },
                        authViewModel = authViewModel,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }

    // Draw just the top destination. Avoid shifting or blending two full screens on every frame.
    legalScreenStack.lastOrNull()?.let { screen ->
            val securityPrivacyScrollState = remember { LazyListState() }
            val aboutAppScrollState = remember { LazyListState() }
            val privacyPolicyScrollState = rememberScrollState()
            val termsOfServiceScrollState = rememberScrollState()
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = Background
            ) {
                when (screen) {
                    "security_privacy" -> SecurityPrivacyScreen(
                        onBack = { legalScreenStack = legalScreenStack.dropLast(1) },
                        onNavigateToPrivacyPolicy = { legalScreenStack = legalScreenStack + "privacy_policy" },
                        lazyListState = securityPrivacyScrollState
                    )
                    "notifications" -> NotificationSettingsScreen(
                        isNotificationsEnabled = settingsViewModel.notifications.collectAsState().value,
                        onNotificationsEnabledChange = { settingsViewModel.setNotifications(it) },
                        onBack = { legalScreenStack = legalScreenStack.dropLast(1) }
                    )
                    "help_support" -> HelpSupportScreen(
                        onBack = { legalScreenStack = legalScreenStack.dropLast(1) }
                    )
                    "about_app" -> AboutAppScreen(
                        onBack = { legalScreenStack = legalScreenStack.dropLast(1) },
                        onNavigateToPrivacyPolicy = { legalScreenStack = legalScreenStack + "privacy_policy" },
                        onNavigateToTermsOfService = { legalScreenStack = legalScreenStack + "terms_of_service" },
                        lazyListState = aboutAppScrollState
                    )
                    "privacy_policy" -> PrivacyPolicyScreen(
                        onBack = { legalScreenStack = legalScreenStack.dropLast(1) },
                        scrollState = privacyPolicyScrollState
                    )
                    "terms_of_service" -> TermsOfServiceScreen(
                        onBack = { legalScreenStack = legalScreenStack.dropLast(1) },
                        scrollState = termsOfServiceScrollState
                    )
                    "folder_settings" -> selectedFolderForSettings?.let { folder ->
                        FolderSettingsScreen(
                            folder = folder,
                            settingsRepository = foldersViewModel.settingsRepository,
                            onBack = { 
                                legalScreenStack = legalScreenStack.dropLast(1)
                            },
                            onSave = { updatedFolder ->
                                foldersViewModel.updateFolderSettings(updatedFolder)
                            }
                        )
                    }
                }
            }
    }
    }  // End Box
}

@Composable
internal fun TabContent(tab: Int, content: @Composable () -> Unit) {
    rememberSaveableStateHolder().SaveableStateProvider(tab, content)
}

@Composable
fun NavBarItem(
    item: NavItem,
    isSelected: Boolean,
    onClick: () -> Unit,
    sizes: ResponsiveNavSizes,
    modifier: Modifier = Modifier
) {
    val iconTint = if (isSelected) Primary else MutedForeground
    val pillColor = if (isSelected) Primary.copy(alpha = 0.12f) else Color.Transparent

    Column(
        modifier = modifier
            .selectable(selected = isSelected, role = Role.Tab, onClick = onClick)
            .padding(vertical = sizes.navbarVerticalPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Keep icon and text positions stable when switching tabs.
        Box(
            modifier = Modifier
                .background(pillColor, RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = item.iconRes),
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(sizes.iconSize)
            )
        }
        Spacer(modifier = Modifier.height(sizes.spacerHeight))
        Text(
            text = item.label,
            fontSize = sizes.fontSize,
            fontWeight = FontWeight.Medium, // Same weight always — prevents text shift
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            color = iconTint
        )
    }
}

// ============ SPLASH LOADING SCREEN ============
// Tampil sementara data di-load di background
@Composable
fun SplashLoadingScreen() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Primary),
        contentAlignment = Alignment.Center
    ) {
        // Logo - same size and position as cold start splash (100dp, centered)
        Icon(
            painter = painterResource(id = R.drawable.ic_splash_logo_new),
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(100.dp)
        )
    }
}
