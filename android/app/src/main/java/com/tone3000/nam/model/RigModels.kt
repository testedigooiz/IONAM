package com.tone3000.nam.model

import com.tone3000.nam.NativeRigBridge
import java.util.UUID

enum class AppTab(val label: String) {
    INICIO("Início"),
    CENAS("Cenas"),
    LIVE("Live"),
    ACERVO("Acervo"),
    MONITOR("Monitor")
}

enum class SlotModuleType(val nativeValue: Int, val displayName: String) {
    NONE(0, "Vazio"),
    NAM_AMP(1, "NAM Amp"),
    DSP_EFFECT(2, "DSP FX")
}

enum class SlotBypassState(val nativeValue: Int, val badge: String) {
    ACTIVE(0, "ACTIVE"),
    TRUE_BYPASS(1, "TRUE BYPASS")
}

enum class KnobIndex(val index: Int, val label: String) {
    PRE_GAIN(0, "Pre Gain"),
    BASS(1, "Bass"),
    MID(2, "Mid"),
    TREBLE(3, "Treble"),
    MASTER_LVL(4, "Master")
}

enum class NamCategory(val label: String, val shortBadge: String, val isAssignable: Boolean = true) {
    TODOS("Todos", "TODOS", isAssignable = false),
    PEDAIS("Pedais", "PEDAL"),
    CABECOTES("Cabeçotes", "HEAD"),
    GABINETES("Gabinetes", "CAB"),
    IR("IR", "IR"),
    AMPS_COMPLETOS("Amps Full", "FULL RIG"),
    DSP("DSP", "DSP", isAssignable = false),
    IMPORTADOS("Importados", "IMPORT", isAssignable = false);

    fun displayLabel(isEn: Boolean): String = if (isEn) {
        when (this) {
            TODOS -> "All"
            PEDAIS -> "Pedals"
            CABECOTES -> "Heads"
            GABINETES -> "Cabs"
            IR -> "IR"
            AMPS_COMPLETOS -> "Full Amps"
            DSP -> "DSP"
            IMPORTADOS -> "Imported"
        }
    } else {
        label
    }

    companion object {
        val acervoVisibleEntries: List<NamCategory> = listOf(
            TODOS, PEDAIS, CABECOTES, GABINETES, IR, AMPS_COMPLETOS
        )

        val selectorTypes: List<NamCategory> = listOf(
            PEDAIS, CABECOTES, GABINETES, IR, AMPS_COMPLETOS, DSP
        )

        val assignableEntries: List<NamCategory> = listOf(
            PEDAIS, CABECOTES, GABINETES, IR, AMPS_COMPLETOS
        )

        fun fromPersisted(raw: String?): NamCategory = when (raw) {
            "PEDAIS" -> PEDAIS
            "CABECOTES", "AMPS" -> CABECOTES
            "GABINETES", "CABS_RIGS" -> GABINETES
            "IR" -> IR
            "AMPS_COMPLETOS" -> AMPS_COMPLETOS
            "DSP" -> DSP
            "IMPORTADOS" -> IMPORTADOS
            else -> CABECOTES
        }
    }
}

const val MAX_CHAIN_SLOTS = 8

data class SlotState(
    val slotIndex: Int,
    val title: String = "Slot ${slotIndex + 1}",
    val moduleType: SlotModuleType = SlotModuleType.NONE,
    val bypassState: SlotBypassState = SlotBypassState.TRUE_BYPASS,
    val eqEnabled: Boolean = true,
    val preGainDb: Float = 0.0f,
    val bassDb: Float = 0.0f,
    val midDb: Float = 0.0f,
    val trebleDb: Float = 0.0f,
    val masterLevelDb: Float = 0.0f,
    val gateEnabled: Boolean = false,
    val gateThresholdDb: Float = -55.0f,
    val namModelName: String? = null,
    val namFilePath: String? = null,
    val namModelWeightBadge: String? = null,
    val dspKind: DspEffectKind? = null,
    val namGroupId: String? = null,
    val namGroupTitle: String? = null,
    val namVariantLabel: String? = null,
    val slimmableSize: Float = 1.0f
) {
    val isOccupied: Boolean get() = (namFilePath != null && namFilePath.isNotBlank()) || dspKind != null
    val isDsp: Boolean get() = dspKind != null

    fun knobValue(knob: KnobIndex): Float = when (knob) {
        KnobIndex.PRE_GAIN -> preGainDb
        KnobIndex.BASS -> bassDb
        KnobIndex.MID -> midDb
        KnobIndex.TREBLE -> trebleDb
        KnobIndex.MASTER_LVL -> masterLevelDb
    }

    fun withKnob(knob: KnobIndex, valueDb: Float): SlotState = when (knob) {
        KnobIndex.PRE_GAIN -> copy(preGainDb = valueDb)
        KnobIndex.BASS -> copy(bassDb = valueDb)
        KnobIndex.MID -> copy(midDb = valueDb)
        KnobIndex.TREBLE -> copy(trebleDb = valueDb)
        KnobIndex.MASTER_LVL -> copy(masterLevelDb = valueDb)
    }
}

