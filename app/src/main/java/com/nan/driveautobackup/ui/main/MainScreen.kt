package com.nan.driveautobackup.ui.main

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.runtime.*

import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.zIndex
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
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
import androidx.compose.ui.graphics.graphicsLayer
import com.nan.driveautobackup.ui.theme.*
import com.nan.driveautobackup.ui.legal.*
import com.nan.driveautobackup.ui.folders.FolderSettingsScreen
import com.nan.driveautobackup.data.local.BackupFolder
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.animation.core.tween
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition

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

// ============ STATIC STATE: Persists across navigation ============
object MainScreenState {
    var lastSelectedPage = 0  // Remember which tab user was on
}

@Composable
fun MainScreen(
    onLogout: () -> Unit,
    onNavigateToLegalScreen: (String) -> Unit = {},
    authViewModel: AuthViewModel = hiltViewModel(),
    dashboardViewModel: DashboardViewModel = hiltViewModel(),
    foldersViewModel: FoldersViewModel = hiltViewModel(),
    settingsViewModel: SettingsViewModel = hiltViewModel()
) {
    // ============ LEGAL SCREEN OVERLAY STACK ============
    var legalScreenStack by remember { mutableStateOf<List<String>>(emptyList()) }
    
    // Track which folder is being configured
    var selectedFolderForSettings by remember { mutableStateOf<BackupFolder?>(null) }
    
    // Scroll states hoisted outside AnimatedContent to survive screen recreation
    val securityPrivacyScrollState = remember { LazyListState() }
    val aboutAppScrollState = remember { LazyListState() }
    val privacyPolicyScrollState = rememberScrollState()
    val termsOfServiceScrollState = rememberScrollState()
    
    // Reset scroll to top when legal overlay fully closes (back to Account)
    LaunchedEffect(legalScreenStack.isEmpty()) {
        if (legalScreenStack.isEmpty()) {
            securityPrivacyScrollState.scrollToItem(0)
            aboutAppScrollState.scrollToItem(0)
            privacyPolicyScrollState.scrollTo(0)
            termsOfServiceScrollState.scrollTo(0)
        }
    }
    
    // Collect notification state for NotificationSettingsScreen
    val notifications by settingsViewModel.notifications.collectAsState()
    
    // Get responsive sizes based on screen width
    val sizes = getResponsiveNavSizes()
    
    val navItems = listOf(
        NavItem("Home", R.drawable.ic_home),
        NavItem("Folders", R.drawable.ic_folder),
        NavItem("Settings", R.drawable.ic_settings),
        NavItem("History", R.drawable.ic_history),
        NavItem("Account", R.drawable.ic_account)
    )
    
    // ============ SIMPLE TAB STATE (no Pager overhead) ============
    var selectedTab by remember { mutableIntStateOf(MainScreenState.lastSelectedPage) }
    
    // Track tab changes to persist across navigation
    LaunchedEffect(selectedTab) {
        MainScreenState.lastSelectedPage = selectedTab
    }
    
    // Status bar icon color is now handled by StatusBarScrollEffect in each screen
    // based on actual scroll position — no global reset needed
    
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

    // WhatsApp-style: shift main content left when legal overlay opens
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val scaffoldOffsetFraction by animateFloatAsState(
        targetValue = if (legalScreenStack.isNotEmpty()) -1f / 3f else 0f,
        animationSpec = tween(300),
        label = "scaffoldOffset"
    )

    // Fade out navbar when legal overlay is active to prevent GPU elevation bleed-through
    val navbarAlpha by animateFloatAsState(
        targetValue = if (legalScreenStack.isNotEmpty()) 0f else 1f,
        animationSpec = tween(200),
        label = "navbarAlpha"
    )

    // Main content wrapped in Box for overlay support
    Box(modifier = Modifier.fillMaxSize()) {
        // Layer 1: Main Scaffold with navbar
        Scaffold(
        modifier = Modifier.offset {
            IntOffset(x = (screenWidthDp * scaffoldOffsetFraction).dp.roundToPx(), y = 0)
        },
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { alpha = navbarAlpha }
                    .navigationBarsPadding()
                    .shadow(
                        elevation = 8.dp,
                        shape = RoundedCornerShape(topStart = sizes.cornerRadius, topEnd = sizes.cornerRadius)
                    )
                    .clip(RoundedCornerShape(topStart = sizes.cornerRadius, topEnd = sizes.cornerRadius))
                    .background(Card)
                    .padding(horizontal = 4.dp) // NO vertical padding here — handled inside NavBarItem
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    navItems.forEachIndexed { index, item ->
                        NavBarItem(
                            item = item,
                            isSelected = selectedTab == index,
                            onClick = { selectedTab = index },
                            sizes = sizes,
                            modifier = Modifier.weight(1f).fillMaxHeight()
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
                    dashboardViewModel = dashboardViewModel,
                    settingsViewModel = settingsViewModel,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
    
    // Layer 2: Legal Screen Overlay with slide animation (WhatsApp-style)
    // Track navigation direction: push (forward) vs pop (backward)
    val previousStackSize = remember { mutableIntStateOf(0) }
    val isForward = legalScreenStack.size >= previousStackSize.intValue
    SideEffect { previousStackSize.intValue = legalScreenStack.size }

    AnimatedContent(
        targetState = legalScreenStack.lastOrNull(),
        modifier = Modifier.zIndex(10f),
        transitionSpec = {
            when {
                // Opening first screen: slide in from right
                targetState != null && initialState == null ->
                    slideInHorizontally(
                        initialOffsetX = { it },
                        animationSpec = tween(300)
                    ) togetherWith ExitTransition.None

                // Closing last screen: slide out to right
                targetState == null && initialState != null ->
                    (EnterTransition.None togetherWith slideOutHorizontally(
                        targetOffsetX = { it },
                        animationSpec = tween(300)
                    )).apply { targetContentZIndex = -1f }

                // Nested forward (e.g. Security → Privacy Policy)
                isForward ->
                    slideInHorizontally(
                        initialOffsetX = { it },
                        animationSpec = tween(300)
                    ) togetherWith slideOutHorizontally(
                        targetOffsetX = { -it / 3 },
                        animationSpec = tween(300)
                    )

                // Nested back (e.g. Privacy Policy → Security)
                else ->
                    (slideInHorizontally(
                        initialOffsetX = { -it / 3 },
                        animationSpec = tween(300)
                    ) togetherWith slideOutHorizontally(
                        targetOffsetX = { it },
                        animationSpec = tween(300)
                    )).apply { targetContentZIndex = -1f }
            }
        },
        label = "legalScreenTransition"
    ) { screen ->
        if (screen != null) {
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
        } else {
            // Transparent dummy for exit animation
            Box(modifier = Modifier.fillMaxSize())
        }
    }
    }  // End Box
}

@Composable
fun NavBarItem(
    item: NavItem,
    isSelected: Boolean,
    onClick: () -> Unit,
    sizes: ResponsiveNavSizes,
    modifier: Modifier = Modifier
) {
    // Smooth color animations for tab transitions
    val iconTint by animateColorAsState(
        targetValue = if (isSelected) Primary else MutedForeground,
        animationSpec = tween(200),
        label = "navIconTint"
    )
    val labelColor by animateColorAsState(
        targetValue = if (isSelected) Primary else MutedForeground,
        animationSpec = tween(200),
        label = "navLabelColor"
    )
    val pillColor by animateColorAsState(
        targetValue = if (isSelected) Primary.copy(alpha = 0.12f) else Color.Transparent,
        animationSpec = tween(250),
        label = "navPillColor"
    )

    Column(
        modifier = modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onClick() }
            .padding(vertical = sizes.verticalPadding + sizes.navbarVerticalPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // WhatsApp-style pill indicator behind active icon
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(pillColor)
                .padding(horizontal = 14.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = item.iconRes),
                contentDescription = item.label,
                tint = iconTint,
                modifier = Modifier.size(sizes.iconSize)
            )
        }
        Spacer(modifier = Modifier.height(sizes.spacerHeight))
        Text(
            text = item.label,
            fontSize = sizes.fontSize,
            fontWeight = FontWeight.Medium, // Same weight always — prevents text shift
            color = labelColor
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
