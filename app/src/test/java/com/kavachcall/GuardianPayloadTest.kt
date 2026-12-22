package com.kavachcall

import com.kavachcall.data.guardian.GuardianPayload
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Hard privacy guarantees for the guardian alert payload (MASTER_PROMPT §7):
 * only minimal metadata keys; never audio or transcripts; JSON-escaped strings.
 */
class GuardianPayloadTest {

    private val sample = GuardianPayload.build(
        eventId = "evt-123",
        timestampMs = 1_700_000_000_000L,
        tier = "ORANGE",
        score = 64,
        stages = listOf("AUTHORITY_FEAR", "FINANCIAL_EXTRACTION"),
        consentToken = "ct-abc",
    )

    @Test
    fun payloadContainsExactlyTheAllowedKeys() {
        val keys = GuardianPayload.keysOf(sample)
        assertEquals(GuardianPayload.allowedKeys.toSet(), keys.toSet())
        assertEquals(6, keys.size)
    }

    @Test
    fun payloadNeverContainsAudioOrTranscriptMaterial() {
        val forbidden = listOf(
            "audio", "transcript", "pcm", "wav", "mp3", "recording",
            "text", "utterance", "speech",
        )
        for (word in forbidden) {
            assertFalse(
                "payload must not mention $word: $sample",
                sample.contains(word, ignoreCase = true),
            )
        }
    }

    @Test
    fun payloadCarriesScoreTierAndStagesVerbatim() {
        assertTrue(sample.contains("\"score\":64"))
        assertTrue(sample.contains("\"tier\":\"ORANGE\""))
        assertTrue(sample.contains("\"AUTHORITY_FEAR\""))
        assertTrue(sample.contains("\"FINANCIAL_EXTRACTION\""))
        assertTrue(sample.contains("\"eventId\":\"evt-123\""))
        assertTrue(sample.contains("\"consentToken\":\"ct-abc\""))
    }

    @Test
    fun jsonStringsAreEscaped() {
        val nasty = GuardianPayload.build(
            eventId = "evt-\"\\\n<>&",
            timestampMs = 1L,
            tier = "LOW",
            score = 5,
            stages = emptyList(),
            consentToken = "t",
        )
        assertTrue(nasty.contains("evt-\\\"\\\\\\n\\u003c\\u003e\\u0026"))
        // must remain a single-line JSON object
        assertFalse(nasty.contains("\n"))
    }

    @Test
    fun scoreBoundsAreEnforced() {
        try {
            GuardianPayload.build("e", 1L, "LOW", 101, emptyList(), "t")
            throw AssertionError("score 101 must be rejected")
        } catch (e: IllegalArgumentException) {
            // expected
        }
        try {
            GuardianPayload.build("e", 1L, "LOW", -1, emptyList(), "t")
            throw AssertionError("score -1 must be rejected")
        } catch (e: IllegalArgumentException) {
            // expected
        }
    }

    @Test
    fun emptyEventIdIsRejected() {
        try {
            GuardianPayload.build("", 1L, "LOW", 1, emptyList(), "t")
            throw AssertionError("blank eventId must be rejected")
        } catch (e: IllegalArgumentException) {
            // expected
        }
    }
}
