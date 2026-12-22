package com.kavachcall.speech

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import com.kavachcall.domain.model.AsrStatus

/**
 * Assisted-mode provider backed by the platform [SpeechRecognizer].
 *
 * Honesty rules (docs/ANDROID_CAPABILITIES.md):
 *  - On API 33+ we request on-device recognition; whether it is actually used is
 *    reported through [AsrStatus.ON_DEVICE_AVAILABLE] vs [AsrStatus.NETWORK_REQUIRED].
 *  - On older/OEM builds recognition may require network — surfaced, never hidden.
 *  - No audio leaves this class; results are text only.
 *
 * Must be created, started and released on a thread with a Looper (main thread).
 */
class SystemSpeechProvider(private val context: Context) : SpeechProvider {

    override val id: String = "system-speech"

    private var recognizer: SpeechRecognizer? = null
    private var status: AsrStatus = AsrStatus.IDLE
    private var onText: ((String, Boolean) -> Unit)? = null
    private var onStatus: ((AsrStatus, String?) -> Unit)? = null
    private var running = false
    private var language: String = "hi-IN"
    private var retriedDeviceLanguage = false
    private var consecutiveErrors = 0

    override fun initialize(): AsrStatus {
        status = if (SpeechRecognizer.isRecognitionAvailable(context)) {
            AsrStatus.IDLE
        } else {
            AsrStatus.UNAVAILABLE
        }
        return status
    }

    override fun start(onText: (String, Boolean) -> Unit, onStatus: (AsrStatus, String?) -> Unit) {
        this.onText = onText
        this.onStatus = onStatus
        if (status == AsrStatus.UNAVAILABLE) {
            onStatus(AsrStatus.UNAVAILABLE, "System speech recognition is not available on this device")
            return
        }
        running = true
        recognizer?.destroy()
        recognizer = SpeechRecognizer.createSpeechRecognizer(context).also {
            it.setRecognitionListener(listener)
        }
        listenOnce()
    }

    override fun stop() {
        running = false
        try {
            recognizer?.cancel()
        } catch (_: Exception) {
        }
        setStatus(AsrStatus.IDLE, null)
    }

    override fun release() {
        running = false
        try {
            recognizer?.destroy()
        } catch (_: Exception) {
        }
        recognizer = null
        onText = null
        onStatus = null
        status = AsrStatus.IDLE
    }

    override fun getStatus(): AsrStatus = status

    private fun setStatus(s: AsrStatus, message: String?) {
        status = s
        onStatus?.invoke(s, message)
    }

    private fun listenOnce() {
        if (!running) return
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, language)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                // Documented value of RecognizerIntent.EXTRA_PREFER_ON_DEVICE (string form
                // avoids compile-time constant risk across SDK revisions).
                putExtra("android.speech.extra.PREFER_ON_DEVICE", true)
            }
        }
        consecutiveErrors = 0
        setStatus(AsrStatus.LISTENING, null)
        try {
            recognizer?.startListening(intent)
        } catch (e: Exception) {
            setStatus(AsrStatus.ERROR, "startListening failed: ${e.javaClass.simpleName}")
        }
    }

    private fun restartListening(delayMs: Long = 400L) {
        if (!running) return
        android.os.Handler(context.mainLooper).postDelayed({
            if (running) {
                try {
                    recognizer?.cancel()
                } catch (_: Exception) {
                }
                listenOnce()
            }
        }, delayMs)
    }

    private fun deliver(results: Bundle?, final: Boolean) {
        val texts = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
        val best = texts?.firstOrNull()?.trim()
        if (!best.isNullOrEmpty()) {
            onText?.invoke(best, final)
        }
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            setStatus(AsrStatus.LISTENING, null)
        }

        override fun onBeginningOfSpeech() = Unit

        override fun onRmsChanged(rmsdB: Float) = Unit

        override fun onBufferReceived(buffer: ByteArray?) {
            // Raw buffer is intentionally discarded immediately — buffers stay in
            // memory only and are never persisted or uploaded (PRIVACY_SECURITY.md).
        }

        override fun onEndOfSpeech() {
            setStatus(AsrStatus.PROCESSING, null)
        }

        override fun onError(error: Int) {
            consecutiveErrors++
            when (error) {
                SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                    running = false
                    setStatus(AsrStatus.PERMISSION_DENIED, "Microphone permission revoked")
                }
                SpeechRecognizer.ERROR_NO_MATCH,
                SpeechRecognizer.ERROR_RECOGNIZER_BUSY,
                -> restartListening(if (error == SpeechRecognizer.ERROR_RECOGNIZER_BUSY) 800 else 300)
                SpeechRecognizer.ERROR_NETWORK,
                SpeechRecognizer.ERROR_NETWORK_TIMEOUT,
                SpeechRecognizer.ERROR_SERVER,
                -> {
                    setStatus(
                        AsrStatus.NETWORK_REQUIRED,
                        "Recognition needs network on this device (OEM model unavailable)",
                    )
                    restartListening(1_500)
                }
                else -> {
                    if (consecutiveErrors <= 3) {
                        restartListening(700)
                    } else {
                        setStatus(AsrStatus.ERROR, "Recognition error code $error")
                    }
                }
            }
        }

        override fun onResults(results: Bundle?) {
            deliver(results, final = true)
            restartListening(250)
        }

        override fun onPartialResults(partialResults: Bundle?) {
            deliver(partialResults, final = false)
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit

        override fun onVolumeChanged(volume: Int, params: Bundle?) = Unit

        override fun onOnDeviceRecognitionResults(results: Bundle?) {
            setStatus(AsrStatus.ON_DEVICE_AVAILABLE, "On-device model produced this result")
            deliver(results, final = true)
            restartListening(250)
        }
    }

    companion object {
        fun probe(context: Context): ProviderProbe =
            if (SpeechRecognizer.isRecognitionAvailable(context)) {
                ProviderProbe("system-speech", true, "Platform recognizer available")
            } else {
                ProviderProbe("system-speech", false, "Platform recognizer unavailable on this device")
            }
    }
}
