package com.nan.driveautobackup.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.nan.driveautobackup.R
import com.nan.driveautobackup.ui.theme.*

@Composable
fun FileTypeFilterDialog(
    images: Boolean,
    videos: Boolean,
    documents: Boolean,
    audio: Boolean,
    others: Boolean,
    onImagesChange: (Boolean) -> Unit,
    onVideosChange: (Boolean) -> Unit,
    onDocumentsChange: (Boolean) -> Unit,
    onAudioChange: (Boolean) -> Unit,
    onOthersChange: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val dimens = AppDimens.get()
    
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
                    text = AppStrings.fileTypeFilterTitle,
                    fontSize = dimens.dialogTitleSize,
                    fontWeight = FontWeight.Bold,
                    color = Foreground
                )
                Text(
                    text = AppStrings.fileTypeFilterDialogDesc,
                    fontSize = dimens.subtitleSize,
                    lineHeight = dimens.subtitleLineHeight,
                    color = MutedForeground,
                    modifier = Modifier.padding(top = 4.dp, bottom = dimens.itemSpacing)
                )
                
                // Scrollable filter options
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                ) {
                    FilterOptionRow(
                        icon = R.drawable.ic_camera,
                        iconBg = BlueLight,
                        iconTint = BlueDark,
                        title = AppStrings.images,
                        subtitle = "jpg, png, gif, webp, heic",
                        checked = images,
                        onCheckedChange = onImagesChange,
                        dimens = dimens
                    )
                    
                    Divider(color = Border, modifier = Modifier.padding(vertical = dimens.itemSpacingSmall))
                    
                    FilterOptionRow(
                        icon = R.drawable.ic_video,
                        iconBg = RedLight,
                        iconTint = RedDark,
                        title = AppStrings.videos,
                        subtitle = "mp4, mov, avi, mkv, 3gp",
                        checked = videos,
                        onCheckedChange = onVideosChange,
                        dimens = dimens
                    )
                    
                    Divider(color = Border, modifier = Modifier.padding(vertical = dimens.itemSpacingSmall))
                    
                    FilterOptionRow(
                        icon = R.drawable.ic_document,
                        iconBg = GreenLight,
                        iconTint = GreenDark,
                        title = AppStrings.documents,
                        subtitle = "pdf, doc, xls, ppt, txt",
                        checked = documents,
                        onCheckedChange = onDocumentsChange,
                        dimens = dimens
                    )
                    
                    Divider(color = Border, modifier = Modifier.padding(vertical = dimens.itemSpacingSmall))
                    
                    FilterOptionRow(
                        icon = R.drawable.ic_loading,
                        iconBg = PurpleLight,
                        iconTint = PurpleDark,
                        title = AppStrings.audio,
                        subtitle = "mp3, m4a, wav, flac",
                        checked = audio,
                        onCheckedChange = onAudioChange,
                        dimens = dimens
                    )
                    
                    Divider(color = Border, modifier = Modifier.padding(vertical = dimens.itemSpacingSmall))
                    
                    FilterOptionRow(
                        icon = R.drawable.ic_folder,
                        iconBg = YellowLight,
                        iconTint = YellowDark,
                        title = AppStrings.othersFiles,
                        subtitle = AppStrings.othersFilesDesc,
                        checked = others,
                        onCheckedChange = onOthersChange,
                        dimens = dimens
                    )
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

@Composable
private fun FilterOptionRow(
    icon: Int,
    iconBg: androidx.compose.ui.graphics.Color,
    iconTint: androidx.compose.ui.graphics.Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    dimens: Dimensions = AppDimens.get()
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = dimens.itemSpacingSmall),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Icon - smaller for compact screens
        Box(
            modifier = Modifier
                .size(dimens.iconContainerSize)
                .clip(RoundedCornerShape(10.dp))
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = icon),
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(dimens.iconSize)
            )
        }
        
        Spacer(modifier = Modifier.width(dimens.iconTextSpacing))
        
        // Text
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = dimens.bodySize,
                fontWeight = FontWeight.Medium,
                color = Foreground
            )
            Text(
                text = subtitle,
                fontSize = dimens.captionSize,
                lineHeight = dimens.subtitleLineHeight,
                color = MutedForeground
            )
        }
        
        // Toggle
        CustomSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}
