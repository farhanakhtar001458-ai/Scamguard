package com.kavachcall.domain.model

import com.kavachcall.detection.CoercionStage
import com.kavachcall.detection.RiskTier

/** Where the conversation input came from (mirrors product modes). */
enum class SourceMode { DEMO, ASSISTED, INTEGRATED }

/** High-level state of the user-initiated monitoring session. */
enum class MonitoringState { INACTIVE, STARTING, ACTIVE, STOPPING, ERROR }

/** Honest status of the speech-recognition provider behind the assisted pipeline. */
enum class AsrStatus {
    IDLE,
    LISTENING,
    PROCESSING,
    ON_DEVICE_AVAILABLE,
    NETWORK_REQUIRED,
    UNAVAILABLE,
    PERMISSION_DENIED,
    ERROR,
}

/** Result of a runtime platform capability check (docs/ANDROID_CAPABILITIES.md). */
data class CapabilityState(
    val microphonePermissionGranted: Boolean,
    val recognitionAvailable: Boolean,
    val prefersOnDevice: Boolean,
    val foregroundMicServiceAllowed: Boolean,
    val bundledModelInstalled: Boolean,
    val monitoringActive: Boolean,
    /** Short machine-readable explanation for unavailable pieces (shown verbatim in UI). */
    val notes: List<String>,
)

/** Guardian relay configuration — only ever set explicitly by the user. */
data class GuardianConfig(
    val enabled: Boolean = false,
    val guardianName: String = "",
    val guardianPhone: String = "",
    /** Optional self-hosted relay base URL; empty = relay not configured. */
    val relayUrl: String = "",
    /** Consent token issued when the user verifies guardian contact. */
    val consentToken: String = "",
    val consentGrantedAtMs: Long = 0L,
    /** User-entered relay API key — never embedded in source or the APK build. */
    val relayApiKey: String = "",
)

/** Delivery status of the (optional) minimal guardian alert metadata. */
enum class AlertDeliveryStatus { NOT_CONFIGURED, DISABLED, SENDING, DELIVERED, FAILED }

/** Minimal derived incident metadata — no audio, no transcripts (PRIVACY_SECURITY.md). */
data class IncidentRecord(
    val eventId: String,
    val timestampMs: Long,
    val riskScore: Int,
    val riskTier: RiskTier,
    val matchedStages: Set<CoercionStage>,
    val evidenceReasons: List<String>,
    val sourceMode: String,
    val guardianStatus: AlertDeliveryStatus,
)

/** Static platform capability explanations rendered on the monitoring screen. */
object CapabilityFacts {
    const val DOWNLINK_TRUTH =
        "KavachCall cannot capture audio from other apps' calls (WhatsApp, Skype, cellular). " +
            "Android does not expose that audio to normal apps."

    const val ASSISTED_EXPLANATION =
        "Assisted mode listens through the microphone only while monitoring is active, " +
            "with the system microphone indicator visible. You can stop it at any time."

    const val RAW_MODEL_BLOCKER =
        "Bundled offline models (Vosk / whisper.cpp) are not included in this build: their " +
            "binaries could not be fetched or verified in the build environment. " +
            "See docs/ANDROID_CAPABILITIES.md for integration steps."
}
