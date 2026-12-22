package com.kavachcall.detection

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MatchingTest {

    @Test
    fun `authority pattern matches hindi arrest threat`() {
        val r = CoercionEngine().ingest("आपको अभी पुलिस गिरफ्तार करेगी", 0L, "demo")
        assertTrue(r.matchedStages.contains(CoercionStage.AUTHORITY_FEAR))
    }

    @Test
    fun `financial pattern matches english transfer request`() {
        val r = CoercionEngine().ingest("Please transfer the money immediately to this account", 0L, "demo")
        assertTrue(r.matchedStages.contains(CoercionStage.FINANCIAL_EXTRACTION))
    }

    @Test
    fun `isolation pattern matches hinglish secrecy demand`() {
        val r = CoercionEngine().ingest("Yeh baat kisi ko mat batana", 0L, "demo")
        assertTrue(r.matchedStages.contains(CoercionStage.ISOLATION_URGENCY))
    }

    @Test
    fun `collocation requires companion concept — police alone is not evidence`() {
        val engine = CoercionEngine()
        val alone = engine.ingest("Main police se baat kar raha hoon", 0L, "demo")
        assertFalse(
            "police alone must not create authority evidence, got=${alone.stageScores}",
            alone.stageScores.getValue(CoercionStage.AUTHORITY_FEAR) > 0,
        )
        val pressured = engine.ingest("Police aapko abhi arrest karegi", 1_000L, "demo")
        assertTrue(
            pressured.stageScores.getValue(CoercionStage.AUTHORITY_FEAR) > 0,
        )
    }

    @Test
    fun `asr misspelling of single token keyword still matches via fuzzy matching`() {
        val r = CoercionEngine().ingest("The warrnt is completely fake", 0L, "demo")
        assertTrue(r.matchedStages.contains(CoercionStage.AUTHORITY_FEAR))
        val r2 = CoercionEngine().ingest("kya aapko anydesck install karna hai", 0L, "demo")
        assertTrue(r2.matchedStages.contains(CoercionStage.FINANCIAL_EXTRACTION))
    }

    @Test
    fun `hinglish transliteration of arrest threat matches`() {
        val r = CoercionEngine().ingest("police aapko girftaar karegi", 0L, "demo")
        assertTrue(
            "expected authority evidence, got=${r.stageScores}",
            r.matchedStages.contains(CoercionStage.AUTHORITY_FEAR),
        )
    }

    @Test
    fun `stage classification is precise — financial only utterance matches only financial stage`() {
        val r = CoercionEngine().ingest("UPI PIN bataiye turant", 0L, "demo")
        assertTrue(r.matchedStages.contains(CoercionStage.FINANCIAL_EXTRACTION))
        assertFalse(r.matchedStages.contains(CoercionStage.AUTHORITY_FEAR))
        assertFalse(r.matchedStages.contains(CoercionStage.ISOLATION_URGENCY))
    }
}
