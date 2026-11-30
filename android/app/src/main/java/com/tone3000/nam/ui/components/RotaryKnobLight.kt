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
import com.tone3000.nam.ui.theme.LightMaterials
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

/**
 * Physical Amp Knob with machined body, metallic chamfer, directional shadow,
 * high-contrast pointer indicator, outer position arc, and tabular numeric value (OS #25 Section 3).
 */
@Composable
fun AmpKnobLight(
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
    val haptic = LocalHapticFeedback.current
    val currentVal by rememberUpdatedState(value)
    val span = (valueRange.endInclusive - valueRange.start).takeIf { it > 0f } ?: 1f
    val normalized = ((value - valueRange.start) / span).coerceIn(0f, 1f)

    val startDeg = 135f
    val sweepDeg = 270f
    val angleRad = Math.toRadians((startDeg + sweepDeg * normalized).toDouble())

    // Fender/Marshall/Soldano material stack: bakelite body, gold rim, cream silk-screen pointer.
    val knobBrush: Brush = LightMaterials.bakelite
    val categoryColor = accentColor ?: LightMaterials.Cream
    val pointerColor = LightMaterials.Cream

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label.uppercase(Locale.ROOT),
            color = if (enabled) LightMaterials.Graphite else LightMaterials.Graphite.copy(alpha = 0.45f),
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
                color = LightMaterials.GoldDeep.copy(alpha = 0.40f),
                startAngle = startDeg,
                sweepAngle = sweepDeg,
                useCenter = false,
                topLeft = Offset(arcInset, arcInset),
                size = arcSize,
                style = Stroke(width = arcStroke, cap = StrokeCap.Round)
            )

            // Active sweep arc
            drawArc(
                color = if (enabled) categoryColor else LightMaterials.GoldDeep.copy(alpha = 0.4f),
                startAngle = startDeg,
                sweepAngle = sweepDeg * normalized,
                useCenter = false,
                topLeft = Offset(arcInset, arcInset),
                size = arcSize,
                style = Stroke(width = arcStroke, cap = StrokeCap.Round)
            )

            val radius = size.minDimension * 0.36f
            val center = Offset(size.width * 0.5f, size.height * 0.5f)

            // Cast shadow gives the knob real depth above the faceplate.
            drawCircle(
                color = Color.Black.copy(alpha = 0.30f),
                radius = radius,
                center = center + Offset(0f, 3.dp.toPx())
            )
            // Gold collar, then the category-colour enamel ring (PEDAL blue, HEAD amber...).
            drawCircle(
                brush = LightMaterials.goldRim,
                radius = radius + 2.dp.toPx(),
                center = center
            )
            drawCircle(
                color = if (enabled) categoryColor else LightMaterials.GoldDeep.copy(alpha = 0.5f),
                radius = radius + 0.8.dp.toPx(),
                center = center,
                style = Stroke(width = 2.dp.toPx())
            )
            // Bakelite body with a top-left specular highlight.
            drawCircle(
                brush = knobBrush,
                radius = radius,
                center = center
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x66FFFFFF), Color(0x00FFFFFF)),
                    center = Offset(center.x - radius * 0.35f, center.y - radius * 0.40f),
                    radius = radius
                ),
                radius = radius,
                center = center
            )
            // Knurled side: short radial ridges, like a real amp knob.
            for (i in 0 until 24) {
                val a = Math.toRadians((i * 15).toDouble())
                drawLine(
                    color = LightMaterials.GoldDeep.copy(alpha = 0.35f),
                    start = Offset(
                        center.x + (radius * 0.86f * cos(a)).toFloat(),
                        center.y + (radius * 0.86f * sin(a)).toFloat()
                    ),
                    end = Offset(
                        center.x + (radius * 0.98f * cos(a)).toFloat(),
                        center.y + (radius * 0.98f * sin(a)).toFloat()
                    ),
                    strokeWidth = 0.6.dp.toPx()
                )
            }
            drawCircle(
                color = LightMaterials.GoldBright.copy(alpha = 0.45f),
                radius = radius,
                center = center,
                style = Stroke(width = 1.dp.toPx())
            )
            // Chicken-head pointer: cream arrow with two side wings.
            val innerR = radius * 0.22f
            val outerR = radius * 0.92f
            val wingR = radius * 0.52f
            val wingSpread = 0.42f
            val pointerPath = androidx.compose.ui.graphics.Path().apply {
                moveTo(
                    center.x + (outerR * cos(angleRad)).toFloat(),
                    center.y + (outerR * sin(angleRad)).toFloat()
                )
                lineTo(
                    center.x + (wingR * cos(angleRad - wingSpread)).toFloat(),
                    center.y + (wingR * sin(angleRad - wingSpread)).toFloat()
                )
                lineTo(
                    center.x + (innerR * cos(angleRad)).toFloat(),
                    center.y + (innerR * sin(angleRad)).toFloat()
                )
                lineTo(
                    center.x + (wingR * cos(angleRad + wingSpread)).toFloat(),
                    center.y + (wingR * sin(angleRad + wingSpread)).toFloat()
                )
                close()
            }
            // Pointer shadow, then the cream silk-screen chicken head.
            val shadowPath = androidx.compose.ui.graphics.Path().apply {
                moveTo(
                    center.x + (outerR * cos(angleRad)).toFloat() + 1.dp.toPx(),
                    center.y + (outerR * sin(angleRad)).toFloat() + 2.dp.toPx()
                )
                lineTo(
                    center.x + (wingR * cos(angleRad - wingSpread)).toFloat() + 1.dp.toPx(),
                    center.y + (wingR * sin(angleRad - wingSpread)).toFloat() + 2.dp.toPx()
                )
                lineTo(
                    center.x + (innerR * cos(angleRad)).toFloat() + 1.dp.toPx(),
                    center.y + (innerR * sin(angleRad)).toFloat() + 2.dp.toPx()
                )
                lineTo(
                    center.x + (wingR * cos(angleRad + wingSpread)).toFloat() + 1.dp.toPx(),
                    center.y + (wingR * sin(angleRad + wingSpread)).toFloat() + 2.dp.toPx()
                )
                close()
            }
            drawPath(path = shadowPath, color = Color.Black.copy(alpha = 0.45f))
            drawPath(
                path = pointerPath,
                color = if (enabled) pointerColor else LightMaterials.GoldDeep.copy(alpha = 0.45f)
            )
        }

        Text(
            text = valueText,
            color = if (enabled) LightMaterials.Ink else LightMaterials.Graphite.copy(alpha = 0.45f),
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
fun RotaryKnobLight(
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
    AmpKnobLight(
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
