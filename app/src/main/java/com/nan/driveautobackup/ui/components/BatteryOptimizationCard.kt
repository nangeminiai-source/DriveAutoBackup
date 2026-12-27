package com.nan.driveautobackup.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nan.driveautobackup.R

// Pre-computed colors for battery warning card
private val WarningBackground = Color(0xFFFFF3E0) // Light orange/cream
private val WarningIconBg = Color(0xFFFFE0B2)
private val WarningIconTint = Color(0xFFE65100) // Deep orange
private val WarningTextPrimary = Color(0xFF3D3200)
private val WarningTextSecondary = Color(0xFF6B5A00)

private val CardShape = RoundedCornerShape(8.dp)
private val IconShape = RoundedCornerShape(12.dp)

/**
 * Warning card that shows when battery optimization is active.
 * This card persists until user actually disables battery optimization.
 * Styled as a simple tappable row with arrow.
 */
@Composable
fun BatteryOptimizationCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp)
            .clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = WarningBackground),
        shape = CardShape,
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Warning icon
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(IconShape)
                    .background(WarningIconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_warning),
                    contentDescription = null,
                    tint = WarningIconTint,
                    modifier = Modifier.size(22.dp)
                )
            }
            
            Spacer(modifier = Modifier.width(12.dp))
            
            // Text content
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (com.nan.driveautobackup.ui.theme.AppStrings.language == "en") "Battery settings" else "Pengaturan baterai",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = WarningTextPrimary
                )
                Text(
                    text = if (com.nan.driveautobackup.ui.theme.AppStrings.language == "en") "Check background restrictions" else "Periksa pembatasan aktivitas latar belakang",
                    fontSize = 12.sp,
                    color = WarningTextSecondary
                )
            }
            
            // Arrow indicator
            Icon(
                imageVector = Icons.Default.KeyboardArrowRight,
                contentDescription = null,
                tint = WarningTextSecondary,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}
