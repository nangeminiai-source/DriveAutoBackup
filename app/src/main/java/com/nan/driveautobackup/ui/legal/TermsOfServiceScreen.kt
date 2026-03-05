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
 * Halaman Syarat & Ketentuan (Terms of Service) - Full Screen
 * Bilingual support (Indonesian/English) via AppStrings
 */
@Composable
fun TermsOfServiceScreen(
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
            title = AppStrings.termsOfServiceTitle,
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
                LegalParagraph(AppStrings.tosIntro)
            }
            
            // Section 1
            item(key = "s1") {
                Column {
                    LegalSectionHeader(AppStrings.tosSection1Title)
                    LegalParagraph(AppStrings.tosSection1Desc)
                }
            }
            
            // Section 2
            item(key = "s2") {
                Column {
                    LegalSectionHeader(AppStrings.tosSection2Title)
                    LegalParagraph(AppStrings.tosSection2Desc)
                    LegalBulletPoint(AppStrings.tosSection2Bullet1)
                    LegalBulletPoint(AppStrings.tosSection2Bullet2)
                    LegalBulletPoint(AppStrings.tosSection2Bullet3)
                }
            }
            
            // Section 3
            item(key = "s3") {
                Column {
                    LegalSectionHeader(AppStrings.tosSection3Title)
                    LegalParagraph(AppStrings.tosSection3Desc)
                    LegalBulletPoint(AppStrings.tosSection3Bullet1)
                    LegalBulletPoint(AppStrings.tosSection3Bullet2)
                    LegalBulletPoint(AppStrings.tosSection3Bullet3)
                }
            }
            
            // Section 4
            item(key = "s4") {
                Column {
                    LegalSectionHeader(AppStrings.tosSection4Title)
                    LegalParagraph(AppStrings.tosSection4Desc)
                    LegalBulletPoint(AppStrings.tosSection4Bullet1)
                    LegalBulletPoint(AppStrings.tosSection4Bullet2)
                    LegalBulletPoint(AppStrings.tosSection4Bullet3)
                    LegalBulletPoint(AppStrings.tosSection4Bullet4)
                }
            }
            
            // Section 5
            item(key = "s5") {
                Column {
                    LegalSectionHeader(AppStrings.tosSection5Title)
                    
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = WarningLight),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Column(modifier = Modifier.padding(dimens.cardPadding)) {
                            Text(
                                text = AppStrings.tosImportantTitle,
                                fontSize = dimens.bodySize,
                                fontWeight = FontWeight.Bold,
                                color = Warning
                            )
                            Spacer(modifier = Modifier.height(dimens.itemSpacingSmall))
                            Text(
                                text = AppStrings.tosImportantDesc,
                                fontSize = dimens.subtitleSize,
                                color = Foreground,
                                lineHeight = dimens.lineHeightBody
                            )
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(dimens.itemSpacing))
                    
                    LegalParagraph(AppStrings.tosSection5Desc)
                    LegalBulletPoint(AppStrings.tosSection5Bullet1)
                    LegalBulletPoint(AppStrings.tosSection5Bullet2)
                    LegalBulletPoint(AppStrings.tosSection5Bullet3)
                    LegalBulletPoint(AppStrings.tosSection5Bullet4)
                }
            }
            
            // Section 6
            item(key = "s6") {
                Column {
                    LegalSectionHeader(AppStrings.tosSection6Title)
                    LegalParagraph(AppStrings.tosSection6Desc)
                    LegalBulletPoint(AppStrings.tosSection6Bullet1)
                    LegalBulletPoint(AppStrings.tosSection6Bullet2)
                }
            }
            
            // Section 7
            item(key = "s7") {
                Column {
                    LegalSectionHeader(AppStrings.tosSection7Title)
                    LegalParagraph(AppStrings.tosSection7Desc)
                }
            }
            
            // Section 8
            item(key = "s8") {
                Column {
                    LegalSectionHeader(AppStrings.tosSection8Title)
                    LegalParagraph(AppStrings.tosSection8Desc)
                }
            }
            
            // Section 9
            item(key = "s9") {
                Column {
                    LegalSectionHeader(AppStrings.tosSection9Title)
                    LegalParagraph(AppStrings.tosSection9Desc)
                }
            }
            
            // Section 10
            item(key = "s10") {
                Column(modifier = Modifier.padding(bottom = dimens.sectionSpacing)) {
                    LegalSectionHeader(AppStrings.tosSection10Title)
                    LegalParagraph(AppStrings.tosSection10Desc)
                    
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
