package com.tone3000.nam.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tone3000.nam.NativeRigBridge
import com.tone3000.nam.model.AppLanguage
import com.tone3000.nam.model.LATENCY_WARNING_THRESHOLD_MS
import com.tone3000.nam.model.RigUiState
import com.tone3000.nam.model.SlotBypassState
import com.tone3000.nam.model.TARGET_PRESET_LATENCY_MS
import com.tone3000.nam.model.TelemetrySnapshot
import com.tone3000.nam.ui.components.RackFaceplateContainer
import com.tone3000.nam.ui.components.VerticalHardwareMeterBar
import com.tone3000.nam.ui.screens.cenas.drawHardwareSurfaceStripes
import com.tone3000.nam.ui.screens.cenas.resolveSlotHardwareColors
import com.tone3000.nam.ui.theme.LocalCordexPalette
import com.tone3000.nam.ui.theme.LocalStudioRackPalette
import java.util.Locale

/**
 * Real-time telemetry monitor reading real C++ std::atomic values (~40 Hz).
 * Zero-scroll landscape hardware dashboard.
 */
@Composable
fun MonitorScreen(
    uiState: RigUiState,
    telemetry: TelemetrySnapshot
) {
    val cordex = LocalCordexPalette.current
    val palette = LocalStudioRackPalette.current
    val isEn = uiState.language == AppLanguage.EN_US ||
        (uiState.language == AppLanguage.SYSTEM && !Locale.getDefault().language.equals("pt", ignoreCase = true))

    val ledActive = palette.accentLedActive
    val ledBypass = palette.accentLedBypass

    val isHighLatency = uiState.engineRunning && telemetry.latencyMs >= LATENCY_WARNING_THRESHOLD_MS
    val isWarnLatency = uiState.engineRunning && telemetry.latencyMs >= TARGET_PRESET_LATENCY_MS

    val telemetryHeaderContent: @Composable () -> Unit = {
        RackFaceplateContainer(useOliveOrAmpPlate = false) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isEn) "REAL-TIME TELEMETRY" else "TELEMETRIA REAL-TIME",
                    color = cordex.textPrimary,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = cordex.oledBg,
                    border = BorderStroke(1.dp, if (uiState.engineRunning) Color(0xFF22FF9E) else cordex.oledInsetBorder)
                ) {
                    Text(
                        text = if (uiState.engineRunning) "ONLINE" else "STANDBY",
                        color = if (uiState.engineRunning) Color(0xFF22FF9E) else Color(0xFFF59E0B),
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val latencyColor = when {
                    isHighLatency -> Color(0xFFF43F5E)
                    isWarnLatency -> Color(0xFFF59E0B)
                    uiState.engineRunning -> Color(0xFF22FF9E)
                    else -> Color(0xFF38BDF8)
                }
                OledMetricBox(
                    title = if (isEn) "LATENCY (≤20)" else "LATÊNCIA (≤20)",
                    value = String.format(Locale.US, "%.1f ms", telemetry.latencyMs),
                    valueColor = latencyColor,
                    modifier = Modifier.weight(1f)
                )
                OledMetricBox(
                    title = if (isEn) "DSP LOAD" else "CARGA DSP",
                    value = String.format(Locale.US, "%.1f %%", telemetry.dspLoadPercent),
                    valueColor = if (telemetry.dspLoadPercent > 75f) Color(0xFFF59E0B) else Color(0xFF22FF9E),
                    modifier = Modifier.weight(1f)
                )
                OledMetricBox(
                    title = "xRUNS",
                    value = "${telemetry.xRunCount}",
                    valueColor = if (telemetry.xRunCount > 0) Color(0xFFF43F5E) else Color(0xFFF8FAFC),
                    modifier = Modifier.weight(1f)
                )
            }

            if (isHighLatency) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color(0xFF4C0519),
                    border = BorderStroke(1.dp, Color(0xFFF43F5E)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isEn) {
                            String.format(Locale.US, "⚠ HIGH LATENCY (%.1f ms ≥ 30 ms): perceptible rhythmic lag.", telemetry.latencyMs)
                        } else {
                            String.format(Locale.US, "⚠ LATÊNCIA ALTA (%.1f ms ≥ 30 ms): atraso perceptível na execução.", telemetry.latencyMs)
                        },
                        color = Color(0xFFFFE4E6),
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }

    val masterIoMetersContent: @Composable () -> Unit = {
        RackFaceplateContainer(useOliveOrAmpPlate = false) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (isEn) "MASTER I/O METERS" else "MEDIDORES MASTER I/O",
                        color = cordex.textSecondary,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                    Text(
                        text = if (isEn) "IN vs OUT (dBFS)" else "ENTRADA × SAÍDA (dBFS)",
                        color = cordex.textPrimary,
                        fontSize = 9.5.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = cordex.oledBg,
                    border = BorderStroke(1.dp, cordex.oledInsetBorder)
                ) {
                    Row(
                        modifier = Modifier
                            .height(74.dp)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        VerticalOledMeterCol(
                            label = "IN",
                            dbfs = telemetry.guitarInDbfs,
                            labelColor = Color(0xFF38BDF8)
                        )
                        VerticalOledMeterCol(
                            label = "OUT",
                            dbfs = telemetry.masterOutDbfs,
                            labelColor = Color(0xFF22FF9E)
                        )
                    }
                }
            }
        }
    }

    // Landscape-only zero-scroll compact layout
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(cordex.chassisBg)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(modifier = Modifier.weight(0.58f)) {
                telemetryHeaderContent()
            }
            Box(modifier = Modifier.weight(0.42f)) {
                masterIoMetersContent()
            }
        }

        val activeIndices = uiState.activeScene.slots.indices.toList()
        var monitorPage by remember { mutableIntStateOf(0) }
        val totalMonitorPages = ((activeIndices.size + 7) / 8).coerceAtLeast(1)
        val safeMonitorPage = monitorPage.coerceIn(0, totalMonitorPages - 1)
        val pageIndices = activeIndices.drop(safeMonitorPage * 8).take(8)
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (pageIndices.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = cordex.cardBg,
                    border = BorderStroke(1.dp, cordex.cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isEn) "Empty signal chain. Add modules in SCENES." else "Cadeia vazia. Adicione módulos na aba CENAS.",
                        color = cordex.textSecondary,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    pageIndices.forEach { idx ->
                        val slot = uiState.activeScene.slots.getOrNull(idx)
                        val isEmpty = slot == null || !slot.isOccupied
                        val isActive = slot != null && slot.bypassState == SlotBypassState.ACTIVE && !isEmpty
                        val hw = if (!isEmpty && slot != null) {
                            resolveSlotHardwareColors(slot, uiState.acervoItems)
                        } else null
                        val badgeColor = when {
                            isEmpty -> Color(0xFF475569)
                            isActive -> hw?.accentBorder ?: ledActive
                            else -> ledBypass
                        }
                        val cardColor = hw?.faceplate ?: cordex.cardBg
                        val borderColor = when {
                            hw == null -> cordex.cardBorder
                            isActive -> hw.accentBorder
                            else -> Color(0xFF475569)
                        }
                        val titleInk = hw?.ink ?: cordex.textSecondary
                        val stageIn = telemetry.stageInDbfs.getOrElse(idx) { -96.0f }
                        val stageOut = telemetry.stageOutDbfs.getOrElse(idx) { -96.0f }
                        val slotTitle = when {
                            isEmpty -> "LIVRE"
                            slot?.dspKind != null -> slot.dspKind.label
                            else -> slot?.namGroupTitle ?: slot?.namModelName ?: slot?.moduleType?.displayName ?: ""
                        }

                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = cardColor,
                            border = BorderStroke(1.5.dp, borderColor),
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            Column(modifier = Modifier.fillMaxSize()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .let { mod ->
                                            if (hw != null) mod.drawBehind { drawHardwareSurfaceStripes(hw.gearType) } else mod
                                        }
                                        .padding(horizontal = 6.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "#${idx + 1}",
                                        color = titleInk,
                                        fontSize = 8.5.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(9.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF0B0E14)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(5.dp)
                                                .clip(CircleShape)
                                                .background(badgeColor)
                                        )
                                    }
                                }
                                Text(
                                    text = slotTitle,
                                    color = titleInk,
                                    fontSize = 9.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth()
                                        .background(Color(0xFF0B0E14))
                                        .padding(horizontal = 6.dp, vertical = 5.dp),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    VerticalOledMeterCol(
                                        label = "IN",
                                        dbfs = stageIn,
                                        labelColor = Color(0xFF38BDF8)
                                    )
                                    VerticalOledMeterCol(
                                        label = "OUT",
                                        dbfs = stageOut,
                                        labelColor = Color(0xFF22FF9E)
                                    )
                                }
                            }
                        }
                    }
                }
            }
            if (activeIndices.size > 8) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "◀",
                        color = if (safeMonitorPage > 0) cordex.textPrimary else Color(0xFF475569),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clickable(enabled = safeMonitorPage > 0) {
                                monitorPage = (safeMonitorPage - 1).coerceAtLeast(0)
                            }
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                    Text(
                        text = "ESTÁGIOS ${safeMonitorPage + 1} / $totalMonitorPages",
                        color = cordex.textSecondary,
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace
                    )
                    Text(
                        text = "▶",
                        color = if (safeMonitorPage < totalMonitorPages - 1) cordex.textPrimary else Color(0xFF475569),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .clickable(enabled = safeMonitorPage < totalMonitorPages - 1) {
                                monitorPage = (safeMonitorPage + 1).coerceAtMost(totalMonitorPages - 1)
                            }
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun OledMetricBox(
    title: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    val cordex = LocalCordexPalette.current
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = cordex.oledBg,
        border = BorderStroke(1.dp, cordex.oledInsetBorder),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                color = Color(0xFF94A3B8),
                fontSize = 9.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                softWrap = false
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                color = valueColor,
                fontSize = 14.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                style = TextStyle(fontFeatureSettings = "tnum"),
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun VerticalOledMeterCol(
    label: String,
    dbfs: Float,
    labelColor: Color
) {
    val dbText = if (dbfs <= NativeRigBridge.SILENCE_DBFS + 0.1f) "-∞" else String.format(Locale.US, "%.0f", dbfs)
    Column(
        modifier = Modifier.fillMaxHeight(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Box(modifier = Modifier.weight(1f)) {
            VerticalHardwareMeterBar(dbfs = dbfs, width = 12.dp, segments = 10)
        }
        Text(
            text = label,
            color = labelColor,
            fontSize = 7.5.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
        Text(
            text = dbText,
            color = Color(0xFFF8FAFC),
            fontSize = 7.5.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.SemiBold,
            style = TextStyle(fontFeatureSettings = "tnum"),
            maxLines = 1
        )
    }
}
