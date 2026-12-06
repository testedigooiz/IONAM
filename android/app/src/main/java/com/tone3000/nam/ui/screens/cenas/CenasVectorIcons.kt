package com.tone3000.nam.ui.screens.cenas

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import com.tone3000.nam.model.CabSpeakerLayout
import com.tone3000.nam.model.DspEffectKind
import com.tone3000.nam.model.GearType

@Composable
fun StompBoxIcon(modifier: Modifier = Modifier, tint: Color = Color(0xFF0A84FF)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawRoundRect(
            color = tint,
            topLeft = Offset(0.20f * w, 0.04f * h),
            size = Size(0.60f * w, 0.92f * h),
            cornerRadius = CornerRadius(0.09f * w, 0.09f * w),
            style = Stroke(width = 0.07f * w)
        )
        drawRoundRect(
            color = tint,
            topLeft = Offset(0.05f * w, 0.47f * h),
            size = Size(0.15f * w, 0.10f * h),
            cornerRadius = CornerRadius(0.05f * h, 0.05f * h),
            style = Stroke(width = 0.05f * w)
        )
        drawRoundRect(
            color = tint,
            topLeft = Offset(0.80f * w, 0.47f * h),
            size = Size(0.15f * w, 0.10f * h),
            cornerRadius = CornerRadius(0.05f * h, 0.05f * h),
            style = Stroke(width = 0.05f * w)
        )
        drawCircle(
            color = tint,
            radius = 0.025f * w,
            center = Offset(0.08f * w, 0.52f * h),
            style = Stroke(width = 0.035f * w)
        )
        drawCircle(
            color = tint,
            radius = 0.025f * w,
            center = Offset(0.92f * w, 0.52f * h),
            style = Stroke(width = 0.035f * w)
        )
        listOf(
            Offset(0.35f * w, 0.23f * h),
            Offset(0.65f * w, 0.23f * h),
            Offset(0.50f * w, 0.40f * h)
        ).forEach { center ->
            drawCircle(
                color = tint,
                radius = 0.055f * w,
                center = center,
                style = Stroke(width = 0.045f * w)
            )
            drawLine(
                color = tint,
                start = Offset(center.x, center.y),
                end = Offset(center.x + 0.02f * w, center.y - 0.03f * h),
                strokeWidth = 0.04f * w,
                cap = StrokeCap.Round
            )
        }
        drawCircle(color = tint, radius = 0.03f * w, center = Offset(0.30f * w, 0.69f * h))
        drawCircle(color = tint, radius = 0.03f * w, center = Offset(0.30f * w, 0.77f * h))
        val switchCenter = Offset(0.50f * w, 0.75f * h)
        drawCircle(
            color = tint,
            radius = 0.075f * w,
            center = switchCenter,
            style = Stroke(width = 0.06f * w)
        )
        drawCircle(
            color = tint,
            radius = 0.04f * w,
            center = switchCenter,
            style = Stroke(width = 0.04f * w)
        )
    }
}

@Composable
fun ProCoRatIcon(modifier: Modifier = Modifier, tint: Color = Color(0xFF14120E)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawRoundRect(
            color = tint,
            topLeft = Offset(0.14f * w, 0.06f * h),
            size = Size(0.72f * w, 0.88f * h),
            cornerRadius = CornerRadius(0.11f * w, 0.11f * w),
            style = Stroke(width = 0.08f * w)
        )
        drawCircle(color = tint, radius = 0.055f * w, center = Offset(0.30f * w, 0.24f * h))
        drawCircle(color = tint, radius = 0.055f * w, center = Offset(0.50f * w, 0.24f * h))
        drawCircle(color = tint, radius = 0.055f * w, center = Offset(0.70f * w, 0.24f * h))
        drawRect(
            color = tint,
            topLeft = Offset(0.24f * w, 0.36f * h),
            size = Size(0.52f * w, 0.22f * h),
            style = Stroke(width = 0.065f * w)
        )
        drawCircle(
            color = tint,
            radius = 0.09f * w,
            center = Offset(0.50f * w, 0.74f * h),
            style = Stroke(width = 0.065f * w)
        )
        drawCircle(color = tint, radius = 0.032f * w, center = Offset(0.50f * w, 0.74f * h))
    }
}

