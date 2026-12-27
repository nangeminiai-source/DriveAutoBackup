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

data class IntervalOption(
    val label: String,
    val minutes: Long
)

@Composable
fun BackupScheduleDialog(
    currentInterval: Long,
    onIntervalSelected: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val dimens = AppDimens.get()
    
    val options = listOf(
        IntervalOption(AppStrings.every15Minutes(), 15L),
        IntervalOption(AppStrings.every30Minutes(), 30L),
        IntervalOption(AppStrings.every1Hour(), 60L),
        IntervalOption(AppStrings.every3Hours(), 180L),
        IntervalOption(AppStrings.every6Hours(), 360L),
        IntervalOption(AppStrings.every12Hours(), 720L),
        IntervalOption(AppStrings.every24Hours(), 1440L)
    )
    
    // Local state — only saved when user presses "Selesai"
    var selectedInterval by remember { androidx.compose.runtime.mutableLongStateOf(currentInterval) }
    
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
                    text = AppStrings.backupScheduleTitle,
                    fontSize = dimens.dialogTitleSize,
                    fontWeight = FontWeight.Bold,
                    color = Foreground
                )
                Text(
                    text = AppStrings.backupScheduleDialogDesc,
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
                        val isSelected = selectedInterval == option.minutes
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { selectedInterval = option.minutes }
                                .padding(vertical = dimens.itemSpacingSmall),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Radio button style - smaller for compact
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
                
                // Save button — only saves when explicitly pressed
                Button(
                    onClick = {
                        onIntervalSelected(selectedInterval)
                        onDismiss()
                    },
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
