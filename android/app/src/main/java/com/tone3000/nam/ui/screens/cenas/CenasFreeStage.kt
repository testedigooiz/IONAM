package com.tone3000.nam.ui.screens.cenas

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.input.pointer.pointerInput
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tone3000.nam.model.MasterIoState
import com.tone3000.nam.model.NamAssetItem
import com.tone3000.nam.model.SlotState
import com.tone3000.nam.model.StageCellCoord
import com.tone3000.nam.model.TelemetrySnapshot
import kotlin.math.roundToInt

@Composable
fun CenasFreeStage(
    orderedSlots: List<SlotState>,
    masterIo: MasterIoState,
    telemetry: TelemetrySnapshot,
    engineRunning: Boolean,
    inspectTarget: CenasInspectTarget?,
    acervoItems: List<NamAssetItem>,
    addAnchor: StageCellCoord?,
    onSelectTarget: (CenasInspectTarget) -> Unit,
    onOpenInspector: (CenasInspectTarget) -> Unit,
    onDismissInspector: () -> Unit,
    onToggleSlotBypass: (Int) -> Unit,
    onOpenAddAtSlot: (Int) -> Unit,
    onAdjustInputGainDb: (Float) -> Unit,
    onMoveSlotToStagePosition: (Int, StageCellCoord, StageLaneCapacities) -> Unit,
    onMoveAddButtonToStagePosition: (StageCellCoord, StageLaneCapacities) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    var draggingSlotIndex by remember { mutableIntStateOf(-1) }
    var draggingAdd by remember { mutableStateOf(false) }
    var dragOrigin by remember { mutableStateOf<StageCellCoord?>(null) }
    var dragOffset by remember { mutableStateOf(Offset.Zero) }
    var dropTarget by remember { mutableStateOf<StageCellCoord?>(null) }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 6.dp, vertical = 5.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF06080B))
            .border(1.dp, Color(0xFF1B212C), RoundedCornerShape(14.dp))
    ) {
        val terminalWidth = if (maxWidth < 640.dp) 54.dp else 68.dp
        val gap = if (maxWidth < 640.dp) 5.dp else 8.dp
        val cellWidth = if (maxWidth < 760.dp) 104.dp else 132.dp
        val cellHeight = ((maxHeight - 16.dp) / 3).coerceIn(64.dp, 112.dp)
        val laneStart = terminalWidth + gap
        val pitch = cellWidth + gap
        val lane1Count = (((maxWidth - laneStart + gap) / pitch).toInt()).coerceIn(1, 7)
        val lane3Count = lane1Count
        val capacities = StageLaneCapacities(
            lane1 = lane1Count,
            lane2 = lane1Count,
            lane3 = lane3Count
        )
        val layout = remember(orderedSlots, capacities, addAnchor) {
            buildStageLanes(orderedSlots, capacities, addAnchor)
        }

        fun startDrag(slotIndex: Int, coord: StageCellCoord) {
            draggingSlotIndex = slotIndex
            draggingAdd = slotIndex < 0
            dragOrigin = coord
            dragOffset = Offset.Zero
            dropTarget = coord
        }

        fun updateDropTarget(delta: Offset) {
            val origin = dragOrigin ?: return
            dragOffset += delta
            val xPitchPx = with(density) { pitch.toPx() }
            val yPitchPx = with(density) { ((maxHeight - cellHeight) / 2).toPx() }
            val lane = (origin.lane + (dragOffset.y / yPitchPx).roundToInt()).coerceIn(0, 2)
            val col = (origin.col + (dragOffset.x / xPitchPx).roundToInt())
                .coerceIn(0, capacities.forLane(lane) - 1)
            val candidate = StageCellCoord(lane, col)
            dropTarget = if (
                draggingAdd &&
                candidate in layout.resolvedPositions.values
            ) null else candidate
        }

        fun finishDrag() {
            val source = draggingSlotIndex
            val target = dropTarget
            if (source >= 0 && target != null) {
                onMoveSlotToStagePosition(source, target, capacities)
            } else if (draggingAdd && target != null) {
                onMoveAddButtonToStagePosition(target, capacities)
            }
            draggingSlotIndex = -1
            draggingAdd = false
            dragOrigin = null
            dragOffset = Offset.Zero
            dropTarget = null
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            val centerX = 28.dp.toPx()
            val endX = size.width - 28.dp.toPx()
            val cardHeightPx = with(density) { cellHeight.toPx() }
            val yCenters = listOf(
                cardHeightPx / 2f,
                size.height / 2f,
                size.height - cardHeightPx / 2f
            )
            yCenters.forEach { y ->
                drawLine(
                    color = Color(0xFF1E2736),
                    start = Offset(centerX, y),
                    end = Offset(endX, y),
                    strokeWidth = 1.5.dp.toPx()
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(cellHeight),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RailTerminalNode(
                    title = "MIXER I/O",
                    accentColor = Color(0xFF14F1D9),
                    ledActive = masterIo.inputGateEnabled,
                    ledColor = Color(0xFF22FF9E),
                    meterFraction = if (engineRunning) dbToMeterFraction(telemetry.guitarInDbfs) else 0f,
                    secondaryMeterFraction = if (engineRunning) {
                        dbToMeterFraction(telemetry.guitarInDbfs - masterIo.inputGainDb)
                    } else 0f,
                    outputMeterFraction = if (engineRunning) {
                        dbToMeterFraction(telemetry.masterOutDbfs)
                    } else 0f,
                    dbValue = masterIo.inputGainDb,
                    outputGainDb = masterIo.outputGainDb,
                    subLabel = if (masterIo.inputGateEnabled) "GATE" else "DIRECT",
                    isSelected = inspectTarget == CenasInspectTarget.MixerNode,
                    terminalWidth = terminalWidth,
                    onDragDeltaDb = { delta ->
                        onAdjustInputGainDb((masterIo.inputGainDb + delta).coerceIn(-24f, 24f))
                    },
                    onClick = { onSelectTarget(CenasInspectTarget.MixerNode) }
                )
                Spacer(Modifier.width(gap))
                StageCells(
                    items = layout.lanes[0],
                    cellWidth = cellWidth,
                    cellHeight = cellHeight,
                    gap = gap,
                    draggingSlotIndex = draggingSlotIndex,
                    dragOffset = dragOffset,
                    dropTarget = dropTarget,
                    inspectTarget = inspectTarget,
                    acervoItems = acervoItems,
                    onSelectTarget = onSelectTarget,
                    onDismissInspector = onDismissInspector,
                    onToggleSlotBypass = onToggleSlotBypass,
                    onOpenAddAtSlot = onOpenAddAtSlot,
                    onStartDrag = ::startDrag,
                    onDragDelta = ::updateDropTarget,
                    onEndDrag = ::finishDrag,
                    onOpenInspector = onOpenInspector,
                    draggingAdd = draggingAdd,
                    draggingAddCoord = dragOrigin.takeIf { draggingAdd }
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(cellHeight),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(Modifier.width(laneStart))
                StageCells(
                    items = layout.lanes[1],
                    cellWidth = cellWidth,
                    cellHeight = cellHeight,
                    gap = gap,
                    draggingSlotIndex = draggingSlotIndex,
                    dragOffset = dragOffset,
                    dropTarget = dropTarget,
                    inspectTarget = inspectTarget,
                    acervoItems = acervoItems,
                    onSelectTarget = onSelectTarget,
                    onDismissInspector = onDismissInspector,
                    onToggleSlotBypass = onToggleSlotBypass,
                    onOpenAddAtSlot = onOpenAddAtSlot,
                    onStartDrag = ::startDrag,
                    onDragDelta = ::updateDropTarget,
                    onEndDrag = ::finishDrag,
                    onOpenInspector = onOpenInspector,
                    draggingAdd = draggingAdd,
                    draggingAddCoord = dragOrigin.takeIf { draggingAdd }
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(cellHeight),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(Modifier.width(laneStart))
                StageCells(
                    items = layout.lanes[2],
                    cellWidth = cellWidth,
                    cellHeight = cellHeight,
                    gap = gap,
                    draggingSlotIndex = draggingSlotIndex,
                    dragOffset = dragOffset,
                    dropTarget = dropTarget,
                    inspectTarget = inspectTarget,
                    acervoItems = acervoItems,
                    onSelectTarget = onSelectTarget,
                    onDismissInspector = onDismissInspector,
                    onToggleSlotBypass = onToggleSlotBypass,
                    onOpenAddAtSlot = onOpenAddAtSlot,
                    onStartDrag = ::startDrag,
                    onDragDelta = ::updateDropTarget,
                    onEndDrag = ::finishDrag,
                    onOpenInspector = onOpenInspector,
                    draggingAdd = draggingAdd,
                    draggingAddCoord = dragOrigin.takeIf { draggingAdd }
                )
                Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun StageCells(
    items: List<StageLaneItem>,
    cellWidth: Dp,
    cellHeight: Dp,
    gap: Dp,
    draggingSlotIndex: Int,
    dragOffset: Offset,
    dropTarget: StageCellCoord?,
    inspectTarget: CenasInspectTarget?,
    acervoItems: List<NamAssetItem>,
    onSelectTarget: (CenasInspectTarget) -> Unit,
    onDismissInspector: () -> Unit,
    onToggleSlotBypass: (Int) -> Unit,
    onOpenAddAtSlot: (Int) -> Unit,
    onStartDrag: (Int, StageCellCoord) -> Unit,
    onDragDelta: (Offset) -> Unit,
    onEndDrag: () -> Unit,
    onOpenInspector: (CenasInspectTarget) -> Unit,
    draggingAdd: Boolean,
    draggingAddCoord: StageCellCoord?
) {
    Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
        items.forEach { item ->
            when (item) {
                is StageLaneItem.Slot -> {
                    val slot = item.slot
                    RailModuleCard(
                        positionIndex = item.orderIdx,
                        slot = slot,
                        category = CenasCategory.fromSlot(slot, acervoItems),
                        acervoItems = acervoItems,
                        isSelected = inspectTarget == CenasInspectTarget.SlotNode(slot.slotIndex),
                        isDropTarget = dropTarget == item.coord && draggingSlotIndex != slot.slotIndex,
                        isDraggable = true,
                        isDragging = draggingSlotIndex == slot.slotIndex,
                        dragOffset = if (draggingSlotIndex == slot.slotIndex) dragOffset else Offset.Zero,
                        onDragStart = { onStartDrag(slot.slotIndex, item.coord) },
                        onDragDelta = onDragDelta,
                        onDragEnd = onEndDrag,
                        onSelect = { onSelectTarget(CenasInspectTarget.SlotNode(slot.slotIndex)) },
                        onOpenInspector = { onOpenInspector(CenasInspectTarget.SlotNode(slot.slotIndex)) },
                        onToggleBypass = { onToggleSlotBypass(slot.slotIndex) },
                        modifier = Modifier
                            .width(cellWidth)
                            .height(cellHeight)
                    )
                }

                is StageLaneItem.Add -> {
                    val isDropTarget = dropTarget == item.coord && (draggingSlotIndex >= 0 || draggingAdd)
                    Box(
                        modifier = Modifier
                            .width(cellWidth)
                            .height(cellHeight)
                            .pointerInput(item.coord) {
                                detectDragGesturesAfterLongPress(
                                    onDragStart = { onStartDrag(-1, item.coord) },
                                    onDragEnd = onEndDrag,
                                    onDragCancel = onEndDrag
                                ) { change, dragAmount ->
                                    change.consume()
                                    onDragDelta(dragAmount)
                                }
                            }
                            .graphicsLayer {
                                if (draggingAdd && draggingAddCoord == item.coord) {
                                    translationX = dragOffset.x
                                    translationY = dragOffset.y
                                    alpha = 0.82f
                                }
                            }
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF0C1218))
                            .border(
                                width = if (isDropTarget) 2.dp else 1.5.dp,
                                color = if (isDropTarget) Color.White else Color(0xFF64748B),
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable { onOpenAddAtSlot(item.targetSlotIndex) },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("+", color = Color.White, fontSize = 24.sp)
                            Text("Inserir", color = Color.White, fontSize = 11.sp)
                        }
                    }
                }

                is StageLaneItem.Empty -> {
                    val isDropTarget = dropTarget == item.coord && (draggingSlotIndex >= 0 || draggingAdd)
                    val isDragging = draggingSlotIndex >= 0 || draggingAdd
                    Box(
                        modifier = Modifier
                            .width(cellWidth)
                            .height(cellHeight)
                            .clip(RoundedCornerShape(16.dp))
                            .border(
                                width = if (isDropTarget) 2.dp else 1.dp,
                                color = if (!isDragging) {
                                    Color.Transparent
                                } else if (isDropTarget) {
                                    Color.White
                                } else {
                                    Color(0xFF334155)
                                },
                                shape = RoundedCornerShape(16.dp)
                            )
                            .clickable { onDismissInspector() }
                    )
                }
            }
        }
    }
}
