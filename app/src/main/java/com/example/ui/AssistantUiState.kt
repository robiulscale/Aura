package com.example.ui

import com.example.ai.ActionExecutionState
import com.example.ai.ParsedAction
import com.example.data.local.DraftMessageEntity
import com.example.data.local.EventEntity
import com.example.data.local.NoteEntity
import com.example.data.local.ReminderEntity
import com.example.voice.VoiceLanguageMode
import java.util.UUID

enum class AssistantStatus(val label: String) {
    IDLE("Idle"),
    LISTENING("Listening"),
    THINKING("Thinking"),
    SPEAKING("Speaking")
}

enum class WorkspaceTab(val label: String) {
    REMINDERS("Reminders"),
    EVENTS("Events"),
    NOTES("Notes"),
    DRAFTS("Drafts")
}

data class ChatMessage(
    val id: String = UUID.randomUUID().toString(),
    val isUser: Boolean,
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val action: ParsedAction? = null,
    val actionState: ActionExecutionState = ActionExecutionState.NONE,
    val executionDetail: String = "",
    val isError: Boolean = false
)

data class AssistantUiState(
    val status: AssistantStatus = AssistantStatus.IDLE,
    val messages: List<ChatMessage> = emptyList(),
    val partialTranscript: String = "",
    val micRmsNormalized: Float = 0f,
    val isVoiceOutputEnabled: Boolean = true,
    val voiceLanguageMode: VoiceLanguageMode = VoiceLanguageMode.AUTO,
    val isDirectAiVoiceMode: Boolean = false,
    val suggestDirectAiVoice: Boolean = false,
    val isSpeechRecognizerAvailable: Boolean = true,
    val micPermissionDenied: Boolean = false,
    val bannerMessage: String? = null,
    val reminders: List<ReminderEntity> = emptyList(),
    val events: List<EventEntity> = emptyList(),
    val notes: List<NoteEntity> = emptyList(),
    val drafts: List<DraftMessageEntity> = emptyList(),
    val selectedWorkspaceTab: WorkspaceTab = WorkspaceTab.REMINDERS
) {
    val totalWorkspaceCount: Int
        get() = reminders.size + events.size + notes.size + drafts.size
}
