package com.tone3000.nam.ui.components

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.tone3000.nam.ui.theme.LightMaterials
import java.util.Locale

/**
 * Light-branch HUD only: rate and DSP load. Frames, milliseconds and xRuns
 * stay in MONITOR. The dark branch keeps its original hardware strip text.
 */
@Composable
fun MinimalHudLight(dspLoadPercent: Float) {
    Text(
        text = String.format(Locale.US, "48 kHz · DSP %.0f%%", dspLoadPercent),
        color = LightMaterials.GoldDeep,
        fontSize = 10.sp,
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.SemiBold,
        style = TextStyle(fontFeatureSettings = "tnum")
    )
}
