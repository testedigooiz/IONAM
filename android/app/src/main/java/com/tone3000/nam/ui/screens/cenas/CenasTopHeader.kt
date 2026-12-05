package com.tone3000.nam.ui.screens.cenas

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tone3000.nam.model.LATENCY_WARNING_THRESHOLD_MS
import com.tone3000.nam.model.RigScene
import com.tone3000.nam.model.TARGET_PRESET_LATENCY_MS
import com.tone3000.nam.model.TelemetrySnapshot
import java.util.Locale

@Composable
fun CenasTopHeader(
    tokens: CenasPaletteTokens,
    activeScene: RigScene,
    canDeleteScene: Boolean,
    isEn: Boolean = false,
    activeModuleCount: Int,
    engineRunning: Boolean,
    ecoModeEnabled: Boolean,
    telemetry: TelemetrySnapshot,
    onToggleEcoMode: ((Boolean) -> Unit)?,
    onRequestRenameScene: () -> Unit,
    onRequestDeleteScene: () -> Unit,
    onToggleTemplates: () -> Unit,
    onSaveScene: () -> Unit
) {
    val isHighLatency = engineRunning && telemetry.latencyMs >= LATENCY_WARNING_THRESHOLD_MS
    val isWarnLatency = engineRunning && telemetry.latencyMs >= TARGET_PRESET_LATENCY_MS
    val latencyColor = when {
        !engineRunning -> tokens.textSecondary
        isHighLatency -> Color(0xFFF43F5E)
        isWarnLatency -> Color(0xFFF59E0B)
        else -> Color(0xFF10B981)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(42.dp)
            .background(Color(0xFF10141A))
            .border(width = 1.dp, color = Color(0xFF222936))
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Active Scene Name & Quick Rename/Delete Actions (switching lives in global top bar)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = activeScene.name,
                color = tokens.textPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 155.dp)
            )
            Text(
                text = "SUB ${activeScene.activeSubScene.ifBlank { "A" }}",
                color = tokens.textSecondary,
                fontSize = 9.5.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false
            )
            Box(
                modifier = Modifier
                    .height(26.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFF161B23))
                    .border(1.dp, Color(0xFF2A3342), RoundedCornerShape(6.dp))
                    .clickable { onRequestRenameScene() }
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isEn) "Rename" else "Renomear",
                    color = tokens.textPrimary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false
                )
            }
            if (canDeleteScene) {
                Box(
                    modifier = Modifier
                        .height(26.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF161B23))
                        .border(1.dp, Color(0xFF2A3342), RoundedCornerShape(6.dp))
                        .clickable { onRequestDeleteScene() }
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isEn) "Delete" else "Excluir",
                        color = Color(0xFFF87171),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        // Clean inline metadata (Zero-Pill style)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = if (isEn) {
                    "$activeModuleCount blocks · Target ≤ ${TARGET_PRESET_LATENCY_MS.toInt()} ms ·"
                } else {
                    "$activeModuleCount blocos · Meta ≤ ${TARGET_PRESET_LATENCY_MS.toInt()} ms ·"
                },
                color = tokens.textSecondary,
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
                softWrap = false
            )
            Text(
                text = if (!engineRunning) {
                    "Standby"
                } else {
                    String.format(
                        Locale.US,
                        if (isHighLatency) "%.1f ms ⚠" else "%.1f ms",
                        telemetry.latencyMs
                    )
                },
                color = latencyColor,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
                softWrap = false
            )
            if ((engineRunning || ecoModeEnabled) && onToggleEcoMode != null) {
                Box(
                    modifier = Modifier
                        .height(22.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (ecoModeEnabled) Color.White else Color(0xFF181E27))
                        .border(
                            1.dp,
                            if (ecoModeEnabled) Color.White else Color(0xFF2E3847),
                            RoundedCornerShape(4.dp)
                        )
                        .clickable { onToggleEcoMode(!ecoModeEnabled) }
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (ecoModeEnabled) "ECO ON" else "ECO",
                        color = if (ecoModeEnabled) Color(0xFF0B0D10) else tokens.textSecondary,
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // Quick Templates trigger
        Box(
            modifier = Modifier
                .height(30.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF161B23))
                .border(1.dp, Color(0xFF2A3342), RoundedCornerShape(6.dp))
                .clickable { onToggleTemplates() }
                .padding(horizontal = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "Templates",
                color = tokens.textPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false
            )
        }

        // Save primary CTA
        val isDirty = activeScene.isDirty
        Box(
            modifier = Modifier
                .height(30.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(if (isDirty) Color.White else Color(0xFF181E27))
                .border(
                    1.dp,
                    if (isDirty) Color.White else Color(0xFF2E3847),
                    RoundedCornerShape(6.dp)
                )
                .clickable { onSaveScene() }
                .padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (isDirty) {
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF0B0D10))
                    )
                }
                Text(
                    text = if (isEn) "Save" else "Salvar",
                    color = if (isDirty) Color(0xFF0B0D10) else tokens.textPrimary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}
