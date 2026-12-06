package com.tone3000.nam

import android.Manifest
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.tone3000.nam.model.AppChannelMode
import com.tone3000.nam.model.AppLanguage
import com.tone3000.nam.model.AppTab
import com.tone3000.nam.model.GearType
import com.tone3000.nam.model.LATENCY_WARNING_THRESHOLD_MS
import com.tone3000.nam.model.SlotModuleType
import com.tone3000.nam.model.TARGET_PRESET_LATENCY_MS
import com.tone3000.nam.ui.components.BetaLabDialog
import com.tone3000.nam.ui.components.CenasNavIcon
import com.tone3000.nam.ui.components.MetronomeSheet
import com.tone3000.nam.ui.components.TunerSheet
import com.tone3000.nam.ui.components.tactileMechanicalPress
import com.tone3000.nam.ui.i18n.resolveCordexStrings
import com.tone3000.nam.ui.screens.AcervoScreen
import com.tone3000.nam.ui.screens.CenasScreen
import com.tone3000.nam.ui.screens.InicioScreen
import com.tone3000.nam.ui.screens.MonitorScreen
import com.tone3000.nam.ui.screens.cenas.ProCoRatIcon
import com.tone3000.nam.ui.screens.cenas.StompBoxIcon
import com.tone3000.nam.ui.theme.LocalCordexPalette
import com.tone3000.nam.ui.theme.LocalStudioRackPalette
import com.tone3000.nam.ui.theme.StudioRackTheme
import com.tone3000.nam.viewmodel.RigViewModel
import java.util.Locale

class MainActivity : ComponentActivity() {

    private val viewModel: RigViewModel by viewModels()

