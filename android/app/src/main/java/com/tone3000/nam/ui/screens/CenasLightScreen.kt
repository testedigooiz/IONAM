package com.tone3000.nam.ui.screens.light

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
import com.tone3000.nam.model.CompressorParams
import com.tone3000.nam.model.CompressorProfile
import com.tone3000.nam.model.DelayParams
import com.tone3000.nam.model.DspEffectKind
import com.tone3000.nam.model.GearType
import com.tone3000.nam.model.KnobIndex
import com.tone3000.nam.model.NamAssetItem
import com.tone3000.nam.model.NamCategory
import com.tone3000.nam.model.ReverbParams
import com.tone3000.nam.model.RigScene
import com.tone3000.nam.model.RigUiState
import com.tone3000.nam.model.SlotBypassState
import com.tone3000.nam.model.SlotModuleType
import com.tone3000.nam.model.SlotState
import com.tone3000.nam.ui.components.AmpKnobLight as AmpKnob
import com.tone3000.nam.ui.theme.LightMaterials
import com.tone3000.nam.ui.theme.skeuoFaceplate
import com.tone3000.nam.ui.theme.skeuoWell
import com.tone3000.nam.ui.theme.skeuoTweedSlot
import com.tone3000.nam.ui.theme.SkeuoScrew
import com.tone3000.nam.ui.components.CompressorKnobRack
import com.tone3000.nam.ui.components.GearSkinLight
import com.tone3000.nam.ui.components.VariantPickerDialog
import java.util.Locale

// ================================================================================
// 1. SISTEMA DE CORES E SUPERFÍCIES DA GUIA CENAS (Preto Carbono Industrial)
// ================================================================================
// Light branch only: porcelain / paper / ink / graphite / copper.
private val CenasRootBg = Color(0xFFEDF0F7)
private val CenasContainerBg = Color(0xFFECEEF5)
private val CenasElevatedBg = Color(0xFFF7F9FD)
private val CenasBorder = Color(0xFFB9BFCF).copy(alpha = 0.70f)
private val CenasHeaderBorder = Color(0xFFC6CCDA)
private val CenasDashedBorder = Color(0xFF8C8FA8).copy(alpha = 0.75f)
private val CenasTextPrimary = Color(0xFF1C2230)
private val CenasTextSecondary = Color(0xFF5E6678)
private val CenasTextMuted = Color(0xFF5E6678).copy(alpha = 0.75f)
private val CenasSubSceneActiveBg = Color(0xFF2D6CDF).copy(alpha = 0.14f)
private val CenasSubSceneActiveBorder = Color(0xFF2D6CDF)
private val CenasSubSceneActiveText = Color(0xFF2D6CDF)

