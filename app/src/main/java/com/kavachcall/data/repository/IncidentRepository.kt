package com.kavachcall.data.repository

import com.kavachcall.core.database.IncidentDao
import com.kavachcall.core.database.IncidentEntity
import com.kavachcall.core.prefs.UserPreferences
import com.kavachcall.detection.RiskResult
import com.kavachcall.domain.model.AlertDeliveryStatus
import kotlinx.coroutines.flow.Flow

/**
 * Persists derived incident metadata only when the user has granted local-history
 * consent. Never stores raw audio or full transcripts.
 */
class IncidentRepository(
    private val dao: IncidentDao,
    private val preferences: UserPreferences,
) {
    val incidents: Flow<List<IncidentEntity>> = dao.observeAll()

    val hasConsent: Boolean
        get() = preferences.localHistoryConsent

    suspend fun recordIfConsented(
        eventId: String,
        result: RiskResult,
        sourceMode: String,
        guardianStatus: AlertDeliveryStatus,
    ) {
        if (!preferences.localHistoryConsent) return
        dao.insert(
            IncidentEntity(
                eventId = eventId,
                timestampMs = result.evaluatedAtMs,
                riskScore = result.score,
                riskTier = result.tier.name,
                matchedStages = result.matchedStages.joinToString(",") { it.name },
                evidenceReasons = result.reasons.joinToString(" | "),
                sourceMode = sourceMode,
                modelStatus = "system-asr-or-demo",
                guardianNotificationStatus = guardianStatus.name,
            )
        )
    }

    suspend fun delete(eventId: String) = dao.delete(eventId)

    suspend fun clearAll() = dao.deleteAll()
}
