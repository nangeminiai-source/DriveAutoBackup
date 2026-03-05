package com.nan.driveautobackup.ui.legal

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nan.driveautobackup.ui.theme.*
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember

/**
 * Halaman Kebijakan Privasi (Privacy Policy) - Full Screen
 * Bilingual support (Indonesian/English) via AppStrings
 */
@Composable
fun PrivacyPolicyScreen(
    onBack: () -> Unit
) {
    val dimens = AppDimens.get()
    val listState = rememberLazyListState()
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Card)
            .navigationBarsPadding()
    ) {
        // Sticky header - always visible
        StickyLegalHeader(
            title = AppStrings.privacyPolicyTitle,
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
            // Pendahuluan
            item(key = "intro") {
                Column {
                    LegalParagraph(AppStrings.ppIntro1)
                    LegalParagraph(AppStrings.ppIntro2)
                }
            }
            
            // Section 1
            item(key = "s1") {
                Column {
                    LegalSectionHeader(AppStrings.ppSection1Title)
                    LegalParagraph(AppStrings.ppSection1Desc)
                    LegalBulletPoint(AppStrings.ppSection1Bullet1)
                    LegalBulletPoint(AppStrings.ppSection1Bullet2)
                    LegalBulletPoint(AppStrings.ppSection1Bullet3)
                    LegalBulletPoint(AppStrings.ppSection1Bullet4)
                }
            }
            
            // Section 2
            item(key = "s2") {
                Column {
                    LegalSectionHeader(AppStrings.ppSection2Title)
                    LegalParagraph(AppStrings.ppSection2Desc)
                    LegalBulletPoint(AppStrings.ppSection2Bullet1)
                    LegalBulletPoint(AppStrings.ppSection2Bullet2)
                    LegalBulletPoint(AppStrings.ppSection2Bullet3)
                }
            }
            
            // Section 3 - PENTING
            item(key = "s3") {
                Column {
                    LegalSectionHeader(AppStrings.ppSection3Title)
                    
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = SuccessLight),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Column(modifier = Modifier.padding(dimens.cardPadding)) {
                            Text(
                                text = AppStrings.ppDataSafeTitle,
                                fontSize = dimens.bodySize,
                                fontWeight = FontWeight.Bold,
                                color = Success
                            )
                            Spacer(modifier = Modifier.height(dimens.itemSpacingSmall))
                            Text(
                                text = AppStrings.ppDataSafeDesc,
                                fontSize = dimens.subtitleSize,
                                color = Foreground,
                                lineHeight = dimens.lineHeightBody
                            )
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(dimens.itemSpacing))
                    
                    LegalParagraph(AppStrings.ppLocalDataDesc)
                    LegalBulletPoint(AppStrings.ppLocalDataBullet1)
                    LegalBulletPoint(AppStrings.ppLocalDataBullet2)
                    LegalBulletPoint(AppStrings.ppLocalDataBullet3)
                    LegalParagraph(AppStrings.ppLocalDataNote)
                }
            }
            
            // Section 4
            item(key = "s4") {
                Column {
                    LegalSectionHeader(AppStrings.ppSection4Title)
                    LegalBulletPoint(AppStrings.ppSecurityBullet1)
                    LegalBulletPoint(AppStrings.ppSecurityBullet2)
                    LegalBulletPoint(AppStrings.ppSecurityBullet3)
                }
            }
            
            // Section 5
            item(key = "s5") {
                Column {
                    LegalSectionHeader(AppStrings.ppSection5Title)
                    LegalParagraph(AppStrings.ppSection5Desc)
                }
            }
            
            // Section 6
            item(key = "s6") {
                Column {
                    LegalSectionHeader(AppStrings.ppSection6Title)
                    LegalParagraph(AppStrings.ppSection6Desc)
                    LegalBulletPoint(AppStrings.ppRightsBullet1)
                    LegalBulletPoint(AppStrings.ppRightsBullet2)
                    LegalBulletPoint(AppStrings.ppRightsBullet3)
                }
            }
            
            // Section 7
            item(key = "s7") {
                Column {
                    LegalSectionHeader(AppStrings.ppSection7Title)
                    LegalParagraph(AppStrings.ppSection7Desc)
                }
            }
            
            // Section 8
            item(key = "s8") {
                Column(modifier = Modifier.padding(bottom = dimens.sectionSpacing)) {
                    LegalSectionHeader(AppStrings.ppSection8Title)
                    LegalParagraph(AppStrings.ppSection8Desc)
                    
                    Text(
                        text = "Email: nan@driveautobackup.app",
                        fontSize = dimens.bodySize,
                        fontWeight = FontWeight.Medium,
                        color = Primary
                    )
                }
            }
        }
    }
}
