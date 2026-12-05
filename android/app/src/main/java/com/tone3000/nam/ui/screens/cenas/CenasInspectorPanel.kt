package com.tone3000.nam.ui.screens.cenas

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tone3000.nam.NativeRigBridge
import com.tone3000.nam.dsp.DspCallbacks
import com.tone3000.nam.dsp.DspInspectorPanel
import com.tone3000.nam.model.DspEffectsState
import com.tone3000.nam.model.KnobIndex
import com.tone3000.nam.model.MasterIoState
import com.tone3000.nam.model.NamAssetItem
import com.tone3000.nam.model.SlotBypassState
import com.tone3000.nam.model.SlotState
import com.tone3000.nam.model.TelemetrySnapshot
import com.tone3000.nam.ui.components.AmpKnob
import java.util.Locale

@Composable
fun CenasInspectorPanel(
    tokens: CenasPaletteTokens,
    isEn: Boolean = false,
    inspectTarget: CenasInspectTarget?,
    showTemplatesPicker: Boolean,
    selectedSlot: SlotState?,
    selectedOrderIndex: Int,
    orderedCount: Int,
    masterIo: MasterIoState,
    telemetry: TelemetrySnapshot = TelemetrySnapshot.silence(),
    engineRunning: Boolean = false,
    acervoItems: List<NamAssetItem>,
    siblingVariants: List<NamAssetItem>,
    currentVarIdx: Int,
    currentVarItem: NamAssetItem?,
    dspEffects: DspEffectsState,
    dspCallbacks: DspCallbacks,
    onCloseTemplates: () -> Unit,
    onCloseInspector: () -> Unit,
    onApplyTemplate: (SceneTemplateId) -> Unit,
    onUpdateMasterIo: ((MasterIoState) -> MasterIoState) -> Unit,
    onOpenAddAtSlot: (Int) -> Unit,
    onMoveLeft: () -> Unit,
    onMoveRight: () -> Unit,
    onSwapModule: (Int) -> Unit,
    onRemoveModule: () -> Unit,
    onToggleSlotBypass: (Int) -> Unit,
    onToggleSlotEq: (Int) -> Unit,
    onUpdateSlotKnob: (Int, KnobIndex, Float) -> Unit,
    onUpdateSlotGate: (Int, Boolean, Float) -> Unit,
    onHotSwapSlotVariant: (Int, NamAssetItem) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onOpenVariantPicker: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF141922))
            .border(1.dp, Color(0xFF252D3B), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        when {
            showTemplatesPicker || (inspectTarget is CenasInspectTarget.SlotNode && selectedSlot == null) -> {
                TemplateLaunchpadFaceplate(
                    tokens = tokens,
                    isEn = isEn,
                    canReturn = showTemplatesPicker && orderedCount > 0,
                    orderedCount = orderedCount,
                    onCloseTemplates = onCloseTemplates,
                    onApplyTemplate = onApplyTemplate,
                    onOpenAddAtSlot = { onOpenAddAtSlot(orderedCount) }
                )
            }
            inspectTarget is CenasInspectTarget.MixerNode ||
                inspectTarget is CenasInspectTarget.InputNode -> {
                InputNodeFaceplate(
                    tokens = tokens,
                    isEn = isEn,
                    masterIo = masterIo,
                    telemetry = telemetry,
                    engineRunning = engineRunning,
                    onUpdateMasterIo = onUpdateMasterIo
                )
            }
            inspectTarget is CenasInspectTarget.OutputNode -> {
                OutputNodeFaceplate(
                    tokens = tokens,
                    isEn = isEn,
                    masterIo = masterIo,
                    onUpdateMasterIo = onUpdateMasterIo
                )
            }
            selectedSlot != null -> {
                SlotModuleFaceplate(
                    tokens = tokens,
                    isEn = isEn,
                    selectedSlot = selectedSlot,
                    selectedOrderIndex = selectedOrderIndex,
                    orderedCount = orderedCount,
                    acervoItems = acervoItems,
                    siblingVariants = siblingVariants,
                    currentVarIdx = currentVarIdx,
                    currentVarItem = currentVarItem,
                    dspEffects = dspEffects,
                    dspCallbacks = dspCallbacks,
                    onCloseInspector = onCloseInspector,
                    onMoveLeft = onMoveLeft,
                    onMoveRight = onMoveRight,
                    onSwapModule = onSwapModule,
                    onRemoveModule = onRemoveModule,
                    onToggleSlotBypass = onToggleSlotBypass,
                    onToggleSlotEq = onToggleSlotEq,
                    onUpdateSlotKnob = onUpdateSlotKnob,
                    onUpdateSlotGate = onUpdateSlotGate,
                    onHotSwapSlotVariant = onHotSwapSlotVariant,
                    onToggleFavorite = onToggleFavorite,
                    onOpenVariantPicker = onOpenVariantPicker
                )
            }
        }
    }
}

