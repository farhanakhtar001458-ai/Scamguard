package com.kavachcall.service.audio

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Supported Android capture path: microphone via [AudioRecord], 16 kHz mono PCM16,
 * frames held in memory only and cleared after each delivery.
 *
 * This is *assisted* capture started explicitly by the user — it does not and cannot
 * read another application's call audio (docs/ANDROID_CAPABILITIES.md).
 */
class AudioCapture(
    private val sampleRate: Int = 16_000,
    private val onChunk: (ByteArray, Int) -> Unit,
    private val onError: (String) -> Unit = {},
) {
    private val running = AtomicBoolean(false)
    private var scope: CoroutineScope? = null
    private var record: AudioRecord? = null

    val isRunning: Boolean get() = running.get()

    @SuppressLint("MissingPermission") // caller must verify RECORD_AUDIO first
    fun start() {
        if (running.getAndSet(true)) return
        val minBuffer = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        )
        if (minBuffer == AudioRecord.ERROR || minBuffer == AudioRecord.ERROR_BAD_VALUE) {
            running.set(false)
            onError("Unsupported capture configuration (sampleRate=$sampleRate)")
            return
        }
        val bufferSize = maxOf(minBuffer, sampleRate / 5 * 2) // ≥200 ms frames
        val mic = try {
            AudioRecord(
                MediaRecorder.AudioSource.VOICE_RECOGNITION,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferSize,
            )
        } catch (e: Exception) {
            running.set(false)
            onError("AudioRecord init failed: ${e.javaClass.simpleName}")
            return
        }
        if (mic.state != AudioRecord.STATE_INITIALIZED) {
            mic.release()
            running.set(false)
            onError("Microphone unavailable (state=${mic.state})")
            return
        }
        record = mic
        val localScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope = localScope
        localScope.launch {
            val pool = AudioBufferPool(bufferSize)
            try {
                mic.startRecording()
                while (running.get()) {
                    val buffer = pool.acquire()
                    val read = mic.read(buffer, 0, buffer.size)
                    if (read > 0) {
                        // Deliver a copy, then release: the pool zeroes the frame
                        // immediately so raw audio never outlives its delivery.
                        onChunk(buffer.copyOf(read), read)
                        pool.release(buffer)
                    } else {
                        pool.release(buffer)
                        if (read < 0) {
                            onError("AudioRecord read error $read")
                            break
                        }
                    }
                }
            } catch (e: Exception) {
                onError("Capture failed: ${e.javaClass.simpleName}")
            } finally {
                pool.purge()
                try {
                    mic.stop()
                } catch (_: Exception) {
                }
                mic.release()
                if (record === mic) record = null
            }
        }
    }

    fun stop() {
        if (!running.getAndSet(false)) return
        scope?.cancel()
        scope = null
        try {
            record?.stop()
        } catch (_: Exception) {
        }
        record?.release()
        record = null
        Log.d("AudioCapture", "stopped; buffers released")
    }
}
