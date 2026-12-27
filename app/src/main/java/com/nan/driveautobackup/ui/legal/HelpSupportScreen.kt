package com.nan.driveautobackup.ui.legal

import androidx.core.net.toUri

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nan.driveautobackup.R
import com.nan.driveautobackup.ui.theme.*

/**
 * Data class untuk FAQ item
 */
private data class FaqItem(
    val question: String,
    val answer: String
)

/**
 * Halaman Bantuan & Dukungan - Full Screen
 * Berisi FAQ accordion dan informasi kontak
 * Bilingual support (Indonesian/English) via AppStrings
 */
@Composable
fun HelpSupportScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    
    // FAQ items - using AppStrings for bilingual support
    val faqItems = listOf(
        FaqItem(
            question = AppStrings.faqHelpQ1,
            answer = AppStrings.faqHelpA1
        ),
        FaqItem(
            question = AppStrings.faqHelpQ2,
            answer = AppStrings.faqHelpA2
        ),

        FaqItem(
            question = AppStrings.faqHelpQ4,
            answer = AppStrings.faqHelpA4
        ),
        FaqItem(
            question = AppStrings.faqHelpQ5,
            answer = AppStrings.faqHelpA5
        ),
        FaqItem(
            question = AppStrings.faqHelpQ6,
            answer = AppStrings.faqHelpA6
        ),
        FaqItem(
            question = AppStrings.faqHelpQ7,
            answer = AppStrings.faqHelpA7
        ),
        FaqItem(
            question = AppStrings.faqHelpQ8,
            answer = AppStrings.faqHelpA8
        ),
        FaqItem(
            question = AppStrings.faqHelpQ9,
            answer = AppStrings.faqHelpA9
        ),
        FaqItem(
            question = AppStrings.faqHelpQ10,
            answer = AppStrings.faqHelpA10
        ),
        FaqItem(
            question = AppStrings.faqHelpQ11,
            answer = AppStrings.faqHelpA11
        ),
        FaqItem(
            question = AppStrings.faqHelpQ12,
            answer = AppStrings.faqHelpA12
        )
    )

    val listState = rememberLazyListState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .navigationBarsPadding()
    ) {
        // Sticky header - always visible
        StickyLegalHeader(
            title = AppStrings.helpSupport,
            onBack = onBack,
            backgroundColor = Card
        )
        
        val dimens = AppDimens.get()
        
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
            // FAQ Section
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
                            text = AppStrings.faqTitle,
                            fontSize = dimens.sectionHeaderSize,
                            fontWeight = FontWeight.Bold,
                            color = Foreground,
                            modifier = Modifier.padding(bottom = dimens.sectionSpacing)
                        )
                        
                        faqItems.forEachIndexed { index, faq ->
                            FaqAccordionItem(faq = faq, dimens = dimens)
                            if (index < faqItems.lastIndex) {
                                Divider(color = Border, modifier = Modifier.padding(vertical = 4.dp))
                            }
                        }
                    }
                }
            }
            
            // Contact Section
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
                            text = AppStrings.contactUs,
                            fontSize = dimens.sectionHeaderSize,
                            fontWeight = FontWeight.Bold,
                            color = Foreground,
                            modifier = Modifier.padding(bottom = dimens.itemSpacing)
                        )
                        
                        Text(
                            text = AppStrings.contactUsDesc,
                            fontSize = dimens.subtitleSize,
                            color = MutedForeground,
                            lineHeight = dimens.subtitleLineHeight,
                            modifier = Modifier.padding(bottom = dimens.sectionSpacing)
                        )
                        
                        Button(
                            onClick = {
                                val intent = Intent(Intent.ACTION_SENDTO).apply {
                                    data = ("mailto:nan@driveautobackup.app").toUri()
                                    putExtra(Intent.EXTRA_SUBJECT, "DriveAutoBackup - Help")
                                }
                                context.startActivity(intent)
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Primary)
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_external_link),
                                contentDescription = null,
                                modifier = Modifier.size(dimens.iconSize)
                            )
                            Spacer(modifier = Modifier.width(dimens.itemSpacingSmall))
                            Text(
                                text = AppStrings.sendEmail,
                                fontSize = dimens.bodySize,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        }
                        
                        Spacer(modifier = Modifier.height(dimens.itemSpacing))
                        
                        Text(
                            text = "nan@driveautobackup.app",
                            fontSize = dimens.bodySize,
                            color = MutedForeground,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )
                    }
                }
            }
            
            // Quick Tips Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = SuccessLight),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Column(modifier = Modifier.padding(dimens.cardPadding)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_lightning),
                                contentDescription = null,
                                tint = Success,
                                modifier = Modifier.size(dimens.iconSize)
                            )
                            Spacer(modifier = Modifier.width(dimens.itemSpacingSmall))
                            Text(
                                text = AppStrings.quickTips,
                                fontSize = dimens.sectionHeaderSize,
                                fontWeight = FontWeight.Bold,
                                color = Success
                            )
                        }
                        
                        Spacer(modifier = Modifier.height(dimens.itemSpacing))
                        
                        Text(
                            text = AppStrings.quickTipsContent,
                            fontSize = dimens.subtitleSize,
                            color = Foreground,
                            lineHeight = dimens.subtitleLineHeight
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FaqAccordionItem(faq: FaqItem, dimens: Dimensions = AppDimens.get()) {
    var isExpanded by remember { mutableStateOf(false) }
    
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable { isExpanded = !isExpanded }
            .padding(vertical = dimens.itemSpacingSmall)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = faq.question,
                fontSize = dimens.subtitleSize,
                fontWeight = FontWeight.Medium,
                color = Foreground,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp 
                              else Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                tint = MutedForeground,
                modifier = Modifier.size(dimens.iconSize)
            )
        }
        
        if (isExpanded) {
            Spacer(modifier = Modifier.height(dimens.itemSpacingSmall))
            Text(
                text = faq.answer,
                fontSize = dimens.subtitleSize,
                color = MutedForeground,
                lineHeight = dimens.subtitleLineHeight,
                modifier = Modifier.padding(end = dimens.screenPaddingBottom)
            )
        }
    }
}
