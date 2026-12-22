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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.kavachcall.KavachCallApplication
import com.kavachcall.R
import com.kavachcall.detection.RiskTier
import com.kavachcall.ui.components.CalmButton
import com.kavachcall.ui.components.RiskGauge
import com.kavachcall.ui.components.SectionCard
import com.kavachcall.ui.components.StageChip

/**
 * Live risk gauge + matched-stage explanation. Score is described as a heuristic
 * risk score — never a probability that the caller is a criminal.
 */
@Composable
fun RiskGaugeScreen(onBack: () -> Unit, onNavigate: (String) -> Unit = {}) {
    val app = androidx.compose.ui.platform.LocalContext.current.applicationContext
        as KavachCallApplication
    val risk by app.detectionStore.risk.collectAsState()

    ScreenScaffold(title = stringResource(R.string.risk_title), onBack = onBack) { padding ->
        ScreenColumn(padding) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                RiskGauge(score = risk.score, tier = risk.tier)
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.risk_heuristic_note),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            SectionCard(title = stringResource(R.string.risk_stages_title)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    com.kavachcall.detection.CoercionStage.entries.forEach { stage ->
                        StageChip(stage = stage, active = stage in risk.matchedStages)
                    }
                }
                Spacer(Modifier.height(10.dp))
                risk.stageScores.forEach { (stage, score) ->
                    Text(
                        "${stage.display}: $score/100",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }

            SectionCard(title = stringResource(R.string.risk_explanation_title)) {
                if (risk.reasons.isEmpty()) {
                    Text(
                        stringResource(R.string.risk_no_evidence),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                } else {
                    risk.reasons.forEach { reason ->
                        Text(
                            "• $reason",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(vertical = 3.dp),
                        )
                    }
                }
                if (risk.gated) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        risk.gateReason ?: "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
            }

            if (risk.tier == RiskTier.ORANGE || risk.tier == RiskTier.RED) {
                CalmButton(
                    text = stringResource(R.string.risk_start_cooloff),
                    onClick = { onNavigate(com.kavachcall.ui.navigation.Routes.COOL_OFF) },
                )
            }
        }
    }
}
