package com.tone3000.nam.ui.screens

import android.content.res.Configuration
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tone3000.nam.model.AppLanguage
import com.tone3000.nam.model.InputRouteMode
import com.tone3000.nam.model.MasterIoState
import com.tone3000.nam.model.OutputRouteMode
import com.tone3000.nam.model.RigScene
import com.tone3000.nam.model.RigUiState
import com.tone3000.nam.model.SlotBypassState
import com.tone3000.nam.model.TelemetrySnapshot
import com.tone3000.nam.ui.components.MetronomeIcon
import com.tone3000.nam.ui.components.MetronomeSheet
import com.tone3000.nam.ui.components.OledReadoutBox
import com.tone3000.nam.ui.components.RackBlockIcon
import com.tone3000.nam.ui.components.RackBlockKind
import com.tone3000.nam.ui.components.RackFaceplateContainer
import com.tone3000.nam.ui.components.RackFaceplateStyle
import com.tone3000.nam.ui.components.RackModuleCard
import com.tone3000.nam.ui.components.RotaryKnob
import com.tone3000.nam.ui.components.TechPlateBox
import com.tone3000.nam.ui.components.TunerIcon
import com.tone3000.nam.ui.components.TunerSheet
import com.tone3000.nam.ui.components.tactileMechanicalPress
import com.tone3000.nam.ui.i18n.resolveCordexStrings
import com.tone3000.nam.ui.theme.LocalCordexPalette
import com.tone3000.nam.ui.theme.LocalStudioRackPalette
import java.util.Locale

