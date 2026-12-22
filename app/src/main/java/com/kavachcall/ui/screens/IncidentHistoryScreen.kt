package com.kavachcall.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.kavachcall.KavachCallApplication
import com.kavachcall.R
import com.kavachcall.core.database.IncidentEntity
import com.kavachcall.ui.components.CalmSecondaryButton
import com.kavachcall.ui.components.SectionCard
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Incident history — derived metadata only, only when local-history consent is on.
 * Fully deletable at any time (PRIVACY_SECURITY.md).
 */
@Composable
fun IncidentHistoryScreen(onBack: () -> Unit) {
    val app = LocalContext.current.applicationContext as KavachCallApplication
    val incidents by app.incidentRepository.incidents.collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()
    val hasConsent = app.incidentRepository.hasConsent
    val dateFormat = remember { SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault()) }

    ScreenScaffold(title = stringResource(R.string.incidents_title), onBack = onBack) { padding ->
        ScreenColumn(padding) {
            if (!hasConsent) {
                SectionCard {
                    Text(
                        stringResource(R.string.incidents_no_consent),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
                return@ScreenColumn
            }

            if (incidents.isEmpty()) {
                SectionCard {
                    Text(
                        stringResource(R.string.incidents_empty),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }

            incidents.forEach { incident ->
                IncidentRow(
                    incident = incident,
                    formattedDate = dateFormat.format(Date(incident.timestampMs)),
                    onDelete = { scope.launch { app.incidentRepository.delete(incident.eventId) } },
                )
            }

            if (incidents.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                CalmSecondaryButton(
                    text = stringResource(R.string.incidents_clear_all),
                    onClick = { scope.launch { app.incidentRepository.clearAll() } },
                )
            }
        }
    }
}

@Composable
private fun IncidentRow(incident: IncidentEntity, formattedDate: String, onDelete: () -> Unit) {
    SectionCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "${incident.riskTier} · ${incident.riskScore}/100",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(formattedDate, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (incident.matchedStages.isNotBlank()) {
                    Text(
                        incident.matchedStages,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (incident.guardianNotificationStatus.isNotBlank()) {
                    Text(
                        "Guardian: ${incident.guardianNotificationStatus}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            TextButton(onClick = onDelete) {
                Text(stringResource(R.string.action_delete))
            }
        }
    }
}
