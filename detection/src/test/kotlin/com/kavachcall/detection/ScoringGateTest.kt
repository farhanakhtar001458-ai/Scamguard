package com.kavachcall.detection

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Exact rule verification for scoring, thresholds and the multi-stage safety gates
 * (MASTER_PROMPT §6 Phase 1: "Document the exact rule").
 */
class ScoringGateTest {

    private fun customEngine(
        authority: Float,
        isolation: Float,
        financial: Float,
        patterns: List<PhrasePattern>,
    ) = CoercionEngine(
        DetectionConfig(
            authorityWeight = authority,
            isolationWeight = isolation,
            financialWeight = financial,
        ),
        patterns,
    )

    private fun pattern(id: String, stage: CoercionStage, weight: Int) =
        PhrasePattern(id, stage, weight, listOf("kx$id"), emptyList(), "test pattern $id")

    @Test
    fun `score is bounded between zero and one hundred`() {
        val engine = CoercionEngine()
        val r = engine.ingest(
            "पुलिस गिरफ्तार जेल वारंट fir दर्ज कानूनी कार्रवाई जुर्माना भरना " +
                "किसी को मत बताना फोन मत काटो तुरंत करो खत्म हो जाएगा " +
                "पैसे भेजें ट्रांसफर करें upi pin otp बताएं anydesk स्क्रीन शेयर",
            0L,
        )
        assertTrue(r.score in 0..100)
        assertTrue(r.tier == RiskTier.RED)
    }

    @Test
    fun `single stage can never produce red — gate caps to amber`() {
        val engine = customEngine(
            authority = 0.70f, isolation = 0.15f, financial = 0.15f,
            patterns = listOf(pattern("a1", CoercionStage.AUTHORITY_FEAR, 100)),
        )
        val r = engine.ingest("kxa1", 0L)
        assertEquals(70, r.score)
        assertEquals(RiskTier.AMBER, r.tier)
        assertTrue(r.gated)
        assertTrue(r.gateReason!!.contains("single"))
    }

    @Test
    fun `two stages with default weights reach orange but never red`() {
        val engine = CoercionEngine()
        val r = engine.ingest(
            "आपको गिरफ्तार किया जाएगा जेल में डालेंगे वारंट नोटिस आया " +
                "किसी को मत बताना फोन मत काटो अभी तुरंत करो",
            0L,
        )
        assertEquals(setOf(CoercionStage.AUTHORITY_FEAR, CoercionStage.ISOLATION_URGENCY), r.matchedStages)
        assertEquals(RiskTier.ORANGE, r.tier)
        assertFalse(r.gated)
        assertTrue(r.score in 60..79)
    }

    @Test
    fun `three stages strong produce red`() {
        val engine = CoercionEngine()
        val r = engine.ingest(
            "आपको गिरफ्तार करेगी पुलिस जेल भेजेंगे " +
                "किसी को मत बताना फोन मत काटो " +
                "अभी पैसे भेजें ट्रांसफर करें upi pin बताएं",
            0L,
        )
        assertEquals(CoercionStage.entries.toSet(), r.matchedStages)
        assertEquals(RiskTier.RED, r.tier)
        assertTrue(r.score >= 80)
    }

    @Test
    fun `red additionally requires score at least 80 even with three stages`() {
        val engine = customEngine(
            authority = 0.30f, isolation = 0.35f, financial = 0.35f,
            patterns = listOf(
                pattern("a1", CoercionStage.AUTHORITY_FEAR, 100),
                pattern("i1", CoercionStage.ISOLATION_URGENCY, 100),
                pattern("f1", CoercionStage.FINANCIAL_EXTRACTION, 40),
            ),
        )
        val r = engine.ingest("kxa1 kxi1 kxf1", 0L)
        assertEquals(79, r.score)
        assertEquals(CoercionStage.entries.toSet(), r.matchedStages)
        assertEquals(RiskTier.ORANGE, r.tier)

        val engine2 = customEngine(
            authority = 0.30f, isolation = 0.35f, financial = 0.35f,
            patterns = listOf(
                pattern("a1", CoercionStage.AUTHORITY_FEAR, 100),
                pattern("i1", CoercionStage.ISOLATION_URGENCY, 100),
                pattern("f1", CoercionStage.FINANCIAL_EXTRACTION, 50),
            ),
        )
        val r2 = engine2.ingest("kxa1 kxi1 kxf1", 0L)
        assertEquals(83, r2.score)
        assertEquals(RiskTier.RED, r2.tier)
    }

    @Test
    fun `two stages can never produce red — gate caps to orange with skewed weights`() {
        val engine = customEngine(
            authority = 0.50f, isolation = 0.50f, financial = 0.0f,
            patterns = listOf(
                pattern("a1", CoercionStage.AUTHORITY_FEAR, 100),
                pattern("i1", CoercionStage.ISOLATION_URGENCY, 100),
            ),
        )
        val r = engine.ingest("kxa1 kxi1", 0L)
        assertEquals(100, r.score)
        assertEquals(RiskTier.ORANGE, r.tier)
        assertTrue(r.gated)
        assertTrue(r.gateReason!!.contains("three"))
    }

    @Test
    fun `lone keyword never produces red`() {
        val r = CoercionEngine().ingest("digital arrest", 0L)
        assertTrue(r.score < 30)
        assertEquals(RiskTier.LOW, r.tier)
    }

    @Test
    fun `zero stages always produce low`() {
        val r = CoercionEngine().ingest("namaste kaise hain aap theek hain", 0L)
        assertEquals(0, r.score)
        assertEquals(RiskTier.LOW, r.tier)
        assertTrue(r.matchedStages.isEmpty())
    }

    @Test
    fun `custom amber threshold is respected`() {
        val engine = CoercionEngine(DetectionConfig(amberThreshold = 10))
        val r = engine.ingest("zzza1", 0L) // placeholder never matches bank; use bank pattern:
        val r2 = CoercionEngine(DetectionConfig(amberThreshold = 10))
            .ingest("आपको गिरफ्तार किया जाएगा", 0L)
        assertTrue(r.score in 0..100)
        assertEquals(RiskTier.AMBER, r2.tier) // 0.30 * 40 = 12 >= 10
    }
}
