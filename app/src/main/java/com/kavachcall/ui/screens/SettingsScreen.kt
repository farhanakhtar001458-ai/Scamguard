package com.kavachcall.ui.screens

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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.kavachcall.KavachCallApplication
import com.kavachcall.R
import com.kavachcall.ui.components.CalmSecondaryButton
import com.kavachcall.ui.components.SectionCard
import kotlinx.coroutines.launch

/**
 * Settings & data control: consent toggles, clear-everything, reset onboarding.
 * Guardian toggle lives in the guardian consent flow (revoke = disable).
 */
@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val app = LocalContext.current.applicationContext as KavachCallApplication
    var historyConsent by remember { mutableStateOf(app.preferences.localHistoryConsent) }
    var transcriptConsent by remember { mutableStateOf(app.preferences.transcriptRetention) }
    var micConsent by remember { mutableStateOf(app.preferences.micConsent) }
    var clearedNote by remember { mutableStateOf<String?>(null) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val clearedText = stringResource(R.string.settings_cleared_note)

    ScreenScaffold(title = stringResource(R.string.settings_title), onBack = onBack) { padding ->
        ScreenColumn(padding) {
            SectionCard(title = stringResource(R.string.settings_consents)) {
                SettingsSwitch(
                    checked = micConsent,
                    onCheckedChange = { micConsent = it; app.preferences.micConsent = it },
                    label = stringResource(R.string.consent_mic_label),
                )
                SettingsSwitch(
                    checked = historyConsent,
                    onCheckedChange = {
                        historyConsent = it
                        app.preferences.localHistoryConsent = it
                    },
                    label = stringResource(R.string.consent_history_label),
                )
                SettingsSwitch(
                    checked = transcriptConsent,
                    onCheckedChange = {
                        transcriptConsent = it
                        app.preferences.transcriptRetention = it
                    },
                    label = stringResource(R.string.consent_transcript_label),
                )
                Text(
                    stringResource(R.string.settings_transcript_note),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            SectionCard(title = stringResource(R.string.settings_data_title)) {
                Text(
                    stringResource(R.string.settings_data_body),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(10.dp))
                CalmSecondaryButton(
                    text = stringResource(R.string.settings_clear_data),
                    onClick = {
                        scope.launch {
                            app.incidentRepository.clearAll()
                            clearedNote = clearedText
                        }
                    },
                )
                clearedNote?.let {
                    Text(it, color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.bodyMedium)
                }
            }

            SectionCard(title = stringResource(R.string.settings_about_title)) {
                Text(
                    stringResource(R.string.settings_about_body),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "Version: 0.1.0-mvp (build-in-progress)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SettingsSwitch(checked: Boolean, onCheckedChange: (Boolean) -> Unit, label: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
