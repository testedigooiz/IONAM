package com.tone3000.nam.ui.screens.cenas

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tone3000.nam.model.DspEffectKind
import com.tone3000.nam.model.GearType
import com.tone3000.nam.model.NamAssetItem
import com.tone3000.nam.model.NamCategory
import com.tone3000.nam.model.SlotModuleType
import com.tone3000.nam.model.SlotState
import java.util.Locale

data class CenasPaletteTokens(
    val rootBg: Color,
    val containerBg: Color,
    val elevatedBg: Color,
    val border: Color,
    val headerBorder: Color,
    val dashedBorder: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val subSceneActiveBg: Color,
    val subSceneActiveBorder: Color,
    val subSceneActiveText: Color,
    val techLabelColor: Color
)

val DarkCenasTokens = CenasPaletteTokens(
    rootBg = Color(0xFF0B0D10),
    containerBg = Color(0xFF12151A),
    elevatedBg = Color(0xFF181C23),
    border = Color(0xFF232832),
    headerBorder = Color(0xFF2A313D),
    dashedBorder = Color(0xFF3A4252),
    textPrimary = Color(0xFFF3F4F6),
    textSecondary = Color(0xFF9CA3AF),
    textMuted = Color(0xFF6B7280),
    subSceneActiveBg = Color.White,
    subSceneActiveBorder = Color.White,
    subSceneActiveText = Color(0xFF0E1318),
    techLabelColor = Color(0xFFD1D5DB)
)

data class CenasCategoryStyle(
    val accentColor: Color,
    val fillColor: Color,
    val textColor: Color,
    val chassisBg: Color,
    val chassisGradientEnd: Color
)

data class CenasCategoryControls(
    val hasPreGain: Boolean,
    val hasToneStack: Boolean,
    val hasNoiseGate: Boolean,
    val hasMasterLevel: Boolean
)

