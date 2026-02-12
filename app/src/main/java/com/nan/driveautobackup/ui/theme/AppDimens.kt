package com.nan.driveautobackup.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Screen size categories for responsive design.
 * - COMPACT: Small screens < 360dp (Android 5 era devices)
 * - MEDIUM: Normal phones 360-399dp (most Android 6-8 devices)
 * - EXPANDED: Larger phones >= 400dp (modern flagship devices)
 */
enum class ScreenSize {
    COMPACT,
    MEDIUM,
    EXPANDED
}

/**
 * Interface for responsive dimensions.
 * All values are compile-time constants with zero runtime overhead.
 */
@Stable
interface Dimensions {
    // Screen padding
    val screenPaddingHorizontal: Dp
    val screenPaddingTop: Dp
    val screenPaddingBottom: Dp
    
    // Font sizes
    val titleSize: TextUnit
    val dialogTitleSize: TextUnit
    val dialogDescSize: TextUnit  // Dialog description text (14sp original)
    val sectionHeaderSize: TextUnit
    val bodySize: TextUnit
    val subtitleSize: TextUnit
    val captionSize: TextUnit
    val statNumberSize: TextUnit
    val buttonTextSize: TextUnit
    val valueTextSize: TextUnit  // For value text like "3 types selected"
    
    // Line heights
    val bodyLineHeight: TextUnit
    val subtitleLineHeight: TextUnit
    val lineHeightBody: TextUnit get() = bodyLineHeight  // Alias for convenience
    
    // Card and container padding
    val cardPadding: Dp
    val cardPaddingSmall: Dp
    val rowPadding: Dp
    val dialogPadding: Dp
    val dialogPaddingInner: Dp
    
    // Spacing
    val sectionSpacing: Dp
    val itemSpacing: Dp
    val itemSpacingSmall: Dp
    val iconTextSpacing: Dp
    
    // Icon sizes
    val iconContainerSize: Dp
    val iconContainerSizeSmall: Dp
    val iconSize: Dp
    val iconSizeSmall: Dp
    val avatarSize: Dp
    val avatarSizeLarge: Dp
    
    // Component heights
    val buttonHeight: Dp
    val progressBarHeight: Dp
}

/**
 * Dimensions for COMPACT screens (< 360dp).
 * Optimized for small Android 5 era devices.
 */
private object CompactDimens : Dimensions {
    // Screen padding - reduced for more content space
    override val screenPaddingHorizontal = 14.dp
    override val screenPaddingTop = 14.dp
    override val screenPaddingBottom = 14.dp
    
    // Font sizes - scaled down for small screens
    override val titleSize = 22.sp
    override val dialogTitleSize = 18.sp
    override val dialogDescSize = 12.sp
    override val sectionHeaderSize = 15.sp
    override val bodySize = 14.sp
    override val subtitleSize = 11.sp
    override val captionSize = 10.sp
    override val statNumberSize = 24.sp
    override val buttonTextSize = 14.sp
    override val valueTextSize = 12.sp  // Smaller for compact screens
    
    // Line heights
    override val bodyLineHeight = 18.sp
    override val subtitleLineHeight = 14.sp
    
    // Card and container padding - reduced
    override val cardPadding = 12.dp
    override val cardPaddingSmall = 10.dp
    override val rowPadding = 12.dp
    override val dialogPadding = 12.dp
    override val dialogPaddingInner = 12.dp
    
    // Spacing - reduced
    override val sectionSpacing = 16.dp
    override val itemSpacing = 10.dp
    override val itemSpacingSmall = 6.dp
    override val iconTextSpacing = 10.dp
    
    // Icon sizes - slightly smaller
    override val iconContainerSize = 36.dp
    override val iconContainerSizeSmall = 32.dp
    override val iconSize = 18.dp
    override val iconSizeSmall = 16.dp
    override val avatarSize = 40.dp
    override val avatarSizeLarge = 52.dp
    
    // Component heights
    override val buttonHeight = 44.dp
    override val progressBarHeight = 6.dp
}

/**
 * Dimensions for MEDIUM screens (360-399dp).
 * Standard sizing for most phones.
 */
private object MediumDimens : Dimensions {
    // Screen padding
    override val screenPaddingHorizontal = 18.dp
    override val screenPaddingTop = 16.dp
    override val screenPaddingBottom = 16.dp
    
