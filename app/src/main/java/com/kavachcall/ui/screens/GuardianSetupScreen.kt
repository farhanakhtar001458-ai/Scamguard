package com.kavachcall.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.kavachcall.domain.model.AlertDeliveryStatus
import com.kavachcall.ui.components.BilingualText
import com.kavachcall.ui.components.CalmButton
import com.kavachcall.ui.components.CalmSecondaryButton
import com.kavachcall.ui.components.SectionCard
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * Guardian setup & consent (TASK 004). Consent is explicit, recorded with a
 * timestamp, and revocable. Only minimal metadata is ever sent — enforced by
 * GuardianPayload (unit-tested). Local detection never depends on this path.
 */
@Composable
fun GuardianSetupScreen(onBack: () -> Unit) {
    val app = LocalContext.current.applicationContext as KavachCallApplication
    val config = app.guardianRepository.config
    var enabled by remember { mutableStateOf(config.enabled) }
    var name by remember { mutableStateOf(config.guardianName) }
    var phone by remember { mutableStateOf(config.guardianPhone) }
    var relayUrl by remember { mutableStateOf(config.relayUrl) }
    var relayApiKey by remember { mutableStateOf(config.relayApiKey) }
    var consentChecked by remember { mutableStateOf(config.enabled) }
    var deliveryStatus by remember { mutableStateOf<AlertDeliveryStatus?>(null) }
    var savedNote by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val savedText = stringResource(R.string.guardian_saved_note)
    val revokedText = stringResource(R.string.guardian_revoked_note)

    ScreenScaffold(title = stringResource(R.string.guardian_title), onBack = onBack) { padding ->
        ScreenColumn(padding) {
            BilingualText(
                english = stringResource(R.string.guardian_intro_en),
                hindi = stringResource(R.string.guardian_intro_hi),
                emphasis = true,
            )

            SectionCard(title = stringResource(R.string.guardian_what_is_sent)) {
                Text(
                    stringResource(R.string.guardian_payload_list),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    stringResource(R.string.guardian_never_sent),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.secondary,
                )
            }

            SectionCard(title = stringResource(R.string.guardian_setup)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.guardian_name_label)) },
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.guardian_phone_label)) },
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = relayUrl,
                    onValueChange = { relayUrl = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.guardian_relay_label)) },
                    placeholder = { Text("https://… (optional)") },
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = relayApiKey,
                    onValueChange = { relayApiKey = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.guardian_api_key_label)) },
                    placeholder = { Text("••••••••") },
                )
                Text(
                    stringResource(R.string.guardian_api_key_note),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            stringResource(R.string.guardian_consent_label),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            stringResource(R.string.guardian_consent_detail),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(checked = consentChecked, onCheckedChange = { consentChecked = it })
                }
                Spacer(Modifier.height(8.dp))
                CalmButton(
                    text = stringResource(R.string.guardian_save),
                    enabled = consentChecked && name.isNotBlank() && phone.isNotBlank(),
                    onClick = {
                        app.guardianRepository.recordConsent(
                            name = name,
                            phone = phone,
                            relayUrl = relayUrl,
                            token = if (config.consentToken.isBlank()) {
                                "ct-" + UUID.randomUUID().toString()
                            } else {
                                config.consentToken
                            },
                            apiKey = relayApiKey,
                        )
                        savedNote = savedText
                    },
                )
                savedNote?.let {
                    Text(it, color = MaterialTheme.colorScheme.secondary, style = MaterialTheme.typography.bodyMedium)
                }
            }

            if (config.enabled) {
                SectionCard(title = stringResource(R.string.guardian_test_title)) {
                    Text(
                        stringResource(R.string.guardian_test_hint),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(Modifier.height(8.dp))
                    CalmSecondaryButton(
                        text = stringResource(R.string.guardian_send_test),
                        onClick = {
                            scope.launch {
                                deliveryStatus = AlertDeliveryStatus.SENDING
                                deliveryStatus = app.guardianRepository.sendAlert(
                                    eventId = "test-" + UUID.randomUUID().toString(),
                                    timestampMs = System.currentTimeMillis(),
                                    tier = "AMBER",
                                    score = 35,
                                    stages = listOf("AUTHORITY_FEAR"),
                                )
                            }
                        },
                    )
                    deliveryStatus?.let { status ->
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Status: ${status.name}" +
                                if (status == AlertDeliveryStatus.FAILED && app.guardianRepository.lastError.isNotBlank()) {
                                    " (${app.guardianRepository.lastError})"
                                } else {
                                    ""
                                },
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }

                SectionCard(title = stringResource(R.string.guardian_revoke_title)) {
                    Text(
                        stringResource(R.string.guardian_revoke_detail),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(Modifier.height(8.dp))
                    CalmSecondaryButton(
                        text = stringResource(R.string.guardian_revoke),
                        onClick = {
                            app.guardianRepository.revoke()
                            enabled = false
                            consentChecked = false
                            savedNote = revokedText
                        },
                    )
                }
            }
        }
    }
}
