package com.kavachcall

import android.app.Application
import com.kavachcall.core.database.KavachDatabase
import com.kavachcall.core.prefs.UserPreferences
import com.kavachcall.core.state.DetectionStateStore
import com.kavachcall.data.guardian.RelayClient
import com.kavachcall.data.repository.GuardianRepository
import com.kavachcall.data.repository.IncidentRepository
import com.kavachcall.detection.CoercionEngine
import com.kavachcall.detection.DetectionConfig

/**
 * Manual service locator (dependency injection framework not justified at MVP size —
 * MASTER_PROMPT §4). Owns the single engine instance, state store and repositories.
 */
class KavachCallApplication : Application() {

    lateinit var preferences: UserPreferences
        private set
    lateinit var detectionStore: DetectionStateStore
        private set
    lateinit var incidentRepository: IncidentRepository
        private set
    lateinit var guardianRepository: GuardianRepository
        private set

    override fun onCreate() {
        super.onCreate()
        preferences = UserPreferences(this)
        detectionStore = DetectionStateStore(CoercionEngine(DetectionConfig()))
        incidentRepository = IncidentRepository(
            dao = KavachDatabase.get(this).incidentDao(),
            preferences = preferences,
        )
        guardianRepository = GuardianRepository(
            preferences = preferences,
            client = RelayClient(),
        )
    }
}