enum class CenasCategory(
    val label: String,
    val displayNamePt: String,
    val displayNameEn: String,
    val descriptionPt: String? = null,
    val descriptionEn: String? = null,
    val style: CenasCategoryStyle,
    val controls: CenasCategoryControls
) {
    PEDAL(
        label = "PEDAL",
        displayNamePt = "Pedal",
        displayNameEn = "Pedal",
        style = CenasCategoryStyle(
            accentColor = Color(0xFF4ADE80),
            fillColor = Color(0xFF1E6F3A),
            textColor = Color(0xFFFFFFFF),
            chassisBg = Color(0xFF1E6F3A),
            chassisGradientEnd = Color(0xFF134A26)
        ),
        controls = CenasCategoryControls(
            hasPreGain = true,
            hasToneStack = false,
            hasNoiseGate = false,
            hasMasterLevel = true
        )
    ),
    AMP(
        label = "AMP + CAB",
        displayNamePt = "Amp + Caixa",
        displayNameEn = "Amp + Cab",
        style = CenasCategoryStyle(
            accentColor = Color(0xFFDCE3EA),
            fillColor = Color(0xFFB8C0C8),
            textColor = Color(0xFF0D1117),
            chassisBg = Color(0xFFB8C0C8),
            chassisGradientEnd = Color(0xFF8B949E)
        ),
        controls = CenasCategoryControls(
            hasPreGain = true,
            hasToneStack = true,
            hasNoiseGate = true,
            hasMasterLevel = true
        )
    ),
    HEAD(
        label = "HEAD",
        displayNamePt = "Cabeçote",
        displayNameEn = "Amp Head",
        style = CenasCategoryStyle(
            accentColor = Color(0xFFF2CA63),
            fillColor = Color(0xFFC29838),
            textColor = Color(0xFF12100B),
            chassisBg = Color(0xFFC29838),
            chassisGradientEnd = Color(0xFF9E7825)
        ),
        controls = CenasCategoryControls(
            hasPreGain = true,
            hasToneStack = true,
            hasNoiseGate = true,
            hasMasterLevel = true
        )
    ),
    CAB_IR(
        label = "CAB IR",
        displayNamePt = "Gabinete / IR",
        displayNameEn = "Cabinet / IR",
        style = CenasCategoryStyle(
            accentColor = Color(0xFFC48B5C),
            fillColor = Color(0xFF4E2C1A),
            textColor = Color(0xFFFAF5EF),
            chassisBg = Color(0xFF4E2C1A),
            chassisGradientEnd = Color(0xFF2E1A10)
        ),
        controls = CenasCategoryControls(
            hasPreGain = false,
            hasToneStack = false,
            hasNoiseGate = false,
            hasMasterLevel = true
        )
    ),
    DIGITAL_CHAOS(
        label = "DIGITAL",
        displayNamePt = "Digital Chaos",
        displayNameEn = "Digital Chaos",
        descriptionPt = "Futuros plugins CLAP e outros sons digitais",
        descriptionEn = "Future CLAP plug-ins and other digital sounds",
        style = CenasCategoryStyle(
            accentColor = Color(0xFFA78BFA),
            fillColor = Color(0xFF40315F),
            textColor = Color(0xFFFFFFFF),
            chassisBg = Color(0xFF40315F),
            chassisGradientEnd = Color(0xFF2C2144)
        ),
        controls = CenasCategoryControls(
            hasPreGain = false,
            hasToneStack = false,
            hasNoiseGate = false,
            hasMasterLevel = false
        )
    ),
    DSP(
        label = "DSP",
        displayNamePt = "DSP / Efeitos",
        displayNameEn = "DSP / FX",
        style = CenasCategoryStyle(
            accentColor = Color(0xFFA78BFA),
            fillColor = Color(0xFF5B3B8C),
            textColor = Color(0xFFFFFFFF),
            chassisBg = Color(0xFF5B3B8C),
            chassisGradientEnd = Color(0xFF3B255E)
        ),
        controls = CenasCategoryControls(
            hasPreGain = false,
            hasToneStack = false,
            hasNoiseGate = false,
            hasMasterLevel = false
        )
    );

    companion object {
        fun fromAsset(item: NamAssetItem): CenasCategory = when {
            item.category == NamCategory.PEDAIS -> PEDAL
            item.category == NamCategory.AMPS_COMPLETOS -> AMP
            item.category == NamCategory.CABECOTES -> HEAD
            item.category == NamCategory.GABINETES || item.category == NamCategory.IR -> CAB_IR
            item.gearType.kind == "cab" -> CAB_IR
            item.gearType.kind == "pedal" -> PEDAL
            item.gearType.kind == "amp" -> HEAD
            else -> HEAD
        }

        fun fromSlot(slot: SlotState, acervoItems: List<NamAssetItem>): CenasCategory {
            if (slot.dspKind != null || slot.moduleType == SlotModuleType.DSP_EFFECT) return DSP
            val path = slot.namFilePath
            val item = acervoItems.firstOrNull { it.filePath == path }
            if (item != null && item.category != NamCategory.IMPORTADOS) {
                return fromAsset(item)
            }
            if (item != null && item.gearType.kind != "generic") {
                return fromAsset(item)
            }
            val combined = "${slot.title} ${slot.namModelName ?: ""}"
            return when {
                combined.contains("Pedal", ignoreCase = true) ||
                    combined.contains("drive", ignoreCase = true) ||
                    combined.contains("ts9", ignoreCase = true) ||
                    combined.contains("fuzz", ignoreCase = true) ||
                    combined.contains("boost", ignoreCase = true) ||
                    combined.contains("dist", ignoreCase = true) ||
                    combined.contains("rat", ignoreCase = true) ||
                    combined.contains("muff", ignoreCase = true) ||
                    combined.contains("flanger", ignoreCase = true) -> PEDAL
                combined.contains("Combo", ignoreCase = true) ||
                    combined.contains("twin", ignoreCase = true) -> AMP
                combined.contains("Head", ignoreCase = true) ||
                    combined.contains("Cabeçote", ignoreCase = true) ||
                    combined.contains("plexi", ignoreCase = true) ||
                    combined.contains("5150", ignoreCase = true) -> HEAD
                combined.contains("Cab", ignoreCase = true) ||
                    combined.contains("IR", ignoreCase = true) ||
                    combined.contains("4x12", ignoreCase = true) ||
                    combined.contains("v30", ignoreCase = true) -> CAB_IR
                combined.contains("Rig", ignoreCase = true) -> AMP
                else -> HEAD
            }
        }
    }
}

data class ResolvedHardwareColors(
    val gearType: GearType,
    val faceplate: Color,
    val ink: Color,
    val accentBorder: Color
)