    private val requestAudioPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Permission result handled cleanly before starting full-duplex Oboe stream */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) {
            requestAudioPermission.launch(Manifest.permission.RECORD_AUDIO)
        }

        setContent {
            val uiState by viewModel.uiState.collectAsState()
            val telemetry by viewModel.telemetry.collectAsState()
            val waveform by viewModel.waveform.collectAsState()

            BackHandler(enabled = uiState.currentTab != AppTab.INICIO && uiState.selectedSlotOverlayIndex == null) {
                viewModel.selectTab(AppTab.INICIO)
            }

            StudioRackTheme {
                val cordex = LocalCordexPalette.current
                val palette = LocalStudioRackPalette.current
                val strings = resolveCordexStrings(uiState.language)
                val isEn = uiState.language == AppLanguage.EN_US ||
                    (uiState.language == AppLanguage.SYSTEM && !Locale.getDefault().language.equals("pt", ignoreCase = true))
                var showGlobalSettings by remember { mutableStateOf(false) }
                var showBetaLabDialog by remember { mutableStateOf(false) }
                var showTunerSheet by remember { mutableStateOf(false) }
                var showMetronomeSheet by remember { mutableStateOf(false) }
                var showHeaderSceneMenu by remember { mutableStateOf(false) }
                var showRenameSceneDialog by remember { mutableStateOf(false) }
                var renameSceneDraft by remember(uiState.activeScene.id) {
                    mutableStateOf(uiState.activeScene.name)
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(cordex.chassisBg)
                        .statusBarsPadding()
                        .navigationBarsPadding()
                ) {
                    val stripBg = Brush.verticalGradient(listOf(cordex.cardBg, cordex.railBg))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(38.dp)
                            .background(stripBg)
                            .padding(horizontal = 12.dp)
                    ) {
                        Row(
                            modifier = Modifier.align(Alignment.CenterStart),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(if (uiState.engineRunning) palette.accentLedActive else palette.standbyLedColor)
                            )
                            Text(
                                text = "IONAM",
                                color = cordex.textPrimary,
                                fontSize = 12.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.4.sp
                            )

                            // Single quick RELEASE / BETA LAB channel toggle pill (100% solid)
                            val isBetaLab = uiState.channelMode == AppChannelMode.BETA_LAB
                            val pillBg = if (isBetaLab) Color(0xFF0369A1) else Color(0xFF242D3B)
                            val pillBorder = if (isBetaLab) Color(0xFF38BDF8) else Color(0xFF4B5B73)
                            Surface(
                                shape = RoundedCornerShape(5.dp),
                                color = pillBg,
                                border = BorderStroke(1.dp, pillBorder),
                                modifier = Modifier.tactileMechanicalPress { viewModel.toggleChannelMode() }
                            ) {
                                Text(
                                    text = uiState.channelMode.label,
                                    color = Color.White,
                                    fontSize = 9.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                            if (isBetaLab) {
                                Surface(
                                    shape = RoundedCornerShape(5.dp),
                                    color = if (uiState.hasBetaPass) Color(0xFF0369A1) else cordex.cardBg,
                                    border = BorderStroke(1.dp, Color(0xFF38BDF8)),
                                    modifier = Modifier.tactileMechanicalPress { showBetaLabDialog = true }
                                ) {
                                    Text(
                                        text = if (uiState.hasBetaPass) "PASS ON" else "PASS",
                                        color = if (uiState.hasBetaPass) Color.White else cordex.textSecondary,
                                        fontSize = 9.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        // Centered Primary Actions: + Nova Cena & Active Scene Dropdown
                        Row(
                            modifier = Modifier.align(Alignment.Center),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, Color.White),
                                modifier = Modifier.tactileMechanicalPress { viewModel.createNewScene() }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = null,
                                        tint = Color(0xFF0E1318),
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = strings.newScene.removePrefix("+").trim(),
                                        color = Color(0xFF0E1318),
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }

                            Box {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (showHeaderSceneMenu) Color.White else cordex.cardBg,
                                    border = BorderStroke(
                                        1.dp,
                                        if (showHeaderSceneMenu) Color.White else cordex.cardBorder
                                    ),
                                    modifier = Modifier.tactileMechanicalPress {
                                        showHeaderSceneMenu = !showHeaderSceneMenu
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Layers,
                                            contentDescription = null,
                                            tint = if (showHeaderSceneMenu) Color(0xFF0E1318) else cordex.textSecondary,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = uiState.activeScene.name,
                                            color = if (showHeaderSceneMenu) Color(0xFF0E1318) else cordex.textPrimary,
                                            fontSize = 10.sp,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.widthIn(max = 135.dp)
                                        )
                                        Text(
                                            text = "(${uiState.savedScenes.size})",
                                            color = if (showHeaderSceneMenu) Color(0xFF334155) else cordex.textSecondary,
                                            fontSize = 9.sp,
                                            fontFamily = FontFamily.Monospace,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                        Icon(
                                            imageVector = Icons.Default.KeyboardArrowDown,
                                            contentDescription = null,
                                            tint = if (showHeaderSceneMenu) Color(0xFF0E1318) else cordex.textSecondary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }
                                }

                                DropdownMenu(
                                    expanded = showHeaderSceneMenu,
                                    onDismissRequest = { showHeaderSceneMenu = false },
                                    modifier = Modifier
                                        .widthIn(min = 230.dp, max = 300.dp)
                                        .background(Color(0xFF141922))
                                ) {
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = if (isEn) "Save scene" else "Salvar cena",
                                                color = Color.White
                                            )
                                        },
                                        onClick = {
                                            viewModel.saveActiveScene()
                                            showHeaderSceneMenu = false
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text = if (isEn) "Rename scene" else "Renomear cena",
                                                color = Color.White
                                            )
                                        },
                                        onClick = {
                                            renameSceneDraft = uiState.activeScene.name
                                            showHeaderSceneMenu = false
                                            showRenameSceneDialog = true
                                        }
                                    )
                                    HorizontalDivider(color = Color(0xFF2C3545))
                                    uiState.savedScenes.forEach { scene ->
                                        val isCurrent = scene.id == uiState.activeScene.id
                                        val occupiedCount = scene.slots.count {
                                            it.moduleType != SlotModuleType.NONE &&
                                                (!it.namFilePath.isNullOrBlank() || it.dspKind != null)
                                        }
                                        DropdownMenuItem(
                                            text = {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(if (isCurrent) Color.White else Color.Transparent)
                                                        .padding(horizontal = 8.dp, vertical = 5.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Row(
                                                        modifier = Modifier.weight(1f),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(7.dp)
                                                                .clip(CircleShape)
                                                                .background(
                                                                    if (isCurrent) Color(0xFF059669) else Color(0xFF475569)
                                                                )
                                                        )
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(
                                                                text = scene.name,
                                                                color = if (isCurrent) Color(0xFF0E1318) else Color.White,
                                                                fontSize = 11.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                            Text(
                                                                text = "$occupiedCount mód · SUB ${scene.activeSubScene}",
                                                                color = if (isCurrent) Color(0xFF334155) else Color(0xFF94A3B8),
                                                                fontSize = 8.5.sp,
                                                                fontFamily = FontFamily.Monospace,
                                                                maxLines = 1
                                                            )
                                                        }
                                                    }
                                                        IconButton(
                                                            onClick = {
                                                                if (isCurrent) {
                                                                    viewModel.deleteCurrentScene()
                                                                } else {
                                                                    viewModel.deleteSavedScene(scene.id)
                                                                }
                                                            },
                                                            modifier = Modifier.size(22.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Default.Delete,
                                                                contentDescription = if (isEn) "Delete scene" else "Excluir cena",
                                                                tint = if (isCurrent) Color(0xFF334155) else Color(0xFF94A3B8),
                                                                modifier = Modifier.size(13.dp)
                                                            )
                                                        }
                                                    }
                                            },
                                            onClick = {
                                                viewModel.loadScene(scene)
                                                showHeaderSceneMenu = false
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.align(Alignment.CenterEnd),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            val isHighLatency = uiState.engineRunning && telemetry.latencyMs >= LATENCY_WARNING_THRESHOLD_MS
                            val isWarnLatency = uiState.engineRunning && telemetry.latencyMs >= TARGET_PRESET_LATENCY_MS
                            Text(
                                text = String.format(
                                    Locale.US,
                                    if (isHighLatency) "48kHz DSP %.0f%% %.1fms ⚠" else "48kHz DSP %.0f%% %.1fms",
                                    telemetry.dspLoadPercent,
                                    telemetry.latencyMs
                                ),
                                color = when {
                                    isHighLatency -> Color(0xFFF43F5E)
                                    isWarnLatency -> Color(0xFFF59E0B)
                                    else -> cordex.textSecondary
                                },
                                fontSize = 9.5.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.SemiBold,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                maxLines = 1,
                                softWrap = false
                            )

                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (uiState.ecoModeEnabled) Color(0xFF16A34A) else cordex.cardBg,
                                border = BorderStroke(
                                    1.dp,
                                    if (uiState.ecoModeEnabled) Color(0xFF22C55E) else cordex.cardBorder
                                ),
                                modifier = Modifier.tactileMechanicalPress {
                                    viewModel.setGlobalEcoMode(!uiState.ecoModeEnabled)
                                }
                            ) {
                                Text(
                                    text = if (uiState.ecoModeEnabled) "ECO ON" else "ECO",
                                    color = if (uiState.ecoModeEnabled) Color.White else cordex.textSecondary,
                                    fontSize = 9.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                )
                            }

                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (showGlobalSettings) Color.White else cordex.cardBg,
                                border = BorderStroke(1.dp, if (showGlobalSettings) Color.White else cordex.cardBorder),
                                modifier = Modifier.tactileMechanicalPress {
                                    showGlobalSettings = !showGlobalSettings
                                }
                            ) {
                                Box(
                                    modifier = Modifier.padding(5.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Settings,
                                        contentDescription = "Configurações",
                                        tint = if (showGlobalSettings) Color(0xFF0E1318) else cordex.textPrimary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                    HorizontalDivider(
                        color = cordex.faceplateBorder,
                        thickness = 1.5.dp
                    )

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        // Left Navigation Rail with point-to-point sliding highlight & vertical swipe scrubbing
                        val density = LocalDensity.current
                        val railItemHeightDp = 52.dp
                        val railItemGapDp = 8.dp
                        val railStrideDp = railItemHeightDp + railItemGapDp
                        val selectedTabIdx = AppTab.entries.indexOf(uiState.currentTab).coerceAtLeast(0)
                        val indicatorOffsetY by animateDpAsState(
                            targetValue = railStrideDp * selectedTabIdx,
                            animationSpec = spring(
                                stiffness = Spring.StiffnessMediumLow,
                                dampingRatio = Spring.DampingRatioNoBouncy
                            ),
                            label = "railIndicatorY"
                        )

                        Box(
                            modifier = Modifier
                                .width(72.dp)
                                .fillMaxHeight()
                                .background(cordex.railBg)
                                .padding(horizontal = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .pointerInput(Unit) {
                                        detectVerticalDragGestures { change, _ ->
                                            change.consume()
                                            val yDp = with(density) { change.position.y.toDp() }
                                            val idx = (yDp.value / railStrideDp.value).toInt()
                                                .coerceIn(0, AppTab.entries.lastIndex)
                                            val hitTab = AppTab.entries[idx]
                                            if (hitTab != uiState.currentTab) {
                                                viewModel.selectTab(hitTab)
                                            }
                                        }
                                    }
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color.White,
                                    border = BorderStroke(1.5.dp, Color.White),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(railItemHeightDp)
                                        .offset(y = indicatorOffsetY)
                                ) {}

                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(railItemGapDp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    AppTab.entries.forEach { tab ->
                                        val selected = uiState.currentTab == tab
                                        val icon = when (tab) {
                                            AppTab.INICIO -> Icons.Default.Home
                                            AppTab.CENAS -> Icons.Default.Tune
                                            AppTab.ACERVO -> Icons.Default.LibraryMusic
                                            AppTab.MONITOR -> Icons.Default.MonitorHeart
                                        }
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(railItemHeightDp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .tactileMechanicalPress { viewModel.selectTab(tab) },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                val tint = if (selected) Color(0xFF0E1318) else cordex.textSecondary
                                                if (tab == AppTab.CENAS) {
                                                    CenasNavIcon(
                                                        color = tint,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                } else {
                                                    Icon(
                                                        imageVector = icon,
                                                        contentDescription = tab.label,
                                                        tint = tint,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                Text(
                                                    text = when (tab) {
                                                        AppTab.INICIO -> strings.tabHome
                                                        AppTab.CENAS -> strings.tabScenes
                                                        AppTab.ACERVO -> strings.tabLibrary
                                                        AppTab.MONITOR -> strings.tabMonitor
                                                    },
                                                    color = tint,
                                                    fontSize = 9.sp,
                                                    fontFamily = FontFamily.Monospace,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        VerticalDivider(color = cordex.faceplateBorder, thickness = 1.5.dp)

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                        ) {
                            Row(modifier = Modifier.fillMaxSize()) {
                                Box(
                                    modifier = Modifier
                                        .width(5.dp)
                                        .fillMaxHeight()
                                        .background(cordex.railBg)
                                )
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .fillMaxHeight()
                                        .background(cordex.railGroove)
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                ) {
                                    AnimatedContent(
                                        targetState = uiState.currentTab,
                                        transitionSpec = {
                                            val forward = AppTab.entries.indexOf(targetState) >= AppTab.entries.indexOf(initialState)
                                            val enter = slideInVertically(
                                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                                            ) { fullHeight -> if (forward) fullHeight / 10 else -fullHeight / 10 }
                                            val exit = slideOutVertically(
                                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
                                            ) { fullHeight -> if (forward) -fullHeight / 10 else fullHeight / 10 }
                                            enter togetherWith exit
                                        },
                                        label = "cordexTabContent"
                                    ) { activeTab ->
                                        when (activeTab) {
                                            AppTab.INICIO -> InicioScreen(
                                                uiState = uiState,
                                                telemetry = telemetry,
                                                waveform = waveform,
                                                onToggleEngine = viewModel::toggleEngineRunning,
                                                onCreateNewScene = viewModel::createNewScene,
                                                onOpenAcervo = { viewModel.selectTab(AppTab.ACERVO) },
                                                onOpenCenas = { viewModel.selectTab(AppTab.CENAS) },
                                                onSetChannelMode = viewModel::setChannelMode,
                                                onOpenBetaLab = { showBetaLabDialog = true },
                                                onSetGlobalEcoMode = viewModel::setGlobalEcoMode,
                                                onSetAutoEcoProtection = viewModel::setAutoEcoProtection,
                                                onSetAudioInputSourceMode = viewModel::setAudioInputSourceMode,
                                                onSelectInputRoute = viewModel::setInputRoute,
                                                onSelectOutputRoute = viewModel::setOutputRoute,
                                                tunerSheetOpen = showTunerSheet,
                                                metronomeSheetOpen = showMetronomeSheet,
                                                onToggleTunerSheet = {
                                                    if (showTunerSheet) {
                                                        viewModel.setTunerState(false, false)
                                                        showTunerSheet = false
                                                    } else {
                                                        showGlobalSettings = false
                                                        showMetronomeSheet = false
                                                        showTunerSheet = true
                                                    }
                                                },
                                                onToggleMetronomeSheet = {
                                                    if (showMetronomeSheet) {
                                                        showMetronomeSheet = false
                                                    } else {
                                                        viewModel.setTunerState(false, false)
                                                        showGlobalSettings = false
                                                        showTunerSheet = false
                                                        showMetronomeSheet = true
                                                    }
                                                },
                                                onOpenGlobalSettings = { showGlobalSettings = true }
                                            )

                                            AppTab.CENAS -> CenasScreen(
                                                uiState = uiState,
                                                telemetry = telemetry,
                                                onToggleEcoMode = viewModel::setGlobalEcoMode,
                                                onRenameScene = viewModel::renameActiveScene,
                                                onCreateNewScene = viewModel::createNewScene,
                                                onCreateNewSceneNamed = viewModel::createNewSceneNamed,
                                                onSaveScene = viewModel::saveActiveScene,
                                                onLoadScene = viewModel::loadScene,
                                                onDeleteScene = viewModel::deleteSavedScene,
                                                onDeleteCurrentScene = viewModel::deleteCurrentScene,
                                                onSwitchSubScene = viewModel::switchSubScene,
                                                onUpdateMasterIo = viewModel::updateMasterIo,
                                                onApplyTemplateSlots = viewModel::applySceneTemplate,
                                                onOpenSlotOverlay = viewModel::openSlotOverlay,
                                                onCloseSlotOverlay = viewModel::closeSlotOverlay,
                                                onToggleSlotBypass = viewModel::toggleSlotBypass,
                                                onClearSlot = viewModel::clearSlot,
                                                onRemoveChainModule = viewModel::removeChainModule,
                                                onMoveChainModule = viewModel::moveChainModule,
                                                onMoveSlotToStagePosition = viewModel::moveSlotToStagePosition,
                                                onMoveAddButtonToStagePosition = viewModel::moveAddButtonToStagePosition,
                                                onUpdateSlotKnob = viewModel::updateSlotKnob,
                                                onToggleSlotEq = viewModel::toggleSlotEq,
                                                onUpdateSlotGate = viewModel::updateSlotGate,
                                                onAssignNamToSlot = viewModel::assignNamToSlot,
                                                onAssignDspToSlot = viewModel::assignDspToSlot,
                                                onHotSwapSlotVariant = viewModel::hotSwapSlotVariant,
                                                onSetSlotSlimmableSize = viewModel::setSlotSlimmableSize,
                                                onImportNamForSlot = viewModel::importNamForSlot,
                                                onToggleFavorite = viewModel::toggleAcervoFavorite,
                                                onSwapRoutingPositions = viewModel::swapRoutingPositions,
                                                onToggleDspChainNode = viewModel::toggleDspChainNode,
                                                onToggleDspNodeBypass = viewModel::toggleDspNodeBypass,
                                                onMoveChainNode = viewModel::moveChainNode,
                                                onUpdateChorusParams = viewModel::updateChorusParams,
                                                onUpdateDelayParams = viewModel::updateDelayParams,
                                                onUpdateReverbParams = viewModel::updateReverbParams,
                                                onUpdateCompressorParams = viewModel::updateCompressorParams,
                                                onSelectCompressorProfile = viewModel::setCompressorProfile,
                                                onUpdateWhammyParams = viewModel::updateWhammyParams,
                                                onSetWhammyMode = viewModel::setWhammyMode,
                                                onUpdateOctaverParams = viewModel::updateOctaverParams
                                            )

                                            AppTab.ACERVO -> AcervoScreen(
                                                uiState = uiState,
                                                onSelectCategory = viewModel::selectCategory,
                                                onSearchQueryChange = viewModel::updateSearchQuery,
                                                onImportNamUri = viewModel::importNamFromSaf,
                                                onImportFolderUri = viewModel::importFolderFromSaf,
                                                onDeleteAcervoGroup = viewModel::deleteAcervoGroup,
                                                onToggleFavorite = viewModel::toggleAcervoFavorite,
                                                onAssignNamToSlot = viewModel::assignNamToSlot
                                            )

                                            AppTab.MONITOR -> MonitorScreen(
                                                uiState = uiState,
                                                telemetry = telemetry
                                            )
                                        }
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .fillMaxHeight()
                                        .background(cordex.railGroove)
                                )
                                Box(
                                    modifier = Modifier
                                        .width(5.dp)
                                        .fillMaxHeight()
                                        .background(cordex.railBg)
                                )
                            }
                        }
                    }

                    if (showRenameSceneDialog) {
                        AlertDialog(
                            onDismissRequest = { showRenameSceneDialog = false },
                            containerColor = cordex.cardBg,
                            title = {
                                Text(
                                    text = if (isEn) "Rename scene" else "Renomear cena",
                                    color = cordex.textPrimary
                                )
                            },
                            text = {
                                OutlinedTextField(
                                    value = renameSceneDraft,
                                    onValueChange = { renameSceneDraft = it },
                                    singleLine = true,
                                    label = { Text(if (isEn) "Scene name" else "Nome da cena") }
                                )
                            },
                            confirmButton = {
                                TextButton(
                                    enabled = renameSceneDraft.isNotBlank(),
                                    onClick = {
                                        viewModel.renameActiveScene(renameSceneDraft.trim())
                                        viewModel.saveActiveScene()
                                        showRenameSceneDialog = false
                                    }
                                ) {
                                    Text(if (isEn) "SAVE" else "SALVAR", color = cordex.accent)
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { showRenameSceneDialog = false }) {
                                    Text(if (isEn) "CANCEL" else "CANCELAR", color = cordex.textSecondary)
                                }
                            }
                        )
                    }

                    if (showBetaLabDialog) {
                        BetaLabDialog(
                            channelMode = uiState.channelMode,
                            hasBetaPass = uiState.hasBetaPass,
                            isDebugBuild = uiState.isDebugBuild,
                            isEn = isEn,
                            onSetChannelMode = viewModel::setChannelMode,
                            onSetDebugBetaPass = viewModel::setDebugBetaPass,
                            onDismiss = { showBetaLabDialog = false }
                        )
                    }

                    if (showTunerSheet) {
                        TunerSheet(
                            isEn = isEn,
                            tunerActive = uiState.tunerActive,
                            monitorCleanSignal = uiState.tunerMonitorClean,
                            onSetTunerState = viewModel::setTunerState,
                            onDismiss = {
                                viewModel.setTunerState(false, false)
                                showTunerSheet = false
                            }
                        )
                    }

                    if (showMetronomeSheet) {
                        MetronomeSheet(
                            isEn = isEn,
                            onDismiss = { showMetronomeSheet = false }
                        )
                    }

                    uiState.pendingDistortionImport?.let { pending ->
                        AlertDialog(
                            onDismissRequest = viewModel::dismissPendingDistortionImport,
                            properties = DialogProperties(usePlatformDefaultWidth = false),
                            modifier = Modifier.fillMaxWidth(0.76f),
                            containerColor = Color(0xFF1A2028),
                            title = {
                                Text(
                                    text = if (isEn) "PEDAL / DISTORTION TYPE" else "TIPO DE DISTORÇÃO / PEDAL",
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Text(
                                        text = if (isEn) {
                                            "JSON metadata for \"${pending.fileLabel}\" did not specify Classic vs High Gain. Choose the pedal color:"
                                        } else {
                                            "O JSON de \"${pending.fileLabel}\" não especificou Classic vs High Gain. Escolha para aplicar a cor:"
                                        },
                                        color = Color(0xFFCBD5E1),
                                        fontSize = 11.sp
                                    )
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = Color(GearType.DISTORTION.faceplate),
                                            border = BorderStroke(2.dp, Color(GearType.DISTORTION.accentBorder)),
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable { viewModel.resolvePendingDistortionImport(GearType.DISTORTION) }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(10.dp),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .clip(RoundedCornerShape(7.dp))
                                                        .background(Color(0xFF0B0E14)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    StompBoxIcon(
                                                        tint = Color(GearType.DISTORTION.accentBorder),
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                                Column {
                                                    Text(
                                                        text = if (isEn) "Classic Distortion" else "Distorção Clássica",
                                                        color = Color(GearType.DISTORTION.ink),
                                                        fontSize = 11.5.sp,
                                                        fontWeight = FontWeight.ExtraBold
                                                    )
                                                    Text(
                                                        text = if (isEn) "Always Orange" else "Sempre Laranja",
                                                        color = Color(GearType.DISTORTION.ink),
                                                        fontSize = 9.5.sp,
                                                        fontFamily = FontFamily.Monospace,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }

                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = Color(GearType.DISTORTION_HIGH_GAIN.faceplate),
                                            border = BorderStroke(2.dp, Color(GearType.DISTORTION_HIGH_GAIN.accentBorder)),
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable { viewModel.resolvePendingDistortionImport(GearType.DISTORTION_HIGH_GAIN) }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(10.dp),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(34.dp)
                                                        .clip(RoundedCornerShape(7.dp))
                                                        .background(Color(0xFF0B0E14)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    ProCoRatIcon(
                                                        tint = Color(GearType.DISTORTION_HIGH_GAIN.accentBorder),
                                                        modifier = Modifier.size(20.dp)
                                                    )
                                                }
                                                Column {
                                                    Text(
                                                        text = if (isEn) "High Gain Distortion" else "Distorção High Gain",
                                                        color = Color(GearType.DISTORTION_HIGH_GAIN.ink),
                                                        fontSize = 11.5.sp,
                                                        fontWeight = FontWeight.ExtraBold
                                                    )
                                                    Text(
                                                        text = "Pro Co Whiteface RAT",
                                                        color = Color(GearType.DISTORTION_HIGH_GAIN.ink),
                                                        fontSize = 9.5.sp,
                                                        fontFamily = FontFamily.Monospace,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = Color(GearType.FUZZ.faceplate),
                                            border = BorderStroke(1.5.dp, Color(GearType.FUZZ.accentBorder)),
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable { viewModel.resolvePendingDistortionImport(GearType.FUZZ) }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                StompBoxIcon(
                                                    tint = Color(GearType.FUZZ.accentBorder),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = if (isEn) "Fuzz (Always Red)" else "Fuzz (Sempre Vermelho)",
                                                    color = Color(GearType.FUZZ.ink),
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }

                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = Color(GearType.OVERDRIVE.faceplate),
                                            border = BorderStroke(1.5.dp, Color(GearType.OVERDRIVE.accentBorder)),
                                            modifier = Modifier
                                                .weight(1f)
                                                .clickable { viewModel.resolvePendingDistortionImport(GearType.OVERDRIVE) }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                StompBoxIcon(
                                                    tint = Color(GearType.OVERDRIVE.accentBorder),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = if (isEn) "Overdrive (Always Green)" else "Overdrive (Sempre Verde)",
                                                    color = Color(GearType.OVERDRIVE.ink),
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            },
                            confirmButton = {},
                            dismissButton = {
                                TextButton(onClick = viewModel::dismissPendingDistortionImport) {
                                    Text(
                                        text = if (isEn) "CANCEL" else "CANCELAR",
                                        color = Color(0xFF94A3B8),
                                        fontFamily = FontFamily.Monospace
                                    )
                                }
                            }
                        )
                    }

                    if (showGlobalSettings) {
                        AlertDialog(
                            onDismissRequest = { showGlobalSettings = false },
                            properties = DialogProperties(usePlatformDefaultWidth = false),
                            modifier = Modifier.fillMaxWidth(0.84f),
                            containerColor = cordex.cardBg,
                            title = {
                                Text(
                                    text = "CONFIGURAÇÕES • IONAM",
                                    color = cordex.textPrimary,
                                    fontSize = 12.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            text = {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    // Coluna 1: Canal + Idioma
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "CANAL / VERSÃO",
                                                    color = cordex.textSecondary,
                                                    fontSize = 9.5.sp,
                                                    fontFamily = FontFamily.Monospace
                                                )
                                                Text(
                                                    text = "ABRIR LAB ▸",
                                                    color = Color(0xFFFBBF24),
                                                    fontSize = 9.5.sp,
                                                    fontFamily = FontFamily.Monospace,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.clickable {
                                                        showGlobalSettings = false
                                                        showBetaLabDialog = true
                                                    }
                                                )
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                AppChannelMode.entries.forEach { mode ->
                                                    val sel = uiState.channelMode == mode
                                                    val isBeta = mode == AppChannelMode.BETA_LAB
                                                    val selBg = if (isBeta) Color(0xFF0369A1) else Color.White
                                                    val selBorder = if (isBeta) Color(0xFF38BDF8) else Color.White
                                                    val selInk = if (isBeta) Color.White else Color(0xFF0E1318)
                                                    Surface(
                                                        shape = RoundedCornerShape(6.dp),
                                                        color = if (sel) selBg else cordex.chassisBg,
                                                        border = BorderStroke(1.dp, if (sel) selBorder else cordex.cardBorder),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .clickable { viewModel.setChannelMode(mode) }
                                                    ) {
                                                        Text(
                                                            text = mode.label,
                                                            color = if (sel) selInk else cordex.textSecondary,
                                                            fontSize = 9.5.sp,
                                                            fontFamily = FontFamily.Monospace,
                                                            fontWeight = FontWeight.Bold,
                                                            maxLines = 1,
                                                            modifier = Modifier.padding(vertical = 7.dp, horizontal = 6.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(
                                                text = "IDIOMA / LANGUAGE",
                                                color = cordex.textSecondary,
                                                fontSize = 9.5.sp,
                                                fontFamily = FontFamily.Monospace
                                            )
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                AppLanguage.entries.forEach { lang ->
                                                    val sel = uiState.language == lang
                                                    Surface(
                                                        shape = RoundedCornerShape(6.dp),
                                                        color = if (sel) Color.White else cordex.chassisBg,
                                                        border = BorderStroke(1.dp, if (sel) Color.White else cordex.cardBorder),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .clickable { viewModel.setLanguage(lang) }
                                                    ) {
                                                        Text(
                                                            text = lang.label,
                                                            color = if (sel) Color(0xFF0E1318) else cordex.textSecondary,
                                                            fontSize = 9.5.sp,
                                                            fontFamily = FontFamily.Monospace,
                                                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                                                            maxLines = 1,
                                                            modifier = Modifier.padding(vertical = 7.dp, horizontal = 5.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // Coluna 2: 2º Plano + Auto-Eco + Bateria
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(
                                                text = "2º PLANO / TELA APAGADA",
                                                color = cordex.textSecondary,
                                                fontSize = 9.5.sp,
                                                fontFamily = FontFamily.Monospace
                                            )
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                listOf(true to "MANTER LIVE", false to "PAUSAR").forEach { (keep, label) ->
                                                    val sel = uiState.keepLiveInBackground == keep
                                                    Surface(
                                                        shape = RoundedCornerShape(6.dp),
                                                        color = if (sel) Color.White else cordex.chassisBg,
                                                        border = BorderStroke(1.dp, if (sel) Color.White else cordex.cardBorder),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .clickable { viewModel.setKeepLiveInBackground(keep) }
                                                    ) {
                                                        Text(
                                                            text = label,
                                                            color = if (sel) Color(0xFF0E1318) else cordex.textSecondary,
                                                            fontSize = 9.5.sp,
                                                            fontFamily = FontFamily.Monospace,
                                                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                                                            maxLines = 1,
                                                            modifier = Modifier.padding(vertical = 7.dp, horizontal = 5.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }

                                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                            Text(
                                                text = "PROTEÇÃO AUTO-ECO (2+ SLOTS)",
                                                color = cordex.textSecondary,
                                                fontSize = 9.5.sp,
                                                fontFamily = FontFamily.Monospace
                                            )
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                listOf(true to "ATIVO", false to "MANUAL").forEach { (auto, label) ->
                                                    val sel = uiState.autoEcoProtection == auto
                                                    Surface(
                                                        shape = RoundedCornerShape(6.dp),
                                                        color = if (sel) Color.White else cordex.chassisBg,
                                                        border = BorderStroke(1.dp, if (sel) Color.White else cordex.cardBorder),
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .clickable { viewModel.setAutoEcoProtection(auto) }
                                                    ) {
                                                        Text(
                                                            text = label,
                                                            color = if (sel) Color(0xFF0E1318) else cordex.textSecondary,
                                                            fontSize = 9.5.sp,
                                                            fontFamily = FontFamily.Monospace,
                                                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Normal,
                                                            maxLines = 1,
                                                            modifier = Modifier.padding(vertical = 7.dp, horizontal = 6.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = cordex.chassisBg,
                                                border = BorderStroke(1.dp, cordex.cardBorder),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        runCatching {
                                                            val intent = Intent(
                                                                Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                                                                Uri.parse("package:$packageName")
                                                            )
                                                            startActivity(intent)
                                                        }
                                                    }
                                            ) {
                                                Text(
                                                    text = "OTIMIZAÇÃO DE BATERIA (HYPEROS / ANDROID 15)",
                                                    color = cordex.textPrimary,
                                                    fontSize = 8.5.sp,
                                                    fontFamily = FontFamily.Monospace,
                                                    maxLines = 1,
                                                    modifier = Modifier.padding(vertical = 6.dp, horizontal = 8.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            },
                            confirmButton = {
                                TextButton(onClick = { showGlobalSettings = false }) {
                                    Text("FECHAR", color = cordex.accent, fontFamily = FontFamily.Monospace)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
