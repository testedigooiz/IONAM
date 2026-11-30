package com.tone3000.nam

import android.Manifest
import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import androidx.core.content.ContextCompat
import com.tone3000.nam.model.AppLanguage
import com.tone3000.nam.model.AppTab
import com.tone3000.nam.model.OrientationLock
import com.tone3000.nam.model.RouteChangePolicy
import com.tone3000.nam.ui.components.CenasNavIcon
import com.tone3000.nam.ui.components.MinimalHudLight
import com.tone3000.nam.ui.components.tactileMechanicalPress
import com.tone3000.nam.ui.i18n.resolveCordexStrings
import com.tone3000.nam.ui.screens.AcervoScreen
import com.tone3000.nam.ui.screens.light.CenasLightScreen
import com.tone3000.nam.ui.screens.CenasScreen
import com.tone3000.nam.ui.screens.InicioScreen
import com.tone3000.nam.ui.screens.MonitorScreen
import com.tone3000.nam.ui.theme.LocalCordexPalette
import com.tone3000.nam.ui.theme.LocalStudioRackPalette
import com.tone3000.nam.ui.theme.StudioRackTheme
import com.tone3000.nam.viewmodel.RigViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: RigViewModel by viewModels()

    private val requestAudioPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* Permission result handled cleanly before starting full-duplex Oboe stream */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) {
            requestAudioPermission.launch(Manifest.permission.RECORD_AUDIO)
        }

        setContent {
            val uiState by viewModel.uiState.collectAsState()
            val telemetry by viewModel.telemetry.collectAsState()

            BackHandler(enabled = uiState.currentTab != AppTab.INICIO && uiState.selectedSlotOverlayIndex == null) {
                viewModel.selectTab(AppTab.INICIO)
            }

            StudioRackTheme(darkTheme = uiState.isDarkTheme) {
                val cordex = LocalCordexPalette.current
                val palette = LocalStudioRackPalette.current
                val strings = resolveCordexStrings(uiState.language)
                val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
                var showGlobalSettings by remember { mutableStateOf(false) }

                LaunchedEffect(uiState.orientationLock) {
                    requestedOrientation = when (uiState.orientationLock) {
                        OrientationLock.AUTO -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                        OrientationLock.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                        OrientationLock.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(cordex.chassisBg)
                        .statusBarsPadding()
                        .navigationBarsPadding()
                ) {
                    // Global Hardware Status Strip (Cordex OS #26 — 38.dp, driven by LocalCordexPalette)
                    val stripBg = Brush.verticalGradient(listOf(cordex.cardBg, cordex.railBg))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(38.dp)
                            .background(stripBg)
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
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
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (uiState.isDarkTheme) {
                                Text(
                                    text = String.format(
                                        Locale.US,
                                        "48kHz / 240f  DSP %.0f%%  %.1fms",
                                        telemetry.dspLoadPercent,
                                        telemetry.latencyMs
                                    ),
                                    color = cordex.textSecondary,
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.SemiBold,
                                    style = TextStyle(fontFeatureSettings = "tnum")
                                )
                            } else {
                                MinimalHudLight(dspLoadPercent = telemetry.dspLoadPercent)
                            }
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = cordex.cardBg,
                                border = BorderStroke(1.dp, cordex.cardBorder),
                                modifier = Modifier.tactileMechanicalPress { showGlobalSettings = true }
                            ) {
                                Box(
                                    modifier = Modifier.padding(6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Settings,
                                        contentDescription = "Configurações",
                                        tint = cordex.textPrimary,
                                        modifier = Modifier.size(15.dp)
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
                        if (isLandscape) {
                            // Clean Hardware Left Rail driven by LocalCordexPalette
                            Column(
                                modifier = Modifier
                                    .width(72.dp)
                                    .fillMaxHeight()
                                    .background(cordex.railBg)
                                    .padding(vertical = 8.dp, horizontal = 6.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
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
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (selected) cordex.selectedBg else Color.Transparent,
                                        border = if (selected) BorderStroke(1.5.dp, cordex.selectedBorder) else null,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .tactileMechanicalPress { viewModel.selectTab(tab) }
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(vertical = 7.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(3.dp)
                                        ) {
                                            val tint = if (selected) cordex.accent else cordex.textSecondary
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
                                                color = if (selected) cordex.accent else cordex.textSecondary,
                                                fontSize = 9.sp,
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                            VerticalDivider(color = cordex.faceplateBorder, thickness = 1.5.dp)
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize()
                        ) {
                            // Hardware side rack rails + inner grooves driven by LocalCordexPalette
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
                                    when (uiState.currentTab) {
                                        AppTab.INICIO -> InicioScreen(
                                            uiState = uiState,
                                            telemetry = telemetry,
                                            onToggleEngine = viewModel::toggleEngineRunning,
                                            onSetTunerState = viewModel::setTunerState,
                                            onCreateNewScene = viewModel::createNewScene,
                                            onOpenAcervo = { viewModel.selectTab(AppTab.ACERVO) },
                                            onOpenCenas = { viewModel.selectTab(AppTab.CENAS) },
                                            onSelectSavedScene = viewModel::loadScene,
                                            onDeleteSavedScene = viewModel::deleteSavedScene,
                                            onToggleTheme = viewModel::toggleTheme,
                                            onSetGlobalEcoMode = viewModel::setGlobalEcoMode,
                                            onSetAutoEcoProtection = viewModel::setAutoEcoProtection,
                                            onSelectInputRoute = viewModel::setInputRoute,
                                            onSelectOutputRoute = viewModel::setOutputRoute,
                                            onUpdateMasterIo = viewModel::updateMasterIo,
                                            onOpenGlobalSettings = { showGlobalSettings = true }
                                        )

                                        AppTab.CENAS -> if (uiState.isDarkTheme) {
                                            CenasScreen(
                                                uiState = uiState,
                                                onRenameScene = viewModel::renameActiveScene,
                                                onCreateNewScene = viewModel::createNewScene,
                                                onCreateNewSceneNamed = viewModel::createNewSceneNamed,
                                                onSaveScene = viewModel::saveActiveScene,
                                                onLoadScene = viewModel::loadScene,
                                                onDeleteScene = viewModel::deleteSavedScene,
                                                onDeleteCurrentScene = viewModel::deleteCurrentScene,
                                                onSwitchSubScene = viewModel::switchSubScene,
                                                onOpenSlotOverlay = viewModel::openSlotOverlay,
                                                onCloseSlotOverlay = viewModel::closeSlotOverlay,
                                                onToggleSlotBypass = viewModel::toggleSlotBypass,
                                                onClearSlot = viewModel::clearSlot,
                                                onRemoveChainModule = viewModel::removeChainModule,
                                                onMoveChainModule = viewModel::moveChainModule,
                                                onUpdateSlotKnob = viewModel::updateSlotKnob,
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
                                            )
                                        } else {
                                            CenasLightScreen(
                                                uiState = uiState,
                                                onRenameScene = viewModel::renameActiveScene,
                                                onCreateNewScene = viewModel::createNewScene,
                                                onCreateNewSceneNamed = viewModel::createNewSceneNamed,
                                                onSaveScene = viewModel::saveActiveScene,
                                                onLoadScene = viewModel::loadScene,
                                                onDeleteScene = viewModel::deleteSavedScene,
                                                onDeleteCurrentScene = viewModel::deleteCurrentScene,
                                                onSwitchSubScene = viewModel::switchSubScene,
                                                onOpenSlotOverlay = viewModel::openSlotOverlay,
                                                onCloseSlotOverlay = viewModel::closeSlotOverlay,
                                                onToggleSlotBypass = viewModel::toggleSlotBypass,
                                                onClearSlot = viewModel::clearSlot,
                                                onRemoveChainModule = viewModel::removeChainModule,
                                                onMoveChainModule = viewModel::moveChainModule,
                                                onUpdateSlotKnob = viewModel::updateSlotKnob,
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
                                                onSelectCompressorProfile = viewModel::setCompressorProfile
                                            )
                                        }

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

                    if (!isLandscape) {
                        HorizontalDivider(color = cordex.faceplateBorder, thickness = 1.5.dp)
                        // Clean Hardware Bottom Bar driven by LocalCordexPalette
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(56.dp)
                                .background(cordex.railBg)
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceAround
                        ) {
                            AppTab.entries.forEach { tab ->
                                val selected = uiState.currentTab == tab
                                val icon = when (tab) {
                                    AppTab.INICIO -> Icons.Default.Home
                                    AppTab.CENAS -> Icons.Default.Tune
                                    AppTab.ACERVO -> Icons.Default.LibraryMusic
                                    AppTab.MONITOR -> Icons.Default.MonitorHeart
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (selected) cordex.selectedBg else Color.Transparent,
                                    border = if (selected) BorderStroke(1.5.dp, cordex.selectedBorder) else null,
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 3.dp)
                                        .tactileMechanicalPress { viewModel.selectTab(tab) }
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 6.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        val tint = if (selected) cordex.accent else cordex.textSecondary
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
                                            color = if (selected) cordex.accent else cordex.textSecondary,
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
                    if (showGlobalSettings) {
                        AlertDialog(
                            onDismissRequest = { showGlobalSettings = false },
                            containerColor = cordex.cardBg,
                            title = {
                                Text(
                                    text = "CONFIGURAÇÕES • IONAM",
                                    color = cordex.textPrimary,
                                    fontSize = 13.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Medium
                                )
                            },
                            text = {
                                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    // 0. Idioma (troca imediata sem reiniciar motor C++/Oboe)
                                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Text(
                                            text = "IDIOMA / LANGUAGE",
                                            color = cordex.textSecondary,
                                            fontSize = 10.sp,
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
                                                    color = if (sel) cordex.selectedBg else cordex.chassisBg,
                                                    border = BorderStroke(
                                                        1.dp,
                                                        if (sel) cordex.accent else cordex.cardBorder
                                                    ),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clickable { viewModel.setLanguage(lang) }
                                                ) {
                                                    Text(
                                                        text = lang.label,
                                                        color = if (sel) cordex.textPrimary else cordex.textSecondary,
                                                        fontSize = 10.sp,
                                                        fontFamily = FontFamily.Monospace,
                                                        modifier = Modifier.padding(vertical = 7.dp, horizontal = 6.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // 1. Trava de Direção
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = "TRAVA DE DIREÇÃO",
                                            color = cordex.textSecondary,
                                            fontSize = 10.sp,
                                            fontFamily = FontFamily.Monospace
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            OrientationLock.entries.forEach { lock ->
                                                val sel = uiState.orientationLock == lock
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = if (sel) cordex.selectedBg else cordex.chassisBg,
                                                    border = BorderStroke(
                                                        1.dp,
                                                        if (sel) cordex.accent else cordex.cardBorder
                                                    ),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clickable { viewModel.setOrientationLock(lock) }
                                                ) {
                                                    Text(
                                                        text = lock.label,
                                                        color = if (sel) cordex.textPrimary else cordex.textSecondary,
                                                        fontSize = 10.sp,
                                                        fontFamily = FontFamily.Monospace,
                                                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // 2. Tema da Interface
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = "TEMA DA INTERFACE",
                                            color = cordex.textSecondary,
                                            fontSize = 10.sp,
                                            fontFamily = FontFamily.Monospace
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            listOf(true to "ESCURO", false to "CLARO").forEach { (dark, label) ->
                                                val sel = uiState.isDarkTheme == dark
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = if (sel) cordex.selectedBg else cordex.chassisBg,
                                                    border = BorderStroke(
                                                        1.dp,
                                                        if (sel) cordex.accent else cordex.cardBorder
                                                    ),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clickable {
                                                            if (uiState.isDarkTheme != dark) viewModel.toggleTheme()
                                                        }
                                                ) {
                                                    Text(
                                                        text = label,
                                                        color = if (sel) cordex.textPrimary else cordex.textSecondary,
                                                        fontSize = 10.sp,
                                                        fontFamily = FontFamily.Monospace,
                                                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // 3. Tela Apagada / 2º Plano + Troca de Rota + Bateria
                                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Text(
                                            text = "2º PLANO / TELA APAGADA",
                                            color = cordex.textSecondary,
                                            fontSize = 10.sp,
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
                                                    color = if (sel) cordex.selectedBg else cordex.chassisBg,
                                                    border = BorderStroke(1.dp, if (sel) cordex.accent else cordex.cardBorder),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clickable { viewModel.setKeepLiveInBackground(keep) }
                                                ) {
                                                    Text(
                                                        text = label,
                                                        color = if (sel) cordex.textPrimary else cordex.textSecondary,
                                                        fontSize = 10.sp,
                                                        fontFamily = FontFamily.Monospace,
                                                        modifier = Modifier.padding(vertical = 7.dp, horizontal = 6.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // 4. Proteção Auto-Eco + Otimização de Bateria
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = "PROTEÇÃO AUTO-ECO (2+ SLOTS)",
                                            color = cordex.textSecondary,
                                            fontSize = 10.sp,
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
                                                    color = if (sel) cordex.selectedBg else cordex.chassisBg,
                                                    border = BorderStroke(
                                                        1.dp,
                                                        if (sel) cordex.accent else cordex.cardBorder
                                                    ),
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clickable { viewModel.setAutoEcoProtection(auto) }
                                                ) {
                                                    Text(
                                                        text = label,
                                                        color = if (sel) cordex.textPrimary else cordex.textSecondary,
                                                        fontSize = 10.sp,
                                                        fontFamily = FontFamily.Monospace,
                                                        modifier = Modifier.padding(vertical = 7.dp, horizontal = 8.dp)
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
                                                fontSize = 9.sp,
                                                fontFamily = FontFamily.Monospace,
                                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 8.dp)
                                            )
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