@Composable
private fun TemplateLaunchpadFaceplate(
    tokens: CenasPaletteTokens,
    isEn: Boolean,
    canReturn: Boolean,
    orderedCount: Int,
    onCloseTemplates: () -> Unit,
    onApplyTemplate: (SceneTemplateId) -> Unit,
    onOpenAddAtSlot: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isEn) "Quick Scene Templates" else "Templates Rápidos de Cena",
                    color = tokens.textPrimary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (isEn) {
                        "Build a full chain in 1 tap or add modules directly on the rail above."
                    } else {
                        "Monte uma cadeia completa em 1 toque ou adicione módulos direto no trilho acima."
                    },
                    color = tokens.textSecondary,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (canReturn) {
                    FaceplateActionButton(
                        label = if (isEn) "Back" else "Voltar",
                        onClick = onCloseTemplates,
                        tokens = tokens
                    )
                }
                Box(
                    modifier = Modifier
                        .height(28.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF14F1D9))
                        .clickable { onOpenAddAtSlot() }
                        .padding(horizontal = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isEn) "+ Add (#${orderedCount + 1})" else "+ Adicionar (#${orderedCount + 1})",
                        color = Color(0xFF0B0D10),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SceneTemplateId.entries.forEach { tpl ->
                val (bgColor, inkColor, subInkColor, borderColor) = when (tpl) {
                    SceneTemplateId.CLEAN -> listOf(Color(0xFFB8C0C8), Color(0xFF0D1117), Color(0xFF1E242E), Color(0xFFDCE3EA))
                    SceneTemplateId.CRUNCH -> listOf(Color(0xFFC29838), Color(0xFF12100B), Color(0xFF261E0D), Color(0xFFF2CA63))
                    SceneTemplateId.HIGHGAIN -> listOf(Color(0xFF9E1B24), Color(0xFFFFFFFF), Color(0xFFFFE4E6), Color(0xFFFB7185))
                    SceneTemplateId.AMBIENT -> listOf(Color(0xFF5B3B8C), Color(0xFFFFFFFF), Color(0xFFEDE9FE), Color(0xFFA78BFA))
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(10.dp))
                        .background(bgColor)
                        .border(1.5.dp, borderColor, RoundedCornerShape(10.dp))
                        .clickable { onApplyTemplate(tpl) },
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = tpl.titlePt,
                            color = inkColor,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = tpl.subtitlePt,
                            color = subInkColor,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF0B0E14))
                            .border(width = 0.5.dp, color = Color(0xFF05070A))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = tpl.chainSummary,
                            color = Color.White,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InputNodeFaceplate(
    tokens: CenasPaletteTokens,
    isEn: Boolean,
    masterIo: MasterIoState,
    telemetry: TelemetrySnapshot,
    engineRunning: Boolean,
    onUpdateMasterIo: ((MasterIoState) -> MasterIoState) -> Unit
) {
    val rawDiDbfs = if (engineRunning) {
        (telemetry.guitarInDbfs - masterIo.inputGainDb).coerceIn(-96f, 0f)
    } else NativeRigBridge.SILENCE_DBFS
    val inStageOutDbfs = if (engineRunning) telemetry.guitarInDbfs else NativeRigBridge.SILENCE_DBFS
    val masterOutDbfs = if (engineRunning) telemetry.masterOutDbfs else NativeRigBridge.SILENCE_DBFS

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "MIXER I/O",
                    color = Color.White,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Text(text = "·", color = tokens.textMuted, fontSize = 11.sp)
                Text(
                    text = if (isEn) {
                        "Input, EQ, Gate & Master Output"
                    } else {
                        "Entrada, EQ, Gate e Saída Master"
                    },
                    color = tokens.textPrimary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                ToggleChip(
                    label = if (masterIo.inputEqEnabled) "EQ ON" else "EQ OFF",
                    active = masterIo.inputEqEnabled,
                    activeColor = Color.White,
                    onClick = {
                        onUpdateMasterIo { it.copy(inputEqEnabled = !it.inputEqEnabled) }
                    }
                )
                ToggleChip(
                    label = if (masterIo.inputGateEnabled) "GATE ON" else "GATE OFF",
                    active = masterIo.inputGateEnabled,
                    activeColor = Color.White,
                    onClick = {
                        onUpdateMasterIo { it.copy(inputGateEnabled = !it.inputGateEnabled) }
                    }
                )
            }
        }

        // 3-Stage Live Telemetry Strip: Signal In (DI) -> Signal Out (Post-IN) -> Master Out
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF0B0E14))
                .border(1.dp, Color(0xFF242C3A), RoundedCornerShape(8.dp))
                .padding(horizontal = 10.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val stages = listOf(
                Triple(if (isEn) "SIGNAL IN (DI)" else "SINAL ENTRA (DI)", rawDiDbfs, Color(0xFF38BDF8)),
                Triple(if (isEn) "IN STAGE (OUT)" else "SINAL SAI (PÓS-IN)", inStageOutDbfs, Color(0xFF22FF9E)),
                Triple(if (isEn) "MASTER OUT" else "SAÍDA MASTER", masterOutDbfs, Color.White)
            )
            stages.forEach { (label, db, barColor) ->
                val frac = if (engineRunning && db > NativeRigBridge.SILENCE_DBFS + 0.1f) {
                    ((db + 60f) / 60f).coerceIn(0f, 1f)
                } else 0f
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = label,
                            color = Color(0xFF94A3B8),
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (engineRunning && db > NativeRigBridge.SILENCE_DBFS + 0.1f) {
                                String.format(Locale.US, "%.1f dB", db)
                            } else "-- dB",
                            color = Color.White,
                            fontSize = 8.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color(0xFF161B23))
                            .border(1.dp, Color(0xFF252E3D), RoundedCornerShape(3.dp))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(frac)
                                .clip(RoundedCornerShape(3.dp))
                                .background(barColor)
                        )
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                @Composable
                fun mixerKnob(
                    label: String,
                    valueText: String,
                    value: Float,
                    valueRange: ClosedFloatingPointRange<Float>,
                    accentColor: Color = Color.White,
                    enabled: Boolean = true,
                    onValueChange: (Float) -> Unit
                ) {
                    Box(
                        modifier = Modifier.weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        AmpKnob(
                            label = label,
                            valueText = valueText,
                            value = value,
                            valueRange = valueRange,
                            onValueChange = onValueChange,
                            knobSize = 38.dp,
                            accentColor = accentColor,
                            enabled = enabled
                        )
                    }
                }

                mixerKnob(
                    label = "IN GAIN",
                    valueText = formatDb(masterIo.inputGainDb),
                    value = masterIo.inputGainDb,
                    valueRange = -24f..24f
                ) { v -> onUpdateMasterIo { it.copy(inputGainDb = v) } }
                mixerKnob(
                    label = "LOW",
                    valueText = formatDb(masterIo.lowDb),
                    value = masterIo.lowDb,
                    valueRange = -12f..12f,
                    enabled = masterIo.inputEqEnabled
                ) { v -> onUpdateMasterIo { it.copy(lowDb = v) } }
                mixerKnob(
                    label = "MID",
                    valueText = formatDb(masterIo.midDb),
                    value = masterIo.midDb,
                    valueRange = -12f..12f,
                    enabled = masterIo.inputEqEnabled
                ) { v -> onUpdateMasterIo { it.copy(midDb = v) } }
                mixerKnob(
                    label = "HIGH",
                    valueText = formatDb(masterIo.highDb),
                    value = masterIo.highDb,
                    valueRange = -12f..12f,
                    enabled = masterIo.inputEqEnabled
                ) { v -> onUpdateMasterIo { it.copy(highDb = v) } }
                mixerKnob(
                    label = if (masterIo.inputGateEnabled) "GATE THR" else "GATE OFF",
                    valueText = if (masterIo.inputGateEnabled) {
                        "${masterIo.inputGateThresholdDb.toInt()} dB"
                    } else {
                        "OFF"
                    },
                    value = masterIo.inputGateThresholdDb,
                    valueRange = -80f..-15f,
                    accentColor = Color(0xFF22FF9E),
                    enabled = masterIo.inputGateEnabled
                ) { v ->
                    onUpdateMasterIo {
                        it.copy(inputGateEnabled = true, inputGateThresholdDb = v)
                    }
                }
                mixerKnob(
                    label = "MASTER OUT",
                    valueText = formatDb(masterIo.outputGainDb),
                    value = masterIo.outputGainDb,
                    valueRange = -24f..24f,
                    accentColor = Color(0xFFF59E0B)
                ) { v -> onUpdateMasterIo { it.copy(outputGainDb = v) } }
            }
        }
    }
}

