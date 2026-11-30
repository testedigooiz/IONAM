package com.tone3000.nam.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Light-branch skeuomorphic material vocabulary.
 *
 * References translated to materials, not logos:
 * - Fender: ivory anodised faceplates, bakelite chicken-head knobs, silk-screen ink.
 * - Marshall: gold piping, machined hardware, slotted screws, toggle switches.
 * - Soldano: black textured components, deep red jewels, hard panel lines.
 *
 * No declaration here is imported by any dark-branch screen.
 */
object LightMaterials {
    val Ivory = Color(0xFFECEEF5)
    val IvoryShade = Color(0xFFDDE2EC)
    val Cream = Color(0xFFF7F9FD)
    val Tweed = Color(0xFFD7DCE6)
    val Gold = Color(0xFFA7B0C2)
    val GoldDeep = Color(0xFF727D94)
    val GoldBright = Color(0xFFD9E0EC)
    val Bakelite = Color(0xFF20201E)
    val BakeliteLight = Color(0xFF3B3833)
    val Red = Color(0xFFB3261E)
    val RedBright = Color(0xFFE0483C)
    val Ink = Color(0xFF20201E)
    val Graphite = Color(0xFF6E6458)
    val EdgeShadow = Color(0xFFB9BFCF)
    val InsetShadow = Color(0xFFC6CCDA)

    val faceplate: Brush = Brush.verticalGradient(listOf(Cream, Ivory, Ivory, IvoryShade))
    val goldRim: Brush = Brush.verticalGradient(listOf(GoldBright, Gold, GoldDeep, Gold))
    val well: Brush = Brush.verticalGradient(listOf(InsetShadow, Ivory, Cream))
    val bakelite: Brush = Brush.verticalGradient(listOf(BakeliteLight, Bakelite, Color(0xFF0D0C0B)))

    val machinedRim: Brush = goldRim
}

private fun DrawScope.brushedTexture(alpha: Float = 0.05f) {
    val step = 3.dp.toPx()
    var y = step
    while (y < size.height) {
        drawLine(
            color = LightMaterials.GoldDeep.copy(alpha = alpha),
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = 0.5.dp.toPx()
        )
        y += step
    }
}

private fun DrawScope.tweedTexture() {
    val step = 5.dp.toPx()
    var x = step
    while (x < size.width) {
        drawLine(
            color = LightMaterials.GoldDeep.copy(alpha = 0.10f),
            start = Offset(x, 0f),
            end = Offset(x, size.height),
            strokeWidth = 0.6.dp.toPx()
        )
        x += step
    }
    var y = step
    while (y < size.height) {
        drawLine(
            color = LightMaterials.Cream.copy(alpha = 0.45f),
            start = Offset(0f, y),
            end = Offset(size.width, y),
            strokeWidth = 0.6.dp.toPx()
        )
        y += step
    }
}

private fun DrawScope.screwHead(cx: Float, cy: Float, radius: Float, angleDeg: Float) {
    drawCircle(brush = LightMaterials.goldRim, radius = radius, center = Offset(cx, cy))
    drawCircle(
        color = LightMaterials.GoldDeep,
        radius = radius,
        center = Offset(cx, cy),
        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 0.6.dp.toPx())
    )
    val a = Math.toRadians(angleDeg.toDouble())
    val dx = (kotlin.math.cos(a) * radius * 0.62f).toFloat()
    val dy = (kotlin.math.sin(a) * radius * 0.62f).toFloat()
    drawLine(
        color = LightMaterials.GoldDeep,
        start = Offset(cx - dx, cy - dy),
        end = Offset(cx + dx, cy + dy),
        strokeWidth = 1.dp.toPx()
    )
    drawLine(
        color = LightMaterials.Cream.copy(alpha = 0.65f),
        start = Offset(cx - dx, cy - dy + 0.6.dp.toPx()),
        end = Offset(cx + dx, cy + dy + 0.6.dp.toPx()),
        strokeWidth = 0.5.dp.toPx()
    )
}

/** Raised amp faceplate: brushed ivory, gold piping, chamfer and hardware. */
fun Modifier.skeuoFaceplate(
    shape: Shape,
    accentColor: Color,
    elevation: Dp = 3.dp,
    selected: Boolean = false,
    hardware: Boolean = false
): Modifier = this
    .shadow(elevation, shape, ambientColor = Color(0x3D1C150A), spotColor = Color(0x3D1C150A))
    .background(LightMaterials.faceplate, shape)
    .border(
        width = if (selected) 2.dp else 1.dp,
        color = accentColor,
        shape = shape
    )
    .drawBehind {
        brushedTexture(alpha = 0.045f)
        val inset = 2.dp.toPx()
        drawLine(
            color = LightMaterials.GoldBright.copy(alpha = 0.85f),
            start = Offset(inset, inset),
            end = Offset(size.width - inset, inset),
            strokeWidth = 0.8.dp.toPx()
        )
        drawLine(
            color = LightMaterials.GoldDeep.copy(alpha = 0.55f),
            start = Offset(inset, size.height - inset),
            end = Offset(size.width - inset, size.height - inset),
            strokeWidth = 0.8.dp.toPx()
        )
        if (hardware) {
            val r = 3.dp.toPx()
            val pad = 7.dp.toPx()
            screwHead(pad, pad, r, 35f)
            screwHead(size.width - pad, pad, r, -20f)
        }
    }

