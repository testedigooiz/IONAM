package com.tone3000.nam.ui.screens

import android.content.res.Configuration
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tone3000.nam.data.NamGrouping
import com.tone3000.nam.model.ChorusParams
import com.tone3000.nam.model.DelayParams
import com.tone3000.nam.model.DspEffectKind
import com.tone3000.nam.model.KnobIndex
import com.tone3000.nam.model.NamAssetItem
import com.tone3000.nam.model.NamCategory
import com.tone3000.nam.model.ReverbParams
import com.tone3000.nam.model.RigScene
import com.tone3000.nam.model.RigUiState
import com.tone3000.nam.model.SlotBypassState
import com.tone3000.nam.model.SlotModuleType
import com.tone3000.nam.model.SlotState
import com.tone3000.nam.ui.components.AmpKnob
import com.tone3000.nam.ui.components.VariantPickerDialog
import java.util.Locale

// ================================================================================
// 1. SISTEMA DE CORES E SUPERFÍCIES DA GUIA CENAS (Preto Carbono Industrial)
// ================================================================================
private val CenasRootBg = Color(0xFF0B0D10)
private val CenasContainerBg = Color(0xFF12151A)
private val CenasElevatedBg = Color(0xFF181C23)
private val CenasBorder = Color(0xFF232832)
private val CenasHeaderBorder = Color(0xFF2A313D)
private val CenasDashedBorder = Color(0xFF3A4252)
private val CenasTextPrimary = Color(0xFFF3F4F6)
private val CenasTextSecondary = Color(0xFF9CA3AF)
private val CenasTextMuted = Color(0xFF6B7280)
private val CenasSubSceneActiveBg = Color(0xFF132A2E)
private val CenasSubSceneActiveBorder = Color(0xFF14B8A6)
private val CenasSubSceneActiveText = Color(0xFF2DD4BF)

// ================================================================================
// 3. PALETA DETERMINÍSTICA POR CATEGORIA (OS #30 HERITAGE SKEUOMORPHIC PALETTE)
// ================================================================================
enum class CenasCategory(
    val label: String,
    val displayNamePt: String,
    val accentColor: Color,
    val fillColor: Color,
    val textColor: Color,
    val chassisBg: Color,
    val chassisGradientEnd: Color
) {
    PEDAL("PEDAL", "Pedais", Color(0xFF10B981), Color(0xFF059669), Color(0xFFFFFFFF), Color(0xFF0D2818), Color(0xFF04180D)), // Verde Tube Screamer
    AMP("AMP", "Amps Combo", Color(0xFFD4C5A9), Color(0xFFB5A482), Color(0xFF111317), Color(0xFF2A2722), Color(0xFF181613)), // Tweed Vintage Fender
    HEAD("HEAD", "Cabeçotes", Color(0xFFEAB308), Color(0xFFCA8A04), Color(0xFF111317), Color(0xFF2D2305), Color(0xFF191302)), // Marshall Gold Brass
    CAB_IR("CAB IR", "Gabinetes / IR", Color(0xFFEF4444), Color(0xFFDC2626), Color(0xFFFFFFFF), Color(0xFF2C1010), Color(0xFF190606)), // Cab / Speaker Enclosure
    RIG("RIG", "Rigs Completos", Color(0xFFF97316), Color(0xFFEA580C), Color(0xFFFFFFFF), Color(0xFF2E1705), Color(0xFF1A0B02)), // Rig High-Gain
    DSP("DSP", "DSP / Efeitos", Color(0xFF8B5CF6), Color(0xFF7C3AED), Color(0xFFFFFFFF), Color(0xFF21103D), Color(0xFF120724)); // Roxo Oficial DSP CORDEX OS #30

    companion object {
        fun fromSlot(slot: SlotState, acervoItems: List<NamAssetItem>): CenasCategory {
            if (slot.dspKind != null || slot.moduleType == SlotModuleType.DSP_EFFECT) return DSP
            val path = slot.namFilePath
            val item = acervoItems.firstOrNull { it.filePath == path }
            return when {
                item?.category == NamCategory.PEDAIS -> PEDAL
                item?.category == NamCategory.AMPS_COMPLETOS -> AMP
                item?.category == NamCategory.CABECOTES -> HEAD
                item?.category == NamCategory.GABINETES || item?.category == NamCategory.IR -> CAB_IR
                slot.title.contains("Pedal", ignoreCase = true) -> PEDAL
                slot.title.contains("Combo", ignoreCase = true) -> AMP
                slot.title.contains("Head", ignoreCase = true) || slot.title.contains("Cabeçote", ignoreCase = true) -> HEAD
                slot.title.contains("Cab", ignoreCase = true) || slot.title.contains("IR", ignoreCase = true) -> CAB_IR
                slot.title.contains("Rig", ignoreCase = true) -> RIG
                else -> HEAD
            }
        }
    }
}

// ================================================================================
// 3B. ÍCONES VETORIAIS GEOMÉTRICOS EXATOS (COMPOSE CANVAS - SEM MARCAS/LOGOS)
// ================================================================================

@Composable
fun StompBoxIcon(modifier: Modifier = Modifier, tint: Color = Color(0xFF0A84FF)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        // Contorno externo: retângulo arredondado ocupando 0.14f a 0.86f horiz e 0.06f a 0.94f vert
        drawRoundRect(
            color = tint,
            topLeft = Offset(0.14f * w, 0.06f * h),
            size = Size(0.72f * w, 0.88f * h),
            cornerRadius = CornerRadius(0.14f * w, 0.14f * w),
            style = Stroke(width = 0.08f * w)
        )
        // Controles superiores: 3 pequenos círculos alinhados em y = 0.24f * h
        drawCircle(color = tint, radius = 0.055f * w, center = Offset(0.32f * w, 0.24f * h))
        drawCircle(color = tint, radius = 0.055f * w, center = Offset(0.50f * w, 0.24f * h))
        drawCircle(color = tint, radius = 0.055f * w, center = Offset(0.68f * w, 0.24f * h))
        // Footswitch inferior: retângulo em x = 0.30f..0.70f * w, y = 0.54f..0.80f * h com ponto central
        drawRect(
            color = tint,
            topLeft = Offset(0.30f * w, 0.54f * h),
            size = Size(0.40f * w, 0.26f * h),
            style = Stroke(width = 0.07f * w)
        )
        drawCircle(color = tint, radius = 0.03f * w, center = Offset(0.50f * w, 0.67f * h))
    }
}

@Composable
fun ComboAmpIcon(modifier: Modifier = Modifier, tint: Color = Color(0xFFC8BFA8)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        // Alça superior centralizada
        drawRoundRect(
            color = tint,
            topLeft = Offset(0.36f * w, 0.04f * h),
            size = Size(0.28f * w, 0.12f * h),
            cornerRadius = CornerRadius(0.04f * w, 0.04f * w),
            style = Stroke(width = 0.07f * h)
        )
        // Corpo do combo
        drawRoundRect(
            color = tint,
            topLeft = Offset(0.08f * w, 0.16f * h),
            size = Size(0.84f * w, 0.76f * h),
            cornerRadius = CornerRadius(0.08f * w, 0.08f * w),
            style = Stroke(width = 0.08f * h)
        )
        // Painel de controles superior: linha divisória em y = 0.34f * h
        drawLine(
            color = tint,
            start = Offset(0.08f * w, 0.34f * h),
            end = Offset(0.92f * w, 0.34f * h),
            strokeWidth = 0.04f * h
        )
        // 5 pequenos pontos em y = 0.25f * h
        val step = (0.80f * w - 0.20f * w) / 4f
        for (i in 0..4) {
            drawCircle(color = tint, radius = 0.025f * w, center = Offset(0.20f * w + i * step, 0.25f * h))
        }
        // Grade do alto-falante: área inferior x = 0.15f..0.85f * w, y = 0.40f..0.85f * h com malha
        val gridLeft = 0.15f * w
        val gridRight = 0.85f * w
        val gridTop = 0.40f * h
        val gridBottom = 0.85f * h
        val vSteps = 4
        val vDelta = (gridRight - gridLeft) / vSteps
        for (i in 1 until vSteps) {
            drawLine(
                color = tint,
                start = Offset(gridLeft + i * vDelta, gridTop),
                end = Offset(gridLeft + i * vDelta, gridBottom),
                strokeWidth = 0.03f * w
            )
        }
        val hSteps = 3
        val hDelta = (gridBottom - gridTop) / hSteps
        for (i in 1 until hSteps) {
            drawLine(
                color = tint,
                start = Offset(gridLeft, gridTop + i * hDelta),
                end = Offset(gridRight, gridTop + i * hDelta),
                strokeWidth = 0.03f * w
            )
        }
    }
}

