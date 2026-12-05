package com.tone3000.nam.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.tone3000.nam.NativeRigBridge

/**
 * Hardware LED bar meter strictly driven by real dBFS values [-96.0, 0.0].
 * At -96.0 dBFS (silence / stopped), zero segments are illuminated (no fake animation).
 */
@Composable
fun HardwareMeterBar(
    dbfs: Float,
    modifier: Modifier = Modifier,
    height: Dp = 14.dp,
    segments: Int = 24
) {
    val normalized = if (dbfs <= NativeRigBridge.SILENCE_DBFS + 0.01f) {
        0.0f
    } else {
        ((dbfs - (-60.0f)) / 60.0f).coerceIn(0.0f, 1.0f)
    }
    val litCount = (normalized * segments).toInt()

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        val gap = 3.dp.toPx()
        val segWidth = ((size.width - gap * (segments - 1)) / segments).coerceAtLeast(2f)
        for (i in 0 until segments) {
            val isLit = i < litCount
            val ratio = i.toFloat() / segments.toFloat()
            val baseColor = when {
                ratio >= 0.88f -> Color(0xFFF43F5E) // Clip red
                ratio >= 0.70f -> Color(0xFFF59E0B) // Warm amber
                else -> Color(0xFF22FF9E)           // Studio mint
            }
            drawRoundRect(
                color = if (isLit) baseColor else Color(0xFF1E293B),
                topLeft = Offset(x = i * (segWidth + gap), y = 0f),
                size = Size(width = segWidth, height = size.height),
                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
            )
        }
    }
}

@Composable
fun VerticalHardwareMeterBar(
    dbfs: Float,
    modifier: Modifier = Modifier,
    width: Dp = 12.dp,
    segments: Int = 12
) {
    val normalized = if (dbfs <= NativeRigBridge.SILENCE_DBFS + 0.01f) {
        0.0f
    } else {
        ((dbfs - (-60.0f)) / 60.0f).coerceIn(0.0f, 1.0f)
    }
    val litCount = (normalized * segments).toInt()

    Canvas(
        modifier = modifier
            .width(width)
            .fillMaxHeight()
    ) {
        val gap = 2.dp.toPx()
        val segHeight = ((size.height - gap * (segments - 1)) / segments).coerceAtLeast(2f)
        for (i in 0 until segments) {
            val isLit = i < litCount
            val ratio = (i + 1).toFloat() / segments.toFloat()
            val baseColor = when {
                ratio >= 0.88f -> Color(0xFFF43F5E)
                ratio >= 0.70f -> Color(0xFFF59E0B)
                else -> Color(0xFF22FF9E)
            }
            val topY = size.height - (i + 1) * segHeight - i * gap
            drawRoundRect(
                color = if (isLit) baseColor else Color(0xFF1E293B),
                topLeft = Offset(x = 0f, y = topY),
                size = Size(width = size.width, height = segHeight),
                cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
            )
        }
    }
}
