package com.nan.driveautobackup.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.nan.driveautobackup.ui.theme.*

data class FaqItem(
    val question: String,
    val answer: String
)

@Composable
fun HelpFaqDialog(
    onDismiss: () -> Unit
) {
    val faqItems = listOf(
        FaqItem(
            question = AppStrings.faqQ1,
            answer = AppStrings.faqA1
        ),
        FaqItem(
            question = AppStrings.faqQ2,
            answer = AppStrings.faqA2
        ),
        FaqItem(
            question = AppStrings.faqQ3,
            answer = AppStrings.faqA3
        ),
        FaqItem(
            question = AppStrings.faqQ5,
            answer = AppStrings.faqA5
        ),
        FaqItem(
            question = AppStrings.faqQ6,
            answer = AppStrings.faqA6
        ),
        FaqItem(
            question = AppStrings.faqQ7,
            answer = AppStrings.faqA7
        ),
        FaqItem(
            question = AppStrings.faqQ8,
            answer = AppStrings.faqA8
        ),
        FaqItem(
            question = AppStrings.faqQ12,
            answer = AppStrings.faqA12
        )
    )
    
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.85f)
                .padding(16.dp),
            shape = RoundedCornerShape(8.dp),
            colors = CardDefaults.cardColors(containerColor = Card),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                // Header
                Text(
                    text = AppStrings.helpFaqTitle,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Foreground
                )
                Text(
                    text = AppStrings.faqSubtitle,
                    fontSize = 14.sp,
                    color = MutedForeground,
                    modifier = Modifier.padding(top = 4.dp, bottom = 16.dp)
                )
                
                // FAQ List (scrollable)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                ) {
                    faqItems.forEachIndexed { index, faq ->
                        FaqItemRow(faq = faq)
                        if (index < faqItems.lastIndex) {
                            Divider(color = Border, modifier = Modifier.padding(vertical = 4.dp))
                        }
                    }
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                
                // Close button
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Primary)
                ) {
                    Text(
                        text = AppStrings.close,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun FaqItemRow(faq: FaqItem) {
    var isExpanded by remember { mutableStateOf(false) }
    
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable { isExpanded = !isExpanded }
            .padding(vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = faq.question,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                lineHeight = 20.sp,
                color = Foreground,
                modifier = Modifier.weight(1f)
            )
            Icon(
                imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                tint = MutedForeground,
                modifier = Modifier.size(24.dp)
            )
        }
        
        if (isExpanded) {
            Text(
                text = faq.answer,
                fontSize = 14.sp,
                color = MutedForeground,
                lineHeight = 20.sp,
                modifier = Modifier.padding(top = 8.dp, end = 24.dp)
            )
        }
    }
}
