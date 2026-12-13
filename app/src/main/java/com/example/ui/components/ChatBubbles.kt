package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Contacts
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.ActionExecutionState
import com.example.ai.ActionType
import com.example.ai.ParsedAction
import com.example.assistant.MessageChannel
import com.example.ui.ChatMessage
import com.example.ui.theme.AssistantBubbleBg
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassElevated
import com.example.ui.theme.OrbAmber
import com.example.ui.theme.OrbCrimson
import com.example.ui.theme.OrbCyan
import com.example.ui.theme.OrbEmerald
import com.example.ui.theme.OrbMagenta
import com.example.ui.theme.OrbViolet
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.UserBubbleBg
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ConversationList(
    messages: List<ChatMessage>,
    onConfirmAction: (String, MessageChannel) -> Unit,
    onCancelAction: (String) -> Unit,
    onPickContact: (String) -> Unit,
    onLaunchIntent: (ParsedAction) -> Unit,
    modifier: Modifier = Modifier
) {
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    if (messages.isEmpty()) {
        EmptyHeroCard(modifier = modifier)
    } else {
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = modifier.fillMaxSize()
        ) {
            items(messages, key = { it.id }) { message ->
                ChatMessageItem(
                    message = message,
                    onConfirmAction = { channel -> onConfirmAction(message.id, channel) },
                    onCancelAction = { onCancelAction(message.id) },
                    onPickContact = { onPickContact(message.id) },
                    onLaunchIntent = onLaunchIntent
                )
            }
        }
    }
}

