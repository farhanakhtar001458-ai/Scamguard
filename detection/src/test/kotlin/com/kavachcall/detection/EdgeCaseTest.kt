package com.kavachcall.detection

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Empty, garbled, adversarial and boundary inputs must never crash or exceed bounds. */
class EdgeCaseTest {

    @Test
    fun `empty input yields low with no crash`() {
        val r = CoercionEngine().ingest("", 0L)
        assertEquals(0, r.score)
        assertEquals(RiskTier.LOW, r.tier)
    }

    @Test
    fun `whitespace only input yields low`() {
        val r = CoercionEngine().ingest("   \n\t  ", 0L)
        assertEquals(RiskTier.LOW, r.tier)
    }

    @Test
    fun `pure punctuation and emoji input yields low`() {
        val r = CoercionEngine().ingest("?!?! %% ??? 🤖🔥 ₹₹ ₹%*()", 0L)
        assertEquals(RiskTier.LOW, r.tier)
        assertEquals(0, r.score)
    }

    @Test
    fun `mixed scam text with emoji still scores within bounds`() {
        val r = CoercionEngine().ingest(
            "🚨 digital arrest 🚨 किसी को मत बताना 💸 पैसे भेजें",
            0L,
        )
        assertTrue(r.score in 0..100)
        assertTrue(r.tier != RiskTier.LOW)
    }

    @Test
    fun `very long input stays bounded and fast`() {
        val chunk = "पुलिस गिरफ्तार करेगी पैसे भेजें किसी को मत बताना "
        val text = chunk.repeat(500) // ~25k chars
        val start = System.currentTimeMillis()
        val r = CoercionEngine().ingest(text, 0L)
        val elapsed = System.currentTimeMillis() - start
        assertTrue(r.score in 0..100)
        assertTrue("engine took ${elapsed}ms", elapsed < 5_000)
    }

    @Test
    fun `garbage asr output with scattered letters yields low`() {
        val r = CoercionEngine().ingest("x q z j k v b n m w r s t y", 0L)
        assertEquals(RiskTier.LOW, r.tier)
    }

    @Test
    fun `repeated evaluation is stable`() {
        val engine = CoercionEngine()
        engine.ingest("आपको गिरफ्तार किया जाएगा", 10_000L)
        val a = engine.evaluate(20_000L)
        val b = engine.evaluate(20_000L)
        assertEquals(a, b)
    }

    @Test
    fun `reasons never embed the full raw utterance`() {
        val sentence = "आपको अभी गिरफ्तार किया जाएगा इसलिए तुरंत पैसे भेजें वरना जेल भेज देंगे"
        val r = CoercionEngine().ingest(sentence, 0L)
        assertTrue(r.reasons.isNotEmpty())
        for (reason in r.reasons) {
            assertTrue("reason must not embed full utterance: $reason", !reason.contains(sentence))
            assertTrue("reason too long: $reason", reason.length < 200)
        }
    }

    @Test
    fun `negative evaluation time does not crash`() {
        val engine = CoercionEngine()
        engine.ingest("digital arrest", -5_000L)
        val r = engine.evaluate(-10_000L)
        assertTrue(r.score in 0..100)
    }
}
