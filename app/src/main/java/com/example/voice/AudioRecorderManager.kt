package com.example.voice

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.sqrt

private const val TAG = "AudioRecorderManager"
private const val SAMPLE_RATE = 16_000
private const val MAX_DURATION_MS = 18_000L
private const val SILENCE_PEAK_THRESHOLD = 90

data class AudioRecorderState(
    val isRecording: Boolean = false,
    val rmsNormalized: Float = 0f,
    val errorMessage: String? = null
)

class AudioRecorderManager(
    private val scope: CoroutineScope,
    private val onAudioCaptured: (ByteArray) -> Unit
) {
    private val _state = MutableStateFlow(AudioRecorderState())
    val state: StateFlow<AudioRecorderState> = _state.asStateFlow()

    private var recordingJob: Job? = null
    @Volatile
    private var stopRequested = false

    @SuppressLint("MissingPermission")
    fun startRecording() {
        if (_state.value.isRecording) return

        val minBufSize = AudioRecord.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBufSize <= 0) {
            _state.update {
                it.copy(errorMessage = "Audio recording is not supported on this device.")
            }
            return
        }

        stopRequested = false
        _state.update {
            it.copy(isRecording = true, rmsNormalized = 0.1f, errorMessage = null)
        }

        recordingJob = scope.launch(Dispatchers.IO) {
            var recorder: AudioRecord? = null
            val pcmStream = ByteArrayOutputStream()
            var maxPeak = 0

            try {
                recorder = AudioRecord(
                    MediaRecorder.AudioSource.MIC,
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    maxOf(minBufSize * 2, 4096)
                )

                if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                    withContext(Dispatchers.Main) {
                        _state.update {
                            it.copy(
                                isRecording = false,
                                rmsNormalized = 0f,
                                errorMessage = "Unable to initialize microphone hardware."
                            )
                        }
                    }
                    return@launch
                }

                recorder.startRecording()
                val shortBuf = ShortArray(1024)
                val byteBuf = ByteArray(shortBuf.size * 2)
                val startedAt = System.currentTimeMillis()

                while (isActive && !stopRequested &&
                    System.currentTimeMillis() - startedAt < MAX_DURATION_MS
                ) {
                    val readCount = recorder.read(shortBuf, 0, shortBuf.size)
                    if (readCount > 0) {
                        var sumSq = 0.0
                        for (i in 0 until readCount) {
                            val s = shortBuf[i].toInt()
                            val a = abs(s)
                            if (a > maxPeak) maxPeak = a
                            sumSq += s * s.toDouble()
                        }
                        val rms = sqrt(sumSq / readCount)
                        val norm = (rms / 4500.0).toFloat().coerceIn(0.06f, 1f)
                        _state.update { it.copy(rmsNormalized = norm) }

                        ByteBuffer.wrap(byteBuf, 0, readCount * 2)
                            .order(ByteOrder.LITTLE_ENDIAN)
                            .asShortBuffer()
                            .put(shortBuf, 0, readCount)
                        pcmStream.write(byteBuf, 0, readCount * 2)
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "AudioRecord error", e)
                withContext(Dispatchers.Main) {
                    _state.update {
                        it.copy(
                            isRecording = false,
                            rmsNormalized = 0f,
                            errorMessage = "Microphone error: ${e.localizedMessage ?: "Unknown error"}"
                        )
                    }
                }
                return@launch
            } finally {
                try {
                    recorder?.stop()
                } catch (_: Exception) {
                }
                try {
                    recorder?.release()
                } catch (_: Exception) {
                }
            }

            val pcmBytes = pcmStream.toByteArray()
            withContext(Dispatchers.Main) {
                _state.update { it.copy(isRecording = false, rmsNormalized = 0f) }
                if (pcmBytes.size < 3200) {
                    _state.update {
                        it.copy(errorMessage = "Recording too short. Hold or wait a moment while speaking.")
                    }
                } else if (maxPeak < SILENCE_PEAK_THRESHOLD) {
                    _state.update {
                        it.copy(
                            errorMessage = "No microphone sound detected (silent audio). In the browser emulator, mic audio isn't passed through—please type below or export the APK to test on a phone."
                        )
                    }
                } else {
                    onAudioCaptured(wrapWithWavHeader(pcmBytes))
                }
            }
        }
    }

    fun stopRecording() {
        stopRequested = true
    }

    fun cancelRecording() {
        stopRequested = true
        recordingJob?.cancel()
        recordingJob = null
        _state.update { it.copy(isRecording = false, rmsNormalized = 0f) }
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    private fun wrapWithWavHeader(pcmData: ByteArray): ByteArray {
        val totalDataLen = pcmData.size + 36
        val byteRate = SAMPLE_RATE * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        header.put("RIFF".toByteArray(Charsets.US_ASCII))
        header.putInt(totalDataLen)
        header.put("WAVE".toByteArray(Charsets.US_ASCII))
        header.put("fmt ".toByteArray(Charsets.US_ASCII))
        header.putInt(16) // PCM chunk size
        header.putShort(1) // AudioFormat = PCM
        header.putShort(1) // Mono
        header.putInt(SAMPLE_RATE)
        header.putInt(byteRate)
        header.putShort(2) // Block align
        header.putShort(16) // Bits per sample
        header.put("data".toByteArray(Charsets.US_ASCII))
        header.putInt(pcmData.size)

        val out = ByteArray(44 + pcmData.size)
        System.arraycopy(header.array(), 0, out, 0, 44)
        System.arraycopy(pcmData, 0, out, 44, pcmData.size)
        return out
    }
}
