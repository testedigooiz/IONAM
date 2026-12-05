package com.tone3000.nam.ui.screens.cenas

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColor
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.tone3000.nam.data.NamGrouping
import com.tone3000.nam.dsp.DspCallbacks
import com.tone3000.nam.model.AppLanguage
import com.tone3000.nam.model.ChorusParams
import com.tone3000.nam.model.CompressorParams
import com.tone3000.nam.model.CompressorProfile
import com.tone3000.nam.model.DelayParams
import com.tone3000.nam.model.DspEffectKind
import com.tone3000.nam.model.KnobIndex
import com.tone3000.nam.model.MasterIoState
import com.tone3000.nam.model.NamAssetItem
import com.tone3000.nam.model.OctaverParams
import com.tone3000.nam.model.ReverbParams
import com.tone3000.nam.model.RigScene
import com.tone3000.nam.model.RigUiState
import com.tone3000.nam.model.SlotModuleType
import com.tone3000.nam.model.SlotState
import com.tone3000.nam.model.TelemetrySnapshot
import com.tone3000.nam.model.WhammyMode
import com.tone3000.nam.model.WhammyParams
import com.tone3000.nam.ui.components.VariantPickerDialog

@Suppress("UNUSED_PARAMETER")
@Composable
fun CenasUnifiedScreen(
    uiState: RigUiState,
    telemetry: TelemetrySnapshot = TelemetrySnapshot.silence(),
    onToggleEcoMode: ((Boolean) -> Unit)? = null,
    onRenameScene: (String) -> Unit,
    onCreateNewSceneNamed: (String) -> Unit,
    onSaveScene: () -> Unit,
    onLoadScene: (RigScene) -> Unit,
    onDeleteCurrentScene: () -> Unit,
    onSwitchSubScene: (String) -> Unit = {},
    onUpdateMasterIo: ((MasterIoState) -> MasterIoState) -> Unit = {},
    onApplyTemplateSlots: (List<SlotState>, String) -> Unit = { _, _ -> },
    onToggleSlotBypass: (Int) -> Unit,
    onRemoveChainModule: (Int) -> Unit,
    onMoveChainModule: (Int, Int) -> Unit,
    onUpdateSlotKnob: (Int, KnobIndex, Float) -> Unit,
    onToggleSlotEq: (Int) -> Unit = {},
    onUpdateSlotGate: (Int, Boolean, Float) -> Unit,
    onAssignNamToSlot: (NamAssetItem, Int) -> Unit,
    onAssignDspToSlot: (DspEffectKind, Int) -> Unit,
    onHotSwapSlotVariant: (Int, NamAssetItem) -> Unit,
    onImportNamForSlot: (Uri, Int) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onUpdateChorusParams: (Int, (ChorusParams) -> ChorusParams) -> Unit = { _, _ -> },
    onUpdateDelayParams: (Int, (DelayParams) -> DelayParams) -> Unit = { _, _ -> },
    onUpdateReverbParams: (Int, (ReverbParams) -> ReverbParams) -> Unit = { _, _ -> },
    onUpdateCompressorParams: (Int, (CompressorParams) -> CompressorParams) -> Unit = { _, _ -> },
    onSelectCompressorProfile: (Int, CompressorProfile) -> Unit = { _, _ -> },
    onUpdateWhammyParams: (Int, (WhammyParams) -> WhammyParams) -> Unit = { _, _ -> },
    onSetWhammyMode: (Int, WhammyMode) -> Unit = { _, _ -> },
    onUpdateOctaverParams: (Int, (OctaverParams) -> OctaverParams) -> Unit = { _, _ -> }
) {
    val tokens = DarkCenasTokens
    val isEn = when (uiState.language) {
        AppLanguage.EN_US -> true
        AppLanguage.PT_BR -> false
        AppLanguage.SYSTEM -> !java.util.Locale.getDefault().language.equals("pt", ignoreCase = true)
    }

    val orderedSlots = remember(uiState.activeScene.slots, uiState.activeScene.routingOrder) {
        val slots = uiState.activeScene.slots
        val order = uiState.activeScene.routingOrder
        val ordered = if (order.isNotEmpty()) {
            order.mapNotNull { idx -> slots.getOrNull(idx) }
        } else {
            slots
        }
        ordered.filter { it.moduleType != SlotModuleType.NONE }
    }

    var inspectTarget by remember { mutableStateOf<CenasInspectTarget>(CenasInspectTarget.SlotNode(0)) }
    var showTemplatesPicker by remember { mutableStateOf(false) }
    var chainPage by remember { mutableIntStateOf(0) }
    var addTargetSlotIndex by remember { mutableIntStateOf(0) }

    val railPage = remember(orderedSlots, chainPage) {
        buildRailPageItems(orderedSlots, chainPage, RAIL_SLOTS_PER_PAGE)
    }

    val effectiveSlotIndex = (inspectTarget as? CenasInspectTarget.SlotNode)?.slotIndex ?: 0
    val safeSelectedSlot = remember(orderedSlots, effectiveSlotIndex) {
        orderedSlots.firstOrNull { it.slotIndex == effectiveSlotIndex } ?: orderedSlots.firstOrNull()
    }
    val selectedOrderIndex = remember(orderedSlots, safeSelectedSlot) {
        if (safeSelectedSlot == null) -1 else orderedSlots.indexOfFirst { it.slotIndex == safeSelectedSlot.slotIndex }
    }

    val siblingVariants = remember(uiState.acervoItems, safeSelectedSlot?.namFilePath, safeSelectedSlot?.namGroupId) {
        if (safeSelectedSlot != null && !safeSelectedSlot.namFilePath.isNullOrBlank()) {
            NamGrouping.resolveSiblingVariants(uiState.acervoItems, safeSelectedSlot.namFilePath, safeSelectedSlot.namGroupId)
        } else {
            emptyList()
        }
    }
    val currentVarIdx = remember(siblingVariants, safeSelectedSlot?.namFilePath) {
        if (siblingVariants.isNotEmpty() && safeSelectedSlot?.namFilePath != null) {
            siblingVariants.indexOfFirst { it.filePath == safeSelectedSlot.namFilePath }.coerceAtLeast(0)
        } else 0
    }
    val currentVarItem = remember(siblingVariants, safeSelectedSlot?.namFilePath) {
        siblingVariants.firstOrNull { it.filePath == safeSelectedSlot?.namFilePath }
    }

    var showNewSceneDialog by remember { mutableStateOf(false) }
    var newSceneNameInput by remember { mutableStateOf("") }
    var showRenameDialog by remember { mutableStateOf(false) }
    var renameSceneInput by remember { mutableStateOf("") }
    var showDeleteConfirmDialog by remember { mutableStateOf(false) }
    var showVariantPicker by remember { mutableStateOf(false) }
    var showAddSheet by remember { mutableStateOf(false) }

    val safLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let {
            val targetIdx = addTargetSlotIndex.coerceAtLeast(0)
            onImportNamForSlot(it, targetIdx)
            inspectTarget = CenasInspectTarget.SlotNode(targetIdx)
            showTemplatesPicker = false
            showAddSheet = false
        }
    }

    val selectedSlotIdx = safeSelectedSlot?.slotIndex ?: -1
    val dspCallbacks = remember(
        selectedSlotIdx,
        onUpdateChorusParams,
        onUpdateDelayParams,
        onUpdateReverbParams,
        onUpdateCompressorParams,
        onSelectCompressorProfile,
        onUpdateWhammyParams,
        onSetWhammyMode,
        onUpdateOctaverParams
    ) {
        if (selectedSlotIdx < 0) {
            DspCallbacks()
        } else {
            DspCallbacks(
                onUpdateChorus = { fn -> onUpdateChorusParams(selectedSlotIdx, fn) },
                onUpdateDelay = { fn -> onUpdateDelayParams(selectedSlotIdx, fn) },
                onUpdateReverb = { fn -> onUpdateReverbParams(selectedSlotIdx, fn) },
                onUpdateCompressor = { fn -> onUpdateCompressorParams(selectedSlotIdx, fn) },
                onSelectCompressorProfile = { prof -> onSelectCompressorProfile(selectedSlotIdx, prof) },
                onUpdateWhammy = { fn -> onUpdateWhammyParams(selectedSlotIdx, fn) },
                onSelectWhammyMode = { mode -> onSetWhammyMode(selectedSlotIdx, mode) },
                onUpdateOctaver = { fn -> onUpdateOctaverParams(selectedSlotIdx, fn) }
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0B0D10))
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            CenasTopHeader(
                tokens = tokens,
                activeScene = uiState.activeScene,
                canDeleteScene = uiState.savedScenes.size > 1,
                isEn = isEn,
                activeModuleCount = orderedSlots.size,
                engineRunning = uiState.engineRunning,
                ecoModeEnabled = uiState.ecoModeEnabled,
                telemetry = telemetry,
                onToggleEcoMode = onToggleEcoMode,
                onRequestRenameScene = {
                    renameSceneInput = uiState.activeScene.name
                    showRenameDialog = true
                },
                onRequestDeleteScene = { showDeleteConfirmDialog = true },
                onToggleTemplates = { showTemplatesPicker = !showTemplatesPicker },
                onSaveScene = onSaveScene
            )

            // Full-Width Top Rail + Bottom Faceplate
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CenasSignalRail(
                    tokens = tokens,
                    railPage = railPage,
                    masterIo = uiState.activeScene.masterIo,
                    telemetry = telemetry,
                    engineRunning = uiState.engineRunning,
                    inspectTarget = inspectTarget,
                    acervoItems = uiState.acervoItems,
                    onSelectTarget = { target ->
                        showTemplatesPicker = false
                        inspectTarget = target
                    },
                    onToggleSlotBypass = onToggleSlotBypass,
                    onOpenAddAtSlot = { slotIdx ->
                        addTargetSlotIndex = slotIdx
                        showAddSheet = true
                    },
                    onPrevBank = { chainPage = (railPage.page - 1).coerceAtLeast(0) },
                    onNextBank = { chainPage = (railPage.page + 1).coerceAtMost(railPage.totalPages - 1) },
                    onAdjustInputGainDb = { gain -> onUpdateMasterIo { it.copy(inputGainDb = gain) } }
                )

                CenasInspectorPanel(
                    tokens = tokens,
                    isEn = isEn,
                    inspectTarget = inspectTarget,
                    showTemplatesPicker = showTemplatesPicker,
                    selectedSlot = safeSelectedSlot,
                    selectedOrderIndex = selectedOrderIndex,
                    orderedCount = orderedSlots.size,
                    masterIo = uiState.activeScene.masterIo,
                    telemetry = telemetry,
                    engineRunning = uiState.engineRunning,
                    acervoItems = uiState.acervoItems,
                    siblingVariants = siblingVariants,
                    currentVarIdx = currentVarIdx,
                    currentVarItem = currentVarItem,
                    dspEffects = safeSelectedSlot?.dspParams ?: uiState.activeScene.dspEffects,
                    dspCallbacks = dspCallbacks,
                    onCloseTemplates = { showTemplatesPicker = false },
                    onApplyTemplate = { templateId ->
                        val tplSlots = resolveTemplateSlots(templateId, uiState.acervoItems)
                        if (tplSlots.isNotEmpty()) {
                            onApplyTemplateSlots(tplSlots, templateId.titlePt)
                            showTemplatesPicker = false
                            inspectTarget = CenasInspectTarget.SlotNode(0)
                            chainPage = 0
                        }
                    },
                    onUpdateMasterIo = onUpdateMasterIo,
                    onOpenAddAtSlot = { slotIdx ->
                        addTargetSlotIndex = slotIdx
                        showAddSheet = true
                    },
                    onMoveLeft = {
                        if (selectedOrderIndex > 0) {
                            onMoveChainModule(selectedOrderIndex, selectedOrderIndex - 1)
                            inspectTarget = CenasInspectTarget.SlotNode(selectedOrderIndex - 1)
                        }
                    },
                    onMoveRight = {
                        if (selectedOrderIndex >= 0 && selectedOrderIndex < orderedSlots.lastIndex) {
                            onMoveChainModule(selectedOrderIndex, selectedOrderIndex + 1)
                            inspectTarget = CenasInspectTarget.SlotNode(selectedOrderIndex + 1)
                        }
                    },
                    onSwapModule = { slotIdx ->
                        addTargetSlotIndex = slotIdx
                        showAddSheet = true
                    },
                    onRemoveModule = {
                        if (selectedOrderIndex >= 0) {
                            onRemoveChainModule(selectedOrderIndex)
                            val nextIdx = (selectedOrderIndex - 1).coerceAtLeast(0)
                            inspectTarget = CenasInspectTarget.SlotNode(nextIdx)
                        }
                    },
                    onToggleSlotBypass = onToggleSlotBypass,
                    onToggleSlotEq = onToggleSlotEq,
                    onUpdateSlotKnob = onUpdateSlotKnob,
                    onUpdateSlotGate = onUpdateSlotGate,
                    onHotSwapSlotVariant = onHotSwapSlotVariant,
                    onToggleFavorite = onToggleFavorite,
                    onOpenVariantPicker = { showVariantPicker = true },
                    modifier = Modifier.weight(1f)
                )
            }

            // Bottom Hardware Scribble-Strip Footswitches (A / B / C)
            CenasSubSceneFootbar(
                tokens = tokens,
                activeScene = uiState.activeScene,
                acervoItems = uiState.acervoItems,
                onSwitchSubScene = { sub ->
                    showTemplatesPicker = false
                    onSwitchSubScene(sub)
                    inspectTarget = CenasInspectTarget.SlotNode(0)
                    chainPage = 0
                }
            )
        }
    }

    if (showAddSheet) {
        AddModuleBottomSheet(
            tokens = tokens,
            activeCount = addTargetSlotIndex,
            acervoItems = uiState.acervoItems,
            onDismiss = { showAddSheet = false },
            onRequestImport = { safLauncher.launch(arrayOf("*/*")) },
            onAssignDsp = { kind ->
                val targetIdx = addTargetSlotIndex.coerceAtLeast(0)
                onAssignDspToSlot(kind, targetIdx)
                inspectTarget = CenasInspectTarget.SlotNode(targetIdx)
                showTemplatesPicker = false
                showAddSheet = false
            },
            onAssignNam = { item ->
                val targetIdx = addTargetSlotIndex.coerceAtLeast(0)
                onAssignNamToSlot(item, targetIdx)
                inspectTarget = CenasInspectTarget.SlotNode(targetIdx)
                showTemplatesPicker = false
                showAddSheet = false
            }
        )
    }

    SceneManagementDialogs(
        tokens = tokens,
        activeSceneName = uiState.activeScene.name,
        showNewSceneDialog = showNewSceneDialog,
        newSceneNameInput = newSceneNameInput,
        onNewSceneNameChange = { newSceneNameInput = it },
        onConfirmNewScene = {
            onCreateNewSceneNamed(newSceneNameInput)
            showTemplatesPicker = false
            chainPage = 0
            showNewSceneDialog = false
        },
        onDismissNewScene = { showNewSceneDialog = false },
        showRenameDialog = showRenameDialog,
        renameSceneInput = renameSceneInput,
        onRenameSceneChange = { renameSceneInput = it },
        onConfirmRenameScene = {
            onRenameScene(renameSceneInput)
            showRenameDialog = false
        },
        onDismissRenameScene = { showRenameDialog = false },
        showDeleteDialog = showDeleteConfirmDialog,
        onConfirmDeleteScene = {
            onDeleteCurrentScene()
            showDeleteConfirmDialog = false
        },
        onDismissDeleteScene = { showDeleteConfirmDialog = false }
    )

    if (showVariantPicker && siblingVariants.isNotEmpty() && safeSelectedSlot != null) {
        VariantPickerDialog(
            title = safeSelectedSlot.namGroupTitle ?: safeSelectedSlot.namModelName ?: "Variações",
            variants = siblingVariants,
            selectedFilePath = safeSelectedSlot.namFilePath,
            onSelectVariant = { variant ->
                onHotSwapSlotVariant(safeSelectedSlot.slotIndex, variant)
                showVariantPicker = false
            },
            onToggleFavorite = { onToggleFavorite(it) },
            onDismiss = { showVariantPicker = false }
        )
    }
}