/** Recessed well with inner shadow at top and bright lower lip. */
fun Modifier.skeuoWell(shape: Shape): Modifier = this
    .background(LightMaterials.well, shape)
    .border(1.dp, LightMaterials.GoldDeep.copy(alpha = 0.65f), shape)
    .drawBehind {
        val stroke = 1.5.dp.toPx()
        drawLine(
            color = LightMaterials.GoldDeep.copy(alpha = 0.45f),
            start = Offset(stroke, stroke),
            end = Offset(size.width - stroke, stroke),
            strokeWidth = stroke
        )
        drawLine(
            color = LightMaterials.Cream.copy(alpha = 0.75f),
            start = Offset(stroke, size.height - stroke),
            end = Offset(size.width - stroke, size.height - stroke),
            strokeWidth = stroke
        )
    }

/** Brushed gold rail with vertical grooves. */
fun Modifier.skeuoRail(): Modifier = this
    .background(LightMaterials.goldRim)
    .drawBehind {
        val step = 4.dp.toPx()
        var x = step
        while (x < size.width) {
            drawLine(
                color = LightMaterials.GoldDeep.copy(alpha = 0.30f),
                start = Offset(x, 0f),
                end = Offset(x, size.height),
                strokeWidth = 0.5.dp.toPx()
            )
            x += step
        }
        drawLine(
            color = LightMaterials.GoldBright.copy(alpha = 0.45f),
            start = Offset(0f, 1.dp.toPx()),
            end = Offset(size.width, 1.dp.toPx()),
            strokeWidth = 0.8.dp.toPx()
        )
    }

/** Tweed-covered module slot. */
fun Modifier.skeuoTweedSlot(shape: Shape): Modifier = this
    .background(LightMaterials.Tweed, shape)
    .border(1.dp, LightMaterials.GoldDeep.copy(alpha = 0.55f), shape)
    .drawBehind { tweedTexture() }

/** Physical toggle: gold bezel with painted face, highlight and bottom shadow. */
fun Modifier.skeuoSwitch(active: Boolean, shape: Shape): Modifier = this
    .background(
        if (active) LightMaterials.goldRim
        else Brush.verticalGradient(listOf(LightMaterials.Cream, LightMaterials.Ivory)),
        shape
    )
    .border(1.dp, if (active) LightMaterials.GoldDeep else LightMaterials.EdgeShadow, shape)
    .drawBehind {
        drawLine(
            color = LightMaterials.Cream.copy(alpha = 0.65f),
            start = Offset(2.dp.toPx(), 1.dp.toPx()),
            end = Offset(size.width - 2.dp.toPx(), 1.dp.toPx()),
            strokeWidth = 0.8.dp.toPx()
        )
        drawLine(
            color = LightMaterials.GoldDeep.copy(alpha = 0.35f),
            start = Offset(2.dp.toPx(), size.height - 1.dp.toPx()),
            end = Offset(size.width - 2.dp.toPx(), size.height - 1.dp.toPx()),
            strokeWidth = 0.8.dp.toPx()
        )
    }

/** Red jewel LED with radial depth and soft halo. */
fun Modifier.skeuoLed(on: Boolean): Modifier = this.drawBehind {
    val r = size.minDimension * 0.5f
    val c = center
    drawCircle(
        brush = Brush.radialGradient(
            colors = if (on) listOf(LightMaterials.RedBright, LightMaterials.Red, Color(0xFF5A0F0A))
                     else listOf(LightMaterials.EdgeShadow, LightMaterials.Graphite),
            center = Offset(c.x - r * 0.3f, c.y - r * 0.3f),
            radius = r * 1.2f
        ),
        radius = r,
        center = c
    )
    drawCircle(
        color = LightMaterials.GoldDeep,
        radius = r,
        center = c,
        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 0.8.dp.toPx())
    )
    drawCircle(
        color = LightMaterials.Cream.copy(alpha = 0.55f),
        radius = r * 0.22f,
        center = Offset(c.x - r * 0.28f, c.y - r * 0.28f)
    )
}

/** Slotted gold screw head for faceplate hardware. */
@Composable
fun SkeuoScrew(modifier: Modifier = Modifier, slotAngle: Float = 35f) {
    Box(
        modifier = modifier
            .size(8.dp)
            .drawBehind { screwHead(center.x, center.y, size.minDimension * 0.45f, slotAngle) },
        contentAlignment = Alignment.Center
    ) { }
}
