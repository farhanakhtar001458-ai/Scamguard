package com.kavachcall.service.audio

/**
 * Zeroing pool for raw PCM capture frames (pure Kotlin — unit-testable).
 *
 * Contract: every frame returned by [acquire] is zeroed before reuse, and
 * [release] zeroes the frame immediately after delivery so raw audio never
 * outlives its delivery. [purge] zeroes everything on shutdown.
 */
class AudioBufferPool(
    private val bufferSize: Int,
    private val maxRetained: Int = 4,
) {
    private val free = ArrayDeque<ByteArray>()

    val retainedFrames: Int
        get() = synchronized(this) { free.size }

    fun acquire(): ByteArray = synchronized(this) {
        free.removeFirstOrNull() ?: ByteArray(bufferSize).also { it.fill(0) }
    }

    fun release(buffer: ByteArray) {
        buffer.fill(0) // raw audio is destroyed the moment it is delivered
        synchronized(this) {
            if (free.size < maxRetained) free.addLast(buffer)
        }
    }

    fun purge() {
        synchronized(this) {
            free.forEach { it.fill(0) }
            free.clear()
        }
    }
}