fun inferGearTypeFromName(name: String, category: NamCategory): GearType {
    val t = name.lowercase(Locale.ROOT)
    val isHighGainTerm = Regex("""\b(high[\s_-]*gain|hi[\s_-]*gain|modern|metal|heavy|ultra|extreme|shred)\b""").containsMatchIn(t)
    val isRatOrHighGainPedal = Regex("""\b(pro\s*co|proco|whiteface|turbo\s*rat|dirty\s*rat|rat|hm-?2|mt-?2|metal\s*zone|heavy\s*metal|ml-?2|md-?2|be-?od|revv|riot|shredmaster)\b""").containsMatchIn(t)
    val isOverdriveWord = t.contains("overdrive") ||
        t.contains("ts9") || t.contains("ts-9") ||
        t.contains("ts808") || t.contains("ts-808") ||
        t.contains("sd1") || t.contains("sd-1") ||
        t.contains("od1") || t.contains("od-1") ||
        t.contains("tubescreamer") || t.contains("tube screamer") ||
        t.contains("blues driver") || t.contains("bd-2") || t.contains("bd2") ||
        (Regex("""\bod\b""").containsMatchIn(t) && !Regex("""\bbe-?od\b""").containsMatchIn(t))

    return when {
        t.contains("fuzz") || t.contains("muff") -> GearType.FUZZ
        t.contains("flanger") || t.contains("bf-2") || t.contains("bf2") || t.contains("bf-3") -> GearType.FLANGER
        t.contains("chorus") || t.contains("ce-2") || t.contains("ce2") || t.contains("small clone") -> GearType.CHORUS
        t.contains("delay") || t.contains("dd-3") || t.contains("dd3") || t.contains("echo") -> GearType.DELAY
        t.contains("reverb") || t.contains("hall") || t.contains("plate") || t.contains("spring") -> GearType.REVERB
        isOverdriveWord -> GearType.OVERDRIVE
        t.contains("whammy") || t.contains("pitch shift") || t.contains("pitch-shift") || t.contains("detune") -> GearType.WHAMMY
        t.contains("octav") || t.contains("oitav") || t.contains("pog") || t.contains("oc-2") || t.contains("oc2") || t.contains("oc-5") || t.contains("oc5") -> GearType.OCTAVER
        t.contains("booster") || t.contains("boost") || t.contains("micro amp") || t.contains("klon") || t.contains("ep ") -> GearType.BOOSTER
        category != NamCategory.CABECOTES && category != NamCategory.AMPS_COMPLETOS &&
            (isRatOrHighGainPedal || ((t.contains("dist") || category == NamCategory.PEDAIS) && isHighGainTerm)) -> GearType.DISTORTION_HIGH_GAIN
        t.contains("dist") || t.contains("ds1") || t.contains("ds-1") || t.contains("ds2") || t.contains("ds-2") -> GearType.DISTORTION
        t.contains("gate") -> GearType.NOISE_GATE
        t.contains("comp") -> GearType.COMPRESSOR
        t.contains("preamp") || t.contains("pre amp") || t.contains("pre-amp") -> GearType.PRE_AMP
        t.contains("5150") || t.contains("recto") || t.contains("diezel") || t.contains("high") || t.contains("djent") -> GearType.HIGH_GAIN
        t.contains("combo") || t.contains("twin") || t.contains("deluxe") || t.contains("ac30") || t.contains("tweed") -> GearType.AMP_COMBO
        t.contains("cab") || t.contains("4x12") || t.contains("2x12") || t.contains("v30") || t.contains(".wav") -> GearType.CABINET
        t.contains("head") || t.contains("plexi") || t.contains("jcm") || t.contains("cabeçote") -> GearType.AMP_HEAD
        category == NamCategory.PEDAIS -> GearType.OVERDRIVE
        category == NamCategory.CABECOTES -> GearType.AMP_HEAD
        category == NamCategory.GABINETES || category == NamCategory.IR -> GearType.CABINET
        category == NamCategory.AMPS_COMPLETOS -> GearType.AMP_COMBO
        else -> GearType.UNKNOWN
    }
}

private fun GearType.toResolved(): ResolvedHardwareColors = ResolvedHardwareColors(
    gearType = this,
    faceplate = Color(faceplate),
    ink = Color(ink),
    accentBorder = Color(accentBorder)
)

fun resolveSlotHardwareColors(
    slot: SlotState,
    acervoItems: List<NamAssetItem>
): ResolvedHardwareColors {
    if (slot.dspKind != null || slot.moduleType == SlotModuleType.DSP_EFFECT) {
        val gearType = when (slot.dspKind) {
            DspEffectKind.COMPRESSOR -> GearType.COMPRESSOR
            DspEffectKind.CHORUS -> GearType.CHORUS
            DspEffectKind.DELAY -> GearType.DELAY
            DspEffectKind.WHAMMY -> GearType.WHAMMY
            DspEffectKind.OCTAVER -> GearType.OCTAVER
            DspEffectKind.REVERB, null -> GearType.REVERB
        }
        return gearType.toResolved()
    }

    val resolvedCat = CenasCategory.fromSlot(slot, acervoItems)
    if (resolvedCat == CenasCategory.AMP) return GearType.AMP_COMBO.toResolved()
    if (resolvedCat == CenasCategory.HEAD) return GearType.AMP_HEAD.toResolved()
    if (resolvedCat == CenasCategory.CAB_IR) return GearType.CABINET.toResolved()

    val matchedItem = acervoItems.firstOrNull { it.filePath == slot.namFilePath }
    if (matchedItem != null && matchedItem.gearType != GearType.UNKNOWN) {
        return matchedItem.gearType.toResolved()
    }

    val fallbackCat = matchedItem?.category ?: NamCategory.CABECOTES
    return inferGearTypeFromName("${slot.namModelName ?: ""} ${slot.title}", fallbackCat).toResolved()
}

