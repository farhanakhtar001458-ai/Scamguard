package com.kavachcall.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val KavachColorScheme = lightColorScheme(
    primary = DeepNavy,
    onPrimary = Color.White,
    secondary = CalmTeal,
    onSecondary = Color.White,
    background = WarmBackground,
    onBackground = SoftText,
    surface = SurfaceWhite,
    onSurface = SoftText,
    surfaceVariant = Color(0xFFECE8E1),
    onSurfaceVariant = MutedText,
    error = TierRed,
    onError = Color.White,
    outline = Color(0xFFB9B3AA),
)

/**
 * KavachCall theme. Dynamic color is intentionally NOT used so tier colors stay
 * consistent and high-contrast for accessibility.
 */
@Composable
fun KavachCallTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    // Light, calm palette is part of the senior-friendly design; dark mode keeps
    // the same structure with slightly dimmed background.
    val scheme = if (darkTheme) {
        KavachColorScheme.copy(
            background = Color(0xFF12161A),
            onBackground = Color(0xFFECE8E1),
            surface = Color(0xFF1B2126),
            onSurface = Color(0xFFECE8E1),
            surfaceVariant = Color(0xFF252C33),
            onSurfaceVariant = Color(0xFFB9C0C7),
        )
    } else {
        KavachColorScheme
    }
    MaterialTheme(
        colorScheme = scheme,
        typography = KavachTypography,
        content = content,
    )
}
