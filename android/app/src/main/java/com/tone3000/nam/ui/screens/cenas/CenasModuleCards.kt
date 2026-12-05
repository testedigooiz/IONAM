package com.tone3000.nam.ui.screens.cenas

import androidx.compose.animation.animateColor
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tone3000.nam.model.MasterIoState
import com.tone3000.nam.model.NamAssetItem
import com.tone3000.nam.model.SlotBypassState
import com.tone3000.nam.model.SlotState
import com.tone3000.nam.model.TelemetrySnapshot
import java.util.Locale

private fun dbToMeterFraction(dbfs: Float): Float {
    if (dbfs.isNaN() || dbfs <= -90f) return 0f
    return ((dbfs + 60f) / 60f).coerceIn(0f, 1f)
}

@Composable
fun CenasSignalRail(
    tokens: CenasPaletteTokens,
    railPage: RailPageResult,
    masterIo: MasterIoState,
    telemetry: TelemetrySnapshot,
    engineRunning: Boolean,
    inspectTarget: CenasInspectTarget,
    acervoItems: List<NamAssetItem>,
    onSelectTarget: (CenasInspectTarget) -> Unit,
    onToggleSlotBypass: (Int) -> Unit,
    onOpenAddAtSlot: (Int) -> Unit,
    onPrevBank: () -> Unit,
    onNextBank: () -> Unit,
    onAdjustInputGainDb: (Float) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val currentInputGainDb by rememberUpdatedState(masterIo.inputGainDb)
    val rawInFrac = if (engineRunning) {
        dbToMeterFraction((telemetry.guitarInDbfs - masterIo.inputGainDb).coerceIn(-96f, 0f))
    } else 0f
    val inFrac = if (engineRunning) dbToMeterFraction(telemetry.guitarInDbfs) else 0f
    val outFrac = if (engineRunning) dbToMeterFraction(telemetry.masterOutDbfs) else 0f

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF11151C))
            .border(1.dp, Color(0xFF232A36), RoundedCornerShape(12.dp))
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        // Top Rail Caption + Conditional Bank Pagination
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Cadeia de Sinal",
                    color = tokens.textPrimary,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = "·",
                    color = tokens.textMuted,
                    fontSize = 10.sp
                )
                Text(
                    text = if (railPage.occupiedCount == 0) "Passagem Direta" else "${railPage.occupiedCount} carregados",
                    color = tokens.textSecondary,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace
                )
            }

            if (railPage.totalPages > 1) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .height(22.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFF181E27))
                            .border(1.dp, Color(0xFF2C3545), RoundedCornerShape(4.dp))
                            .clickable(enabled = railPage.page > 0) { onPrevBank() }
                            .padding(horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "◀",
                            color = if (railPage.page > 0) tokens.textPrimary else tokens.textMuted,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "${railPage.page + 1}/${railPage.totalPages}",
                        color = tokens.textSecondary,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Box(
                        modifier = Modifier
                            .height(22.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color(0xFF181E27))
                            .border(1.dp, Color(0xFF2C3545), RoundedCornerShape(4.dp))
                            .clickable(enabled = railPage.page < railPage.totalPages - 1) { onNextBank() }
                            .padding(horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "▶",
                            color = if (railPage.page < railPage.totalPages - 1) tokens.textPrimary else tokens.textMuted,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Main Continuous Signal Bus: [IN] ── [6 Positions] ── [OUT]
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(94.dp),
            contentAlignment = Alignment.Center
        ) {
            // Horizontal Signal Cable behind all blocks
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 36.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(
                        Brush.horizontalGradient(
                            colors = if (railPage.occupiedCount > 0) {
                                listOf(
                                    Color(0xFF0D9488),
                                    Color(0xFF14B8A6),
                                    Color(0xFF0D9488)
                                )
                            } else {
                                listOf(
                                    Color(0xFF475569),
                                    Color(0xFF14B8A6),
                                    Color(0xFF475569)
                                )
                            }
                        )
                    )
            )

            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Interactive Terminal IN Node (Dual E/S meters + vertical drag gain)
                RailTerminalNode(
                    title = "IN",
                    accentColor = Color(0xFF14F1D9),
                    ledActive = masterIo.inputGateEnabled,
                    ledColor = Color(0xFF22FF9E),
                    meterFraction = inFrac,
                    secondaryMeterFraction = rawInFrac,
                    dbValue = masterIo.inputGainDb,
                    subLabel = if (masterIo.inputGateEnabled) "GATE" else "DIRECT",
                    isSelected = inspectTarget == CenasInspectTarget.InputNode,
                    onDragDeltaDb = { deltaDb ->
                        onAdjustInputGainDb((currentInputGainDb + deltaDb).coerceIn(-24f, 24f))
                    },
                    onClick = { onSelectTarget(CenasInspectTarget.InputNode) }
                )

                // 6 Structured Positions on Wire
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    railPage.cells.forEach { cell ->
                        when (cell) {
                            is RailCell.SlotCell -> {
                                val slot = cell.slot
                                val cat = CenasCategory.fromSlot(slot, acervoItems)
                                val isSelected =
                                    inspectTarget is CenasInspectTarget.SlotNode &&
                                        inspectTarget.slotIndex == slot.slotIndex
                                RailModuleCard(
                                    positionIndex = cell.positionIndex,
                                    slot = slot,
                                    category = cat,
                                    acervoItems = acervoItems,
                                    isSelected = isSelected,
                                    onSelect = { onSelectTarget(CenasInspectTarget.SlotNode(slot.slotIndex)) },
                                    onToggleBypass = { onToggleSlotBypass(slot.slotIndex) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                            }
                            is RailCell.AddCell -> {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFF121922))
                                        .dashedBorder(
                                            strokeWidth = 1.5.dp,
                                            color = Color(0xFF14B8A6),
                                            cornerRadius = 10.dp,
                                            dashLength = 6.dp,
                                            gapLength = 5.dp
                                        )
                                        .clickable { onOpenAddAtSlot(cell.targetSlotIndex) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFF132A2E))
                                                .border(1.dp, Color(0xFF14B8A6), CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "+",
                                                color = Color(0xFF14F1D9),
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Text(
                                            text = "Adicionar",
                                            color = Color(0xFF14F1D9),
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = "#${cell.positionIndex + 1}",
                                            color = tokens.textMuted,
                                            fontSize = 8.5.sp,
                                            fontFamily = FontFamily.Monospace
                                        )
                                    }
                                }
                            }
                            is RailCell.WireCell -> {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(0xFF10141B))
                                        .dashedBorder(
                                            strokeWidth = 1.dp,
                                            color = Color(0xFF2C3545),
                                            cornerRadius = 10.dp,
                                            dashLength = 5.dp,
                                            gapLength = 5.dp
                                        )
                                        .clickable { onOpenAddAtSlot(cell.targetSlotIndex) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .clip(CircleShape)
                                                .background(Color(0xFF1E2633))
                                                .border(1.dp, Color(0xFF3E4C5E), CircleShape)
                                        )
                                        Text(
                                            text = "#${cell.positionIndex + 1}",
                                            color = tokens.textMuted,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            fontFamily = FontFamily.Monospace
                                        )
                                        Text(
                                            text = "Livre",
                                            color = tokens.textMuted,
                                            fontSize = 8.5.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Terminal OUT Node
                RailTerminalNode(
                    title = "OUT",
                    accentColor = Color(0xFFF59E0B),
                    ledActive = engineRunning,
                    ledColor = Color(0xFFF59E0B),
                    meterFraction = outFrac,
                    dbValue = masterIo.outputGainDb,
                    subLabel = "MASTER",
                    isSelected = inspectTarget == CenasInspectTarget.OutputNode,
                    onClick = { onSelectTarget(CenasInspectTarget.OutputNode) }
                )
            }
        }
    }
}

