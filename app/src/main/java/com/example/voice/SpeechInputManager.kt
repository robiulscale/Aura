package com.example.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

private const val TAG = "SpeechInputManager"

data class SpeechInputState(
    val isListening: Boolean = false,
    val partialTranscript: String = "",
    val rmsNormalized: Float = 0f,
    val errorMessage: String? = null,
    val isRecognizerAvailable: Boolean = true,
    val suggestDirectAiVoice: Boolean = false
)

class SpeechInputManager(
    private val context: Context,
    private val onFinalTranscript: (String) -> Unit
) {
    private var speechRecognizer: SpeechRecognizer? = null
    private var heardAudioInSession: Boolean = false

    private val _state = MutableStateFlow(
        SpeechInputState(
            isRecognizerAvailable = SpeechRecognizer.isRecognitionAvailable(context)
        )
    )
    val state: StateFlow<SpeechInputState> = _state.asStateFlow()

    fun refreshAvailability(): Boolean {
        val available = SpeechRecognizer.isRecognitionAvailable(context)
        _state.update { it.copy(isRecognizerAvailable = available) }
        return available
    }

    fun startListening(languageMode: VoiceLanguageMode) {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            _state.update {
                it.copy(
                    isListening = false,
                    isRecognizerAvailable = false,
                    suggestDirectAiVoice = true,
                    errorMessage = "Device speech service is unavailable. Switch to AI Voice or type below."
                )
            }
            return
        }

        try {
            destroyRecognizer()
            heardAudioInSession = false
            val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
            recognizer.setRecognitionListener(createListener())
            speechRecognizer = recognizer

            val localeTag = languageMode.recognitionLocaleTag()
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                )
                putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, context.packageName)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, localeTag)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, localeTag)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_MINIMUM_LENGTH_MILLIS, 1500L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS, 2200L)
                putExtra(RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS, 1800L)
            }

            _state.update {
                it.copy(
                    isListening = true,
                    partialTranscript = "",
                    rmsNormalized = 0.12f,
                    errorMessage = null,
                    suggestDirectAiVoice = false,
                    isRecognizerAvailable = true
                )
            }
            recognizer.startListening(intent)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start SpeechRecognizer", e)
            _state.update {
                it.copy(
                    isListening = false,
                    rmsNormalized = 0f,
                    suggestDirectAiVoice = true,
                    errorMessage = "Could not start voice recognition: ${e.localizedMessage ?: "Unknown error"}"
                )
            }
        }
    }

    fun stopListening() {
        try {
            speechRecognizer?.stopListening()
        } catch (e: Exception) {
            Log.w(TAG, "stopListening ignored error", e)
        }
        _state.update {
            it.copy(isListening = false, rmsNormalized = 0f)
        }
    }

    fun cancelListening() {
        try {
            speechRecognizer?.cancel()
        } catch (e: Exception) {
            Log.w(TAG, "cancelListening ignored error", e)
        }
        _state.update {
            it.copy(isListening = false, partialTranscript = "", rmsNormalized = 0f)
        }
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null, suggestDirectAiVoice = false) }
    }

    fun destroy() {
        destroyRecognizer()
    }

    private fun destroyRecognizer() {
        try {
            speechRecognizer?.destroy()
        } catch (e: Exception) {
            Log.w(TAG, "destroyRecognizer ignored error", e)
        }
        speechRecognizer = null
    }

    private fun createListener(): RecognitionListener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            _state.update { it.copy(isListening = true, errorMessage = null) }
        }

        override fun onBeginningOfSpeech() {
            heardAudioInSession = true
            _state.update { it.copy(isListening = true) }
        }

        override fun onRmsChanged(rmsdB: Float) {
            if (rmsdB > 1.8f) {
                heardAudioInSession = true
            }
            val normalized = ((rmsdB + 2f) / 14f).coerceIn(0.05f, 1f)
            _state.update { it.copy(rmsNormalized = normalized) }
        }

        override fun onBufferReceived(buffer: ByteArray?) = Unit

        override fun onEndOfSpeech() {
            _state.update { it.copy(isListening = false, rmsNormalized = 0f) }
        }

        override fun onError(error: Int) {
            val suggestAiVoice = error == SpeechRecognizer.ERROR_NO_MATCH ||
                error == SpeechRecognizer.ERROR_SERVER ||
                error == SpeechRecognizer.ERROR_NETWORK ||
                error == SpeechRecognizer.ERROR_CLIENT

            val message = when (error) {
                SpeechRecognizer.ERROR_AUDIO -> "Microphone audio recording error."
                SpeechRecognizer.ERROR_CLIENT -> null
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                    "Microphone permission is required for voice commands."
                SpeechRecognizer.ERROR_NETWORK,
                SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                    "Speech recognition network error. Try Direct AI Voice or type below."
                SpeechRecognizer.ERROR_NO_MATCH,
                SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> {
                    if (!heardAudioInSession) {
                        "No mic audio detected. In a browser preview emulator, mic audio isn't bridged—type below or tap a quick prompt. On a phone, try Direct AI Voice."
                    } else {
                        "Couldn't recognize the words clearly. Try Direct AI Voice or speak again."
                    }
                }
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY ->
                    "Voice recognizer is busy. Please try again in a moment."
                SpeechRecognizer.ERROR_SERVER ->
                    "Device speech service unavailable. Try Direct AI Voice or type below."
                else -> "Voice input stopped (code $error). You can type below."
            }
            Log.w(TAG, "SpeechRecognizer error=$error heardAudio=$heardAudioInSession message=$message")
            _state.update {
                it.copy(
                    isListening = false,
                    partialTranscript = "",
                    rmsNormalized = 0f,
                    suggestDirectAiVoice = suggestAiVoice,
                    errorMessage = message
                )
            }
        }

        override fun onResults(results: Bundle?) {
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val transcript = matches?.firstOrNull()?.trim().orEmpty()
            _state.update {
                it.copy(
                    isListening = false,
                    partialTranscript = "",
                    rmsNormalized = 0f
                )
            }
            if (transcript.isNotEmpty()) {
                onFinalTranscript(transcript)
            } else {
                _state.update {
                    it.copy(
                        suggestDirectAiVoice = true,
                        errorMessage = "Didn't catch any words. Try Direct AI Voice or type below."
                    )
                }
            }
        }

        override fun onPartialResults(partialResults: Bundle?) {
            val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val partial = matches?.firstOrNull()?.trim().orEmpty()
            if (partial.isNotEmpty()) {
                heardAudioInSession = true
                _state.update { it.copy(partialTranscript = partial) }
            }
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }
}
