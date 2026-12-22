package com.kavachcall.data.guardian

/**
 * Builds the *minimal* guardian alert payload (MASTER_PROMPT §7).
 *
 * Hard rules enforced here and covered by unit tests:
 *  - only these keys are ever emitted: eventId, timestampMs, tier, score, stages, consentToken
 *  - raw audio and transcripts are never included (there is no API to include them)
 *  - strings are JSON-escaped defensively
 *
 * Pure Kotlin — no Android dependencies — so it runs on the JVM test suite.
 */
object GuardianPayload {

    val allowedKeys: List<String> = listOf(
        "eventId", "timestampMs", "tier", "score", "stages", "consentToken",
    )

    fun escape(value: String): String {
        val sb = StringBuilder(value.length + 8)
        for (ch in value) {
            when (ch) {
                '\\' -> sb.append("\\\\")
                '"' -> sb.append("\\\"")
                '\n' -> sb.append("\\n")
                '\r' -> sb.append("\\r")
                '\t' -> sb.append("\\t")
                '<' -> sb.append("\\u003c")
                '>' -> sb.append("\\u003e")
                '&' -> sb.append("\\u0026")
                else -> if (ch.code < 0x20) {
                    sb.append("\\u").append(String.format("%04x", ch.code))
                } else {
                    sb.append(ch)
                }
            }
        }
        return sb.toString()
    }

    fun build(
        eventId: String,
        timestampMs: Long,
        tier: String,
        score: Int,
        stages: List<String>,
        consentToken: String,
    ): String {
        require(eventId.isNotBlank()) { "eventId required" }
        require(score in 0..100) { "score must be 0..100" }
        val stagesJson = stages.joinToString(",") { "\"${escape(it)}\"" }
        return buildString {
            append("{")
            append("\"eventId\":\"").append(escape(eventId)).append("\",")
            append("\"timestampMs\":").append(timestampMs).append(",")
            append("\"tier\":\"").append(escape(tier)).append("\",")
            append("\"score\":").append(score).append(",")
            append("\"stages\":[").append(stagesJson).append("],")
            append("\"consentToken\":\"").append(escape(consentToken)).append("\"")
            append("}")
        }
    }

    /** Extracts top-level keys from the flat payload (test helper, tiny parser). */
    fun keysOf(payload: String): List<String> =
        Regex("\"([A-Za-z]+)\"\\s*:").findAll(payload).map { it.groupValues[1] }.toList()
            .distinct()
}
