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

data class DeleteOption(
    val label: String,
    val millis: Long
)

private const val ONE_DAY_MS = 24 * 60 * 60 * 1000L
private const val MIN_CUSTOM_DAYS = 1
private const val MAX_CUSTOM_DAYS = 365

@Composable
fun AutoDeleteDialog(
    currentAge: Long,
    currentApplyPrevious: Boolean = false,
    onAgeSelected: (Long, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val dimens = AppDimens.get()
    
    val presets = listOf(
        DeleteOption(AppStrings.never, 0L),
        DeleteOption(AppStrings.after1Day, 1 * ONE_DAY_MS),
        DeleteOption(AppStrings.after7Days, 7 * ONE_DAY_MS),
        DeleteOption(AppStrings.after30Days, 30 * ONE_DAY_MS)
    )
    
    // Determine if current value is a preset or custom
    val currentPresetIndex = remember(currentAge) {
        presets.indexOfFirst { it.millis == currentAge }
    }
    
    var isCustomMode by remember { mutableStateOf(currentPresetIndex == -1 && currentAge > 0L) }
    var customDays by remember { 
        mutableStateOf(
            if (currentPresetIndex == -1 && currentAge > 0L) {
                (currentAge / ONE_DAY_MS).toString()
            } else ""
        ) 
    }
    
    // Track selected age locally
    var selectedAge by remember { androidx.compose.runtime.mutableLongStateOf(currentAge) }
    
    // Checkbox: apply to previously uploaded files
    // Initialize directly from the saved boolean state
    var applyToPrevious by remember { mutableStateOf(currentApplyPrevious) }
    
    // Confirmation dialog state for "apply to previous" checkbox
    var showApplyPreviousConfirm by remember { mutableStateOf(false) }
    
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
                    // Preset options
                    presets.forEachIndexed { index, option ->
                        val isSelected = !isCustomMode && selectedAge == option.millis
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { 
                                    isCustomMode = false
                                    selectedAge = option.millis
                                }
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
                        
                        if (index < presets.lastIndex) {
                            Divider(color = Border, modifier = Modifier.padding(start = dimens.iconContainerSize))
                        }
                    }
                    
                    Divider(color = Border, modifier = Modifier.padding(start = dimens.iconContainerSize))
                    
                    // Custom option
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { isCustomMode = true }
                            .padding(top = dimens.itemSpacingSmall, bottom = if (isCustomMode) 0.dp else dimens.itemSpacingSmall),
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
                    
                    // Custom input field (only visible when custom mode)
                    if (isCustomMode) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = dimens.itemSpacingSmall),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.End
                        ) {
                            var isFocused by remember { mutableStateOf(false) }
                            BasicTextField(
                                value = customDays,
                                onValueChange = { newValue ->
                                    // Only allow digits, max 3 chars
                                    val filtered = newValue.filter { c -> c.isDigit() }.take(3)
                                    // Clamp to max 365 directly
                                    val finalValue = if (filtered.isNotEmpty()) {
                                        val asInt = filtered.toIntOrNull() ?: 1
                                        if (asInt > 365) "365" else filtered
                                    } else {
                                        filtered
                                    }
                                    customDays = finalValue
                                },
                                modifier = Modifier
                                    .width(80.dp)
                                    .onFocusChanged { isFocused = it.isFocused },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                textStyle = LocalTextStyle.current.copy(
                                    fontSize = dimens.subtitleSize,
                                    color = Foreground,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                ),
                                cursorBrush = SolidColor(Primary),
                                decorationBox = { innerTextField ->
                                    Box(
                                        modifier = Modifier
                                            .border(
                                                width = if (isFocused) 2.dp else 1.dp,
                                                color = if (isFocused) Primary else Border,
                                                shape = RoundedCornerShape(6.dp)
                                            )
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (customDays.isEmpty()) {
                                            Text(
                                                text = "1",
                                                fontSize = dimens.subtitleSize,
                                                color = MutedForeground
                                            )
                                        }
                                        innerTextField()
                                    }
                                }
                            )
                            
                            Spacer(modifier = Modifier.width(8.dp))
                            
                            Text(
                                text = AppStrings.daysUnit,
                                fontSize = dimens.bodySize,
                                color = MutedForeground
                            )
                        }
                    }
                    
                    // ============ APPLY TO PREVIOUS FILES CHECKBOX ============
                    // Only show when a non-"Never" option is selected
                    val isAutoDeleteActive = if (isCustomMode) true else selectedAge > 0L
                    if (isAutoDeleteActive) {
                        Spacer(modifier = Modifier.height(16.dp))
                        
                        // Info text
                        Text(
                            text = AppStrings.autoDeleteNewOnlyInfo,
                            fontSize = dimens.captionSize,
                            lineHeight = dimens.subtitleLineHeight,
                            color = MutedForeground,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                        
                        // Checkbox row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (!applyToPrevious) {
                                        // Turning ON → show confirmation dialog first
                                        showApplyPreviousConfirm = true
                                    } else {
                                        // Turning OFF → no confirmation needed
                                        applyToPrevious = false
                                    }
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = applyToPrevious,
                                onCheckedChange = {
                                    if (it) {
                                        showApplyPreviousConfirm = true
                                    } else {
                                        applyToPrevious = false
                                    }
                                },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = Destructive,
                                    uncheckedColor = MutedForeground
                                ),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = AppStrings.autoDeleteApplyPrevious,
                                fontSize = dimens.captionSize,
                                lineHeight = dimens.subtitleLineHeight,
                                color = if (applyToPrevious) Destructive else MutedForeground,
                                fontWeight = if (applyToPrevious) FontWeight.SemiBold else FontWeight.Normal
                            )
                        }
                        
                        // Warning text when checked
                        if (applyToPrevious) {
                            Text(
                                text = "⚠️ ${AppStrings.autoDeleteApplyPreviousWarning}",
                                fontSize = dimens.captionSize,
                                lineHeight = dimens.subtitleLineHeight,
                                color = Destructive,
                                modifier = Modifier.padding(start = 28.dp, top = 4.dp)
                            )
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(dimens.sectionSpacing))
                
                // Done button - applies selection
                Button(
                    onClick = {
                        if (isCustomMode && (customDays.toIntOrNull() ?: 0) !in 1..365) return@Button
                        val finalAge = if (isCustomMode) {
                            val days = customDays.toIntOrNull() ?: MIN_CUSTOM_DAYS
                            val clampedDays = days.coerceIn(MIN_CUSTOM_DAYS, MAX_CUSTOM_DAYS)
                            clampedDays.toLong() * ONE_DAY_MS
                        } else {
                            selectedAge
                        }
                        onAgeSelected(finalAge, applyToPrevious)
                        onDismiss()
                    },
                    enabled = !isCustomMode || (customDays.toIntOrNull() ?: 0) in 1..365,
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
    
    // ============ CONFIRMATION DIALOG FOR "APPLY TO PREVIOUS" ============
    if (showApplyPreviousConfirm) {
        Dialog(onDismissRequest = { showApplyPreviousConfirm = false }) {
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
                    Text(
                        text = "⚠️ ${AppStrings.autoDeleteApplyPreviousConfirmTitle}",
                        fontSize = dimens.dialogTitleSize,
                        fontWeight = FontWeight.Bold,
                        color = Foreground
                    )
                    Text(
                        text = AppStrings.autoDeleteApplyPreviousConfirmMessage,
                        fontSize = dimens.subtitleSize,
                        lineHeight = dimens.subtitleLineHeight,
                        color = MutedForeground,
                        modifier = Modifier.padding(top = 4.dp, bottom = dimens.sectionSpacing)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(dimens.itemSpacing)
                    ) {
                        OutlinedButton(
                            onClick = { showApplyPreviousConfirm = false },
                            modifier = Modifier.weight(1f).height(dimens.buttonHeight),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MutedForeground)
                        ) {
                            Text(AppStrings.cancel, fontSize = dimens.buttonTextSize)
                        }
                        Button(
                            onClick = {
                                applyToPrevious = true
                                showApplyPreviousConfirm = false
                            },
                            modifier = Modifier.weight(1f).height(dimens.buttonHeight),
                            colors = ButtonDefaults.buttonColors(containerColor = Destructive),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(AppStrings.autoDeleteApplyPreviousConfirmButton, color = androidx.compose.ui.graphics.Color.White, fontSize = dimens.buttonTextSize)
                        }
                    }
                }
            }
        }
    }
}
