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

// Modo Claro: porcelana / papel / tinta / grafite / cobre.
// Cores realmente novas, nao versoes claro-desaturadas do tema escuro.
val LightBrushedAluminumPalette = CordexRackPalette(
    isDark = false,
    chassisBg = Color(0xFFEDF0F7),
    railBg = Color(0xFFE4E8F1),
    railGroove = Color(0xFF8C8FA8),
    faceplateStart = Color(0xFFF7F9FD),
    faceplateEnd = Color(0xFFECEEF5),
    faceplateBorder = Color(0xFFB9BFCF),
    chamferHighlight = Color(0xFFFFFFFF),
    cardBg = Color(0xFFF5F7FC),
    cardBorder = Color(0xFFB9BFCF),
    selectedBg = Color(0xFFE8ECF6),
    selectedBorder = Color(0xFF2D6CDF),
    oledBg = Color(0xFF12171D),
    oledInsetBorder = Color(0xFF8C8FA8),
    textPrimary = Color(0xFF1C2230),
    textSecondary = Color(0xFF5E6678),
    accent = Color(0xFF2D6CDF)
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
    chassisBg = Color(0xFFEDF0F7),
    chassisBgEnd = Color(0xFFE4E8F1),
    rackPanel = Color(0xFFECEEF5),
    rackPanelElevated = Color(0xFFF7F9FD),
    rackBorder = Color(0xFFB9BFCF),
    inkPrimary = Color(0xFF1C2230),
    inkSecondary = Color(0xFF5E6678),
    accentLedActive = Color(0xFF2D6CDF),
    accentLedBypass = Color(0xFF6E6458),
    accentLedWarn = Color(0xFFC77B00),
    accentLedClip = Color(0xFFC62828),
    pedalColor = Color(0xFFD97706),
    headColor = Color(0xFFE11D48),
    cabColor = Color(0xFF0284C7),
    rigColor = Color(0xFF059669),
    chorusColor = Color(0xFF7E22CE),
    delayColor = Color(0xFF0284C7),
    reverbColor = Color(0xFF0F766E),
    uiAccentColor = Color(0xFF2D6CDF),
    masterKnobColor = Color(0xFF2C3444),
    destructiveColor = Color(0xFFC62828),
    standbyLedColor = Color(0xFF8C8FA8),
    knobBody = Color(0xFF2C3444),
    knobRim = Color(0xFF9AA3B8),
    knobTrackBg = Color(0xFFDDE2EC),
    knobTrackFill = Color(0xFF2D6CDF)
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
