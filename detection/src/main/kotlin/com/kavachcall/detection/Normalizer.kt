package com.kavachcall.detection

import java.text.Normalizer as JNormalizer
import java.util.Locale

/**
 * Text normalisation shared by all matching:
 *  - Unicode NFKC
 *  - lower-casing (Locale.ROOT)
 *  - removal of zero-width / variation characters
 *  - removal of Devanagari nukta (फ़ → फ, क़ → क …) so ASR spelling variants match
 *  - removal of punctuation and symbols except digits, letters, whitespace and ₹
 *  - whitespace collapse
 *
 * Word boundaries: ASCII keywords are matched on token/word boundaries (so "script"
 * never matches inside "description"); Devanagari keywords are matched as substrings
 * because \b does not apply to Devanagari script.
 */
object Normalizer {

    private val ZERO_WIDTH = Regex("[\\u200B\\u200C\\u200D\\uFEFF]")
    private val NUKTA = "\\u093C"
    // Keep letters (incl. Devanagari matras, category Mc/Mn via \p{M}), numbers, space, ₹.
    private val DISALLOWED = Regex("[^\\p{L}\\p{M}\\p{N}\\s₹]")
    private val SPACES = Regex("\\s+")

    fun normalize(raw: String): String {
        if (raw.isEmpty()) return ""
        var s = JNormalizer.normalize(raw, JNormalizer.Form.NFKC)
        s = s.lowercase(Locale.ROOT)
        s = ZERO_WIDTH.replace(s, "")
        s = s.replace(Regex(NUKTA), "")
        s = DISALLOWED.replace(s, " ")
        s = SPACES.replace(s, " ").trim()
        return s
    }

    fun tokens(normalized: String): List<String> =
        normalized.split(' ').filter { it.isNotBlank() }

    fun isAscii(s: String): Boolean = s.all { it.code < 128 }

    /** Levenshtein distance with early exit at [maxDistance] (returns maxDistance+1 when exceeded). */
    fun editDistance(a: String, b: String, maxDistance: Int = Int.MAX_VALUE): Int {
        if (a == b) return 0
        if (kotlin.math.abs(a.length - b.length) > maxDistance) return maxDistance + 1
        var prev = IntArray(b.length + 1) { it }
        var curr = IntArray(b.length + 1)
        for (i in a.indices) {
            curr[0] = i + 1
            var rowMin = curr[0]
            for (j in b.indices) {
                val cost = if (a[i] == b[j]) 0 else 1
                // dp[i+1][j+1] = min(dp[i][j+1] + 1 (deletion), dp[i+1][j] + 1 (insertion), dp[i][j] + cost)
                curr[j + 1] = minOf(prev[j + 1] + 1, curr[j] + 1, prev[j] + cost)
                if (curr[j + 1] < rowMin) rowMin = curr[j + 1]
            }
            if (rowMin > maxDistance) return maxDistance + 1
            val tmp = prev; prev = curr; curr = tmp
        }
        return prev[b.length]
    }

    /** True when [keyword] (single token or phrase) occurs in [text] honouring ASCII word boundaries. */
    fun keywordMatches(keyword: String, text: String, tokens: List<String>): Boolean {
        val kw = keyword.trim()
        if (kw.isEmpty()) return false
        return if (isAscii(kw)) {
            if (kw.contains(' ')) {
                // Phrase: boundary-checked literal.
                val pattern = "(?<![a-z0-9])" + java.util.regex.Pattern.quote(kw) + "(?![a-z0-9])"
                Regex(pattern).containsMatchIn(text)
            } else {
                if (tokens.any { it == kw }) return true
                // ASR misspelling tolerance: edit distance ≤ 1 for tokens of similar length.
                if (kw.length >= 5) {
                    tokens.any { t ->
                        t.length >= kw.length - 1 && t.length <= kw.length + 1 &&
                            editDistance(t, kw, 1) <= 1
                    }
                } else false
            }
        } else {
            // Devanagari / non-ASCII: substring match (word boundaries do not apply),
            // plus fuzzy single-token tolerance for longer keywords.
            if (text.contains(kw)) return true
            if (kw.length >= 5 && !kw.contains(' ')) {
                tokens.any { t ->
                    t.length >= kw.length - 2 && t.length <= kw.length + 2 &&
                        editDistance(t, kw, 1) <= 1
                }
            } else false
        }
    }
}
