package com.tone3000.nam.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.tone3000.nam.ui.theme.LocalCordexPalette
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

/**
 * Physical Amp Knob with machined body, metallic chamfer, directional shadow,
 * high-contrast pointer indicator, outer position arc, and tabular numeric value (OS #25 Section 3).
 */
@Composable
fun AmpKnob(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    knobSize: Dp = 54.dp,
    defaultValue: Float = ((valueRange.start + valueRange.endInclusive) * 0.5f),
    accentColor: Color? = null,
    enabled: Boolean = true
) {
    val palette = LocalCordexPalette.current
    val haptic = LocalHapticFeedback.current
    val currentVal by rememberUpdatedState(value)
    var dragging by remember { mutableStateOf(false) }
    val span = (valueRange.endInclusive - valueRange.start).takeIf { it > 0f } ?: 1f
    val normalized = ((value - valueRange.start) / span).coerceIn(0f, 1f)

    val startDeg = 135f
    val sweepDeg = 270f
    val angleRad = Math.toRadians((startDeg + sweepDeg * normalized).toDouble())

    val knobBodyColors = listOf(Color(0xFF4B5563), Color(0xFF27303A))
    val pointerColor = accentColor ?: palette.accent

    Column(
        modifier = modifier.zIndex(if (dragging) 1f else 0f),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(modifier = Modifier.size(knobSize)) {
            Canvas(
                modifier = Modifier
                    .size(knobSize)
                    .pointerInput(enabled, valueRange) {
                        if (!enabled) return@pointerInput
                        var dragValue = currentVal
                        var lastEmittedValue = currentVal
                        detectDragGestures(
                            onDragStart = {
                                dragValue = currentVal
                                lastEmittedValue = dragValue
                                dragging = true
                            },
                            onDragEnd = { dragging = false },
                            onDragCancel = { dragging = false }
                        ) { change, dragAmount ->
                            change.consume()
                            if (currentVal != lastEmittedValue) {
                                dragValue = currentVal
                            }
                            val deltaNorm = (-dragAmount.y + dragAmount.x * 0.35f) / 140f
                            val next = (dragValue + deltaNorm * span)
                                .coerceIn(valueRange.start, valueRange.endInclusive)
                            dragValue = next
                            lastEmittedValue = next
                            onValueChange(next)
                        }
                    }
                    .pointerInput(enabled, defaultValue) {
                        if (!enabled) return@pointerInput
                        detectTapGestures(onDoubleTap = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onValueChange(defaultValue.coerceIn(valueRange.start, valueRange.endInclusive))
                        })
                    }
            ) {
                val arcStroke = size.minDimension * 0.08f
                val arcInset = arcStroke * 0.7f
                val arcSize = Size(size.width - arcInset * 2f, size.height - arcInset * 2f)
                val center = Offset(size.width * 0.5f, size.height * 0.5f)

                // Outer recessed arc track
                drawArc(
                    color = palette.railGroove.copy(alpha = 0.85f),
                    startAngle = startDeg,
                    sweepAngle = sweepDeg,
                    useCenter = false,
                    topLeft = Offset(arcInset, arcInset),
                    size = arcSize,
                    style = Stroke(width = arcStroke, cap = StrokeCap.Round)
                )

                for (index in 0..10) {
                    val angle = Math.toRadians((startDeg + sweepDeg * index / 10f).toDouble())
                    val innerRadius = size.minDimension * 0.38f
                    val outerRadius = size.minDimension * (if (index == 5) 0.42f else 0.41f)
                    val activeTick = index / 10f <= normalized
                    drawLine(
                        color = if (enabled && activeTick) pointerColor else palette.railGroove,
                        start = Offset(
                            center.x + (innerRadius * cos(angle)).toFloat(),
                            center.y + (innerRadius * sin(angle)).toFloat()
                        ),
                        end = Offset(
                            center.x + (outerRadius * cos(angle)).toFloat(),
                            center.y + (outerRadius * sin(angle)).toFloat()
                        ),
                        strokeWidth = if (index == 5) 1.5.dp.toPx() else 1.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Active sweep arc
                drawArc(
                    color = if (enabled) pointerColor else palette.faceplateBorder.copy(alpha = 0.4f),
                    startAngle = startDeg,
                    sweepAngle = sweepDeg * normalized,
                    useCenter = false,
                    topLeft = Offset(arcInset, arcInset),
                    size = arcSize,
                    style = Stroke(width = arcStroke, cap = StrokeCap.Round)
                )

                val radius = size.minDimension * 0.29f

                // Sombra direcional sobre o painel
                drawCircle(
                    color = Color.Black.copy(alpha = 0.35f),
                    radius = radius,
                    center = center + Offset(0f, 3.dp.toPx())
                )
                // Corpo físico do knob
                drawCircle(brush = Brush.verticalGradient(knobBodyColors), radius = radius, center = center)
                for (index in 0 until 18) {
                    val angle = Math.toRadians((index * 20.0))
                    drawLine(
                        color = Color(0xFF0B0F14),
                        start = Offset(
                            center.x + (radius * 0.87f * cos(angle)).toFloat(),
                            center.y + (radius * 0.87f * sin(angle)).toFloat()
                        ),
                        end = Offset(
                            center.x + (radius * 0.98f * cos(angle)).toFloat(),
                            center.y + (radius * 0.98f * sin(angle)).toFloat()
                        ),
                        strokeWidth = 1.3.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
                // Chanfro metálico externo
                drawCircle(
                    color = palette.chamferHighlight.copy(alpha = 0.65f),
                    radius = radius,
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx())
                )
                drawCircle(
                    color = Color(0xFF0C1016),
                    radius = radius * 0.82f,
                    center = center
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF5D6B7D), Color(0xFF323D4B), Color(0xFF1D242D)),
                        center = center,
                        radius = radius * 0.78f
                    ),
                    radius = radius * 0.76f,
                    center = center
                )
                drawCircle(
                    color = Color(0xFF2D3748),
                    radius = radius * 0.52f,
                    center = center,
                    style = Stroke(width = 0.7.dp.toPx())
                )
                drawCircle(
                    color = Color(0xFF11161D),
                    radius = radius * 0.31f,
                    center = center,
                    style = Stroke(width = 0.7.dp.toPx())
                )
                // Ponteiro indicador de posição
                val innerR = radius * 0.18f
                val outerR = radius * 0.72f
                drawLine(
                    color = Color(0xFF070A0E),
                    start = Offset(
                        center.x + (innerR * cos(angleRad)).toFloat(),
                        center.y + (innerR * sin(angleRad)).toFloat()
                    ),
                    end = Offset(
                        center.x + (outerR * cos(angleRad)).toFloat(),
                        center.y + (outerR * sin(angleRad)).toFloat()
                    ),
                    strokeWidth = 3.6.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = if (enabled) pointerColor else palette.textSecondary.copy(alpha = 0.4f),
                    start = Offset(
                        center.x + (innerR * cos(angleRad)).toFloat(),
                        center.y + (innerR * sin(angleRad)).toFloat()
                    ),
                    end = Offset(
                        center.x + (outerR * cos(angleRad)).toFloat(),
                        center.y + (outerR * sin(angleRad)).toFloat()
                    ),
                    strokeWidth = 2.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }

            this@Column.AnimatedVisibility(
                visible = dragging,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = -(knobSize + 20.dp))
                    .zIndex(1f),
                enter = fadeIn(tween(120)) + slideInVertically(tween(120)) { it / 2 },
                exit = fadeOut(tween(100)) + slideOutVertically(tween(100)) { -it / 2 }
            ) {
                Surface(
                    color = Color(0xFF10151B),
                    contentColor = pointerColor,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, pointerColor),
                    shadowElevation = 6.dp
                ) {
                    Text(
                        text = valueText,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
                        maxLines = 1
                    )
                }
            }
        }

        Text(
            text = label.uppercase(Locale.ROOT),
            color = if (enabled) palette.textSecondary else palette.textSecondary.copy(alpha = 0.45f),
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.5.sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )

        Text(
            text = valueText,
            color = if (enabled) palette.textPrimary else palette.textSecondary.copy(alpha = 0.45f),
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold,
            style = LocalTextStyle.current.copy(fontFeatureSettings = "tnum"),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Compatibility adapter delegating all existing RotaryKnob calls to the physical AmpKnob.
 */
@Composable
fun RotaryKnob(
    label: String,
    valueDb: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    minDb: Float = -18.0f,
    maxDb: Float = 18.0f,
    defaultDb: Float = 0.0f,
    knobSize: Dp = 54.dp,
    accentColor: Color? = null,
    enabled: Boolean = true,
    valueFormatter: (Float) -> String = { String.format(Locale.US, "%+.1f dB", it) }
) {
    AmpKnob(
        label = label,
        valueText = valueFormatter(valueDb),
        value = valueDb,
        valueRange = minDb..maxDb,
        onValueChange = onValueChange,
        modifier = modifier,
        knobSize = knobSize,
        defaultValue = defaultDb,
        accentColor = accentColor,
        enabled = enabled
    )
}
