package com.nan.driveautobackup.ui.theme

import androidx.compose.ui.graphics.Color

// ============ PRIMARY COLORS ============
// Tailwind green-600 - Natural green (not AI-generated teal)
val Primary = Color(0xFF16A34A)       // green-600
val PrimaryLight = Color(0xFFDCFCE7)  // green-100
val PrimaryDark = Color(0xFF15803D)   // green-700

// Legacy names (for backward compatibility)
val TealPrimary = Primary
val TealSecondary = PrimaryLight
val TealDark = PrimaryDark

// ============ BACKGROUND COLORS ============
// Very light gray - provides contrast with white cards
val Background = Color(0xFFF7F7F7)    // Very light gray (almost white) for modern clean look
val BackgroundLight = Background
val Card = Color(0xFFFFFFFF)          // Pure white cards #FFFFFF
val CardBackground = Card

// ============ MUTED COLORS ============
val Muted = Color(0xFFF0F0F0)         // Pure neutral gray - NO tint
val MutedForeground = Color(0xFF4A4A4A) // Darker gray text for better readability

// ============ TEXT COLORS ============
val Foreground = Color(0xFF1A1A1A)    // Pure neutral dark text
val TextPrimary = Foreground
val TextSecondary = MutedForeground

// ============ BORDER COLORS ============
val Border = Color(0xFFE0E0E0)        // Pure neutral gray border

// ============ STATUS COLORS ============
val Success = Color(0xFF22C55E)       // hsl(142, 71%, 45%)
val SuccessLight = Color(0x3322C55E)  // 20% opacity - more visible
val SuccessGreen = Success

val Warning = Color(0xFFF59E0B)       // hsl(38, 92%, 50%)
val WarningLight = Color(0x33F59E0B)  // 20% opacity - more visible
val WarningOrange = Warning

val Destructive = Color(0xFFEF4444)   // hsl(0, 84%, 60%)
val DestructiveLight = Color(0x33EF4444) // 20% opacity - more visible

// ============ FOLDER ICON COLORS ============
val GreenLight = Color(0xFFDCFCE7)    // green-100 for WhatsApp
val GreenDark = Color(0xFF16A34A)     // green-600
val BlueLight = Color(0xFFDBEAFE)     // blue-100 for Camera
val BlueDark = Color(0xFF2563EB)      // blue-600
val RedLight = Color(0xFFFEE2E2)      // red-100 for Video
val RedDark = Color(0xFFDC2626)       // red-600
val PurpleLight = Color(0xFFF3E8FF)   // purple-100 for Download
val PurpleDark = Color(0xFF9333EA)    // purple-600
val YellowLight = Color(0xFFFEF9C3)   // yellow-100 for Charging
val YellowDark = Color(0xFFCA8A04)    // yellow-600