// ================================================================================
// 3. PALETA DETERMINÍSTICA POR CATEGORIA
// ================================================================================
enum class CenasCategory(
    val label: String,
    val displayNamePt: String,
    val accentColor: Color,
    val fillColor: Color,
    val textColor: Color
) {
    PEDAL("PEDAL", "Pedais", Color(0xFF0A84FF), Color(0xFF0070E0), Color(0xFFFFFFFF)),
    AMP("AMP", "Amps Combo", Color(0xFFC8BFA8), Color(0xFFE8DEC3), Color(0xFF111317)),
    HEAD("HEAD", "Cabeçotes", Color(0xFFFFB300), Color(0xFFF59E0B), Color(0xFF111317)),
    CAB_IR("CAB IR", "Gabinetes / IR", Color(0xFFE11D48), Color(0xFFDC2626), Color(0xFFFFFFFF)),
    RIG("RIG", "Rigs Completos", Color(0xFF10B981), Color(0xFF059669), Color(0xFFFFFFFF)),
    DSP("DSP", "DSP / Efeitos", Color(0xFF06B6D4), Color(0xFF0891B2), Color(0xFFFFFFFF));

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
private fun StompBoxIcon(modifier: Modifier = Modifier, tint: Color = Color(0xFF0A84FF)) {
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
private fun ComboAmpIcon(modifier: Modifier = Modifier, tint: Color = Color(0xFFC8BFA8)) {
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
private fun HeadAmpIcon(modifier: Modifier = Modifier, tint: Color = Color(0xFFFFB300)) {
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
private fun CabSpeaker4x12Icon(modifier: Modifier = Modifier, tint: Color = Color(0xFFE11D48)) {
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
private fun RigStackIcon(modifier: Modifier = Modifier, tint: Color = Color(0xFF10B981)) {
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
private fun DspSlidersIcon(modifier: Modifier = Modifier, tint: Color = Color(0xFF06B6D4)) {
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
private fun CategoryVectorIcon(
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
// HELPER: BORDA TRACEJADA COMPOSE CANVAS
// ================================================================================
private fun Modifier.dashedBorder(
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
// 4. ANATOMIA EXATA DO CARD DE MÓDULO EM 3 FAIXAS (RackModuleCard)
// ================================================================================
@Composable
private fun RackModuleCard(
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
    isCompact: Boolean = false,
    gearType: GearType = GearType.UNKNOWN
) {
    val isBypassed = slot.bypassState != SlotBypassState.ACTIVE
    // Selection is a subtle 1dp outline, not a full coloured frame.
    // Category colour stays only on the internal accent strips (functional).
    val cardAccent = category.accentColor

    // Profile badge logic (anti-duplicação)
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

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .skeuoFaceplate(RoundedCornerShape(6.dp), accentColor = category.accentColor, selected = isSelected, hardware = true)
            .clickable { onSelect() }
    ) {
        // FAIXA 1 — Cabeçalho Técnico (height compacto em landscape)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isCompact) 24.dp else 30.dp)
                .background(CenasRootBg)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CategoryVectorIcon(
                    category = category,
                    tint = category.accentColor,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "#${index + 1} ${category.label}",
                    color = CenasTextPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1,
                    softWrap = false
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = techLabel,
                    color = Color(0xFFD1D5DB),
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1,
                    softWrap = false
                )
                // Botão Remover (✕): caixa 24.dp x 24.dp
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(CenasContainerBg)
                        .border(1.dp, category.accentColor, RoundedCornerShape(4.dp))
                        .clickable { onRemove() },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "✕",
                        color = CenasTextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        // Divisor Faixa 1 / Faixa 2
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(cardAccent)
        )

        // FAIXA 2 — Modelo + ATIVO/BYPASS + Badge (formato original, uma linha)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isCompact) 34.dp else 40.dp)
                .padding(3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            // Bloco A — Nome do Modelo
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
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                Text(
                    text = modelName,
                    color = blocoATextColor,
                    fontSize = if (isCompact) 12.sp else 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Bloco B — ATIVO / BYPASS
            val blocoBBorder = if (isBypassed) {
                BorderStroke(1.dp, Color(0xFF4B5563))
            } else {
                BorderStroke(
                    1.5.dp,
                    if (category == CenasCategory.AMP || category == CenasCategory.HEAD) Color(0xFF111317) else Color(0xFFFFFFFF)
                )
            }
            val blocoBBg = if (isBypassed) CenasContainerBg else category.fillColor
            val blocoBTextColor = if (isBypassed) CenasTextSecondary else category.textColor
            Box(
                modifier = Modifier
                    .width(if (isCompact) 60.dp else 68.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(4.dp))
                    .background(blocoBBg)
                    .border(blocoBBorder.width, blocoBBorder.brush, RoundedCornerShape(4.dp))
                    .clickable { onToggleBypass() },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isBypassed) "BYPASS" else "ATIVO",
                    color = blocoBTextColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1,
                    softWrap = false
                )
            }

            // Bloco C — Badge Único de Perfil
            Box(
                modifier = Modifier
                    .width(if (isCompact) 48.dp else 56.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(4.dp))
                    .background(CenasRootBg)
                    .border(1.dp, category.accentColor, RoundedCornerShape(4.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = profileBadge,
                    color = CenasTextPrimary,
                    fontSize = 11.sp,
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
                .background(cardAccent)
        )

        // FAIXA 3 — Setas em barra larga: metade esquerda e metade direita
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (isCompact) 30.dp else 36.dp)
                .background(CenasRootBg)
                .padding(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val leftActive = !isFirst
            val rightActive = !isLast
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (leftActive) category.fillColor else CenasContainerBg)
                    .border(1.dp, if (leftActive) category.accentColor else CenasBorder, RoundedCornerShape(4.dp))
                    .clickable(enabled = leftActive) { onMovePrev() },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "⬅",
                    color = if (leftActive) category.textColor else CenasTextMuted,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false
                )
            }
            Spacer(modifier = Modifier.width(4.dp))
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (rightActive) category.fillColor else CenasContainerBg)
                    .border(1.dp, if (rightActive) category.accentColor else CenasBorder, RoundedCornerShape(4.dp))
                    .clickable(enabled = rightActive) { onMoveNext() },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "➡",
                    color = if (rightActive) category.textColor else CenasTextMuted,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

// ================================================================================
// 4B. RACK MODULE CARD DEDICADO PARA MODO LANDSCAPE (HORIZONTAL)
// ================================================================================
@Composable
private fun RackModuleCardLandscape(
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
    gearType: GearType = GearType.UNKNOWN
) {
    val isBypassed = slot.bypassState != SlotBypassState.ACTIVE
    // Selection is a subtle 1dp outline, not a full coloured frame.
    // Category colour stays only on the internal accent strips (functional).
    val cardAccent = category.accentColor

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

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .skeuoFaceplate(RoundedCornerShape(6.dp), accentColor = category.accentColor, selected = isSelected, hardware = true)
            .clickable { onSelect() }
    ) {
        // FAIXA 1 — Cabeçalho Técnico (height = 26.dp, ✕ perfeitamente alinhado à direita)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp)
                .background(CenasRootBg)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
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
                .background(cardAccent)
        )

        // FAIXA 2 — Modelo + ATIVO/BYPASS + Badge (formato original, uma linha)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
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
                    .width(54.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(4.dp))
                    .background(blocoBBg)
                    .border(blocoBBorder.width, blocoBBorder.brush, RoundedCornerShape(4.dp))
                    .clickable { onToggleBypass() },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isBypassed) "BYPASS" else "ATIVO",
                    color = blocoBTextColor,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1,
                    softWrap = false
                )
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
                .background(cardAccent)
        )

        // FAIXA 3 — Setas em barra larga: metade esquerda e metade direita
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp)
                .background(CenasRootBg)
                .padding(2.5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val leftActive = !isFirst
            val rightActive = !isLast
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (leftActive) category.fillColor else CenasContainerBg)
                    .border(1.dp, if (leftActive) category.accentColor else CenasBorder, RoundedCornerShape(4.dp))
                    .clickable(enabled = leftActive) { onMovePrev() },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "◀",
                    color = if (leftActive) category.textColor else CenasTextMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false
                )
            }
            Spacer(modifier = Modifier.width(3.dp))
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (rightActive) category.fillColor else CenasContainerBg)
                    .border(1.dp, if (rightActive) category.accentColor else CenasBorder, RoundedCornerShape(4.dp))
                    .clickable(enabled = rightActive) { onMoveNext() },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "▶",
                    color = if (rightActive) category.textColor else CenasTextMuted,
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
private fun AddModuleDashedSlot(
    activeCount: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isCompact: Boolean = false
) {
    Box(
        modifier = modifier
            .height(if (isCompact) 50.dp else 68.dp)
            .clip(RoundedCornerShape(8.dp))
            .skeuoTweedSlot(RoundedCornerShape(8.dp))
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
fun CenasLightScreen(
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
    onUpdateReverbParams: ((ReverbParams) -> ReverbParams) -> Unit = {},
    onUpdateCompressorParams: ((CompressorParams) -> CompressorParams) -> Unit = {},
    onSelectCompressorProfile: (CompressorProfile) -> Unit = {}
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
    // Only the light branch gets the new DSP content. Dark keeps its inspector.
    val showCompRack = safeSelectedSlot?.dspKind == DspEffectKind.COMPRESSOR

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
                                    gearType = resolveGearType(slot, uiState.acervoItems),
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
                                    gearType = resolveGearType(slot, uiState.acervoItems),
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

                            // Variant rows are meaningless for a DSP module; hiding
                            // them frees the vertical space the six knobs need.
                            if (!showCompRack) {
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

                                if (!showCompRack) {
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
                            }

                            }

                            if (showCompRack) {
                                CompressorKnobRack(
                                    params = uiState.activeScene.dspEffects.compressor,
                                    profile = uiState.activeScene.dspEffects.compressorProfile,
                                    accentColor = CenasCategory.fromSlot(
                                        safeSelectedSlot, uiState.acervoItems
                                    ).accentColor,
                                    knobSize = 32.dp,
                                    columns = 3,
                                    gateOn = safeSelectedSlot.gateThresholdDb > -80f,
                                    onToggleGate = {
                                        val on = safeSelectedSlot.gateThresholdDb > -80f
                                        onUpdateSlotGate(
                                            safeSelectedSlot.slotIndex,
                                            !on,
                                            if (on) -96f else -40f
                                        )
                                    },
                                    onProfileSelected = onSelectCompressorProfile,
                                    onParamChange = onUpdateCompressorParams
                                )
                            } else {
                            // Linha 4 — Rack de 5 Knobs (2 linhas para maior ergonomia no painel lateral)
                            // Linha 4A: PRE, BASS, MID (3 knobs)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val knobSizeLand = 32.dp
                                val dynamicAccent = selectedCat.accentColor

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
                                    valueText = formatDb(safeSelectedSlot.bassDb),
                                    value = safeSelectedSlot.bassDb,
                                    valueRange = -24.0f..24.0f,
                                    onValueChange = { onUpdateSlotKnob(safeSelectedSlot.slotIndex, KnobIndex.BASS, it) },
                                    knobSize = knobSizeLand,
                                    accentColor = dynamicAccent
                                )
                                AmpKnob(
                                    label = "MID",
                                    valueText = formatDb(safeSelectedSlot.midDb),
                                    value = safeSelectedSlot.midDb,
                                    valueRange = -24.0f..24.0f,
                                    onValueChange = { onUpdateSlotKnob(safeSelectedSlot.slotIndex, KnobIndex.MID, it) },
                                    knobSize = knobSizeLand,
                                    accentColor = dynamicAccent
                                )
                            }

                            // Linha 4B: TREB, MSTR (2 knobs)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val knobSizeLand = 32.dp
                                val dynamicAccent = selectedCat.accentColor

                                AmpKnob(
                                    label = "TREB",
                                    valueText = formatDb(safeSelectedSlot.trebleDb),
                                    value = safeSelectedSlot.trebleDb,
                                    valueRange = -24.0f..24.0f,
                                    onValueChange = { onUpdateSlotKnob(safeSelectedSlot.slotIndex, KnobIndex.TREBLE, it) },
                                    knobSize = knobSizeLand,
                                    accentColor = dynamicAccent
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
                                gearType = resolveGearType(slot, uiState.acervoItems),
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

                            // GATE moves next to the COMP chips when the compressor is selected.
                            if (!showCompRack) {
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

                        if (showCompRack) {
                            CompressorKnobRack(
                                params = uiState.activeScene.dspEffects.compressor,
                                profile = uiState.activeScene.dspEffects.compressorProfile,
                                accentColor = CenasCategory.fromSlot(
                                    safeSelectedSlot, uiState.acervoItems
                                ).accentColor,
                                knobSize = 36.dp,
                                columns = 6,
                                gateOn = safeSelectedSlot.gateThresholdDb > -80f,
                                onToggleGate = {
                                    val on = safeSelectedSlot.gateThresholdDb > -80f
                                    onUpdateSlotGate(
                                        safeSelectedSlot.slotIndex,
                                        !on,
                                        if (on) -96f else -40f
                                    )
                                },
                                onProfileSelected = onSelectCompressorProfile,
                                onParamChange = onUpdateCompressorParams
                            )
                        } else {
                        // Linha 2 — Rack de 5 Knobs Rotativos (AmpKnob)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val knobSize = 40.dp
                            val selectedCat = CenasCategory.fromSlot(safeSelectedSlot, uiState.acervoItems)
                            val dynamicAccent = selectedCat.accentColor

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
                                valueText = formatDb(safeSelectedSlot.bassDb),
                                value = safeSelectedSlot.bassDb,
                                valueRange = -24.0f..24.0f,
                                onValueChange = { onUpdateSlotKnob(safeSelectedSlot.slotIndex, KnobIndex.BASS, it) },
                                knobSize = knobSize,
                                accentColor = dynamicAccent
                            )
                            AmpKnob(
                                label = "MID",
                                valueText = formatDb(safeSelectedSlot.midDb),
                                value = safeSelectedSlot.midDb,
                                valueRange = -24.0f..24.0f,
                                onValueChange = { onUpdateSlotKnob(safeSelectedSlot.slotIndex, KnobIndex.MID, it) },
                                knobSize = knobSize,
                                accentColor = dynamicAccent
                            )
                            AmpKnob(
                                label = "TREB",
                                valueText = formatDb(safeSelectedSlot.trebleDb),
                                value = safeSelectedSlot.trebleDb,
                                valueRange = -24.0f..24.0f,
                                onValueChange = { onUpdateSlotKnob(safeSelectedSlot.slotIndex, KnobIndex.TREBLE, it) },
                                knobSize = knobSize,
                                accentColor = dynamicAccent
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
                            val dspList = buildList<Triple<DspEffectKind, String, String>> {
                                add(Triple(DspEffectKind.CHORUS, "Chorus Analógico", "Modulação estéreo quente"))
                                add(Triple(DspEffectKind.DELAY, "Delay Digital", "Eco com filtro analógico"))
                                add(Triple(DspEffectKind.REVERB, "Reverb Convolucional", "Ambiência de estúdio"))
                                add(Triple(DspEffectKind.COMPRESSOR, "Comp Analógico", "Feed-forward, soft knee, 0 ms"))
                            }.filter {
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

private fun resolveGearType(slot: SlotState, acervoItems: List<NamAssetItem>): GearType {
    val item = acervoItems.firstOrNull { it.filePath == slot.namFilePath }
    if (item != null && item.gearType != GearType.UNKNOWN) return item.gearType
    val n = "${item?.name ?: ""} ${slot.title}".lowercase()
    return when {
        n.contains("fuzz") -> GearType.FUZZ
        n.contains("distortion") || n.contains("dist") -> GearType.DISTORTION
        n.contains("overdrive") || n.contains("over drive") || n.contains("blues driver") || n.contains("tube screamer") || n.contains("ts808") -> GearType.OVERDRIVE
        n.contains("chorus") -> GearType.CHORUS
        n.contains("delay") || n.contains("echo") -> GearType.DELAY
        n.contains("reverb") -> GearType.REVERB
        n.contains("compressor") || n.contains("comp") -> GearType.COMPRESSOR
        n.contains("gate") -> GearType.NOISE_GATE
        n.contains("combo") -> GearType.AMP_COMBO
        n.contains("head") || n.contains("cabeçote") -> GearType.AMP_HEAD
        n.contains("cab") || n.contains("ir") -> GearType.CABINET
        n.contains("jcm") || n.contains("marshall") || n.contains("high gain") -> GearType.HIGH_GAIN
        else -> GearType.UNKNOWN
    }
}

private fun formatDb(v: Float): String =
    if (v >= 0) "+%.1f dB".format(Locale.US, v) else "%.1f dB".format(Locale.US, v)
