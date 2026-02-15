package com.nan.driveautobackup.ui.settings

import android.app.Activity
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.nan.driveautobackup.MainActivity
import com.nan.driveautobackup.R
import com.nan.driveautobackup.ui.theme.*

/**
 * Language selection dialog
 * Allows user to select between Indonesia and English
 * When language changes, app restarts to apply new language
 */
@Composable
fun LanguageDialog(
    currentLanguage: String,
    onLanguageSelected: suspend (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    
    Dialog(onDismissRequest = onDismiss) {
        val dimens = AppDimens.get()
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
                            .background(BlueLight),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_globe),
                            contentDescription = null,
                            tint = BlueDark,
                            modifier = Modifier.size(dimens.iconSize)
                        )
                    }
                    Spacer(modifier = Modifier.width(dimens.iconTextSpacing))
                    Text(
                        text = AppStrings.selectLanguageTitle,
                        fontSize = dimens.dialogTitleSize,
                        fontWeight = FontWeight.Bold,
                        color = Foreground
                    )
                }
                
                Divider(color = Border)
                
                Spacer(modifier = Modifier.height(dimens.itemSpacing))
                
                // Indonesia Option
                LanguageOption(
                    flag = "🇮🇩",
                    language = "Indonesia",
                    langCode = "id",
                    isSelected = currentLanguage == "id",
                    onClick = {
                        if (currentLanguage != "id") {
                            scope.launch {
                                onLanguageSelected("id")
                                AppStrings.language = "id"
                                restartApp(context)
                            }
                        } else {
                            onDismiss()
                        }
                    }
                )
                
                Spacer(modifier = Modifier.height(dimens.itemSpacingSmall))
                
                // English Option
                LanguageOption(
                    flag = "🇬🇧",
                    language = "English",
                    langCode = "en",
                    isSelected = currentLanguage == "en",
                    onClick = {
                        if (currentLanguage != "en") {
                            scope.launch {
                                onLanguageSelected("en")
                                AppStrings.language = "en"
                                restartApp(context)
                            }
                        } else {
                            onDismiss()
                        }
                    }
                )
                
                Spacer(modifier = Modifier.height(dimens.sectionSpacing))
                
                // Info text
                Text(
                    text = AppStrings.languageRestartInfo,
                    fontSize = dimens.captionSize,
                    color = MutedForeground,
                    lineHeight = dimens.subtitleLineHeight
                )
            }
        }
    }
}

@Composable
private fun LanguageOption(
    flag: String,
    language: String,
    langCode: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(if (isSelected) PrimaryLight else Color.Transparent)
            .clickable { onClick() }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Flag emoji
        Text(
            text = flag,
            fontSize = 24.sp
        )
        
        Spacer(modifier = Modifier.width(12.dp))
        
        // Language name
        Text(
            text = language,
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

/**
 * Restart the app to apply language changes
 */
private fun restartApp(context: android.content.Context) {
    val intent = Intent(context, MainActivity::class.java)
    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
    context.startActivity(intent)
    
    // Finish current activity
    if (context is Activity) {
        context.finish()
    }
}
