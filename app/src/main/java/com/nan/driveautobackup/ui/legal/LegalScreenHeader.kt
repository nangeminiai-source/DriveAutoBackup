package com.nan.driveautobackup.ui.legal

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.nan.driveautobackup.ui.theme.*

/**
 * Sticky header untuk halaman legal - dipasang di luar LazyColumn
 * Back button dan title dalam satu baris (compact)
 */
@Composable
fun StickyLegalHeader(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    backgroundColor: Color = Background
) {
    val dimens = AppDimens.get()
    
    // Set status bar icon color for legal screens:
    // Light mode → dark icons (on white/light background)
    // Dark mode → light icons (on dark background)
    val view = LocalView.current
    val isDarkTheme = LocalAppColors.current == DarkAppColors
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !isDarkTheme
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(backgroundColor)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = dimens.screenPaddingHorizontal, vertical = dimens.itemSpacing),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Back button
            Box(
                modifier = Modifier
                    .size(dimens.iconContainerSize)
                    .clip(CircleShape)
                    .background(Muted)
                    .clickable { onBack() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.ArrowBack,
                    contentDescription = "Kembali",
                    tint = Foreground,
                    modifier = Modifier.size(dimens.iconSize)
                )
            }
            
            Spacer(modifier = Modifier.width(dimens.sectionSpacing))
            
            // Title
            Text(
                text = title,
                fontSize = dimens.sectionHeaderSize,
                fontWeight = FontWeight.Bold,
                color = Foreground
            )
        }
        
        // Permanent subtle border
        Divider(
            color = Border,
            thickness = 0.5.dp
        )
    }
}

/**
 * Reusable header component untuk semua halaman legal
 * Menampilkan back button dan title (untuk dalam scrollable content)
 */
@Composable
fun LegalScreenHeader(
    title: String,
    subtitle: String = "",
    onBack: () -> Unit
) {
    val dimens = AppDimens.get()
    
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = dimens.sectionSpacing)
    ) {
        // Back button row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = dimens.sectionSpacing),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(dimens.iconContainerSize)
                    .clip(CircleShape)
                    .background(Muted)
                    .clickable { onBack() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.ArrowBack,
                    contentDescription = "Kembali",
                    tint = Foreground,
                    modifier = Modifier.size(dimens.iconSize)
                )
            }
        }
        
        // Title
        Text(
            text = title,
            fontSize = dimens.titleSize,
            fontWeight = FontWeight.ExtraBold,
            color = Foreground
        )
        
        // Subtitle (optional)
        if (subtitle.isNotEmpty()) {
            Text(
                text = subtitle,
                fontSize = dimens.subtitleSize,
                fontWeight = FontWeight.Medium,
                color = MutedForeground,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

/**
 * Section header untuk konten legal
 */
@Composable
fun LegalSectionHeader(title: String) {
    val dimens = AppDimens.get()
    Text(
        text = title,
        fontSize = dimens.sectionHeaderSize,
        fontWeight = FontWeight.Bold,
        color = Foreground,
        modifier = Modifier.padding(top = dimens.sectionSpacing, bottom = dimens.itemSpacingSmall)
    )
}

/**
 * Paragraph text untuk konten legal
 */
@Composable
fun LegalParagraph(text: String) {
    val dimens = AppDimens.get()
    Text(
        text = text,
        fontSize = dimens.subtitleSize,
        color = MutedForeground,
        lineHeight = dimens.subtitleLineHeight,
        modifier = Modifier.padding(bottom = dimens.itemSpacing)
    )
}

/**
 * Bullet point list item
 */
@Composable
fun LegalBulletPoint(text: String) {
    val dimens = AppDimens.get()
    Row(
        modifier = Modifier.padding(start = dimens.itemSpacingSmall, bottom = dimens.itemSpacingSmall)
    ) {
        Text(
            text = "•",
            fontSize = dimens.subtitleSize,
            color = MutedForeground,
            modifier = Modifier.padding(end = dimens.itemSpacingSmall)
        )
        Text(
            text = text,
            fontSize = dimens.subtitleSize,
            color = MutedForeground,
            lineHeight = dimens.subtitleLineHeight,
            modifier = Modifier.weight(1f)
        )
    }
}
