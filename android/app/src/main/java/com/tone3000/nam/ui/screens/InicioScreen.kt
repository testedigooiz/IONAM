package com.tone3000.nam.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.tone3000.nam.model.AppChannelMode
import com.tone3000.nam.model.AppLanguage
import com.tone3000.nam.model.AudioInputSourceMode
import com.tone3000.nam.model.AudioWaveformSnapshot
import com.tone3000.nam.model.InputRouteMode
import com.tone3000.nam.model.OutputRouteMode
import com.tone3000.nam.model.RigUiState
import com.tone3000.nam.model.TelemetrySnapshot
import com.tone3000.nam.ui.components.MetronomeIcon
import com.tone3000.nam.ui.components.OledReadoutBox
import com.tone3000.nam.ui.components.RackFaceplateStyle
import com.tone3000.nam.ui.components.RackModuleCard
import com.tone3000.nam.ui.components.TunerIcon
import com.tone3000.nam.ui.components.tactileMechanicalPress
import com.tone3000.nam.ui.i18n.resolveCordexStrings
import com.tone3000.nam.ui.theme.LocalCordexPalette
import com.tone3000.nam.ui.theme.LocalStudioRackPalette
import java.util.Locale

@Composable
fun InicioScreen(
    uiState: RigUiState,
    telemetry: TelemetrySnapshot,
    waveform: AudioWaveformSnapshot,
    onToggleEngine: () -> Unit,
    onCreateNewScene: () -> Unit,
    onOpenAcervo: () -> Unit,
    onOpenCenas: () -> Unit,
    onSetChannelMode: (AppChannelMode) -> Unit,
    onOpenBetaLab: () -> Unit,
    onSetGlobalEcoMode: (Boolean) -> Unit,
    onSetAutoEcoProtection: (Boolean) -> Unit,
    onSetAudioInputSourceMode: (AudioInputSourceMode) -> Unit,
    onSelectInputRoute: (InputRouteMode) -> Unit,
    onSelectOutputRoute: (OutputRouteMode) -> Unit,
    tunerSheetOpen: Boolean,
    metronomeSheetOpen: Boolean,
    onToggleTunerSheet: () -> Unit,
    onToggleMetronomeSheet: () -> Unit,
    onOpenGlobalSettings: () -> Unit = {}
) {
    val cordex = LocalCordexPalette.current
    val palette = LocalStudioRackPalette.current
    val strings = resolveCordexStrings(uiState.language)
    val isEn = uiState.language == AppLanguage.EN_US ||
        (uiState.language == AppLanguage.SYSTEM && !Locale.getDefault().language.equals("pt", ignoreCase = true))
    var showEcoDialog by remember { mutableStateOf(false) }

    // Streamlined Home Layout:
    // Keep the lower tuner and metronome controls aligned with the upper modules.
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.chassisBg)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .weight(0.8f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // LEFT 50%: Standby Mode + Real IN/OUT LED Bars + ECO button
            val ledColor = if (uiState.engineRunning) palette.accentLedActive else palette.standbyLedColor
            RackModuleCard(
                style = RackFaceplateStyle.CARBON,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                        Text(
                            text = "DSP • 48 kHz",
                            color = palette.inkSecondary,
                            fontSize = 8.5.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(ledColor)
                            )
                            Text(
                                text = when {
                                    uiState.engineRunning && isEn -> "AUDIO LIVE"
                                    uiState.engineRunning -> "ÁUDIO ATIVO"
                                    isEn -> "STANDBY MODE"
                                    else -> "MODO STANDBY"
                                },
                                color = palette.inkPrimary,
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = cordex.chassisBg,
                            border = BorderStroke(1.dp, cordex.cardBorder),
                            modifier = Modifier
                                .size(20.dp)
                                .tactileMechanicalPress { showEcoDialog = true }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = if (isEn) "Rack information" else "Informações do rack",
                                    tint = cordex.textSecondary,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (uiState.engineRunning) Color.White else Color(0xFF323E4B),
                            border = BorderStroke(
                                1.5.dp,
                                if (uiState.engineRunning) Color.White else Color(0xFF94A3B8)
                            ),
                            modifier = Modifier.tactileMechanicalPress { onToggleEngine() }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = if (uiState.engineRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    tint = if (uiState.engineRunning) Color(0xFF0B120E) else Color.White,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = if (uiState.engineRunning) "STANDBY" else "PLAY",
                                    color = if (uiState.engineRunning) Color(0xFF0B120E) else Color.White,
                                    fontSize = 9.5.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AudioInputSourceMode.entries.forEach { mode ->
                        val selected = uiState.audioInputSourceMode == mode
                        Surface(
                            shape = RoundedCornerShape(5.dp),
                            color = if (selected) Color.White else palette.chassisBg,
                            border = BorderStroke(1.dp, if (selected) Color.White else palette.rackBorder),
                            modifier = Modifier
                                .weight(1f)
                                .height(28.dp)
                                .tactileMechanicalPress { onSetAudioInputSourceMode(mode) }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = when (mode) {
                                        AudioInputSourceMode.TEST_RIFF -> if (isEn) "DI TEST RIFF" else "RIFF DI"
                                        AudioInputSourceMode.MIC -> "INTERFACE / MIC"
                                    },
                                    color = if (selected) Color(0xFF0E1318) else palette.inkSecondary,
                                    fontSize = 9.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFF12171D),
                    border = BorderStroke(1.dp, palette.rackBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isEn) "SIGNAL WAVEFORM" else "MONITOR DE ONDA",
                                color = palette.inkSecondary,
                                fontSize = 8.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("IN", color = Color(0xFF38BDF8), fontSize = 8.sp, fontFamily = FontFamily.Monospace)
                                Text("OUT", color = Color(0xFF22FF9E), fontSize = 8.sp, fontFamily = FontFamily.Monospace)
                                Text("±1.0 FS", color = palette.inkSecondary, fontSize = 8.sp, fontFamily = FontFamily.Monospace)
                            }
                        }
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        ) {
                            val centerY = size.height / 2f
                            for (line in 0..2) {
                                val y = size.height * line / 2f
                                drawLine(
                                    color = Color(0xFF334155),
                                    start = androidx.compose.ui.geometry.Offset(0f, y),
                                    end = androidx.compose.ui.geometry.Offset(size.width, y),
                                    strokeWidth = 1.dp.toPx()
                                )
                            }

                            fun waveformPath(samples: FloatArray): Path {
                                val count = samples.size
                                return Path().apply {
                                    for (index in 0 until count) {
                                        val sample = samples[index].takeIf { it.isFinite() } ?: 0f
                                        val x = size.width * index / (count - 1).coerceAtLeast(1)
                                        val y = centerY - sample.coerceIn(-1f, 1f) * centerY * 0.8f
                                        if (index == 0) moveTo(x, y) else lineTo(x, y)
                                    }
                                }
                            }

                            if (uiState.engineRunning) {
                                drawPath(
                                    path = waveformPath(waveform.input),
                                    color = Color(0xFF38BDF8),
                                    style = Stroke(width = 1.5.dp.toPx())
                                )
                                drawPath(
                                    path = waveformPath(waveform.output),
                                    color = Color(0xFF22FF9E),
                                    style = Stroke(width = 1.5.dp.toPx())
                                )
                            }
                        }
                    }
                }
            }

            // RIGHT 50%: Audio I/O Routing
            RackModuleCard(
                style = RackFaceplateStyle.TITANIUM,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalContentPadding = 3.dp,
                verticalContentSpacing = 4.dp
            ) {
                Text(
                    text = if (isEn) "AUDIO I/O • ROUTING" else "ÁUDIO I/O • ROTEAMENTO",
                    color = palette.inkSecondary,
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    verticalArrangement = Arrangement.SpaceEvenly
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val inTarget = uiState.activeInputRouteTarget
                        val inAccent = when {
                            inTarget.isHighLatencyBt -> Color(0xFFF59E0B)
                            !inTarget.isAvailable -> Color(0xFFEF4444)
                            else -> palette.cabColor
                        }
                        OledReadoutBox(
                            label = "IN",
                            deviceName = uiState.activeInputDeviceLabel,
                            levelDbfs = telemetry.guitarInDbfs,
                            accentColor = inAccent,
                            compact = true,
                            modifier = Modifier.fillMaxWidth().height(32.dp)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            InputRouteMode.entries.forEach { mode ->
                                val selected = uiState.inputRoute == mode
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = if (selected) Color.White else palette.chassisBg,
                                    border = BorderStroke(1.dp, if (selected) Color.White else palette.rackBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(17.dp)
                                        .tactileMechanicalPress { onSelectInputRoute(mode) }
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        Text(
                                            text = mode.label,
                                            color = if (selected) Color(0xFF0E1318) else palette.inkSecondary,
                                            fontSize = 8.sp,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val outTarget = uiState.activeOutputRouteTarget
                        val outAccent = when {
                            outTarget.isHighLatencyBt -> Color(0xFFF59E0B)
                            !outTarget.isAvailable -> Color(0xFFEF4444)
                            else -> palette.accentLedActive
                        }
                        OledReadoutBox(
                            label = "OUT",
                            deviceName = uiState.activeOutputDeviceLabel,
                            levelDbfs = telemetry.masterOutDbfs,
                            accentColor = outAccent,
                            compact = true,
                            modifier = Modifier.fillMaxWidth().height(32.dp)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            OutputRouteMode.entries.forEach { mode ->
                                val selected = uiState.outputRoute == mode
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = if (selected) Color.White else palette.chassisBg,
                                    border = BorderStroke(1.dp, if (selected) Color.White else palette.rackBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(17.dp)
                                        .tactileMechanicalPress { onSelectOutputRoute(mode) }
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.fillMaxSize()
                                    ) {
                                        Text(
                                            text = mode.label,
                                            color = if (selected) Color(0xFF0E1318) else palette.inkSecondary,
                                            fontSize = 7.5.sp,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // BOTTOM FULL-WIDTH STRIP: Tuner and metronome controls.
        RackModuleCard(
            style = RackFaceplateStyle.GRAPHITE,
            modifier = Modifier
                .                weight(0.12f)
                .fillMaxWidth(),
            verticalContentPadding = 5.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .tactileMechanicalPress { onToggleTunerSheet() },
                    shape = RoundedCornerShape(10.dp),
                    color = if (tunerSheetOpen) Color.White else Color(0xFF1A2028),
                    border = BorderStroke(
                        1.dp,
                        if (tunerSheetOpen) Color.White else palette.rackBorder
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TunerIcon(
                            color = if (tunerSheetOpen) Color(0xFF0E1318) else palette.inkPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = strings.chromaticTuner,
                            color = if (tunerSheetOpen) Color(0xFF0E1318) else palette.inkPrimary,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            modifier = Modifier.padding(start = 5.dp)
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .tactileMechanicalPress { onToggleMetronomeSheet() },
                    shape = RoundedCornerShape(10.dp),
                    color = if (metronomeSheetOpen) Color.White else Color(0xFF1A2028),
                    border = BorderStroke(
                        1.dp,
                        if (metronomeSheetOpen) Color.White else palette.rackBorder
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MetronomeIcon(
                            color = if (metronomeSheetOpen) Color(0xFF0E1318) else palette.inkPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (isEn) "METRONOME" else "METRÔNOMO",
                            color = if (metronomeSheetOpen) Color(0xFF0E1318) else palette.inkPrimary,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            modifier = Modifier.padding(start = 5.dp)
                        )
                    }
                }
            }
        }
    }

    if (showEcoDialog) {
        AlertDialog(
            onDismissRequest = { showEcoDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier.fillMaxWidth(0.74f),
            containerColor = cordex.cardBg,
            title = {
                Text(
                    text = if (isEn) "Rack Settings (ECO)" else "Ajustes do Rack (ECO)",
                    color = cordex.textPrimary,
                    fontSize = 14.sp
                )
            },
            text = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = cordex.chassisBg,
                        border = BorderStroke(1.dp, cordex.cardBorder),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = "Modo Lite / Eco (0.5)",
                                    color = cordex.textPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "Reduz carga DSP Slimmable",
                                    color = cordex.textSecondary,
                                    fontSize = 10.sp
                                )
                            }
                            Switch(checked = uiState.ecoModeEnabled, onCheckedChange = onSetGlobalEcoMode)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = cordex.chassisBg,
                        border = BorderStroke(1.dp, cordex.cardBorder),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = "Proteção Auto-Eco",
                                    color = cordex.textPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "Ativa Lite com 2+ slots / >80%",
                                    color = cordex.textSecondary,
                                    fontSize = 10.sp
                                )
                            }
                            Switch(checked = uiState.autoEcoProtection, onCheckedChange = onSetAutoEcoProtection)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showEcoDialog = false }) {
                    Text(
                        text = if (isEn) "Close" else "Fechar",
                        color = Color.White,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        )
    }
}
