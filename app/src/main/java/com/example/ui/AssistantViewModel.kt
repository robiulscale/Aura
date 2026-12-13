package com.example.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ai.ActionExecutionState
import com.example.ai.ActionParser
import com.example.ai.ActionType
import com.example.ai.AssistantTurnResult
import com.example.ai.GeminiAssistantRepository
import com.example.ai.ParsedAction
import com.example.assistant.MessageChannel
import com.example.assistant.PhoneAndMessageLauncher
import com.example.data.local.DraftMessageEntity
import com.example.data.local.PreferencesRepository
import com.example.data.local.SavedContactEntity
import com.example.data.local.WorkspaceRepository
import com.example.voice.AudioRecorderManager
import com.example.voice.AudioRecorderState
import com.example.voice.SpeechInputManager
import com.example.voice.SpeechInputState
import com.example.voice.SpeechOutputManager
import com.example.voice.VoiceLanguageMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private const val TAG = "AssistantViewModel"

class AssistantViewModel(
    appContext: Context,
    private val aiRepository: GeminiAssistantRepository,
    private val workspaceRepository: WorkspaceRepository,
    private val preferencesRepository: PreferencesRepository
) : ViewModel() {

    private val speechOutput = SpeechOutputManager(appContext)
    private val speechInput = SpeechInputManager(appContext) { transcript ->
        sendTextCommand(transcript)
    }
    private val audioRecorder = AudioRecorderManager(viewModelScope) { wavBytes ->
        sendAudioCommand(wavBytes)
    }

    private val messagesFlow = MutableStateFlow<List<ChatMessage>>(emptyList())
    private val isThinkingFlow = MutableStateFlow(false)
    private val selectedTabFlow = MutableStateFlow(WorkspaceTab.REMINDERS)
    private val micDeniedFlow = MutableStateFlow(false)
    private val infoBannerFlow = MutableStateFlow<String?>(null)
    private val directAiVoiceModeFlow = MutableStateFlow(false)

    private val workspaceDataFlow = combine(
        workspaceRepository.reminders,
        workspaceRepository.events,
        workspaceRepository.notes,
        workspaceRepository.drafts
    ) { reminders, events, notes, drafts ->
        WorkspaceSnapshot(reminders, events, notes, drafts)
    }

    private val voiceControlFlow = combine(
        preferencesRepository.voiceOutputEnabled,
        preferencesRepository.voiceLanguageMode,
        directAiVoiceModeFlow
    ) { voiceOut, langMode, directAi ->
        Triple(voiceOut, langMode, directAi)
    }

    private val controlFlagsFlow = combine(
        voiceControlFlow,
        selectedTabFlow,
        micDeniedFlow,
        infoBannerFlow
    ) { (voiceOut, langMode, directAi), tab, micDenied, banner ->
        ControlSnapshot(
            voiceOutputEnabled = voiceOut,
            voiceLanguageMode = langMode,
            selectedTab = tab,
            micPermissionDenied = micDenied,
            infoBanner = banner,
            isDirectAiVoiceMode = directAi
        )
    }

    private val inputStatusFlow = combine(
        speechInput.state,
        audioRecorder.state,
        speechOutput.isSpeaking,
        isThinkingFlow
    ) { speechState, recorderState, isSpeaking, isThinking ->
        InputStatusSnapshot(speechState, recorderState, isSpeaking, isThinking)
    }

    val uiState: StateFlow<AssistantUiState> = combine(
        messagesFlow,
        inputStatusFlow,
        workspaceDataFlow,
        controlFlagsFlow
    ) { messages, inputStatus, workspace, controls ->
        val speechState = inputStatus.speechState
        val recorderState = inputStatus.recorderState
        val isListening = speechState.isListening || recorderState.isRecording
        val rms = if (recorderState.isRecording) recorderState.rmsNormalized else speechState.rmsNormalized

        val status = when {
            isListening -> AssistantStatus.LISTENING
            inputStatus.isThinking -> AssistantStatus.THINKING
            inputStatus.isSpeaking -> AssistantStatus.SPEAKING
            else -> AssistantStatus.IDLE
        }

        val banner = recorderState.errorMessage ?: speechState.errorMessage ?: controls.infoBanner

        AssistantUiState(
            status = status,
            messages = messages,
            partialTranscript = speechState.partialTranscript,
            micRmsNormalized = rms,
            isVoiceOutputEnabled = controls.voiceOutputEnabled,
            voiceLanguageMode = controls.voiceLanguageMode,
            isDirectAiVoiceMode = controls.isDirectAiVoiceMode,
            suggestDirectAiVoice = speechState.suggestDirectAiVoice && !controls.isDirectAiVoiceMode,
            isSpeechRecognizerAvailable = speechState.isRecognizerAvailable,
            micPermissionDenied = controls.micPermissionDenied,
            bannerMessage = banner,
            reminders = workspace.reminders,
            events = workspace.events,
            notes = workspace.notes,
            drafts = workspace.drafts,
            selectedWorkspaceTab = controls.selectedTab
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AssistantUiState()
    )

    fun toggleVoiceOutput() {
        val next = !uiState.value.isVoiceOutputEnabled
        viewModelScope.launch {
            preferencesRepository.setVoiceOutputEnabled(next)
            if (!next) {
                speechOutput.stop()
            }
        }
    }

    fun cycleLanguageMode() {
        val next = uiState.value.voiceLanguageMode.next()
        viewModelScope.launch {
            preferencesRepository.setVoiceLanguageMode(next)
        }
    }

    fun enableDirectAiVoiceAndListen() {
        directAiVoiceModeFlow.value = true
        speechInput.clearError()
        audioRecorder.clearError()
        infoBannerFlow.value = null
        startListening()
    }

    fun toggleVoiceInputMode() {
        val next = !directAiVoiceModeFlow.value
        directAiVoiceModeFlow.value = next
        speechInput.cancelListening()
        audioRecorder.cancelRecording()
        speechInput.clearError()
        audioRecorder.clearError()
        infoBannerFlow.value = if (next) {
            "Direct AI Voice enabled: tap orb, speak in English or বাংলা, then tap orb to send."
        } else {
            "Live Speech-to-Text enabled."
        }
    }

    fun selectWorkspaceTab(tab: WorkspaceTab) {
        selectedTabFlow.value = tab
    }

    fun onMicPermissionResult(granted: Boolean) {
        micDeniedFlow.value = !granted
        if (granted) {
            infoBannerFlow.value = null
            startListening()
        } else {
            infoBannerFlow.value =
                "Microphone access was denied. You can type commands below or enable mic permission in Settings."
        }
    }

    fun startListening() {
        speechOutput.stop()
        speechInput.clearError()
        audioRecorder.clearError()
        infoBannerFlow.value = null

        val useDirectAi = directAiVoiceModeFlow.value || !speechInput.refreshAvailability()
        if (useDirectAi) {
            directAiVoiceModeFlow.value = true
            audioRecorder.startRecording()
        } else {
            speechInput.startListening(uiState.value.voiceLanguageMode)
        }
    }

    fun stopListening() {
        if (audioRecorder.state.value.isRecording) {
            audioRecorder.stopRecording()
        } else {
            speechInput.stopListening()
        }
    }

    fun dismissBanner() {
        speechInput.clearError()
        audioRecorder.clearError()
        infoBannerFlow.value = null
    }

    fun sendTextCommand(rawText: String) {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty() || isThinkingFlow.value) return

        speechOutput.stop()
        speechInput.clearError()
        audioRecorder.clearError()
        infoBannerFlow.value = null

        val userMsg = ChatMessage(isUser = true, text = trimmed)
        messagesFlow.update { it + userMsg }

        viewModelScope.launch {
            isThinkingFlow.value = true
            try {
                val summary = buildWorkspaceSummary()
                val turnResult = aiRepository.sendCommand(trimmed, summary)
                handleAiTurnSuccess(turnResult)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI request timed out", e)
                appendErrorMessage("The assistant took too long to respond. Please check your connection and try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI request failed", e)
                appendErrorMessage(
                    e.localizedMessage ?: "Unable to reach Aura right now. Please try again."
                )
            } finally {
                isThinkingFlow.value = false
            }
        }
    }

    private fun sendAudioCommand(wavBytes: ByteArray) {
        if (isThinkingFlow.value) return

        viewModelScope.launch {
            isThinkingFlow.value = true
            try {
                val summary = buildWorkspaceSummary()
                val langHint = uiState.value.voiceLanguageMode.displayName
                val turnResult = aiRepository.sendAudioCommand(wavBytes, summary, langHint)
                val spokenText = turnResult.transcript.ifBlank { "Voice command" }
                messagesFlow.update { it + ChatMessage(isUser = true, text = spokenText) }
                handleAiTurnSuccess(turnResult)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI audio request timed out", e)
                appendErrorMessage("Voice processing timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI audio request failed", e)
                appendErrorMessage(
                    e.localizedMessage ?: "Unable to process voice audio right now."
                )
            } finally {
                isThinkingFlow.value = false
            }
        }
    }

    private suspend fun handleAiTurnSuccess(turnResult: AssistantTurnResult) {
        var action = turnResult.action
        if ((action.type == ActionType.CALL_CONTACT || action.type == ActionType.DRAFT_MESSAGE) &&
            action.phoneNumber.isBlank() &&
            action.target.isNotBlank()
        ) {
            val savedPhone = workspaceRepository.resolvePhoneNumber(action.target)
            if (savedPhone.isNotBlank()) {
                action = action.copy(phoneNumber = savedPhone)
            }
        }

        val (executionState, detail) = processInitialAction(action)
        val assistantMsg = ChatMessage(
            isUser = false,
            text = turnResult.reply,
            action = if (action.isActionable) action else null,
            actionState = executionState,
            executionDetail = detail
        )
        messagesFlow.update { it + assistantMsg }

        if (uiState.value.isVoiceOutputEnabled) {
            speechOutput.speak(turnResult.reply, uiState.value.voiceLanguageMode)
        }
    }

    private suspend fun processInitialAction(action: ParsedAction): Pair<ActionExecutionState, String> {
        if (!action.isActionable) {
            return ActionExecutionState.NONE to ""
        }

        if (action.shouldRequireConfirmation()) {
            val detail = when (action.type) {
                ActionType.DRAFT_MESSAGE -> {
                    if (action.phoneNumber.isNotBlank()) {
                        "Ready to open SMS or WhatsApp for ${action.phoneNumber}."
                    } else {
                        "Pick a contact or confirm to open SMS / WhatsApp."
                    }
                }
                ActionType.CALL_CONTACT -> {
                    if (action.phoneNumber.isNotBlank()) {
                        "Confirm to open Phone Dialer for ${action.phoneNumber}."
                    } else {
                        "Pick a contact or confirm to open Phone Dialer."
                    }
                }
                ActionType.DELETE_ITEM -> "Confirm to remove matching item from workspace."
                else -> "Awaiting your confirmation."
            }
            return ActionExecutionState.PENDING_CONFIRMATION to detail
        }

        return when (action.type) {
            ActionType.SET_REMINDER -> {
                workspaceRepository.addReminder(action.title, action.dateTime)
                selectedTabFlow.value = WorkspaceTab.REMINDERS
                ActionExecutionState.AUTO_EXECUTED to "Saved to Reminders"
            }
            ActionType.CREATE_EVENT -> {
                workspaceRepository.addEvent(action.title, action.dateTime, action.target)
                selectedTabFlow.value = WorkspaceTab.EVENTS
                ActionExecutionState.AUTO_EXECUTED to "Added to Events"
            }
            ActionType.CREATE_NOTE -> {
                workspaceRepository.addNote(action.title, action.content)
                selectedTabFlow.value = WorkspaceTab.NOTES
                ActionExecutionState.AUTO_EXECUTED to "Saved to Notes"
            }
            ActionType.OPEN_APP_OR_LINK -> {
                ActionExecutionState.AUTO_EXECUTED to "Ready to open ${action.target.ifBlank { "link" }}"
            }
            ActionType.SEARCH_INFO -> {
                ActionExecutionState.AUTO_EXECUTED to "Web search ready"
            }
            ActionType.DRAFT_MESSAGE,
            ActionType.CALL_CONTACT,
            ActionType.DELETE_ITEM,
            ActionType.NONE -> ActionExecutionState.NONE to ""
        }
    }

    fun assignContactToMessage(messageId: String, displayName: String, rawPhoneNumber: String) {
        val cleanPhone = ActionParser.normalizePhone(rawPhoneNumber).ifBlank { rawPhoneNumber.trim() }
        if (cleanPhone.isEmpty()) return

        val currentAction = messagesFlow.value.firstOrNull { it.id == messageId }?.action
        val aliasToSave = currentAction?.target?.takeIf { it.isNotBlank() } ?: displayName

        viewModelScope.launch {
            workspaceRepository.rememberContact(
                alias = aliasToSave,
                displayName = displayName,
                phoneNumber = cleanPhone
            )
            messagesFlow.update { list ->
                list.map { msg ->
                    if (msg.id == messageId && msg.action != null) {
                        msg.copy(
                            action = msg.action.copy(
                                phoneNumber = cleanPhone,
                                target = msg.action.target.ifBlank { displayName }
                            ),
                            executionDetail = "Selected $displayName ($cleanPhone)"
                        )
                    } else {
                        msg
                    }
                }
            }
        }
    }

    fun confirmMessageAction(
        context: Context,
        messageId: String,
        channel: MessageChannel = MessageChannel.SMS
    ) {
        val targetMsg = messagesFlow.value.firstOrNull { it.id == messageId } ?: return
        val action = targetMsg.action ?: return
        if (targetMsg.actionState != ActionExecutionState.PENDING_CONFIRMATION) return

        viewModelScope.launch {
            val detail = when (action.type) {
                ActionType.CALL_CONTACT -> {
                    val number = action.phoneNumber.ifBlank {
                        ActionParser.normalizePhone(action.target)
                    }
                    val result = PhoneAndMessageLauncher.dialPhoneNumber(context, number)
                    result.fold(
                        onSuccess = { it },
                        onFailure = { err ->
                            infoBannerFlow.value = err.message
                            err.message ?: "Dialer unavailable"
                        }
                    )
                }
                ActionType.DRAFT_MESSAGE -> {
                    val number = action.phoneNumber.ifBlank {
                        ActionParser.normalizePhone(action.target)
                    }
                    workspaceRepository.saveDraft(
                        recipient = action.target,
                        phoneNumber = number,
                        content = action.content,
                        markAsSent = true
                    )
                    selectedTabFlow.value = WorkspaceTab.DRAFTS
                    val result = when (channel) {
                        MessageChannel.SMS -> PhoneAndMessageLauncher.sendSms(context, number, action.content)
                        MessageChannel.WHATSAPP -> PhoneAndMessageLauncher.sendWhatsApp(context, number, action.content)
                    }
                    result.fold(
                        onSuccess = { it },
                        onFailure = { err ->
                            infoBannerFlow.value = err.message
                            "Saved to Drafts (${err.message ?: "messaging app unavailable"})"
                        }
                    )
                }
                ActionType.DELETE_ITEM -> {
                    val count = workspaceRepository.deleteMatchingItem(
                        keyword = action.title.ifBlank { action.content },
                        categoryHint = action.target
                    )
                    if (count > 0) "Deleted $count matching item(s)" else "No matching item found to delete"
                }
                else -> "Confirmed"
            }
            messagesFlow.update { list ->
                list.map { msg ->
                    if (msg.id == messageId) {
                        msg.copy(
                            actionState = ActionExecutionState.CONFIRMED,
                            executionDetail = detail
                        )
                    } else {
                        msg
                    }
                }
            }
        }
    }

    fun cancelMessageAction(messageId: String) {
        val targetMsg = messagesFlow.value.firstOrNull { it.id == messageId } ?: return
        val action = targetMsg.action ?: return
        if (targetMsg.actionState != ActionExecutionState.PENDING_CONFIRMATION) return

        viewModelScope.launch {
            val detail = if (action.type == ActionType.DRAFT_MESSAGE) {
                workspaceRepository.saveDraft(
                    recipient = action.target,
                    phoneNumber = action.phoneNumber,
                    content = action.content,
                    markAsSent = false
                )
                selectedTabFlow.value = WorkspaceTab.DRAFTS
                "Saved as unsent draft"
            } else {
                "Action cancelled"
            }

            messagesFlow.update { list ->
                list.map { msg ->
                    if (msg.id == messageId) {
                        msg.copy(
                            actionState = ActionExecutionState.CANCELLED,
                            executionDetail = detail
                        )
                    } else {
                        msg
                    }
                }
            }
        }
    }

    fun launchActionIntent(context: Context, action: ParsedAction) {
        try {
            val uriString = when (action.type) {
                ActionType.SEARCH_INFO -> {
                    val query = action.content.ifBlank { action.title }
                    "https://www.google.com/search?q=${Uri.encode(query)}"
                }
                ActionType.OPEN_APP_OR_LINK -> {
                    resolveTargetUrl(action.target)
                }
                else -> return
            }
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(uriString)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to launch external intent", e)
            infoBannerFlow.value = "No compatible browser or app found for \"${action.target}\"."
        }
    }

    private fun resolveTargetUrl(rawTarget: String): String {
        val target = rawTarget.trim()
        if (target.startsWith("http://", ignoreCase = true) ||
            target.startsWith("https://", ignoreCase = true)
        ) {
            return target
        }
        return when (target.lowercase()) {
            "youtube" -> "https://www.youtube.com"
            "gmail" -> "https://mail.google.com"
            "maps", "google maps" -> "https://maps.google.com"
            "calendar", "google calendar" -> "https://calendar.google.com"
            "drive", "google drive" -> "https://drive.google.com"
            else -> if (target.contains('.') && !target.contains(' ')) {
                "https://$target"
            } else {
                "https://www.google.com/search?q=${Uri.encode(target)}"
            }
        }
    }

    fun toggleReminderCompleted(id: Long, completed: Boolean) {
        viewModelScope.launch {
            workspaceRepository.toggleReminder(id, completed)
        }
    }

    fun deleteReminder(id: Long) {
        viewModelScope.launch { workspaceRepository.deleteReminder(id) }
    }

    fun deleteEvent(id: Long) {
        viewModelScope.launch { workspaceRepository.deleteEvent(id) }
    }

    fun deleteNote(id: Long) {
        viewModelScope.launch { workspaceRepository.deleteNote(id) }
    }

    fun sendDraft(context: Context, draft: DraftMessageEntity, channel: MessageChannel = MessageChannel.SMS) {
        viewModelScope.launch {
            val number = draft.phoneNumber.ifBlank {
                workspaceRepository.resolvePhoneNumber(draft.recipient)
            }
            val result = when (channel) {
                MessageChannel.SMS -> PhoneAndMessageLauncher.sendSms(context, number, draft.content)
                MessageChannel.WHATSAPP -> PhoneAndMessageLauncher.sendWhatsApp(context, number, draft.content)
            }
            result.onFailure { err ->
                infoBannerFlow.value = err.message
            }
            workspaceRepository.markDraftSent(draft.id)
        }
    }

    fun deleteDraft(id: Long) {
        viewModelScope.launch { workspaceRepository.deleteDraft(id) }
    }

    fun clearConversation() {
        speechOutput.stop()
        speechInput.cancelListening()
        audioRecorder.cancelRecording()
        aiRepository.clearHistory()
        messagesFlow.value = emptyList()
        infoBannerFlow.value = null
    }

    private fun appendErrorMessage(message: String) {
        messagesFlow.update {
            it + ChatMessage(
                isUser = false,
                text = message,
                isError = true
            )
        }
    }

    private suspend fun buildWorkspaceSummary(): String {
        val state = uiState.value
        val parts = mutableListOf<String>()
        if (state.reminders.isNotEmpty()) {
            parts.add("Reminders: " + state.reminders.take(5).joinToString { "${it.title} (${it.dateTimeText})" })
        }
        if (state.events.isNotEmpty()) {
            parts.add("Events: " + state.events.take(5).joinToString { "${it.title} (${it.dateTimeText})" })
        }
        if (state.notes.isNotEmpty()) {
            parts.add("Notes: " + state.notes.take(5).joinToString { it.title })
        }
        if (state.drafts.isNotEmpty()) {
            parts.add("Drafts: " + state.drafts.take(5).joinToString { "To ${it.recipient}: ${it.content}" })
        }
        val contacts: List<SavedContactEntity> = workspaceRepository.savedContacts.first()
        if (contacts.isNotEmpty()) {
            parts.add("Known contacts: " + contacts.take(8).joinToString { "${it.alias}=${it.phoneNumber}" })
        }
        return parts.joinToString(" | ")
    }

    override fun onCleared() {
        super.onCleared()
        speechInput.destroy()
        audioRecorder.cancelRecording()
        speechOutput.shutdown()
    }

    private data class WorkspaceSnapshot(
        val reminders: List<com.example.data.local.ReminderEntity>,
        val events: List<com.example.data.local.EventEntity>,
        val notes: List<com.example.data.local.NoteEntity>,
        val drafts: List<DraftMessageEntity>
    )

    private data class InputStatusSnapshot(
        val speechState: SpeechInputState,
        val recorderState: AudioRecorderState,
        val isSpeaking: Boolean,
        val isThinking: Boolean
    )

    private data class ControlSnapshot(
        val voiceOutputEnabled: Boolean,
        val voiceLanguageMode: VoiceLanguageMode,
        val selectedTab: WorkspaceTab,
        val micPermissionDenied: Boolean,
        val infoBanner: String?,
        val isDirectAiVoiceMode: Boolean
    )
}

class AssistantViewModelFactory(
    private val appContext: Context,
    private val aiRepository: GeminiAssistantRepository,
    private val workspaceRepository: WorkspaceRepository,
    private val preferencesRepository: PreferencesRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(AssistantViewModel::class.java)) {
            return AssistantViewModel(
                appContext = appContext.applicationContext,
                aiRepository = aiRepository,
                workspaceRepository = workspaceRepository,
                preferencesRepository = preferencesRepository
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