@Composable
fun ComboAmpIcon(modifier: Modifier = Modifier, tint: Color = Color(0xFF0D1117)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawRoundRect(
            color = tint,
            topLeft = Offset(0.083f * w, 0.104f * h),
            size = Size(0.834f * w, 0.792f * h),
            cornerRadius = CornerRadius(0.09f * w, 0.09f * w),
            style = Stroke(width = 0.08f * w)
        )
        drawLine(
            color = tint,
            start = Offset(0.116f * w, 0.342f * h),
            end = Offset(0.884f * w, 0.342f * h),
            strokeWidth = 0.067f * h
        )
        val knobXs = listOf(0.242f, 0.379f, 0.517f, 0.654f)
        knobXs.forEach { kx ->
            drawCircle(color = tint, radius = 0.044f * w, center = Offset(kx * w, 0.223f * h))
        }
        drawRoundRect(
            color = tint,
            topLeft = Offset(0.75f * w, 0.183f * h),
            size = Size(0.075f * w, 0.079f * h),
            cornerRadius = CornerRadius(0.017f * w, 0.017f * w)
        )
        val speakerCenter = Offset(0.50f * w, 0.617f * h)
        drawCircle(
            color = tint,
            radius = 0.208f * w,
            center = speakerCenter,
            style = Stroke(width = 0.07f * w)
        )
        drawCircle(
            color = tint,
            radius = 0.121f * w,
            center = speakerCenter,
            style = Stroke(width = 0.042f * w)
        )
        drawCircle(color = tint, radius = 0.058f * w, center = speakerCenter)
    }
}

@Composable
fun HeadAmpIcon(modifier: Modifier = Modifier, tint: Color = Color(0xFFFFB300)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawRoundRect(
            color = tint,
            topLeft = Offset(0.35f * w, 0.05f * h),
            size = Size(0.30f * w, 0.13f * h),
            cornerRadius = CornerRadius(0.04f * w, 0.04f * w),
            style = Stroke(width = 0.08f * h)
        )
        drawRoundRect(
            color = tint,
            topLeft = Offset(0.06f * w, 0.18f * h),
            size = Size(0.88f * w, 0.72f * h),
            cornerRadius = CornerRadius(0.08f * w, 0.08f * w),
            style = Stroke(width = 0.08f * h)
        )
        drawLine(
            color = tint,
            start = Offset(0.06f * w, 0.56f * h),
            end = Offset(0.94f * w, 0.56f * h),
            strokeWidth = 0.04f * h
        )
        val hStep = (0.82f * w - 0.18f * w) / 5f
        for (i in 0..5) {
            drawCircle(color = tint, radius = 0.028f * w, center = Offset(0.18f * w + i * hStep, 0.72f * h))
        }
    }
}

@Composable
fun CabSpeaker4x12Icon(
    modifier: Modifier = Modifier,
    tint: Color = Color(0xFFE11D48),
    speakerLayout: CabSpeakerLayout? = CabSpeakerLayout.TWO_X_TWO
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawRect(color = tint, topLeft = Offset(0.16f * w, 0.90f * h), size = Size(0.12f * w, 0.08f * h))
        drawRect(color = tint, topLeft = Offset(0.72f * w, 0.90f * h), size = Size(0.12f * w, 0.08f * h))
        drawRoundRect(
            color = tint,
            topLeft = Offset(0.10f * w, 0.06f * h),
            size = Size(0.80f * w, 0.84f * h),
            cornerRadius = CornerRadius(0.06f * w, 0.06f * w),
            style = Stroke(width = 0.08f * w)
        )
        when (speakerLayout ?: CabSpeakerLayout.TWO_X_TWO) {
            CabSpeakerLayout.ONE_X_ONE -> {
                val c = Offset(0.50f * w, 0.48f * h)
                drawCircle(color = tint, radius = 0.22f * w, center = c, style = Stroke(width = 0.065f * w))
                drawCircle(color = tint, radius = 0.07f * w, center = c)
            }
            CabSpeakerLayout.ONE_X_TWO -> {
                val centers = listOf(
                    Offset(0.34f * w, 0.48f * h),
                    Offset(0.66f * w, 0.48f * h)
                )
                centers.forEach { c ->
                    drawCircle(color = tint, radius = 0.12f * w, center = c, style = Stroke(width = 0.055f * w))
                    drawCircle(color = tint, radius = 0.04f * w, center = c)
                }
            }
            CabSpeakerLayout.TWO_X_ONE -> {
                val centers = listOf(
                    Offset(0.50f * w, 0.32f * h),
                    Offset(0.50f * w, 0.65f * h)
                )
                centers.forEach { c ->
                    drawCircle(color = tint, radius = 0.12f * w, center = c, style = Stroke(width = 0.055f * w))
                    drawCircle(color = tint, radius = 0.04f * w, center = c)
                }
            }
            CabSpeakerLayout.TWO_X_TWO -> {
                val centers = listOf(
                    Offset(0.34f * w, 0.32f * h),
                    Offset(0.66f * w, 0.32f * h),
                    Offset(0.34f * w, 0.65f * h),
                    Offset(0.66f * w, 0.65f * h)
                )
                centers.forEach { c ->
                    drawCircle(color = tint, radius = 0.115f * w, center = c, style = Stroke(width = 0.055f * w))
                    drawCircle(color = tint, radius = 0.035f * w, center = c)
                }
            }
        }
    }
}

