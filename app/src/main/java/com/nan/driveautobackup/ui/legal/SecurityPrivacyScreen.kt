package com.nan.driveautobackup.ui.legal

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nan.driveautobackup.R
import com.nan.driveautobackup.ui.theme.*
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember

/**
 * Halaman Keamanan & Privasi - Full Screen
 * Menjelaskan bagaimana aplikasi menjaga keamanan dan privasi pengguna
 */
@Composable
fun SecurityPrivacyScreen(
    onBack: () -> Unit,
    onNavigateToPrivacyPolicy: () -> Unit,
    lazyListState: LazyListState = LazyListState()
) {
    val dimens = AppDimens.get()
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .navigationBarsPadding()
    ) {
        // Sticky header - always visible
        StickyLegalHeader(
            title = AppStrings.securityPrivacyTitle,
            onBack = onBack,
            backgroundColor = Card
        )
        
        // Scrollable content
        LazyColumn(
            state = lazyListState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = dimens.screenPaddingHorizontal,
                end = dimens.screenPaddingHorizontal,
                top = 24.dp,
                bottom = dimens.screenPaddingBottom
            )
        ) {
            // Highlight card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = dimens.sectionSpacing),
                    colors = CardDefaults.cardColors(containerColor = SuccessLight),
                    shape = RoundedCornerShape(8.dp),
                    border = androidx.compose.foundation.BorderStroke(0.5.dp, Border)
                ) {
                    Row(
                        modifier = Modifier.padding(dimens.cardPadding),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_shield),
                            contentDescription = null,
                            tint = Success,
                            modifier = Modifier.size(dimens.iconSize)
                        )
                        Spacer(modifier = Modifier.width(dimens.iconTextSpacing))
                        Column {
                            Text(
                                text = AppStrings.dataYoursTitle,
                                fontSize = dimens.bodySize,
                                fontWeight = FontWeight.Bold,
                                color = Success
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = AppStrings.dataYoursDesc,
                                fontSize = dimens.subtitleSize,
                                color = Foreground,
                                lineHeight = dimens.lineHeightBody
                            )
                        }
                    }
                }
            }
            
            // Security Features Card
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
                            text = AppStrings.securityFeatures,
                            fontSize = dimens.bodySize,
                            fontWeight = FontWeight.Bold,
                            color = Foreground,
                            modifier = Modifier.padding(bottom = dimens.sectionSpacing)
                        )
                        
                        SecurityFeatureItem(
                            iconRes = R.drawable.ic_shield,
                            iconBg = BlueLight,
                            iconTint = BlueDark,
                            title = AppStrings.oauthTitle,
                            description = AppStrings.oauthDesc
                        )
                        
                        Divider(color = Border, modifier = Modifier.padding(vertical = 12.dp))
                        
                        SecurityFeatureItem(
                            iconRes = R.drawable.ic_wifi,
                            iconBg = GreenLight,
                            iconTint = GreenDark,
                            title = AppStrings.encryptionTitle,
                            description = AppStrings.encryptionDesc
                        )
                        
                        Divider(color = Border, modifier = Modifier.padding(vertical = 12.dp))
                        
                        SecurityFeatureItem(
                            iconRes = R.drawable.ic_folder,
                            iconBg = PurpleLight,
                            iconTint = PurpleDark,
                            title = AppStrings.localStorageTitle,
                            description = AppStrings.localStorageDesc
                        )
                        
                        Divider(color = Border, modifier = Modifier.padding(vertical = 12.dp))
                        
                        SecurityFeatureItem(
                            iconRes = R.drawable.ic_check_circle,
                            iconBg = YellowLight,
                            iconTint = YellowDark,
                            title = AppStrings.safetyCheckTitle,
                            description = AppStrings.safetyCheckSecurityDesc
                        )
                    }
                }
            }
            
            // Permissions Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    colors = CardDefaults.cardColors(containerColor = Card),
                    shape = RoundedCornerShape(8.dp),
                    border = androidx.compose.foundation.BorderStroke(0.5.dp, Border),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(modifier = Modifier.padding(dimens.cardPadding)) {
                        Text(
                            text = AppStrings.permissionsNeeded,
                            fontSize = dimens.sectionHeaderSize,
                            fontWeight = FontWeight.Bold,
                            color = Foreground,
                            modifier = Modifier.padding(bottom = dimens.cardPadding)
                        )
                        
                        PermissionItem(
                            permission = AppStrings.permStorage,
                            reason = AppStrings.permStorageReason
                        )
                        
                        PermissionItem(
                            permission = AppStrings.permInternet,
                            reason = AppStrings.permInternetReason
                        )
                        
                        PermissionItem(
                            permission = AppStrings.permNetworkStatus,
                            reason = AppStrings.permNetworkStatusReason
                        )
                        
                        PermissionItem(
                            permission = AppStrings.permBootCompleted,
                            reason = AppStrings.permBootCompletedReason
                        )
                        
                        PermissionItem(
                            permission = AppStrings.permForegroundService,
                            reason = AppStrings.permForegroundServiceReason
                        )
                        
                        PermissionItem(
                            permission = AppStrings.permNotificationsPerm,
                            reason = AppStrings.permNotificationsReason
                        )
                    }
                }
            }
            
            // Link to full Privacy Policy
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Card),
                    shape = RoundedCornerShape(8.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(modifier = Modifier.padding(dimens.cardPadding)) {
                        Text(
                            text = AppStrings.fullDocuments,
                            fontSize = dimens.sectionHeaderSize,
                            fontWeight = FontWeight.Bold,
                            color = Foreground,
                            modifier = Modifier.padding(bottom = dimens.iconTextSpacing)
                        )
                        
                        Button(
                            onClick = onNavigateToPrivacyPolicy,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Primary)
                        ) {
                            Text(
                                text = AppStrings.readPrivacyPolicy,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SecurityFeatureItem(
    iconRes: Int,
    iconBg: androidx.compose.ui.graphics.Color,
    iconTint: androidx.compose.ui.graphics.Color,
    title: String,
    description: String
) {
    val dimens = AppDimens.get()
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(dimens.avatarSize)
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
                fontSize = dimens.sectionHeaderSize,
                fontWeight = FontWeight.SemiBold,
                color = Foreground
            )
            Text(
                text = description,
                fontSize = dimens.subtitleSize,
                color = MutedForeground,
                lineHeight = dimens.subtitleLineHeight,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}

@Composable
private fun PermissionItem(
    permission: String,
    reason: String
) {
    val dimens = AppDimens.get()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = dimens.itemSpacingSmall)
    ) {
        Text(
            text = "•",
            fontSize = dimens.subtitleSize,
            color = Primary,
            modifier = Modifier.padding(end = dimens.itemSpacingSmall)
        )
        Column {
            Text(
                text = permission,
                fontSize = dimens.subtitleSize,
                fontWeight = FontWeight.Medium,
                color = Foreground
            )
            Text(
                text = reason,
                fontSize = dimens.subtitleSize,
                color = MutedForeground
            )
        }
    }
}
