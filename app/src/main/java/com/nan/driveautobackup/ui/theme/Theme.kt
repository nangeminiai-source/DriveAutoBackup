package com.nan.driveautobackup.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val LightColorScheme = lightColorScheme(
    primary = LightAppColors.primary,
    secondary = LightAppColors.primaryDark,
    tertiary = LightAppColors.success,
    background = LightAppColors.background,
    surface = LightAppColors.card,
    surfaceTint = Color.White,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onTertiary = Color.White,
    onBackground = LightAppColors.foreground,
    onSurface = LightAppColors.foreground,
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkAppColors.primary,
    secondary = DarkAppColors.primaryDark,
    tertiary = DarkAppColors.success,
    background = DarkAppColors.background,
    surface = DarkAppColors.card,
    surfaceTint = DarkAppColors.card,
    onPrimary = Color.White,
    onSecondary = Color.White,
    onTertiary = Color.White,
    onBackground = DarkAppColors.foreground,
    onSurface = DarkAppColors.foreground,
)

@Composable
fun DriveAutoBackupTheme(
    themeMode: String = "system", // "system", "light", "dark"
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme() // "system" follows device
    }
    
    val appColors = if (darkTheme) DarkAppColors else LightAppColors
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            
            if (darkTheme) {
                // Dark mode: green status bar with white icons
                window.statusBarColor = DarkAppColors.primaryDark.toArgb()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
                }
            } else {
                // Light mode: green status bar with white icons (same as before)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    window.statusBarColor = LightAppColors.primary.toArgb()
                    WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
                } else {
                    window.statusBarColor = LightAppColors.primary.toArgb()
                }
            }
        }
    }

    CompositionLocalProvider(LocalAppColors provides appColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            content = content
        )
    }
}
