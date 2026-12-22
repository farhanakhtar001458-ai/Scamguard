package com.kavachcall.detection

import kotlin.math.roundToInt

/**
 * Deterministic, explainable three-stage coercion detection engine.
 *
 * ## Exact scoring rule (documented per MASTER_PROMPT §6 Phase 1)
 *
 * 1. Each ingested utterance is normalised ([Normalizer]) and matched against the
 *    canonical [PhraseBank] (fuzzy-tolerant for ASR errors).
 * 2. If the utterance contains a benign-context marker ([BenignMarkers] — news,
 *    education, entertainment…), its evidence is suppressed entirely: discussing
 *    scams is not coercing someone.
 * 3. Evidence lives in a configurable **90-second sliding window**; events older
 *    than the window are expired on evaluation. Re-matching the same phrase within
 *    10 seconds only refreshes its timestamp (duplicate suppression) — it never
 *    inflates the score.
 * 4. Per-stage evidence = sum of the weights of *unique* active phrase patterns for
 *    that stage, capped at 100.
 * 5. Heuristic score = round(0.30·Authority + 0.35·Isolation + 0.35·Financial) ∈ [0,100].
 *    This is a heuristic risk score, not a probability.
 * 6. Tier from score thresholds (30 / 60 / 80 → Amber / Orange / Red) **with hard gates**:
 *    - 0 matched stages → Low
 *    - 1 matched stage  → never above **Amber** (a lone match can never produce Red)
 *    - 2 matched stages → never above **Orange** (disruptive alerts need ≥ 2 stages)
 *    - Red requires **all three stages** and score ≥ 80 (stronger evidence for Red)
 * 7. Out-of-order timestamps are tolerated: expiry compares event timestamps against
 *    the caller-supplied evaluation time, never against arrival order.
 *
 * The engine is pure and side-effecting only on its own state; raw audio and full
 * transcripts are never stored here — only derived evidence metadata.
 */
class CoercionEngine(
    config: DetectionConfig = DetectionConfig(),
    rawPatterns: List<PhrasePattern> = PhraseBank.all,
) {

    private val config: DetectionConfig = config

    /** Keywords are stored human-readable and normalised once at construction so they
     *  match exactly the same transformation applied to ingested text. */
    private val patterns: List<PhrasePattern> = rawPatterns.map { p ->
        p.copy(
            keywords = p.keywords.map { Normalizer.normalize(it) }.filter { it.isNotEmpty() },
            requiresAny = p.requiresAny.map { Normalizer.normalize(it) }.filter { it.isNotEmpty() },
        )
    }.filter { it.keywords.isNotEmpty() }

    private val events = mutableListOf<EvidenceEvent>()
    private var suppressedUtterances = 0

    /** Ingest one utterance and return the risk result evaluated at [timestampMs]. */
    fun ingest(text: String, timestampMs: Long, sourceMode: String = "demo"): RiskResult {
        val normalized = Normalizer.normalize(text)
        if (normalized.isEmpty()) {
            return evaluate(timestampMs)
        }
        val tokens = Normalizer.tokens(normalized)
        val matched = matchPatterns(normalized, tokens)

        if (matched.isNotEmpty() && BenignMarkers.isBenign(normalized, tokens)) {
            suppressedUtterances += 1
            // Evidence is intentionally NOT recorded for this utterance.
        } else {
            for ((pattern, matchedOn) in matched) {
                val existingIdx = events.indexOfLast {
                    it.patternId == pattern.id && it.stage == pattern.stage
                }
                if (existingIdx >= 0 &&
                    timestampMs - events[existingIdx].timestampMs < config.duplicateSuppressionMs
                ) {
                    // Duplicate suppression: refresh timestamp only, no extra strength.
                    val old = events[existingIdx]
                    if (timestampMs > old.timestampMs) {
                        events[existingIdx] = old.copy(timestampMs = timestampMs, matchedOn = matchedOn)
                    }
                } else {
                    events.add(
                        EvidenceEvent(
                            stage = pattern.stage,
                            timestampMs = timestampMs,
                            patternId = pattern.id,
                            matchedOn = matchedOn,
                            strength = pattern.weight,
                            reason = pattern.reason,
                            sourceMode = sourceMode,
                        )
                    )
                }
            }
        }
        return evaluate(timestampMs)
    }

    /** Evaluate current window state at [atMs] (caller supplies time — supports out-of-order input). */
    fun evaluate(atMs: Long): RiskResult {
        // Sliding-window expiry: drop events older than the window relative to atMs.
        events.removeAll { it.timestampMs < atMs - config.windowMs }

        val stageScores = LinkedHashMap<CoercionStage, Int>()
        for (stage in CoercionStage.entries) {
            val sum = events.filter { it.stage == stage }.sumOf { it.strength }
            stageScores[stage] = sum.coerceAtMost(config.maxStageEvidence)
        }

        val matchedStages = stageScores.filterValues { it > 0 }.keys.toSet()
        val total = (
            config.authorityWeight * stageScores.getValue(CoercionStage.AUTHORITY_FEAR) +
                config.isolationWeight * stageScores.getValue(CoercionStage.ISOLATION_URGENCY) +
                config.financialWeight * stageScores.getValue(CoercionStage.FINANCIAL_EXTRACTION)
            ).roundToInt().coerceIn(0, 100)

        val baseTier = when {
            total >= config.redThreshold -> RiskTier.RED
            total >= config.orangeThreshold -> RiskTier.ORANGE
            total >= config.amberThreshold -> RiskTier.AMBER
            else -> RiskTier.LOW
        }

        var tier = baseTier
        var gated = false
        var gateReason: String? = null
        if (matchedStages.size <= 1 && baseTier > RiskTier.AMBER) {
            tier = RiskTier.AMBER
            gated = true
            gateReason = "A single behavioural stage cannot exceed Amber"
        } else if (matchedStages.size == 2 && baseTier == RiskTier.RED) {
            tier = RiskTier.ORANGE
            gated = true
            gateReason = "Red requires all three behavioural stages"
        }

        val reasons = events
            .sortedWith(compareByDescending<EvidenceEvent> { it.strength }.thenByDescending { it.timestampMs })
            .distinctBy { it.patternId }
            .take(config.maxReasons)
            .map { "${it.stage.display}: ${it.reason} (matched «${it.matchedOn}»)" }

        return RiskResult(
            score = total,
            tier = tier,
            matchedStages = matchedStages,
            reasons = reasons,
            stageScores = stageScores,
            evaluatedAtMs = atMs,
            gated = gated,
            gateReason = gateReason,
            suppressedUtterances = suppressedUtterances,
        )
    }

    /** Active (non-expired) evidence at [atMs], for explainability screens. */
    fun activeEvidence(atMs: Long): List<EvidenceEvent> =
        events.filter { it.timestampMs >= atMs - config.windowMs }
            .sortedByDescending { it.timestampMs }

    fun reset() {
        events.clear()
        suppressedUtterances = 0
    }

    fun config(): DetectionConfig = config

    private fun matchPatterns(
        normalized: String,
        tokens: List<String>,
    ): List<Pair<PhrasePattern, String>> {
        val out = ArrayList<Pair<PhrasePattern, String>>()
        for (p in patterns) {
            val keywordHit = p.keywords.firstOrNull { Normalizer.keywordMatches(it, normalized, tokens) }
                ?: continue
            if (p.requiresAny.isNotEmpty()) {
                val reqHit = p.requiresAny.any { Normalizer.keywordMatches(it, normalized, tokens) }
                if (!reqHit) continue
            }
            out.add(p to keywordHit)
        }
        return out
    }
}
