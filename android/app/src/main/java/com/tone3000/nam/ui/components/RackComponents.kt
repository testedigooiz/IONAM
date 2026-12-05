package com.tone3000.nam.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import com.tone3000.nam.ui.theme.LocalCordexPalette
import java.util.Locale

enum class RackFaceplateStyle {
    CARBON,
    TITANIUM,
    GRAPHITE
}

/**
 * Tactile mechanical "Spring Lift" animation on press/release (OS #24 / #25).
 * On press: sinks subtly (scale = 0.985f, translationY = +1.5dp).
 * On release: elastic spring lift (-2dp overshoot returning smoothly to 0dp).
 * Runs purely on the UI thread with zero impact on the native audio thread.
 */
fun Modifier.tactileMechanicalPress(
    enabled: Boolean = true,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    var wasPressed by remember { mutableStateOf(false) }
    val density = LocalDensity.current
    val pressOffsetPx = with(density) { 1.5.dp.toPx() }
    val liftOvershootPx = with(density) { -2.0.dp.toPx() }

    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.985f else 1.0f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 480f),
        label = "mechScale"
    )
    val transY = remember { Animatable(0f) }

    LaunchedEffect(pressed) {
        if (pressed) {
            wasPressed = true
            transY.animateTo(
                targetValue = pressOffsetPx,
                animationSpec = spring(dampingRatio = 0.7f, stiffness = 600f)
            )
        } else if (wasPressed) {
            wasPressed = false
            transY.animateTo(
                targetValue = liftOvershootPx,
                animationSpec = spring(dampingRatio = 0.55f, stiffness = 520f)
            )
            transY.animateTo(
                targetValue = 0f,
                animationSpec = spring(dampingRatio = 0.55f, stiffness = 480f)
            )
        }
    }

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
            translationY = transY.value
        }
        .clickable(
            enabled = enabled,
            interactionSource = interactionSource,
            indication = null,
            onClick = onClick
        )
}

/**
 * Reusable metallic rack faceplate container with top chamfer highlight & 4 corner micro-screws
 * driven strictly by LocalCordexPalette (OS #25 Section 2).
 */
@Composable
fun RackFaceplateContainer(
    modifier: Modifier = Modifier,
    useOliveOrAmpPlate: Boolean = true,
    contentPadding: Dp = 12.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalCordexPalette.current
    val bgBrush = if (useOliveOrAmpPlate) {
        Brush.verticalGradient(listOf(palette.faceplateStart, palette.faceplateEnd))
    } else {
        Brush.verticalGradient(listOf(palette.cardBg, palette.chassisBg))
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(bgBrush)
            .border(1.5.dp, palette.faceplateBorder, RoundedCornerShape(10.dp))
            .drawWithContent {
                drawContent()
                // Filete superior (chanfro metálico)
                drawLine(
                    color = palette.chamferHighlight.copy(alpha = 0.75f),
                    start = Offset(8.dp.toPx(), 1.dp.toPx()),
                    end = Offset(size.width - 8.dp.toPx(), 1.dp.toPx()),
                    strokeWidth = 1.dp.toPx()
                )
                // 4 micro-parafusos nos cantos
                val r = 2.2.dp.toPx()
                val inset = 7.dp.toPx()
                val screwColor = palette.faceplateBorder
                listOf(
                    Offset(inset, inset),
                    Offset(size.width - inset, inset),
                    Offset(inset, size.height - inset),
                    Offset(size.width - inset, size.height - inset)
                ).forEach { pt ->
                    drawCircle(color = screwColor, radius = r, center = pt)
                }
            }
            .padding(contentPadding),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content
    )
}

