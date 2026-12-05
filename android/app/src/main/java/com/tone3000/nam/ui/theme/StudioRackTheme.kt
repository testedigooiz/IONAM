package com.tone3000.nam.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class CordexRackPalette(
    val chassisBg: Color,
    val railBg: Color,
    val railGroove: Color,
    val faceplateStart: Color,
    val faceplateEnd: Color,
    val faceplateBorder: Color,
    val chamferHighlight: Color,
    val cardBg: Color,
    val cardBorder: Color,
    val selectedBg: Color,
    val selectedBorder: Color,
    val oledBg: Color,
    val oledInsetBorder: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color
)

val DarkSilverOlivePalette = CordexRackPalette(
    chassisBg = Color(0xFF1E242B),
    railBg = Color(0xFF252D36),
    railGroove = Color(0xFF161B21),
    faceplateStart = Color(0xFF2D423A),
    faceplateEnd = Color(0xFF23352E),
    faceplateBorder = Color(0xFF527568),
    chamferHighlight = Color(0xFF6B7B8F),
    cardBg = Color(0xFF323E4B),
    cardBorder = Color(0xFF5A6B7E),
    selectedBg = Color(0xFF394857),
    selectedBorder = Color(0xFF14F1D9),
    oledBg = Color(0xFF12171D),
    oledInsetBorder = Color(0xFF475569),
    textPrimary = Color(0xFFF8FAFC),
    textSecondary = Color(0xFFD8E1EB),
    accent = Color(0xFF14F1D9)
)

val LocalCordexPalette = staticCompositionLocalOf { DarkSilverOlivePalette }

@Immutable
data class StudioRackPalette(
    val chassisBg: Color,
    val chassisBgEnd: Color,
    val rackPanel: Color,
    val rackPanelElevated: Color,
    val rackBorder: Color,
    val inkPrimary: Color,
    val inkSecondary: Color,
    val accentLedActive: Color,
    val accentLedBypass: Color,
    val accentLedWarn: Color,
    val accentLedClip: Color,
    val pedalColor: Color,
    val headColor: Color,
    val cabColor: Color,
    val rigColor: Color,
    val chorusColor: Color,
    val delayColor: Color,
    val reverbColor: Color,
    val uiAccentColor: Color,
    val masterKnobColor: Color,
    val destructiveColor: Color,
    val standbyLedColor: Color,
    val knobBody: Color,
    val knobRim: Color,
    val knobTrackBg: Color,
    val knobTrackFill: Color
)

val StudioRackDarkPalette = StudioRackPalette(
    chassisBg = DarkSilverOlivePalette.chassisBg,
    chassisBgEnd = DarkSilverOlivePalette.chassisBg,
    rackPanel = Color(0xFF28313B),
    rackPanelElevated = DarkSilverOlivePalette.cardBg,
    rackBorder = DarkSilverOlivePalette.cardBorder,
    inkPrimary = DarkSilverOlivePalette.textPrimary,
    inkSecondary = DarkSilverOlivePalette.textSecondary,
    accentLedActive = Color(0xFF22FF9E),
    accentLedBypass = Color(0xFFF59E0B),
    accentLedWarn = Color(0xFFFBBF24),
    accentLedClip = Color(0xFFF43F5E),
    pedalColor = Color(0xFFF59E0B),
    headColor = Color(0xFFF43F5E),
    cabColor = Color(0xFF38BDF8),
    rigColor = Color(0xFF10B981),
    chorusColor = Color(0xFFA855F7),
    delayColor = Color(0xFF0EA5E9),
    reverbColor = Color(0xFF14F1D9),
    uiAccentColor = DarkSilverOlivePalette.accent,
    masterKnobColor = Color(0xFFE2E8F0),
    destructiveColor = Color(0xFFEF4444),
    standbyLedColor = Color(0xFF74869B),
    knobBody = Color(0xFF2A3440),
    knobRim = Color(0xFF74869B),
    knobTrackBg = DarkSilverOlivePalette.railGroove,
    knobTrackFill = DarkSilverOlivePalette.accent
)

val LocalStudioRackPalette = staticCompositionLocalOf { StudioRackDarkPalette }

@Composable
fun StudioRackTheme(
    content: @Composable () -> Unit
) {
    val cordexPalette = DarkSilverOlivePalette
    val palette = StudioRackDarkPalette
    val colorScheme = darkColorScheme(
        primary = cordexPalette.accent,
        secondary = palette.accentLedActive,
        background = cordexPalette.chassisBg,
        surface = cordexPalette.cardBg,
        surfaceVariant = cordexPalette.selectedBg,
        onBackground = cordexPalette.textPrimary,
        onSurface = cordexPalette.textPrimary,
        onSurfaceVariant = cordexPalette.textSecondary,
        outline = cordexPalette.cardBorder
    )

    CompositionLocalProvider(
        LocalCordexPalette provides cordexPalette,
        LocalStudioRackPalette provides palette
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}
