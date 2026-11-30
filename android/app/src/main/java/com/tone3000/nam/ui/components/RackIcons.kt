package com.tone3000.nam.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

enum class RackBlockKind {
    PEDAL,
    HEAD,
    CAB,
    RIG,
    CHORUS,
    DELAY,
    REVERB,
    EMPTY
}

/**
 * High-definition vector icons in Jetpack Compose Canvas for studio rack signal blocks.
 * Strict adherence to OS #23:
 * - RIG: Amp head mounted on top + speaker cabinet with speaker cone on bottom.
 * - PEDAL: Stompbox enclosure with stomp switch & dual knobs.
 * - HEAD: Horizontal amp head with grill and handle.
 * - CAB: Speaker cabinet with circular speaker cone.
 * - CHORUS: Modulated dual sine waves.
 * - DELAY: Decaying echo pulses.
 * - REVERB: 3D acoustic ambience box.
 * - EMPTY: Dashed rounded frame with central '+' symbol.
 */
@Composable
fun RackBlockIcon(
    kind: RackBlockKind,
    color: Color,
    modifier: Modifier = Modifier.size(20.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeW = 1.7.dp.toPx()

        when (kind) {
            RackBlockKind.PEDAL -> drawPedalIcon(w, h, color, strokeW)
            RackBlockKind.HEAD -> drawHeadIcon(w, h, color, strokeW)
            RackBlockKind.CAB -> drawCabIcon(w, h, color, strokeW)
            RackBlockKind.RIG -> drawRigIcon(w, h, color, strokeW)
            RackBlockKind.CHORUS -> drawChorusIcon(w, h, color, strokeW)
            RackBlockKind.DELAY -> drawDelayIcon(w, h, color, strokeW)
            RackBlockKind.REVERB -> drawReverbIcon(w, h, color, strokeW)
            RackBlockKind.EMPTY -> drawEmptyIcon(w, h, color, strokeW)
        }
    }
}

/**
 * Vector icon for CENAS / Signal Chain navigation tab.
 * Draws a distinct multi-slot signal chain with 3 interconnected blocks [▪]─[▪]─[▪].
 * Clearly distinguishable from DSP equalizer sliders.
 */
