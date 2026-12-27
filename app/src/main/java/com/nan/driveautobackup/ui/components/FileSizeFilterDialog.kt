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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor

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
        FileSizePreset(AppStrings.smallFilesOnly, 0L, 10 * 1000 * 1000L),
        FileSizePreset(AppStrings.photosAndDocs, 0L, 25 * 1000 * 1000L),
        FileSizePreset(AppStrings.noLargeVideos, 0L, 100 * 1000 * 1000L)
    )
    
    // Determine if current value is a preset
    val initialPresetIndex = remember(currentMinSize, currentMaxSize) {
        presets.indexOfFirst { it.minBytes == currentMinSize && it.maxBytes == currentMaxSize }
    }
    
    // Local state for the dialog
    var isCustomMode by remember { mutableStateOf(initialPresetIndex == -1) }
    var selectedPresetIndex by remember { androidx.compose.runtime.mutableIntStateOf(initialPresetIndex) }
    
    // Local state for custom values
    var customMinMB by remember { 
        mutableStateOf(if (currentMinSize > 0) (currentMinSize / (1000 * 1000)).toString() else "") 
    }
    var customMaxMB by remember { 
        mutableStateOf(if (currentMaxSize > 0) (currentMaxSize / (1000 * 1000)).toString() else "") 
    }
    var sizeError by remember { mutableStateOf<String?>(null) }
    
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
                            var isMinFocused by remember { mutableStateOf(false) }
                            BasicTextField(
                                value = customMinMB,
                                onValueChange = { 
                                    if (it.length <= 6 && it.all { char -> char.isDigit() }) {
                                        val value = it.toLongOrNull() ?: 0L
                                        customMinMB = if (value > 10000) "10000" else it
                                        sizeError = null // clear error on edit
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .onFocusChanged { isMinFocused = it.isFocused },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                textStyle = LocalTextStyle.current.copy(
                                    fontSize = dimens.bodySize,
                                    color = Foreground
                                ),
                                cursorBrush = SolidColor(Primary),
                                decorationBox = { innerTextField ->
                                    Box(
                                        modifier = Modifier
                                            .height(40.dp)
                                            .border(
                                                width = if (isMinFocused) 2.dp else 1.dp,
                                                color = if (isMinFocused) Primary else Border,
                                                shape = RoundedCornerShape(8.dp)
                                            )
                                            .background(Card, RoundedCornerShape(8.dp))
                                            .padding(horizontal = 10.dp),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        if (customMinMB.isEmpty()) {
                                            Text(
                                                text = "Min",
                                                fontSize = dimens.captionSize,
                                                color = MutedForeground
                                            )
                                        }
                                        innerTextField()
                                    }
                                }
                            )
                            
                            Text(
                                text = "-",
                                modifier = Modifier.padding(horizontal = 8.dp),
                                color = MutedForeground
                            )
                            
                            // Max Input
                            var isMaxFocused by remember { mutableStateOf(false) }
                            BasicTextField(
                                value = customMaxMB,
                                onValueChange = { 
                                    if (it.length <= 6 && it.all { char -> char.isDigit() }) {
                                        val value = it.toLongOrNull() ?: 0L
                                        customMaxMB = if (value > 10000) "10000" else it
                                        sizeError = null // clear error on edit
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .onFocusChanged { isMaxFocused = it.isFocused },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                textStyle = LocalTextStyle.current.copy(
                                    fontSize = dimens.bodySize,
                                    color = Foreground
                                ),
                                cursorBrush = SolidColor(Primary),
                                decorationBox = { innerTextField ->
                                    Box(
                                        modifier = Modifier
                                            .height(40.dp)
                                            .border(
                                                width = if (isMaxFocused) 2.dp else 1.dp,
                                                color = if (isMaxFocused) Primary else Border,
                                                shape = RoundedCornerShape(8.dp)
                                            )
                                            .background(Card, RoundedCornerShape(8.dp))
                                            .padding(horizontal = 10.dp),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        if (customMaxMB.isEmpty()) {
                                            Text(
                                                text = "Max",
                                                fontSize = dimens.captionSize,
                                                color = MutedForeground
                                            )
                                        }
                                        innerTextField()
                                    }
                                }
                            )
                            
                            Text(
                                text = "MB",
                                modifier = Modifier.padding(start = 8.dp),
                                fontSize = dimens.captionSize,
                                color = MutedForeground
                            )
                        }
                        
                        // Error message when Min >= Max
                        if (sizeError != null) {
                            Text(
                                text = sizeError!!,
                                fontSize = dimens.captionSize,
                                color = androidx.compose.ui.graphics.Color(0xFFE53935),
                                modifier = androidx.compose.ui.Modifier.padding(
                                    top = 4.dp
                                )
                            )
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(dimens.sectionSpacing))
                
                // Close button - applies selected values
                Button(
                    onClick = {
                        if (isCustomMode) {
                            val minBytes = (customMinMB.toLongOrNull() ?: 0L) * 1000 * 1000
                            val maxBytes = (customMaxMB.toLongOrNull() ?: 0L) * 1000 * 1000
                            // Validate: min must be less than max (if max is set)
                            if (maxBytes > 0 && minBytes >= maxBytes) {
                                sizeError = AppStrings.fileSizeMinMaxError
                                return@Button
                            }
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
