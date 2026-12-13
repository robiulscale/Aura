package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.SettingsSuggest
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.assistant.AssistantSetupHelper
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassElevated
import com.example.ui.theme.OrbCyan
import com.example.ui.theme.OrbEmerald
import com.example.ui.theme.OrbViolet
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun AssistantSetupDialog(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isDefaultAssistant = remember { AssistantSetupHelper.isDefaultAssistant(context) }
    var tileFeedback by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = GlassElevated,
        shape = RoundedCornerShape(26.dp),
        icon = {
            Icon(
                imageVector = Icons.Rounded.Bolt,
                contentDescription = null,
                tint = OrbCyan,
                modifier = Modifier.size(30.dp)
            )
        },
        title = {
            Text(
                text = "Siri-Style Quick Launch",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (isDefaultAssistant != null) {
                    Surface(
                        shape = CircleShape,
                        color = (if (isDefaultAssistant) OrbEmerald else OrbViolet).copy(alpha = 0.16f),
                        border = BorderStroke(
                            1.dp,
                            (if (isDefaultAssistant) OrbEmerald else OrbViolet).copy(alpha = 0.45f)
                        )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = if (isDefaultAssistant) {
                                    Icons.Rounded.CheckCircle
                                } else {
                                    Icons.Rounded.SettingsSuggest
                                },
                                contentDescription = null,
                                tint = if (isDefaultAssistant) OrbEmerald else OrbViolet,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isDefaultAssistant) {
                                    "Aura is set as Default Assistant"
                                } else {
                                    "Not yet set as Default Assistant"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary
                            )
                        }
                    }
                }

                Text(
                    text = "১. ফোনের Default Digital Assistant হিসেবে Aura সেট করলে যেকোনো স্ক্রিন থেকে Power বা Home বাটন চেপে ধরলেই Aura খুলে সরাসরি কথা শুনবে।",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                Text(
                    text = "২. অথবা Notification Shade থেকে 'Ask Aura' Quick Tile যোগ করে এক ট্যাপেই ভয়েস চালু করুন।",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                Button(
                    onClick = { AssistantSetupHelper.openAssistantSettings(context) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = OrbCyan,
                        contentColor = Color(0xFF060913)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("open_assistant_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Open Assistant Settings")
                }

                OutlinedButton(
                    onClick = {
                        AssistantSetupHelper.requestAddQuickTile(context) { msg ->
                            tileFeedback = msg
                        }
                    },
                    border = BorderStroke(1.dp, GlassBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_quick_tile_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DashboardCustomize,
                        contentDescription = null,
                        tint = OrbCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (AssistantSetupHelper.canRequestQuickTile()) {
                            "Add Quick Settings Tile"
                        } else {
                            "Quick Settings Tile Guide"
                        },
                        color = TextPrimary
                    )
                }

                tileFeedback?.let { feedback ->
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = feedback,
                        style = MaterialTheme.typography.bodySmall,
                        color = OrbCyan
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done", color = OrbCyan)
            }
        }
    )
}
