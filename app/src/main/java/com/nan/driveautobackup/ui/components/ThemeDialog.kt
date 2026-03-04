package com.nan.driveautobackup.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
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
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Card),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Text(
                    text = AppStrings.dialogThemeTitle,
                    fontSize = dimens.sectionHeaderSize,
                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                    color = Foreground
                )
                
                Spacer(modifier = Modifier.height(20.dp))
                
                val options = listOf(
                    "light" to AppStrings.themeLight,
                    "dark" to AppStrings.themeDark,
                    "system" to AppStrings.themeSystem
                )
                
                options.forEach { (value, label) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = currentTheme == value,
                                onClick = {
                                    onThemeSelected(value)
                                    onDismiss()
                                }
                            )
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = currentTheme == value,
                            onClick = {
                                onThemeSelected(value)
                                onDismiss()
                            },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = Primary,
                                unselectedColor = MutedForeground
                            )
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = label,
                            fontSize = dimens.bodySize,
                            color = Foreground
                        )
                    }
                }
            }
        }
    }
}
