package com.kavachcall.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.kavachcall.R
import com.kavachcall.ui.components.BilingualText
import com.kavachcall.ui.components.CalmButton
import com.kavachcall.ui.components.SectionCard

/** Emergency reporting information — directs users to official channels only. */
@Composable
fun EmergencyScreen(onBack: () -> Unit) {
    val context = LocalContext.current

    ScreenScaffold(title = stringResource(R.string.emergency_title), onBack = onBack) { padding ->
        ScreenColumn(padding) {
            BilingualText(
                english = stringResource(R.string.emergency_intro_en),
                hindi = stringResource(R.string.emergency_intro_hi),
                emphasis = true,
            )

            SectionCard(title = stringResource(R.string.emergency_1930_title)) {
                Text(
                    stringResource(R.string.emergency_1930_body),
                    style = MaterialTheme.typography.bodyLarge,
                )
                Spacer(Modifier.height(10.dp))
                CalmButton(
                    text = stringResource(R.string.cooloff_call_1930),
                    onClick = {
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:1930")))
                        }
                    },
                )
            }

            SectionCard(title = stringResource(R.string.emergency_portal_title)) {
                Text(
                    stringResource(R.string.emergency_portal_body),
                    style = MaterialTheme.typography.bodyLarge,
                )
                Spacer(Modifier.height(10.dp))
                CalmButton(
                    text = stringResource(R.string.cooloff_open_cybercrime),
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse("https://cybercrime.gov.in/"))
                            )
                        }
                    },
                )
            }

            SectionCard(title = stringResource(R.string.emergency_steps_title)) {
                Text(
                    stringResource(R.string.emergency_steps_body),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
    }
}
