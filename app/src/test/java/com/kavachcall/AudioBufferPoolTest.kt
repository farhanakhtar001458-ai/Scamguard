package com.kavachcall

import com.kavachcall.service.audio.AudioBufferPool
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Raw PCM buffer lifecycle: zero-on-release, zero-on-reuse, purge on shutdown. */
class AudioBufferPoolTest {

    @Test
    fun releasedFrameIsZeroedImmediately() {
        val pool = AudioBufferPool(64)
        val frame = pool.acquire()
        frame.fill(0x5A) // simulate captured audio
        pool.release(frame)
        assertTrue("raw audio must not outlive delivery", frame.all { it == 0.toByte() })
    }

    @Test
    fun acquiredFrameIsAlwaysZeroed() {
        val pool = AudioBufferPool(32)
        val first = pool.acquire()
        first.fill(0x7F)
        pool.release(first)
        val reused = pool.acquire()
        assertArrayEquals(ByteArray(32), reused)
        assertEquals(0, pool.retainedFrames)
    }

    @Test
    fun freshFramesStartZeroed() {
        val pool = AudioBufferPool(16)
        assertArrayEquals(ByteArray(16), pool.acquire())
    }

    @Test
    fun purgeZeroesAndDropsAllRetainedFrames() {
        val pool = AudioBufferPool(48, maxRetained = 4)
        // hold three distinct frames alive at once, then release them all
        val frames = List(3) { pool.acquire().also { it.fill(0x11) } }
        frames.forEach { pool.release(it) }
        assertEquals(3, pool.retainedFrames)
        pool.purge()
        assertEquals(0, pool.retainedFrames)
        frames.forEach { f -> assertTrue(f.all { it == 0.toByte() }) }
    }

    @Test
    fun retentionIsBounded() {
        val pool = AudioBufferPool(8, maxRetained = 2)
        repeat(5) {
            val f = pool.acquire()
            pool.release(f)
        }
        assertTrue("at most maxRetained frames kept", pool.retainedFrames <= 2)
    }
}
