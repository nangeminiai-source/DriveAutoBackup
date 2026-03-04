package com.nan.driveautobackup.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// ============ APP COLORS DATA CLASS ============
// Holds all semantic colors for the app. Light and Dark instances are provided via CompositionLocal.
data class AppColors(
    val background: Color,
    val card: Color,
    val foreground: Color,
    val mutedForeground: Color,
    val muted: Color,
    val border: Color,
    val primary: Color,
    val primaryLight: Color,
    val primaryDark: Color,
    val success: Color,
    val successLight: Color,
    val warning: Color,
    val warningLight: Color,
    val destructive: Color,
    val destructiveLight: Color,
    // Folder icon colors
    val greenLight: Color,
    val greenDark: Color,
    val blueLight: Color,
    val blueDark: Color,
    val redLight: Color,
    val redDark: Color,
    val purpleLight: Color,
    val purpleDark: Color,
    val yellowLight: Color,
    val yellowDark: Color,
)

// ============ LIGHT PALETTE ============
val LightAppColors = AppColors(
    background = Color(0xFFF4F4F4),
    card = Color(0xFFFFFFFF),
    foreground = Color(0xFF1A1A1A),
    mutedForeground = Color(0xFF4A4A4A),
    muted = Color(0xFFF0F0F0),
    border = Color(0xFFE0E0E0),
    primary = Color(0xFF16A34A),
    primaryLight = Color(0xFFDCFCE7),
    primaryDark = Color(0xFF15803D),
    success = Color(0xFF22C55E),
    successLight = Color(0x3322C55E),
    warning = Color(0xFFF59E0B),
    warningLight = Color(0x33F59E0B),
    destructive = Color(0xFFEF4444),
    destructiveLight = Color(0x33EF4444),
    greenLight = Color(0xFFDCFCE7),
    greenDark = Color(0xFF16A34A),
    blueLight = Color(0xFFDBEAFE),
    blueDark = Color(0xFF2563EB),
    redLight = Color(0xFFFEE2E2),
    redDark = Color(0xFFDC2626),
    purpleLight = Color(0xFFF3E8FF),
    purpleDark = Color(0xFF9333EA),
    yellowLight = Color(0xFFFEF9C3),
    yellowDark = Color(0xFFCA8A04),
)

// ============ DARK PALETTE ============
val DarkAppColors = AppColors(
    background = Color(0xFF121212),
    card = Color(0xFF1E1E1E),
    foreground = Color(0xFFE5E5E5),
    mutedForeground = Color(0xFF9CA3AF),
    muted = Color(0xFF252525),
    border = Color(0xFF2A2A2A),
    primary = Color(0xFF16A34A),       // Same as light theme
    primaryLight = Color(0xFF1A3A2A),  // Dark green tint
    primaryDark = Color(0xFF16A34A),
    success = Color(0xFF22C55E),
    successLight = Color(0xFF1A3A2A), // Match GreenLight solid dark color
    warning = Color(0xFFF59E0B),
    warningLight = Color(0xFF3A321A), // Match YellowLight solid dark color
    destructive = Color(0xFFEF4444),
    destructiveLight = Color(0xFF3A1A1A), // Match RedLight solid dark color
    greenLight = Color(0xFF1A3A2A),
    greenDark = Color(0xFF22C55E),
    blueLight = Color(0xFF1A2744),
    blueDark = Color(0xFF60A5FA),
    redLight = Color(0xFF3A1A1A),
    redDark = Color(0xFFF87171),
    purpleLight = Color(0xFF2A1A3A),
    purpleDark = Color(0xFFC084FC),
    yellowLight = Color(0xFF3A321A),
    yellowDark = Color(0xFFFBBF24),
)

// ============ COMPOSITION LOCAL ============
val LocalAppColors = staticCompositionLocalOf { LightAppColors }

// ============ DYNAMIC GETTERS ============
// These shadow the old top-level vals. Existing code like `color = Background` keeps working
// but now dynamically resolves to light or dark values via CompositionLocal.

val Background: Color @Composable get() = LocalAppColors.current.background
val BackgroundLight: Color @Composable get() = LocalAppColors.current.background
val Card: Color @Composable get() = LocalAppColors.current.card
val CardBackground: Color @Composable get() = LocalAppColors.current.card
val Foreground: Color @Composable get() = LocalAppColors.current.foreground
val TextPrimary: Color @Composable get() = LocalAppColors.current.foreground
val MutedForeground: Color @Composable get() = LocalAppColors.current.mutedForeground
val TextSecondary: Color @Composable get() = LocalAppColors.current.mutedForeground
val Muted: Color @Composable get() = LocalAppColors.current.muted
val Border: Color @Composable get() = LocalAppColors.current.border

// Primary
val Primary: Color @Composable get() = LocalAppColors.current.primary
val PrimaryLight: Color @Composable get() = LocalAppColors.current.primaryLight
val PrimaryDark: Color @Composable get() = LocalAppColors.current.primaryDark
val TealPrimary: Color @Composable get() = LocalAppColors.current.primary
val TealSecondary: Color @Composable get() = LocalAppColors.current.primaryLight
val TealDark: Color @Composable get() = LocalAppColors.current.primaryDark

// Status
val Success: Color @Composable get() = LocalAppColors.current.success
val SuccessLight: Color @Composable get() = LocalAppColors.current.successLight
val SuccessGreen: Color @Composable get() = LocalAppColors.current.success
val Warning: Color @Composable get() = LocalAppColors.current.warning
val WarningLight: Color @Composable get() = LocalAppColors.current.warningLight
val WarningOrange: Color @Composable get() = LocalAppColors.current.warning
val Destructive: Color @Composable get() = LocalAppColors.current.destructive
val DestructiveLight: Color @Composable get() = LocalAppColors.current.destructiveLight

// Folder icon colors
val GreenLight: Color @Composable get() = LocalAppColors.current.greenLight
val GreenDark: Color @Composable get() = LocalAppColors.current.greenDark
val BlueLight: Color @Composable get() = LocalAppColors.current.blueLight
val BlueDark: Color @Composable get() = LocalAppColors.current.blueDark
val RedLight: Color @Composable get() = LocalAppColors.current.redLight
val RedDark: Color @Composable get() = LocalAppColors.current.redDark
val PurpleLight: Color @Composable get() = LocalAppColors.current.purpleLight
val PurpleDark: Color @Composable get() = LocalAppColors.current.purpleDark
val YellowLight: Color @Composable get() = LocalAppColors.current.yellowLight
val YellowDark: Color @Composable get() = LocalAppColors.current.yellowDark