data class MasterIoState(
    val inputGainDb: Float = 0.0f,
    val outputGainDb: Float = 0.0f,
    val inputEqEnabled: Boolean = true,
    val lowDb: Float = 0.0f,
    val midDb: Float = 0.0f,
    val highDb: Float = 0.0f
)

data class ChorusParams(
    val rateHz: Float = 0.8f,
    val depth: Float = 0.35f,
    val tone: Float = 0.60f,
    val mix: Float = 0.30f
)

data class DelayParams(
    val timeMs: Float = 360.0f,
    val feedback: Float = 0.35f,
    val tone: Float = 0.50f,
    val mix: Float = 0.25f
)

data class ReverbParams(
    val decaySec: Float = 1.6f,
    val tone: Float = 0.55f,
    val mix: Float = 0.20f
)

data class DspEffectsState(
    val chorus: ChorusParams = ChorusParams(),
    val delay: DelayParams = DelayParams(),
    val reverb: ReverbParams = ReverbParams()
)

data class SubSceneState(
    val id: String = "A", // "A", "B", "C"
    val routingOrder: List<Int> = (0 until MAX_CHAIN_SLOTS).toList(),
    val slots: List<SlotState> = List(MAX_CHAIN_SLOTS) { idx -> SlotState(slotIndex = idx, moduleType = SlotModuleType.NONE) },
    val chainNodes: List<ChainNode> = List(MAX_CHAIN_SLOTS) { idx -> ChainNode(id = "slot_$idx", namSlotIndex = idx) }
)

data class RigScene(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "Nova Cena",
    val masterIo: MasterIoState = MasterIoState(),
    val routingOrder: List<Int> = (0 until MAX_CHAIN_SLOTS).toList(),
    val slots: List<SlotState> = List(MAX_CHAIN_SLOTS) { idx -> SlotState(slotIndex = idx, moduleType = SlotModuleType.NONE) },
    val chainNodes: List<ChainNode> = List(MAX_CHAIN_SLOTS) { idx -> ChainNode(id = "slot_$idx", namSlotIndex = idx) },
    val dspEffects: DspEffectsState = DspEffectsState(),
    val activeSubScene: String = "A",
    val subScenes: Map<String, SubSceneState> = emptyMap(),
    val isDirty: Boolean = false
) {
    fun getEffectiveSubScenes(): Map<String, SubSceneState> {
        val baseState = SubSceneState(
            id = activeSubScene,
            routingOrder = routingOrder,
            slots = slots,
            chainNodes = chainNodes
        )
        val map = subScenes.toMutableMap()
        listOf("A", "B", "C").forEach { subId ->
            if (!map.containsKey(subId)) {
                map[subId] = baseState.copy(id = subId)
            }
        }
        return map
    }
}

data class NamAssetItem(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val category: NamCategory,
    val filePath: String,
    val architecture: String = "WaveNet",
    val modelWeightBadge: String = "A1 • FULL",
    val groupId: String? = null,
    val groupTitle: String? = null,
    val variantLabel: String = name,
    val isFavorite: Boolean = false
)

data class NamAssetGroup(
    val groupId: String,
    val title: String,
    val category: NamCategory,
    val variants: List<NamAssetItem>
)