fun resolveAssetHardwareColors(
    item: NamAssetItem,
    fallbackCat: CenasCategory? = null
): ResolvedHardwareColors {
    val cat = fallbackCat ?: CenasCategory.fromAsset(item)
    if (cat == CenasCategory.AMP) return GearType.AMP_COMBO.toResolved()
    if (cat == CenasCategory.HEAD) return GearType.AMP_HEAD.toResolved()
    if (cat == CenasCategory.CAB_IR) return GearType.CABINET.toResolved()
    if (item.gearType != GearType.UNKNOWN) return item.gearType.toResolved()

    val inferred = inferGearTypeFromName("${item.name} ${item.groupTitle ?: ""}", item.category)
    if (inferred != GearType.UNKNOWN) return inferred.toResolved()

    val style = cat.style
    val mappedGear = when (cat) {
        CenasCategory.PEDAL -> GearType.OVERDRIVE
        CenasCategory.DSP -> GearType.REVERB
        else -> GearType.AMP_HEAD
    }
    return ResolvedHardwareColors(
        gearType = mappedGear,
        faceplate = style.fillColor,
        ink = style.textColor,
        accentBorder = style.accentColor
    )
}

fun DrawScope.drawHardwareSurfaceStripes(
    gearType: GearType,
    maxHeightPx: Float = size.height
) {
    val areaHeight = maxHeightPx.coerceAtLeast(1f)
    when (gearType) {
        GearType.AMP_COMBO -> {
            val bands = ((areaHeight / 3.dp.toPx()).toInt()).coerceIn(6, 28)
            for (i in 0 until bands) {
                val y = (i + 0.5f) * (areaHeight / bands)
                val stripeColor = if (i % 2 == 0) Color(0xFFCBD3DC) else Color(0xFFA5AEB8)
                drawLine(
                    color = stripeColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = if (i % 3 == 0) 1.3.dp.toPx() else 0.8.dp.toPx()
                )
            }
        }
        GearType.AMP_HEAD, GearType.HIGH_GAIN -> {
            val bands = ((areaHeight / 3.dp.toPx()).toInt()).coerceIn(6, 28)
            for (i in 0 until bands) {
                val y = (i + 0.5f) * (areaHeight / bands)
                val stripeColor = if (i % 2 == 0) Color(0xFFD6AE4F) else Color(0xFFAA822B)
                drawLine(
                    color = stripeColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = if (i % 3 == 0) 1.3.dp.toPx() else 0.8.dp.toPx()
                )
            }
        }
        GearType.CABINET -> {
            val bands = ((areaHeight / 5.dp.toPx()).toInt()).coerceIn(5, 20)
            for (i in 0 until bands) {
                val y = (i + 0.5f) * (areaHeight / bands)
                val stripeColor = if (i % 2 == 0) Color(0xFF5C3520) else Color(0xFF3E2112)
                drawLine(
                    color = stripeColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1.2.dp.toPx()
                )
            }
        }
        else -> Unit
    }
}

fun Modifier.dashedBorder(
    strokeWidth: Dp,
    color: Color,
    cornerRadius: Dp,
    dashLength: Dp = 8.dp,
    gapLength: Dp = 6.dp
): Modifier = this.drawBehind {
    val strokePx = strokeWidth.toPx()
    val halfStroke = strokePx / 2f
    val radiusPx = cornerRadius.toPx()
    val pathEffect = PathEffect.dashPathEffect(
        floatArrayOf(dashLength.toPx(), gapLength.toPx()),
        0f
    )
    drawRoundRect(
        color = color,
        topLeft = Offset(halfStroke, halfStroke),
        size = Size(size.width - strokePx, size.height - strokePx),
        cornerRadius = CornerRadius(radiusPx, radiusPx),
        style = Stroke(width = strokePx, pathEffect = pathEffect)
    )
}

fun formatDb(v: Float): String =
    if (v >= 0f) "+%.1f dB".format(Locale.US, v) else "%.1f dB".format(Locale.US, v)
