package com.kavachcall.detection

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.roundToInt

/**
 * Runs the labelled synthetic corpus (≥100 scenarios, MASTER_PROMPT §8) through a
 * fresh engine per row and reports precision / recall / F1 / false-positive rate for
 * disruptive alerts (Orange/Red) plus exact-tier accuracy.
 *
 * Synthetic results do NOT establish real-world accuracy — printed with every run.
 */
class CorpusMetricsTest {

    private data class Row(
        val id: String,
        val category: String,
        val language: String,
        val expected: RiskTier,
        val text: String,
    )

    private fun loadRows(): List<Row> {
        val fromClasspath = javaClass.classLoader?.getResourceAsStream("corpus.tsv")
            ?.bufferedReader()?.use { it.readText() }
        val raw = fromClasspath
            ?: File(System.getProperty("corpus.file") ?: "src/test/resources/corpus.tsv")
                .takeIf { it.exists() }?.readText()
            ?: error("corpus.tsv not found on classpath or via corpus.file property")
        return raw.lineSequence()
            .filter { it.isNotBlank() && !it.startsWith("#") }
            .mapIndexed { idx, line ->
                val parts = line.split('\t')
                require(parts.size == 5) { "line ${idx + 1}: expected 5 tab-separated fields, got ${parts.size}" }
                Row(
                    id = parts[0],
                    category = parts[1],
                    language = parts[2],
                    expected = RiskTier.valueOf(parts[3].trim()),
                    text = parts[4],
                )
            }
            .toList()
    }

    /** Segments separated by " ||| " get timestamps 0, 30s, 60s… unless a segment
     *  starts with an explicit "{ms}" marker (used by expiry scenarios). */
    private fun runRow(row: Row): RiskResult {
        val engine = CoercionEngine()
        val segments = row.text.split(" ||| ")
        var lastTs = 0L
        var index = 0
        var result = RiskResult.empty(0L)
        for (seg in segments) {
            val ts: Long
            val body: String
            val m = Regex("^\\{(\\d+)}(.*)$").matchEntire(seg)
            if (m != null) {
                ts = m.groupValues[1].toLong()
                body = m.groupValues[2]
            } else {
                ts = index * 30_000L
                body = seg
            }
            lastTs = ts
            result = engine.ingest(body, ts, "demo")
            index++
        }
        if (segments.size > 1) result = engine.evaluate(lastTs)
        return result
    }

    @Test
    fun `corpus has at least 100 labelled scenarios across required categories`() {
        val rows = loadRows()
        assertTrue("corpus rows = ${rows.size}", rows.size >= 100)
        val categories = rows.map { it.category }.toSet()
        for (required in listOf(
            "normal_family", "news", "educational", "parcel", "banking",
            "isolated_authority", "isolated_urgency", "isolated_financial",
            "two_stage", "three_stage", "hindi", "hinglish", "asr_errors",
            "duplicates", "expiry",
        )) {
            assertTrue("missing category $required", categories.contains(required))
        }
    }

    @Test
    fun `synthetic corpus metrics meet the MVP gate`() {
        val rows = loadRows()
        var tp = 0; var fp = 0; var fn = 0; var tn = 0
        var tierCorrect = 0
        var redTp = 0; var redFn = 0; var redFp = 0
        val failures = mutableListOf<String>()

        for (row in rows) {
            val actual = runRow(row)
            val expectedPos = row.expected == RiskTier.ORANGE || row.expected == RiskTier.RED
            val actualPos = actual.tier == RiskTier.ORANGE || actual.tier == RiskTier.RED
            when {
                expectedPos && actualPos -> tp++
                !expectedPos && actualPos -> {
                    fp++
                    failures.add("${row.id} [${row.category}] expected=${row.expected} actual=${actual.tier} score=${actual.score}")
                }
                expectedPos && !actualPos -> {
                    fn++
                    failures.add("${row.id} [${row.category}] expected=${row.expected} actual=${actual.tier} score=${actual.score}")
                }
                else -> tn++
            }
            if (actual.tier == row.expected) tierCorrect++ else {
                failures.add("${row.id} [${row.category}] tier expected=${row.expected} actual=${actual.tier} score=${actual.score} stages=${actual.matchedStages}")
            }
            if (row.expected == RiskTier.RED) {
                if (actual.tier == RiskTier.RED) redTp++ else redFn++
            } else if (actual.tier == RiskTier.RED) redFp++
        }

        val precision = tp.toDouble() / (tp + fp).coerceAtLeast(1)
        val recall = tp.toDouble() / (tp + fn).coerceAtLeast(1)
        val f1 = if (precision + recall > 0) 2 * precision * recall / (precision + recall) else 0.0
        val fpr = fp.toDouble() / (fp + tn).coerceAtLeast(1)
        val fnr = fn.toDouble() / (fn + tp).coerceAtLeast(1)
        val tierAcc = tierCorrect.toDouble() / rows.size

        println("=== SYNTHETIC CORPUS METRICS (not real-world accuracy) ===")
        println("rows=${rows.size} positives=${tp + fn} negatives=${tn + fp}")
        println("disruptive(Orange+): precision=${"%.3f".format(precision)} recall=${"%.3f".format(recall)} f1=${"%.3f".format(f1)}")
        println("false_positive_rate=${"%.3f".format(fpr)} false_negative_rate=${"%.3f".format(fnr)}")
        println("exact_tier_accuracy=${"%.3f".format(tierAcc)}")
        println("red: tp=$redTp fn=$redFn fp=$redFp (single keyword must never produce red: fp check)")
        if (failures.isNotEmpty()) {
            println("--- tier failures ---")
            failures.forEach { println(it) }
        }

        assertTrue("precision=${"%.3f".format(precision)} < 0.85", precision >= 0.85)
        assertTrue("recall=${"%.3f".format(recall)} < 0.85", recall >= 0.85)
        assertTrue("f1=${"%.3f".format(f1)} < 0.85", f1 >= 0.85)
        assertTrue("fpr=${"%.3f".format(fpr)} > 0.05", fpr <= 0.05)
        assertTrue("no scenario may produce RED unless labelled RED: fp=$redFp", redFp == 0)
        assertTrue("tier accuracy=${"%.3f".format(tierAcc)} < 0.80", tierAcc >= 0.80)
    }

    @Test
    fun `runRow helper is deterministic`() {
        val rows = loadRows()
        val first = rows.map { runRow(it).tier }
        val second = rows.map { runRow(it).tier }
        assertEquals(first, second)
    }
}
