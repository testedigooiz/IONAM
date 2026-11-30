package com.tone3000.nam.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tone3000.nam.model.GearType
import kotlin.math.cos
import kotlin.math.sin

private val PedalInk = Color(0xFF20242C)
private val PedalPointer = Color(0xFFF5F7FC)

private fun knobLabels(type: GearType): List<String> = when (type) {
    GearType.NOISE_GATE -> listOf("THRESH", "RANGE", "LEVEL")
    GearType.COMPRESSOR -> listOf("THRESH", "RATIO", "LEVEL")
    GearType.PRE_AMP -> listOf("GAIN", "TONE", "LEVEL")
    GearType.OVERDRIVE -> listOf("LEVEL", "TONE", "DRIVE")
    GearType.DISTORTION -> listOf("LEVEL", "TONE", "DIST")
    GearType.FUZZ -> listOf("VOL", "TONE", "FUZZ")
    GearType.REVERB -> listOf("DECAY", "TONE", "MIX")
    GearType.DELAY -> listOf("TIME", "FBK", "MIX")
    GearType.CHORUS -> listOf("RATE", "DEPTH", "MIX")
    GearType.HIGH_GAIN -> listOf("GAIN", "TONE", "MASTER")
    else -> listOf("LEVEL", "TONE", "GAIN")
}

/**
 * Light-branch only. A real pedal/amp face, not a colour strip.
 * Category colour stays on the border and knob rings; the type defines the faceplate.
 */
@Composable
fun GearSkinLight(
    gearType: GearType,
    categoryColor: Color,
    modelName: String,
    isBypassed: Boolean,
    onToggleBypass: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val face = Color(gearType.faceplate)
    val ink = Color(gearType.ink)
    val faceHeight = if (compact) 72.dp else 112.dp

    when (gearType.kind) {
        "amp" -> AmpFace(
            modifier = modifier.fillMaxWidth().height(faceHeight),
            face = face, ink = ink, categoryColor = categoryColor,
            modelName = modelName, compact = compact
        )
        "cab" -> CabinetFace(
            modifier = modifier.fillMaxWidth().height(faceHeight),
            categoryColor = categoryColor, modelName = modelName, compact = compact
        )
        else -> PedalFace(
            modifier = modifier.fillMaxWidth().height(faceHeight),
            face = face, ink = ink, categoryColor = categoryColor,
            modelName = modelName, type = gearType,
            isBypassed = isBypassed, onToggleBypass = onToggleBypass,
            compact = compact
        )
    }
}

@Composable
private fun PedalFace(
    modifier: Modifier,
    face: Color,
    ink: Color,
    categoryColor: Color,
    modelName: String,
    type: GearType,
    isBypassed: Boolean,
    onToggleBypass: () -> Unit,
    compact: Boolean
) {
    val knobSize: Dp = if (compact) 26.dp else 38.dp
    val labelSize = if (compact) 7.sp else 9.sp

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(5.dp))
            .background(face)
            .border(1.dp, categoryColor.copy(alpha = 0.75f), RoundedCornerShape(5.dp))
            .drawBehind {
                val inset = 3.dp.toPx()
                drawLine(
                    color = Color.White.copy(alpha = 0.35f),
                    start = Offset(inset, inset),
                    end = Offset(size.width - inset, inset),
                    strokeWidth = 1.dp.toPx()
                )
                drawLine(
                    color = Color.Black.copy(alpha = 0.25f),
                    start = Offset(inset, size.height - inset),
                    end = Offset(size.width - inset, size.height - inset),
                    strokeWidth = 1.dp.toPx()
                )
                val jackR = size.height * 0.09f
                val cy = size.height * 0.52f
                listOf(jackR * 1.6f, size.width - jackR * 1.6f).forEach { cx ->
                    drawCircle(
                        color = Color(0xFFB8BCC4),
                        radius = jackR,
                        center = Offset(cx, cy),
                        style = Stroke(width = 2.dp.toPx())
                    )
                    drawCircle(color = Color(0xFF1B1E24), radius = jackR * 0.55f, center = Offset(cx, cy))
                }
            }
            .padding(horizontal = if (compact) 16.dp else 22.dp, vertical = 4.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = type.label.uppercase(),
                color = ink,
                fontSize = labelSize,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
                softWrap = false
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                knobLabels(type).forEachIndexed { index, label ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        KnobFace(
                            size = knobSize,
                            categoryColor = categoryColor,
                            angle = -35f + index * 34f
                        )
                        Text(
                            text = label,
                            color = ink,
                            fontSize = labelSize,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!compact) {
                    Text(
                        text = modelName,
                        color = ink.copy(alpha = 0.8f),
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(6.dp))
                }
                Box(
                    modifier = Modifier
                        .size(if (compact) 18.dp else 24.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFC9CDD6))
                        .border(2.dp, Color(0xFF5E6678), CircleShape)
                        .clickable { onToggleBypass() },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        Modifier
                            .size(if (compact) 8.dp else 10.dp)
                            .clip(CircleShape)
                            .background(if (isBypassed) Color(0xFF7A7F8A) else Color(0xFFB3261E))
                    )
                }
            }
        }
    }
}

