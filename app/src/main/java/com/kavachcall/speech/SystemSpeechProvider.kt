package com.kavachcall.speech

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import com.kavachcall.domain.model.AsrStatus

/**
 * Assisted-mode provider backed by the platform [SpeechRecognizer].
 *
 * Privacy contract (docs/ASR_PRIVACY_VERIFICATION.md):
 *  - All lifecycle/error decisions go through [RecognizerPolicy] (unit-tested):
 *    network-class errors HALT unless the user opted into network recognition —
 *    there is no silent network fallback.
 *  - After stop()/release() every recognizer callback is ignored (policy
 *    shutdown), so no zombie restarts can occur.
 *  - Raw audio never leaves this class: onBufferReceived discards frames
 *    immediately; only recognised text is emitted.
 *
 * Must be created, started and released on a thread with a Looper (main thread).
 */
class SystemSpeechProvider(
    private val context: Context,
    networkRecognitionAllowed: () -> Boolean = { false },
) : SpeechProvider {

    override val id: String = "system-speech"

    private val policy = RecognizerPolicy(networkRecognitionAllowed)
    private var recognizer: SpeechRecognizer? = null
    private var status: AsrStatus = AsrStatus.IDLE
    private var onText: ((String, Boolean) -> Unit)? = null
    private var onStatus: ((AsrStatus, String?) -> Unit)? = null
    private val mainHandler = Handler(context.mainLooper)

    override fun initialize(): AsrStatus {
        val available = try {
            SpeechRecognizer.isRecognitionAvailable(context)
        } catch (_: Exception) {
            false
        }
        status = when (val action = policy.onProbe(available)) {
            is RecognizerPolicy.Action.Halt -> action.status
            else -> AsrStatus.IDLE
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
        policy.start()
        try {
            recognizer?.destroy()
            recognizer = SpeechRecognizer.createSpeechRecognizer(context).also {
                it.setRecognitionListener(listener)
            }
        } catch (e: Exception) {
            apply(policy.onInitFailure(e.javaClass.simpleName))
            return
        }
        listenOnce()
    }

    override fun stop() {
        policy.shutdown()
        try {
            recognizer?.cancel()
        } catch (_: Exception) {
        }
        setStatus(AsrStatus.IDLE, null)
    }

    override fun release() {
        policy.shutdown()
        mainHandler.removeCallbacksAndMessages(null)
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

    /** Executes a policy action; Ignore does nothing (e.g. post-shutdown callbacks). */
    private fun apply(action: RecognizerPolicy.Action) {
        when (action) {
            is RecognizerPolicy.Action.Ignore -> Unit
            is RecognizerPolicy.Action.Halt -> setStatus(action.status, action.message)
            is RecognizerPolicy.Action.Continue -> {
                action.status?.let { setStatus(it, action.message) }
                if (policy.running) {
                    if (action.delayMs <= 0) {
                        startListeningNow()
                    } else {
                        // Re-check running when the delayed restart fires — shutdown
                        // during the delay window must cancel the restart.
                        mainHandler.postDelayed({ if (policy.running) startListeningNow() }, action.delayMs)
                    }
                }
            }
        }
    }

    private fun startListeningNow() {
        if (!policy.running) return
        try {
            recognizer?.cancel()
        } catch (_: Exception) {
        }
        listenOnce()
    }

    private fun listenOnce() {
        if (!policy.running) return
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && policy.preferOnDevice()) {
                // Documented value of RecognizerIntent.EXTRA_PREFER_ON_DEVICE (string
                // form avoids compile-time constant risk across SDK revisions).
                putExtra("android.speech.extra.PREFER_ON_DEVICE", true)
            }
        }
        setStatus(AsrStatus.LISTENING, null)
        try {
            recognizer?.startListening(intent)
        } catch (e: Exception) {
            apply(policy.onInitFailure("startListening: ${e.javaClass.simpleName}"))
        }
    }

    private val listener = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            apply(policy.onReadyForSpeech())
        }

        override fun onBeginningOfSpeech() = Unit

        override fun onRmsChanged(rmsdB: Float) = Unit

        override fun onBufferReceived(buffer: ByteArray?) {
            // Raw PCM is discarded immediately — never persisted, never uploaded.
            buffer?.fill(0)
        }

        override fun onEndOfSpeech() {
            if (policy.running) setStatus(AsrStatus.PROCESSING, null)
        }

        override fun onError(error: Int) {
            apply(policy.onError(error))
        }

        override fun onResults(results: Bundle?) {
            deliver(results, final = true)
            apply(policy.onResult(isFinal = true))
        }

        override fun onPartialResults(partialResults: Bundle?) {
            deliver(partialResults, final = false)
            apply(policy.onResult(isFinal = false))
        }

        override fun onEvent(eventType: Int, params: Bundle?) = Unit
    }

    private fun deliver(results: Bundle?, final: Boolean) {
        if (!policy.running) return
        val texts = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
        val best = texts?.firstOrNull()?.trim()
        if (!best.isNullOrEmpty()) {
            onText?.invoke(best, final)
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
