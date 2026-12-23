package com.kavachcall.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.kavachcall.R
import com.kavachcall.detection.RiskResult
import com.kavachcall.detection.RiskTier
import com.kavachcall.ui.components.CalmButton
import com.kavachcall.ui.theme.tierColor

/**
 * Reality Check overlay — calm, bilingual, non-accusatory (docs/PRODUCT_SPEC.md copy).
 * Shown automatically when the engine reports Orange/Red; dismissible.
 */
@Composable
fun RealityCheckDialog(result: RiskResult, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        val accent = tierColor(result.tier)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(22.dp))
                .padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = if (result.tier == RiskTier.RED) {
                    stringResource(R.string.reality_red_title)
                } else {
                    stringResource(R.string.reality_orange_title)
                },
                style = MaterialTheme.typography.headlineSmall,
                color = accent,
            )
            Spacer(Modifier.height(12.dp))
            Text(
                stringResource(R.string.reality_check_en),
                style = MaterialTheme.typography.bodyLarge,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.reality_check_hi),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.reality_check_english),
                style = MaterialTheme.typography.titleMedium,
                color = accent,
            )
            if (result.reasons.isNotEmpty()) {
                Spacer(Modifier.height(10.dp))
                Text(
                    result.reasons.first(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(16.dp))
            CalmButton(text = stringResource(R.string.action_i_understand), onClick = onDismiss)
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_continue_listening))
            }
        }
    }
}