@Composable
fun HeadAmpIcon(modifier: Modifier = Modifier, tint: Color = Color(0xFFFFB300)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        // Alça superior centralizada
        drawRoundRect(
            color = tint,
            topLeft = Offset(0.35f * w, 0.05f * h),
            size = Size(0.30f * w, 0.13f * h),
            cornerRadius = CornerRadius(0.04f * w, 0.04f * w),
            style = Stroke(width = 0.08f * h)
        )
        // Corpo do cabeçote
        drawRoundRect(
            color = tint,
            topLeft = Offset(0.06f * w, 0.18f * h),
            size = Size(0.88f * w, 0.72f * h),
            cornerRadius = CornerRadius(0.08f * w, 0.08f * w),
            style = Stroke(width = 0.08f * h)
        )
        // Painel inferior: linha divisória em y = 0.56f * h
        drawLine(
            color = tint,
            start = Offset(0.06f * w, 0.56f * h),
            end = Offset(0.94f * w, 0.56f * h),
            strokeWidth = 0.04f * h
        )
        // 6 pequenos pontos em y = 0.72f * h
        val hStep = (0.82f * w - 0.18f * w) / 5f
        for (i in 0..5) {
            drawCircle(color = tint, radius = 0.028f * w, center = Offset(0.18f * w + i * hStep, 0.72f * h))
        }
    }
}

@Composable
fun CabSpeaker4x12Icon(modifier: Modifier = Modifier, tint: Color = Color(0xFFE11D48)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        // 2 pés na base
        drawRect(color = tint, topLeft = Offset(0.16f * w, 0.90f * h), size = Size(0.12f * w, 0.08f * h))
        drawRect(color = tint, topLeft = Offset(0.72f * w, 0.90f * h), size = Size(0.12f * w, 0.08f * h))
        // Caixa acústica externa
        drawRoundRect(
            color = tint,
            topLeft = Offset(0.10f * w, 0.06f * h),
            size = Size(0.80f * w, 0.84f * h),
            cornerRadius = CornerRadius(0.06f * w, 0.06f * w),
            style = Stroke(width = 0.08f * w)
        )
        // 4 alto-falantes 2x2
        val centers = listOf(
            Offset(0.31f * w, 0.29f * h),
            Offset(0.69f * w, 0.29f * h),
            Offset(0.31f * w, 0.67f * h),
            Offset(0.69f * w, 0.67f * h)
        )
        centers.forEach { c ->
            drawCircle(color = tint, radius = 0.13f * w, center = c, style = Stroke(width = 0.05f * w))
            drawCircle(color = tint, radius = 0.045f * w, center = c)
        }
    }
}

@Composable
fun RigStackIcon(modifier: Modifier = Modifier, tint: Color = Color(0xFF10B981)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        // Head superior
        drawRoundRect(
            color = tint,
            topLeft = Offset(0.18f * w, 0.10f * h),
            size = Size(0.64f * w, 0.34f * h),
            cornerRadius = CornerRadius(0.05f * w, 0.05f * w),
            style = Stroke(width = 0.07f * w)
        )
        // Cab inferior
        drawRoundRect(
            color = tint,
            topLeft = Offset(0.12f * w, 0.48f * h),
            size = Size(0.76f * w, 0.42f * h),
            cornerRadius = CornerRadius(0.06f * w, 0.06f * w),
            style = Stroke(width = 0.07f * w)
        )
    }
}

@Composable
fun DspSlidersIcon(modifier: Modifier = Modifier, tint: Color = Color(0xFF8B5CF6)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val tracks = listOf(
            0.25f * h to 0.32f * w,
            0.50f * h to 0.64f * w,
            0.75f * h to 0.44f * w
        )
        tracks.forEach { (y, sliderX) ->
            drawLine(
                color = tint,
                start = Offset(0.14f * w, y),
                end = Offset(0.86f * w, y),
                strokeWidth = 0.05f * h
            )
            drawRect(
                color = tint,
                topLeft = Offset(sliderX - 0.06f * w, y - 0.08f * h),
                size = Size(0.12f * w, 0.16f * h)
            )
        }
    }
}

@Composable
fun CategoryVectorIcon(
    category: CenasCategory,
    tint: Color,
    modifier: Modifier = Modifier
) {
    when (category) {
        CenasCategory.PEDAL -> StompBoxIcon(modifier = modifier, tint = tint)
        CenasCategory.AMP -> ComboAmpIcon(modifier = modifier, tint = tint)
        CenasCategory.HEAD -> HeadAmpIcon(modifier = modifier, tint = tint)
        CenasCategory.CAB_IR -> CabSpeaker4x12Icon(modifier = modifier, tint = tint)
        CenasCategory.RIG -> RigStackIcon(modifier = modifier, tint = tint)
        CenasCategory.DSP -> DspSlidersIcon(modifier = modifier, tint = tint)
    }
}

// ================================================================================
// HELPER: ELEMENTOS ESKEUMÓRFICOS VETORIAIS (PARAFUSO ALLEN, FOOTSWITCH, LED ANALÓGICO)
// ================================================================================
@Composable
fun HexBoltScrew(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val r = w * 0.46f
        val center = Offset(w * 0.5f, h * 0.5f)
        // Corpo do parafuso usinado metálico com chanfro
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF6B7280), Color(0xFF374151), Color(0xFF1F2937)),
                center = center,
                radius = r
            ),
            radius = r,
            center = center
        )
        // Borda de chanfro
        drawCircle(
            color = Color(0xFF9CA3AF).copy(alpha = 0.5f),
            radius = r,
            center = center,
            style = Stroke(width = 0.08f * w)
        )
        // Fenda interna sextavada (Allen)
        drawCircle(
            color = Color(0xFF111827),
            radius = r * 0.50f,
            center = center
        )
    }
}

@Composable
fun AnalogFootSwitch(
    isActive: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val center = Offset(w * 0.5f, h * 0.5f)
        val rOuter = w * 0.44f

        // Anel cromado com porca sextavada externa
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFE5E7EB), Color(0xFF9CA3AF), Color(0xFF4B5563)),
                center = center,
                radius = rOuter
            ),
            radius = rOuter,
            center = center
        )
        drawCircle(
            color = Color(0xFFD1D5DB),
            radius = rOuter,
            center = center,
            style = Stroke(width = 1.2.dp.toPx())
        )

        // Botão central prensado (êmbolo metálico)
        val rInner = rOuter * 0.65f
        val plungerColors = if (isActive) {
            listOf(Color(0xFFF3F4F6), Color(0xFF9CA3AF), Color(0xFF374151))
        } else {
            listOf(Color(0xFF9CA3AF), Color(0xFF4B5563), Color(0xFF1F2937))
        }
        drawCircle(
            brush = Brush.radialGradient(
                colors = plungerColors,
                center = center,
                radius = rInner
            ),
            radius = rInner,
            center = center
        )
    }
}

@Composable
fun VintageJewelLed(
    isOn: Boolean,
    ledColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val center = Offset(w * 0.5f, h * 0.5f)
        val r = w * 0.42f

        // Aro metálico do soquete do LED
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF9CA3AF), Color(0xFF374151), Color(0xFF111827)),
                center = center,
                radius = r * 1.35f
            ),
            radius = r * 1.25f,
            center = center
        )

        // Lente do LED (Brilho e dispersão)
        if (isOn) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White, ledColor, ledColor.copy(alpha = 0.75f)),
                    center = center,
                    radius = r
                ),
                radius = r,
                center = center
            )
            // Halo / Glow suave
            drawCircle(
                color = ledColor.copy(alpha = 0.35f),
                radius = r * 1.6f,
                center = center
            )
        } else {
            drawCircle(
                color = ledColor.copy(alpha = 0.20f),
                radius = r,
                center = center
            )
        }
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

