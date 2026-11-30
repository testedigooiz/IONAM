package com.tone3000.nam.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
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
    val span = (valueRange.endInclusive - valueRange.start).takeIf { it > 0f } ?: 1f
    val normalized = ((value - valueRange.start) / span).coerceIn(0f, 1f)

    val startDeg = 135f
    val sweepDeg = 270f
    val angleRad = Math.toRadians((startDeg + sweepDeg * normalized).toDouble())

    val knobBodyColors = listOf(Color(0xFF4B5563), Color(0xFF27303A))
    val pointerColor = accentColor ?: palette.accent

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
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

        Canvas(
            modifier = Modifier
                .size(knobSize)
                .pointerInput(enabled, valueRange) {
                    if (!enabled) return@pointerInput
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        val deltaNorm = (-dragAmount.y + dragAmount.x * 0.35f) / 140f
                        val next = (currentVal + deltaNorm * span)
                            .coerceIn(valueRange.start, valueRange.endInclusive)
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

            // Outer recessed arc track
            drawArc(
                color = palette.railGroove.copy(alpha = if (palette.isDark) 0.85f else 0.35f),
                startAngle = startDeg,
                sweepAngle = sweepDeg,
                useCenter = false,
                topLeft = Offset(arcInset, arcInset),
                size = arcSize,
                style = Stroke(width = arcStroke, cap = StrokeCap.Round)
            )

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

            val radius = size.minDimension * 0.36f
            val center = Offset(size.width * 0.5f, size.height * 0.5f)

            // Sombra direcional sobre o painel
            drawCircle(
                color = Color.Black.copy(alpha = 0.35f),
                radius = radius,
                center = center + Offset(0f, 3.dp.toPx())
            )
            // Corpo físico do knob
            drawCircle(
                brush = Brush.verticalGradient(knobBodyColors),
                radius = radius,
                center = center
            )
            // Chanfro metálico externo
            drawCircle(
                color = palette.chamferHighlight.copy(alpha = 0.65f),
                radius = radius,
                center = center,
                style = Stroke(width = 1.5.dp.toPx())
            )
            // Ponteiro indicador de posição
            val innerR = radius * 0.25f
            val outerR = radius * 0.85f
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
