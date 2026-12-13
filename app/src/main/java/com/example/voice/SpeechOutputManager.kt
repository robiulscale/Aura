package com.example.voice

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

private const val TAG = "SpeechOutputManager"

class SpeechOutputManager(context: Context) : TextToSpeech.OnInitListener {

    private val tts: TextToSpeech = TextToSpeech(context.applicationContext, this)
    private var isInitialized = false

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            isInitialized = true
            tts.setSpeechRate(1.02f)
            tts.setPitch(1.0f)
            tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    _isSpeaking.value = true
                }

                override fun onDone(utteranceId: String?) {
                    _isSpeaking.value = false
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    _isSpeaking.value = false
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    Log.w(TAG, "TTS utterance error code=$errorCode")
                    _isSpeaking.value = false
                }
            })
        } else {
            Log.e(TAG, "TextToSpeech init failed with status=$status")
        }
    }

    fun speak(rawText: String, languageMode: VoiceLanguageMode) {
        if (!isInitialized) return
        val cleaned = cleanTextForSpeech(rawText)
        if (cleaned.isBlank()) return

        val preferredLocale = resolveSpokenLocale(cleaned, languageMode)
        applyBestSupportedLocale(preferredLocale)

        val utteranceId = UUID.randomUUID().toString()
        _isSpeaking.value = true
        val result = tts.speak(cleaned, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
        if (result == TextToSpeech.ERROR) {
            _isSpeaking.value = false
            Log.e(TAG, "TextToSpeech.speak returned ERROR")
        }
    }

    fun stop() {
        if (!isInitialized) return
        tts.stop()
        _isSpeaking.value = false
    }

    fun shutdown() {
        try {
            tts.stop()
            tts.shutdown()
        } catch (e: Exception) {
            Log.w(TAG, "Error shutting down TTS", e)
        }
        _isSpeaking.value = false
    }

    private fun resolveSpokenLocale(text: String, mode: VoiceLanguageMode): Locale {
        return when {
            containsBengaliScript(text) -> Locale.forLanguageTag("bn-BD")
            mode == VoiceLanguageMode.BENGALI_BD -> Locale.forLanguageTag("bn-BD")
            else -> Locale.US
        }
    }

    private fun applyBestSupportedLocale(preferred: Locale) {
        val candidates = if (preferred.language == "bn") {
            listOf(
                Locale.forLanguageTag("bn-BD"),
                Locale.forLanguageTag("bn-IN"),
                Locale.forLanguageTag("bn"),
                Locale.US
            )
        } else {
            listOf(Locale.US, Locale.ENGLISH)
        }

        for (candidate in candidates) {
            val availability = tts.isLanguageAvailable(candidate)
            if (availability >= TextToSpeech.LANG_AVAILABLE) {
                tts.language = candidate
                return
            }
        }
    }

    companion object {
        private val CODE_FENCE_REGEX = Regex("```[\\s\\S]*?```")
        private val INLINE_JSON_REGEX = Regex("\\{[\\s\\S]*?\"action\"[\\s\\S]*?\\}")
        private val MARKDOWN_LINK_REGEX = Regex("\\[([^\\]]+)\\]\\(([^)]+)\\)")
        private val URL_REGEX = Regex("https?://\\S+")
        private val MARKDOWN_SYMBOLS_REGEX = Regex("[*_`~#|>]+")
        private val WHITESPACE_REGEX = Regex("\\s+")

        fun cleanTextForSpeech(raw: String): String {
            return raw
                .replace(CODE_FENCE_REGEX, " ")
                .replace(INLINE_JSON_REGEX, " ")
                .replace(MARKDOWN_LINK_REGEX, "$1")
                .replace(URL_REGEX, "")
                .replace(MARKDOWN_SYMBOLS_REGEX, "")
                .replace(WHITESPACE_REGEX, " ")
                .trim()
        }
    }
}
