package com.kavachcall.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.kavachcall.KavachCallApplication
import com.kavachcall.R
import com.kavachcall.domain.model.MonitoringState
import com.kavachcall.feature.monitoring.CapabilityChecker
import com.kavachcall.service.audio.AudioCapture
import com.kavachcall.service.monitoring.MonitoringService
import com.kavachcall.ui.components.BilingualText
import com.kavachcall.ui.components.CalmButton
import com.kavachcall.ui.components.CalmSecondaryButton
import com.kavachcall.ui.components.KeyValueRow
import com.kavachcall.ui.components.SectionCard
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Monitoring status & capability explanation (TASK 003/004).
 * Distinguishes "monitoring enabled" from "audio source actually available" and
 * states plainly that other apps' call audio cannot be captured.
 */
@Composable
fun MonitoringScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val app = context.applicationContext as KavachCallApplication
    val monitoring by app.detectionStore.monitoringState.collectAsState()
    val asr by app.detectionStore.asrStatus.collectAsState()
    val statusMessage by app.detectionStore.statusMessage.collectAsState()

    var capability by remember { mutableStateOf(CapabilityChecker.check(context, false)) }
    var micSelfTest by remember { mutableStateOf<String?>(null) }
    var networkAllowed by remember { mutableStateOf(app.preferences.allowNetworkRecognition) }
    val scope = rememberCoroutineScope()

    fun refresh() {
        capability = CapabilityChecker.check(context, monitoring == MonitoringState.ACTIVE)
    }

    LaunchedEffect(monitoring) { refresh() }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        refresh()
        if (granted && monitoring != MonitoringState.ACTIVE) {
            MonitoringService.start(context)
        }
    }

    ScreenScaffold(title = stringResource(R.string.monitoring_title), onBack = onBack) { padding ->
        ScreenColumn(padding) {
            BilingualText(
                english = stringResource(R.string.monitoring_truth_en),
                hindi = stringResource(R.string.monitoring_truth_hi),
                emphasis = true,
            )

            SectionCard(title = stringResource(R.string.monitoring_capabilities)) {
                KeyValueRow(
                    stringResource(R.string.cap_mic_permission),
                    if (capability.microphonePermissionGranted) "✓" else "✗",
                )
                KeyValueRow(
                    stringResource(R.string.cap_recognition),
                    if (capability.recognitionAvailable) "✓" else "✗",
                )
                KeyValueRow(
                    stringResource(R.string.cap_on_device_api),
                    if (capability.prefersOnDevice) "API 33+ ✓" else "API < 33",
                )
                KeyValueRow(
                    stringResource(R.string.cap_bundled_model),
                    if (capability.bundledModelInstalled) "✓" else "✗",
                )
                KeyValueRow(
                    stringResource(R.string.cap_monitoring_active),
                    if (capability.monitoringActive) "✓" else "✗",
                )
                Spacer(Modifier.height(8.dp))
                capability.notes.forEach {
                    Text(
                        "• $it",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            SectionCard(title = stringResource(R.string.monitoring_assisted_title)) {
                BilingualText(
                    english = stringResource(R.string.monitoring_assisted_en),
                    hindi = stringResource(R.string.monitoring_assisted_hi),
                )
            }

            SectionCard(title = stringResource(R.string.asr_network_title)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            stringResource(R.string.asr_network_label),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            stringResource(R.string.asr_network_detail),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = networkAllowed,
                        onCheckedChange = {
                            networkAllowed = it
                            app.preferences.allowNetworkRecognition = it
                        },
                    )
                }
            }

            if (statusMessage != null) {
                SectionCard {
                    Text(
                        statusMessage ?: "",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
            }

            if (monitoring == MonitoringState.ACTIVE) {
                CalmButton(
                    text = stringResource(R.string.action_stop_monitoring),
                    onClick = { MonitoringService.stop(context) },
                    destructive = true,
                )
            } else {
                CalmButton(
                    text = stringResource(R.string.action_start_monitoring),
                    onClick = {
                        if (capability.microphonePermissionGranted) {
                            MonitoringService.start(context)
                        } else {
                            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                )
            }

            CalmSecondaryButton(
                text = stringResource(R.string.cap_mic_self_test),
                onClick = {
                    if (!capability.microphonePermissionGranted) {
                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        return@CalmSecondaryButton
                    }
                    micSelfTest = "running…"
                    scope.launch {
                        var bytes = 0
                        val capture = AudioCapture(onChunk = { _, len -> bytes += len })
                        capture.start()
                        delay(2_000)
                        capture.stop()
                        micSelfTest = if (bytes > 0) {
                            "OK — captured $bytes bytes in 2s (in memory, released)"
                        } else {
                            "FAILED — no audio frames read"
                        }
                    }
                },
            )
            micSelfTest?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium)
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Text(
                    stringResource(R.string.monitoring_notification_note),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
