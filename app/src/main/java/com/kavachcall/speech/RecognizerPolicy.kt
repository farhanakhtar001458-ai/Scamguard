package com.kavachcall.speech

import com.kavachcall.domain.model.AsrStatus

/**
 * Pure decision core for the platform speech recognizer (no Android dependencies,
 * fully unit-testable on the JVM).
 *
 * Privacy contract enforced here:
 *  - Network-based recognition is NEVER a silent fallback: when the platform
 *    reports a network-class error and the user has not opted in to network
 *    recognition, listening HALTS with [AsrStatus.NETWORK_REQUIRED].
 *  - Permission revocation halts permanently until the user restarts.
 *  - After shutdown every recognizer callback is ignored (no zombie restarts).
 *  - Transient errors are retried only a bounded number of times.
 *
 * Error code values match android.speech.SpeechRecognizer (API 26–35).
 */
class RecognizerPolicy(
    private val networkRecognitionAllowed: () -> Boolean,
) {

    sealed class Action {
        /** Update status now, then (re)start listening after [delayMs]. */
        data class Continue(
            val delayMs: Long = 0L,
            val status: AsrStatus? = null,
            val message: String? = null,
        ) : Action()

        /** Stop listening permanently; provider must release nothing further. */
        data class Halt(val status: AsrStatus, val message: String?) : Action()

        /** No-op — used after shutdown or when not running. */
        object Ignore : Action()
    }

    var running: Boolean = false
        private set

    private var consecutiveTransientErrors = 0

    fun start() {
        running = true
        consecutiveTransientErrors = 0
    }

    fun shutdown() {
        running = false
        consecutiveTransientErrors = 0
    }

    /** Result of the availability probe before start. */
    fun onProbe(recognitionAvailable: Boolean): Action =
        if (recognitionAvailable) {
            Action.Continue(status = AsrStatus.IDLE)
        } else {
            Action.Halt(AsrStatus.UNAVAILABLE, "System speech recognition is not available on this device")
        }

    /** SpeechRecognizer.createSpeechRecognizer / startListening threw. */
    fun onInitFailure(detail: String): Action {
        if (!running) return Action.Ignore
        val halt = Action.Halt(AsrStatus.ERROR, "Recognition failed to start: $detail")
        shutdown()
        return halt
    }

    fun onReadyForSpeech(): Action =
        if (running) Action.Continue(status = AsrStatus.LISTENING) else Action.Ignore

    /** A (partial or final) result arrived — reset the transient-error budget. */
    fun onResult(isFinal: Boolean): Action {
        if (!running) return Action.Ignore
        consecutiveTransientErrors = 0
        return Action.Continue(
            delayMs = if (isFinal) 250L else 0L,
            status = if (isFinal) AsrStatus.PROCESSING else null,
        )
    }

    fun onError(errorCode: Int): Action {
        if (!running) return Action.Ignore
        return when (errorCode) {
            ERROR_INSUFFICIENT_PERMISSIONS -> {
                val halt = Action.Halt(
                    AsrStatus.PERMISSION_DENIED,
                    "Microphone permission revoked — monitoring stopped",
                )
                shutdown()
                halt
            }

            ERROR_NETWORK, ERROR_NETWORK_TIMEOUT, ERROR_SERVER -> {
                if (networkRecognitionAllowed()) {
                    Action.Continue(
                        delayMs = 1_500L,
                        status = AsrStatus.NETWORK_REQUIRED,
                        message = "Using network recognition (you enabled it) — results may leave the device via the platform recognizer",
                    )
                } else {
                    val halt = Action.Halt(
                        AsrStatus.NETWORK_REQUIRED,
                        "Recognition needs network on this device. Offline model not bundled. Network recognition is disabled — enable it in Monitoring to continue.",
                    )
                    shutdown()
                    halt
                }
            }

            ERROR_NO_MATCH, ERROR_RECOGNIZER_BUSY, ERROR_CLIENT, ERROR_AUDIO -> {
                consecutiveTransientErrors++
                if (consecutiveTransientErrors > MAX_TRANSIENT_RETRIES) {
                    val halt = Action.Halt(
                        AsrStatus.ERROR,
                        "Recognition kept failing (code $errorCode) — stopped to avoid churn",
                    )
                    shutdown()
                    halt
                } else {
                    Action.Continue(
                        delayMs = if (errorCode == ERROR_RECOGNIZER_BUSY) 800L else 400L,
                    )
                }
            }

            else -> {
                consecutiveTransientErrors++
                if (consecutiveTransientErrors > MAX_TRANSIENT_RETRIES) {
                    val halt = Action.Halt(AsrStatus.ERROR, "Recognition error code $errorCode")
                    shutdown()
                    halt
                } else {
                    Action.Continue(delayMs = 700L)
                }
            }
        }
    }

    /** Prefer an on-device model only in strict-offline mode. */
    fun preferOnDevice(): Boolean = !networkRecognitionAllowed()

    companion object {
        const val ERROR_NETWORK = 1
        const val ERROR_NETWORK_TIMEOUT = 2
        const val ERROR_AUDIO = 3
        const val ERROR_SERVER = 4
        const val ERROR_CLIENT = 5
        const val ERROR_NO_MATCH = 6
        const val ERROR_RECOGNIZER_BUSY = 7
        const val ERROR_INSUFFICIENT_PERMISSIONS = 8
        const val MAX_TRANSIENT_RETRIES = 3
    }
}
