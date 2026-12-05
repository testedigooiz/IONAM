package com.tone3000.nam.dsp

import androidx.compose.ui.graphics.Color
import com.tone3000.nam.model.ChorusParams
import com.tone3000.nam.model.CompressorParams
import com.tone3000.nam.model.CompressorProfile
import com.tone3000.nam.model.DelayParams
import com.tone3000.nam.model.DspEffectKind
import com.tone3000.nam.model.DspEffectsState
import com.tone3000.nam.model.OctaverParams
import com.tone3000.nam.model.ReverbParams
import com.tone3000.nam.model.WhammyMode
import com.tone3000.nam.model.WhammyParams
import java.util.Locale

data class DspCallbacks(
    val onUpdateChorus: ((ChorusParams) -> ChorusParams) -> Unit = {},
    val onUpdateDelay: ((DelayParams) -> DelayParams) -> Unit = {},
    val onUpdateReverb: ((ReverbParams) -> ReverbParams) -> Unit = {},
    val onUpdateCompressor: ((CompressorParams) -> CompressorParams) -> Unit = {},
    val onSelectCompressorProfile: (CompressorProfile) -> Unit = {},
    val onUpdateWhammy: ((WhammyParams) -> WhammyParams) -> Unit = {},
    val onSelectWhammyMode: (WhammyMode) -> Unit = {},
    val onUpdateOctaver: ((OctaverParams) -> OctaverParams) -> Unit = {}
)

data class DspParamSpec(
    val key: String,
    val label: String,
    val range: ClosedFloatingPointRange<Float>,
    val defaultValue: Float,
    val formatValue: (Float) -> String,
    val read: (DspEffectsState) -> Float,
    val write: (DspCallbacks, Float) -> Unit
)

data class DspModuleSpec(
    val kind: DspEffectKind,
    val shortBadge: String,
    val titlePt: String,
    val titleEn: String,
    val descPt: String,
    val descEn: String,
    val accent: Color,
    val faceplate: Color,
    val textColor: Color = Color.White,
    val estimatedLatencyMs: Float,
    val params: List<DspParamSpec>
)

