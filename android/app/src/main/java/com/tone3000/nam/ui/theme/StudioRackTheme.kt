package com.tone3000.nam.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class CordexRackPalette(
    val isDark: Boolean,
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
    isDark = true,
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

// Modo Claro: Frente de Amplificador / Rack em Alumínio Escovado (sem branco puro estourado)
val LightBrushedAluminumPalette = CordexRackPalette(
    isDark = false,
    chassisBg = Color(0xFFBAC4D0),
    railBg = Color(0xFFA7B2C0),
    railGroove = Color(0xFF626F80),
    faceplateStart = Color(0xFFD6DEE8),
    faceplateEnd = Color(0xFFC4CEDB),
    faceplateBorder = Color(0xFF6B7888),
    chamferHighlight = Color(0xFFE8EEF5),
    cardBg = Color(0xFFD5DDE7),
    cardBorder = Color(0xFF6E7C8E),
    selectedBg = Color(0xFFE2E8F0),
    selectedBorder = Color(0xFF0F766E),
    oledBg = Color(0xFF12171D),
    oledInsetBorder = Color(0xFF475569),
    textPrimary = Color(0xFF141A22),
    textSecondary = Color(0xFF3A4654),
    accent = Color(0xFF0F766E)
)

val LocalCordexPalette = staticCompositionLocalOf { DarkSilverOlivePalette }

@Immutable
data class StudioRackPalette(
    val isDark: Boolean,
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
    isDark = true,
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

val StudioRackLightPalette = StudioRackPalette(
    isDark = false,
    chassisBg = LightBrushedAluminumPalette.chassisBg,
    chassisBgEnd = LightBrushedAluminumPalette.railBg,
    rackPanel = LightBrushedAluminumPalette.faceplateEnd,
    rackPanelElevated = LightBrushedAluminumPalette.cardBg,
    rackBorder = LightBrushedAluminumPalette.cardBorder,
    inkPrimary = LightBrushedAluminumPalette.textPrimary,
    inkSecondary = LightBrushedAluminumPalette.textSecondary,
    accentLedActive = Color(0xFF059669),
    accentLedBypass = Color(0xFFB45309),
    accentLedWarn = Color(0xFFB45309),
    accentLedClip = Color(0xFFBE123C),
    pedalColor = Color(0xFFD97706),
    headColor = Color(0xFFE11D48),
    cabColor = Color(0xFF0284C7),
    rigColor = Color(0xFF059669),
    chorusColor = Color(0xFF7E22CE),
    delayColor = Color(0xFF0284C7),
    reverbColor = Color(0xFF0F766E),
    uiAccentColor = LightBrushedAluminumPalette.accent,
    masterKnobColor = Color(0xFF334155),
    destructiveColor = Color(0xFFB91C1C),
    standbyLedColor = Color(0xFF626F80),
    knobBody = Color(0xFF4B5563),
    knobRim = LightBrushedAluminumPalette.faceplateBorder,
    knobTrackBg = LightBrushedAluminumPalette.railBg,
    knobTrackFill = LightBrushedAluminumPalette.accent
)

val LocalStudioRackPalette = staticCompositionLocalOf { StudioRackDarkPalette }

@Composable
fun StudioRackTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    val cordexPalette = if (darkTheme) DarkSilverOlivePalette else LightBrushedAluminumPalette
    val palette = if (darkTheme) StudioRackDarkPalette else StudioRackLightPalette
    val colorScheme = if (darkTheme) {
        darkColorScheme(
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
    } else {
        lightColorScheme(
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
    }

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