    // Font sizes
    override val titleSize = 24.sp
    override val dialogTitleSize = 20.sp
    override val dialogDescSize = 13.sp
    override val sectionHeaderSize = 16.sp
    override val bodySize = 16.sp
    override val subtitleSize = 14.sp
    override val captionSize = 13.sp
    override val statNumberSize = 26.sp
    override val buttonTextSize = 15.sp
    override val valueTextSize = 13.sp
    
    // Line heights
    override val bodyLineHeight = 20.sp
    override val subtitleLineHeight = 16.sp
    
    // Card and container padding
    override val cardPadding = 14.dp
    override val cardPaddingSmall = 12.dp
    override val rowPadding = 14.dp
    override val dialogPadding = 14.dp
    override val dialogPaddingInner = 16.dp
    
    // Spacing
    override val sectionSpacing = 18.dp
    override val itemSpacing = 12.dp
    override val itemSpacingSmall = 8.dp
    override val iconTextSpacing = 12.dp
    
    // Icon sizes
    override val iconContainerSize = 38.dp
    override val iconContainerSizeSmall = 34.dp
    override val iconSize = 20.dp
    override val iconSizeSmall = 18.dp
    override val avatarSize = 42.dp
    override val avatarSizeLarge = 54.dp
    
    // Component heights
    override val buttonHeight = 46.dp
    override val progressBarHeight = 7.dp
}

/**
 * Dimensions for EXPANDED screens (>= 400dp).
 * Full sizing for larger/flagship phones - matches current implementation.
 * These are the ORIGINAL sizes before responsive system was added.
 */
private object ExpandedDimens : Dimensions {
    // Screen padding - current values
    override val screenPaddingHorizontal = 20.dp
    override val screenPaddingTop = 16.dp
    override val screenPaddingBottom = 16.dp
    
    // Font sizes - ORIGINAL VALUES for large screens
    override val titleSize = 26.sp
    override val dialogTitleSize = 20.sp
    override val dialogDescSize = 14.sp
    override val sectionHeaderSize = 17.sp
    override val bodySize = 16.sp
    override val subtitleSize = 15.sp
    override val captionSize = 14.sp
    override val statNumberSize = 28.sp
    override val buttonTextSize = 16.sp
    override val valueTextSize = 14.sp
    
    // Line heights - comfortable for large screens
    override val bodyLineHeight = 22.sp
    override val subtitleLineHeight = 20.sp
    
    // Card and container padding - current values
    override val cardPadding = 16.dp
    override val cardPaddingSmall = 12.dp
    override val rowPadding = 16.dp
    override val dialogPadding = 16.dp
    override val dialogPaddingInner = 20.dp
    
    // Spacing - current values
    override val sectionSpacing = 20.dp
    override val itemSpacing = 12.dp
    override val itemSpacingSmall = 8.dp
    override val iconTextSpacing = 12.dp
    
    // Icon sizes - current values
    override val iconContainerSize = 40.dp
    override val iconContainerSizeSmall = 36.dp
    override val iconSize = 20.dp
    override val iconSizeSmall = 18.dp
    override val avatarSize = 44.dp
    override val avatarSizeLarge = 56.dp
    
    // Component heights
    override val buttonHeight = 48.dp
    override val progressBarHeight = 8.dp
}

/**
 * Provider for responsive dimensions.
 * Uses screen width to determine which dimension set to use.
 * 
 * Usage:
 * ```
 * val dimens = AppDimens.get()
 * Text(fontSize = dimens.titleSize)
 * Modifier.padding(dimens.screenPaddingHorizontal)
 * ```
 */
object AppDimens {
    /**
     * Get the appropriate dimensions for the current screen size.
     * This is a lightweight operation that only reads an integer from Configuration.
     */
    @Composable
    fun get(): Dimensions {
        val screenWidth = LocalConfiguration.current.screenWidthDp
        return when {
            screenWidth < 360 -> CompactDimens
            screenWidth < 400 -> MediumDimens
            else -> ExpandedDimens
        }
    }
    
    /**
     * Get current screen size category.
     */
    @Composable
    fun getScreenSize(): ScreenSize {
        val screenWidth = LocalConfiguration.current.screenWidthDp
        return when {
            screenWidth < 360 -> ScreenSize.COMPACT
            screenWidth < 400 -> ScreenSize.MEDIUM
            else -> ScreenSize.EXPANDED
        }
    }
}
