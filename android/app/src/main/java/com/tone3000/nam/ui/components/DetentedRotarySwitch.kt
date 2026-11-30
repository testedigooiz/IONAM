package com.tone3000.nam.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tone3000.nam.ui.theme.LocalStudioRackPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Detented Rotary Switch with haptic feedback on each step, auxiliary < / > buttons,
 * variant label and idx/total counter for lock-free NAM variant hot-swapping.
 */
@Composable
fun DetentedRotarySwitch(
    title: String,
    variantLabels: List<String>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    if (variantLabels.size < 2) return

    val palette = LocalStudioRackPalette.current
    val haptic = LocalHapticFeedback.current
    val safeIndex = selectedIndex.coerceIn(0, variantLabels.lastIndex)
    val currentIdx by rememberUpdatedState(safeIndex)
    val totalCount = variantLabels.size
    var dragAccum by remember { mutableFloatStateOf(0f) }

    fun stepTo(nextIdx: Int) {
        val clamped = nextIdx.coerceIn(0, totalCount - 1)
        if (clamped != currentIdx) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onSelectIndex(clamped)
        }
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = palette.rackPanel,
        border = BorderStroke(1.dp, palette.knobTrackFill.copy(alpha = 0.6f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title.uppercase(),
                    color = palette.inkSecondary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "${safeIndex + 1}/$totalCount",
                    color = palette.knobTrackFill,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Previous detent (<)
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = palette.rackPanelElevated,
                    border = BorderStroke(1.dp, palette.rackBorder),
                    modifier = Modifier
                        .size(40.dp)
                        .clickable { stepTo(safeIndex - 1) }
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = "Variante anterior",
                        tint = if (safeIndex > 0) palette.inkPrimary else palette.inkSecondary.copy(alpha = 0.35f),
                        modifier = Modifier.padding(6.dp)
                    )
                }

                // Detented Rotary Dial
                Canvas(
                    modifier = Modifier
                        .size(64.dp)
                        .pointerInput(totalCount) {
                            detectVerticalDragGestures(
                                onDragEnd = { dragAccum = 0f },
                                onDragCancel = { dragAccum = 0f }
                            ) { _, dragAmount ->
                                dragAccum -= dragAmount
                                val stepPx = 28f
                                if (dragAccum >= stepPx) {
                                    dragAccum -= stepPx
                                    stepTo(currentIdx + 1)
                                } else if (dragAccum <= -stepPx) {
                                    dragAccum += stepPx
                                    stepTo(currentIdx - 1)
                                }
                            }
                        }
                        .pointerInput(totalCount) {
                            detectHorizontalDragGestures(
                                onDragEnd = { dragAccum = 0f },
                                onDragCancel = { dragAccum = 0f }
                            ) { _, dragAmount ->
                                dragAccum += dragAmount
                                val stepPx = 28f
                                if (dragAccum >= stepPx) {
                                    dragAccum -= stepPx
                                    stepTo(currentIdx + 1)
                                } else if (dragAccum <= -stepPx) {
                                    dragAccum += stepPx
                                    stepTo(currentIdx - 1)
                                }
                            }
                        }
                ) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val outerR = size.minDimension * 0.46f
                    val bodyR = size.minDimension * 0.32f
                    val startAngle = 135f
                    val sweep = 270f
                    val maxTicks = totalCount.coerceAtMost(24)

                    // Detent ticks around the dial
                    for (i in 0 until maxTicks) {
                        val frac = if (maxTicks > 1) i.toFloat() / (maxTicks - 1).toFloat() else 0f
                        val angleRad = (startAngle + sweep * frac) * (PI / 180.0)
                        val tickColor = if (totalCount <= 24 && i == safeIndex) {
                            palette.accentLedActive
                        } else {
                            palette.rackBorder
                        }
                        val p1 = Offset(
                            center.x + (outerR * 0.84f * cos(angleRad)).toFloat(),
                            center.y + (outerR * 0.84f * sin(angleRad)).toFloat()
                        )
                        val p2 = Offset(
                            center.x + (outerR * cos(angleRad)).toFloat(),
                            center.y + (outerR * sin(angleRad)).toFloat()
                        )
                        drawLine(
                            color = tickColor,
                            start = p1,
                            end = p2,
                            strokeWidth = if (totalCount <= 24 && i == safeIndex) 3.5f else 2f,
                            cap = StrokeCap.Round
                        )
                    }

                    // Metallic rotary cap
                    drawCircle(color = palette.knobRim, radius = bodyR + 2f, center = center)
                    drawCircle(color = palette.knobBody, radius = bodyR, center = center)

                    // Pointer locked to selected detent
                    val selFrac = safeIndex.toFloat() / (totalCount - 1).toFloat()
                    val selAngleRad = (startAngle + sweep * selFrac) * (PI / 180.0)
                    val pStart = Offset(
                        center.x + (bodyR * 0.22f * cos(selAngleRad)).toFloat(),
                        center.y + (bodyR * 0.22f * sin(selAngleRad)).toFloat()
                    )
                    val pEnd = Offset(
                        center.x + (bodyR * 0.90f * cos(selAngleRad)).toFloat(),
                        center.y + (bodyR * 0.90f * sin(selAngleRad)).toFloat()
                    )
                    drawLine(
                        color = palette.accentLedActive,
                        start = pStart,
                        end = pEnd,
                        strokeWidth = 3.5f,
                        cap = StrokeCap.Round
                    )
                }

                // Next detent (>)
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = palette.rackPanelElevated,
                    border = BorderStroke(1.dp, palette.rackBorder),
                    modifier = Modifier
                        .size(40.dp)
                        .clickable { stepTo(safeIndex + 1) }
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = "Próxima variante",
                        tint = if (safeIndex < totalCount - 1) palette.inkPrimary else palette.inkSecondary.copy(alpha = 0.35f),
                        modifier = Modifier.padding(6.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = variantLabels[safeIndex],
                color = palette.inkPrimary,
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
