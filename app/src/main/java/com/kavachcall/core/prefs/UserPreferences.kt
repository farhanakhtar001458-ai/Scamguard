package com.kavachcall.core.prefs

import android.content.Context
import android.content.SharedPreferences
import com.kavachcall.domain.model.GuardianConfig

/**
 * Thin wrapper over SharedPreferences. Privacy defaults are deliberately
 * conservative: onboarding not done, transcript retention OFF, local history OFF,
 * guardian OFF (PRIVACY_SECURITY.md — consent must be explicit).
 */
class UserPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("kavachcall_prefs", Context.MODE_PRIVATE)

    var onboardingComplete: Boolean
        get() = prefs.getBoolean(KEY_ONBOARDED, false)
        set(value) = prefs.edit().putBoolean(KEY_ONBOARDED, value).apply()

    /** Consent: persist local incident metadata (default OFF). */
    var localHistoryConsent: Boolean
        get() = prefs.getBoolean(KEY_HISTORY_CONSENT, false)
        set(value) = prefs.edit().putBoolean(KEY_HISTORY_CONSENT, value).apply()

    /** Consent: optional transcript retention (default OFF, local-only). */
    var transcriptRetention: Boolean
        get() = prefs.getBoolean(KEY_TRANSCRIPT_RETENTION, false)
        set(value) = prefs.edit().putBoolean(KEY_TRANSCRIPT_RETENTION, value).apply()

    /** Consent: microphone monitoring explanation accepted (default OFF). */
    var micConsent: Boolean
        get() = prefs.getBoolean(KEY_MIC_CONSENT, false)
        set(value) = prefs.edit().putBoolean(KEY_MIC_CONSENT, value).apply()

    /**
     * Consent: allow the platform recognizer to use the network (default OFF).
     * When OFF, recognition halts with NETWORK_REQUIRED instead of silently
     * falling back to network processing (docs/ASR_PRIVACY_VERIFICATION.md).
     */
    var allowNetworkRecognition: Boolean
        get() = prefs.getBoolean(KEY_ALLOW_NETWORK_ASR, false)
        set(value) = prefs.edit().putBoolean(KEY_ALLOW_NETWORK_ASR, value).apply()

    /** User-provided relay API key (never embedded in the APK; entered in UI). */
    var relayApiKey: String
        get() = prefs.getString(KEY_RELAY_API_KEY, "") ?: ""
        set(value) = prefs.edit().putString(KEY_RELAY_API_KEY, value).apply()

    var guardian: GuardianConfig
        get() = GuardianConfig(
            enabled = prefs.getBoolean(KEY_GUARDIAN_ENABLED, false),
            guardianName = prefs.getString(KEY_GUARDIAN_NAME, "") ?: "",
            guardianPhone = prefs.getString(KEY_GUARDIAN_PHONE, "") ?: "",
            relayUrl = prefs.getString(KEY_RELAY_URL, "") ?: "",
            consentToken = prefs.getString(KEY_CONSENT_TOKEN, "") ?: "",
            consentGrantedAtMs = prefs.getLong(KEY_CONSENT_AT, 0L),
            relayApiKey = prefs.getString(KEY_RELAY_API_KEY, "") ?: "",
        )
        set(value) {
            prefs.edit()
                .putBoolean(KEY_GUARDIAN_ENABLED, value.enabled)
                .putString(KEY_GUARDIAN_NAME, value.guardianName)
                .putString(KEY_GUARDIAN_PHONE, value.guardianPhone)
                .putString(KEY_RELAY_URL, value.relayUrl)
                .putString(KEY_CONSENT_TOKEN, value.consentToken)
                .putLong(KEY_CONSENT_AT, value.consentGrantedAtMs)
                .putString(KEY_RELAY_API_KEY, value.relayApiKey)
                .apply()
        }

    /** Voluntary cool-off start (0 = not running). Survives app restarts. */
    var coolOffEndsAtMs: Long
        get() = prefs.getLong(KEY_COOL_OFF_ENDS, 0L)
        set(value) = prefs.edit().putLong(KEY_COOL_OFF_ENDS, value).apply()

    fun clearAll() {
        prefs.edit().clear().apply()
    }

    private companion object {
        const val KEY_ONBOARDED = "onboarded"
        const val KEY_HISTORY_CONSENT = "history_consent"
        const val KEY_TRANSCRIPT_RETENTION = "transcript_retention"
        const val KEY_MIC_CONSENT = "mic_consent"
        const val KEY_ALLOW_NETWORK_ASR = "allow_network_asr"
        const val KEY_RELAY_API_KEY = "relay_api_key"
        const val KEY_GUARDIAN_ENABLED = "guardian_enabled"
        const val KEY_GUARDIAN_NAME = "guardian_name"
        const val KEY_GUARDIAN_PHONE = "guardian_phone"
        const val KEY_RELAY_URL = "relay_url"
        const val KEY_CONSENT_TOKEN = "consent_token"
        const val KEY_CONSENT_AT = "consent_at"
        const val KEY_COOL_OFF_ENDS = "cool_off_ends_at"
    }
}