@Composable
private fun CenasSubSceneFootbar(
    tokens: CenasPaletteTokens,
    activeScene: RigScene,
    acervoItems: List<NamAssetItem>,
    onSwitchSubScene: (String) -> Unit
) {
    val effectiveSubScenes = activeScene.getEffectiveSubScenes()
    val currentSub = activeScene.activeSubScene.ifBlank { "A" }
    val pulseTransition = rememberInfiniteTransition(label = "subSceneGreenPulse")
    val pulsingGreenBg by pulseTransition.animateColor(
        initialValue = Color(0xFF10B981),
        targetValue = Color(0xFF22FF9E),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "subSceneGreenFill"
    )
    val pulsingGreenBorder by pulseTransition.animateColor(
        initialValue = Color(0xFF6EE7B7),
        targetValue = Color.White,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "subSceneGreenBorder"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .background(Color(0xFF0E1116))
            .border(width = 1.dp, color = Color(0xFF222936))
            .padding(horizontal = 8.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        listOf("A", "B", "C").forEach { subId ->
            val isActive = currentSub == subId
            val summary = summarizeSubScene(
                effectiveSubScenes[subId] ?: return@forEach,
                acervoItems
            )
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(38.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isActive) pulsingGreenBg else Color(0xFF141820))
                    .border(
                        width = if (isActive) 1.5.dp else 1.dp,
                        color = if (isActive) pulsingGreenBorder else Color(0xFF252D3B),
                        shape = RoundedCornerShape(8.dp)
                    )
                    .clickable { onSwitchSubScene(subId) }
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(if (isActive) Color(0xFF042116) else Color(0xFF0B0D10))
                            .border(
                                1.dp,
                                if (isActive) Color(0xFF22FF9E) else Color(0xFF334155),
                                CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (isActive) Color(0xFF22FF9E) else Color(0xFF334155))
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "CENA $subId",
                            color = if (isActive) Color(0xFF032217) else tokens.textPrimary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1
                        )
                        Text(
                            text = summary.summaryText,
                            color = if (isActive) Color(0xFF052E1E) else tokens.textSecondary,
                            fontSize = 8.5.sp,
                            fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Text(
                    text = if (isActive) "ATIVA" else "STANDBY",
                    color = if (isActive) Color(0xFF032217) else tokens.textMuted,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}