object DspModuleRegistry {
    val all: List<DspModuleSpec> = listOf(
        DspModuleSpec(
            kind = DspEffectKind.CHORUS,
            shortBadge = "CHORUS",
            titlePt = "Chorus Analógico",
            titleEn = "Analog Chorus",
            descPt = "Modulação estéreo quente",
            descEn = "Warm stereo modulation",
            accent = Color(0xFF22D3EE),
            faceplate = Color(0xFF0D7490),
            textColor = Color.White,
            estimatedLatencyMs = 0.8f,
            params = listOf(
                DspParamSpec(
                    key = "rateHz",
                    label = "RATE",
                    range = 0.1f..5.0f,
                    defaultValue = 0.8f,
                    formatValue = { String.format(Locale.US, "%.2f Hz", it) },
                    read = { it.chorus.rateHz },
                    write = { cb, v -> cb.onUpdateChorus { p -> p.copy(rateHz = v) } }
                ),
                DspParamSpec(
                    key = "depth",
                    label = "DEPTH",
                    range = 0f..1f,
                    defaultValue = 0.35f,
                    formatValue = { String.format(Locale.US, "%.0f%%", it * 100f) },
                    read = { it.chorus.depth },
                    write = { cb, v -> cb.onUpdateChorus { p -> p.copy(depth = v) } }
                ),
                DspParamSpec(
                    key = "tone",
                    label = "TONE",
                    range = 0f..1f,
                    defaultValue = 0.60f,
                    formatValue = { String.format(Locale.US, "%.0f%%", it * 100f) },
                    read = { it.chorus.tone },
                    write = { cb, v -> cb.onUpdateChorus { p -> p.copy(tone = v) } }
                ),
                DspParamSpec(
                    key = "mix",
                    label = "MIX",
                    range = 0f..1f,
                    defaultValue = 0.30f,
                    formatValue = { String.format(Locale.US, "%.0f%%", it * 100f) },
                    read = { it.chorus.mix },
                    write = { cb, v -> cb.onUpdateChorus { p -> p.copy(mix = v) } }
                )
            )
        ),
        DspModuleSpec(
            kind = DspEffectKind.DELAY,
            shortBadge = "DELAY",
            titlePt = "Delay Digital",
            titleEn = "Digital Delay",
            descPt = "Eco com filtro analógico",
            descEn = "Echo with analog filter",
            accent = Color(0xFF60A5FA),
            faceplate = Color(0xFF1D4B8F),
            textColor = Color.White,
            estimatedLatencyMs = 0.8f,
            params = listOf(
                DspParamSpec(
                    key = "timeMs",
                    label = "TIME",
                    range = 40f..1200f,
                    defaultValue = 360f,
                    formatValue = { String.format(Locale.US, "%.0f ms", it) },
                    read = { it.delay.timeMs },
                    write = { cb, v -> cb.onUpdateDelay { p -> p.copy(timeMs = v) } }
                ),
                DspParamSpec(
                    key = "feedback",
                    label = "FBK",
                    range = 0f..0.85f,
                    defaultValue = 0.35f,
                    formatValue = { String.format(Locale.US, "%.0f%%", it * 100f) },
                    read = { it.delay.feedback },
                    write = { cb, v -> cb.onUpdateDelay { p -> p.copy(feedback = v) } }
                ),
                DspParamSpec(
                    key = "tone",
                    label = "TONE",
                    range = 0f..1f,
                    defaultValue = 0.50f,
                    formatValue = { String.format(Locale.US, "%.0f%%", it * 100f) },
                    read = { it.delay.tone },
                    write = { cb, v -> cb.onUpdateDelay { p -> p.copy(tone = v) } }
                ),
                DspParamSpec(
                    key = "mix",
                    label = "MIX",
                    range = 0f..1f,
                    defaultValue = 0.25f,
                    formatValue = { String.format(Locale.US, "%.0f%%", it * 100f) },
                    read = { it.delay.mix },
                    write = { cb, v -> cb.onUpdateDelay { p -> p.copy(mix = v) } }
                )
            )
        ),
        DspModuleSpec(
            kind = DspEffectKind.REVERB,
            shortBadge = "REVERB",
            titlePt = "Reverb Convolucional",
            titleEn = "Convolution Reverb",
            descPt = "Ambiência de estúdio",
            descEn = "Studio room ambience",
            accent = Color(0xFFA78BFA),
            faceplate = Color(0xFF5B3B8C),
            textColor = Color.White,
            estimatedLatencyMs = 0.9f,
            params = listOf(
                DspParamSpec(
                    key = "decaySec",
                    label = "DECAY",
                    range = 0.4f..4.0f,
                    defaultValue = 1.6f,
                    formatValue = { String.format(Locale.US, "%.1f s", it) },
                    read = { it.reverb.decaySec },
                    write = { cb, v -> cb.onUpdateReverb { p -> p.copy(decaySec = v) } }
                ),
                DspParamSpec(
                    key = "tone",
                    label = "TONE",
                    range = 0f..1f,
                    defaultValue = 0.55f,
                    formatValue = { String.format(Locale.US, "%.0f%%", it * 100f) },
                    read = { it.reverb.tone },
                    write = { cb, v -> cb.onUpdateReverb { p -> p.copy(tone = v) } }
                ),
                DspParamSpec(
                    key = "mix",
                    label = "MIX",
                    range = 0f..1f,
                    defaultValue = 0.20f,
                    formatValue = { String.format(Locale.US, "%.0f%%", it * 100f) },
                    read = { it.reverb.mix },
                    write = { cb, v -> cb.onUpdateReverb { p -> p.copy(mix = v) } }
                )
            )
        ),
        DspModuleSpec(
            kind = DspEffectKind.COMPRESSOR,
            shortBadge = "COMP",
            titlePt = "Comp Analógico",
            titleEn = "Analog Compressor",
            descPt = "Feed-forward, soft knee, 0 ms",
            descEn = "Feed-forward, soft knee, 0 ms",
            accent = Color(0xFF94A3B8),
            faceplate = Color(0xFF4E607A),
            textColor = Color.White,
            estimatedLatencyMs = 0.2f,
            params = listOf(
                DspParamSpec(
                    key = "thresholdDb",
                    label = "THR",
                    range = -40f..0f,
                    defaultValue = -18f,
                    formatValue = { String.format(Locale.US, "%.0f dB", it) },
                    read = { it.compressor.thresholdDb },
                    write = { cb, v -> cb.onUpdateCompressor { p -> p.copy(thresholdDb = v) } }
                ),
                DspParamSpec(
                    key = "ratio",
                    label = "RATIO",
                    range = 1f..12f,
                    defaultValue = 4.0f,
                    formatValue = { String.format(Locale.US, "%.1f:1", it) },
                    read = { it.compressor.ratio },
                    write = { cb, v -> cb.onUpdateCompressor { p -> p.copy(ratio = v) } }
                ),
                DspParamSpec(
                    key = "attackMs",
                    label = "ATK",
                    range = 0.5f..30f,
                    defaultValue = 3.0f,
                    formatValue = { String.format(Locale.US, "%.1f ms", it) },
                    read = { it.compressor.attackMs },
                    write = { cb, v -> cb.onUpdateCompressor { p -> p.copy(attackMs = v) } }
                ),
                DspParamSpec(
                    key = "releaseMs",
                    label = "REL",
                    range = 40f..300f,
                    defaultValue = 120f,
                    formatValue = { String.format(Locale.US, "%.0f ms", it) },
                    read = { it.compressor.releaseMs },
                    write = { cb, v -> cb.onUpdateCompressor { p -> p.copy(releaseMs = v) } }
                ),
                DspParamSpec(
                    key = "makeupDb",
                    label = "MAKE",
                    range = 0f..18f,
                    defaultValue = 4.0f,
                    formatValue = { String.format(Locale.US, "+%.1f dB", it) },
                    read = { it.compressor.makeupDb },
                    write = { cb, v -> cb.onUpdateCompressor { p -> p.copy(makeupDb = v) } }
                ),
                DspParamSpec(
                    key = "mix",
                    label = "MIX",
                    range = 0f..1f,
                    defaultValue = 1.0f,
                    formatValue = { String.format(Locale.US, "%.0f%%", it * 100f) },
                    read = { it.compressor.mix },
                    write = { cb, v -> cb.onUpdateCompressor { p -> p.copy(mix = v) } }
                )
            )
        ),
        DspModuleSpec(
            kind = DspEffectKind.WHAMMY,
            shortBadge = "WHAMMY",
            titlePt = "Whammy Pitch",
            titleEn = "Whammy Pitch",
            descPt = "WSOLA fase-alinhado ±2 oitavas",
            descEn = "Phase-aligned WSOLA ±2 octaves",
            accent = Color(0xFF818CF8),
            faceplate = Color(0xFF4338CA),
            textColor = Color.White,
            estimatedLatencyMs = 5.5f,
            params = listOf(
                DspParamSpec(
                    key = "pedal",
                    label = "PEDAL",
                    range = 0f..1f,
                    defaultValue = 1.0f,
                    formatValue = { String.format(Locale.US, "%.0f%%", it * 100f) },
                    read = { it.whammy.pedal },
                    write = { cb, v -> cb.onUpdateWhammy { p -> p.copy(pedal = v) } }
                ),
                DspParamSpec(
                    key = "semitones",
                    label = "SHIFT",
                    range = -24f..24f,
                    defaultValue = 12f,
                    formatValue = { String.format(Locale.US, "%+.0f st", it) },
                    read = { it.whammy.semitones },
                    write = { cb, v -> cb.onUpdateWhammy { p -> p.copy(semitones = v) } }
                ),
                DspParamSpec(
                    key = "dryMix",
                    label = "DRY MIX",
                    range = 0f..1f,
                    defaultValue = 0.0f,
                    formatValue = { String.format(Locale.US, "%.0f%%", it * 100f) },
                    read = { it.whammy.dryMix },
                    write = { cb, v -> cb.onUpdateWhammy { p -> p.copy(dryMix = v) } }
                )
            )
        ),
        DspModuleSpec(
            kind = DspEffectKind.OCTAVER,
            shortBadge = "OCTAVER",
            titlePt = "Octaver YIN",
            titleEn = "YIN Octaver",
            descPt = "Sub-oitavas YIN +1 / -1 / -2",
            descEn = "YIN tracking -1 / -2 & +1 octaves",
            accent = Color(0xFF5EEAD4),
            faceplate = Color(0xFF0D9488),
            textColor = Color.White,
            estimatedLatencyMs = 4.5f,
            params = listOf(
                DspParamSpec(
                    key = "sub1",
                    label = "SUB -1",
                    range = 0f..1f,
                    defaultValue = 0.55f,
                    formatValue = { String.format(Locale.US, "%.0f%%", it * 100f) },
                    read = { it.octaver.sub1 },
                    write = { cb, v -> cb.onUpdateOctaver { p -> p.copy(sub1 = v) } }
                ),
                DspParamSpec(
                    key = "sub2",
                    label = "SUB -2",
                    range = 0f..1f,
                    defaultValue = 0.25f,
                    formatValue = { String.format(Locale.US, "%.0f%%", it * 100f) },
                    read = { it.octaver.sub2 },
                    write = { cb, v -> cb.onUpdateOctaver { p -> p.copy(sub2 = v) } }
                ),
                DspParamSpec(
                    key = "octUp",
                    label = "OCT +1",
                    range = 0f..1f,
                    defaultValue = 0.0f,
                    formatValue = { String.format(Locale.US, "%.0f%%", it * 100f) },
                    read = { it.octaver.octUp },
                    write = { cb, v -> cb.onUpdateOctaver { p -> p.copy(octUp = v) } }
                ),
                DspParamSpec(
                    key = "dry",
                    label = "DRY",
                    range = 0f..1f,
                    defaultValue = 0.85f,
                    formatValue = { String.format(Locale.US, "%.0f%%", it * 100f) },
                    read = { it.octaver.dry },
                    write = { cb, v -> cb.onUpdateOctaver { p -> p.copy(dry = v) } }
                ),
                DspParamSpec(
                    key = "tone",
                    label = "TONE",
                    range = 0f..1f,
                    defaultValue = 0.60f,
                    formatValue = { String.format(Locale.US, "%.0f%%", it * 100f) },
                    read = { it.octaver.tone },
                    write = { cb, v -> cb.onUpdateOctaver { p -> p.copy(tone = v) } }
                )
            )
        )
    )

    private val byKind: Map<DspEffectKind, DspModuleSpec> = all.associateBy { it.kind }

    fun of(kind: DspEffectKind): DspModuleSpec = byKind.getValue(kind)
}
