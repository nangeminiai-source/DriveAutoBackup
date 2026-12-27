package com.nan.driveautobackup.ui.legal

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nan.driveautobackup.R
import com.nan.driveautobackup.ui.components.CustomSwitch
import com.nan.driveautobackup.ui.theme.*

/**
 * Halaman Pengaturan Notifikasi - Full Screen
 * Mengatur jenis-jenis notifikasi yang diterima
 */
@Composable
fun NotificationSettingsScreen(
    isNotificationsEnabled: Boolean,
    onNotificationsEnabledChange: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    val dimens = AppDimens.get()
    
    val listState = rememberLazyListState()
    val context = androidx.compose.ui.platform.LocalContext.current
    val owner = androidx.compose.ui.platform.LocalLifecycleOwner.current
    var permitted by remember { mutableStateOf(androidx.core.app.NotificationManagerCompat.from(context).areNotificationsEnabled()) }
    DisposableEffect(owner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME)
                permitted = androidx.core.app.NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .navigationBarsPadding()
    ) {
        // Sticky header - always visible
        StickyLegalHeader(
            title = AppStrings.notificationSettingsTitle,
            onBack = onBack,
            backgroundColor = Card
        )
        
        // Scrollable content
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = dimens.screenPaddingHorizontal,
                end = dimens.screenPaddingHorizontal,
                top = 24.dp,
                bottom = dimens.screenPaddingBottom
            )
        ) {
            // Main Toggle Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = dimens.sectionSpacing),
                    colors = CardDefaults.cardColors(containerColor = Card),
                    shape = RoundedCornerShape(8.dp),
                    border = androidx.compose.foundation.BorderStroke(0.5.dp, Border),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNotificationsEnabledChange(!isNotificationsEnabled) }
                            .padding(dimens.cardPadding),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(dimens.buttonHeight)
                                .clip(CircleShape)
                                .background(if (isNotificationsEnabled) SuccessLight else Muted),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_bell),
                                contentDescription = null,
                                tint = if (isNotificationsEnabled) Success else MutedForeground,
                                modifier = Modifier.size(dimens.iconSize)
                            )
                        }
                        
                        Spacer(modifier = Modifier.width(dimens.sectionSpacing))
                        
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = AppStrings.notifications,
                                fontSize = dimens.sectionHeaderSize,
                                fontWeight = FontWeight.SemiBold,
                                color = Foreground
                            )
                            Text(
                                text = if (isNotificationsEnabled && permitted) AppStrings.notificationActive else AppStrings.notificationInactive,
                                fontSize = dimens.bodySize,
                                color = if (isNotificationsEnabled && permitted) Success else MutedForeground
                            )
                        }
                        
                        CustomSwitch(
                            checked = isNotificationsEnabled,
                            onCheckedChange = onNotificationsEnabledChange
                        )
                    }
                }
            }
            
            if (!permitted) item {
                TextButton(onClick = {
                    val intent = android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        android.net.Uri.fromParts("package", context.packageName, null))
                    runCatching { context.startActivity(intent) }
                }) {
                    Text(if (AppStrings.language == "en") "Allow notifications in Android settings"
                        else "Izinkan notifikasi di pengaturan Android")
                }
            }

            // Notification Types Info Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = dimens.sectionSpacing),
                    colors = CardDefaults.cardColors(containerColor = Card),
                    shape = RoundedCornerShape(8.dp),
                    border = androidx.compose.foundation.BorderStroke(0.5.dp, Border),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(modifier = Modifier.padding(dimens.cardPadding)) {
                        Text(
                            text = AppStrings.notificationTypes,
                            fontSize = dimens.sectionHeaderSize,
                            fontWeight = FontWeight.Bold,
                            color = Foreground,
                            modifier = Modifier.padding(bottom = dimens.sectionSpacing)
                        )
                        
                        NotificationTypeItem(
                            iconRes = R.drawable.ic_cloud_upload,
                            iconBg = GreenLight,
                            iconTint = GreenDark,
                            title = AppStrings.backupSuccessNotif,
                            description = AppStrings.backupSuccessNotifDesc,
                            dimens = dimens
                        )
                        
                        Divider(color = Border, modifier = Modifier.padding(vertical = dimens.itemSpacing))
                        
                        NotificationTypeItem(
                            iconRes = R.drawable.ic_warning,
                            iconBg = RedLight,
                            iconTint = RedDark,
                            title = AppStrings.errorNotif,
                            description = AppStrings.errorNotifDesc,
                            dimens = dimens
                        )
                        
                        Divider(color = Border, modifier = Modifier.padding(vertical = dimens.itemSpacing))
                        
                        NotificationTypeItem(
                            iconRes = R.drawable.ic_loading,
                            iconBg = BlueLight,
                            iconTint = BlueDark,
                            title = AppStrings.progressNotif,
                            description = AppStrings.progressNotifDesc,
                            dimens = dimens
                        )
                        
                        Divider(color = Border, modifier = Modifier.padding(vertical = dimens.itemSpacing))
                        
                        NotificationTypeItem(
                            iconRes = R.drawable.ic_trash,
                            iconBg = YellowLight,
                            iconTint = YellowDark,
                            title = AppStrings.autoDeleteNotif,
                            description = AppStrings.autoDeleteNotifDesc,
                            dimens = dimens
                        )
                    }
                }
            }
            
            // Info Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = SuccessLight),
                    shape = RoundedCornerShape(8.dp),
                    border = androidx.compose.foundation.BorderStroke(0.5.dp, Border)
                ) {
                    Row(
                        modifier = Modifier.padding(dimens.cardPadding),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_info),
                            contentDescription = null,
                            tint = Success,
                            modifier = Modifier.size(dimens.iconSize)
                        )
                        Spacer(modifier = Modifier.width(dimens.iconTextSpacing))
                        Text(
                            text = AppStrings.notificationInfo,
                            fontSize = dimens.subtitleSize,
                            color = Foreground,
                            lineHeight = dimens.lineHeightBody
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationTypeItem(
    iconRes: Int,
    iconBg: Color,
    iconTint: Color,
    title: String,
    description: String,
    dimens: Dimensions = AppDimens.get()
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(dimens.iconContainerSize)
                .clip(RoundedCornerShape(12.dp))
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(dimens.iconSize)
            )
        }
        Spacer(modifier = Modifier.width(dimens.iconTextSpacing))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = dimens.bodySize,
                fontWeight = FontWeight.Medium,
                color = Foreground
            )
            Text(
                text = description,
                fontSize = dimens.subtitleSize,
                color = MutedForeground
            )
        }
    }
}
