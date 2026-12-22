package com.kavachcall.detection

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WindowDuplicateTest {

    @Test
    fun `evidence expires outside the 90 second window`() {
        val engine = CoercionEngine()
        val red = engine.ingest(
            "आपको गिरफ्तार करेगी पुलिस जेल भेजेंगे किसी को मत बताना फोन मत काटो " +
                "पैसे भेजें ट्रांसफर करें upi pin बताएं",
            0L,
        )
        assertEquals(RiskTier.RED, red.tier)

        // Still active just inside the window.
        val at89 = engine.evaluate(89_000L)
        assertEquals(RiskTier.RED, at89.tier)

        // Expired just outside the window.
        val at91 = engine.evaluate(91_000L)
        assertEquals(RiskTier.LOW, at91.tier)
        assertEquals(0, at91.score)
        assertTrue(at91.reasons.isEmpty())
    }

    @Test
    fun `duplicate phrase within suppression window does not inflate score`() {
        val single = CoercionEngine().ingest("आपको गिरफ्तार किया जाएगा", 0L)
        val engine = CoercionEngine()
        engine.ingest("आपको गिरफ्तार किया जाएगा", 0L)
        val twice = engine.ingest("आपको गिरफ्तार किया जाएगा", 5_000L)
        assertEquals(single.score, twice.score)
        assertEquals(single.stageScores, twice.stageScores)
    }

    @Test
    fun `same phrase after suppression window counts as new emphasis`() {
        val engine = CoercionEngine()
        engine.ingest("आपको गिरफ्तार किया जाएगा", 0L)
        val first = engine.evaluate(1_000L)
        val second = engine.ingest("आपको गिरफ्तार किया जाएगा", 11_000L)
        assertTrue(
            "expected evidence to accumulate after suppression window: " +
                "first=${first.stageScores} second=${second.stageScores}",
            second.stageScores.getValue(CoercionStage.AUTHORITY_FEAR) >
                first.stageScores.getValue(CoercionStage.AUTHORITY_FEAR),
        )
    }

    @Test
    fun `different phrases of same stage accumulate`() {
        val engine = CoercionEngine()
        engine.ingest("आपको गिरफ्तार किया जाएगा", 0L)
        val one = engine.evaluate(1_000L)
        engine.ingest("जेल में डालेंगे", 2_000L)
        val two = engine.evaluate(2_000L)
        assertTrue(
            two.stageScores.getValue(CoercionStage.AUTHORITY_FEAR) >
                one.stageScores.getValue(CoercionStage.AUTHORITY_FEAR),
        )
    }

    @Test
    fun `out of order timestamps are stable — old events expire against evaluation time`() {
        val engine = CoercionEngine()
        // Newer event arrives first.
        engine.ingest("आपको गिरफ्तार किया जाएगा", 200_000L)
        // Older event arrives later.
        engine.ingest("पैसे भेजें ट्रांसफर करें", 50_000L)
        val r = engine.evaluate(200_000L)
        // 200_000 - 50_000 = 150s > 90s window → financial event expired.
        assertEquals(0, r.stageScores.getValue(CoercionStage.FINANCIAL_EXTRACTION))
        assertTrue(r.stageScores.getValue(CoercionStage.AUTHORITY_FEAR) > 0)
        assertEquals(200_000L, r.evaluatedAtMs)
    }

    @Test
    fun `custom window size is respected`() {
        val engine = CoercionEngine(DetectionConfig(windowMs = 10_000L))
        engine.ingest("आपको गिरफ्तार किया जाएगा", 0L)
        assertTrue("event alive inside custom window", engine.evaluate(5_000L).score > 0)
        assertEquals(0, engine.evaluate(11_000L).score)
    }

    @Test
    fun `reset clears all evidence`() {
        val engine = CoercionEngine()
        engine.ingest(
            "आपको गिरफ्तार करेगी किसी को मत बताना पैसे भेजें",
            0L,
        )
        assertTrue(engine.evaluate(0L).score > 0)
        engine.reset()
        val after = engine.evaluate(0L)
        assertEquals(0, after.score)
        assertEquals(RiskTier.LOW, after.tier)
        assertTrue(engine.activeEvidence(0L).isEmpty())
    }

    @Test
    fun `activeEvidence reflects window contents`() {
        val engine = CoercionEngine()
        engine.ingest("आपको गिरफ्तार किया जाएगा", 0L)
        engine.ingest("पैसे भेजें", 5_000L)
        assertEquals(2, engine.activeEvidence(5_000L).size)
        assertEquals(1, engine.activeEvidence(94_000L).size) // first expired (94s > 90s)
        assertEquals(0, engine.activeEvidence(120_000L).size)
    }
}
