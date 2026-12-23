package com.kavachcall.data.repository

import com.kavachcall.core.prefs.UserPreferences
import com.kavachcall.data.guardian.GuardianPayload
import com.kavachcall.data.guardian.RelayClient
import com.kavachcall.domain.model.AlertDeliveryStatus
import com.kavachcall.domain.model.GuardianConfig
import kotlinx.coroutines.delay

/**
 * Consent-based guardian alerting. Local detection NEVER depends on this path:
 * failures are recorded and surfaced, never block warnings (MASTER_PROMPT §6 Phase 6).
 */
class GuardianRepository(
    private val preferences: UserPreferences,
    private val client: RelayClient,
    private val maxAttempts: Int = 3,
    private val retryDelayMs: Long = 1_000L,
) {

    val config: GuardianConfig get() = preferences.guardian

    /** Last transport/HTTP failure reason — surfaced in the guardian UI for honesty. */
    @Volatile
    var lastError: String = ""
        private set

    fun recordConsent(
        name: String,
        phone: String,
        relayUrl: String,
        token: String,
        apiKey: String = "",
    ) {
        preferences.guardian = GuardianConfig(
            enabled = true,
            guardianName = name.trim(),
            guardianPhone = phone.trim(),
            relayUrl = relayUrl.trim(),
            consentToken = token,
            consentGrantedAtMs = System.currentTimeMillis(),
            relayApiKey = apiKey.trim(),
        )
    }

    fun revoke() {
        val current = preferences.guardian
        preferences.guardian = current.copy(enabled = false, consentToken = "", consentGrantedAtMs = 0L)
    }

    fun updateRelay(url: String) {
        preferences.guardian = preferences.guardian.copy(relayUrl = url.trim())
    }

    /**
     * Sends minimal alert metadata with bounded retries.
     * Returns NOT_CONFIGURED / DISABLED without touching the network when appropriate.
     */
    suspend fun sendAlert(
        eventId: String,
        timestampMs: Long,
        tier: String,
        score: Int,
        stages: List<String>,
    ): AlertDeliveryStatus {
        val cfg = preferences.guardian
        if (!cfg.enabled) return AlertDeliveryStatus.DISABLED
        if (cfg.relayUrl.isBlank() || cfg.consentToken.isBlank() || cfg.relayApiKey.isBlank()) {
            return AlertDeliveryStatus.NOT_CONFIGURED
        }

        val body = GuardianPayload.build(
            eventId = eventId,
            timestampMs = timestampMs,
            tier = tier,
            score = score,
            stages = stages,
            consentToken = cfg.consentToken,
        )

        repeat(maxAttempts) { attempt ->
            // Auth header carries the user-entered relay API key; consentToken
            // stays inside the payload (never in headers/logs).
            when (val res = client.postAlert(cfg.relayUrl, cfg.relayApiKey, body)) {
                is RelayClient.Response.Success -> {
                    lastError = ""
                    return AlertDeliveryStatus.DELIVERED
                }
                is RelayClient.Response.Failure -> {
                    lastError = res.reason
                    // Do not retry client-side validation failures (4xx except 429).
                    if (res.reason.startsWith("HTTP 4") && res.reason != "HTTP 429") {
                        return AlertDeliveryStatus.FAILED
                    }
                    if (attempt < maxAttempts - 1) delay(retryDelayMs * (attempt + 1))
                }
            }
        }
        return AlertDeliveryStatus.FAILED
    }
}
