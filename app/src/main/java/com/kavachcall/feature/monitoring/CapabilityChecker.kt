package com.kavachcall.feature.monitoring

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.speech.SpeechRecognizer
import androidx.core.content.ContextCompat
import com.kavachcall.domain.model.CapabilityState

/**
 * Runtime capability probe (docs/ANDROID_CAPABILITIES.md "Capability checker").
 * Distinguishes "monitoring enabled" from "audio source actually available".
 */
object CapabilityChecker {

    fun check(context: Context, monitoringActive: Boolean): CapabilityState {
        val micGranted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.RECORD_AUDIO,
        ) == PackageManager.PERMISSION_GRANTED

        val recognitionAvailable = try {
            SpeechRecognizer.isRecognitionAvailable(context)
        } catch (_: Exception) {
            false
        }

        val notes = mutableListOf<String>()
        if (!micGranted) notes += "Microphone permission not granted — assisted monitoring cannot start."
        if (!recognitionAvailable) notes += "Platform speech recognition is not available on this device."
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            notes += "Foreground microphone service is permitted while the app is visible."
        }
        notes += "Bundled offline model (Vosk/whisper.cpp) is not present in this build."
        if (monitoringActive) notes += "Monitoring is active — the system microphone indicator is visible."

        return CapabilityState(
            microphonePermissionGranted = micGranted,
            recognitionAvailable = recognitionAvailable,
            prefersOnDevice = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU,
            foregroundMicServiceAllowed = true,
            bundledModelInstalled = false,
            monitoringActive = monitoringActive,
            notes = notes,
        )
    }
}
