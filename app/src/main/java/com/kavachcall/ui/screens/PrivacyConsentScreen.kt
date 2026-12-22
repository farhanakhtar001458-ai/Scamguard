package com.kavachcall.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import com.kavachcall.ui.components.BilingualText
import com.kavachcall.ui.components.CalmButton
import com.kavachcall.ui.components.SectionCard

/**
 * Privacy & permissions explanation with explicit, revocable consents.
 * Defaults: mic consent OFF, local history OFF, transcript retention OFF.
 * Continue is enabled only after the microphone explanation is acknowledged.
 */
@Composable
fun PrivacyConsentScreen(onDone: () -> Unit, onBack: () -> Unit) {
    val app = LocalContext.current.applicationContext as KavachCallApplication
    var micConsent by remember { mutableStateOf(app.preferences.micConsent) }
    var historyConsent by remember { mutableStateOf(app.preferences.localHistoryConsent) }
    var transcriptConsent by remember { mutableStateOf(app.preferences.transcriptRetention) }

    ScreenScaffold(title = stringResource(R.string.privacy_title), onBack = onBack) { padding ->
        ScreenColumn(padding) {
            BilingualText(
                english = stringResource(R.string.privacy_intro_en),
                hindi = stringResource(R.string.privacy_intro_hi),
                emphasis = true,
            )

            SectionCard(title = stringResource(R.string.privacy_what_title)) {
                Text(
                    stringResource(R.string.privacy_what_body),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }

            SectionCard(title = stringResource(R.string.privacy_never_title)) {
                Text(
                    stringResource(R.string.privacy_never_body),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }

            SectionCard(title = stringResource(R.string.privacy_consents_title)) {
                ConsentSwitch(
                    checked = micConsent,
                    onCheckedChange = {
                        micConsent = it
                        app.preferences.micConsent = it
                    },
                    label = stringResource(R.string.consent_mic_label),
                    detail = stringResource(R.string.consent_mic_detail),
                )
                ConsentSwitch(
                    checked = historyConsent,
                    onCheckedChange = {
                        historyConsent = it
                        app.preferences.localHistoryConsent = it
                    },
                    label = stringResource(R.string.consent_history_label),
                    detail = stringResource(R.string.consent_history_detail),
                )
                ConsentSwitch(
                    checked = transcriptConsent,
                    onCheckedChange = {
                        transcriptConsent = it
                        app.preferences.transcriptRetention = it
                    },
                    label = stringResource(R.string.consent_transcript_label),
                    detail = stringResource(R.string.consent_transcript_detail),
                )
            }

            CalmButton(
                text = stringResource(R.string.action_continue),
                onClick = onDone,
                enabled = micConsent,
            )
            if (!micConsent) {
                Text(
                    stringResource(R.string.privacy_mic_required_note),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun ConsentSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    label: String,
    detail: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.titleMedium)
            Text(
                detail,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
