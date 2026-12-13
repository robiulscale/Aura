package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.AssistantStatus
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassElevated
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.OrbAmber
import com.example.ui.theme.OrbCyan
import com.example.ui.theme.OrbMagenta
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private val QUICK_PROMPTS = listOf(
    "Call 01712345678",
    "Draft a message to Rafiq: Reaching in 10 mins",
    "Remind me at 8 PM to call Mom",
    "কাল সকাল ৯টায় মিটিং সেট করো",
    "Save a note: Project launch checklist",
    "বাংলাদেশের জাতীয় ফুল কী?"
)

@Composable
fun CommandBar(
    inputText: String,
    onInputChange: (String) -> Unit,
    status: AssistantStatus,
    bannerMessage: String?,
    suggestDirectAiVoice: Boolean,
    isDirectAiVoiceMode: Boolean,
    onDismissBanner: () -> Unit,
    onEnableDirectAiVoice: () -> Unit,
    onToggleVoiceInputMode: () -> Unit,
    onSendClick: () -> Unit,
    onMicClick: () -> Unit,
    onQuickPromptClick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        if (!bannerMessage.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = OrbAmber.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, OrbAmber.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = bannerMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = onDismissBanner,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Dismiss notice",
                                tint = TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    if (suggestDirectAiVoice) {
                        TextButton(
                            onClick = onEnableDirectAiVoice,
                            modifier = Modifier.testTag("switch_direct_ai_voice_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = OrbCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Try Direct AI Voice",
                                color = OrbCyan,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }
            }
        }

        // Quick bilingual sample command chips + voice mode pill
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(bottom = 8.dp)
        ) {
            Surface(
                onClick = onToggleVoiceInputMode,
                shape = CircleShape,
                color = if (isDirectAiVoiceMode) OrbCyan.copy(alpha = 0.18f) else GlassElevated,
                border = BorderStroke(
                    1.dp,
                    if (isDirectAiVoiceMode) OrbCyan.copy(alpha = 0.6f) else GlassBorder
                ),
                modifier = Modifier.testTag("voice_mode_toggle_chip")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = if (isDirectAiVoiceMode) OrbCyan else TextSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (isDirectAiVoiceMode) "AI Audio" else "Live STT",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isDirectAiVoiceMode) OrbCyan else TextSecondary
                    )
                }
            }

            QUICK_PROMPTS.forEachIndexed { index, prompt ->
                Surface(
                    onClick = { onQuickPromptClick(prompt) },
                    shape = CircleShape,
                    color = GlassElevated,
                    border = BorderStroke(1.dp, GlassBorder),
                    modifier = Modifier.testTag("quick_chip_$index")
                ) {
                    Text(
                        text = prompt,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // Glassmorphic input dock
        GlassCard(
            shape = RoundedCornerShape(26.dp),
            containerColor = GlassSurface
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = onInputChange,
                    placeholder = {
                        Text(
                            text = stringResource(R.string.input_placeholder),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    singleLine = false,
                    maxLines = 3,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { onSendClick() }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary,
                        cursorColor = OrbCyan
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("command_text_input")
                )

                Spacer(modifier = Modifier.width(4.dp))

                val isListening = status == AssistantStatus.LISTENING
                IconButton(
                    onClick = onMicClick,
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = if (isListening) OrbMagenta.copy(alpha = 0.25f) else GlassElevated,
                        contentColor = if (isListening) OrbMagenta else OrbCyan
                    ),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("mic_toggle_button")
                ) {
                    Icon(
                        imageVector = if (isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                        contentDescription = stringResource(
                            if (isListening) R.string.cd_mic_stop else R.string.cd_mic_start
                        )
                    )
                }

                Spacer(modifier = Modifier.width(6.dp))

                val canSend = inputText.isNotBlank() && status != AssistantStatus.THINKING
                IconButton(
                    onClick = onSendClick,
                    enabled = canSend,
                    colors = IconButtonDefaults.iconButtonColors(
                        containerColor = if (canSend) OrbCyan else GlassElevated,
                        contentColor = if (canSend) Color(0xFF060913) else TextMuted,
                        disabledContainerColor = GlassElevated,
                        disabledContentColor = TextMuted
                    ),
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("send_command_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = stringResource(R.string.cd_send_message)
                    )
                }
            }
        }
    }
}
