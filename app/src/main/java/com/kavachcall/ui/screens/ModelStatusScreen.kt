package com.kavachcall.ui.screens

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.kavachcall.R
import com.kavachcall.speech.SystemSpeechProvider
import com.kavachcall.ui.components.BilingualText
import com.kavachcall.ui.components.KeyValueRow
import com.kavachcall.ui.components.SectionCard

/**
 * Honest model & capability status (MASTER_PROMPT §7 acceptance):
 * distinguishes demo mode from live providers and documents the exact
 * blocker for the bundled offline model.
 */
@Composable
fun ModelStatusScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var systemProbe by remember {
        mutableStateOf(SystemSpeechProvider.probe(context))
    }

    ScreenScaffold(title = stringResource(R.string.model_status_title), onBack = onBack) { padding ->
        ScreenColumn(padding) {
            BilingualText(
                english = stringResource(R.string.model_status_intro_en),
                hindi = stringResource(R.string.model_status_intro_hi),
                emphasis = true,
            )

            SectionCard(title = stringResource(R.string.model_status_providers)) {
                KeyValueRow(
                    stringResource(R.string.provider_demo),
                    stringResource(R.string.provider_ready),
                )
                KeyValueRow(
                    stringResource(R.string.provider_system_asr),
                    if (systemProbe.available) {
                        stringResource(R.string.provider_ready)
                    } else {
                        stringResource(R.string.provider_unavailable)
                    },
                )
                KeyValueRow(
                    stringResource(R.string.provider_raw_model),
                    stringResource(R.string.provider_not_bundled),
                )
                KeyValueRow(
                    stringResource(R.string.provider_detection_engine),
                    stringResource(R.string.provider_ready),
                )
            }

            SectionCard(title = stringResource(R.string.model_status_blocker_title)) {
                Text(
                    stringResource(R.string.model_status_blocker_body),
                    style = MaterialTheme.typography.bodyLarge,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.model_status_blocker_what_needed),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            SectionCard(title = stringResource(R.string.model_status_network_title)) {
                Text(
                    stringResource(R.string.model_status_network_body),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }

            SectionCard(title = stringResource(R.string.model_status_probe_title)) {
                Text(
                    systemProbe.detail,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}
