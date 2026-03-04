package com.nan.driveautobackup.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.nan.driveautobackup.R
import com.nan.driveautobackup.ui.theme.*

@Composable
fun ThemeDialog(
    currentTheme: String,
    onThemeSelected: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val dimens = AppDimens.get()
    
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(dimens.dialogPadding),
            colors = CardDefaults.cardColors(containerColor = Card),
            shape = RoundedCornerShape(8.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier.padding(dimens.dialogPaddingInner)
            ) {
                // Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = dimens.itemSpacing)
                ) {
                    Box(
                        modifier = Modifier
                            .size(dimens.iconContainerSize)
                            .clip(RoundedCornerShape(10.dp))
                            .background(LocalAppColors.current.purpleLight),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_theme),
                            contentDescription = null,
                            tint = LocalAppColors.current.purpleDark,
                            modifier = Modifier.size(dimens.iconSize)
                        )
                    }
                    Spacer(modifier = Modifier.width(dimens.iconTextSpacing))
                    Text(
                        text = AppStrings.dialogThemeTitle,
                        fontSize = dimens.dialogTitleSize,
                        fontWeight = FontWeight.Bold,
                        color = Foreground
                    )
                }
                
                Divider(color = Border)
                
                Spacer(modifier = Modifier.height(dimens.itemSpacing))
                
                val options = listOf(
                    "light"   to Pair(R.drawable.ic_theme, AppStrings.themeLight),
                    "dark"    to Pair(R.drawable.ic_theme, AppStrings.themeDark),
                    "system"  to Pair(R.drawable.ic_settings, AppStrings.themeSystem)
                )
                
                options.forEachIndexed { index, (value, iconAndLabel) ->
                    ThemeOption(
                        iconRes = iconAndLabel.first,
                        label = iconAndLabel.second,
                        isSelected = currentTheme == value,
                        onClick = {
                            if (currentTheme != value) {
                                onThemeSelected(value)
                            } else {
                                onDismiss()
                            }
                        }
                    )
                    
                    if (index < options.lastIndex) {
                        Spacer(modifier = Modifier.height(dimens.itemSpacingSmall))
                    }
                }
                
                Spacer(modifier = Modifier.height(dimens.sectionSpacing))
            }
        }
    }
}

@Composable
private fun ThemeOption(
    iconRes: Int,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(if (isSelected) LocalAppColors.current.primaryLight else Color.Transparent)
            .clickable { onClick() }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Option Icon
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            tint = if (isSelected) Primary else MutedForeground,
            modifier = Modifier.size(24.dp)
        )
        
        Spacer(modifier = Modifier.width(12.dp))
        
        // Theme name
        Text(
            text = label,
            fontSize = 16.sp,
            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (isSelected) Primary else Foreground,
            modifier = Modifier.weight(1f)
        )
        
        // Checkmark if selected
        if (isSelected) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .background(Primary, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_check),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(12.dp)
                )
            }
        }
    }
}