@Composable
private fun KnobFace(size: Dp, categoryColor: Color, angle: Float) {
    Canvas(modifier = Modifier.size(size)) {
        val stroke = size.toPx() * 0.075f
        val inset = stroke * 1.3f
        val arcSize = androidx.compose.ui.geometry.Size(size.toPx() - inset * 2f, size.toPx() - inset * 2f)
        drawArc(
            color = Color(0x66FFFFFF),
            startAngle = 135f,
            sweepAngle = 270f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        drawArc(
            color = categoryColor,
            startAngle = 135f,
            sweepAngle = 200f,
            useCenter = false,
            topLeft = Offset(inset, inset),
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
        val r = size.toPx() * 0.33f
        val c = Offset(size.toPx() / 2f, size.toPx() / 2f)
        for (i in 0..6) {
            val a = Math.toRadians((135f + i * 45f).toDouble())
            drawLine(
                color = Color(0x99FFFFFF),
                start = Offset(c.x + (r * 1.45f * cos(a)).toFloat(), c.y + (r * 1.45f * sin(a)).toFloat()),
                end = Offset(c.x + (r * 1.7f * cos(a)).toFloat(), c.y + (r * 1.7f * sin(a)).toFloat()),
                strokeWidth = 1.dp.toPx()
            )
        }
        drawCircle(color = PedalInk, radius = r, center = c)
        drawCircle(color = categoryColor, radius = r, center = c, style = Stroke(width = 2.dp.toPx()))
        val a = Math.toRadians(angle.toDouble())
        drawLine(
            color = PedalPointer,
            start = c,
            end = Offset(c.x + (r * 0.8f * cos(a)).toFloat(), c.y + (r * 0.8f * sin(a)).toFloat()),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun AmpFace(
    modifier: Modifier,
    face: Color,
    ink: Color,
    categoryColor: Color,
    modelName: String,
    compact: Boolean
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(face)
            .border(1.dp, categoryColor.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "IONAM AMPLIFIERS",
            color = ink.copy(alpha = 0.9f),
            fontSize = if (compact) 8.sp else 9.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Serif,
            maxLines = 1,
            softWrap = false
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf("GAIN", "BASS", "MID", "TREBLE", "MASTER").forEachIndexed { i, label ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    KnobFace(
                        size = if (compact) 24.dp else 30.dp,
                        categoryColor = categoryColor,
                        angle = -40f + i * 20f
                    )
                    if (!compact) {
                        Text(
                            text = label,
                            color = ink,
                            fontSize = 8.sp,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }
        Box(
            Modifier
                .fillMaxWidth()
                .height(if (compact) 16.dp else 24.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Color(0xFF8A8F9C))
                .drawBehind {
                    for (x in 0..size.width.toInt() step 5) {
                        drawLine(
                            color = Color(0xFF2A2E38).copy(alpha = 0.35f),
                            start = Offset(x.toFloat(), 0f),
                            end = Offset(x.toFloat(), size.height),
                            strokeWidth = 1f
                        )
                    }
                }
        )
        Text(
            text = modelName,
            color = ink.copy(alpha = 0.8f),
            fontSize = 8.sp,
            fontFamily = FontFamily.Monospace,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CabinetFace(modifier: Modifier, categoryColor: Color, modelName: String, compact: Boolean) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xFF252930))
            .border(1.dp, categoryColor.copy(alpha = 0.7f), RoundedCornerShape(4.dp))
            .padding(4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Canvas(
            Modifier
                .fillMaxWidth()
                .weight(1f)
        ) {
            val r = size.height * 0.36f
            listOf(size.width * 0.3f, size.width * 0.7f).forEach { cx ->
                drawCircle(color = Color(0xB3DDE2EC), radius = r, center = Offset(cx, center.y), style = Stroke(width = 2.dp.toPx()))
                drawCircle(color = Color(0x33DDE2EC), radius = r * 0.35f, center = Offset(cx, center.y))
            }
        }
        Text(
            text = modelName,
            color = Color(0xFFDDE2EC),
            fontSize = if (compact) 8.sp else 9.sp,
            fontFamily = FontFamily.Monospace,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}
