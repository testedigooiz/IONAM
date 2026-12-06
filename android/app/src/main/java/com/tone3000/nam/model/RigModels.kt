package com.tone3000.nam.model

import com.tone3000.nam.NativeRigBridge
import java.util.UUID

enum class AppTab(val label: String) {
    INICIO("Início"),
    CENAS("Cenas"),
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
    PEDAIS("Pedal", "PEDAL"),
    CABECOTES("Cabeçote", "HEAD"),
    GABINETES("Gabinete", "CAB"),
    IR("IR", "IR"),
    AMPS_COMPLETOS("Amp + Caixa", "AMP + CAB"),
    DSP("DSP", "DSP", isAssignable = false),
    IMPORTADOS("Importados", "IMPORT", isAssignable = false);

    fun displayLabel(isEn: Boolean): String = if (isEn) {
        when (this) {
            TODOS -> "All"
            PEDAIS -> "Pedal"
            CABECOTES -> "Amp Head"
            GABINETES -> "Cabinet"
            IR -> "IR"
            AMPS_COMPLETOS -> "Amp + Cab"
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

// Experience-based latency guardrails (grounded in AES / Oboe live monitoring perception):
// - Base scenes target <= 20 ms round-trip latency
// - Live warning triggers at >= 30 ms while audio engine is running
const val TARGET_PRESET_LATENCY_MS = 20.0f
const val LATENCY_WARNING_THRESHOLD_MS = 30.0f

// Native slot capacity. Must match MAX_SLOTS in include/engine_types.h.
const val MAX_NATIVE_SLOTS = 32

// Node ids in the unified chain. Must match NODE_DSP_* in engine_types.h.
const val NODE_DSP_CHORUS_ID = 32
const val NODE_DSP_DELAY_ID = 33
const val NODE_DSP_REVERB_ID = 34
const val NODE_DSP_COMPRESSOR_ID = 35
const val NODE_DSP_WHAMMY_ID = 36
const val NODE_DSP_OCTAVER_ID = 37

enum class CabSpeakerLayout {
    ONE_X_ONE,
    ONE_X_TWO,
    TWO_X_ONE,
    TWO_X_TWO;

    companion object {
        fun fromName(raw: String?): CabSpeakerLayout? = entries.firstOrNull { it.name == raw }
    }
}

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
    val slimmableSize: Float = 1.0f,
    val cabSpeakerLayout: CabSpeakerLayout? = null,
    val stagePosition: StageCellCoord? = null,
    val dspParams: DspEffectsState = DspEffectsState()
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

data class StageCellCoord(
    val lane: Int,
    val col: Int
)

data class MasterIoState(
    val inputGainDb: Float = 0.0f,
    val outputGainDb: Float = 0.0f,
    val inputEqEnabled: Boolean = true,
    val lowDb: Float = 0.0f,
    val midDb: Float = 0.0f,
    val highDb: Float = 0.0f,
    val inputGateEnabled: Boolean = false,
    val inputGateThresholdDb: Float = -55.0f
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

data class CompressorParams(
    val thresholdDb: Float = -18.0f,
    val ratio: Float = 4.0f,
    val attackMs: Float = 3.0f,
    val releaseMs: Float = 120.0f,
    val makeupDb: Float = 4.0f,
    val kneeDb: Float = 6.0f,
    val mix: Float = 1.0f
)

enum class CompressorProfile(val label: String, val preset: CompressorParams) {
    LIGHT("LIGHT", CompressorParams(
        thresholdDb = -24.0f, ratio = 2.0f, attackMs = 12.0f,
        releaseMs = 220.0f, makeupDb = 2.0f, kneeDb = 10.0f, mix = 1.0f
    )),
    MEDIUM("MEDIUM", CompressorParams(
        thresholdDb = -18.0f, ratio = 4.0f, attackMs = 3.0f,
        releaseMs = 120.0f, makeupDb = 4.0f, kneeDb = 6.0f, mix = 1.0f
    )),
    HIGH("HIGH", CompressorParams(
        thresholdDb = -30.0f, ratio = 8.0f, attackMs = 1.0f,
        releaseMs = 60.0f, makeupDb = 8.0f, kneeDb = 3.0f, mix = 1.0f
    )),
    CUSTOM("CUSTOM", CompressorParams())
}

enum class WhammyMode(val key: String, val label: String, val semitones: Float) {
    PLUS_2_OCT("+2_OCT", "+2 OCT", 24.0f),
    PLUS_1_OCT("+1_OCT", "+1 OCT", 12.0f),
    PLUS_5TH("+5TH", "+5TH", 7.0f),
    DETUNE("DETUNE", "DETUNE", 0.25f),
    MINUS_5TH("-5TH", "-5TH", -7.0f),
    MINUS_1_OCT("-1_OCT", "-1 OCT", -12.0f),
    MINUS_2_OCT("-2_OCT", "-2 OCT", -24.0f);

    companion object {
        fun fromKey(raw: String?): WhammyMode =
            entries.firstOrNull { it.key == raw || it.name == raw } ?: PLUS_1_OCT
    }
}

data class WhammyParams(
    val mode: WhammyMode = WhammyMode.PLUS_1_OCT,
    val semitones: Float = 12.0f,
    val pedal: Float = 1.0f,
    val dryMix: Float = 0.0f
)

data class OctaverParams(
    val sub1: Float = 0.55f,
    val sub2: Float = 0.25f,
    val octUp: Float = 0.0f,
    val dry: Float = 0.85f,
    val tone: Float = 0.60f
)

data class DspEffectsState(
    val chorus: ChorusParams = ChorusParams(),
    val delay: DelayParams = DelayParams(),
    val reverb: ReverbParams = ReverbParams(),
    val compressor: CompressorParams = CompressorParams(),
    val compressorProfile: CompressorProfile = CompressorProfile.MEDIUM,
    val whammy: WhammyParams = WhammyParams(),
    val octaver: OctaverParams = OctaverParams()
)

data class SubSceneState(
    val id: String = "A", // "A", "B", "C"
    val routingOrder: List<Int> = emptyList(),
    val slots: List<SlotState> = emptyList(),
    val chainNodes: List<ChainNode> = emptyList(),
    val addAnchor: StageCellCoord? = null
)

data class RigScene(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "Nova Cena",
    val masterIo: MasterIoState = MasterIoState(),
    val routingOrder: List<Int> = emptyList(),
    val slots: List<SlotState> = emptyList(),
    val chainNodes: List<ChainNode> = emptyList(),
    val dspEffects: DspEffectsState = DspEffectsState(),
    val activeSubScene: String = "A",
    val subScenes: Map<String, SubSceneState> = emptyMap(),
    val addAnchor: StageCellCoord? = null,
    val isDirty: Boolean = false
) {
    fun getEffectiveSubScenes(): Map<String, SubSceneState> {
        val baseState = SubSceneState(
            id = activeSubScene,
            routingOrder = routingOrder,
            slots = slots,
            chainNodes = chainNodes,
            addAnchor = addAnchor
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

enum class GearType(
    val label: String,
    val faceplate: Long,
    val ink: Long,
    val kind: String,
    val accentBorder: Long
) {
    UNKNOWN("Automático", 0xFF475569, 0xFFFFFFFF, "generic", 0xFF94A3B8),
    NOISE_GATE("Noise Gate", 0xFF526075, 0xFFFFFFFF, "pedal", 0xFFCBD5E1),
    COMPRESSOR("Compressor", 0xFF4E607A, 0xFFFFFFFF, "pedal", 0xFF94A3B8),
    PRE_AMP("Pre Amp", 0xFF5B8728, 0xFFFFFFFF, "pedal", 0xFFA3E635),
    BOOSTER("Booster", 0xFFB8144E, 0xFFFFFFFF, "pedal", 0xFFF472B6),
    OVERDRIVE("Overdrive", 0xFF1E6F3A, 0xFFFFFFFF, "pedal", 0xFF4ADE80),
    DISTORTION("Dist. Classic", 0xFFC84A12, 0xFFFFFFFF, "pedal", 0xFFFB923C),
    DISTORTION_HIGH_GAIN("RAT High Gain", 0xFFEAE2CC, 0xFF14120E, "pedal", 0xFFFACC15),
    FUZZ("Fuzz", 0xFF9E1B24, 0xFFFFFFFF, "pedal", 0xFFFB7185),
    FLANGER("Flanger", 0xFF7D266B, 0xFFFFFFFF, "pedal", 0xFFE879F9),
    REVERB("Reverb", 0xFF5B3B8C, 0xFFFFFFFF, "pedal", 0xFFA78BFA),
    DELAY("Delay", 0xFF1D4B8F, 0xFFFFFFFF, "pedal", 0xFF60A5FA),
    CHORUS("Chorus", 0xFF0D7490, 0xFFFFFFFF, "pedal", 0xFF22D3EE),
    WHAMMY("Whammy Pitch", 0xFF4338CA, 0xFFFFFFFF, "pedal", 0xFF818CF8),
    OCTAVER("Octaver YIN", 0xFF0D9488, 0xFFFFFFFF, "pedal", 0xFF5EEAD4),
    AMP_COMBO("Amp + Cab", 0xFFB8C0C8, 0xFF0D1117, "amp", 0xFFDCE3EA),
    AMP_HEAD("Amp Head", 0xFFC29838, 0xFF12100B, "amp", 0xFFF2CA63),
    CABINET("Cabinet", 0xFF4E2C1A, 0xFFFAF5EF, "cab", 0xFFC48B5C),
    HIGH_GAIN("Amp Head", 0xFFC29838, 0xFF12100B, "amp", 0xFFF2CA63);

    companion object {
        fun fromName(name: String?): GearType = entries.firstOrNull { it.name == name } ?: UNKNOWN

        val pickerEntries: List<GearType>
            get() = listOf(
                UNKNOWN, OVERDRIVE, DISTORTION, DISTORTION_HIGH_GAIN,
                FUZZ, BOOSTER, PRE_AMP, FLANGER,
                CHORUS, DELAY, REVERB, COMPRESSOR,
                NOISE_GATE, AMP_COMBO, AMP_HEAD, CABINET
            )
    }
}

data class PendingDistortionImport(
    val uriString: String,
    val isFolder: Boolean,
    val targetCategory: NamCategory,
    val baseGearType: GearType,
    val targetSlotIndex: Int?,
    val fileLabel: String
)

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
    val isFavorite: Boolean = false,
    val gearType: GearType = GearType.UNKNOWN,
    val cabSpeakerLayout: CabSpeakerLayout? = null
)

data class NamAssetGroup(
    val groupId: String,
    val title: String,
    val category: NamCategory,
    val variants: List<NamAssetItem>
)

data class AudioWaveformSnapshot(
    val input: FloatArray,
    val output: FloatArray
) {
    companion object {
        fun silence() = AudioWaveformSnapshot(
            input = FloatArray(128),
            output = FloatArray(128)
        )
    }
}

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

enum class AppChannelMode(val label: String) {
    RELEASE("RELEASE"),
    BETA_LAB("BETA LAB")
}

enum class AudioInputSourceMode {
    TEST_RIFF,
    MIC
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
    val deviceId: Int,       // ID Android positivo; fontes virtuais não têm ID de dispositivo
    val isAvailable: Boolean,
    val displayName: String,
    val isHighLatencyBt: Boolean = false
)

enum class DspEffectKind(val label: String) {
    CHORUS("CHORUS"),
    DELAY("DELAY"),
    REVERB("REVERB"),
    COMPRESSOR("COMP"),
    WHAMMY("WHAMMY"),
    OCTAVER("OCTAVER")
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
    val channelMode: AppChannelMode = AppChannelMode.RELEASE,
    val hasBetaPass: Boolean = false,
    val isDebugBuild: Boolean = false,
    val language: AppLanguage = AppLanguage.SYSTEM,
    val keepLiveInBackground: Boolean = true,
    val routeChangePolicy: RouteChangePolicy = RouteChangePolicy.REOPEN,
    val safeStartInStandby: Boolean = true,
    val inputRoute: InputRouteMode = InputRouteMode.AUTO,
    val outputRoute: OutputRouteMode = OutputRouteMode.AUTO,
    val audioInputSourceMode: AudioInputSourceMode = AudioInputSourceMode.TEST_RIFF,
    val activeInputDeviceLabel: String = "Mic Interno • 48kHz",
    val activeOutputDeviceLabel: String = "Alto-falante • 48kHz",
    val activeInputRouteTarget: RouteTarget = RouteTarget(16, true, "Mic Interno • 48kHz"),
    val activeOutputRouteTarget: RouteTarget = RouteTarget(3, true, "Alto-falante • 48kHz"),
    val chainNodes: List<ChainNode> = emptyList(),
    val ecoModeEnabled: Boolean = false,
    val autoEcoProtection: Boolean = true,
    val engineRunning: Boolean = false,
    val tunerActive: Boolean = false,
    val tunerMonitorClean: Boolean = false,
    val masterIo: MasterIoState = MasterIoState(),
    val activeScene: RigScene = RigScene(name = "Studio Clean"),
    val savedScenes: List<RigScene> = emptyList(),
    val selectedSlotOverlayIndex: Int? = null,
    val acervoItems: List<NamAssetItem> = emptyList(),
    val selectedCategory: NamCategory = NamCategory.TODOS,
    val searchQuery: String = "",
    val pendingDistortionImport: PendingDistortionImport? = null,
    val statusMessage: String? = null
)
