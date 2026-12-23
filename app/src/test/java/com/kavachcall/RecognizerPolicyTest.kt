package com.kavachcall

import com.kavachcall.domain.model.AsrStatus
import com.kavachcall.speech.RecognizerPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * ASR privacy behaviour tests (Phase 2 Gate B). Each required scenario from the
 * execution prompt maps to at least one test below.
 */
class RecognizerPolicyTest {

    private fun policy(networkAllowed: Boolean = false) =
        RecognizerPolicy { networkAllowed }

    private fun RecognizerPolicy.Action.haltOrNull(): RecognizerPolicy.Action.Halt? =
        this as? RecognizerPolicy.Action.Halt

    // 1. Offline model unavailable
    @Test
    fun offlineModelUnavailableHaltsWithHonestState() {
        val action = policy().onProbe(recognitionAvailable = false)
        val halt = action.haltOrNull() ?: throw AssertionError("expected Halt, got $action")
        assertEquals(AsrStatus.UNAVAILABLE, halt.status)
    }

    @Test
    fun availableProbeContinuesIdle() {
        val action = policy().onProbe(recognitionAvailable = true)
        assertTrue(action is RecognizerPolicy.Action.Continue)
        assertEquals(AsrStatus.IDLE, (action as RecognizerPolicy.Action.Continue).status)
    }

    // 2. Network-only recognition provider — no silent fallback
    @Test
    fun networkErrorWithoutConsentHaltsInsteadOfFallingBack() {
        val p = policy(networkAllowed = false)
        p.start()
        val action = p.onError(RecognizerPolicy.ERROR_NETWORK)
        val halt = action.haltOrNull() ?: throw AssertionError("expected Halt, got $action")
        assertEquals(AsrStatus.NETWORK_REQUIRED, halt.status)
        assertTrue(halt.message!!.contains("Network recognition is disabled"))
        assertFalse("must stop after network halt", p.running)
    }

    @Test
    fun networkErrorWithConsentContinuesVisibly() {
        val p = policy(networkAllowed = true)
        p.start()
        val action = p.onError(RecognizerPolicy.ERROR_SERVER)
        val cont = action as? RecognizerPolicy.Action.Continue
            ?: throw AssertionError("expected Continue, got $action")
        assertEquals(AsrStatus.NETWORK_REQUIRED, cont.status)
        assertTrue(cont.message!!.contains("you enabled it"))
        assertTrue(p.running)
    }

    @Test
    fun strictOfflineModeRequestsOnDevicePreference() {
        assertTrue(policy(networkAllowed = false).preferOnDevice())
        assertFalse(policy(networkAllowed = true).preferOnDevice())
    }

    // 3. Recognition initialization failure
    @Test
    fun initFailureHaltsWithError() {
        val p = policy()
        p.start()
        val action = p.onInitFailure("boom")
        val halt = action.haltOrNull() ?: throw AssertionError("expected Halt, got $action")
        assertEquals(AsrStatus.ERROR, halt.status)
        assertTrue(halt.message!!.contains("boom"))
        assertFalse(p.running)
    }

    // 4. Permission revocation
    @Test
    fun permissionRevocationHaltsPermanently() {
        val p = policy()
        p.start()
        val action = p.onError(RecognizerPolicy.ERROR_INSUFFICIENT_PERMISSIONS)
        val halt = action.haltOrNull() ?: throw AssertionError("expected Halt, got $action")
        assertEquals(AsrStatus.PERMISSION_DENIED, halt.status)
        assertFalse(p.running)
        // every callback after revocation is ignored
        assertEquals(RecognizerPolicy.Action.Ignore, p.onReadyForSpeech())
        assertEquals(RecognizerPolicy.Action.Ignore, p.onError(RecognizerPolicy.ERROR_NO_MATCH))
        assertEquals(RecognizerPolicy.Action.Ignore, p.onResult(isFinal = true))
    }

    // 5. Service shutdown — unexpected callbacks after shutdown
    @Test
    fun allCallbacksIgnoredAfterShutdown() {
        val p = policy()
        p.start()
        p.shutdown()
        assertEquals(RecognizerPolicy.Action.Ignore, p.onReadyForSpeech())
        assertEquals(RecognizerPolicy.Action.Ignore, p.onResult(isFinal = true))
        assertEquals(RecognizerPolicy.Action.Ignore, p.onError(RecognizerPolicy.ERROR_CLIENT))
        assertEquals(RecognizerPolicy.Action.Ignore, p.onError(RecognizerPolicy.ERROR_NETWORK))
        assertEquals(RecognizerPolicy.Action.Ignore, p.onInitFailure("late"))
    }

    @Test
    fun delayedRestartWindowIsClosedByShutdownFlag() {
        val p = policy()
        p.start()
        val cont = p.onError(RecognizerPolicy.ERROR_NO_MATCH) as RecognizerPolicy.Action.Continue
        assertTrue(cont.delayMs > 0)
        p.shutdown()
        // provider re-checks policy.running before executing the delayed action
        assertFalse(p.running)
        assertEquals(RecognizerPolicy.Action.Ignore, p.onReadyForSpeech())
    }

    // 6. Bounded transient retries (no infinite churn)
    @Test
    fun transientErrorsAreRetriedOnlyBoundedTimes() {
        val p = policy()
        p.start()
        repeat(RecognizerPolicy.MAX_TRANSIENT_RETRIES) {
            val action = p.onError(RecognizerPolicy.ERROR_NO_MATCH)
            assertTrue("retry $it must continue", action is RecognizerPolicy.Action.Continue)
            assertTrue(p.running)
        }
        val finalAction = p.onError(RecognizerPolicy.ERROR_NO_MATCH)
        val halt = finalAction.haltOrNull() ?: throw AssertionError("expected Halt, got $finalAction")
        assertEquals(AsrStatus.ERROR, halt.status)
        assertFalse(p.running)
    }

    @Test
    fun successfulResultResetsTransientBudget() {
        val p = policy()
        p.start()
        repeat(RecognizerPolicy.MAX_TRANSIENT_RETRIES) {
            p.onError(RecognizerPolicy.ERROR_NO_MATCH)
        }
        p.onResult(isFinal = true)
        repeat(RecognizerPolicy.MAX_TRANSIENT_RETRIES) {
            assertTrue(p.onError(RecognizerPolicy.ERROR_NO_MATCH) is RecognizerPolicy.Action.Continue)
        }
        assertTrue(p.running)
    }
}
