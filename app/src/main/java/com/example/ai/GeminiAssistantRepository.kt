package com.example.ai

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val TAG = "GeminiAssistantRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

class GeminiAssistantRepository {

    private val actionSchema: Schema by lazy {
        Schema.obj(
            properties = mapOf(
                "transcript" to Schema.string(
                    description = "When audio is provided, exact transcription of what the user said in English or Bengali; empty for text input."
                ),
                "reply" to Schema.string(
                    description = "Concise, natural spoken reply in the user's language (English, Bengali, or mixed) with no markdown symbols or emojis."
                ),
                "action" to Schema.obj(
                    properties = mapOf(
                        "type" to Schema.enumeration(
                            values = listOf(
                                "SET_REMINDER",
                                "CREATE_EVENT",
                                "CREATE_NOTE",
                                "OPEN_APP_OR_LINK",
                                "SEARCH_INFO",
                                "DRAFT_MESSAGE",
                                "CALL_CONTACT",
                                "DELETE_ITEM",
                                "NONE"
                            ),
                            description = "Structured action type matching the user's intent, or NONE for general Q&A/conversation."
                        ),
                        "title" to Schema.string(
                            description = "Concise title for reminder, event, note, or item to delete."
                        ),
                        "content" to Schema.string(
                            description = "Body text for note, message text for DRAFT_MESSAGE, or search query for SEARCH_INFO."
                        ),
                        "datetime" to Schema.string(
                            description = "Date and time text for reminder or event."
                        ),
                        "target" to Schema.string(
                            description = "Recipient name/number for DRAFT_MESSAGE or CALL_CONTACT, URL or app name for OPEN_APP_OR_LINK, location/attendee for CREATE_EVENT, or item type for DELETE_ITEM."
                        ),
                        "phoneNumber" to Schema.string(
                            description = "Phone number if spoken/typed or known from saved contacts context for CALL_CONTACT or DRAFT_MESSAGE."
                        ),
                        "requiresConfirmation" to Schema.boolean(
                            description = "Set true for DRAFT_MESSAGE, CALL_CONTACT, DELETE_ITEM, or any high-impact action needing confirmation before sending/calling/deleting."
                        )
                    ),
                    optionalProperties = listOf(
                        "title",
                        "content",
                        "datetime",
                        "target",
                        "phoneNumber",
                        "requiresConfirmation"
                    )
                )
            ),
            optionalProperties = listOf("transcript")
        )
    }

    private fun buildSystemInstruction(): Content = content {
        text(
            """
            You are Aura, a warm, intelligent, Siri-style personal AI assistant fluent in English, Bengali (বাংলা), and natural Banglish.
            Rules:
            1. Reply concisely (1-3 natural sentences) in the same language the user used (Bengali script for Bengali input, English for English input).
            2. Keep "reply" completely clean for text-to-speech: NO markdown (**bold**, *italics*, lists, code blocks), NO JSON, and NO emojis.
            3. If an audio clip is attached, transcribe the user's speech accurately into "transcript" (using Bengali script for Bengali speech or Latin for English speech), then reply and extract the action.
            4. Always classify the request into one structured action:
               - SET_REMINDER: user wants to be reminded about something (populate title, datetime).
               - CREATE_EVENT: user wants to schedule a meeting/event/appointment (populate title, datetime, optional target).
               - CREATE_NOTE: user wants to save/write a note or list (populate title, content).
               - OPEN_APP_OR_LINK: user wants to open a website, URL, or app (populate target with URL or app name like YouTube, Gmail, Maps, Settings).
               - SEARCH_INFO: user explicitly asks to search/look up live info on the web (populate content with the search query).
               - DRAFT_MESSAGE: user wants to draft or send a message/SMS/WhatsApp to someone (populate target recipient, optional phoneNumber, content message body, and set requiresConfirmation = true).
               - CALL_CONTACT: user wants to call or dial someone or a phone number (populate target contact name or number, optional phoneNumber, and set requiresConfirmation = true).
               - DELETE_ITEM: user wants to delete/remove an existing reminder, event, note, or draft (populate title with item name or keyword, target with type, and set requiresConfirmation = true).
               - NONE: general questions, knowledge answers, greetings, translations, or casual chat.
            5. For DRAFT_MESSAGE, CALL_CONTACT, and DELETE_ITEM, ask the user in "reply" to confirm before executing.
            """.trimIndent()
        )
    }

    private fun createConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = actionSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = createConfig(ThinkingLevel.LOW),
            systemInstruction = buildSystemInstruction()
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = createConfig(ThinkingLevel.MINIMAL),
            systemInstruction = buildSystemInstruction()
        )
    }

    private val chatHistory = mutableListOf<Content>()

    fun clearHistory() {
        chatHistory.clear()
    }

    suspend fun sendCommand(
        userMessage: String,
        workspaceSummary: String
    ): AssistantTurnResult {
        val nowString = SimpleDateFormat("EEE, MMM d yyyy h:mm a", Locale.getDefault())
            .format(Date())

        val contextualPrompt = buildString {
            append("[Current time: $nowString]\n")
            if (workspaceSummary.isNotBlank()) {
                append("[Saved workspace context: $workspaceSummary]\n")
            }
            append("User command: $userMessage")
        }

        val jsonText = runWithFallback { model ->
            val chat = model.startChat(history = chatHistory.toList())
            val buffer = StringBuilder()
            chat.sendMessageStream(contextualPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonText.isBlank()) {
            throw IllegalStateException("Assistant returned an empty response.")
        }

        val parsed = ActionParser.parseStructuredResponse(jsonText)
        recordTurn(userMessage, jsonText)
        return parsed
    }

    suspend fun sendAudioCommand(
        wavBytes: ByteArray,
        workspaceSummary: String,
        languageHint: String
    ): AssistantTurnResult {
        val nowString = SimpleDateFormat("EEE, MMM d yyyy h:mm a", Locale.getDefault())
            .format(Date())

        val promptText = buildString {
            append("[Current time: $nowString]\n")
            append("[Preferred voice language hint: $languageHint]\n")
            if (workspaceSummary.isNotBlank()) {
                append("[Saved workspace context: $workspaceSummary]\n")
            }
            append("Listen to the attached voice command, transcribe it into 'transcript', reply naturally, and extract the structured action.")
        }

        val audioContent = content("user") {
            inlineData(wavBytes, "audio/wav")
            text(promptText)
        }

        val jsonText = runWithFallback { model ->
            val chat = model.startChat(history = chatHistory.toList())
            val buffer = StringBuilder()
            chat.sendMessageStream(audioContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (jsonText.isBlank()) {
            throw IllegalStateException("Assistant returned an empty response.")
        }

        val parsed = ActionParser.parseStructuredResponse(jsonText)
        val spokenText = parsed.transcript.ifBlank { "(Voice command)" }
        recordTurn(spokenText, jsonText)
        return parsed
    }

    private fun recordTurn(userText: String, jsonText: String) {
        chatHistory.add(content("user") { text(userText) })
        chatHistory.add(content("model") { text(jsonText) })
        if (chatHistory.size > 24) {
            val excess = chatHistory.size - 24
            repeat(excess) { chatHistory.removeAt(0) }
        }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }
}
