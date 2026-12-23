package com.kavachcall.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.kavachcall.R
import com.kavachcall.ui.components.BilingualText
import com.kavachcall.ui.components.CalmButton
import com.kavachcall.ui.components.CalmSecondaryButton
import com.kavachcall.ui.components.SectionCard
import com.kavachcall.ui.components.StatusDot
import com.kavachcall.ui.components.TierBadge
import com.kavachcall.ui.navigation.Routes

/**
 * Home dashboard: honest status at a glance + navigation to every feature.
 * All state is observed from the real detection store — nothing is hardcoded.
 */
@Composable
fun DashboardScreen(onNavigate: (String) -> Unit) {
    val app = androidx.compose.ui.platform.LocalContext.current.applicationContext
        as com.kavachcall.KavachCallApplication
    val risk by app.detectionStore.risk.collectAsState()
    val monitoring by app.detectionStore.monitoringState.collectAsState()
    val asr by app.detectionStore.asrStatus.collectAsState()

    ScreenScaffold(title = stringResource(R.string.dashboard_title), onBack = null) { padding ->
        ScreenColumn(padding) {
            Text(
                stringResource(R.string.dashboard_hello),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.primary,
            )

            SectionCard(title = stringResource(R.string.dashboard_current_status)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatusDot(active = monitoring.name == "ACTIVE")
                            Text(
                                monitoring.name,
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "ASR: ${asr.name}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TierBadge(tier = risk.tier, score = risk.score)
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    stringResource(R.string.dashboard_score_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            CalmButton(
                text = stringResource(R.string.dashboard_open_monitoring),
                onClick = { onNavigate(Routes.MONITORING) },
            )
            CalmButton(
                text = stringResource(R.string.dashboard_open_risk),
                onClick = { onNavigate(Routes.RISK) },
            )

            SectionCard(title = stringResource(R.string.dashboard_more)) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    CalmSecondaryButton(stringResource(R.string.nav_demo), { onNavigate(Routes.DEMO) })
                    CalmSecondaryButton(stringResource(R.string.nav_guardian), { onNavigate(Routes.GUARDIAN) })
                    CalmSecondaryButton(stringResource(R.string.nav_incidents), { onNavigate(Routes.INCIDENTS) })
                    CalmSecondaryButton(stringResource(R.string.nav_cooloff), { onNavigate(Routes.COOL_OFF) })
                    CalmSecondaryButton(stringResource(R.string.nav_emergency), { onNavigate(Routes.EMERGENCY) })
                    CalmSecondaryButton(stringResource(R.string.nav_model_status), { onNavigate(Routes.MODEL_STATUS) })
                    CalmSecondaryButton(stringResource(R.string.nav_settings), { onNavigate(Routes.SETTINGS) })
                }
            }

            SectionCard(title = stringResource(R.string.dashboard_safety_line_title)) {
                BilingualText(
                    english = stringResource(R.string.safety_line_en),
                    hindi = stringResource(R.string.safety_line_hi),
                    emphasis = true,
                )
            }
        }
    }
}
