package org.junit

/**
 * Local-only mirror of org.junit.Assert for sandbox test runs. Signatures mirror the
 * JUnit 4 overloads used by the suite so the same call sites compile against real
 * JUnit in CI.
 */
object Assert {
    @JvmStatic fun assertEquals(expected: Any?, actual: Any?) {
        if (expected != actual) {
            throw AssertionError("expected:<$expected> but was:<$actual>")
        }
    }

    @JvmStatic fun assertEquals(message: String, expected: Any?, actual: Any?) {
        if (expected != actual) {
            throw AssertionError("$message — expected:<$expected> but was:<$actual>")
        }
    }

    @JvmStatic fun assertTrue(condition: Boolean) {
        if (!condition) throw AssertionError("expected true")
    }

    @JvmStatic fun assertTrue(message: String, condition: Boolean) {
        if (!condition) throw AssertionError(message)
    }

    @JvmStatic fun assertFalse(condition: Boolean) {
        if (condition) throw AssertionError("expected false")
    }

    @JvmStatic fun assertFalse(message: String, condition: Boolean) {
        if (condition) throw AssertionError(message)
    }

    @JvmStatic fun assertNotNull(value: Any?) {
        if (value == null) throw AssertionError("expected non-null")
    }

    @JvmStatic fun assertNull(value: Any?) {
        if (value != null) throw AssertionError("expected null but was:<$value>")
    }

    @JvmStatic fun fail(message: String): Nothing = throw AssertionError(message)

    @JvmStatic fun assertArrayEquals(expected: ByteArray, actual: ByteArray) {
        if (!expected.contentEquals(actual)) {
            throw AssertionError("arrays differ: expected=${expected.toList()} actual=${actual.toList()}")
        }
    }
}