data class TelemetrySnapshot(
    val guitarInDbfs: Float,
    val masterOutDbfs: Float,
    val stageInDbfs: List<Float>,
    val stageOutDbfs: List<Float>,
    val latencyMs: Float,
    val dspLoadPercent: Float,
    val xRunCount: Int
) {
    companion object {
        fun silence(): TelemetrySnapshot = TelemetrySnapshot(
            guitarInDbfs = NativeRigBridge.SILENCE_DBFS,
            masterOutDbfs = NativeRigBridge.SILENCE_DBFS,
            stageInDbfs = List(4) { NativeRigBridge.SILENCE_DBFS },
            stageOutDbfs = List(4) { NativeRigBridge.SILENCE_DBFS },
            latencyMs = 0.0f,
            dspLoadPercent = 0.0f,
            xRunCount = 0
        )
    }
}

enum class OrientationLock(val label: String) {
    AUTO("AUTO"),
    PORTRAIT("VERTICAL"),
    LANDSCAPE("HORIZONTAL")
}

enum class AppLanguage(val label: String) {
    SYSTEM("SYSTEM"),
    PT_BR("PT-BR"),
    EN_US("EN-US")
}

enum class RouteChangePolicy(val label: String) {
    REOPEN("REABRIR"),
    STANDBY("STANDBY")
}

enum class InputRouteMode(val label: String) {
    AUTO("AUTO"),
    USB("USB"),
    P2("P2"),
    MIC("MIC"),
    BL("BL")
}

enum class OutputRouteMode(val label: String) {
    AUTO("AUTO"),
    USB("USB"),
    P2("FONE P2"),
    SPEAKER("FALANTE"),
    BL("BL")
}

data class RouteTarget(
    val deviceId: Int,       // > 0 quando disponível; -1 quando indisponível
    val isAvailable: Boolean,
    val displayName: String,
    val isHighLatencyBt: Boolean = false
)

enum class DspEffectKind(val label: String) {
    CHORUS("CHORUS"),
    DELAY("DELAY"),
    REVERB("REVERB")
}

data class ChainNode(
    val id: String,
    val namSlotIndex: Int? = null,
    val dspKind: DspEffectKind? = null,
    val dspEnabled: Boolean = true
) {
    val isNamSlot: Boolean get() = namSlotIndex != null
}

data class RigUiState(
    val currentTab: AppTab = AppTab.INICIO,
    val isDarkTheme: Boolean = true,
    val language: AppLanguage = AppLanguage.SYSTEM,
    val orientationLock: OrientationLock = OrientationLock.AUTO,
    val keepLiveInBackground: Boolean = true,
    val routeChangePolicy: RouteChangePolicy = RouteChangePolicy.REOPEN,
    val safeStartInStandby: Boolean = true,
    val inputRoute: InputRouteMode = InputRouteMode.AUTO,
    val outputRoute: OutputRouteMode = OutputRouteMode.AUTO,
    val activeInputDeviceLabel: String = "Mic Interno • 48kHz",
    val activeOutputDeviceLabel: String = "Alto-falante • 48kHz",
    val activeInputRouteTarget: RouteTarget = RouteTarget(16, true, "Mic Interno • 48kHz"),
    val activeOutputRouteTarget: RouteTarget = RouteTarget(3, true, "Alto-falante • 48kHz"),
    val chainNodes: List<ChainNode> = List(MAX_CHAIN_SLOTS) { idx -> ChainNode(id = "slot_$idx", namSlotIndex = idx) },
    val ecoModeEnabled: Boolean = false,
    val autoEcoProtection: Boolean = true,
    val engineRunning: Boolean = false,
    val tunerActive: Boolean = false,
    val tunerMonitorClean: Boolean = false,
    val activeScene: RigScene = RigScene(name = "Studio Clean"),
    val savedScenes: List<RigScene> = emptyList(),
    val selectedSlotOverlayIndex: Int? = null,
    val acervoItems: List<NamAssetItem> = emptyList(),
    val selectedCategory: NamCategory = NamCategory.TODOS,
    val searchQuery: String = "",
    val statusMessage: String? = null
)
