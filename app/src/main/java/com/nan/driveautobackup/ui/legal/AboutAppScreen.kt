package com.nan.driveautobackup.ui.legal

import androidx.core.net.toUri

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nan.driveautobackup.R
import com.nan.driveautobackup.ui.theme.*

/**
 * Halaman Tentang Aplikasi - Full Screen
 * Berisi informasi versi, developer, dan link ke dokumen legal
 */
@Composable
fun AboutAppScreen(
    onBack: () -> Unit,
    onNavigateToPrivacyPolicy: () -> Unit,
    onNavigateToTermsOfService: () -> Unit,
    lazyListState: LazyListState = LazyListState()
) {
    val context = LocalContext.current
    val dimens = AppDimens.get()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .navigationBarsPadding()
    ) {
        // Sticky header - always visible
        StickyLegalHeader(
            title = AppStrings.aboutAppTitle,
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
            // App Header Card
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
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(dimens.cardPadding),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // App Logo
                        Box(
                            modifier = Modifier
                                .size(dimens.avatarSizeLarge * 1.5f)
                                .background(PrimaryLight, RoundedCornerShape(20.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_logo_teal),
                                contentDescription = null,
                                tint = Color.Unspecified,
                                modifier = Modifier.size(dimens.buttonHeight)
                            )
                        }
                        
                        Spacer(modifier = Modifier.height(dimens.sectionSpacing))
                        
                        Text(
                            text = "DriveAutoBackup",
                            fontSize = dimens.titleSize,
                            fontWeight = FontWeight.Bold,
                            color = Foreground
                        )
                        
                        Text(
                            text = "${AppStrings.version} ${com.nan.driveautobackup.BuildConfig.VERSION_NAME}",
                            fontSize = dimens.bodySize,
                            color = MutedForeground,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                        
                        Spacer(modifier = Modifier.height(dimens.sectionSpacing))
                        
                        Text(
                            text = AppStrings.aboutAppDesc,
                            fontSize = dimens.bodySize,
                            color = MutedForeground,
                            textAlign = TextAlign.Center,
                            lineHeight = dimens.lineHeightBody
                        )
                    }
                }
            }
            
            // Developer Info Card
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
                            text = AppStrings.developer,
                            fontSize = dimens.subtitleSize,
                            fontWeight = FontWeight.Medium,
                            color = MutedForeground,
                            modifier = Modifier.padding(bottom = dimens.itemSpacingSmall)
                        )
                        
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(dimens.buttonHeight)
                                    .background(Primary, RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "N",
                                    fontSize = dimens.sectionHeaderSize,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                            
                            Spacer(modifier = Modifier.width(dimens.iconTextSpacing))
                            
                            Column {
                                Text(
                                    text = "Nan",
                                    fontSize = dimens.sectionHeaderSize,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Foreground
                                )
                                Text(
                                    text = "Independent Developer",
                                    fontSize = dimens.bodySize,
                                    color = MutedForeground
                                )
                            }
                        }
                    }
                }
            }
            
            // Legal Documents Card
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
                    Column {
                        Text(
                            text = AppStrings.legalDocuments,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = MutedForeground,
                            modifier = Modifier.padding(start = 20.dp, top = 20.dp, bottom = 8.dp)
                        )
                        
                        LegalLinkRow(
                            title = AppStrings.privacyPolicy,
                            subtitle = AppStrings.privacyPolicyDesc,
                            onClick = onNavigateToPrivacyPolicy
                        )
                        
                        Divider(modifier = Modifier.padding(horizontal = 20.dp), color = Border)
                        
                        LegalLinkRow(
                            title = AppStrings.termsOfService,
                            subtitle = AppStrings.termsOfServiceDesc,
                            onClick = onNavigateToTermsOfService
                        )
                        
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                }
            }
            
            // Rate & Feedback Card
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
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            text = AppStrings.supportUs,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Foreground,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                        
                        Text(
                            text = AppStrings.supportUsDesc,
                            fontSize = dimens.subtitleSize,
                            color = MutedForeground,
                            lineHeight = dimens.subtitleLineHeight,
                            modifier = Modifier.padding(bottom = dimens.cardPadding)
                        )
                        
                        Button(
                            onClick = {
                                // Open Play Store (placeholder URL)
                                val intent = Intent(Intent.ACTION_VIEW).apply {
                                    data = ("https://play.google.com/store/apps/details?id=com.nan.driveautobackup").toUri()
                                }
                                context.startActivity(intent)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Primary)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_star),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = AppStrings.rateOnPlayStore,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        }
                    }
                }
            }
            
            // Footer
            item {
                Text(
                    text = AppStrings.madeWithLove,
                    fontSize = 14.sp,
                    color = MutedForeground,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun LegalLinkRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val dimens = AppDimens.get()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = dimens.cardPadding, vertical = dimens.rowPadding),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = dimens.sectionHeaderSize,
                fontWeight = FontWeight.Medium,
                color = Foreground
            )
            Text(
                text = subtitle,
                fontSize = dimens.subtitleSize,
                color = MutedForeground
            )
        }
        Icon(
            imageVector = Icons.Default.KeyboardArrowRight,
            contentDescription = null,
            tint = MutedForeground,
            modifier = Modifier.size(dimens.iconSize)
        )
    }
}
