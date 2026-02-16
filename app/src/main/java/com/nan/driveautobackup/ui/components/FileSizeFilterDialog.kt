package com.nan.driveautobackup.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.nan.driveautobackup.ui.theme.*

// Preset options for file size filter
data class FileSizePreset(
    val label: String,
    val minBytes: Long,
    val maxBytes: Long // 0 means unlimited
)

@Composable
fun FileSizeFilterDialog(
    currentMinSize: Long,
    currentMaxSize: Long,
    onSizeSelected: (min: Long, max: Long) -> Unit,
    onDismiss: () -> Unit
) {
    val dimens = AppDimens.get()
    
    val presets = listOf(
        FileSizePreset(AppStrings.allSizes, 0L, 0L),
        FileSizePreset(AppStrings.small + " (< 10 MB)", 0L, 10 * 1024 * 1024L),
        FileSizePreset(AppStrings.medium + " (10 MB - 100 MB)", 10 * 1024 * 1024L, 100 * 1024 * 1024L),
        FileSizePreset(AppStrings.large + " (> 100 MB)", 100 * 1024 * 1024L, 0L)
    )
    
    // Determine if current value is a preset
    val initialPresetIndex = remember(currentMinSize, currentMaxSize) {
        presets.indexOfFirst { it.minBytes == currentMinSize && it.maxBytes == currentMaxSize }
    }
    
    // Local state for the dialog
    var isCustomMode by remember { mutableStateOf(initialPresetIndex == -1) }
    var selectedPresetIndex by remember { mutableStateOf(initialPresetIndex) }
    
    // Local state for custom values
    var customMinMB by remember { 
        mutableStateOf(if (currentMinSize > 0) (currentMinSize / (1024 * 1024)).toString() else "") 
    }
    var customMaxMB by remember { 
        mutableStateOf(if (currentMaxSize > 0) (currentMaxSize / (1024 * 1024)).toString() else "") 
    }
    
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
                    text = AppStrings.fileSizeFilterTitle,
                    fontSize = dimens.dialogTitleSize,
                    fontWeight = FontWeight.Bold,
                    color = Foreground
                )
                Text(
                    text = AppStrings.fileSizeFilterDesc,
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
                    // Preset options
                    presets.forEachIndexed { index, preset ->
                        val isSelected = !isCustomMode && selectedPresetIndex == index
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { 
                                    isCustomMode = false
                                    selectedPresetIndex = index
                                }
                                .padding(vertical = dimens.itemSpacingSmall),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Radio button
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
                                text = preset.label,
                                fontSize = dimens.bodySize,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (isSelected) Foreground else MutedForeground
                            )
                        }
                        
                        Divider(color = Border, modifier = Modifier.padding(start = dimens.iconContainerSize))
                    }
                    
                    // Custom option
                    Spacer(modifier = Modifier.height(dimens.itemSpacingSmall))
                    
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { isCustomMode = true }
                            .padding(vertical = dimens.itemSpacingSmall),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Radio button for Custom
                        Box(
                            modifier = Modifier
                                .size(dimens.iconSize)
                                .clip(CircleShape)
                                .background(if (isCustomMode) Primary else Muted),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isCustomMode) {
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
                            text = AppStrings.custom,
                            fontSize = dimens.bodySize,
                            fontWeight = if (isCustomMode) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (isCustomMode) Foreground else MutedForeground
                        )
                    }
                    
                    // Custom inputs (only visible/enabled when custom is selected)
                    if (isCustomMode) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = dimens.iconContainerSize, top = 0.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Min Input
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .border(1.dp, Border, RoundedCornerShape(8.dp))
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Card),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                TextField(
                                    value = customMinMB,
                                    onValueChange = { if (it.all { char -> char.isDigit() }) customMinMB = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = TextFieldDefaults.colors(
                                        focusedContainerColor = androidx.compose.ui.graphics.Color.Transparent,
                                        unfocusedContainerColor = androidx.compose.ui.graphics.Color.Transparent,
                                        focusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                                        unfocusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent
                                    ),
                                    placeholder = { 
                                        Text("Min", fontSize = dimens.captionSize, color = MutedForeground) 
                                    },
                                    singleLine = true,
                                    textStyle = LocalTextStyle.current.copy(
                                        fontSize = dimens.bodySize,
                                        color = Foreground
                                    ),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                                )
                            }
                            
                            Text(
                                text = "-",
                                modifier = Modifier.padding(horizontal = 8.dp),
                                color = MutedForeground
                            )
                            
                            // Max Input
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .border(1.dp, Border, RoundedCornerShape(8.dp))
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Card),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                TextField(
                                    value = customMaxMB,
                                    onValueChange = { if (it.all { char -> char.isDigit() }) customMaxMB = it },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = TextFieldDefaults.colors(
                                        focusedContainerColor = androidx.compose.ui.graphics.Color.Transparent,
                                        unfocusedContainerColor = androidx.compose.ui.graphics.Color.Transparent,
                                        focusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                                        unfocusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent
                                    ),
                                    placeholder = { 
                                        Text("Max", fontSize = dimens.captionSize, color = MutedForeground) 
                                    },
                                    singleLine = true,
                                    textStyle = LocalTextStyle.current.copy(
                                        fontSize = dimens.bodySize,
                                        color = Foreground
                                    ),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                                )
                            }
                            
                            Text(
                                text = "MB",
                                modifier = Modifier.padding(start = 8.dp),
                                fontSize = dimens.captionSize,
                                color = MutedForeground
                            )
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(dimens.sectionSpacing))
                
                // Close button - applies selected values
                Button(
                    onClick = {
                        if (isCustomMode) {
                            val minBytes = (customMinMB.toLongOrNull() ?: 0L) * 1024 * 1024
                            val maxBytes = (customMaxMB.toLongOrNull() ?: 0L) * 1024 * 1024
                            onSizeSelected(minBytes, maxBytes)
                        } else if (selectedPresetIndex != -1) {
                            val preset = presets[selectedPresetIndex]
                            onSizeSelected(preset.minBytes, preset.maxBytes)
                        }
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
