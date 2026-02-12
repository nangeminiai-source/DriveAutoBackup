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

data class DeleteOption(
    val label: String,
    val millis: Long
)

@Composable
fun AutoDeleteDialog(
    currentAge: Long,
    onAgeSelected: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val dimens = AppDimens.get()
    
    val options = listOf(
        DeleteOption(AppStrings.never, 0L),
        DeleteOption(AppStrings.deleteImmediately, 1L),
        DeleteOption(AppStrings.after1Day, 1 * 24 * 60 * 60 * 1000L),
        DeleteOption(AppStrings.after7Days, 7 * 24 * 60 * 60 * 1000L),
        DeleteOption(AppStrings.after30Days, 30 * 24 * 60 * 60 * 1000L)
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
                    text = "Auto Delete",
                    fontSize = dimens.dialogTitleSize,
                    fontWeight = FontWeight.Bold,
                    color = Foreground
                )
                Text(
                    text = AppStrings.autoDeleteDialogDesc,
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
                        val isSelected = currentAge == option.millis
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onAgeSelected(option.millis) }
                                .padding(vertical = dimens.itemSpacingSmall),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Radio button style
                            Box(
                                modifier = Modifier
                                    .size(dimens.iconSize)
                                    .clip(CircleShape)
                                    .background(if (isSelected) Primary else Muted),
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
                            
                            Text(
                                text = option.label,
                                fontSize = dimens.bodySize,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (isSelected) Foreground else MutedForeground
                            )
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
