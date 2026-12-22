package com.kavachcall.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import kotlinx.coroutines.delay

private const val COOL_OFF_MS = 15 * 60 * 1000L

/** Pure formatting helper — unit-tested on the JVM. */
fun formatCoolOff(remainingMs: Long): String {
    val totalSeconds = (remainingMs.coerceAtLeast(0L)) / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%02d:%02d".format(minutes, seconds)
}

/**
 * Voluntary 15-minute financial cool-off (MASTER_PROMPT §7).
 * Explicitly NOT a banking lock: it is a reminder + checklist only.
 */
@Composable
fun CoolOffScreen(onBack: () -> Unit) {
    val app = LocalContext.current.applicationContext as KavachCallApplication
    val context = LocalContext.current
    var endsAt by remember { mutableLongStateOf(app.preferences.coolOffEndsAtMs) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var checkedItems by remember { mutableStateOf(List(4) { false }) }

    LaunchedEffect(endsAt) {
        while (true) {
            now = System.currentTimeMillis()
            delay(500)
        }
    }

    val remaining = (endsAt - now).coerceAtLeast(0L)
    val running = endsAt > now

    ScreenScaffold(title = stringResource(R.string.cooloff_title), onBack = onBack) { padding ->
        ScreenColumn(padding) {
            BilingualText(
                english = stringResource(R.string.cooloff_disclaimer_en),
                hindi = stringResource(R.string.cooloff_disclaimer_hi),
                emphasis = true,
            )

            SectionCard(title = stringResource(R.string.cooloff_timer_title)) {
                Text(
                    if (running) formatCoolOff(remaining) else "15:00",
                    style = MaterialTheme.typography.displaySmall,
                    color = if (running) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.height(8.dp))
                if (!running) {
                    CalmButton(
                        text = stringResource(R.string.cooloff_start),
                        onClick = {
                            endsAt = System.currentTimeMillis() + COOL_OFF_MS
                            app.preferences.coolOffEndsAtMs = endsAt
                            checkedItems = List(4) { false }
                        },
                    )
                } else {
                    CalmButton(
                        text = stringResource(R.string.cooloff_reset),
                        onClick = {
                            endsAt = 0L
                            app.preferences.coolOffEndsAtMs = 0L
                        },
                        destructive = true,
                    )
                }
            }

            SectionCard(title = stringResource(R.string.cooloff_checklist_title)) {
                val items = listOf(
                    stringResource(R.string.cooloff_item1),
                    stringResource(R.string.cooloff_item2),
                    stringResource(R.string.cooloff_item3),
                    stringResource(R.string.cooloff_item4),
                )
                items.forEachIndexed { index, item ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Checkbox(
                            checked = checkedItems[index],
                            onCheckedChange = { value ->
                                checkedItems = checkedItems.toMutableList().also { it[index] = value }
                            },
                        )
                        Text(item, style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }

            SectionCard(title = stringResource(R.string.cooloff_report_title)) {
                Text(
                    stringResource(R.string.cooloff_report_body),
                    style = MaterialTheme.typography.bodyLarge,
                )
                Spacer(Modifier.height(10.dp))
                CalmButton(
                    text = stringResource(R.string.cooloff_call_1930),
                    onClick = {
                        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:1930"))
                        runCatching { context.startActivity(intent) }
                    },
                )
                Spacer(Modifier.height(8.dp))
                CalmButton(
                    text = stringResource(R.string.cooloff_open_cybercrime),
                    onClick = {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://cybercrime.gov.in/"))
                        runCatching { context.startActivity(intent) }
                    },
                )
            }
        }
    }
}