@Composable
private fun EmptyHeroCard(modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 8.dp)
    ) {
        GlassCard(
            modifier = Modifier.widthIn(max = 520.dp),
            containerColor = GlassElevated.copy(alpha = 0.72f)
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(20.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = OrbCyan,
                    modifier = Modifier.size(30.dp)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Hey, I'm Aura — তোমার পার্সোনাল এআই",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Speak or type in English or বাংলা. I can dial phone calls, send SMS or WhatsApp messages, set reminders, schedule events, save notes, and answer questions.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }
    }
}

@Composable
fun ChatMessageItem(
    message: ChatMessage,
    onConfirmAction: (MessageChannel) -> Unit,
    onCancelAction: () -> Unit,
    onPickContact: () -> Unit,
    onLaunchIntent: (ParsedAction) -> Unit
) {
    val timeText = SimpleDateFormat("h:mm a", Locale.getDefault())
        .format(Date(message.timestamp))

    Column(
        horizontalAlignment = if (message.isUser) Alignment.End else Alignment.Start,
        modifier = Modifier.fillMaxWidth()
    ) {
        val bubbleShape = RoundedCornerShape(
            topStart = 20.dp,
            topEnd = 20.dp,
            bottomStart = if (message.isUser) 20.dp else 6.dp,
            bottomEnd = if (message.isUser) 6.dp else 20.dp
        )

        val borderColor = when {
            message.isError -> OrbCrimson.copy(alpha = 0.6f)
            message.isUser -> OrbCyan.copy(alpha = 0.4f)
            else -> GlassBorder
        }

        Surface(
            shape = bubbleShape,
            color = Color.Transparent,
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier.widthIn(max = 480.dp)
        ) {
            Box(
                modifier = Modifier
                    .background(
                        if (message.isUser) {
                            Brush.linearGradient(
                                colors = listOf(
                                    UserBubbleBg,
                                    Color(0xFF282458)
                                )
                            )
                        } else {
                            Brush.linearGradient(
                                colors = listOf(
                                    AssistantBubbleBg,
                                    Color(0xD90E1528)
                                )
                            )
                        }
                    )
                    .padding(horizontal = 15.dp, vertical = 12.dp)
            ) {
                Column {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (message.isError) Color(0xFFFCA5A5) else TextPrimary
                    )

                    if (message.action != null && message.action.isActionable) {
                        Spacer(modifier = Modifier.height(10.dp))
                        ActionCommandCard(
                            action = message.action,
                            actionState = message.actionState,
                            executionDetail = message.executionDetail,
                            onConfirm = onConfirmAction,
                            onCancel = onCancelAction,
                            onPickContact = onPickContact,
                            onLaunchIntent = { onLaunchIntent(message.action) }
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = timeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
            }
        }
    }
}

@Composable
fun ActionCommandCard(
    action: ParsedAction,
    actionState: ActionExecutionState,
    executionDetail: String,
    onConfirm: (MessageChannel) -> Unit,
    onCancel: () -> Unit,
    onPickContact: () -> Unit,
    onLaunchIntent: () -> Unit
) {
    val (icon, accent) = actionVisuals(action.type)

    val stateColor = when (actionState) {
        ActionExecutionState.PENDING_CONFIRMATION -> OrbAmber
        ActionExecutionState.CONFIRMED,
        ActionExecutionState.AUTO_EXECUTED -> OrbEmerald
        ActionExecutionState.CANCELLED -> TextMuted
        ActionExecutionState.NONE -> accent
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color(0xE60B1120),
        border = BorderStroke(1.dp, stateColor.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = icon,
                        contentDescription = action.type.label,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = action.type.name,
                        style = MaterialTheme.typography.labelMedium,
                        color = accent,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                val badgeText = when (actionState) {
                    ActionExecutionState.PENDING_CONFIRMATION -> "Confirm Required"
                    ActionExecutionState.CONFIRMED -> "Confirmed"
                    ActionExecutionState.AUTO_EXECUTED -> "Executed"
                    ActionExecutionState.CANCELLED -> "Cancelled"
                    ActionExecutionState.NONE -> ""
                }
                if (badgeText.isNotEmpty()) {
                    Surface(
                        shape = CircleShape,
                        color = stateColor.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = stateColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (action.title.isNotBlank()) {
                ActionFieldRow(label = "Title", value = action.title)
            }
            if (action.dateTime.isNotBlank()) {
                ActionFieldRow(label = "When", value = action.dateTime)
            }
            if (action.target.isNotBlank()) {
                ActionFieldRow(label = "Target", value = action.target)
            }
            if (action.phoneNumber.isNotBlank()) {
                ActionFieldRow(label = "Phone", value = action.phoneNumber)
            }
            if (action.content.isNotBlank()) {
                ActionFieldRow(label = "Details", value = action.content)
            }

            if (executionDetail.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (actionState == ActionExecutionState.PENDING_CONFIRMATION) {
                            Icons.Rounded.WarningAmber
                        } else {
                            Icons.Rounded.CheckCircle
                        },
                        contentDescription = null,
                        tint = stateColor,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = executionDetail,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            if (actionState == ActionExecutionState.PENDING_CONFIRMATION) {
                if ((action.type == ActionType.CALL_CONTACT || action.type == ActionType.DRAFT_MESSAGE)) {
                    TextButton(
                        onClick = onPickContact,
                        modifier = Modifier.testTag("pick_contact_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Contacts,
                            contentDescription = null,
                            tint = OrbCyan,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (action.phoneNumber.isBlank()) "Pick Contact Number" else "Change Contact",
                            color = OrbCyan,
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.height(10.dp))
                }

                if (action.type == ActionType.DRAFT_MESSAGE) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Button(
                            onClick = { onConfirm(MessageChannel.SMS) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = OrbCyan,
                                contentColor = Color(0xFF060913)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("confirm_sms_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Sms,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("SMS")
                        }
                        Button(
                            onClick = { onConfirm(MessageChannel.WHATSAPP) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = OrbEmerald,
                                contentColor = Color(0xFF060913)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("confirm_whatsapp_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Chat,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("WhatsApp")
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = onCancel,
                        border = BorderStroke(1.dp, GlassBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("cancel_action_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Save Draft Only")
                    }
                } else {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = onCancel,
                            border = BorderStroke(1.dp, GlassBorder),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("cancel_action_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(stringResource(R.string.cancel_action))
                        }
                        Button(
                            onClick = { onConfirm(MessageChannel.SMS) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = when (action.type) {
                                    ActionType.DELETE_ITEM -> OrbCrimson
                                    ActionType.CALL_CONTACT -> OrbEmerald
                                    else -> OrbCyan
                                },
                                contentColor = if (action.type == ActionType.DELETE_ITEM) TextPrimary else Color(0xFF060913)
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("confirm_action_button")
                        ) {
                            Icon(
                                imageVector = if (action.type == ActionType.CALL_CONTACT) {
                                    Icons.Rounded.Call
                                } else {
                                    Icons.Rounded.CheckCircle
                                },
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                if (action.type == ActionType.CALL_CONTACT) "Dial Call"
                                else stringResource(R.string.confirm_action)
                            )
                        }
                    }
                }
            } else if (action.type == ActionType.OPEN_APP_OR_LINK || action.type == ActionType.SEARCH_INFO) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = onLaunchIntent,
                    border = BorderStroke(1.dp, OrbCyan.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("launch_external_action_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        tint = OrbCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (action.type == ActionType.SEARCH_INFO) "Search on Web" else "Open ${action.target.ifBlank { "Link" }}",
                        color = OrbCyan
                    )
                }
            }
        }
    }
}

@Composable
private fun ActionFieldRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
    ) {
        Text(
            text = "$label: ",
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = TextPrimary
        )
    }
}

private fun actionVisuals(type: ActionType): Pair<ImageVector, Color> = when (type) {
    ActionType.SET_REMINDER -> Icons.Rounded.Alarm to OrbCyan
    ActionType.CREATE_EVENT -> Icons.Rounded.Event to OrbViolet
    ActionType.CREATE_NOTE -> Icons.Rounded.EditNote to OrbEmerald
    ActionType.OPEN_APP_OR_LINK -> Icons.AutoMirrored.Rounded.OpenInNew to OrbCyan
    ActionType.SEARCH_INFO -> Icons.Rounded.Search to OrbViolet
    ActionType.DRAFT_MESSAGE -> Icons.AutoMirrored.Rounded.Send to OrbMagenta
    ActionType.CALL_CONTACT -> Icons.Rounded.Call to OrbEmerald
    ActionType.DELETE_ITEM -> Icons.Rounded.DeleteOutline to OrbCrimson
    ActionType.NONE -> Icons.Rounded.AutoAwesome to OrbCyan
}
