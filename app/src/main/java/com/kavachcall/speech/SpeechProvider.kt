package com.kavachcall.speech

import com.kavachcall.domain.model.AsrStatus

/**
 * Provider abstraction for speech-to-text (TASK 003).
 *
 * Implementations must keep raw audio in memory only, release buffers promptly and
 * report honest status — never fake results. The MVP wires [SystemSpeechProvider];
 * a bundled offline model (Vosk / whisper.cpp) implements this interface later
 * (exact blocker documented in docs/ANDROID_CAPABILITIES.md).
 */
interface SpeechProvider {

    val id: String

    fun initialize(): AsrStatus

    fun start(onText: (String, isFinal: Boolean) -> Unit, onStatus: (AsrStatus, String?) -> Unit)

    /** Optional chunk path for raw PCM pipelines (16 kHz mono PCM16 expected). */
    fun processAudioChunk(chunk: ByteArray, length: Int) {}

    fun stop()

    fun release()

    fun getStatus(): AsrStatus
}

/** Outcome of a capability probe for a provider implementation. */
data class ProviderProbe(
    val id: String,
    val available: Boolean,
    val detail: String,
)
