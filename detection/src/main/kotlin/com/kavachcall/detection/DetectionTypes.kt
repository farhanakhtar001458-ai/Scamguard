package com.kavachcall.detection

/**
 * The three behavioural dimensions tracked by the KavachCall detection engine.
 * A single keyword or isolated topic mention is never treated as proof of a scam;
 * disruptive alerts require at least two independent stages (see [CoercionEngine]).
 */
enum class CoercionStage(val display: String) {
    AUTHORITY_FEAR("Authority & Fear"),
    ISOLATION_URGENCY("Isolation & Urgency"),
    FINANCIAL_EXTRACTION("Financial Extraction"),
}

/**
 * UI risk tiers. Thresholds are configurable prototype heuristics, not calibrated
 * probabilities. The score is a heuristic risk score, never a probability that the
 * caller is a criminal.
 */
enum class RiskTier { LOW, AMBER, ORANGE, RED }

/**
 * Tunable engine configuration. Defaults implement the documented MVP rule set:
 * 90-second sliding window, weights 30/35/35, tier thresholds 30/60/80,
 * 10-second duplicate suppression, hard multi-stage gates (see [CoercionEngine.evaluate]).
 */
data class DetectionConfig(
    val windowMs: Long = 90_000L,
    val authorityWeight: Float = 0.30f,
    val isolationWeight: Float = 0.35f,
    val financialWeight: Float = 0.35f,
    val amberThreshold: Int = 30,
    val orangeThreshold: Int = 60,
    val redThreshold: Int = 80,
    val duplicateSuppressionMs: Long = 10_000L,
    val maxStageEvidence: Int = 100,
    val maxReasons: Int = 6,
)

/** A single timestamped piece of behavioural evidence inside the sliding window. */
data class EvidenceEvent(
    val stage: CoercionStage,
    val timestampMs: Long,
    val patternId: String,
    /** The phrase form that actually matched (for explainability). */
    val matchedOn: String,
    /** Phrase weight contributed by this pattern (0..maxStageEvidence scale). */
    val strength: Int,
    /** Short machine-generated explanation (English; UI localises the stage name). */
    val reason: String,
    /** demo / assisted / integrated — mirrors the product's source modes. */
    val sourceMode: String,
)

/**
 * Typed, explainable engine output. [score] is a heuristic risk score in 0..100.
 * [gated] reports whether the multi-stage safety gate lowered the tier below the
 * raw threshold tier, and [gateReason] explains why.
 */
data class RiskResult(
    val score: Int,
    val tier: RiskTier,
    val matchedStages: Set<CoercionStage>,
    val reasons: List<String>,
    val stageScores: Map<CoercionStage, Int>,
    val evaluatedAtMs: Long,
    val gated: Boolean,
    val gateReason: String?,
    /** Utterances suppressed by benign-context rules since the last reset. */
    val suppressedUtterances: Int = 0,
) {
    companion object {
        fun empty(atMs: Long = 0L): RiskResult = RiskResult(
            score = 0,
            tier = RiskTier.LOW,
            matchedStages = emptySet(),
            reasons = emptyList(),
            stageScores = emptyMap(),
            evaluatedAtMs = atMs,
            gated = false,
            gateReason = null,
            suppressedUtterances = 0,
        )
    }
}

/** One normalised piece of conversation input fed to the engine. */
data class Utterance(
    val text: String,
    val timestampMs: Long,
    val sourceMode: String = "demo",
)
