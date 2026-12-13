package com.example.ui

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.ContactsContract
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.assistant.PhoneAndMessageLauncher
import com.example.ui.components.AssistantSetupDialog
import com.example.ui.components.AuraHeader
import com.example.ui.components.CommandBar
import com.example.ui.components.ConversationList
import com.example.ui.components.GlassCard
import com.example.ui.components.SiriVoiceOrb
import com.example.ui.components.WorkspacePanel
import com.example.ui.theme.DeepCosmic
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.OrbCyan
import com.example.ui.theme.OrbMagenta
import com.example.ui.theme.OrbViolet
import com.example.ui.theme.VoidBackground

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuraScreen(
    viewModel: AssistantViewModel,
    autoListenToken: Int = 0,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var inputText by rememberSaveable { mutableStateOf("") }
    var showWorkspaceSheet by rememberSaveable { mutableStateOf(false) }
    var showAssistantSetup by rememberSaveable { mutableStateOf(false) }
    var handledAutoListenToken by rememberSaveable { mutableIntStateOf(0) }
    var pendingContactMessageId by rememberSaveable { mutableStateOf<String?>(null) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        viewModel.onMicPermissionResult(granted)
    }

    val contactPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val msgId = pendingContactMessageId
        pendingContactMessageId = null
        if (result.resultCode == Activity.RESULT_OK && msgId != null) {
            result.data?.data?.let { uri ->
                val picked = PhoneAndMessageLauncher.extractPickedPhone(context, uri)
                if (picked != null) {
                    viewModel.assignContactToMessage(
                        messageId = msgId,
                        displayName = picked.displayName,
                        rawPhoneNumber = picked.phoneNumber
                    )
                }
            }
        }
    }

    val launchContactPicker: (String) -> Unit = { messageId ->
        pendingContactMessageId = messageId
        val intent = Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)
        try {
            contactPickerLauncher.launch(intent)
        } catch (_: Exception) {
            pendingContactMessageId = null
        }
    }

    val startVoiceCapture: () -> Unit = {
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (hasPermission) {
            viewModel.startListening()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    val handleVoiceTrigger: () -> Unit = {
        if (state.status == AssistantStatus.LISTENING) {
            viewModel.stopListening()
        } else {
            startVoiceCapture()
        }
    }

    LaunchedEffect(autoListenToken) {
        if (autoListenToken > handledAutoListenToken) {
            handledAutoListenToken = autoListenToken
            startVoiceCapture()
        }
    }

    if (showWorkspaceSheet) {
        BackHandler {
            showWorkspaceSheet = false
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(VoidBackground)
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        OrbViolet.copy(alpha = 0.22f),
                        DeepCosmic.copy(alpha = 0.7f),
                        VoidBackground
                    ),
                    center = Offset(300f, 220f),
                    radius = 900f
                )
            )
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        OrbCyan.copy(alpha = 0.14f),
                        OrbMagenta.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = Offset(820f, 1100f),
                    radius = 850f
                )
            )
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            val isExpandedLayout = maxWidth >= 840.dp
            val compactOrbSize = if (maxHeight < 640.dp) 96.dp else 118.dp

            if (isExpandedLayout) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(0.62f)
                            .fillMaxHeight()
                    ) {
                        AuraHeader(
                            status = state.status,
                            isVoiceOutputEnabled = state.isVoiceOutputEnabled,
                            languageMode = state.voiceLanguageMode,
                            workspaceCount = state.totalWorkspaceCount,
                            showWorkspaceButton = false,
                            onToggleVoiceOutput = viewModel::toggleVoiceOutput,
                            onCycleLanguage = viewModel::cycleLanguageMode,
                            onOpenWorkspace = {},
                            onOpenAssistantSetup = { showAssistantSetup = true },
                            onClearChat = viewModel::clearConversation,
                            modifier = Modifier.widthIn(max = 720.dp)
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        ConversationList(
                            messages = state.messages,
                            onConfirmAction = { msgId, channel ->
                                viewModel.confirmMessageAction(context, msgId, channel)
                            },
                            onCancelAction = viewModel::cancelMessageAction,
                            onPickContact = launchContactPicker,
                            onLaunchIntent = { action ->
                                viewModel.launchActionIntent(context, action)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .widthIn(max = 720.dp)
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        SiriVoiceOrb(
                            status = state.status,
                            rmsNormalized = state.micRmsNormalized,
                            partialTranscript = state.partialTranscript,
                            isDirectAiVoiceMode = state.isDirectAiVoiceMode,
                            onClick = handleVoiceTrigger,
                            orbSize = 118.dp
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        CommandBar(
                            inputText = inputText,
                            onInputChange = { inputText = it },
                            status = state.status,
                            bannerMessage = state.bannerMessage,
                            suggestDirectAiVoice = state.suggestDirectAiVoice,
                            isDirectAiVoiceMode = state.isDirectAiVoiceMode,
                            onDismissBanner = viewModel::dismissBanner,
                            onEnableDirectAiVoice = viewModel::enableDirectAiVoiceAndListen,
                            onToggleVoiceInputMode = viewModel::toggleVoiceInputMode,
                            onSendClick = {
                                val text = inputText
                                inputText = ""
                                viewModel.sendTextCommand(text)
                            },
                            onMicClick = handleVoiceTrigger,
                            onQuickPromptClick = { prompt ->
                                viewModel.sendTextCommand(prompt)
                            },
                            modifier = Modifier.widthIn(max = 720.dp)
                        )
                    }

                    GlassCard(
                        shape = RoundedCornerShape(26.dp),
                        containerColor = GlassSurface,
                        modifier = Modifier
                            .weight(0.38f)
                            .fillMaxHeight()
                    ) {
                        WorkspacePanel(
                            selectedTab = state.selectedWorkspaceTab,
                            reminders = state.reminders,
                            events = state.events,
                            notes = state.notes,
                            drafts = state.drafts,
                            onSelectTab = viewModel::selectWorkspaceTab,
                            onToggleReminder = viewModel::toggleReminderCompleted,
                            onDeleteReminder = viewModel::deleteReminder,
                            onDeleteEvent = viewModel::deleteEvent,
                            onDeleteNote = viewModel::deleteNote,
                            onSendDraft = { draft, channel ->
                                viewModel.sendDraft(context, draft, channel)
                            },
                            onDeleteDraft = viewModel::deleteDraft
                        )
                    }
                }
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxSize()
                ) {
                    AuraHeader(
                        status = state.status,
                        isVoiceOutputEnabled = state.isVoiceOutputEnabled,
                        languageMode = state.voiceLanguageMode,
                        workspaceCount = state.totalWorkspaceCount,
                        showWorkspaceButton = true,
                        onToggleVoiceOutput = viewModel::toggleVoiceOutput,
                        onCycleLanguage = viewModel::cycleLanguageMode,
                        onOpenWorkspace = { showWorkspaceSheet = true },
                        onOpenAssistantSetup = { showAssistantSetup = true },
                        onClearChat = viewModel::clearConversation,
                        modifier = Modifier.widthIn(max = 600.dp)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    ConversationList(
                        messages = state.messages,
                        onConfirmAction = { msgId, channel ->
                            viewModel.confirmMessageAction(context, msgId, channel)
                        },
                        onCancelAction = viewModel::cancelMessageAction,
                        onPickContact = launchContactPicker,
                        onLaunchIntent = { action ->
                            viewModel.launchActionIntent(context, action)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .widthIn(max = 600.dp)
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    SiriVoiceOrb(
                        status = state.status,
                        rmsNormalized = state.micRmsNormalized,
                        partialTranscript = state.partialTranscript,
                        isDirectAiVoiceMode = state.isDirectAiVoiceMode,
                        onClick = handleVoiceTrigger,
                        orbSize = compactOrbSize
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    CommandBar(
                        inputText = inputText,
                        onInputChange = { inputText = it },
                        status = state.status,
                        bannerMessage = state.bannerMessage,
                        suggestDirectAiVoice = state.suggestDirectAiVoice,
                        isDirectAiVoiceMode = state.isDirectAiVoiceMode,
                        onDismissBanner = viewModel::dismissBanner,
                        onEnableDirectAiVoice = viewModel::enableDirectAiVoiceAndListen,
                        onToggleVoiceInputMode = viewModel::toggleVoiceInputMode,
                        onSendClick = {
                            val text = inputText
                            inputText = ""
                            viewModel.sendTextCommand(text)
                        },
                        onMicClick = handleVoiceTrigger,
                        onQuickPromptClick = { prompt ->
                            viewModel.sendTextCommand(prompt)
                        },
                        modifier = Modifier.widthIn(max = 600.dp)
                    )
                }
            }
        }

        if (showWorkspaceSheet) {
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            ModalBottomSheet(
                onDismissRequest = { showWorkspaceSheet = false },
                sheetState = sheetState,
                containerColor = DeepCosmic,
                contentWindowInsets = { WindowInsets(0) }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(480.dp)
                        .navigationBarsPadding()
                ) {
                    WorkspacePanel(
                        selectedTab = state.selectedWorkspaceTab,
                        reminders = state.reminders,
                        events = state.events,
                        notes = state.notes,
                        drafts = state.drafts,
                        onSelectTab = viewModel::selectWorkspaceTab,
                        onToggleReminder = viewModel::toggleReminderCompleted,
                        onDeleteReminder = viewModel::deleteReminder,
                        onDeleteEvent = viewModel::deleteEvent,
                        onDeleteNote = viewModel::deleteNote,
                        onSendDraft = { draft, channel ->
                            viewModel.sendDraft(context, draft, channel)
                        },
                        onDeleteDraft = viewModel::deleteDraft
                    )
                }
            }
        }

        if (showAssistantSetup) {
            AssistantSetupDialog(onDismiss = { showAssistantSetup = false })
        }
    }
}
