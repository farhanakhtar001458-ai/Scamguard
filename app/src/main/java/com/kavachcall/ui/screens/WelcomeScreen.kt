package com.kavachcall.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.kavachcall.R
import com.kavachcall.ui.components.CalmButton

/**
 * Loads the launcher icon as a bitmap.
 *
 * Crash fix: `painterResource(R.mipmap.ic_launcher)` threw
 * `IllegalArgumentException: Only VectorDrawables and rasterized asset types are
 * supported` because the only resource behind that id is the adaptive-icon XML
 * (`mipmap-anydpi-v26/ic_launcher.xml`, root element `<adaptive-icon>`), which is
 * neither a `<vector>` nor a raster image — Compose's painter loader only accepts
 * those two kinds. Rendering through [android.graphics.drawable.Drawable] handles
 * adaptive icons natively (API 26+, our minSdk), keeping the original visual.
 */
@Composable
private fun rememberLauncherIconBitmap(): android.graphics.Bitmap? {
    val context = LocalContext.current
    return remember(context) {
        val drawable = ContextCompat.getDrawable(context, R.mipmap.ic_launcher) ?: return@remember null
        // AdaptiveIconDrawable can report intrinsic size; fall back to a fixed
        // high-res square so quality never depends on OEM reporting.
        val width = drawable.intrinsicWidth.takeIf { it > 0 } ?: 432
        val height = drawable.intrinsicHeight.takeIf { it > 0 } ?: 432
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, width, height)
        drawable.draw(canvas)
        bitmap
    }
}

@Composable
fun WelcomeScreen(onGetStarted: () -> Unit) {
    val launcherIcon = rememberLauncherIconBitmap()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (launcherIcon != null) {
            Image(
                bitmap = launcherIcon.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier.size(120.dp),
            )
        } else {
            // Fallback: ic_shield is a genuine <vector>, safe for painterResource.
            Image(
                painter = painterResource(R.drawable.ic_shield),
                contentDescription = null,
                modifier = Modifier.size(120.dp),
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            stringResource(R.string.app_name),
            style = MaterialTheme.typography.displaySmall,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.tagline),
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(24.dp))
        Text(
            stringResource(R.string.welcome_bullets),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Start,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(32.dp))
        CalmButton(text = stringResource(R.string.action_get_started), onClick = onGetStarted)
    }
}
