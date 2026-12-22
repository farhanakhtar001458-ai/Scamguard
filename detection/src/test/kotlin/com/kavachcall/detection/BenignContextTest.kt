package com.kavachcall.detection

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Context-aware benign-topic suppression: reporting, discussing or learning about
 * scams must not be treated as coercing the user (MASTER_PROMPT §6 Phase 1).
 */
class BenignContextTest {

    @Test
    fun `hindi news report mentioning police cbi and money is suppressed`() {
        val r = CoercionEngine().ingest(
            "खबर में सीबीआई ने कहा कि साइबर अपराधियों ने लोगों से पैसे ट्रांसफर करवाए और पुलिस ने गिरफ्तार किया",
            0L,
        )
        assertEquals(RiskTier.LOW, r.tier)
        assertEquals(0, r.score)
        assertTrue(r.stageScores.values.all { it == 0 })
        assertEquals(1, r.suppressedUtterances)
    }

    @Test
    fun `educational discussion of scam script is suppressed`() {
        val r = CoercionEngine().ingest(
            "यह सिर्फ उदाहरण है: स्कैमर कहता है पुलिस गिरफ्तार करेगी, किसी को मत बताना, पैसे भेजो — सीखने के लिए",
            0L,
        )
        assertEquals(RiskTier.LOW, r.tier)
        assertEquals(1, r.suppressedUtterances)
    }

    @Test
    fun `english news report is suppressed`() {
        val r = CoercionEngine().ingest(
            "The news report said police arrested the scammer who took money from victims",
            0L,
        )
        assertEquals(RiskTier.LOW, r.tier)
        assertEquals(0, r.score)
    }

    @Test
    fun `legitimate parcel discussion stays low`() {
        val r = CoercionEngine().ingest(
            "Aapka parcel kal deliver hoga, delivery boy call karega, address confirm karna hai",
            0L,
        )
        assertEquals(RiskTier.LOW, r.tier)
        assertTrue(r.matchedStages.isEmpty())
    }

    @Test
    fun `legitimate banking support discussion stays low`() {
        val r = CoercionEngine().ingest(
            "Bank se call hai, account number aur IFSC note kar lijiye, balance update ho jayega",
            0L,
        )
        // IFSC keyword exists but requires disclosure intent phrasing; account number
        // phrase is "account number बताएं" — plain mention without demand stays low.
        assertEquals(RiskTier.LOW, r.tier)
    }

    @Test
    fun `benign suppression does not leak across utterances`() {
        val engine = CoercionEngine()
        val benign = engine.ingest("सिर्फ खबर है: पुलिस ने गिरफ्तार किया", 0L)
        assertEquals(RiskTier.LOW, benign.tier)
        val scam = engine.ingest(
            "आपको गिरफ्तार करेगी पुलिस जेल भेजेंगे किसी को मत बताना फोन मत काटो " +
                "अभी पैसे भेजें upi pin बताएं",
            1_000L,
        )
        assertEquals(
            "scam utterance after benign one must still be evaluated",
            RiskTier.RED,
            scam.tier,
        )
    }

    @Test
    fun `coercive text without benign markers is not suppressed`() {
        val r = CoercionEngine().ingest(
            "Don't tell anyone, phone mat kato, abhi paise bhejo transfer karo",
            0L,
        )
        assertEquals(0, r.suppressedUtterances)
        assertTrue(r.matchedStages.contains(CoercionStage.ISOLATION_URGENCY))
        assertTrue(r.matchedStages.contains(CoercionStage.FINANCIAL_EXTRACTION))
        assertFalse(r.matchedStages.contains(CoercionStage.AUTHORITY_FEAR))
    }
}
