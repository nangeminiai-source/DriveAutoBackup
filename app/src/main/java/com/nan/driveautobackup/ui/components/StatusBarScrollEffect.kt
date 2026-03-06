package com.nan.driveautobackup.ui.components

import android.app.Activity
import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.nan.driveautobackup.ui.theme.*

/**
 * Draws a fixed colored overlay behind the status bar that animates
 * from [startColor] (green) → [endColor] (background) based on scroll progress.
 * Also switches status bar icon color at the threshold.
 *
 * Usage: Place this as an overlay ON TOP of the LazyColumn inside a Box.
 *
 * @param lazyListState The scroll state of the LazyColumn
 * @param greenHeightDp The height of the green header area in dp
 * @param startColor The initial color (green/primary)
 * @param endColor The final color when scrolled (surface/background)
 * @param isDarkTheme Whether the app is in dark mode
 */
@Composable
fun StatusBarScrollEffect(
    lazyListState: LazyListState,
    greenHeightDp: Float,
    startColor: Color,
    endColor: Color,
    isDarkTheme: Boolean
) {
    val density = LocalDensity.current
    val statusBarHeight = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    // Calculate scroll progress: 0.0 (not scrolled) → 1.0 (green scrolled past status bar)
    val scrollProgress by remember {
        derivedStateOf {
            val statusBarPx = with(density) { statusBarHeight.toPx() }
            val greenPx = with(density) { greenHeightDp.dp.toPx() }
            // Threshold: when green area has scrolled enough that it no longer covers status bar
            val threshold = (greenPx - statusBarPx).coerceAtLeast(1f)

            when {
                lazyListState.firstVisibleItemIndex > 0 -> 1f // Header fully scrolled off
                else -> {
                    val offset = lazyListState.firstVisibleItemScrollOffset.toFloat()
                    (offset / threshold).coerceIn(0f, 1f)
                }
            }
        }
    }

    // Smooth animated progress for premium feel
    val animatedProgress by animateFloatAsState(
        targetValue = scrollProgress,
        animationSpec = tween(durationMillis = 100),
        label = "statusBarProgress"
    )

    // Interpolated color
    val overlayColor = lerp(startColor, endColor, animatedProgress)

    // Status bar icon color: switch at 50% progress
    // Only update when the value actually changes to avoid per-frame Binder IPC
    val useLightIcons = if (animatedProgress > 0.5f) !isDarkTheme else false
    val view = LocalView.current
    val lastLightIcons = remember { mutableStateOf(useLightIcons) }
    if (!view.isInEditMode && useLightIcons != lastLightIcons.value) {
        lastLightIcons.value = useLightIcons
        SideEffect {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                val window = (view.context as Activity).window
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = useLightIcons
            }
        }
    }

    // Fixed overlay behind status bar area
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(statusBarHeight)
            .background(overlayColor)
    )
}