@Composable
private fun RailTerminalNode(
    title: String,
    accentColor: Color,
    ledActive: Boolean,
    ledColor: Color,
    meterFraction: Float,
    dbValue: Float,
    subLabel: String,
    isSelected: Boolean,
    secondaryMeterFraction: Float? = null,
    onDragDeltaDb: ((Float) -> Unit)? = null,
    onClick: () -> Unit
) {
    val latestDragCallback by rememberUpdatedState(onDragDeltaDb)
    val bg = if (isSelected) Color.White else Color(0xFF161B23)
    val border = if (isSelected) Color.White else Color(0xFF2C3545)
    val titleColor = if (isSelected) Color(0xFF0E1318) else accentColor
    val dbTextColor = if (isSelected) Color(0xFF0E1318) else Color(0xFFF3F4F6)
    val subTextColor = if (isSelected) Color(0xFF334155) else Color(0xFF9CA3AF)

    Column(
        modifier = Modifier
            .width(68.dp)
            .fillMaxHeight()
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = border,
                shape = RoundedCornerShape(10.dp)
            )
            .then(
                if (onDragDeltaDb != null) {
                    Modifier.pointerInput(Unit) {
                        detectVerticalDragGestures { change, dragAmount ->
                            change.consume()
                            latestDragCallback?.invoke(-dragAmount / 8f)
                        }
                    }
                } else Modifier
            )
            .clickable { onClick() }
            .padding(horizontal = 6.dp, vertical = 5.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                color = titleColor,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(if (ledActive) ledColor else Color(0xFF334155))
            )
        }

        if (secondaryMeterFraction != null) {
            // Dual vertical meter bars: E (Raw DI In) + S (Post Input Stage)
            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = "E",
                        color = subTextColor,
                        fontSize = 7.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                    Box(
                        modifier = Modifier
                            .width(6.dp)
                            .height(32.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color(0xFF0B0D10))
                            .border(1.dp, Color(0xFF283140), RoundedCornerShape(3.dp))
                            .padding(1.dp),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(secondaryMeterFraction)
                                .clip(RoundedCornerShape(2.dp))
                                .background(Color(0xFF0EA5E9))
                        )
                    }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    Box(
                        modifier = Modifier
                            .width(6.dp)
                            .height(32.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(Color(0xFF0B0D10))
                            .border(1.dp, Color(0xFF283140), RoundedCornerShape(3.dp))
                            .padding(1.dp),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .fillMaxHeight(meterFraction)
                                .clip(RoundedCornerShape(2.dp))
                                .background(Color(0xFF10B981))
                        )
                    }
                    Text(
                        text = "S",
                        color = subTextColor,
                        fontSize = 7.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        } else {
            // Single Meter Bar (OUT)
            Box(
                modifier = Modifier
                    .width(8.dp)
                    .height(34.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF0B0D10))
                    .border(1.dp, Color(0xFF283140), RoundedCornerShape(4.dp))
                    .padding(1.dp),
                contentAlignment = Alignment.BottomCenter
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(meterFraction)
                        .clip(RoundedCornerShape(3.dp))
                        .background(accentColor)
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = String.format(Locale.US, "%+.0f dB", dbValue),
                color = dbTextColor,
                fontSize = 8.5.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                maxLines = 1
            )
            Text(
                text = subLabel,
                color = subTextColor,
                fontSize = 7.5.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = FontFamily.Monospace,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun RailModuleCard(
    positionIndex: Int,
    slot: SlotState,
    category: CenasCategory,
    acervoItems: List<NamAssetItem>,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onToggleBypass: () -> Unit,
    modifier: Modifier = Modifier
) {
    val active = slot.bypassState == SlotBypassState.ACTIVE
    val hw = resolveSlotHardwareColors(slot, acervoItems)
    val matchedItem = acervoItems.firstOrNull { it.filePath == slot.namFilePath }
    val cabLayout = if (category == CenasCategory.CAB_IR) {
        matchedItem?.cabSpeakerLayout ?: slot.cabSpeakerLayout
    } else null
    val catLabel = if (category == CenasCategory.CAB_IR) "CAB" else category.label
    val cardBg = hw.faceplate
    val cardInk = hw.ink
    val cardBorder = when {
        isSelected -> Color.White
        active -> hw.accentBorder
        else -> Color(0xFF475569)
    }

    Column(
        modifier = modifier
            .heightIn(min = 64.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(cardBg)
            .drawBehind {
                val bodyHeight = (size.height - 22.dp.toPx()).coerceAtLeast(1f)
                drawHardwareSurfaceStripes(hw.gearType, bodyHeight)
            }
            .border(
                width = if (isSelected) 2.dp else 1.5.dp,
                color = cardBorder,
                shape = RoundedCornerShape(16.dp)
            )
    ) {
        // Selectable body with strictly minimal info + enlarged 30.dp reference icon
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clickable { onSelect() }
                .padding(start = 8.dp, end = 8.dp, top = 4.dp, bottom = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "⋮⋮ #${positionIndex + 1}",
                    color = cardInk,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Monospace
                )
                Text(
                    text = catLabel,
                    color = cardInk,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
            ) {
                CategoryVectorIcon(
                    category = category,
                    tint = cardInk,
                    cabSpeakerLayout = cabLayout,
                    gearType = hw.gearType,
                    dspKind = slot.dspKind,
                    modifier = Modifier.size(30.dp)
                )
                Text(
                    text = slot.namModelName ?: slot.title,
                    color = cardInk,
                    fontSize = 10.sp,
                    lineHeight = 11.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }
        }

        // Full-Width Tactile Dark Bottom Bypass Strip with blinking LED inside center footswitch
        val pulseTransition = rememberInfiniteTransition(label = "footswitchLedPulse")
        val animatedLedColor by pulseTransition.animateColor(
            initialValue = hw.accentBorder,
            targetValue = Color.White,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 650),
                repeatMode = RepeatMode.Reverse
            ),
            label = "ledCore"
        )
        val innerLedColor = if (active) animatedLedColor else Color(0xFF334155)

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(24.dp)
                .background(Color(0xFF0B0E14))
                .border(width = 0.5.dp, color = Color(0xFF05070A))
                .clickable { onToggleBypass() }
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Spacer(modifier = Modifier.weight(1f))
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF475569))
                    .border(
                        width = 1.5.dp,
                        color = if (active) Color.White else Color(0xFF475569),
                        shape = CircleShape
                    )
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .align(Alignment.Center)
                        .clip(CircleShape)
                        .background(innerLedColor)
                )
            }
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterEnd
            ) {
                Text(
                    text = if (active) "ON" else "OFF",
                    color = if (active) Color.White else Color(0xFF64748B),
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    }
}
