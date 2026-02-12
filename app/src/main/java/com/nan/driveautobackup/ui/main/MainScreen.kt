package com.nan.driveautobackup.ui.main

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.runtime.*

import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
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

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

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
            iconSize = 18.dp,
            fontSize = 11.sp,  // Increased from 9sp for readability
            horizontalPadding = 6.dp,
            verticalPadding = 4.dp,
            spacerHeight = 2.dp,
            navbarVerticalPadding = 4.dp,
            cornerRadius = 16.dp
        )
        screenWidth < 400 -> ResponsiveNavSizes(
            iconSize = 20.dp,
            fontSize = 12.sp,  // Increased from 10sp for readability
            horizontalPadding = 8.dp,
            verticalPadding = 6.dp,
            spacerHeight = 3.dp,
            navbarVerticalPadding = 5.dp,
            cornerRadius = 18.dp
        )
        else -> ResponsiveNavSizes(
            iconSize = 24.dp,
            fontSize = 12.sp,  // Increased from 11sp for consistency
            horizontalPadding = 12.dp,
            verticalPadding = 8.dp,
            spacerHeight = 4.dp,
            navbarVerticalPadding = 6.dp,
            cornerRadius = 20.dp
        )
    }
}

// ============ STATIC STATE: Persists across navigation ============
// This flag tracks if MainScreen has ever loaded data in this app session
// Used to skip splash screen when returning from legal screens
object MainScreenState {
    var hasLoadedOnce = false
    var lastSelectedPage = 0  // Remember which page user was on (fixes flash on back)
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun MainScreen(
    onLogout: () -> Unit,
    onNavigateToLegalScreen: (String) -> Unit = {},  // Kept for compatibility but unused
    authViewModel: AuthViewModel = hiltViewModel(),
    dashboardViewModel: DashboardViewModel = hiltViewModel(),
    foldersViewModel: FoldersViewModel = hiltViewModel(),
    settingsViewModel: SettingsViewModel = hiltViewModel()
) {
    // ============ LEGAL SCREEN OVERLAY STACK ============
    // Legal screens render as overlay on top of MainScreen for instant back
    // Using stack (List) to support nested navigation (e.g., Security → Privacy Policy)
    var legalScreenStack by remember { mutableStateOf<List<String>>(emptyList()) }
    
    // Collect notification state for NotificationSettingsScreen
    val notifications by settingsViewModel.notifications.collectAsState()
    // Coroutine scope for pager animation
    val coroutineScope = rememberCoroutineScope()
    
    // Get responsive sizes based on screen width
    val sizes = getResponsiveNavSizes()
    
    val navItems = listOf(
        NavItem("Home", R.drawable.ic_home),
        NavItem("Folders", R.drawable.ic_folder),
        NavItem("Settings", R.drawable.ic_settings),
        NavItem("History", R.drawable.ic_history),
        NavItem("Account", R.drawable.ic_account)
    )
    
    // HorizontalPager state - keeps track of current page
    // Uses lastSelectedPage so returning from legal screens doesn't flash
    val pagerState = rememberPagerState(
        initialPage = MainScreenState.lastSelectedPage,
        initialPageOffsetFraction = 0f,
        pageCount = { navItems.size }
    )
    
    // ============ BACK HANDLER: WhatsApp-style navigation ============
    // If not on Home tab (page 0), back goes to Home first
    // If already on Home, allow default behavior (exit app)
    // Use settledPage (not currentPage) to prevent recomposition during swipe animation
    val isNotOnHomePage by remember {
        derivedStateOf { pagerState.settledPage != 0 }
    }
    // BackHandler for overlay (highest priority) - pops from stack
    BackHandler(enabled = legalScreenStack.isNotEmpty()) {
        legalScreenStack = legalScreenStack.dropLast(1)  // Pop last screen from stack
    }
    
    // BackHandler for pager (only when no overlay)
    BackHandler(enabled = isNotOnHomePage && legalScreenStack.isEmpty()) {
        coroutineScope.launch {
            pagerState.animateScrollToPage(0) // Use animate for smoother transition
        }
    }
    
    // ============ TRACK PAGE CHANGES ============
    // Save current page so we return to correct page after legal screen back
    LaunchedEffect(pagerState.settledPage) {
        MainScreenState.lastSelectedPage = pagerState.settledPage
    }

    // ============ PRE-WARM: Load data only on FIRST app start ============
    // IMMEDIATE CHECK: If already loaded, skip ALL loading logic
    // This prevents flash when returning from legal screens
    if (MainScreenState.hasLoadedOnce) {
        // Data ready, continue to render content below
    } else {
        // First time loading - show splash and wait for data
        var isDataReady by remember { mutableStateOf(false) }
        
        LaunchedEffect(Unit) {
            // Tunggu semua StateFlow punya nilai
            dashboardViewModel.recentLogs.first()
            dashboardViewModel.totalBackedUpFiles.first()
            dashboardViewModel.storageQuota.first()
            foldersViewModel.folders.first()
            settingsViewModel.wifiOnly.first()
            authViewModel.user.first()
            
            MainScreenState.hasLoadedOnce = true
            isDataReady = true
        }
        
        if (!isDataReady) {
            SplashLoadingScreen()
            return
        }
    }

    // Main content wrapped in Box for overlay support
    Box(modifier = Modifier.fillMaxSize()) {
        // Layer 1: Main Scaffold with navbar and pager
        Scaffold(
        bottomBar = {
            // Responsive Bottom Navigation
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(
                        elevation = 8.dp,
                        shape = RoundedCornerShape(topStart = sizes.cornerRadius, topEnd = sizes.cornerRadius)
                    )
                    .clip(RoundedCornerShape(topStart = sizes.cornerRadius, topEnd = sizes.cornerRadius))
                    .background(Card)
                    .padding(horizontal = 4.dp, vertical = sizes.navbarVerticalPadding)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    navItems.forEachIndexed { index, item ->
                        NavBarItem(
                            item = item,
                            isSelected = pagerState.currentPage == index,
                            onClick = { 
                                // INSTANT jump to page when bottom nav tapped (no animation)
                                coroutineScope.launch {
                                    pagerState.scrollToPage(index)
                                }
                            },
                            sizes = sizes
                        )
                    }
                }
            }
        }
    ) { paddingValues ->
        // HorizontalPager - enables swipe between tabs
        // beyondBoundsPageCount = 1 keeps adjacent pages composed (lighter than all 5)
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            beyondBoundsPageCount = 1, // Preload 1 page each side (3 total, not all 5)
            key = { it }, // Stable key for each page
            pageSpacing = 0.dp, // No gap between pages
            flingBehavior = PagerDefaults.flingBehavior(
                state = pagerState,
                snapAnimationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMedium // 1500f = fast snap like WhatsApp
                ),
                snapPositionalThreshold = 0.35f // Snap at 35% swipe (default 50%) = more responsive
            )
        ) { page ->
            // Render screen based on page index
            when (page) {
                0 -> DashboardContent(
                    viewModel = dashboardViewModel,
                    foldersViewModel = foldersViewModel,
                    authViewModel = authViewModel,
                    onNavigateToFolders = {
                        coroutineScope.launch {
                            pagerState.scrollToPage(1) // Navigate to Folders tab
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
                1 -> FoldersScreen(
                    viewModel = foldersViewModel,
                    modifier = Modifier.fillMaxSize()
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
                    dashboardViewModel = dashboardViewModel,
                    settingsViewModel = settingsViewModel,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
    
    // Layer 2: Legal Screen Overlay (full-screen, covers navbar)
    // Render the topmost screen in the stack
    legalScreenStack.lastOrNull()?.let { screen ->
        when (screen) {
            "security_privacy" -> SecurityPrivacyScreen(
                onBack = { legalScreenStack = legalScreenStack.dropLast(1) },
                onNavigateToPrivacyPolicy = { legalScreenStack = legalScreenStack + "privacy_policy" }
            )
            "notifications" -> NotificationSettingsScreen(
                isNotificationsEnabled = notifications,
                onNotificationsEnabledChange = { settingsViewModel.setNotifications(it) },
                onBack = { legalScreenStack = legalScreenStack.dropLast(1) }
            )
            "help_support" -> HelpSupportScreen(
                onBack = { legalScreenStack = legalScreenStack.dropLast(1) }
            )
            "about_app" -> AboutAppScreen(
                onBack = { legalScreenStack = legalScreenStack.dropLast(1) },
                onNavigateToPrivacyPolicy = { legalScreenStack = legalScreenStack + "privacy_policy" },
                onNavigateToTermsOfService = { legalScreenStack = legalScreenStack + "terms_of_service" }
            )
            "privacy_policy" -> PrivacyPolicyScreen(
                onBack = { legalScreenStack = legalScreenStack.dropLast(1) }
            )
            "terms_of_service" -> TermsOfServiceScreen(
                onBack = { legalScreenStack = legalScreenStack.dropLast(1) }
            )
        }
    }
    }  // End Box
}

@Composable
fun NavBarItem(
    item: NavItem,
    isSelected: Boolean,
    onClick: () -> Unit,
    sizes: ResponsiveNavSizes
) {
    Column(
        modifier = Modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onClick() }
            .padding(horizontal = sizes.horizontalPadding, vertical = sizes.verticalPadding),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            painter = painterResource(id = item.iconRes),
            contentDescription = item.label,
            tint = if (isSelected) Primary else MutedForeground,
            modifier = Modifier.size(sizes.iconSize)
        )
        Spacer(modifier = Modifier.height(sizes.spacerHeight))
        Text(
            text = item.label,
            fontSize = sizes.fontSize,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (isSelected) Primary else MutedForeground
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
