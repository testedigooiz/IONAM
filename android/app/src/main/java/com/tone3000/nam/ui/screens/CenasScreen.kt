package com.tone3000.nam.ui.screens

import android.net.Uri
import androidx.compose.runtime.Composable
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
import com.tone3000.nam.model.SlotState
import com.tone3000.nam.model.StageCellCoord
import com.tone3000.nam.model.TelemetrySnapshot
import com.tone3000.nam.model.WhammyMode
import com.tone3000.nam.model.WhammyParams
import com.tone3000.nam.ui.screens.cenas.CenasUnifiedScreen
import com.tone3000.nam.ui.screens.cenas.StageLaneCapacities

@Suppress("UNUSED_PARAMETER")
@Composable
fun CenasScreen(
    uiState: RigUiState,
    telemetry: TelemetrySnapshot = TelemetrySnapshot.silence(),
    onToggleEcoMode: ((Boolean) -> Unit)? = null,
    onRenameScene: (String) -> Unit,
    onCreateNewScene: () -> Unit,
    onCreateNewSceneNamed: (String) -> Unit = { onRenameScene(it) },
    onSaveScene: () -> Unit,
    onLoadScene: (RigScene) -> Unit,
    onDeleteScene: (String) -> Unit,
    onDeleteCurrentScene: () -> Unit = { onDeleteScene(uiState.activeScene.id) },
    onSwitchSubScene: (String) -> Unit = {},
    onUpdateMasterIo: ((MasterIoState) -> MasterIoState) -> Unit = {},
    onApplyTemplateSlots: (List<SlotState>, String) -> Unit = { _, _ -> },
    onOpenSlotOverlay: (Int) -> Unit = {},
    onCloseSlotOverlay: () -> Unit = {},
    onToggleSlotBypass: (Int) -> Unit,
    onClearSlot: (Int) -> Unit,
    onRemoveChainModule: (Int) -> Unit = { onClearSlot(it) },
    onMoveChainModule: (Int, Int) -> Unit = { _, _ -> },
    onMoveSlotToStagePosition: (Int, StageCellCoord, StageLaneCapacities) -> Unit = { _, _, _ -> },
    onMoveAddButtonToStagePosition: (StageCellCoord, StageLaneCapacities) -> Unit = { _, _ -> },
    onUpdateSlotKnob: (Int, KnobIndex, Float) -> Unit,
    onToggleSlotEq: (Int) -> Unit = {},
    onUpdateSlotGate: (Int, Boolean, Float) -> Unit,
    onAssignNamToSlot: (NamAssetItem, Int) -> Unit,
    onAssignDspToSlot: (DspEffectKind, Int) -> Unit,
    onHotSwapSlotVariant: (Int, NamAssetItem) -> Unit,
    onSetSlotSlimmableSize: (Int, Float) -> Unit = { _, _ -> },
    onImportNamForSlot: (Uri, Int) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onSwapRoutingPositions: (Int, Int) -> Unit = { _, _ -> },
    onToggleDspChainNode: (DspEffectKind) -> Unit = {},
    onToggleDspNodeBypass: (DspEffectKind) -> Unit = {},
    onMoveChainNode: (Int, Int) -> Unit = { _, _ -> },
    onUpdateChorusParams: (Int, (ChorusParams) -> ChorusParams) -> Unit = { _, _ -> },
    onUpdateDelayParams: (Int, (DelayParams) -> DelayParams) -> Unit = { _, _ -> },
    onUpdateReverbParams: (Int, (ReverbParams) -> ReverbParams) -> Unit = { _, _ -> },
    onUpdateCompressorParams: (Int, (CompressorParams) -> CompressorParams) -> Unit = { _, _ -> },
    onSelectCompressorProfile: (Int, CompressorProfile) -> Unit = { _, _ -> },
    onUpdateWhammyParams: (Int, (WhammyParams) -> WhammyParams) -> Unit = { _, _ -> },
    onSetWhammyMode: (Int, WhammyMode) -> Unit = { _, _ -> },
    onUpdateOctaverParams: (Int, (OctaverParams) -> OctaverParams) -> Unit = { _, _ -> }
) {
    CenasUnifiedScreen(
        uiState = uiState,
        telemetry = telemetry,
        onToggleEcoMode = onToggleEcoMode,
        onRenameScene = onRenameScene,
        onCreateNewSceneNamed = onCreateNewSceneNamed,
        onSaveScene = onSaveScene,
        onLoadScene = onLoadScene,
        onDeleteCurrentScene = onDeleteCurrentScene,
        onSwitchSubScene = onSwitchSubScene,
        onUpdateMasterIo = onUpdateMasterIo,
        onApplyTemplateSlots = onApplyTemplateSlots,
        onToggleSlotBypass = onToggleSlotBypass,
        onRemoveChainModule = onRemoveChainModule,
        onMoveChainModule = onMoveChainModule,
        onMoveSlotToStagePosition = onMoveSlotToStagePosition,
        onMoveAddButtonToStagePosition = onMoveAddButtonToStagePosition,
        onUpdateSlotKnob = onUpdateSlotKnob,
        onToggleSlotEq = onToggleSlotEq,
        onUpdateSlotGate = onUpdateSlotGate,
        onAssignNamToSlot = onAssignNamToSlot,
        onAssignDspToSlot = onAssignDspToSlot,
        onHotSwapSlotVariant = onHotSwapSlotVariant,
        onImportNamForSlot = onImportNamForSlot,
        onToggleFavorite = onToggleFavorite,
        onUpdateChorusParams = onUpdateChorusParams,
        onUpdateDelayParams = onUpdateDelayParams,
        onUpdateReverbParams = onUpdateReverbParams,
        onUpdateCompressorParams = onUpdateCompressorParams,
        onSelectCompressorProfile = onSelectCompressorProfile,
        onUpdateWhammyParams = onUpdateWhammyParams,
        onSetWhammyMode = onSetWhammyMode,
        onUpdateOctaverParams = onUpdateOctaverParams
    )
}
