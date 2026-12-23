package com.kavachcall.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.kavachcall.KavachCallApplication
import com.kavachcall.R
import com.kavachcall.ui.components.CalmButton
import com.kavachcall.ui.components.CalmSecondaryButton
import com.kavachcall.ui.components.RiskGauge
import com.kavachcall.ui.components.SectionCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Demo Mode — clearly labelled SIMULATED. Both scripted scenarios and free text are
 * fed through the SAME CoercionEngine the live pipeline uses; no UI value is hardcoded
 * (docs/TESTING_AND_DEMO.md acceptance rule).
 */
private data class DemoScenario(val label: String, val segments: List<String>)

private val demoScenarios = listOf(
    DemoScenario(
        "A · Benign news (expect no alert)",
        listOf(
            "खबर में बताया गया कि सीबीआई ने साइबर अपराधी को गिरफ्तार किया और लोगों के पैसे वापस दिलाए",
        ),
    ),
    DemoScenario(
        "B · Two-stage concern (expect Orange)",
        listOf(
            "आपको गिरफ्तार करेगी पुलिस, जेल भेजेंगे।",
            "किसी को मत बताना, फोन मत काटो।",
            "अभी पैसे भेजें, ट्रांसफर करें।",
        ),
    ),
    DemoScenario(
        "C · High-risk three-stage (expect Red)",
        listOf(
            "आपको गिरफ्तार करेगी पुलिस और जेल भेजेंगे, वारंट जारी हो चुका है।",
            "किसी को मत बताना, फोन मत काटो, अभी तुरंत करो।",
            "तुरंत पैसे भेजें, upi pin बताएं, otp भेजें।",
        ),
    ),
    DemoScenario(
        "D · Isolated authority mention (expect Low/Amber)",
        listOf("सीबीआई की जाँच चल रही है मामले में।"),
    ),
    DemoScenario(
        "E · Hinglish two-stage (expect Orange)",
        listOf(
            "Police aapko arrest karegi, warrant aa gaya, jail bhejenge;",
            "kisi ko mat batana, phone mat kato;",
            "abhi turant paise bhejo, transfer karo, upi pin batao",
        ),
    ),
)

@Composable
fun DemoScreen(onBack: () -> Unit) {
    val app = LocalContext.current.applicationContext as KavachCallApplication
    val risk by app.detectionStore.risk.collectAsState()
    val scope = rememberCoroutineScope()
    var freeText by remember { mutableStateOf("") }
    var playing by remember { mutableStateOf<String?>(null) }

    ScreenScaffold(title = stringResource(R.string.demo_title), onBack = onBack) { padding ->
        ScreenColumn(padding) {
            Text(
                stringResource(R.string.demo_banner),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.errorContainer, MaterialTheme.shapes.medium)
                    .padding(12.dp),
            )

            SectionCard(title = stringResource(R.string.demo_scenarios_title)) {
                demoScenarios.forEach { scenario ->
                    CalmSecondaryButton(
                        text = scenario.label,
                        enabled = playing == null,
                        onClick = {
                            playing = scenario.label
                            app.detectionStore.resetEngine()
                            scope.launch(Dispatchers.Default) {
                                for (segment in scenario.segments) {
                                    val result = app.detectionStore.engine.ingest(
                                        segment,
                                        System.currentTimeMillis(),
                                        "demo",
                                    )
                                    app.detectionStore.publish(result)
                                    delay(1_200)
                                }
                                playing = null
                            }
                        },
                    )
                    Spacer(Modifier.height(8.dp))
                }
                playing?.let {
                    Text(
                        stringResource(R.string.demo_playing, it),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
            }

            SectionCard(title = stringResource(R.string.demo_free_text_title)) {
                Text(
                    stringResource(R.string.demo_free_text_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = freeText,
                    onValueChange = { freeText = it },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    label = { Text(stringResource(R.string.demo_free_text_label)) },
                )
                Spacer(Modifier.height(10.dp))
                CalmButton(
                    text = stringResource(R.string.demo_analyze),
                    enabled = freeText.isNotBlank(),
                    onClick = {
                        val result = app.detectionStore.engine.ingest(
                            freeText.trim(),
                            System.currentTimeMillis(),
                            "demo",
                        )
                        app.detectionStore.publish(result)
                    },
                )
            }

            SectionCard(title = stringResource(R.string.demo_result_title)) {
                Row {
                    RiskGauge(score = risk.score, tier = risk.tier)
                }
                if (risk.reasons.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    risk.reasons.forEach {
                        Text("• $it", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            CalmSecondaryButton(
                text = stringResource(R.string.demo_reset),
                onClick = { app.detectionStore.resetEngine() },
            )
        }
    }
}