// ================================================================================
// 4. ANATOMIA ESKEUMÓRFICA REAL DE HARDWARE ANALÓGICO (RackModuleCard)
// ================================================================================
@Composable
fun RackModuleCard(
    index: Int,
    slot: SlotState,
    category: CenasCategory,
    isSelected: Boolean,
    isFirst: Boolean,
    isLast: Boolean,
    onSelect: () -> Unit,
    onToggleBypass: () -> Unit,
    onMovePrev: () -> Unit,
    onMoveNext: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    isCompact: Boolean = false
) {
    val isBypassed = slot.bypassState != SlotBypassState.ACTIVE
    val borderColor = if (isSelected) category.accentColor else Color(0xFF4B5563)
    val borderWidth = if (isSelected) 2.dp else 1.2.dp

    val profileBadge = when {
        slot.dspKind != null -> "DSP"
        category == CenasCategory.CAB_IR -> "IR"
        slot.namModelWeightBadge?.contains("SLIM", ignoreCase = true) == true -> "SLIM"
        slot.namModelWeightBadge?.contains("LITE", ignoreCase = true) == true -> "LITE"
        else -> "NAM"
    }

    val modelTitle = slot.namModelName ?: slot.title
    val chassisBgColor = if (isBypassed) Color(0xFF1E222A) else category.chassisBg
    val chassisGradEnd = if (isBypassed) Color(0xFF121418) else category.chassisGradientEnd

    // Carcaça inteiriça de metal/stompbox
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = chassisBgColor,
        border = BorderStroke(borderWidth, borderColor),
        shadowElevation = if (isSelected) 8.dp else 3.dp,
        modifier = modifier
            .fillMaxWidth()
            .clickable { onSelect() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            chassisBgColor,
                            chassisGradEnd
                        )
                    )
                )
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // TOPO DO PEDAL: 4 Parafusos de fixação nos cantos + LED Jewel Real + Badge Técnico
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HexBoltScrew(modifier = Modifier.size(12.dp))
                    VintageJewelLed(
                        isOn = !isBypassed,
                        ledColor = category.accentColor,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "#${index + 1} ${category.label}",
                        color = if (!isBypassed) category.accentColor else CenasTextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 1.sp
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    // Badge de Tecnologia metálico
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFF111827).copy(alpha = 0.8f))
                            .border(1.dp, if (!isBypassed) category.accentColor.copy(alpha = 0.5f) else Color(0xFF374151), RoundedCornerShape(4.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = profileBadge,
                            color = if (!isBypassed) category.accentColor else CenasTextMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    // Botão ✕ de remoção
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF111827))
                            .border(1.dp, Color(0xFF374151), CircleShape)
                            .clickable { onRemove() },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = "✕", color = CenasTextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    HexBoltScrew(modifier = Modifier.size(12.dp))
                }
            }

            // CORPO CENTRAL DO PEDAL: Serigrafia Industrial Vintage em Alto Relevo
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = if (!isBypassed) category.fillColor.copy(alpha = 0.25f) else Color(0xFF181B20),
                border = BorderStroke(1.dp, if (!isBypassed) category.accentColor.copy(alpha = 0.40f) else Color(0xFF2E3440)),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = modelTitle.uppercase(),
                            color = if (!isBypassed) Color.White else CenasTextSecondary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            letterSpacing = 0.8.sp
                        )
                        Text(
                            text = if (isBypassed) "TRUE BYPASS • DESLIGADO" else "PROCESSING • ATIVO",
                            color = if (!isBypassed) category.accentColor else CenasTextMuted,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    // Ícone da Categoria em Metal Escovado
                    CategoryVectorIcon(
                        category = category,
                        tint = if (!isBypassed) category.accentColor else CenasTextMuted,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            // BASE DO PEDAL: Footswitch Cromado Real de Pisada + Controles de Reordenação
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Seta Mover para Esquerda/Cima
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF1F242D))
                        .border(1.dp, Color(0xFF374151), RoundedCornerShape(6.dp))
                        .clickable(enabled = !isFirst) { onMovePrev() },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "◀",
                        color = if (!isFirst) category.accentColor else Color(0xFF4B5563),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                // FOOTSWITCH MECÂNICO CENTRAL (Bypass Real)
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFF181B22),
                    border = BorderStroke(1.5.dp, if (!isBypassed) category.accentColor else Color(0xFF4B5563)),
                    modifier = Modifier
                        .height(38.dp)
                        .weight(1f)
                        .padding(horizontal = 10.dp)
                        .clickable { onToggleBypass() }
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        AnalogFootSwitch(
                            isActive = !isBypassed,
                            accentColor = category.accentColor,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isBypassed) "BYPASS" else "ATIVO",
                            color = if (!isBypassed) Color.White else CenasTextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 1.2.sp
                        )
                    }
                }

                // Seta Mover para Direita/Baixo
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF1F242D))
                        .border(1.dp, Color(0xFF374151), RoundedCornerShape(6.dp))
                        .clickable(enabled = !isLast) { onMoveNext() },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "▶",
                        color = if (!isLast) category.accentColor else Color(0xFF4B5563),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