@Composable
fun RigStackIcon(modifier: Modifier = Modifier, tint: Color = Color(0xFF10B981)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawRoundRect(
            color = tint,
            topLeft = Offset(0.18f * w, 0.10f * h),
            size = Size(0.64f * w, 0.34f * h),
            cornerRadius = CornerRadius(0.05f * w, 0.05f * w),
            style = Stroke(width = 0.07f * w)
        )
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
fun WhammyIcon(modifier: Modifier = Modifier, tint: Color = Color(0xFF818CF8)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawRoundRect(
            color = tint,
            topLeft = Offset(0.167f * w, 0.125f * h),
            size = Size(0.667f * w, 0.75f * h),
            cornerRadius = CornerRadius(0.10f * w, 0.10f * w),
            style = Stroke(width = 0.071f * w)
        )
        drawCircle(color = tint, radius = 0.046f * w, center = Offset(0.50f * w, 0.242f * h))
        val chevron = Path().apply {
            moveTo(0.333f * w, 0.583f * h)
            lineTo(0.50f * w, 0.354f * h)
            lineTo(0.667f * w, 0.583f * h)
        }
        drawPath(
            path = chevron,
            color = tint,
            style = Stroke(width = 0.075f * w, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawLine(
            color = tint,
            start = Offset(0.375f * w, 0.729f * h),
            end = Offset(0.625f * w, 0.729f * h),
            strokeWidth = 0.075f * w,
            cap = StrokeCap.Round
        )
    }
}

@Composable
fun OctaverIcon(modifier: Modifier = Modifier, tint: Color = Color(0xFF5EEAD4)) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawRoundRect(
            color = tint,
            topLeft = Offset(0.167f * w, 0.125f * h),
            size = Size(0.667f * w, 0.75f * h),
            cornerRadius = CornerRadius(0.10f * w, 0.10f * w),
            style = Stroke(width = 0.071f * w)
        )
        drawCircle(color = tint, radius = 0.046f * w, center = Offset(0.383f * w, 0.267f * h))
        drawCircle(color = tint, radius = 0.046f * w, center = Offset(0.617f * w, 0.267f * h))
        val wave = Path().apply {
            moveTo(0.283f * w, 0.604f * h)
            lineTo(0.408f * w, 0.604f * h)
            lineTo(0.408f * w, 0.417f * h)
            lineTo(0.5625f * w, 0.417f * h)
            lineTo(0.5625f * w, 0.6875f * h)
            lineTo(0.717f * w, 0.6875f * h)
        }
        drawPath(
            path = wave,
            color = tint,
            style = Stroke(width = 0.071f * w, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

@Composable
fun CategoryVectorIcon(
    category: CenasCategory,
    tint: Color,
    modifier: Modifier = Modifier,
    cabSpeakerLayout: CabSpeakerLayout? = null,
    gearType: GearType? = null,
    dspKind: DspEffectKind? = null
) {
    when (category) {
        CenasCategory.PEDAL -> if (gearType == GearType.DISTORTION_HIGH_GAIN) {
            ProCoRatIcon(modifier = modifier, tint = tint)
        } else {
            StompBoxIcon(modifier = modifier, tint = tint)
        }
        CenasCategory.AMP -> ComboAmpIcon(modifier = modifier, tint = tint)
        CenasCategory.HEAD -> HeadAmpIcon(modifier = modifier, tint = tint)
        CenasCategory.CAB_IR -> CabSpeaker4x12Icon(
            modifier = modifier,
            tint = tint,
            speakerLayout = cabSpeakerLayout
        )
        CenasCategory.DIGITAL_CHAOS -> DspSlidersIcon(modifier = modifier, tint = tint)
        CenasCategory.DSP -> when (dspKind) {
            DspEffectKind.WHAMMY -> WhammyIcon(modifier = modifier, tint = tint)
            DspEffectKind.OCTAVER -> OctaverIcon(modifier = modifier, tint = tint)
            else -> DspSlidersIcon(modifier = modifier, tint = tint)
        }
    }
}

@Composable
fun HexBoltScrew(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val r = w * 0.46f
        val center = Offset(w * 0.5f, h * 0.5f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF6B7280), Color(0xFF374151), Color(0xFF1F2937)),
                center = center,
                radius = r
            ),
            radius = r,
            center = center
        )
        drawCircle(
            color = Color(0xFF64748B),
            radius = r,
            center = center,
            style = Stroke(width = 0.08f * w)
        )
        drawCircle(
            color = Color(0xFF111827),
            radius = r * 0.50f,
            center = center
        )
    }
}
