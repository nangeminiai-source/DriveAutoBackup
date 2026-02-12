package com.nan.driveautobackup.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.nan.driveautobackup.ui.theme.*

// Preset options for file size filter
data class FileSizePreset(
    val label: String,
    val minBytes: Long,
    val maxBytes: Long
)

@Composable
fun FileSizeFilterDialog(
    currentMinSize: Long,
    currentMaxSize: Long,
    onSizeSelected: (min: Long, max: Long) -> Unit,
    onDismiss: () -> Unit
) {
    val dimens = AppDimens.get()
    
    // Presets
    val presets = listOf(
        FileSizePreset(AppStrings.allSizes, 0L, 0L),
        FileSizePreset(AppStrings.smallFilesOnly, 0L, 10 * 1024 * 1024L),
        FileSizePreset(AppStrings.photosAndDocs, 0L, 25 * 1024 * 1024L),
        FileSizePreset(AppStrings.noLargeVideos, 0L, 100 * 1024 * 1024L)
    )
    
    // Determine which preset is currently selected
    val currentPresetIndex = remember(currentMinSize, currentMaxSize) {
        presets.indexOfFirst { it.minBytes == currentMinSize && it.maxBytes == currentMaxSize }
    }
    
    // State for custom mode
    var isCustomMode by remember { mutableStateOf(currentPresetIndex == -1) }
    var customMinMB by remember { mutableStateOf(if (currentMinSize > 0) (currentMinSize / 1024 / 1024).toString() else "") }
    var customMaxMB by remember { mutableStateOf(if (currentMaxSize > 0) (currentMaxSize / 1024 / 1024).toString() else "") }
    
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
                        val isSelected = !isCustomMode && currentPresetIndex == index
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { 
                                    isCustomMode = false
                                    onSizeSelected(preset.minBytes, preset.maxBytes)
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
                        
                        if (index < presets.lastIndex) {
                            Divider(color = Border, modifier = Modifier.padding(start = dimens.iconContainerSize))
                        }
                    }
                    
                    // Divider before Custom
                    Divider(color = Border, modifier = Modifier.padding(start = dimens.iconContainerSize))
                    
                    // Custom option
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { isCustomMode = true }
                            .padding(vertical = dimens.itemSpacingSmall),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Radio button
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
                    
                    // Custom input fields (only visible when custom mode)
                    if (isCustomMode) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = dimens.iconContainerSize + dimens.iconTextSpacing, top = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Min input
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "${AppStrings.minLabel}:",
                                    fontSize = dimens.captionSize,
                                    color = MutedForeground
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                
                                var minFocused by remember { mutableStateOf(false) }
                                BasicTextField(
                                    value = customMinMB,
                                    onValueChange = { customMinMB = it.filter { c -> c.isDigit() }.take(5) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .onFocusChanged { minFocused = it.isFocused },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    textStyle = LocalTextStyle.current.copy(
                                        fontSize = dimens.subtitleSize,
                                        color = Foreground
                                    ),
                                    cursorBrush = SolidColor(Primary),
                                    decorationBox = { innerTextField ->
                                        Box(
                                            modifier = Modifier
                                                .border(
                                                    width = if (minFocused) 2.dp else 1.dp,
                                                    color = if (minFocused) Primary else Border,
                                                    shape = RoundedCornerShape(6.dp)
                                                )
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            contentAlignment = Alignment.CenterStart
                                        ) {
                                            if (customMinMB.isEmpty()) {
                                                Text(
                                                    text = "0",
                                                    fontSize = dimens.subtitleSize,
                                                    color = MutedForeground
                                                )
                                            }
                                            innerTextField()
                                        }
                                    }
                                )
                            }
                            
                            // Max input
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "${AppStrings.maxLabel}:",
                                    fontSize = dimens.captionSize,
                                    color = MutedForeground
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                
                                var maxFocused by remember { mutableStateOf(false) }
                                BasicTextField(
                                    value = customMaxMB,
                                    onValueChange = { customMaxMB = it.filter { c -> c.isDigit() }.take(5) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .onFocusChanged { maxFocused = it.isFocused },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    textStyle = LocalTextStyle.current.copy(
                                        fontSize = dimens.subtitleSize,
                                        color = Foreground
                                    ),
                                    cursorBrush = SolidColor(Primary),
                                    decorationBox = { innerTextField ->
                                        Box(
                                            modifier = Modifier
                                                .border(
                                                    width = if (maxFocused) 2.dp else 1.dp,
                                                    color = if (maxFocused) Primary else Border,
                                                    shape = RoundedCornerShape(6.dp)
                                                )
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            contentAlignment = Alignment.CenterStart
                                        ) {
                                            if (customMaxMB.isEmpty()) {
                                                Text(
                                                    text = "0",
                                                    fontSize = dimens.subtitleSize,
                                                    color = MutedForeground
                                                )
                                            }
                                            innerTextField()
                                        }
                                    }
                                )
                            }
                            
                            Text(
                                text = "MB",
                                fontSize = dimens.captionSize,
                                color = MutedForeground
                            )
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(dimens.sectionSpacing))
                
                // Close button - also applies custom values if in custom mode
                Button(
                    onClick = {
                        if (isCustomMode) {
                            val minBytes = (customMinMB.toLongOrNull() ?: 0L) * 1024 * 1024
                            val maxBytes = (customMaxMB.toLongOrNull() ?: 0L) * 1024 * 1024
                            onSizeSelected(minBytes, maxBytes)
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
