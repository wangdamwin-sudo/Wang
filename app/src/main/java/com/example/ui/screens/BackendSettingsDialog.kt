package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.AppLanguage
import com.example.ui.BackendHealthState
import com.example.ui.theme.CoralError
import com.example.ui.theme.MintSuccess
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun BackendSettingsDialog(
    currentUrl: String,
    healthState: BackendHealthState,
    language: AppLanguage,
    onSaveAndTest: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val isHi = language == AppLanguage.HINDI
    var urlInput by remember(currentUrl) { mutableStateOf(currentUrl) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceElevated,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.CloudDone, contentDescription = null, tint = NeonCyan)
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isHi) "बैकएंड सर्वर सेटिंग्स" else "Secure Backend Server",
                    color = TextPrimary
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = if (isHi)
                        "API कुंजी केवल आपके बैकएंड सर्वर पर सुरक्षित रहती है। नीचे अपना बैकएंड URL दर्ज करें:"
                    else
                        "All AI API keys stay strictly on your backend server. Enter your backend base URL:",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    label = { Text("Backend Base URL") },
                    placeholder = { Text("http://10.0.2.2:3000/") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("backend_url_input")
                )

                when (healthState) {
                    BackendHealthState.Idle -> Unit
                    BackendHealthState.Checking -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = NeonCyan
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isHi) "कनेक्शन जांच रहा है..." else "Checking /api/health...",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                    is BackendHealthState.Connected -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = MintSuccess,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Connected • ${healthState.videoModel} + ${healthState.musicModel}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MintSuccess
                            )
                        }
                    }
                    is BackendHealthState.Error -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = CoralError,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = healthState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = CoralError
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSaveAndTest(urlInput) },
                modifier = Modifier.testTag("save_backend_url_button")
            ) {
                Text(if (isHi) "सेव और टेस्ट करें" else "Save & Test")
            }
        },
        dismissButton = {
            Row {
                OutlinedButton(
                    onClick = { urlInput = "http://10.0.2.2:3000/" }
                ) {
                    Text("Emulator")
                }
                Spacer(Modifier.width(6.dp))
                TextButton(onClick = onDismiss) {
                    Text(if (isHi) "बंद करें" else "Close")
                }
            }
        }
    )
}
