package com.tone3000.nam.ui.screens

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tone3000.nam.model.AppLanguage
import com.tone3000.nam.model.MAX_CHAIN_SLOTS
import com.tone3000.nam.model.RigUiState
import com.tone3000.nam.model.SlotBypassState
import com.tone3000.nam.model.TelemetrySnapshot
import com.tone3000.nam.ui.components.HardwareMeterBar
import com.tone3000.nam.ui.components.RackFaceplateContainer
import com.tone3000.nam.ui.theme.LocalCordexPalette
import com.tone3000.nam.ui.theme.LocalStudioRackPalette
import java.util.Locale

/**
 * Real-time telemetry monitor reading real C++ std::atomic values (~40 Hz).
 * Unified with LocalCordexPalette & RackFaceplateContainer (OS #25 / OS #26):
 * 2 Subcolumns in Landscape mode, 8 chain slots support, OLED readouts.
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
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE

    val ledActive = palette.accentLedActive
    val ledBypass = palette.accentLedBypass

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

            // Engine Health OLED Strip: Latency (ms), DSP Load (%), xRuns
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OledMetricBox(
                    title = if (isEn) "LATENCY" else "LATÊNCIA",
                    value = String.format(Locale.US, "%.2f ms", telemetry.latencyMs),
                    valueColor = Color(0xFF38BDF8),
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
        }
    }

    val masterIoMetersContent: @Composable () -> Unit = {
        RackFaceplateContainer(useOliveOrAmpPlate = false) {
            Text(
                text = if (isEn) "MASTER I/O METERS" else "MEDIDORES MASTER I/O",
                color = cordex.textSecondary,
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp
            )
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = cordex.oledBg,
                border = BorderStroke(1.dp, cordex.oledInsetBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OledMeterRow(
                        label = "GUITAR IN",
                        dbfs = telemetry.guitarInDbfs,
                        labelColor = Color(0xFF38BDF8)
                    )
                    OledMeterRow(
                        label = "MASTER OUT",
                        dbfs = telemetry.masterOutDbfs,
                        labelColor = Color(0xFF22FF9E)
                    )
                }
            }
        }
    }

    val slotMeterContent: @Composable (Int) -> Unit = { idx ->
        val slot = uiState.activeScene.slots.getOrNull(idx)
        val isEmpty = slot == null || !slot.isOccupied
        val isActive = slot != null && slot.bypassState == SlotBypassState.ACTIVE && !isEmpty
        val badgeColor = if (isActive) ledActive else ledBypass
        val stageIn = telemetry.stageInDbfs.getOrElse(idx) { -96.0f }
        val stageOut = telemetry.stageOutDbfs.getOrElse(idx) { -96.0f }

        val slotTitle = when {
            isEmpty -> if (isEn) "EMPTY" else "VAZIO"
            slot?.dspKind != null -> "DSP ${slot.dspKind.label}"
            else -> slot?.namGroupTitle ?: slot?.namModelName ?: slot?.moduleType?.displayName ?: ""
        }

        RackFaceplateContainer(useOliveOrAmpPlate = false) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "SLOT ${idx + 1} • $slotTitle",
                    color = cordex.textPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(badgeColor)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = when {
                            isEmpty -> if (isEn) "EMPTY" else "VAZIO"
                            isActive -> if (isEn) "ACTIVE" else "ATIVO"
                            else -> "BYPASS"
                        },
                        color = badgeColor,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = cordex.oledBg,
                border = BorderStroke(1.dp, cordex.oledInsetBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OledMeterRow(label = "IN", dbfs = stageIn, labelColor = Color(0xFF94A3B8))
                    OledMeterRow(label = "OUT", dbfs = stageOut, labelColor = Color(0xFF94A3B8))
                }
            }
        }
    }

    if (isLandscape) {
        // Landscape Mode: Zero-scroll compact layout. All telemetry, Master I/O and 8 slots visible simultaneously
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(cordex.chassisBg)
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Row 1: Telemetry (left) + Master I/O (right) side-by-side
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(modifier = Modifier.weight(0.52f)) {
                    telemetryHeaderContent()
                }
                Box(modifier = Modifier.weight(0.48f)) {
                    masterIoMetersContent()
                }
            }

            // Row 2: 8 Slots in compact 4x2 Grid (zero-scroll)
            val slotChunks = (0 until MAX_CHAIN_SLOTS).chunked(4)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                slotChunks.forEach { rowIndices ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        rowIndices.forEach { idx ->
                            val slot = uiState.activeScene.slots.getOrNull(idx)
                            val isEmpty = slot == null || !slot.isOccupied
                            val isActive = slot != null && slot.bypassState == SlotBypassState.ACTIVE && !isEmpty
                            val badgeColor = if (isActive) ledActive else ledBypass
                            val stageIn = telemetry.stageInDbfs.getOrElse(idx) { -96.0f }
                            val stageOut = telemetry.stageOutDbfs.getOrElse(idx) { -96.0f }
                            val slotTitle = when {
                                isEmpty -> if (isEn) "LIVRE" else "LIVRE"
                                slot?.dspKind != null -> slot.dspKind.label
                                else -> slot?.namGroupTitle ?: slot?.namModelName ?: slot?.moduleType?.displayName ?: ""
                            }

                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = cordex.cardBg,
                                border = BorderStroke(1.dp, cordex.cardBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(54.dp)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 6.dp, vertical = 4.dp),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "#${idx + 1} $slotTitle",
                                            color = cordex.textPrimary,
                                            fontSize = 9.5.sp,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(if (isEmpty) cordex.textSecondary.copy(alpha = 0.4f) else badgeColor)
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "IN",
                                            color = Color(0xFF94A3B8),
                                            fontSize = 7.5.sp,
                                            fontFamily = FontFamily.Monospace
                                        )
                                        Box(modifier = Modifier.weight(1f)) {
                                            HardwareMeterBar(dbfs = stageIn)
                                        }
                                        Text(
                                            text = "OUT",
                                            color = Color(0xFF94A3B8),
                                            fontSize = 7.5.sp,
                                            fontFamily = FontFamily.Monospace
                                        )
                                        Box(modifier = Modifier.weight(1f)) {
                                            HardwareMeterBar(dbfs = stageOut)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    } else {
        // Portrait Mode: Single Scroll Column
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(cordex.chassisBg),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item { telemetryHeaderContent() }
            item { masterIoMetersContent() }
            items(MAX_CHAIN_SLOTS) { idx ->
                slotMeterContent(idx)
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
private fun OledMeterRow(
    label: String,
    dbfs: Float,
    labelColor: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                color = labelColor,
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = String.format(Locale.US, "%.1f dBFS", dbfs),
                color = Color(0xFFF8FAFC),
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
                style = TextStyle(fontFeatureSettings = "tnum")
            )
        }
        HardwareMeterBar(dbfs = dbfs)
    }
}