@Composable
fun RackModuleCard(
    style: RackFaceplateStyle = RackFaceplateStyle.CARBON,
    modifier: Modifier = Modifier,
    verticalContentPadding: Dp = 11.dp,
    verticalContentSpacing: Dp = 8.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val cordex = LocalCordexPalette.current
    val (bgBrush, borderColor, bevelColor) = when (style) {
        RackFaceplateStyle.CARBON -> Triple(
            Brush.verticalGradient(listOf(Color(0xFF28313B), Color(0xFF222A33))),
            Color(0xFF4A5768),
            cordex.chamferHighlight
        )
        RackFaceplateStyle.TITANIUM -> Triple(
            Brush.verticalGradient(listOf(Color(0xFF313C48), Color(0xFF27303A))),
            Color(0xFF58677A),
            Color(0xFF7D8FA6)
        )
        RackFaceplateStyle.GRAPHITE -> Triple(
            Brush.verticalGradient(listOf(Color(0xFF28313B), Color(0xFF222A33))),
            Color(0xFF4A5768),
            cordex.chamferHighlight
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(bgBrush)
            .border(1.5.dp, borderColor, RoundedCornerShape(10.dp))
            .drawWithContent {
                drawContent()
                drawLine(
                    color = bevelColor.copy(alpha = 0.75f),
                    start = Offset(8.dp.toPx(), 1.dp.toPx()),
                    end = Offset(size.width - 8.dp.toPx(), 1.dp.toPx()),
                    strokeWidth = 1.dp.toPx()
                )
                val r = 2.2.dp.toPx()
                val inset = 7.dp.toPx()
                listOf(
                    Offset(inset, inset),
                    Offset(size.width - inset, inset),
                    Offset(inset, size.height - inset),
                    Offset(size.width - inset, size.height - inset)
                ).forEach { pt ->
                    drawCircle(color = borderColor, radius = r, center = pt)
                }
            }
            .padding(horizontal = 12.dp, vertical = verticalContentPadding),
        verticalArrangement = Arrangement.spacedBy(verticalContentSpacing),
        content = content
    )
}

/**
 * Technical Olive-Green internal plate (Dark) / Brushed Aluminum Amp Faceplate (Light) for Knob Decks.
 */
@Composable
fun TechPlateBox(
    modifier: Modifier = Modifier,
    contentPadding: Dp = 12.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    RackFaceplateContainer(
        modifier = modifier,
        useOliveOrAmpPlate = true,
        contentPadding = contentPadding,
        content = content
    )
}

/**
 * Recessed OLED hardware readout with level meter and single-line dB value (no wrapping).
 * Always uses dark OLED glass (palette.oledBg #12171D + palette.oledInsetBorder #475569).
 */
@Composable
fun OledReadoutBox(
    label: String,
    deviceName: String,
    levelDbfs: Float,
    accentColor: Color,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val cordex = LocalCordexPalette.current
    val oledAccent = accentColor
    val norm = ((levelDbfs + 72f) / 72f).coerceIn(0f, 1f)
    val levelText = String.format(Locale.US, "%5.1fdB", levelDbfs.coerceAtLeast(-96.0f))

    Surface(
        shape = RoundedCornerShape(6.dp),
        color = cordex.oledBg,
        border = BorderStroke(1.dp, cordex.oledInsetBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        if (compact) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 3.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = label,
                    color = Color(0xFF94A3B8),
                    fontSize = 7.sp,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    text = deviceName,
                    color = oledAccent,
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = levelText,
                    color = Color(0xFFF8FAFC),
                    fontSize = 8.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    maxLines = 1,
                    softWrap = false
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color(0xFF1E293B))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(norm)
                        .height(3.dp)
                        .background(oledAccent)
                )
            }
        }
        } else {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 9.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    color = Color(0xFF94A3B8),
                    fontSize = 8.sp,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    text = deviceName,
                    color = oledAccent,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .width(52.dp)
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(0xFF1E293B))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(norm)
                        .height(6.dp)
                        .background(oledAccent)
                )
            }
                Text(
                text = levelText,
                color = Color(0xFFF8FAFC),
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
                style = TextStyle(fontFeatureSettings = "tnum"),
                    maxLines = 1,
                    softWrap = false
            )
        }
        }
    }
}
