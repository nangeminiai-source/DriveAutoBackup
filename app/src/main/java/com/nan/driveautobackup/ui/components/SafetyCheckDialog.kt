package com.nan.driveautobackup.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.nan.driveautobackup.ui.theme.*

data class SafetyCheckOption(
    val label: String,
    val description: String,
    val enabled: Boolean
)

@Composable
fun SafetyCheckDialog(
    isEnabled: Boolean,
    onEnabledChange: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val dimens = AppDimens.get()
    
    val options = listOf(
        SafetyCheckOption(
            label = AppStrings.safetyCheckInactive,
            description = AppStrings.safetyCheckInactiveDesc,
            enabled = false
        ),
        SafetyCheckOption(
            label = AppStrings.safetyCheckActive,
            description = AppStrings.safetyCheckActiveDesc,
            enabled = true
        )
    )
    
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(dimens.dialogPadding),
            shape = RoundedCornerShape(8.dp),
            colors = CardDefaults.cardColors(containerColor = Card),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier.padding(dimens.dialogPaddingInner)
            ) {
                // Header
                Text(
                    text = "Safety Check",
                    fontSize = dimens.dialogTitleSize,
                    fontWeight = FontWeight.Bold,
                    color = Foreground
                )
                Text(
                    text = AppStrings.safetyCheckDialogDesc,
                    fontSize = dimens.subtitleSize,
                    lineHeight = dimens.subtitleLineHeight,
                    color = MutedForeground,
                    modifier = Modifier.padding(top = 4.dp, bottom = dimens.itemSpacing)
                )
                
                // Scrollable options
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                ) {
                    options.forEach { option ->
                        val isSelected = isEnabled == option.enabled
                        // Use red color for "Tidak Aktif" option
                        val radioColor = if (option.enabled) Primary else RedDark
                        
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onEnabledChange(option.enabled) }
                                .padding(vertical = dimens.itemSpacingSmall),
                            verticalAlignment = Alignment.Top
                        ) {
                            // Radio button style
                            Box(
                                modifier = Modifier
                                    .size(dimens.iconSize)
                                    .clip(CircleShape)
                                    .background(if (isSelected) radioColor else Muted),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isSelected) {
                                    Box(
                                        modifier = Modifier
                                            .size(dimens.iconSizeSmall / 2)
                                            .clip(CircleShape)
                                            .background(Card)
                                    )
                                }
                            }
                            
                            Spacer(modifier = Modifier.width(dimens.iconTextSpacing))
                            
                            Column {
                                Text(
                                    text = option.label,
                                    fontSize = dimens.bodySize,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (isSelected) Foreground else MutedForeground
                                )
                                Text(
                                    text = option.description,
                                    fontSize = dimens.subtitleSize,
                                    lineHeight = dimens.subtitleLineHeight,
                                    color = MutedForeground,
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                            }
                        }
                        
                        // Divider except for last item
                        if (option != options.last()) {
                            Divider(color = Border, modifier = Modifier.padding(start = dimens.iconContainerSize))
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(dimens.sectionSpacing))
                
                // Close button
                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(dimens.buttonHeight),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Primary)
                ) {
                    Text(
                        text = AppStrings.done,
                        fontSize = dimens.buttonTextSize,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}