@Composable
fun InicioScreen(
    uiState: RigUiState,
    telemetry: TelemetrySnapshot,
    onToggleEngine: () -> Unit,
    onRequestMicrophone: (() -> Unit) -> Unit,
    onSetTunerState: (Boolean, Boolean) -> Unit,
    onCreateNewScene: () -> Unit,
    onOpenAcervo: () -> Unit,
    onOpenCenas: () -> Unit,
    onSelectSavedScene: (RigScene) -> Unit,
    onDeleteSavedScene: (String) -> Unit,
    onToggleTheme: () -> Unit,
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
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showTunerSheet by remember { mutableStateOf(false) }
    var showMetronomeSheet by remember { mutableStateOf(false) }

    // Standby Card
    val standbyCardContent: @Composable () -> Unit = {
        val ledColor = if (uiState.engineRunning) palette.accentLedActive else palette.standbyLedColor
        RackModuleCard(style = RackFaceplateStyle.CARBON) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(ledColor)
                        )
                        Text(
                            text = when {
                                uiState.engineRunning && isEn -> "SIGNAL LIVE"
                                uiState.engineRunning -> "SINAL ATIVO"
                                else -> "STANDBY"
                            },
                            color = palette.inkPrimary,
                            fontSize = 14.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "Oboe MMAP • ADPF • 48 kHz",
                        color = palette.inkSecondary,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum"),
                        maxLines = 1,
                        softWrap = false,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = cordex.selectedBg,
                        border = BorderStroke(
                            1.5.dp,
                            if (uiState.engineRunning) palette.accentLedActive else cordex.cardBorder
                        ),
                        modifier = Modifier.tactileMechanicalPress { onToggleEngine() }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = if (uiState.engineRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = null,
                                tint = if (uiState.engineRunning) palette.accentLedActive else cordex.textPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = when {
                                    uiState.engineRunning && isEn -> "PAUSE"
                                    uiState.engineRunning -> "PAUSAR"
                                    isEn -> "ENGAGE"
                                    else -> "ATIVAR"
                                },
                                color = cordex.textPrimary,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = cordex.selectedBg,
                        border = BorderStroke(1.dp, cordex.cardBorder),
                        modifier = Modifier.tactileMechanicalPress { onOpenGlobalSettings() }
                    ) {
                        Box(
                            modifier = Modifier.padding(9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Configurações",
                                tint = cordex.textPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    // Audio I/O Routing Card (Inputs + Outputs) - Compacted ~20% in portrait to match Master I/O card
    val audioIoCardContent: @Composable () -> Unit = {
        RackModuleCard(style = RackFaceplateStyle.TITANIUM) {
            Text(
                text = if (isEn) "AUDIO I/O • ROUTING" else "ÁUDIO I/O • ROTEAMENTO",
                color = palette.inkSecondary,
                fontSize = 9.5.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = if (palette.isDark) FontWeight.Bold else FontWeight.Medium,
                letterSpacing = 0.8.sp
            )

            // Linha 1: ENTRADA / INPUT
            val inTarget = uiState.activeInputRouteTarget
            val inAccent = when {
                inTarget?.isHighLatencyBt == true -> Color(0xFFF59E0B)
                inTarget?.isAvailable == false -> Color(0xFFEF4444)
                else -> palette.cabColor
            }
            OledReadoutBox(
                label = if (isEn) "INPUT" else "ENTRADA",
                deviceName = uiState.activeInputDeviceLabel,
                levelDbfs = telemetry.guitarInDbfs,
                accentColor = inAccent,
                modifier = Modifier.padding(vertical = 1.dp)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                InputRouteMode.entries.forEach { mode ->
                    val selected = uiState.inputRoute == mode
                    Surface(
                        shape = RoundedCornerShape(5.dp),
                        color = if (selected) palette.uiAccentColor.copy(alpha = 0.18f) else palette.chassisBg,
                        border = BorderStroke(1.dp, if (selected) palette.uiAccentColor else palette.rackBorder),
                        modifier = Modifier
                            .weight(1f)
                            .tactileMechanicalPress { onSelectInputRoute(mode) }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(vertical = 4.dp, horizontal = 1.dp)
                        ) {
                            Text(
                                text = mode.label,
                                color = if (selected) palette.inkPrimary else palette.inkSecondary,
                                fontSize = 8.5.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            // Linha 2: SAÍDA / OUTPUT
            val outTarget = uiState.activeOutputRouteTarget
            val outAccent = when {
                outTarget?.isHighLatencyBt == true -> Color(0xFFF59E0B)
                outTarget?.isAvailable == false -> Color(0xFFEF4444)
                else -> palette.accentLedActive
            }
            OledReadoutBox(
                label = if (isEn) "OUTPUT" else "SAÍDA",
                deviceName = uiState.activeOutputDeviceLabel,
                levelDbfs = telemetry.masterOutDbfs,
                accentColor = outAccent,
                modifier = Modifier.padding(vertical = 1.dp)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                OutputRouteMode.entries.forEach { mode ->
                    val selected = uiState.outputRoute == mode
                    Surface(
                        shape = RoundedCornerShape(5.dp),
                        color = if (selected) palette.uiAccentColor.copy(alpha = 0.18f) else palette.chassisBg,
                        border = BorderStroke(1.dp, if (selected) palette.uiAccentColor else palette.rackBorder),
                        modifier = Modifier
                            .weight(1f)
                            .tactileMechanicalPress { onSelectOutputRoute(mode) }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(vertical = 4.dp, horizontal = 1.dp)
                        ) {
                            Text(
                                text = mode.label,
                                color = if (selected) palette.inkPrimary else palette.inkSecondary,
                                fontSize = 8.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }

    // Master I/O & Tone Stack Card
    val masterIoCardContent: @Composable () -> Unit = {
        val masterIo = uiState.activeScene.masterIo
        RackModuleCard(style = RackFaceplateStyle.GRAPHITE) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "MASTER I/O & TONE STACK",
                    color = palette.inkSecondary,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = if (palette.isDark) FontWeight.Bold else FontWeight.Medium,
                    letterSpacing = 0.8.sp
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = palette.rackPanelElevated,
                    border = BorderStroke(1.dp, palette.rackBorder),
                    modifier = Modifier.tactileMechanicalPress {
                        onUpdateMasterIo { it.copy(inputEqEnabled = !it.inputEqEnabled) }
                    }
                ) {
                    Text(
                        text = if (masterIo.inputEqEnabled) "EQ ON" else "EQ OFF",
                        color = if (masterIo.inputEqEnabled) palette.inkPrimary else palette.inkSecondary,
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            TechPlateBox {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    RotaryKnob(
                        label = "IN",
                        valueDb = masterIo.inputGainDb,
                        onValueChange = { v -> onUpdateMasterIo { it.copy(inputGainDb = v) } },
                        minDb = -24f,
                        maxDb = 24f,
                        knobSize = if (isLandscape) 46.dp else 52.dp,
                        accentColor = palette.masterKnobColor
                    )
                    RotaryKnob(
                        label = "LOW",
                        valueDb = masterIo.lowDb,
                        onValueChange = { v -> onUpdateMasterIo { it.copy(lowDb = v) } },
                        minDb = -12f,
                        maxDb = 12f,
                        knobSize = if (isLandscape) 46.dp else 52.dp,
                        accentColor = palette.masterKnobColor,
                        enabled = masterIo.inputEqEnabled
                    )
                    RotaryKnob(
                        label = "MID",
                        valueDb = masterIo.midDb,
                        onValueChange = { v -> onUpdateMasterIo { it.copy(midDb = v) } },
                        minDb = -12f,
                        maxDb = 12f,
                        knobSize = if (isLandscape) 46.dp else 52.dp,
                        accentColor = palette.masterKnobColor,
                        enabled = masterIo.inputEqEnabled
                    )
                    RotaryKnob(
                        label = "HIGH",
                        valueDb = masterIo.highDb,
                        onValueChange = { v -> onUpdateMasterIo { it.copy(highDb = v) } },
                        minDb = -12f,
                        maxDb = 12f,
                        knobSize = if (isLandscape) 46.dp else 52.dp,
                        accentColor = palette.masterKnobColor,
                        enabled = masterIo.inputEqEnabled
                    )
                    RotaryKnob(
                        label = "OUT",
                        valueDb = masterIo.outputGainDb,
                        onValueChange = { v -> onUpdateMasterIo { it.copy(outputGainDb = v) } },
                        minDb = -24f,
                        maxDb = 24f,
                        knobSize = if (isLandscape) 46.dp else 52.dp,
                        accentColor = palette.masterKnobColor
                    )
                }
            }
        }
    }

    // Quick Shortcuts Panel
    val shortcutsPanelContent: @Composable () -> Unit = {
        RackFaceplateContainer(useOliveOrAmpPlate = false) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.quickShortcuts,
                    color = cordex.textSecondary,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.9.sp
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = cordex.selectedBg,
                    border = BorderStroke(1.dp, cordex.cardBorder),
                    modifier = Modifier.tactileMechanicalPress { showSettingsDialog = true }
                ) {
                    Text(
                        text = if (isEn) "AUDIO" else "AJUSTES",
                        color = cordex.textPrimary,
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HudShortcutCard(
                    tag = "RIG BUILDER",
                    title = strings.newScene,
                    subtitle = strings.newSceneSub,
                    accent = palette.rigColor,
                    icon = {
                        RackBlockIcon(
                            kind = RackBlockKind.RIG,
                            color = palette.rigColor,
                            modifier = Modifier.size(24.dp)
                        )
                    },
                    onClick = onCreateNewScene,
                    modifier = Modifier.weight(1f)
                )
                HudShortcutCard(
                    tag = "BIBLIOTECA",
                    title = strings.neuralLibrary,
                    subtitle = "${uiState.acervoItems.size} .nam",
                    accent = palette.cabColor,
                    icon = {
                        Icon(
                            imageVector = Icons.Default.LibraryMusic,
                            contentDescription = null,
                            tint = palette.cabColor,
                            modifier = Modifier.size(22.dp)
                        )
                    },
                    onClick = onOpenAcervo,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HudShortcutCard(
                    tag = "UTILITÁRIO DI",
                    title = strings.chromaticTuner,
                    subtitle = "Bypass • A440",
                    accent = palette.pedalColor,
                    icon = {
                        TunerIcon(
                            color = palette.pedalColor,
                            modifier = Modifier.size(24.dp)
                        )
                    },
                    onClick = { onRequestMicrophone { showTunerSheet = true } },
                    modifier = Modifier.weight(1f)
                )
                HudShortcutCard(
                    tag = if (isEn) "STUDIO" else "ESTÚDIO",
                    title = strings.metronome,
                    subtitle = "120 BPM • 4/4",
                    accent = palette.headColor,
                    icon = {
                        MetronomeIcon(
                            color = palette.headColor,
                            modifier = Modifier.size(24.dp)
                        )
                    },
                    onClick = { showMetronomeSheet = true },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    if (isLandscape) {
        // Landscape Mode: Invertido - Esquerda: ÁUDIO I/O + CENAS SALVAS | Direita: STANDBY + MASTER I/O + SHORTCUTS
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.chassisBg)
                .padding(10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Left Subcolumn: ÁUDIO I/O • ROTEAMENTO + SAVED SCENES
            LazyColumn(
                modifier = Modifier
                    .weight(0.48f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item { audioIoCardContent() }

                item {
                    Text(
                        text = "MINHAS CENAS SALVAS (${uiState.savedScenes.size})",
                        color = palette.inkSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }

                if (uiState.savedScenes.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = palette.rackPanel,
                            border = BorderStroke(1.dp, palette.rackBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Nenhuma cena salva ainda. Use '+ Nova Cena' ou salve na aba Cenas.",
                                color = palette.inkSecondary,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                } else {
                    items(uiState.savedScenes, key = { it.id }) { scene ->
                        val isCurrent = scene.id == uiState.activeScene.id
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isCurrent) palette.rackPanelElevated else palette.rackPanel,
                            border = BorderStroke(
                                width = if (isCurrent) 1.5.dp else 1.dp,
                                color = if (isCurrent) palette.accentLedActive else palette.rackBorder
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectSavedScene(scene) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = scene.name,
                                        color = palette.inkPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "Ordem ${scene.routingOrder.joinToString("→") { "${it + 1}" }}",
                                        color = palette.inkSecondary,
                                        fontSize = 11.sp,
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (isCurrent) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(palette.accentLedActive)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                    }
                                    IconButton(
                                        onClick = { onDeleteSavedScene(scene.id) },
                                        modifier = Modifier.size(30.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = "Excluir cena",
                                            tint = palette.inkSecondary,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Right Subcolumn: STANDBY + MASTER I/O & TONE STACK + SHORTCUTS
            LazyColumn(
                modifier = Modifier
                    .weight(0.52f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item { standbyCardContent() }
                item { masterIoCardContent() }
                item { shortcutsPanelContent() }
            }
        }
    } else {
        // Portrait Mode: Single Scroll Column
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.chassisBg),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item { standbyCardContent() }
            item { audioIoCardContent() }
            item { masterIoCardContent() }
            item { shortcutsPanelContent() }

            item {
                Text(
                    text = "MINHAS CENAS SALVAS (${uiState.savedScenes.size})",
                    color = palette.inkSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
            }

            if (uiState.savedScenes.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = palette.rackPanel,
                        border = BorderStroke(1.dp, palette.rackBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Nenhuma cena salva ainda. Use '+ Nova Cena' ou salve na aba Cenas.",
                            color = palette.inkSecondary,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(uiState.savedScenes, key = { it.id }) { scene ->
                    val isCurrent = scene.id == uiState.activeScene.id
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isCurrent) palette.rackPanelElevated else palette.rackPanel,
                        border = BorderStroke(
                            width = if (isCurrent) 1.5.dp else 1.dp,
                            color = if (isCurrent) palette.accentLedActive else palette.rackBorder
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectSavedScene(scene) }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = scene.name,
                                    color = palette.inkPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "Ordem ${scene.routingOrder.joinToString("→") { "${it + 1}" }}",
                                    color = palette.inkSecondary,
                                    fontSize = 11.sp,
                                    fontFamily = FontFamily.Monospace
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (isCurrent) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(palette.accentLedActive)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                }
                                IconButton(
                                    onClick = { onDeleteSavedScene(scene.id) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "Excluir cena",
                                        tint = palette.inkSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showSettingsDialog) {
        AlertDialog(
            onDismissRequest = { showSettingsDialog = false },
            containerColor = cordex.cardBg,
            title = { Text("Ajustes do Rack", color = cordex.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Tema Studio Rack Escuro", color = cordex.textPrimary, fontWeight = FontWeight.Medium)
                            Text(
                                text = if (uiState.isDarkTheme) "Chassi metálico escuro" else "Painel claro de estúdio",
                                color = cordex.textSecondary,
                                fontSize = 12.sp
                            )
                        }
                        Switch(checked = uiState.isDarkTheme, onCheckedChange = { onToggleTheme() })
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Modo Lite / Eco (0.5)", color = cordex.textPrimary, fontWeight = FontWeight.Medium)
                            Text(
                                text = "Reduz carga DSP em modelos Slimmable 0.7.0",
                                color = cordex.textSecondary,
                                fontSize = 12.sp
                            )
                        }
                        Switch(checked = uiState.ecoModeEnabled, onCheckedChange = onSetGlobalEcoMode)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Proteção Auto-Eco", color = cordex.textPrimary, fontWeight = FontWeight.Medium)
                            Text(
                                text = "Ativa Lite automaticamente com 2+ slots ou DSP > 80%",
                                color = cordex.textSecondary,
                                fontSize = 12.sp
                            )
                        }
                        Switch(checked = uiState.autoEcoProtection, onCheckedChange = onSetAutoEcoProtection)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSettingsDialog = false }) {
                    Text("Fechar", color = cordex.accent)
                }
            }
        )
    }

    if (showTunerSheet) {
        TunerSheet(
            tunerActive = uiState.tunerActive,
            monitorCleanSignal = uiState.tunerMonitorClean,
            onSetTunerState = onSetTunerState,
            onDismiss = {
                onSetTunerState(false, false)
                showTunerSheet = false
            }
        )
    }

    if (showMetronomeSheet) {
        MetronomeSheet(onDismiss = { showMetronomeSheet = false })
    }
}

@Composable
private fun ShortcutTile(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalStudioRackPalette.current
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = palette.rackPanel,
        border = BorderStroke(1.dp, palette.rackBorder),
        modifier = modifier
            .height(74.dp)
            .clickable { onClick() }
    ) {
        Column(
            modifier = Modifier.padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = palette.knobTrackFill,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                color = palette.inkPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun HudShortcutCard(
    tag: String,
    title: String,
    subtitle: String,
    accent: androidx.compose.ui.graphics.Color,
    icon: (@Composable () -> Unit)? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalStudioRackPalette.current
    Surface(
        shape = RoundedCornerShape(9.dp),
        color = palette.rackPanelElevated,
        border = BorderStroke(1.dp, palette.rackBorder),
        modifier = modifier
            .height(84.dp)
            .tactileMechanicalPress { onClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = tag,
                    color = accent,
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = if (palette.isDark) FontWeight.SemiBold else FontWeight.Medium,
                    letterSpacing = 0.7.sp,
                    maxLines = 1
                )
                Text(
                    text = title,
                    color = palette.inkPrimary,
                    fontSize = 13.sp,
                    fontWeight = if (palette.isDark) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1
                )
                Text(
                    text = subtitle,
                    color = palette.inkSecondary,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    style = androidx.compose.ui.text.TextStyle(fontFeatureSettings = "tnum"),
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
            }
            if (icon != null) {
                Box(
                    modifier = Modifier.size(28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    icon()
                }
            }
        }
    }
}
