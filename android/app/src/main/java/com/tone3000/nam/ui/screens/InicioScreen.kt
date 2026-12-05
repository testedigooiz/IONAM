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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shield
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.tone3000.nam.model.AppChannelMode
import com.tone3000.nam.model.AppLanguage
import com.tone3000.nam.model.InputRouteMode
import com.tone3000.nam.model.MasterIoState
import com.tone3000.nam.model.OutputRouteMode
import com.tone3000.nam.model.RigUiState
import com.tone3000.nam.model.TelemetrySnapshot
import com.tone3000.nam.ui.components.HardwareMeterBar
import com.tone3000.nam.ui.components.OledReadoutBox
import com.tone3000.nam.ui.components.RackFaceplateStyle
import com.tone3000.nam.ui.components.RackModuleCard
import com.tone3000.nam.ui.components.RotaryKnob
import com.tone3000.nam.ui.components.TechPlateBox
import com.tone3000.nam.ui.components.tactileMechanicalPress
import com.tone3000.nam.ui.i18n.resolveCordexStrings
import com.tone3000.nam.ui.theme.LocalCordexPalette
import com.tone3000.nam.ui.theme.LocalStudioRackPalette
import java.util.Locale

@Suppress("UNUSED_PARAMETER")
@Composable
fun InicioScreen(
    uiState: RigUiState,
    telemetry: TelemetrySnapshot,
    onToggleEngine: () -> Unit,
    onSetTunerState: (Boolean, Boolean) -> Unit,
    onCreateNewScene: () -> Unit,
    onOpenAcervo: () -> Unit,
    onOpenCenas: () -> Unit,
    onSetChannelMode: (AppChannelMode) -> Unit,
    onOpenBetaLab: () -> Unit,
    onSetGlobalEcoMode: (Boolean) -> Unit,
    onSetAutoEcoProtection: (Boolean) -> Unit,
    onSelectInputRoute: (InputRouteMode) -> Unit,
    onSelectOutputRoute: (OutputRouteMode) -> Unit,
    onUpdateMasterIo: ((MasterIoState) -> MasterIoState) -> Unit,
    onOpenGlobalSettings: () -> Unit = {}
) {
    val cordex = LocalCordexPalette.current
    val palette = LocalStudioRackPalette.current
    val strings = resolveCordexStrings(uiState.language)
    val isEn = uiState.language == AppLanguage.EN_US ||
        (uiState.language == AppLanguage.SYSTEM && !Locale.getDefault().language.equals("pt", ignoreCase = true))
    var showEcoDialog by remember { mutableStateOf(false) }

    val masterIo = uiState.activeScene.masterIo

    // Streamlined Home Layout:
    // Top Row (62%): Standby Mode (50% left) + Audio I/O Routing (50% right)
    // Bottom Row (38%): Full-width horizontal Master I/O Tone Stack strip
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.chassisBg)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier
                .weight(0.62f)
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
                        Text(
                            text = "Oboe • 48 kHz",
                            color = palette.inkSecondary,
                            fontSize = 9.5.sp,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(5.dp),
                            color = if (uiState.ecoModeEnabled) Color.White else cordex.chassisBg,
                            border = BorderStroke(
                                1.dp,
                                if (uiState.ecoModeEnabled) Color.White else cordex.cardBorder
                            ),
                            modifier = Modifier.tactileMechanicalPress { showEcoDialog = true }
                        ) {
                            Text(
                                text = "ECO",
                                color = if (uiState.ecoModeEnabled) Color(0xFF0E1318) else cordex.textSecondary,
                                fontSize = 9.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 5.dp)
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (uiState.engineRunning) Color(0xFF10B981) else Color(0xFF323E4B),
                            border = BorderStroke(
                                1.5.dp,
                                if (uiState.engineRunning) Color(0xFF34D399) else Color(0xFF94A3B8)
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
                                    text = if (uiState.engineRunning) "LIVE" else "STANDBY",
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

                Spacer(modifier = Modifier.weight(1f))

                // Dual IN / OUT LED Meters driven strictly by real dBFS telemetry
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "IN",
                                color = palette.inkSecondary,
                                fontSize = 8.5.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = String.format(Locale.US, "%.0f dB", telemetry.guitarInDbfs),
                                color = palette.inkPrimary,
                                fontSize = 8.5.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        HardwareMeterBar(
                            dbfs = telemetry.guitarInDbfs,
                            height = 10.dp,
                            segments = 16
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "OUT",
                                color = palette.inkSecondary,
                                fontSize = 8.5.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = String.format(Locale.US, "%.0f dB", telemetry.masterOutDbfs),
                                color = palette.inkPrimary,
                                fontSize = 8.5.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        HardwareMeterBar(
                            dbfs = telemetry.masterOutDbfs,
                            height = 10.dp,
                            segments = 16
                        )
                    }
                }
            }

            // RIGHT 50%: Audio I/O Routing
            RackModuleCard(
                style = RackFaceplateStyle.TITANIUM,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            ) {
                Text(
                    text = if (isEn) "AUDIO I/O • ROUTING" else "ÁUDIO I/O • ROTEAMENTO",
                    color = palette.inkSecondary,
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp
                )

                val inTarget = uiState.activeInputRouteTarget
                val inAccent = when {
                    inTarget.isHighLatencyBt -> Color(0xFFF59E0B)
                    !inTarget.isAvailable -> Color(0xFFEF4444)
                    else -> palette.cabColor
                }
                OledReadoutBox(
                    label = if (isEn) "IN" else "ENT",
                    deviceName = uiState.activeInputDeviceLabel,
                    levelDbfs = telemetry.guitarInDbfs,
                    accentColor = inAccent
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
                                .tactileMechanicalPress { onSelectInputRoute(mode) }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 3.dp, horizontal = 1.dp)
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

                val outTarget = uiState.activeOutputRouteTarget
                val outAccent = when {
                    outTarget.isHighLatencyBt -> Color(0xFFF59E0B)
                    !outTarget.isAvailable -> Color(0xFFEF4444)
                    else -> palette.accentLedActive
                }
                OledReadoutBox(
                    label = if (isEn) "OUT" else "SAÍDA",
                    deviceName = uiState.activeOutputDeviceLabel,
                    levelDbfs = telemetry.masterOutDbfs,
                    accentColor = outAccent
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
                                .tactileMechanicalPress { onSelectOutputRoute(mode) }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 3.dp, horizontal = 1.dp)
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

        // BOTTOM FULL-WIDTH STRIP (38%): Horizontal Master I/O & Input Tone Stack
        RackModuleCard(
            style = RackFaceplateStyle.GRAPHITE,
            modifier = Modifier
                .weight(0.38f)
                .fillMaxWidth()
        ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = "MASTER I/O",
                            color = palette.inkSecondary,
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.6.sp,
                            maxLines = 1
                        )
                        Text(
                            text = "· ${uiState.activeScene.name}",
                            color = palette.inkPrimary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        val gateOn = masterIo.inputGateEnabled
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = if (gateOn) Color.White else Color(0xFF1A2028),
                            border = BorderStroke(1.dp, if (gateOn) Color.White else palette.rackBorder),
                            modifier = Modifier.tactileMechanicalPress {
                                onUpdateMasterIo { it.copy(inputGateEnabled = !it.inputGateEnabled) }
                            }
                        ) {
                            Text(
                                text = if (gateOn) "GATE ON" else "GATE OFF",
                                color = if (gateOn) Color(0xFF0E1318) else palette.inkSecondary,
                                fontSize = 8.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = if (masterIo.inputEqEnabled) Color.White else Color(0xFF1A2028),
                            border = BorderStroke(1.dp, if (masterIo.inputEqEnabled) Color.White else palette.rackBorder),
                            modifier = Modifier.tactileMechanicalPress {
                                onUpdateMasterIo { it.copy(inputEqEnabled = !it.inputEqEnabled) }
                            }
                        ) {
                            Text(
                                text = if (masterIo.inputEqEnabled) "EQ ON" else "EQ OFF",
                                color = if (masterIo.inputEqEnabled) Color(0xFF0E1318) else palette.inkSecondary,
                                fontSize = 8.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                TechPlateBox(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RotaryKnob(
                            label = "IN GAIN",
                            valueDb = masterIo.inputGainDb,
                            onValueChange = { v -> onUpdateMasterIo { it.copy(inputGainDb = v) } },
                            minDb = -24f,
                            maxDb = 24f,
                            knobSize = 30.dp,
                            accentColor = palette.masterKnobColor,
                            modifier = Modifier.weight(1f)
                        )
                        RotaryKnob(
                            label = if (isEn) "LOW" else "GRAVE",
                            valueDb = masterIo.lowDb,
                            onValueChange = { v -> onUpdateMasterIo { it.copy(lowDb = v) } },
                            minDb = -12f,
                            maxDb = 12f,
                            knobSize = 30.dp,
                            accentColor = Color.White,
                            enabled = masterIo.inputEqEnabled,
                            modifier = Modifier.weight(1f)
                        )
                        RotaryKnob(
                            label = if (isEn) "MID" else "MÉDIO",
                            valueDb = masterIo.midDb,
                            onValueChange = { v -> onUpdateMasterIo { it.copy(midDb = v) } },
                            minDb = -12f,
                            maxDb = 12f,
                            knobSize = 30.dp,
                            accentColor = Color.White,
                            enabled = masterIo.inputEqEnabled,
                            modifier = Modifier.weight(1f)
                        )
                        RotaryKnob(
                            label = if (isEn) "HIGH" else "AGUDO",
                            valueDb = masterIo.highDb,
                            onValueChange = { v -> onUpdateMasterIo { it.copy(highDb = v) } },
                            minDb = -12f,
                            maxDb = 12f,
                            knobSize = 30.dp,
                            accentColor = Color.White,
                            enabled = masterIo.inputEqEnabled,
                            modifier = Modifier.weight(1f)
                        )
                        RotaryKnob(
                            label = "OUT GAIN",
                            valueDb = masterIo.outputGainDb,
                            onValueChange = { v -> onUpdateMasterIo { it.copy(outputGainDb = v) } },
                            minDb = -24f,
                            maxDb = 24f,
                            knobSize = 30.dp,
                            accentColor = Color(0xFFE2E8F0),
                            modifier = Modifier.weight(1f)
                        )

                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            if (masterIo.inputGateEnabled) {
                                RotaryKnob(
                                    label = "GATE THR",
                                    valueDb = masterIo.inputGateThresholdDb,
                                    onValueChange = { v -> onUpdateMasterIo { it.copy(inputGateThresholdDb = v) } },
                                    minDb = -80f,
                                    maxDb = -20f,
                                    knobSize = 30.dp,
                                    accentColor = Color.White
                                )
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color(0xFF1A2028),
                                    border = BorderStroke(1.dp, palette.rackBorder),
                                    modifier = Modifier
                                        .size(width = 50.dp, height = 44.dp)
                                        .tactileMechanicalPress {
                                            onUpdateMasterIo { it.copy(inputGateEnabled = true) }
                                        }
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxSize(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Shield,
                                            contentDescription = null,
                                            tint = palette.inkSecondary,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = "GATE",
                                            color = palette.inkPrimary,
                                            fontSize = 8.sp,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "OFF",
                                            color = palette.inkSecondary,
                                            fontSize = 7.sp,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                }
                            }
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