// ================================================================================
// 4B. RACK MODULE CARD DEDICADO PARA MODO LANDSCAPE (HORIZONTAL)
// ================================================================================
@Composable
fun RackModuleCardLandscape(
    index: Int,
    slot: SlotState,
    category: CenasCategory,
    isSelected: Boolean,
    isFirst: Boolean,
    isLast: Boolean,
    onSelect: () -> Unit,
    onToggleBypass: () -> Unit,
    onMovePrev: () -> Unit,
    onMoveNext: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isBypassed = slot.bypassState != SlotBypassState.ACTIVE
    val borderColor = if (isSelected) category.accentColor else category.accentColor.copy(alpha = 0.70f)
    val borderWidth = if (isSelected) 2.dp else 1.2.dp

    val profileBadge = when {
        slot.dspKind != null -> "FX"
        category == CenasCategory.CAB_IR -> "IR"
        slot.namModelWeightBadge?.contains("SLIM", ignoreCase = true) == true -> "SLIM"
        slot.namModelWeightBadge?.contains("LITE", ignoreCase = true) == true -> "LITE"
        slot.namModelWeightBadge?.contains("FULL", ignoreCase = true) == true -> "FULL"
        else -> "FULL"
    }

    val techLabel = when {
        slot.dspKind != null -> "DSP•FX"
        category == CenasCategory.CAB_IR -> "IR•WAV"
        slot.namModelWeightBadge?.contains("A1", ignoreCase = true) == true -> "A1"
        slot.namModelWeightBadge?.contains("A2", ignoreCase = true) == true -> "A2"
        profileBadge == "SLIM" -> "NAM"
        else -> "A2"
    }

    val chassisGradient = Brush.verticalGradient(
        colors = listOf(category.chassisBg, category.chassisGradientEnd)
    )

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(chassisGradient)
            .border(borderWidth, borderColor, RoundedCornerShape(6.dp))
    ) {
        // FAIXA 1 — Cabeçalho Técnico (height = 26.dp, ✕ perfeitamente alinhado à direita)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
                .background(category.chassisBg.copy(alpha = 0.85f))
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                HexBoltScrew(modifier = Modifier.size(9.dp))
                CategoryVectorIcon(
                    category = category,
                    tint = category.accentColor,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = "#${index + 1} ${category.label}",
                    color = CenasTextPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1,
                    softWrap = false
                )
                VintageJewelLed(
                    isOn = !isBypassed,
                    ledColor = category.accentColor,
                    modifier = Modifier.size(9.dp)
                )
                Text(
                    text = techLabel,
                    color = Color(0xFFD1D5DB),
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1,
                    softWrap = false
                )
            }

            // Botão Remover (✕) ancorado na extremidade direita
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(CenasContainerBg)
                    .border(1.dp, category.accentColor, RoundedCornerShape(4.dp))
                    .clickable { onRemove() },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "✕",
                    color = CenasTextPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        // Divisor Faixa 1 / Faixa 2
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(borderColor)
        )

        // FAIXA 2 — Modelo + ATIVO/BYPASS + Badge (height = 32.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp)
                .padding(2.5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            val modelName = slot.namModelName ?: slot.title
            val blocoABg = if (isBypassed) CenasElevatedBg else category.fillColor
            val blocoATextColor = if (isBypassed) CenasTextSecondary else category.textColor
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .alpha(if (isBypassed) 0.28f else 1f)
                    .clip(RoundedCornerShape(4.dp))
                    .background(blocoABg)
                    .clickable { onSelect() }
                    .padding(horizontal = 6.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = modelName,
                    color = blocoATextColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }

            val blocoBBg = if (isBypassed) CenasContainerBg else category.fillColor
            val blocoBTextColor = if (isBypassed) CenasTextSecondary else category.textColor
            val blocoBBorder = if (isBypassed) {
                BorderStroke(1.dp, Color(0xFF4B5563))
            } else {
                BorderStroke(
                    1.2.dp,
                    if (category == CenasCategory.AMP || category == CenasCategory.HEAD) Color(0xFF111317) else Color(0xFFFFFFFF)
                )
            }
            Box(
                modifier = Modifier
                    .width(62.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(4.dp))
                    .background(blocoBBg)
                    .border(blocoBBorder.width, blocoBBorder.brush, RoundedCornerShape(4.dp))
                    .clickable { onToggleBypass() }
                    .padding(horizontal = 3.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    AnalogFootSwitch(
                        isActive = !isBypassed,
                        accentColor = category.accentColor,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = if (isBypassed) "BYP" else "ON",
                        color = blocoBTextColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Box(
                modifier = Modifier
                    .width(44.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(4.dp))
                    .background(CenasRootBg)
                    .border(1.dp, category.accentColor, RoundedCornerShape(4.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = profileBadge,
                    color = CenasTextPrimary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        // Divisor Faixa 2 / Faixa 3
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(borderColor)
        )

        // FAIXA 3 — Barra Ergonômica de Reordenação (height = 28.dp, espaço real e setas livres)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
                .background(category.chassisGradientEnd.copy(alpha = 0.85f))
                .padding(horizontal = 4.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val leftActive = !isFirst
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (leftActive) category.fillColor else category.fillColor.copy(alpha = 0.28f))
                    .border(1.dp, if (leftActive) category.accentColor else category.accentColor.copy(alpha = 0.35f), RoundedCornerShape(4.dp))
                    .clickable(enabled = leftActive) { onMovePrev() },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "◀",
                    color = if (leftActive) Color.White else Color.White.copy(alpha = 0.40f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false
                )
            }

            Spacer(modifier = Modifier.width(4.dp))
            Box(
                modifier = Modifier
                    .width(1.5.dp)
                    .height(16.dp)
                    .background(category.accentColor.copy(alpha = 0.5f))
            )
            Spacer(modifier = Modifier.width(4.dp))

            val rightActive = !isLast
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (rightActive) category.fillColor else category.fillColor.copy(alpha = 0.28f))
                    .border(1.dp, if (rightActive) category.accentColor else category.accentColor.copy(alpha = 0.35f), RoundedCornerShape(4.dp))
                    .clickable(enabled = rightActive) { onMoveNext() },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "▶",
                    color = if (rightActive) Color.White else Color.White.copy(alpha = 0.40f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

// ================================================================================
// 5. BOTÃO ÚNICO TRACEJADO '+' (AddModuleDashedSlot)
// ================================================================================
@Composable
fun AddModuleDashedSlot(
    activeCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isCompact: Boolean = false
) {
    Box(
        modifier = modifier
            .height(if (isCompact) 50.dp else 68.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFF0F1217))
            .dashedBorder(
                strokeWidth = 1.5.dp,
                color = CenasDashedBorder,
                cornerRadius = 8.dp,
                dashLength = 8.dp,
                gapLength = 6.dp
            )
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "+",
                color = CenasTextSecondary,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false
            )
            Text(
                text = "ADICIONAR • $activeCount/8",
                color = CenasTextMuted,
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

// ================================================================================
// TELA COMPLETA DA ABA CENAS (CenasScreen)
// ================================================================================
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CenasScreen(
    uiState: RigUiState,
    onRenameScene: (String) -> Unit,
    onCreateNewScene: () -> Unit,
    onCreateNewSceneNamed: (String) -> Unit = { onRenameScene(it) },
    onSaveScene: () -> Unit,
    onLoadScene: (RigScene) -> Unit,
    onDeleteScene: (String) -> Unit,
    onDeleteCurrentScene: () -> Unit = { onDeleteScene(uiState.activeScene.id) },
    onSwitchSubScene: (String) -> Unit = {},
    onOpenSlotOverlay: (Int) -> Unit = {},
    onCloseSlotOverlay: () -> Unit = {},
    onToggleSlotBypass: (Int) -> Unit,
    onClearSlot: (Int) -> Unit,
    onRemoveChainModule: (Int) -> Unit = { onClearSlot(it) },
    onMoveChainModule: (Int, Int) -> Unit = { _, _ -> },
    onUpdateSlotKnob: (Int, KnobIndex, Float) -> Unit,
    onToggleSlotEq: (Int) -> Unit = {},
    onUpdateSlotGate: (Int, Boolean, Float) -> Unit,
    onAssignNamToSlot: (NamAssetItem, Int) -> Unit,
    onAssignDspToSlot: (DspEffectKind, Int) -> Unit,
    onHotSwapSlotVariant: (Int, NamAssetItem) -> Unit,
    onSetSlotSlimmableSize: (Int, Float) -> Unit = { _, _ -> },
    onImportNamForSlot: (Uri, Int) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onSwapRoutingPositions: (Int, Int) -> Unit = { _, _ -> },
    onToggleDspChainNode: (DspEffectKind) -> Unit = {},
    onToggleDspNodeBypass: (DspEffectKind) -> Unit = {},
    onMoveChainNode: (Int, Int) -> Unit = { _, _ -> },
    onUpdateChorusParams: ((ChorusParams) -> ChorusParams) -> Unit = {},
    onUpdateDelayParams: ((DelayParams) -> DelayParams) -> Unit = {},
    onUpdateReverbParams: ((ReverbParams) -> ReverbParams) -> Unit = {}
) {
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    // Módulos contíguos ativos na subcena atual
    val activeSlots = remember(uiState.activeScene.slots) {
        uiState.activeScene.slots.filter { it.moduleType != SlotModuleType.NONE }
    }

    var selectedModuleIndex by remember { mutableIntStateOf(0) }
    val safeSelectedSlot = if (activeSlots.isNotEmpty()) {
        val clamped = selectedModuleIndex.coerceIn(0, activeSlots.lastIndex)
        activeSlots[clamped]
    } else null

    // Variantes irmãs do modelo selecionado
    val siblingVariants = remember(uiState.acervoItems, safeSelectedSlot?.namFilePath, safeSelectedSlot?.namGroupId) {
        if (safeSelectedSlot != null && !safeSelectedSlot.namFilePath.isNullOrBlank()) {
            NamGrouping.resolveSiblingVariants(uiState.acervoItems, safeSelectedSlot.namFilePath, safeSelectedSlot.namGroupId)
        } else {
            emptyList()
        }
    }
    val currentVarIdx = remember(siblingVariants, safeSelectedSlot?.namFilePath) {
        if (siblingVariants.isNotEmpty() && safeSelectedSlot?.namFilePath != null) {
            siblingVariants.indexOfFirst { it.filePath == safeSelectedSlot.namFilePath }.coerceAtLeast(0)
        } else 0
    }
    val currentVarItem = remember(siblingVariants, safeSelectedSlot?.namFilePath) {
        siblingVariants.firstOrNull { it.filePath == safeSelectedSlot?.namFilePath }
    }

    // Estados de modais e sheets
    var showSceneMenu by remember { mutableStateOf(false) }
    var showNewSceneDialog by remember { mutableStateOf(false) }
    var newSceneNameInput by remember { mutableStateOf("") }
    var showRenameDialog by remember { mutableStateOf(false) }
    var renameSceneInput by remember { mutableStateOf("") }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var showVariantPicker by remember { mutableStateOf(false) }

    // BottomSheet AddModuleSheet (Passo 1 e Passo 2)
    var showAddSheet by remember { mutableStateOf(false) }
    var addSheetStep by remember { mutableIntStateOf(1) }
    var selectedCategoryForAdd by remember { mutableStateOf<CenasCategory?>(null) }
    var categoryFilterQuery by remember { mutableStateOf("") }

    val safLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let {
            val targetIdx = activeSlots.size
            if (targetIdx < 8) {
                onImportNamForSlot(it, targetIdx)
                selectedModuleIndex = targetIdx
            }
            showAddSheet = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CenasRootBg)
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // ================================================================================
            // 2. CABEÇALHO FIXO DE CENA + SWITCHES INSTANTÂNEOS A | B | C (height = 46.dp)
            // ================================================================================
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .background(CenasRootBg)
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // 1. Seletor / Menu da Cena
                Box(
                    modifier = if (isLandscape) Modifier.width(200.dp) else Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(36.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(CenasContainerBg)
                            .border(1.dp, CenasHeaderBorder, RoundedCornerShape(6.dp))
                            .clickable { showSceneMenu = true }
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = uiState.activeScene.name,
                            color = CenasTextPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "▾",
                            color = CenasTextSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    DropdownMenu(
                        expanded = showSceneMenu,
                        onDismissRequest = { showSceneMenu = false },
                        modifier = Modifier
                            .background(CenasContainerBg)
                            .border(1.dp, CenasBorder)
                    ) {
                        uiState.savedScenes.forEach { scene ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = scene.name,
                                        color = if (scene.id == uiState.activeScene.id) CenasSubSceneActiveText else CenasTextPrimary,
                                        fontWeight = if (scene.id == uiState.activeScene.id) FontWeight.Bold else FontWeight.Normal,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                },
                                onClick = {
                                    onLoadScene(scene)
                                    showSceneMenu = false
                                }
                            )
                        }

                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "+ Nova Cena",
                                    color = CenasSubSceneActiveText,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            },
                            onClick = {
                                showSceneMenu = false
                                newSceneNameInput = "Cena ${uiState.savedScenes.size + 1}"
                                showNewSceneDialog = true
                            }
                        )

                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Renomear Cena Atual",
                                    color = CenasTextPrimary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            },
                            onClick = {
                                showSceneMenu = false
                                renameSceneInput = uiState.activeScene.name
                                showRenameDialog = true
                            }
                        )

                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = "Excluir Cena",
                                    color = if (uiState.savedScenes.size > 1) Color(0xFFEF4444) else CenasTextMuted,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            },
                            enabled = uiState.savedScenes.size > 1,
                            onClick = {
                                showSceneMenu = false
                                showDeleteConfirmDialog = true
                            }
                        )
                    }
                }

                // Em landscape, exibe label "Cena:" ao lado do dropdown
                if (isLandscape) {
                    Text(
                        text = "Cena:",
                        color = CenasTextSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(start = 4.dp, end = 2.dp)
                    )
                }

                // 2. Switches Rápidos de Subcena A | B | C
                val currentSub = uiState.activeScene.activeSubScene.ifBlank { "A" }
                listOf("A", "B", "C").forEach { subId ->
                    val isSelected = currentSub == subId
                    val subBg = if (isSelected) CenasSubSceneActiveBg else CenasContainerBg
                    val subBorder = if (isSelected) {
                        BorderStroke(1.5.dp, CenasSubSceneActiveBorder)
                    } else {
                        BorderStroke(1.dp, CenasHeaderBorder)
                    }
                    val subText = if (isSelected) CenasSubSceneActiveText else CenasTextSecondary

                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(subBg)
                            .border(subBorder.width, subBorder.brush, RoundedCornerShape(6.dp))
                            .clickable { onSwitchSubScene(subId) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = subId,
                            color = subText,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                // Em landscape, empurra o botão Salvar para o extremo direito
                if (isLandscape) {
                    Spacer(modifier = Modifier.weight(1f))
                }

                // 3. Botão Salvar (height = 36.dp, padding horizontal 12.dp)
                val isDirty = uiState.activeScene.isDirty
                val saveBorderColor = if (isDirty) CenasSubSceneActiveBorder else CenasHeaderBorder
                Box(
                    modifier = Modifier
                        .height(36.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(CenasElevatedBg)
                        .border(1.dp, saveBorderColor, RoundedCornerShape(6.dp))
                        .clickable { onSaveScene() }
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (isDirty) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(CenasSubSceneActiveBorder)
                            )
                        }
                        Text(
                            text = "Salvar",
                            color = CenasTextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            // ================================================================================
            // LAYOUT PRINCIPAL: RETRATO = Column(cadeia + inspector) | LANDSCAPE = Row(cadeia | inspector)
            // ================================================================================
            if (isLandscape) {
                // ── MODO HORIZONTAL (2 PAINÉIS LADO A LADO) ──────────────────────────────────
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    // PAINEL ESQUERDO: Grade de 2 colunas da cadeia
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(start = 10.dp, end = 6.dp, top = 4.dp, bottom = 4.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val totalSlots = activeSlots.size
                        val showPlus = totalSlots < 8
                        val totalVisualItems = if (showPlus) totalSlots + 1 else totalSlots

                        for (rowIndex in 0 until totalVisualItems step 2) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                // Coluna 1
                                val item1Index = rowIndex
                                if (item1Index < totalSlots) {
                                    val slot = activeSlots[item1Index]
                                    val cat = CenasCategory.fromSlot(slot, uiState.acervoItems)
                                    RackModuleCardLandscape(
                                        index = item1Index,
                                        slot = slot,
                                        category = cat,
                                        isSelected = safeSelectedSlot?.slotIndex == slot.slotIndex,
                                        isFirst = item1Index == 0,
                                        isLast = item1Index == activeSlots.lastIndex,
                                        onSelect = { selectedModuleIndex = item1Index },
                                        onToggleBypass = { onToggleSlotBypass(slot.slotIndex) },
                                        onMovePrev = {
                                            if (item1Index > 0) {
                                                onMoveChainModule(item1Index, item1Index - 1)
                                                selectedModuleIndex = item1Index - 1
                                            }
                                        },
                                        onMoveNext = {
                                            if (item1Index < activeSlots.lastIndex) {
                                                onMoveChainModule(item1Index, item1Index + 1)
                                                selectedModuleIndex = item1Index + 1
                                            }
                                        },
                                        onRemove = {
                                            onRemoveChainModule(item1Index)
                                            selectedModuleIndex = (item1Index - 1).coerceAtLeast(0)
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                } else if (item1Index == totalSlots && showPlus) {
                                    AddModuleDashedSlot(
                                        activeCount = totalSlots,
                                        onClick = {
                                            addSheetStep = 1
                                            selectedCategoryForAdd = null
                                            categoryFilterQuery = ""
                                            showAddSheet = true
                                        },
                                        modifier = Modifier.weight(1f),
                                        isCompact = true
                                    )
                                }

                                // Coluna 2
                                val item2Index = rowIndex + 1
                                if (item2Index < totalSlots) {
                                    val slot = activeSlots[item2Index]
                                    val cat = CenasCategory.fromSlot(slot, uiState.acervoItems)
                                    RackModuleCardLandscape(
                                        index = item2Index,
                                        slot = slot,
                                        category = cat,
                                        isSelected = safeSelectedSlot?.slotIndex == slot.slotIndex,
                                        isFirst = false,
                                        isLast = item2Index == activeSlots.lastIndex,
                                        onSelect = { selectedModuleIndex = item2Index },
                                        onToggleBypass = { onToggleSlotBypass(slot.slotIndex) },
                                        onMovePrev = {
                                            onMoveChainModule(item2Index, item2Index - 1)
                                            selectedModuleIndex = item2Index - 1
                                        },
                                        onMoveNext = {
                                            if (item2Index < activeSlots.lastIndex) {
                                                onMoveChainModule(item2Index, item2Index + 1)
                                                selectedModuleIndex = item2Index + 1
                                            }
                                        },
                                        onRemove = {
                                            onRemoveChainModule(item2Index)
                                            selectedModuleIndex = (item2Index - 1).coerceAtLeast(0)
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                } else if (item2Index == totalSlots && showPlus) {
                                    AddModuleDashedSlot(
                                        activeCount = totalSlots,
                                        onClick = {
                                            addSheetStep = 1
                                            selectedCategoryForAdd = null
                                            categoryFilterQuery = ""
                                            showAddSheet = true
                                        },
                                        modifier = Modifier.weight(1f),
                                        isCompact = true
                                    )
                                } else {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    // Divisor vertical
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(CenasBorder)
                    )

                    // PAINEL DIREITO: Inspector fixo lateral (width = 250.dp)
                    Column(
                        modifier = Modifier
                            .width(250.dp)
                            .fillMaxHeight()
                            .background(CenasContainerBg)
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (safeSelectedSlot != null) {
                            val selectedCat = CenasCategory.fromSlot(safeSelectedSlot, uiState.acervoItems)
                            val isBypassed = safeSelectedSlot.bypassState != SlotBypassState.ACTIVE

                            // Linha 1 — Título do Módulo Selecionado + Badge Status
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(24.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    CategoryVectorIcon(
                                        category = selectedCat,
                                        tint = selectedCat.accentColor,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "#${selectedModuleIndex + 1} ${selectedCat.label}",
                                        color = selectedCat.accentColor,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    val eqOn = safeSelectedSlot.eqEnabled
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(if (eqOn) selectedCat.accentColor.copy(alpha = 0.20f) else CenasContainerBg)
                                            .border(1.dp, if (eqOn) selectedCat.accentColor else Color(0xFF4B5563), RoundedCornerShape(3.dp))
                                            .clickable { onToggleSlotEq(safeSelectedSlot.slotIndex) }
                                            .padding(horizontal = 5.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = if (eqOn) "EQ ON" else "EQ OFF",
                                            color = if (eqOn) selectedCat.accentColor else CenasTextMuted,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = FontFamily.Monospace,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(if (isBypassed) CenasContainerBg else selectedCat.fillColor)
                                            .border(1.dp, if (isBypassed) Color(0xFF4B5563) else selectedCat.accentColor, RoundedCornerShape(3.dp))
                                            .clickable { onToggleSlotBypass(safeSelectedSlot.slotIndex) }
                                            .padding(horizontal = 6.dp, vertical = 2.dp)
                                    ) {
                                        Text(
                                            text = if (isBypassed) "BYPASS" else "ATIVO",
                                            color = if (isBypassed) CenasTextSecondary else Color.White,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = FontFamily.Monospace,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }

                            // Linha 2 — Seletor de Variação (< Nome [x/y] >)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(28.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .width(28.dp)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(CenasElevatedBg)
                                        .border(1.dp, CenasBorder, RoundedCornerShape(4.dp))
                                        .clickable(enabled = siblingVariants.size > 1) {
                                            val prevIdx = (currentVarIdx - 1 + siblingVariants.size) % siblingVariants.size
                                            onHotSwapSlotVariant(safeSelectedSlot.slotIndex, siblingVariants[prevIdx])
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "<",
                                        color = if (siblingVariants.size > 1) CenasTextPrimary else CenasTextMuted,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }

                                val varLabel = run {
                                    val grp = safeSelectedSlot.namGroupTitle ?: safeSelectedSlot.namModelName ?: safeSelectedSlot.title
                                    val countSuffix = if (siblingVariants.size > 1) " (${currentVarIdx + 1}/${siblingVariants.size})" else ""
                                    "$grp$countSuffix"
                                }
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(CenasElevatedBg)
                                        .border(1.dp, CenasBorder, RoundedCornerShape(4.dp))
                                        .padding(horizontal = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = varLabel,
                                        color = CenasTextPrimary,
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .width(28.dp)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(CenasElevatedBg)
                                        .border(1.dp, CenasBorder, RoundedCornerShape(4.dp))
                                        .clickable(enabled = siblingVariants.size > 1) {
                                            val nextIdx = (currentVarIdx + 1) % siblingVariants.size
                                            onHotSwapSlotVariant(safeSelectedSlot.slotIndex, siblingVariants[nextIdx])
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = ">",
                                        color = if (siblingVariants.size > 1) CenasTextPrimary else CenasTextMuted,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            // Linha 3 — Botões Rápidos: Fav, Lista, GATE
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(26.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                val isFav = currentVarItem?.isFavorite == true
                                Box(
                                    modifier = Modifier
                                        .width(28.dp)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(CenasElevatedBg)
                                        .border(1.dp, CenasBorder, RoundedCornerShape(4.dp))
                                        .clickable(enabled = currentVarItem != null) {
                                            currentVarItem?.let { onToggleFavorite(it.id) }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (isFav) "★" else "☆",
                                        color = if (isFav) Color(0xFFF59E0B) else CenasTextSecondary,
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(CenasElevatedBg)
                                        .border(1.dp, CenasBorder, RoundedCornerShape(4.dp))
                                        .clickable(enabled = siblingVariants.isNotEmpty()) {
                                            showVariantPicker = true
                                        }
                                        .padding(horizontal = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "Lista",
                                        color = if (siblingVariants.isNotEmpty()) CenasTextPrimary else CenasTextMuted,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }

                                val gateOn = safeSelectedSlot.gateThresholdDb > -80f
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(if (gateOn) CenasSubSceneActiveBg else CenasElevatedBg)
                                        .border(1.dp, if (gateOn) CenasSubSceneActiveBorder else CenasBorder, RoundedCornerShape(4.dp))
                                        .clickable {
                                            onUpdateSlotGate(safeSelectedSlot.slotIndex, !gateOn, if (!gateOn) -40f else -96f)
                                        }
                                        .padding(horizontal = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "GATE",
                                        color = if (gateOn) CenasSubSceneActiveText else CenasTextSecondary,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            // Linha 4 — Rack de 5 Knobs (2 linhas para maior ergonomia no painel lateral)
                            // Linha 4A: PRE, BASS, MID (3 knobs)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val knobSizeLand = 28.dp
                                val dynamicAccent = selectedCat.accentColor
                                val eqActive = safeSelectedSlot.eqEnabled

                                AmpKnob(
                                    label = "PRE",
                                    valueText = formatDb(safeSelectedSlot.preGainDb),
                                    value = safeSelectedSlot.preGainDb,
                                    valueRange = -24.0f..24.0f,
                                    onValueChange = { onUpdateSlotKnob(safeSelectedSlot.slotIndex, KnobIndex.PRE_GAIN, it) },
                                    knobSize = knobSizeLand,
                                    accentColor = dynamicAccent
                                )
                                AmpKnob(
                                    label = "BASS",
                                    valueText = if (eqActive) formatDb(safeSelectedSlot.bassDb) else "FLAT",
                                    value = safeSelectedSlot.bassDb,
                                    valueRange = -24.0f..24.0f,
                                    onValueChange = { onUpdateSlotKnob(safeSelectedSlot.slotIndex, KnobIndex.BASS, it) },
                                    knobSize = knobSizeLand,
                                    accentColor = dynamicAccent,
                                    enabled = eqActive
                                )
                                AmpKnob(
                                    label = "MID",
                                    valueText = if (eqActive) formatDb(safeSelectedSlot.midDb) else "FLAT",
                                    value = safeSelectedSlot.midDb,
                                    valueRange = -24.0f..24.0f,
                                    onValueChange = { onUpdateSlotKnob(safeSelectedSlot.slotIndex, KnobIndex.MID, it) },
                                    knobSize = knobSizeLand,
                                    accentColor = dynamicAccent,
                                    enabled = eqActive
                                )
                            }

                            // Linha 4B: TREB, MSTR (2 knobs)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val knobSizeLand = 28.dp
                                val dynamicAccent = selectedCat.accentColor
                                val eqActive = safeSelectedSlot.eqEnabled

                                AmpKnob(
                                    label = "TREB",
                                    valueText = if (eqActive) formatDb(safeSelectedSlot.trebleDb) else "FLAT",
                                    value = safeSelectedSlot.trebleDb,
                                    valueRange = -24.0f..24.0f,
                                    onValueChange = { onUpdateSlotKnob(safeSelectedSlot.slotIndex, KnobIndex.TREBLE, it) },
                                    knobSize = knobSizeLand,
                                    accentColor = dynamicAccent,
                                    enabled = eqActive
                                )
                                AmpKnob(
                                    label = "MSTR",
                                    valueText = formatDb(safeSelectedSlot.masterLevelDb),
                                    value = safeSelectedSlot.masterLevelDb,
                                    valueRange = -24.0f..24.0f,
                                    onValueChange = { onUpdateSlotKnob(safeSelectedSlot.slotIndex, KnobIndex.MASTER_LVL, it) },
                                    knobSize = knobSizeLand,
                                    accentColor = dynamicAccent
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Toque em + para\nadicionar módulos",
                                    color = CenasTextMuted,
                                    fontSize = 11.sp,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                        }
                    }
                }
            } else {
                // ── MODO RETRATO (1 COLUNA + INSPECTOR EMBAIXO) ──────────────────────────────
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        activeSlots.forEachIndexed { idx, slot ->
                            val cat = CenasCategory.fromSlot(slot, uiState.acervoItems)
                            RackModuleCard(
                                index = idx,
                                slot = slot,
                                category = cat,
                                isSelected = safeSelectedSlot?.slotIndex == slot.slotIndex,
                                isFirst = idx == 0,
                                isLast = idx == activeSlots.lastIndex,
                                onSelect = { selectedModuleIndex = idx },
                                onToggleBypass = { onToggleSlotBypass(slot.slotIndex) },
                                onMovePrev = {
                                    if (idx > 0) {
                                        onMoveChainModule(idx, idx - 1)
                                        selectedModuleIndex = idx - 1
                                    }
                                },
                                onMoveNext = {
                                    if (idx < activeSlots.lastIndex) {
                                        onMoveChainModule(idx, idx + 1)
                                        selectedModuleIndex = idx + 1
                                    }
                                },
                                onRemove = {
                                    onRemoveChainModule(idx)
                                    selectedModuleIndex = (idx - 1).coerceAtLeast(0)
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        if (activeSlots.size < 8) {
                            AddModuleDashedSlot(
                                activeCount = activeSlots.size,
                                onClick = {
                                    addSheetStep = 1
                                    selectedCategoryForAdd = null
                                    categoryFilterQuery = ""
                                    showAddSheet = true
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                // Inspetor no rodapé para modo retrato
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CenasContainerBg)
                        .border(1.dp, CenasBorder, RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (safeSelectedSlot != null) {
                        // Linha 1 — Seletor de Variação + Lista + Gate (height = 34.dp)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(34.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            // Botão '<' (variação anterior)
                            Box(
                                modifier = Modifier
                                    .width(32.dp)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(CenasElevatedBg)
                                    .border(1.dp, CenasBorder, RoundedCornerShape(4.dp))
                                    .clickable(enabled = siblingVariants.size > 1) {
                                        val prevIdx = (currentVarIdx - 1 + siblingVariants.size) % siblingVariants.size
                                        onHotSwapSlotVariant(safeSelectedSlot.slotIndex, siblingVariants[prevIdx])
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "<",
                                    color = if (siblingVariants.size > 1) CenasTextPrimary else CenasTextMuted,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }

                            // Texto central com contador (ex: Vol1200... (20/21))
                            val varLabel = run {
                                val grp = safeSelectedSlot.namGroupTitle ?: safeSelectedSlot.namModelName ?: safeSelectedSlot.title
                                val countSuffix = if (siblingVariants.size > 1) " (${currentVarIdx + 1}/${siblingVariants.size})" else ""
                                "$grp$countSuffix"
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(CenasElevatedBg)
                                    .border(1.dp, CenasBorder, RoundedCornerShape(4.dp))
                                    .padding(horizontal = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = varLabel,
                                    color = CenasTextPrimary,
                                    fontSize = 12.sp,
                                    fontFamily = FontFamily.Monospace,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            // Botão '★' (favoritar variação)
                            val isFav = currentVarItem?.isFavorite == true
                            Box(
                                modifier = Modifier
                                    .width(32.dp)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(CenasElevatedBg)
                                    .border(1.dp, CenasBorder, RoundedCornerShape(4.dp))
                                    .clickable(enabled = currentVarItem != null) {
                                        currentVarItem?.let { onToggleFavorite(it.id) }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (isFav) "★" else "☆",
                                    color = if (isFav) Color(0xFFF59E0B) else CenasTextSecondary,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }

                            // Botão 'Lista' (abre modal de seleção rápida de todas as variações)
                            Box(
                                modifier = Modifier
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(CenasElevatedBg)
                                    .border(1.dp, CenasBorder, RoundedCornerShape(4.dp))
                                    .clickable(enabled = siblingVariants.isNotEmpty()) {
                                        showVariantPicker = true
                                    }
                                    .padding(horizontal = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Lista",
                                    color = if (siblingVariants.isNotEmpty()) CenasTextPrimary else CenasTextMuted,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }

                            // Pill compacto GATE
                            val gateOn = safeSelectedSlot.gateThresholdDb > -80f
                            val gateBg = if (gateOn) CenasSubSceneActiveBg else CenasElevatedBg
                            val gateBorder = if (gateOn) CenasSubSceneActiveBorder else CenasBorder
                            val gateTextColor = if (gateOn) CenasSubSceneActiveText else CenasTextSecondary

                            Box(
                                modifier = Modifier
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(gateBg)
                                    .border(1.dp, gateBorder, RoundedCornerShape(4.dp))
                                    .clickable {
                                        onUpdateSlotGate(safeSelectedSlot.slotIndex, !gateOn, if (!gateOn) -40f else -96f)
                                    }
                                    .padding(horizontal = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "GATE",
                                    color = gateTextColor,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }

                            // Pill EQ ON/OFF (Bypass do Tone Stack no modo vertical)
                            val eqOn = safeSelectedSlot.eqEnabled
                            val eqBg = if (eqOn) CenasSubSceneActiveBg else CenasElevatedBg
                            val eqBorder = if (eqOn) CenasSubSceneActiveBorder else CenasBorder
                            val eqTextColor = if (eqOn) CenasSubSceneActiveText else CenasTextSecondary

                            Box(
                                modifier = Modifier
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(eqBg)
                                    .border(1.dp, eqBorder, RoundedCornerShape(4.dp))
                                    .clickable {
                                        onToggleSlotEq(safeSelectedSlot.slotIndex)
                                    }
                                    .padding(horizontal = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (eqOn) "EQ ON" else "EQ OFF",
                                    color = eqTextColor,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }

                            // Botão '>' (próxima variação)
                            Box(
                                modifier = Modifier
                                    .width(32.dp)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(CenasElevatedBg)
                                    .border(1.dp, CenasBorder, RoundedCornerShape(4.dp))
                                    .clickable(enabled = siblingVariants.size > 1) {
                                        val nextIdx = (currentVarIdx + 1) % siblingVariants.size
                                        onHotSwapSlotVariant(safeSelectedSlot.slotIndex, siblingVariants[nextIdx])
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = ">",
                                    color = if (siblingVariants.size > 1) CenasTextPrimary else CenasTextMuted,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        // Linha 2 — Rack de 5 Knobs Rotativos (AmpKnob) com knobSize compacto para ergonomia vertical
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val knobSize = 30.dp
                            val selectedCat = CenasCategory.fromSlot(safeSelectedSlot, uiState.acervoItems)
                            val dynamicAccent = selectedCat.accentColor
                            val eqActive = safeSelectedSlot.eqEnabled

                            AmpKnob(
                                label = "PRE",
                                valueText = formatDb(safeSelectedSlot.preGainDb),
                                value = safeSelectedSlot.preGainDb,
                                valueRange = -24.0f..24.0f,
                                onValueChange = { onUpdateSlotKnob(safeSelectedSlot.slotIndex, KnobIndex.PRE_GAIN, it) },
                                knobSize = knobSize,
                                accentColor = dynamicAccent
                            )
                            AmpKnob(
                                label = "BASS",
                                valueText = if (eqActive) formatDb(safeSelectedSlot.bassDb) else "FLAT",
                                value = safeSelectedSlot.bassDb,
                                valueRange = -24.0f..24.0f,
                                onValueChange = { onUpdateSlotKnob(safeSelectedSlot.slotIndex, KnobIndex.BASS, it) },
                                knobSize = knobSize,
                                accentColor = dynamicAccent,
                                enabled = eqActive
                            )
                            AmpKnob(
                                label = "MID",
                                valueText = if (eqActive) formatDb(safeSelectedSlot.midDb) else "FLAT",
                                value = safeSelectedSlot.midDb,
                                valueRange = -24.0f..24.0f,
                                onValueChange = { onUpdateSlotKnob(safeSelectedSlot.slotIndex, KnobIndex.MID, it) },
                                knobSize = knobSize,
                                accentColor = dynamicAccent,
                                enabled = eqActive
                            )
                            AmpKnob(
                                label = "TREB",
                                valueText = if (eqActive) formatDb(safeSelectedSlot.trebleDb) else "FLAT",
                                value = safeSelectedSlot.trebleDb,
                                valueRange = -24.0f..24.0f,
                                onValueChange = { onUpdateSlotKnob(safeSelectedSlot.slotIndex, KnobIndex.TREBLE, it) },
                                knobSize = knobSize,
                                accentColor = dynamicAccent,
                                enabled = eqActive
                            )
                            AmpKnob(
                                label = "MSTR",
                                valueText = formatDb(safeSelectedSlot.masterLevelDb),
                                value = safeSelectedSlot.masterLevelDb,
                                valueRange = -24.0f..24.0f,
                                onValueChange = { onUpdateSlotKnob(safeSelectedSlot.slotIndex, KnobIndex.MASTER_LVL, it) },
                                knobSize = knobSize,
                                accentColor = dynamicAccent
                            )
                        }
                    } else {
                        // Estado Vazio (cadeia vazia 0/8)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(84.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Toque em + acima para montar sua cadeia de sinal",
                                color = CenasTextMuted,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }

    // ================================================================================
    // 5B. AddModuleSheet (BottomSheet Modal em 2 Passos)
    // ================================================================================
    if (showAddSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAddSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = CenasContainerBg,
            shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp),
            dragHandle = null
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
            ) {
                // Linha divisória superior
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(CenasHeaderBorder)
                )

                if (addSheetStep == 1) {
                    // PASSO 1 — Escolha de Categoria
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "SLOT #${activeSlots.size + 1} • ESCOLHER CATEGORIA",
                            color = CenasTextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            softWrap = false
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Botão + Importar
                            Box(
                                modifier = Modifier
                                    .height(30.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(CenasElevatedBg)
                                    .border(1.dp, CenasSubSceneActiveBorder, RoundedCornerShape(4.dp))
                                    .clickable {
                                        safLauncher.launch(arrayOf("*/*"))
                                    }
                                    .padding(horizontal = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "+ Importar",
                                    color = CenasSubSceneActiveText,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }

                            // Botão Fechar (✕)
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .clickable { showAddSheet = false },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "✕",
                                    color = CenasTextSecondary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    // Grade dos 6 Cards de Categoria (2x3 no Retrato / 3x2 na Horizontal)
                    val categories = listOf(
                        CenasCategory.PEDAL,
                        CenasCategory.AMP,
                        CenasCategory.HEAD,
                        CenasCategory.CAB_IR,
                        CenasCategory.RIG,
                        CenasCategory.DSP
                    )

                    val columns = if (isLandscape) 3 else 2
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (rowIndex in categories.indices step columns) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                for (colIndex in 0 until columns) {
                                    val catIndex = rowIndex + colIndex
                                    if (catIndex < categories.size) {
                                        val cat = categories[catIndex]
                                        val countLabel = when (cat) {
                                            CenasCategory.PEDAL -> {
                                                val count = uiState.acervoItems.count { it.category == NamCategory.PEDAIS }
                                                "$count PACKS"
                                            }
                                            CenasCategory.AMP -> {
                                                val count = uiState.acervoItems.count { it.category == NamCategory.AMPS_COMPLETOS }
                                                "$count PACKS"
                                            }
                                            CenasCategory.HEAD -> {
                                                val count = uiState.acervoItems.count { it.category == NamCategory.CABECOTES }
                                                "$count PACKS"
                                            }
                                            CenasCategory.CAB_IR -> {
                                                val count = uiState.acervoItems.count { it.category == NamCategory.GABINETES || it.category == NamCategory.IR }
                                                "$count IRs"
                                            }
                                            CenasCategory.RIG -> {
                                                val count = uiState.acervoItems.count { it.category == NamCategory.AMPS_COMPLETOS }
                                                "$count PACKS"
                                            }
                                            CenasCategory.DSP -> "3 FX"
                                        }

                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(76.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(CenasRootBg)
                                                .border(1.5.dp, cat.accentColor, RoundedCornerShape(8.dp))
                                                .clickable {
                                                    selectedCategoryForAdd = cat
                                                    categoryFilterQuery = ""
                                                    addSheetStep = 2
                                                }
                                                .padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                CategoryVectorIcon(
                                                    category = cat,
                                                    tint = cat.accentColor,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                Text(
                                                    text = countLabel,
                                                    color = cat.accentColor,
                                                    fontSize = 10.sp,
                                                    fontFamily = FontFamily.Monospace,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                            Text(
                                                text = cat.displayNamePt,
                                                color = CenasTextPrimary,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    } else {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // PASSO 2 — Lista de Packs e Modelos da Categoria Selecionada
                    val currentCat = selectedCategoryForAdd ?: CenasCategory.HEAD
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Botão ← Voltar
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(CenasElevatedBg)
                                .border(1.dp, CenasBorder, RoundedCornerShape(4.dp))
                                .clickable { addSheetStep = 1 }
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "← Voltar",
                                color = CenasTextPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }

                        Text(
                            text = currentCat.displayNamePt.uppercase(Locale.ROOT),
                            color = currentCat.accentColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            softWrap = false
                        )

                        // Campo de busca rápida
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(32.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(CenasRootBg)
                                .border(1.dp, CenasBorder, RoundedCornerShape(4.dp))
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (categoryFilterQuery.isEmpty()) {
                                Text(
                                    text = "Filtrar...",
                                    color = CenasTextMuted,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            BasicTextField(
                                value = categoryFilterQuery,
                                onValueChange = { categoryFilterQuery = it },
                                textStyle = TextStyle(
                                    color = CenasTextPrimary,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace
                                ),
                                cursorBrush = SolidColor(CenasSubSceneActiveBorder),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    // Lista Rolável de Itens
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (isLandscape) 200.dp else 280.dp)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (currentCat == CenasCategory.DSP) {
                            // 3 Efeitos DSP Fixos
                            val dspList = listOf(
                                Triple(DspEffectKind.CHORUS, "Chorus Analógico", "Modulação estéreo quente"),
                                Triple(DspEffectKind.DELAY, "Delay Digital", "Eco com filtro analógico"),
                                Triple(DspEffectKind.REVERB, "Reverb Convolucional", "Ambiência de estúdio")
                            ).filter {
                                categoryFilterQuery.isBlank() || it.second.contains(categoryFilterQuery, ignoreCase = true)
                            }

                            items(dspList) { (kind, title, desc) ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(CenasRootBg)
                                        .border(1.dp, CenasBorder, RoundedCornerShape(6.dp))
                                        .drawBehind {
                                            drawRect(
                                                color = currentCat.accentColor,
                                                topLeft = Offset.Zero,
                                                size = Size(3.dp.toPx(), size.height)
                                            )
                                        }
                                        .clickable {
                                            val targetIdx = activeSlots.size
                                            if (targetIdx < 8) {
                                                onAssignDspToSlot(kind, targetIdx)
                                                selectedModuleIndex = targetIdx
                                            }
                                            showAddSheet = false
                                        }
                                        .padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = title,
                                            color = CenasTextPrimary,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = desc,
                                            color = CenasTextSecondary,
                                            fontSize = 10.sp,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "FX",
                                            color = currentCat.accentColor,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            fontFamily = FontFamily.Monospace,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(CenasElevatedBg)
                                                .border(1.dp, currentCat.accentColor, RoundedCornerShape(4.dp))
                                                .padding(horizontal = 8.dp, vertical = 4.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "+ Usar",
                                                color = CenasTextPrimary,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            // Modelos NAM / IR da categoria
                            val rawItems = uiState.acervoItems.filter { item ->
                                when (currentCat) {
                                    CenasCategory.PEDAL -> item.category == NamCategory.PEDAIS
                                    CenasCategory.AMP -> item.category == NamCategory.AMPS_COMPLETOS
                                    CenasCategory.HEAD -> item.category == NamCategory.CABECOTES
                                    CenasCategory.CAB_IR -> item.category == NamCategory.GABINETES || item.category == NamCategory.IR
                                    CenasCategory.RIG -> item.category == NamCategory.AMPS_COMPLETOS
                                    else -> true
                                }
                            }
                            val groups = NamGrouping.buildGroups(rawItems).filter { group ->
                                categoryFilterQuery.isBlank() || group.title.contains(categoryFilterQuery, ignoreCase = true)
                            }

                            if (groups.isEmpty()) {
                                item {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 24.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "Nenhum modelo encontrado nesta categoria.",
                                            color = CenasTextMuted,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            } else {
                                items(groups) { group ->
                                    val firstItem = group.variants.firstOrNull()
                                    val badge = when {
                                        currentCat == CenasCategory.CAB_IR -> "IR"
                                        firstItem?.modelWeightBadge?.contains("SLIM", ignoreCase = true) == true -> "SLIM"
                                        firstItem?.modelWeightBadge?.contains("LITE", ignoreCase = true) == true -> "LITE"
                                        firstItem?.modelWeightBadge?.contains("FULL", ignoreCase = true) == true -> "FULL"
                                        else -> "FULL"
                                    }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(CenasRootBg)
                                            .border(1.dp, CenasBorder, RoundedCornerShape(6.dp))
                                            .drawBehind {
                                                drawRect(
                                                    color = currentCat.accentColor,
                                                    topLeft = Offset.Zero,
                                                    size = Size(3.dp.toPx(), size.height)
                                                )
                                            }
                                            .clickable {
                                                firstItem?.let { itemToAssign ->
                                                    val targetIdx = activeSlots.size
                                                    if (targetIdx < 8) {
                                                        onAssignNamToSlot(itemToAssign, targetIdx)
                                                        selectedModuleIndex = targetIdx
                                                    }
                                                }
                                                showAddSheet = false
                                            }
                                            .padding(horizontal = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                text = group.title,
                                                color = CenasTextPrimary,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${group.variants.size} variações • A2",
                                                color = CenasTextSecondary,
                                                fontSize = 10.sp,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = badge,
                                                color = currentCat.accentColor,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                fontFamily = FontFamily.Monospace,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(CenasElevatedBg)
                                                    .border(1.dp, currentCat.accentColor, RoundedCornerShape(4.dp))
                                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = "+ Usar",
                                                    color = CenasTextPrimary,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // ================================================================================
    // DIÁLOGOS DE GESTÃO DE CENA
    // ================================================================================

    if (showNewSceneDialog) {
        AlertDialog(
            onDismissRequest = { showNewSceneDialog = false },
            containerColor = CenasContainerBg,
            title = {
                Text(text = "Nova Cena", color = CenasTextPrimary, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(text = "Digite o nome da nova cena:", color = CenasTextSecondary, fontSize = 13.sp)
                    BasicTextField(
                        value = newSceneNameInput,
                        onValueChange = { newSceneNameInput = it },
                        textStyle = TextStyle(color = CenasTextPrimary, fontSize = 14.sp),
                        cursorBrush = SolidColor(CenasSubSceneActiveBorder),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                            .background(CenasRootBg)
                            .border(1.dp, CenasBorder, RoundedCornerShape(4.dp))
                            .padding(8.dp)
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onCreateNewSceneNamed(newSceneNameInput)
                        showNewSceneDialog = false
                    }
                ) {
                    Text(text = "Criar", color = CenasSubSceneActiveText, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewSceneDialog = false }) {
                    Text(text = "Cancelar", color = CenasTextSecondary)
                }
            }
        )
    }

    if (showRenameDialog) {
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            containerColor = CenasContainerBg,
            title = {
                Text(text = "Renomear Cena", color = CenasTextPrimary, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    BasicTextField(
                        value = renameSceneInput,
                        onValueChange = { renameSceneInput = it },
                        textStyle = TextStyle(color = CenasTextPrimary, fontSize = 14.sp),
                        cursorBrush = SolidColor(CenasSubSceneActiveBorder),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                            .background(CenasRootBg)
                            .border(1.dp, CenasBorder, RoundedCornerShape(4.dp))
                            .padding(8.dp)
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onRenameScene(renameSceneInput)
                        showRenameDialog = false
                    }
                ) {
                    Text(text = "Salvar", color = CenasSubSceneActiveText, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text(text = "Cancelar", color = CenasTextSecondary)
                }
            }
        )
    }

    if (showDeleteConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = false },
            containerColor = CenasContainerBg,
            title = {
                Text(text = "Excluir Cena", color = Color(0xFFEF4444), fontWeight = FontWeight.Bold)
            },
            text = {
                Text(
                    text = "Deseja excluir a cena '${uiState.activeScene.name}'?",
                    color = CenasTextPrimary,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteCurrentScene()
                        showDeleteConfirmDialog = false
                    }
                ) {
                    Text(text = "Excluir", color = Color(0xFFEF4444), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = false }) {
                    Text(text = "Cancelar", color = CenasTextSecondary)
                }
            }
        )
    }

    // Modal de Variações Rápidas
    if (showVariantPicker && siblingVariants.isNotEmpty() && safeSelectedSlot != null) {
        VariantPickerDialog(
            title = safeSelectedSlot.namGroupTitle ?: safeSelectedSlot.namModelName ?: "Variações",
            variants = siblingVariants,
            selectedFilePath = safeSelectedSlot.namFilePath,
            onSelectVariant = { variant ->
                onHotSwapSlotVariant(safeSelectedSlot.slotIndex, variant)
                showVariantPicker = false
            },
            onToggleFavorite = { onToggleFavorite(it) },
            onDismiss = { showVariantPicker = false }
        )
    }
}

private fun formatDb(v: Float): String =
    if (v >= 0) "+%.1f dB".format(Locale.US, v) else "%.1f dB".format(Locale.US, v)
