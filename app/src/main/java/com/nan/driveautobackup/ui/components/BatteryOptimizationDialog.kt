package com.nan.driveautobackup.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.nan.driveautobackup.ui.theme.*

/**
 * Confirmation dialog before opening system battery optimization settings.
 * Shows explanation that allowing background run may reduce battery life.
 */
@Composable
fun BatteryOptimizationDialog(
    onDismiss: () -> Unit,
    onAllow: () -> Unit,
    onDeny: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            colors = CardDefaults.cardColors(containerColor = Card),
            shape = RoundedCornerShape(8.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                // Title
                Text(
                    text = "Izinkan app berjalan di latar belakang?",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Foreground,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
                
                // Description
                Text(
                    text = "Mengizinkan DriveAutoBackup selalu berjalan di latar belakang dapat mengurangi masa pakai baterai.",
                    fontSize = 14.sp,
                    color = MutedForeground,
                    lineHeight = 20.sp,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                
                Text(
                    text = "Anda dapat mengubah ini nanti di Settings > Apps & notifications.",
                    fontSize = 13.sp,
                    color = MutedForeground.copy(alpha = 0.8f),
                    lineHeight = 18.sp,
                    modifier = Modifier.padding(bottom = 24.dp)
                )
                
                // Action buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDeny) {
                        Text(
                            text = "TOLAK",
                            color = MutedForeground,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    TextButton(onClick = onAllow) {
                        Text(
                            text = "IZINKAN",
                            color = Primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}
