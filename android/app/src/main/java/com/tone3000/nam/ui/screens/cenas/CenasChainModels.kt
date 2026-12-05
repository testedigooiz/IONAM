package com.tone3000.nam.ui.screens.cenas

import com.tone3000.nam.model.DspEffectKind
import com.tone3000.nam.model.NamAssetItem
import com.tone3000.nam.model.NamCategory
import com.tone3000.nam.model.SlotBypassState
import com.tone3000.nam.model.SlotModuleType
import com.tone3000.nam.model.SlotState
import com.tone3000.nam.model.SubSceneState

const val RAIL_SLOTS_PER_PAGE = 6

sealed interface CenasInspectTarget {
    data object InputNode : CenasInspectTarget
    data object OutputNode : CenasInspectTarget
    data class SlotNode(val slotIndex: Int) : CenasInspectTarget
}

sealed interface RailCell {
    data class SlotCell(
        val slot: SlotState,
        val orderIdx: Int,
        val positionIndex: Int
    ) : RailCell

    data class AddCell(
        val targetSlotIndex: Int,
        val positionIndex: Int
    ) : RailCell

    data class WireCell(
        val targetSlotIndex: Int,
        val positionIndex: Int
    ) : RailCell
}

data class RailPageResult(
    val cells: List<RailCell>,
    val page: Int,
    val totalPages: Int,
    val occupiedCount: Int
)

fun buildRailPageItems(
    orderedSlots: List<SlotState>,
    requestedPage: Int,
    slotsPerPage: Int = RAIL_SLOTS_PER_PAGE
): RailPageResult {
    val occupiedSlots = orderedSlots.filter { it.moduleType != SlotModuleType.NONE }
    val occupiedCount = occupiedSlots.size
    val totalRealNodes = occupiedCount + 1 // modules + primary '+' button
    val totalPages = ((totalRealNodes + slotsPerPage - 1) / slotsPerPage).coerceAtLeast(1)
    val safePage = requestedPage.coerceIn(0, totalPages - 1)
    val start = safePage * slotsPerPage

    val cells = (0 until slotsPerPage).map { offset ->
        val absPos = start + offset
        when {
            absPos < occupiedCount -> RailCell.SlotCell(
                slot = occupiedSlots[absPos],
                orderIdx = absPos,
                positionIndex = absPos
            )
            absPos == occupiedCount -> RailCell.AddCell(
                targetSlotIndex = occupiedCount,
                positionIndex = absPos
            )
            else -> RailCell.WireCell(
                targetSlotIndex = occupiedCount,
                positionIndex = absPos
            )
        }
    }

    return RailPageResult(
        cells = cells,
        page = safePage,
        totalPages = totalPages,
        occupiedCount = occupiedCount
    )
}

enum class SceneTemplateId(
    val titlePt: String,
    val subtitlePt: String,
    val chainSummary: String,
    val accentHex: Long
) {
    CLEAN(
        titlePt = "Clean Studio",
        subtitlePt = "Dinâmica limpa com ambiência sutil",
        chainSummary = "COMP → AMP/HEAD → CAB → REVERB",
        accentHex = 0xFF14F1D9
    ),
    CRUNCH(
        titlePt = "Rock Crunch",
        subtitlePt = "Drive orgânico empurrando cabeçote",
        chainSummary = "PEDAL → HEAD → CAB → DELAY",
        accentHex = 0xFFF59E0B
    ),
    HIGHGAIN(
        titlePt = "High-Gain Moderno",
        subtitlePt = "Ataque fechado e definição em graves",
        chainSummary = "PEDAL → HEAD → CAB",
        accentHex = 0xFFF43F5E
    ),
    AMBIENT(
        titlePt = "Ambient Stereo",
        subtitlePt = "Modulação larga, eco e cauda longa",
        chainSummary = "AMP → CHORUS → DELAY → REVERB",
        accentHex = 0xFFA855F7
    )
}

private fun pickFirstMatching(
    acervoItems: List<NamAssetItem>,
    categories: Set<NamCategory>,
    keywordHint: String? = null
): NamAssetItem? {
    val pool = acervoItems.filter { it.category in categories }
    if (pool.isEmpty()) return null
    if (!keywordHint.isNullOrBlank()) {
        pool.firstOrNull {
            it.name.contains(keywordHint, ignoreCase = true) ||
                (it.groupTitle?.contains(keywordHint, ignoreCase = true) == true)
        }?.let { return it }
    }
    return pool.firstOrNull()
}

