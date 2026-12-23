package com.kavachcall.detection

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NormalizerTest {

    @Test
    fun `devanagari words and matras are preserved`() {
        val n = Normalizer.normalize("नमस्ते, दोस्तों!")
        assertTrue("got=$n", n.contains("नमस्ते"))
        assertTrue("got=$n", n.contains("दोस्तों"))
    }

    @Test
    fun `punctuation and symbols are stripped but digits kept`() {
        val n = Normalizer.normalize("क्या? 10 मिनट… में! (पैसे) ₹500")
        assertEquals("क्या 10 मिनट में पैसे ₹500", n)
    }

    @Test
    fun `lowercasing is locale-independent`() {
        assertEquals("cbc जाँच", Normalizer.normalize("CBC जाँच"))
        assertEquals("anydesk खोलो", Normalizer.normalize("AnyDesk खोलो"))
    }

    @Test
    fun `devanagari nukta variants normalize to base letters`() {
        // फ़ (फ + nukta) must match फ
        val n = Normalizer.normalize("फ़ाइल भेजो")
        assertTrue("got=$n", n.contains("फाइल"))
        assertFalse("nukta removed", n.contains("\u093C"))
    }

    @Test
    fun `zero width characters are removed`() {
        val n = Normalizer.normalize("प\u200Bैसे\u200C भेजो")
        assertEquals("पैसे भेजो", n)
    }

    @Test
    fun `empty and whitespace only inputs normalize to empty`() {
        assertEquals("", Normalizer.normalize(""))
        assertEquals("", Normalizer.normalize("   \n\t "))
    }

    @Test
    fun `edit distance detects single asr errors`() {
        assertTrue(Normalizer.editDistance("tranfer", "transfer") == 1)
        assertTrue(Normalizer.editDistance("tarnsfer", "transfer") == 2)
        assertTrue(Normalizer.editDistance("girftaar", "girftaar") == 0)
        assertTrue(Normalizer.editDistance("abc", "xyz") > 1)
    }

    @Test
    fun `ascii keywords respect word boundaries`() {
        val tokens = Normalizer.tokens("the description was long")
        // "script" must NOT match inside "description"
        assertFalse(Normalizer.keywordMatches("script", "the description was long", tokens))
        val t2 = Normalizer.tokens("read the scam script")
        assertTrue(Normalizer.keywordMatches("script", "read the scam script", t2))
    }
}
