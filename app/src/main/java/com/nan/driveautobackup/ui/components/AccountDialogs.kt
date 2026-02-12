package com.nan.driveautobackup.ui.components

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.nan.driveautobackup.R
import com.nan.driveautobackup.ui.theme.*

@Composable
fun SecurityPrivacyDialog(onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            shape = RoundedCornerShape(8.dp),
            colors = CardDefaults.cardColors(containerColor = Card)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = AppStrings.securityPrivacy,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Foreground,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
                
                SecurityItem(AppStrings.encryptionTitle, AppStrings.encryptionDesc)
                Divider(color = Border, modifier = Modifier.padding(vertical = 12.dp))
                SecurityItem(AppStrings.localStorageTitle, AppStrings.localStorageDesc)
                Divider(color = Border, modifier = Modifier.padding(vertical = 12.dp))
                SecurityItem(AppStrings.oauthTitle, AppStrings.oauthDesc)
                
                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Primary)
                ) {
                    Text(AppStrings.close, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun SecurityItem(title: String, desc: String) {
    Column {
        Text(title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Foreground)
        Text(desc, fontSize = 14.sp, color = MutedForeground, modifier = Modifier.padding(top = 4.dp))
    }
}

@Composable
fun NotificationSettingsDialog(
    isEnabled: Boolean,
    onToggle: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            shape = RoundedCornerShape(8.dp),
            colors = CardDefaults.cardColors(containerColor = Card)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = AppStrings.notifications,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Foreground,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                Text(
                    text = AppStrings.backupSuccessNotifDesc,
                    fontSize = 14.sp,
                    color = MutedForeground,
                    modifier = Modifier.padding(bottom = 24.dp)
                )
                
                // Toggle Row
                Row(
                    modifier = Modifier.fillMaxWidth().clickable { onToggle(!isEnabled) },
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(if (isEnabled) Primary else Muted),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isEnabled) {
                            Icon(
                                painter = painterResource(R.drawable.ic_check),
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = if (isEnabled) AppStrings.notificationActive else AppStrings.notificationInactive,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                        color = Foreground
                    )
                }
                
                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Primary)
                ) {
                    Text(AppStrings.done, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun AboutAppDialog(onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            shape = RoundedCornerShape(8.dp),
            colors = CardDefaults.cardColors(containerColor = Card)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // App Logo Placeholder
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .background(Primary.copy(alpha = 0.1f), RoundedCornerShape(20.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_logo_teal),
                        contentDescription = null,
                        tint = Color.Unspecified,
                        modifier = Modifier.size(50.dp)
                    )
                }
                
                Spacer(modifier = Modifier.height(16.dp))
                Text("DriveAutoBackup", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Foreground)
                Text("Versi 1.0.0", fontSize = 14.sp, color = MutedForeground)
                
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    AppStrings.aboutAppDesc,
                    fontSize = 14.sp,
                    color = Foreground,
                    textAlign = TextAlign.Center
                )
                
                Spacer(modifier = Modifier.height(24.dp))
                Text(AppStrings.developer, fontSize = 12.sp, color = MutedForeground)
                Text("Nan (Antigravity)", fontSize = 14.sp, fontWeight = FontWeight.Medium, color = Foreground)
                
                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Primary)
                ) {
                    Text(AppStrings.close, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun RateAppDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    var rating by remember { mutableIntStateOf(0) }
    
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            shape = RoundedCornerShape(8.dp),
            colors = CardDefaults.cardColors(containerColor = Card)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = AppStrings.rateAppTitle,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Foreground
                )
                Text(
                    text = AppStrings.rateAppQuestion,
                    fontSize = 14.sp,
                    color = MutedForeground,
                    modifier = Modifier.padding(top = 4.dp, bottom = 24.dp)
                )
                
                // Stars
                Row(
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    for (i in 1..5) {
                        Icon(
                            imageVector = if (i <= rating) Icons.Filled.Star else Icons.Outlined.Star,
                            contentDescription = null,
                            tint = if (i <= rating) YellowDark else MutedForeground,
                            modifier = Modifier
                                .size(40.dp)
                                .clickable { rating = i }
                                .padding(4.dp)
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(24.dp))
                
                Button(
                    onClick = {
                        Toast.makeText(context, AppStrings.thankYouRating, Toast.LENGTH_SHORT).show()
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = rating > 0,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Primary,
                        disabledContainerColor = Muted
                    )
                ) {
                    Text(AppStrings.submitRating, fontWeight = FontWeight.SemiBold)
                }
                
                TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.padding(top = 8.dp)
                ) {
                    Text(AppStrings.maybeLater, color = MutedForeground)
                }
            }
        }
    }
}