private fun makeNamSlot(
    slotIndex: Int,
    item: NamAssetItem,
    preGainDb: Float = 0f,
    masterLevelDb: Float = 0f
): SlotState {
    val cat = CenasCategory.fromAsset(item)
    return SlotState(
        slotIndex = slotIndex,
        title = item.name,
        moduleType = SlotModuleType.NAM_AMP,
        bypassState = SlotBypassState.ACTIVE,
        eqEnabled = cat.controls.hasToneStack,
        gateEnabled = false,
        preGainDb = if (cat.controls.hasPreGain) preGainDb else 0f,
        masterLevelDb = masterLevelDb,
        namModelName = item.name,
        namFilePath = item.filePath,
        namModelWeightBadge = item.modelWeightBadge,
        dspKind = null,
        namGroupId = item.groupId,
        namGroupTitle = item.groupTitle,
        namVariantLabel = item.variantLabel,
        cabSpeakerLayout = item.cabSpeakerLayout
    )
}

private fun makeDspSlot(slotIndex: Int, kind: DspEffectKind): SlotState = SlotState(
    slotIndex = slotIndex,
    title = kind.label,
    moduleType = SlotModuleType.DSP_EFFECT,
    bypassState = SlotBypassState.ACTIVE,
    eqEnabled = false,
    gateEnabled = false,
    dspKind = kind
)

fun resolveTemplateSlots(
    templateId: SceneTemplateId,
    acervoItems: List<NamAssetItem>
): List<SlotState> {
    val pedal = pickFirstMatching(acervoItems, setOf(NamCategory.PEDAIS))
    val cleanHead = pickFirstMatching(acervoItems, setOf(NamCategory.AMPS_COMPLETOS, NamCategory.CABECOTES), "clean")
        ?: pickFirstMatching(acervoItems, setOf(NamCategory.CABECOTES, NamCategory.AMPS_COMPLETOS))
    val crunchHead = pickFirstMatching(acervoItems, setOf(NamCategory.CABECOTES, NamCategory.AMPS_COMPLETOS), "crunch")
        ?: pickFirstMatching(acervoItems, setOf(NamCategory.CABECOTES, NamCategory.AMPS_COMPLETOS))
    val highGainHead = pickFirstMatching(acervoItems, setOf(NamCategory.CABECOTES, NamCategory.AMPS_COMPLETOS), "5150")
        ?: crunchHead
    val cab = pickFirstMatching(acervoItems, setOf(NamCategory.GABINETES, NamCategory.IR))

    val result = mutableListOf<SlotState>()
    fun pushNam(item: NamAssetItem?, pre: Float = 0f, out: Float = 0f) {
        if (item != null) result.add(makeNamSlot(result.size, item, pre, out))
    }
    fun pushDsp(kind: DspEffectKind) {
        result.add(makeDspSlot(result.size, kind))
    }

    when (templateId) {
        SceneTemplateId.CLEAN -> {
            pushDsp(DspEffectKind.COMPRESSOR)
            pushNam(cleanHead, -1.5f, 0f)
            pushNam(cab, 0f, 0f)
            pushDsp(DspEffectKind.REVERB)
        }
        SceneTemplateId.CRUNCH -> {
            pushNam(pedal, 1.5f, 1.0f)
            pushNam(crunchHead, 1.0f, 0f)
            pushNam(cab, 0f, 0f)
            pushDsp(DspEffectKind.DELAY)
        }
        SceneTemplateId.HIGHGAIN -> {
            pushNam(pedal, 2.5f, 2.0f)
            pushNam(highGainHead, 2.0f, -1.0f)
            pushNam(cab, 0f, 0f)
        }
        SceneTemplateId.AMBIENT -> {
            pushNam(cleanHead, -2.0f, 0f)
            pushNam(cab, 0f, 0f)
            pushDsp(DspEffectKind.CHORUS)
            pushDsp(DspEffectKind.DELAY)
            pushDsp(DspEffectKind.REVERB)
        }
    }
    return result
}

data class SubSceneSummary(
    val id: String,
    val totalCount: Int,
    val activeCount: Int,
    val summaryText: String
)

fun summarizeSubScene(sub: SubSceneState, acervoItems: List<NamAssetItem>): SubSceneSummary {
    val occupied = sub.slots.filter { it.moduleType != SlotModuleType.NONE }
    val active = occupied.filter { it.bypassState == SlotBypassState.ACTIVE }
    if (occupied.isEmpty()) {
        return SubSceneSummary(
            id = sub.id,
            totalCount = 0,
            activeCount = 0,
            summaryText = "Vazia · Toque para montar"
        )
    }
    val cats = active.take(2).map { slot ->
        when (CenasCategory.fromSlot(slot, acervoItems)) {
            CenasCategory.PEDAL -> "Pedal"
            CenasCategory.HEAD -> "Head"
            CenasCategory.AMP -> "Amp"
            CenasCategory.CAB_IR -> "Cab"
            CenasCategory.RIG -> "Rig"
            CenasCategory.DSP -> slot.dspKind?.label ?: "DSP"
        }
    }.distinct()
    val label = if (cats.isNotEmpty()) cats.joinToString(" + ") else "Bypass"
    return SubSceneSummary(
        id = sub.id,
        totalCount = occupied.size,
        activeCount = active.size,
        summaryText = "${active.size}/${occupied.size} ativos · $label"
    )
}
