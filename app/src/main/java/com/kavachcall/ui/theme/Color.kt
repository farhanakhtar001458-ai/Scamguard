package com.kavachcall.ui.theme

import androidx.compose.ui.graphics.Color

// Brand palette — calm, high-contrast, senior-friendly.
val DeepNavy = Color(0xFF16324F)
val WarmBackground = Color(0xFFF7F5F0)
val SurfaceWhite = Color(0xFFFFFFFF)
val CalmTeal = Color(0xFF2E7D6B)
val SoftText = Color(0xFF2B2B2B)
val MutedText = Color(0xFF5C6670)

// Risk tier colors (prototype thresholds — heuristic, not probability)
val TierLow = Color(0xFF3FB07A)
val TierAmber = Color(0xFFE8A33D)
val TierOrange = Color(0xFFE07A3F)
val TierRed = Color(0xFFC62828)

fun tierColor(tier: com.kavachcall.detection.RiskTier): Color = when (tier) {
    com.kavachcall.detection.RiskTier.LOW -> TierLow
    com.kavachcall.detection.RiskTier.AMBER -> TierAmber
    com.kavachcall.detection.RiskTier.ORANGE -> TierOrange
    com.kavachcall.detection.RiskTier.RED -> TierRed
}
