package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.AssistantStatus
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassBorderBright
import com.example.ui.theme.GlassCardHighlight
import com.example.ui.theme.GlassElevated
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.OrbCyan
import com.example.ui.theme.OrbEmerald
import com.example.ui.theme.OrbMagenta
import com.example.ui.theme.OrbViolet
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.voice.VoiceLanguageMode

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    containerColor: Color = GlassSurface,
    borderColor: Color = GlassBorder,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier.border(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    GlassCardHighlight,
                    borderColor,
                    borderColor.copy(alpha = 0.12f)
                )
            ),
            shape = shape
        ),
        shape = shape,
        color = containerColor,
        tonalElevation = 0.dp
    ) {
        Column(content = content)
    }
}

@Composable
fun StatusBadge(
    status: AssistantStatus,
    modifier: Modifier = Modifier
) {
    val dotColor by animateColorAsState(
        targetValue = when (status) {
            AssistantStatus.IDLE -> TextSecondary
            AssistantStatus.LISTENING -> OrbMagenta
            AssistantStatus.THINKING -> OrbViolet
            AssistantStatus.SPEAKING -> OrbEmerald
        },
        label = "status_dot"
    )

    val label = when (status) {
        AssistantStatus.IDLE -> stringResource(R.string.status_idle)
        AssistantStatus.LISTENING -> stringResource(R.string.status_listening)
        AssistantStatus.THINKING -> stringResource(R.string.status_thinking)
        AssistantStatus.SPEAKING -> stringResource(R.string.status_speaking)
    }

    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = GlassElevated,
        border = BorderStroke(1.dp, dotColor.copy(alpha = 0.45f))
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = TextPrimary,
                maxLines = 1
            )
        }
    }
}

@Composable
fun AuraHeader(
    status: AssistantStatus,
    isVoiceOutputEnabled: Boolean,
    languageMode: VoiceLanguageMode,
    workspaceCount: Int,
    showWorkspaceButton: Boolean,
    onToggleVoiceOutput: () -> Unit,
    onCycleLanguage: () -> Unit,
    onOpenWorkspace: () -> Unit,
    onOpenAssistantSetup: () -> Unit,
    onClearChat: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        containerColor = GlassSurface
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(OrbCyan, OrbViolet, OrbMagenta)
                            )
                        )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = TextPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f, fill = false)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.assistant_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        StatusBadge(status = status)
                    }
                    Text(
                        text = "English & বাংলা Personal AI",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                // Language pill (Auto / EN / বাং)
                Surface(
                    shape = CircleShape,
                    color = GlassElevated,
                    border = BorderStroke(1.dp, GlassBorderBright.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .clickable(onClick = onCycleLanguage)
                        .testTag("language_mode_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Translate,
                            contentDescription = "Switch voice language",
                            tint = OrbCyan,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = languageMode.shortLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary
                        )
                    }
                }

                if (showWorkspaceButton) {
                    Surface(
                        shape = CircleShape,
                        color = GlassElevated,
                        border = BorderStroke(1.dp, GlassBorder),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(CircleShape)
                            .clickable(onClick = onOpenWorkspace)
                            .testTag("workspace_button")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FolderSpecial,
                                contentDescription = stringResource(R.string.cd_workspace_open),
                                tint = OrbViolet,
                                modifier = Modifier.size(16.dp)
                            )
                            if (workspaceCount > 0) {
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = workspaceCount.toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OrbCyan
                                )
                            }
                        }
                    }
                }

                IconButton(
                    onClick = onOpenAssistantSetup,
                    modifier = Modifier.testTag("assistant_setup_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = stringResource(R.string.cd_assistant_setup),
                        tint = OrbCyan
                    )
                }

                IconButton(
                    onClick = onToggleVoiceOutput,
                    modifier = Modifier.testTag("voice_output_toggle")
                ) {
                    Icon(
                        imageVector = if (isVoiceOutputEnabled) {
                            Icons.AutoMirrored.Rounded.VolumeUp
                        } else {
                            Icons.AutoMirrored.Rounded.VolumeOff
                        },
                        contentDescription = stringResource(
                            if (isVoiceOutputEnabled) R.string.cd_voice_toggle_on
                            else R.string.cd_voice_toggle_off
                        ),
                        tint = if (isVoiceOutputEnabled) OrbCyan else TextSecondary
                    )
                }

                IconButton(
                    onClick = onClearChat,
                    modifier = Modifier.testTag("clear_chat_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = stringResource(R.string.cd_clear_chat),
                        tint = TextSecondary
                    )
                }
            }
        }
    }
}