@Composable
fun CenasNavIcon(
    color: Color,
    modifier: Modifier = Modifier.size(18.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeW = (h * 0.09f).coerceAtLeast(1.5f)
        val centerY = h * 0.5f

        // Connecting horizontal signal cable
        drawLine(
            color = color.copy(alpha = 0.85f),
            start = Offset(0.08f * w, centerY),
            end = Offset(0.92f * w, centerY),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )

        // 3 modular hardware blocks along the chain
        val blockWidth = 0.22f * w
        val blockHeight = 0.44f * h
        val radius = 0.05f * w

        val centersX = listOf(0.20f * w, 0.50f * w, 0.80f * w)
        centersX.forEach { cx ->
            val left = cx - blockWidth / 2f
            val top = centerY - blockHeight / 2f
            // Block body
            drawRoundRect(
                color = color,
                topLeft = Offset(left, top),
                size = Size(blockWidth, blockHeight),
                cornerRadius = CornerRadius(radius, radius),
                style = Fill
            )
        }
    }
}
@Composable
fun TunerIcon(
    color: Color,
    modifier: Modifier = Modifier.size(20.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeW = (w * 0.085f).coerceAtLeast(1.8f)

        // Left and Right tines with bottom U-bend curve
        val tineLeft = w * 0.34f
        val tineRight = w * 0.66f
        val tineTop = h * 0.12f
        val curveTop = h * 0.48f
        val forkBaseY = h * 0.64f

        val path = Path().apply {
            // Left prong top down
            moveTo(tineLeft, tineTop)
            lineTo(tineLeft, curveTop)
            // U-curve connecting to right prong
            cubicTo(
                tineLeft, forkBaseY,
                tineRight, forkBaseY,
                tineRight, curveTop
            )
            // Right prong up
            lineTo(tineRight, tineTop)
        }

        drawPath(
            path = path,
            color = color,
            style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Central stem extending downward
        val stemTop = forkBaseY
        val stemBottom = h * 0.88f
        drawLine(
            color = color,
            start = Offset(w * 0.5f, stemTop),
            end = Offset(w * 0.5f, stemBottom),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )

        // Small base foot circle
        drawCircle(
            color = color,
            radius = strokeW * 0.9f,
            center = Offset(w * 0.5f, stemBottom)
        )

        // Acoustic sound resonance ticks
        val waveStroke = (strokeW * 0.7f).coerceAtLeast(1.2f)
        drawLine(
            color = color.copy(alpha = 0.5f),
            start = Offset(w * 0.16f, h * 0.22f),
            end = Offset(w * 0.24f, h * 0.28f),
            strokeWidth = waveStroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = color.copy(alpha = 0.5f),
            start = Offset(w * 0.84f, h * 0.22f),
            end = Offset(w * 0.76f, h * 0.28f),
            strokeWidth = waveStroke,
            cap = StrokeCap.Round
        )
    }
}

/**
 * Pyramid metronome with pendulum and counterweight vector icon.
 */
@Composable
fun MetronomeIcon(
    color: Color,
    modifier: Modifier = Modifier.size(20.dp)
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeW = (w * 0.08f).coerceAtLeast(1.6f)

        // Metronome body trapezoid/pyramid
        val bodyPath = Path().apply {
            moveTo(w * 0.40f, h * 0.18f)
            lineTo(w * 0.60f, h * 0.18f)
            lineTo(w * 0.84f, h * 0.88f)
            lineTo(w * 0.16f, h * 0.88f)
            close()
        }

        drawPath(
            path = bodyPath,
            color = color.copy(alpha = 0.25f),
            style = Fill
        )
        drawPath(
            path = bodyPath,
            color = color,
            style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Horizontal base line
        drawLine(
            color = color,
            start = Offset(w * 0.12f, h * 0.90f),
            end = Offset(w * 0.88f, h * 0.90f),
            strokeWidth = strokeW,
            cap = StrokeCap.Round
        )

        // Swinging pendulum arm tilted ~18 degrees
        val pivot = Offset(w * 0.5f, h * 0.78f)
        val tip = Offset(w * 0.70f, h * 0.10f)
        val pendStroke = (strokeW * 0.9f).coerceAtLeast(1.5f)

        drawLine(
            color = color,
            start = pivot,
            end = tip,
            strokeWidth = pendStroke,
            cap = StrokeCap.Round
        )

        // Sliding counterweight along pendulum arm
        val weightCenter = Offset(w * 0.62f, h * 0.38f)
        drawCircle(
            color = color,
            radius = strokeW * 1.3f,
            center = weightCenter
        )
    }
}

// ==========================================
// RACK BLOCK ICON DRAW SCOPES
// ==========================================

private fun DrawScope.drawPedalIcon(w: Float, h: Float, color: Color, strokeW: Float) {
    // Stompbox body
    val body = RectF(w * 0.22f, h * 0.12f, w * 0.78f, h * 0.88f)
    drawRoundRect(
        color = color.copy(alpha = 0.2f),
        topLeft = Offset(body.left, body.top),
        size = Size(body.width, body.height),
        cornerRadius = CornerRadius(w * 0.1f, w * 0.1f)
    )
    drawRoundRect(
        color = color,
        topLeft = Offset(body.left, body.top),
        size = Size(body.width, body.height),
        cornerRadius = CornerRadius(w * 0.1f, w * 0.1f),
        style = Stroke(width = strokeW)
    )

    // Two top control knobs
    val knobRadius = w * 0.07f
    drawCircle(color = color, radius = knobRadius, center = Offset(w * 0.38f, h * 0.28f))
    drawCircle(color = color, radius = knobRadius, center = Offset(w * 0.62f, h * 0.28f))

    // LED status dot
    drawCircle(color = color, radius = w * 0.04f, center = Offset(w * 0.5f, h * 0.44f))

    // Round footswitch
    val switchRadius = w * 0.13f
    drawCircle(
        color = color,
        radius = switchRadius,
        center = Offset(w * 0.5f, h * 0.68f),
        style = Stroke(width = strokeW)
    )
    drawCircle(
        color = color,
        radius = switchRadius * 0.5f,
        center = Offset(w * 0.5f, h * 0.68f)
    )
}

private fun DrawScope.drawHeadIcon(w: Float, h: Float, color: Color, strokeW: Float) {
    // Carrying handle on top
    val handlePath = Path().apply {
        moveTo(w * 0.36f, h * 0.22f)
        lineTo(w * 0.36f, h * 0.12f)
        lineTo(w * 0.64f, h * 0.12f)
        lineTo(w * 0.64f, h * 0.22f)
    }
    drawPath(
        path = handlePath,
        color = color,
        style = Stroke(width = strokeW * 0.9f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Wide horizontal amp head chassis
    val top = h * 0.22f
    val height = h * 0.64f
    drawRoundRect(
        color = color.copy(alpha = 0.2f),
        topLeft = Offset(w * 0.10f, top),
        size = Size(w * 0.80f, height),
        cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
    )
    drawRoundRect(
        color = color,
        topLeft = Offset(w * 0.10f, top),
        size = Size(w * 0.80f, height),
        cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
        style = Stroke(width = strokeW)
    )

    // Horizontal control panel line dividing grill and knobs
    val panelY = top + height * 0.52f
    drawLine(
        color = color.copy(alpha = 0.5f),
        start = Offset(w * 0.10f, panelY),
        end = Offset(w * 0.90f, panelY),
        strokeWidth = strokeW * 0.7f
    )

    // Front knobs on lower panel
    val knobR = w * 0.045f
    drawCircle(color = color, radius = knobR, center = Offset(w * 0.26f, panelY + height * 0.24f))
    drawCircle(color = color, radius = knobR, center = Offset(w * 0.42f, panelY + height * 0.24f))
    drawCircle(color = color, radius = knobR, center = Offset(w * 0.58f, panelY + height * 0.24f))
    drawCircle(color = color, radius = knobR, center = Offset(w * 0.74f, panelY + height * 0.24f))
}

private fun DrawScope.drawCabIcon(w: Float, h: Float, color: Color, strokeW: Float) {
    // Cabinet enclosure
    val left = w * 0.14f
    val top = h * 0.14f
    val width = w * 0.72f
    val height = h * 0.72f

    drawRoundRect(
        color = color.copy(alpha = 0.2f),
        topLeft = Offset(left, top),
        size = Size(width, height),
        cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
    )
    drawRoundRect(
        color = color,
        topLeft = Offset(left, top),
        size = Size(width, height),
        cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
        style = Stroke(width = strokeW)
    )

    // Center circular speaker cone
    val center = Offset(w * 0.5f, h * 0.5f)
    val outerR = width * 0.35f
    val innerR = width * 0.12f

    drawCircle(
        color = color,
        radius = outerR,
        center = center,
        style = Stroke(width = strokeW * 0.9f)
    )
    drawCircle(
        color = color,
        radius = innerR,
        center = center,
        style = Fill
    )
}

/**
 * FULL RIG: Amp Head on Top + Speaker Cabinet on Bottom (OS #23 strict specification).
 */
private fun DrawScope.drawRigIcon(w: Float, h: Float, color: Color, strokeW: Float) {
    val fineStroke = (strokeW * 0.85f).coerceAtLeast(1.3f)

    // 1. TOP: Amp Head (Handle + Head Chassis)
    val handlePath = Path().apply {
        moveTo(w * 0.38f, h * 0.10f)
        lineTo(w * 0.38f, h * 0.05f)
        lineTo(w * 0.62f, h * 0.05f)
        lineTo(w * 0.62f, h * 0.10f)
    }
    drawPath(
        path = handlePath,
        color = color,
        style = Stroke(width = fineStroke * 0.8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    val headTop = h * 0.10f
    val headH = h * 0.28f
    val headW = w * 0.76f
    val headLeft = w * 0.12f

    drawRoundRect(
        color = color.copy(alpha = 0.25f),
        topLeft = Offset(headLeft, headTop),
        size = Size(headW, headH),
        cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
    )
    drawRoundRect(
        color = color,
        topLeft = Offset(headLeft, headTop),
        size = Size(headW, headH),
        cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
        style = Stroke(width = fineStroke)
    )
    // Head knobs/grill line
    drawLine(
        color = color,
        start = Offset(headLeft + headW * 0.2f, headTop + headH * 0.6f),
        end = Offset(headLeft + headW * 0.8f, headTop + headH * 0.6f),
        strokeWidth = fineStroke * 0.7f
    )

    // 2. BOTTOM: Speaker Cabinet (Sitting directly under head)
    val cabTop = h * 0.43f
    val cabH = h * 0.52f
    val cabW = w * 0.80f
    val cabLeft = w * 0.10f

    drawRoundRect(
        color = color.copy(alpha = 0.25f),
        topLeft = Offset(cabLeft, cabTop),
        size = Size(cabW, cabH),
        cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
    )
    drawRoundRect(
        color = color,
        topLeft = Offset(cabLeft, cabTop),
        size = Size(cabW, cabH),
        cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
        style = Stroke(width = fineStroke)
    )

    // Cabinet Speaker Cone
    val speakerCenter = Offset(w * 0.5f, cabTop + cabH * 0.5f)
    val speakerRadius = cabH * 0.35f
    val dustCapRadius = cabH * 0.12f

    drawCircle(
        color = color,
        radius = speakerRadius,
        center = speakerCenter,
        style = Stroke(width = fineStroke)
    )
    drawCircle(
        color = color,
        radius = dustCapRadius,
        center = speakerCenter,
        style = Fill
    )
}

private fun DrawScope.drawChorusIcon(w: Float, h: Float, color: Color, strokeW: Float) {
    // Dual modulated sine waves (showing detuning phase offset)
    val startX = w * 0.10f
    val endX = w * 0.90f
    val totalX = endX - startX
    val steps = 30

    // Wave 1: Primary Sine
    val path1 = Path()
    for (i in 0..steps) {
        val frac = i.toFloat() / steps
        val x = startX + frac * totalX
        val y = h * 0.44f + sin(frac * 2.0 * PI).toFloat() * (h * 0.24f)
        if (i == 0) path1.moveTo(x, y) else path1.lineTo(x, y)
    }
    drawPath(
        path = path1,
        color = color,
        style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Wave 2: Modulated Secondary Sine (Detuned phase shift)
    val path2 = Path()
    for (i in 0..steps) {
        val frac = i.toFloat() / steps
        val x = startX + frac * totalX
        val y = h * 0.56f + sin(frac * 2.0 * PI + 1.2).toFloat() * (h * 0.20f)
        if (i == 0) path2.moveTo(x, y) else path2.lineTo(x, y)
    }
    drawPath(
        path = path2,
        color = color.copy(alpha = 0.55f),
        style = Stroke(width = strokeW * 0.85f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

private fun DrawScope.drawDelayIcon(w: Float, h: Float, color: Color, strokeW: Float) {
    // Decaying echo pulses (4 bars with decreasing height and alpha)
    val pulseX = listOf(w * 0.20f, w * 0.40f, w * 0.60f, w * 0.80f)
    val pulseH = listOf(h * 0.70f, h * 0.52f, h * 0.36f, h * 0.22f)
    val pulseAlpha = listOf(1.0f, 0.75f, 0.50f, 0.30f)

    for (i in pulseX.indices) {
        val x = pulseX[i]
        val pH = pulseH[i]
        val top = h * 0.5f - pH * 0.5f
        val bottom = h * 0.5f + pH * 0.5f
        drawLine(
            color = color.copy(alpha = pulseAlpha[i]),
            start = Offset(x, top),
            end = Offset(x, bottom),
            strokeWidth = strokeW * 1.1f,
            cap = StrokeCap.Round
        )
    }

    // Delay echo feedback line at bottom
    drawLine(
        color = color.copy(alpha = 0.4f),
        start = Offset(w * 0.15f, h * 0.88f),
        end = Offset(w * 0.85f, h * 0.88f),
        strokeWidth = strokeW * 0.6f,
        pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f), 0f)
    )
}

private fun DrawScope.drawReverbIcon(w: Float, h: Float, color: Color, strokeW: Float) {
    // Isometric 3D Ambience Room Cube
    val cx = w * 0.5f
    val cy = h * 0.5f
    val rw = w * 0.35f
    val rh = h * 0.20f
    val ch = h * 0.32f

    // Top diamond
    val topDiamond = Path().apply {
        moveTo(cx, cy - ch)
        lineTo(cx + rw, cy - ch + rh)
        lineTo(cx, cy - ch + rh * 2f)
        lineTo(cx - rw, cy - ch + rh * 2f)
        close()
    }
    drawPath(path = topDiamond, color = color.copy(alpha = 0.2f), style = Fill)
    drawPath(path = topDiamond, color = color, style = Stroke(width = strokeW * 0.8f))

    // Vertical corner ribs
    drawLine(
        color = color,
        start = Offset(cx - rw, cy - ch + rh * 2f),
        end = Offset(cx - rw, cy + rh),
        strokeWidth = strokeW * 0.8f
    )
    drawLine(
        color = color,
        start = Offset(cx, cy - ch + rh * 2f),
        end = Offset(cx, cy + rh * 2f),
        strokeWidth = strokeW * 0.8f
    )
    drawLine(
        color = color,
        start = Offset(cx + rw, cy - ch + rh),
        end = Offset(cx + rw, cy),
        strokeWidth = strokeW * 0.8f
    )

    // Bottom V
    val bottomV = Path().apply {
        moveTo(cx - rw, cy + rh)
        lineTo(cx, cy + rh * 2f)
        lineTo(cx + rw, cy)
    }
    drawPath(path = bottomV, color = color, style = Stroke(width = strokeW * 0.8f))

    // Acoustic sound diffuse sparkle inside
    drawCircle(color = color, radius = strokeW * 0.7f, center = Offset(cx, cy + rh * 0.5f))
}

private fun DrawScope.drawEmptyIcon(w: Float, h: Float, color: Color, strokeW: Float) {
    // Dashed rounded frame
    val left = w * 0.12f
    val top = h * 0.12f
    val width = w * 0.76f
    val height = h * 0.76f

    drawRoundRect(
        color = color.copy(alpha = 0.6f),
        topLeft = Offset(left, top),
        size = Size(width, height),
        cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
        style = Stroke(
            width = strokeW,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f), 0f)
        )
    )

    // Center '+' sign
    val crossLen = w * 0.20f
    drawLine(
        color = color,
        start = Offset(w * 0.5f - crossLen, h * 0.5f),
        end = Offset(w * 0.5f + crossLen, h * 0.5f),
        strokeWidth = strokeW * 1.1f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = color,
        start = Offset(w * 0.5f, h * 0.5f - crossLen),
        end = Offset(w * 0.5f, h * 0.5f + crossLen),
        strokeWidth = strokeW * 1.1f,
        cap = StrokeCap.Round
    )
}

private data class RectF(val left: Float, val top: Float, val right: Float, val bottom: Float) {
    val width: Float get() = right - left
    val height: Float get() = bottom - top
}