@Composable
private fun OutputNodeFaceplate(
    tokens: CenasPaletteTokens,
    isEn: Boolean,
    masterIo: MasterIoState,
    onUpdateMasterIo: ((MasterIoState) -> MasterIoState) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(26.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "OUTPUT STAGE",
                    color = Color(0xFFF59E0B),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Text(text = "·", color = tokens.textMuted, fontSize = 11.sp)
                Text(
                    text = if (isEn) "Master Output Volume" else "Volume Final de Saída",
                    color = tokens.textPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Text(
                text = String.format(Locale.US, "%+.1f dB", masterIo.outputGainDb),
                color = tokens.textSecondary,
                fontSize = 10.5.sp,
                fontFamily = FontFamily.Monospace
            )
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            AmpKnob(
                label = "MASTER OUT",
                valueText = formatDb(masterIo.outputGainDb),
                value = masterIo.outputGainDb,
                valueRange = -24f..24f,
                onValueChange = { v -> onUpdateMasterIo { it.copy(outputGainDb = v) } },
                knobSize = 52.dp,
                accentColor = Color(0xFFF59E0B),
                enabled = true
            )
        }
    }
}

@Composable
private fun ColumnScope.SlotModuleFaceplate(
    tokens: CenasPaletteTokens,
    isEn: Boolean,
    selectedSlot: SlotState,
    selectedOrderIndex: Int,
    orderedCount: Int,
    acervoItems: List<NamAssetItem>,
    siblingVariants: List<NamAssetItem>,
    currentVarIdx: Int,
    currentVarItem: NamAssetItem?,
    dspEffects: DspEffectsState,
    dspCallbacks: DspCallbacks,
    onMoveLeft: () -> Unit,
    onMoveRight: () -> Unit,
    onSwapModule: (Int) -> Unit,
    onRemoveModule: () -> Unit,
    onToggleSlotBypass: (Int) -> Unit,
    onToggleSlotEq: (Int) -> Unit,
    onUpdateSlotKnob: (Int, KnobIndex, Float) -> Unit,
    onUpdateSlotGate: (Int, Boolean, Float) -> Unit,
    onHotSwapSlotVariant: (Int, NamAssetItem) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onOpenVariantPicker: () -> Unit,
    onCloseInspector: () -> Unit
) {
    val selectedCat = CenasCategory.fromSlot(selectedSlot, acervoItems)
    val controls = selectedCat.controls
    val hw = resolveSlotHardwareColors(selectedSlot, acervoItems)
    val moduleAccent = hw.accentBorder
    val cabLayout = if (selectedCat == CenasCategory.CAB_IR) {
        currentVarItem?.cabSpeakerLayout ?: selectedSlot.cabSpeakerLayout
    } else null
    val isActive = selectedSlot.bypassState == SlotBypassState.ACTIVE

    // Top Contextual Hardware Toolbar
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(28.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.weight(1f)
        ) {
            CategoryVectorIcon(
                category = selectedCat,
                tint = moduleAccent,
                cabSpeakerLayout = cabLayout,
                gearType = hw.gearType,
                dspKind = selectedSlot.dspKind,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = "#${selectedOrderIndex + 1} · ${selectedCat.label}",
                color = moduleAccent,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                maxLines = 1
            )
            Text(text = "·", color = tokens.textMuted, fontSize = 10.5.sp)
            Text(
                text = selectedSlot.namModelName ?: selectedSlot.title,
                color = tokens.textPrimary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (!selectedSlot.isDsp && siblingVariants.size >= 2) {
                SmallNavButton("<", true, tokens) {
                    val prevIdx = (currentVarIdx - 1 + siblingVariants.size) % siblingVariants.size
                    onHotSwapSlotVariant(selectedSlot.slotIndex, siblingVariants[prevIdx])
                }
                Box(
                    modifier = Modifier
                        .height(24.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFF181E27))
                        .border(1.dp, Color(0xFF2C3545), RoundedCornerShape(4.dp))
                        .clickable { onOpenVariantPicker() }
                        .padding(horizontal = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${currentVarIdx + 1}/${siblingVariants.size}",
                        color = Color(0xFF14F1D9),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
                SmallNavButton(">", true, tokens) {
                    val nextIdx = (currentVarIdx + 1) % siblingVariants.size
                    onHotSwapSlotVariant(selectedSlot.slotIndex, siblingVariants[nextIdx])
                }
            }

            if (!selectedSlot.isDsp && currentVarItem != null) {
                val isFav = currentVarItem.isFavorite
                Box(
                    modifier = Modifier
                        .size(24.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFF181E27))
                        .border(
                            1.dp,
                            if (isFav) Color(0xFFF59E0B) else Color(0xFF2C3545),
                            RoundedCornerShape(4.dp)
                        )
                        .clickable { onToggleFavorite(currentVarItem.id) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (isFav) "★" else "☆",
                        color = if (isFav) Color(0xFFF59E0B) else tokens.textSecondary,
                        fontSize = 11.sp
                    )
                }
            }

            SmallNavButton("◀", selectedOrderIndex > 0, tokens, onMoveLeft)
            SmallNavButton("▶", selectedOrderIndex >= 0 && selectedOrderIndex < orderedCount - 1, tokens, onMoveRight)

            FaceplateActionButton(
                label = if (isEn) "Swap" else "Trocar",
                onClick = { onSwapModule(selectedSlot.slotIndex) },
                tokens = tokens
            )

            Box(
                modifier = Modifier
                    .height(24.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFFB91C1C))
                    .border(1.dp, Color(0xFFEF4444), RoundedCornerShape(4.dp))
                    .clickable { onRemoveModule() }
                    .padding(horizontal = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isEn) "Remove" else "Remover",
                    color = Color.White,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            ToggleChip(
                label = if (isActive) (if (isEn) "ACTIVE" else "ATIVO") else "BYPASS",
                active = isActive,
                activeColor = Color.White,
                onClick = { onToggleSlotBypass(selectedSlot.slotIndex) }
            )
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF181E27))
                    .border(1.dp, Color(0xFF2C3545), RoundedCornerShape(4.dp))
                    .clickable(onClick = onCloseInspector),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = if (isEn) "Close inspector" else "Fechar inspetor",
                    tint = tokens.textSecondary,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }

    // Category Knobs Body (Wide Single Row)
    val dspKind = selectedSlot.dspKind
    if (selectedSlot.isDsp && dspKind != null) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            DspInspectorPanel(
                dspKind = dspKind,
                dspEffects = dspEffects,
                callbacks = dspCallbacks
            )
        }
    } else {
        when {
            // PEDAL: IN + OUT ONLY
            controls.hasPreGain && !controls.hasToneStack && !controls.hasNoiseGate -> {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(0.5f),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AmpKnob(
                            label = "IN",
                            valueText = formatDb(selectedSlot.preGainDb),
                            value = selectedSlot.preGainDb,
                            valueRange = -24f..24f,
                            onValueChange = { onUpdateSlotKnob(selectedSlot.slotIndex, KnobIndex.PRE_GAIN, it) },
                            knobSize = 48.dp,
                            accentColor = moduleAccent,
                            enabled = true
                        )
                        AmpKnob(
                            label = "OUT",
                            valueText = formatDb(selectedSlot.masterLevelDb),
                            value = selectedSlot.masterLevelDb,
                            valueRange = -24f..24f,
                            onValueChange = { onUpdateSlotKnob(selectedSlot.slotIndex, KnobIndex.MASTER_LVL, it) },
                            knobSize = 48.dp,
                            accentColor = moduleAccent,
                            enabled = true
                        )
                    }
                    Text(
                        text = if (isEn) "Pedal Gain · Input & Output" else "Ganho do Pedal · Entrada e Saída",
                        color = tokens.textMuted,
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            // CAB / IR: OUT ONLY
            !controls.hasPreGain && !controls.hasToneStack && !controls.hasNoiseGate -> {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    AmpKnob(
                        label = "OUT LEVEL",
                        valueText = formatDb(selectedSlot.masterLevelDb),
                        value = selectedSlot.masterLevelDb,
                        valueRange = -24f..24f,
                        onValueChange = { onUpdateSlotKnob(selectedSlot.slotIndex, KnobIndex.MASTER_LVL, it) },
                        knobSize = 52.dp,
                        accentColor = moduleAccent,
                        enabled = true
                    )
                    Text(
                        text = if (isEn) "Cabinet / IR · Pure Output Volume" else "Gabinete / IR · Volume de Saída Puro",
                        color = tokens.textMuted,
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            // HEAD / AMP / RIG: IN + BASS + MID + TREB + OUT + GATE (OFF first)
            else -> {
                val eqActive = selectedSlot.eqEnabled
                val gateActive = selectedSlot.gateEnabled
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ToggleChip(
                                label = if (gateActive) "GATE ON" else "GATE OFF",
                                active = gateActive,
                                activeColor = Color.White,
                                onClick = {
                                    onUpdateSlotGate(
                                        selectedSlot.slotIndex,
                                        !gateActive,
                                        if (selectedSlot.gateThresholdDb < -80f) -55f else selectedSlot.gateThresholdDb
                                    )
                                }
                            )
                            ToggleChip(
                                label = if (eqActive) "EQ ON" else "EQ OFF",
                                active = eqActive,
                                activeColor = Color.White,
                                onClick = { onToggleSlotEq(selectedSlot.slotIndex) }
                            )
                        }
                        Text(
                            text = if (isEn) "Amp Faceplate · Tone Stack & Gate" else "Faceplate do Amp · Tone Stack & Gate",
                            color = tokens.textMuted,
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val knobSize: Dp = 42.dp
                        AmpKnob(
                            label = "IN",
                            valueText = formatDb(selectedSlot.preGainDb),
                            value = selectedSlot.preGainDb,
                            valueRange = -24f..24f,
                            onValueChange = { onUpdateSlotKnob(selectedSlot.slotIndex, KnobIndex.PRE_GAIN, it) },
                            knobSize = knobSize,
                            accentColor = moduleAccent,
                            enabled = true
                        )
                        AmpKnob(
                            label = if (isEn) "BASS" else "GRAVE",
                            valueText = if (eqActive) formatDb(selectedSlot.bassDb) else "FLAT",
                            value = selectedSlot.bassDb,
                            valueRange = -24f..24f,
                            onValueChange = { onUpdateSlotKnob(selectedSlot.slotIndex, KnobIndex.BASS, it) },
                            knobSize = knobSize,
                            accentColor = moduleAccent,
                            enabled = eqActive
                        )
                        AmpKnob(
                            label = if (isEn) "MID" else "MÉDIO",
                            valueText = if (eqActive) formatDb(selectedSlot.midDb) else "FLAT",
                            value = selectedSlot.midDb,
                            valueRange = -24f..24f,
                            onValueChange = { onUpdateSlotKnob(selectedSlot.slotIndex, KnobIndex.MID, it) },
                            knobSize = knobSize,
                            accentColor = moduleAccent,
                            enabled = eqActive
                        )
                        AmpKnob(
                            label = if (isEn) "TREBLE" else "AGUDO",
                            valueText = if (eqActive) formatDb(selectedSlot.trebleDb) else "FLAT",
                            value = selectedSlot.trebleDb,
                            valueRange = -24f..24f,
                            onValueChange = { onUpdateSlotKnob(selectedSlot.slotIndex, KnobIndex.TREBLE, it) },
                            knobSize = knobSize,
                            accentColor = moduleAccent,
                            enabled = eqActive
                        )
                        AmpKnob(
                            label = "OUT",
                            valueText = formatDb(selectedSlot.masterLevelDb),
                            value = selectedSlot.masterLevelDb,
                            valueRange = -24f..24f,
                            onValueChange = { onUpdateSlotKnob(selectedSlot.slotIndex, KnobIndex.MASTER_LVL, it) },
                            knobSize = knobSize,
                            accentColor = moduleAccent,
                            enabled = true
                        )
                        AmpKnob(
                            label = if (gateActive) "GATE" else "G.OFF",
                            valueText = if (gateActive) "${selectedSlot.gateThresholdDb.toInt()} dB" else "OFF",
                            value = selectedSlot.gateThresholdDb,
                            valueRange = -80f..-15f,
                            defaultValue = -55f,
                            onValueChange = { onUpdateSlotGate(selectedSlot.slotIndex, true, it) },
                            knobSize = knobSize,
                            accentColor = moduleAccent,
                            enabled = gateActive
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SmallNavButton(
    symbol: String,
    enabled: Boolean,
    tokens: CenasPaletteTokens,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(24.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xFF181E27))
            .border(1.dp, Color(0xFF2C3545), RoundedCornerShape(4.dp))
            .clickable(enabled = enabled) { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = symbol,
            color = if (enabled) tokens.textPrimary else tokens.textMuted,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun FaceplateActionButton(
    label: String,
    tokens: CenasPaletteTokens,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .height(24.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xFF181E27))
            .border(1.dp, Color(0xFF2C3545), RoundedCornerShape(4.dp))
            .clickable { onClick() }
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = tokens.textPrimary,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
private fun ToggleChip(
    label: String,
    active: Boolean,
    activeColor: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .height(24.dp)
            .clip(RoundedCornerShape(4.dp))
            .background(if (active) activeColor else Color(0xFF181E27))
            .border(
                1.dp,
                if (active) activeColor else Color(0xFF2C3545),
                RoundedCornerShape(4.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (active) Color(0xFF0B0D10) else Color(0xFF9CA3AF),
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            maxLines = 1
        )
    }
}
