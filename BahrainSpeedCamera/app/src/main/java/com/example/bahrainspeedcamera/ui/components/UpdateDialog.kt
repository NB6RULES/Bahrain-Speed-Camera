package com.example.bahrainspeedcamera.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.bahrainspeedcamera.update.ReleaseInfo
import com.example.bahrainspeedcamera.update.UpdateDownloadState

@Composable
fun UpdateDialog(
    releaseInfo: ReleaseInfo,
    downloadState: UpdateDownloadState,
    onDownloadAndInstall: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF13222B),
        titleContentColor = Color.White,
        textContentColor = Color.White,
        icon = {
            Icon(
                imageVector = Icons.Filled.SystemUpdate,
                contentDescription = "Update",
                tint = Color(0xFF00E5FF),
                modifier = Modifier.size(36.dp)
            )
        },
        title = {
            Text(
                text = "New Update Available!",
                fontWeight = FontWeight.Black,
                fontSize = 18.sp,
                color = Color.White
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Current: v${releaseInfo.currentVersion}",
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.6f)
                    )
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = Color(0xFF00E676).copy(alpha = 0.2f)
                    ) {
                        Text(
                            text = "New: v${releaseInfo.tagName}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF00E676),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Release Notes:",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF00E5FF)
                )

                Spacer(modifier = Modifier.height(4.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF0A1318), RoundedCornerShape(8.dp))
                        .border(1.dp, Color(0xFF1E3A47), RoundedCornerShape(8.dp))
                        .padding(10.dp)
                ) {
                    Text(
                        text = releaseInfo.releaseNotes.ifBlank { "Performance improvements and camera database updates." },
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.85f),
                        maxLines = 6
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                when (downloadState) {
                    is UpdateDownloadState.Downloading -> {
                        Column {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Downloading APK...", fontSize = 11.sp, color = Color.White)
                                Text("${downloadState.progressPercent}%", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF00E5FF))
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { downloadState.progressPercent / 100f },
                                modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                                color = Color(0xFF00E5FF),
                                trackColor = Color.White.copy(alpha = 0.2f)
                            )
                        }
                    }
                    is UpdateDownloadState.Error -> {
                        Text(
                            text = "Download error: ${downloadState.message}",
                            color = Color(0xFFFF5252),
                            fontSize = 11.sp
                        )
                    }
                    else -> {}
                }
            }
        },
        confirmButton = {
            if (downloadState !is UpdateDownloadState.Downloading) {
                Button(
                    onClick = {
                        releaseInfo.apkDownloadUrl?.let { onDownloadAndInstall(it) }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF00E5FF),
                        contentColor = Color.Black
                    ),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(Icons.Filled.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Download & Install", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            if (downloadState !is UpdateDownloadState.Downloading) {
                TextButton(onClick = onDismiss) {
                    Text("Later", color = Color.White.copy(alpha = 0.7f))
                }
            }
        },
        shape = RoundedCornerShape(18.dp)
    )
}
