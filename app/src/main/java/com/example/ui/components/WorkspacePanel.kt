package com.example.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.DraftMessageEntity
import com.example.data.local.EventEntity
import com.example.data.local.NoteEntity
import com.example.data.local.ReminderEntity
import com.example.ui.WorkspaceTab
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassElevated
import com.example.ui.theme.OrbCrimson
import com.example.ui.theme.OrbCyan
import com.example.ui.theme.OrbEmerald
import com.example.ui.theme.OrbMagenta
import com.example.ui.theme.OrbViolet
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

private data class WorkspaceConfirmRequest(
    val title: String,
    val message: String,
    val confirmLabel: String,
    val isDestructive: Boolean,
    val onConfirm: () -> Unit
)

@Composable
fun WorkspacePanel(
    selectedTab: WorkspaceTab,
    reminders: List<ReminderEntity>,
    events: List<EventEntity>,
    notes: List<NoteEntity>,
    drafts: List<DraftMessageEntity>,
    onSelectTab: (WorkspaceTab) -> Unit,
    onToggleReminder: (Long, Boolean) -> Unit,
    onDeleteReminder: (Long) -> Unit,
    onDeleteEvent: (Long) -> Unit,
    onDeleteNote: (Long) -> Unit,
    onSendDraft: (DraftMessageEntity, com.example.assistant.MessageChannel) -> Unit,
    onDeleteDraft: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var pendingConfirm by remember { mutableStateOf<WorkspaceConfirmRequest?>(null) }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Text(
                text = "Local Workspace",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            Text(
                text = "${reminders.size + events.size + notes.size + drafts.size} saved",
                style = MaterialTheme.typography.labelSmall,
                color = OrbCyan
            )
        }

        ScrollableTabRow(
            selectedTabIndex = selectedTab.ordinal,
            containerColor = Color.Transparent,
            contentColor = OrbCyan,
            edgePadding = 12.dp,
            divider = {}
        ) {
            WorkspaceTab.entries.forEach { tab ->
                val count = when (tab) {
                    WorkspaceTab.REMINDERS -> reminders.size
                    WorkspaceTab.EVENTS -> events.size
                    WorkspaceTab.NOTES -> notes.size
                    WorkspaceTab.DRAFTS -> drafts.size
                }
                Tab(
                    selected = selectedTab == tab,
                    onClick = { onSelectTab(tab) },
                    text = {
                        Text(
                            text = "${tab.label} ($count)",
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 1
                        )
                    },
                    modifier = Modifier.testTag("workspace_tab_${tab.name.lowercase()}")
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (selectedTab) {
                WorkspaceTab.REMINDERS -> {
                    if (reminders.isEmpty()) {
                        WorkspaceEmptyState("No reminders yet. Try: “Remind me at 8 PM to call Mom”")
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(reminders, key = { it.id }) { item ->
                                ReminderCard(
                                    item = item,
                                    onToggle = { onToggleReminder(item.id, !item.isCompleted) },
                                    onRequestDelete = {
                                        pendingConfirm = WorkspaceConfirmRequest(
                                            title = "Delete Reminder?",
                                            message = "Remove \"${item.title}\" from your local reminders?",
                                            confirmLabel = "Delete",
                                            isDestructive = true,
                                            onConfirm = { onDeleteReminder(item.id) }
                                        )
                                    }
                                )
                            }
                        }
                    }
                }

                WorkspaceTab.EVENTS -> {
                    if (events.isEmpty()) {
                        WorkspaceEmptyState("No events scheduled. Try: “কাল সকাল ১০টায় টিম মিটিং সেট করো”")
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(events, key = { it.id }) { item ->
                                EventCard(
                                    item = item,
                                    onRequestDelete = {
                                        pendingConfirm = WorkspaceConfirmRequest(
                                            title = "Delete Event?",
                                            message = "Remove \"${item.title}\" from your local events?",
                                            confirmLabel = "Delete",
                                            isDestructive = true,
                                            onConfirm = { onDeleteEvent(item.id) }
                                        )
                                    }
                                )
                            }
                        }
                    }
                }

                WorkspaceTab.NOTES -> {
                    if (notes.isEmpty()) {
                        WorkspaceEmptyState("No notes saved. Try: “Take a note: Weekend grocery list”")
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(notes, key = { it.id }) { item ->
                                NoteCard(
                                    item = item,
                                    onRequestDelete = {
                                        pendingConfirm = WorkspaceConfirmRequest(
                                            title = "Delete Note?",
                                            message = "Remove note \"${item.title}\"?",
                                            confirmLabel = "Delete",
                                            isDestructive = true,
                                            onConfirm = { onDeleteNote(item.id) }
                                        )
                                    }
                                )
                            }
                        }
                    }
                }

                WorkspaceTab.DRAFTS -> {
                    if (drafts.isEmpty()) {
                        WorkspaceEmptyState("No message drafts. Try: “Draft a message to Sarah: On my way”")
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(drafts, key = { it.id }) { item ->
                                DraftCard(
                                    item = item,
                                    onRequestSendSms = {
                                        pendingConfirm = WorkspaceConfirmRequest(
                                            title = "Send SMS",
                                            message = "Open SMS composer for ${item.recipient}?\n\n“${item.content}”",
                                            confirmLabel = "Open SMS",
                                            isDestructive = false,
                                            onConfirm = { onSendDraft(item, com.example.assistant.MessageChannel.SMS) }
                                        )
                                    },
                                    onRequestSendWhatsApp = {
                                        pendingConfirm = WorkspaceConfirmRequest(
                                            title = "Send via WhatsApp",
                                            message = "Open WhatsApp for ${item.recipient}?\n\n“${item.content}”",
                                            confirmLabel = "Open WhatsApp",
                                            isDestructive = false,
                                            onConfirm = { onSendDraft(item, com.example.assistant.MessageChannel.WHATSAPP) }
                                        )
                                    },
                                    onRequestDelete = {
                                        pendingConfirm = WorkspaceConfirmRequest(
                                            title = "Delete Draft?",
                                            message = "Remove draft for ${item.recipient}?",
                                            confirmLabel = "Delete",
                                            isDestructive = true,
                                            onConfirm = { onDeleteDraft(item.id) }
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    pendingConfirm?.let { req ->
        AlertDialog(
            onDismissRequest = { pendingConfirm = null },
            containerColor = GlassElevated,
            title = { Text(req.title, color = TextPrimary) },
            text = { Text(req.message, color = TextSecondary) },
            confirmButton = {
                TextButton(
                    onClick = {
                        req.onConfirm()
                        pendingConfirm = null
                    }
                ) {
                    Text(
                        text = req.confirmLabel,
                        color = if (req.isDestructive) OrbCrimson else OrbCyan
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingConfirm = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun WorkspaceEmptyState(tip: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.FolderOpen,
            contentDescription = null,
            tint = TextMuted,
            modifier = Modifier.size(36.dp)
        )
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            text = tip,
            style = MaterialTheme.typography.bodyMedium,
            color = TextSecondary
        )
    }
}

@Composable
private fun ReminderCard(
    item: ReminderEntity,
    onToggle: () -> Unit,
    onRequestDelete: () -> Unit
) {
    GlassCard(shape = RoundedCornerShape(16.dp), containerColor = GlassElevated) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Checkbox(
                checked = item.isCompleted,
                onCheckedChange = { onToggle() },
                colors = CheckboxDefaults.colors(checkedColor = OrbCyan)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = if (item.isCompleted) TextMuted else TextPrimary,
                    textDecoration = if (item.isCompleted) TextDecoration.LineThrough else null,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Alarm,
                        contentDescription = null,
                        tint = OrbCyan,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = item.dateTimeText,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
            IconButton(onClick = onRequestDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete reminder",
                    tint = TextMuted
                )
            }
        }
    }
}

@Composable
private fun EventCard(
    item: EventEntity,
    onRequestDelete: () -> Unit
) {
    GlassCard(shape = RoundedCornerShape(16.dp), containerColor = GlassElevated) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Event,
                contentDescription = null,
                tint = OrbViolet,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextPrimary
                )
                Text(
                    text = buildString {
                        append(item.dateTimeText)
                        if (item.target.isNotBlank()) append(" • ${item.target}")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
            IconButton(onClick = onRequestDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete event",
                    tint = TextMuted
                )
            }
        }
    }
}

@Composable
private fun NoteCard(
    item: NoteEntity,
    onRequestDelete: () -> Unit
) {
    GlassCard(shape = RoundedCornerShape(16.dp), containerColor = GlassElevated) {
        Row(
            verticalAlignment = Alignment.Top,
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.EditNote,
                contentDescription = null,
                tint = OrbEmerald,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = item.content,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
            IconButton(onClick = onRequestDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Delete note",
                    tint = TextMuted
                )
            }
        }
    }
}

@Composable
private fun DraftCard(
    item: DraftMessageEntity,
    onRequestSendSms: () -> Unit,
    onRequestSendWhatsApp: () -> Unit,
    onRequestDelete: () -> Unit
) {
    val isSent = item.status == "SENT"
    GlassCard(shape = RoundedCornerShape(16.dp), containerColor = GlassElevated) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (item.phoneNumber.isNotBlank()) {
                        "To: ${item.recipient} (${item.phoneNumber})"
                    } else {
                        "To: ${item.recipient}"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = CircleShape,
                    color = (if (isSent) OrbEmerald else OrbMagenta).copy(alpha = 0.18f),
                    border = BorderStroke(
                        1.dp,
                        (if (isSent) OrbEmerald else OrbMagenta).copy(alpha = 0.45f)
                    )
                ) {
                    Text(
                        text = item.status,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isSent) OrbEmerald else OrbMagenta,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = item.content,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                TextButton(onClick = onRequestSendSms) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = null,
                        tint = OrbCyan,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("SMS", color = OrbCyan)
                }
                TextButton(onClick = onRequestSendWhatsApp) {
                    Text("WhatsApp", color = OrbEmerald)
                }
                if (isSent) {
                    Icon(
                        imageVector = Icons.Rounded.MarkEmailRead,
                        contentDescription = "Sent",
                        tint = OrbEmerald,
                        modifier = Modifier.size(16.dp)
                    )
                }
                IconButton(onClick = onRequestDelete) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete draft",
                        tint = TextMuted
                    )
                }
            }
        }
    }
}
