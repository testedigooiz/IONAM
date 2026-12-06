package com.tone3000.nam

import com.tone3000.nam.model.TelemetrySnapshot

object NativeRigBridge {
    const val SILENCE_DBFS = -96.0f
    const val TELEMETRY_SIZE = 13
    const val SCOPE_SIZE = 128

    private var nativeLoaded = false

    init {
        nativeLoaded = try {
            System.loadLibrary("tone3000_bridge")
            true
        } catch (_: UnsatisfiedLinkError) {
            false
        }
    }

    fun isNativeAvailable(): Boolean = nativeLoaded

    external fun prepare(sampleRate: Float, maxBlockSize: Int)
    external fun setRunning(running: Boolean)
    external fun setTunerMode(enabled: Boolean, monitorCleanSignal: Boolean)
    external fun startAudioHost(preferredSampleRate: Int, preferredFramesPerBurst: Int): Boolean
    external fun stopAudioHost()
    external fun isAudioHostRunning(): Boolean
    external fun applyAdaptiveBuffer(activeNamSlots: Int)
    external fun setSlotSlimmableSize(slotIdx: Int, size: Float)
    external fun setGlobalSlimmableSize(size: Float)

    external fun setMasterIo(
        inputGainDb: Float,
        outputGainDb: Float,
        eqEnabled: Boolean,
        lowDb: Float,
        midDb: Float,
        highDb: Float
    )

    external fun setInputGate(enabled: Boolean, thresholdDb: Float)

    external fun setSlotConfig(
        slotIdx: Int,
        moduleType: Int,
        bypassState: Int,
        gateEnabled: Boolean,
        gateThreshDb: Float
    )

    external fun setSlotEqEnabled(slotIdx: Int, enabled: Boolean)

    external fun setSlotKnob(slotIdx: Int, knobIdx: Int, valueDb: Float)
    external fun setSlotOrder(order: IntArray)
    external fun setUnifiedChainOrder(nodeIds: IntArray)
    external fun setDspChorusParams(enabled: Boolean, rateHz: Float, depth: Float, tone: Float, mix: Float)
    external fun setDspDelayParams(enabled: Boolean, timeMs: Float, feedback: Float, tone: Float, mix: Float)
    external fun setDspReverbParams(enabled: Boolean, decaySec: Float, tone: Float, mix: Float)
    external fun setDspCompressorParams(
        enabled: Boolean,
        thresholdDb: Float,
        ratio: Float,
        attackMs: Float,
        releaseMs: Float,
        makeupDb: Float,
        kneeDb: Float,
        mix: Float
    )
    external fun setDspWhammyParams(enabled: Boolean, semitones: Float, pedal: Float, dryMix: Float)
    external fun setDspOctaverParams(
        enabled: Boolean,
        sub1: Float,
        sub2: Float,
        octUp: Float,
        dry: Float,
        tone: Float
    )

    external fun setSlotDspChorusParams(
        slotIdx: Int,
        enabled: Boolean,
        rateHz: Float,
        depth: Float,
        tone: Float,
        mix: Float
    )
    external fun setSlotDspDelayParams(
        slotIdx: Int,
        enabled: Boolean,
        timeMs: Float,
        feedback: Float,
        tone: Float,
        mix: Float
    )
    external fun setSlotDspReverbParams(
        slotIdx: Int,
        enabled: Boolean,
        decaySec: Float,
        tone: Float,
        mix: Float
    )
    external fun setSlotDspCompressorParams(
        slotIdx: Int,
        enabled: Boolean,
        thresholdDb: Float,
        ratio: Float,
        attackMs: Float,
        releaseMs: Float,
        makeupDb: Float,
        kneeDb: Float,
        mix: Float
    )
    external fun setSlotDspWhammyParams(
        slotIdx: Int,
        enabled: Boolean,
        semitones: Float,
        pedal: Float,
        dryMix: Float
    )
    external fun setSlotDspOctaverParams(
        slotIdx: Int,
        enabled: Boolean,
        sub1: Float,
        sub2: Float,
        octUp: Float,
        dry: Float,
        tone: Float
    )

    external fun loadSlotNamFromFile(slotIdx: Int, filePath: String, sampleRate: Double): Boolean
    external fun loadSlotNamFromJson(slotIdx: Int, jsonText: String, sampleRate: Double): Boolean
    external fun clearSlotNamModel(slotIdx: Int)
    external fun setPreferredAudioDevices(inputDeviceId: Int, outputDeviceId: Int)
    external fun setAudioRouteTargets(
        inputDeviceId: Int,
        inputAvailable: Boolean,
        outputDeviceId: Int,
        outputAvailable: Boolean
    )
    external fun setTestRiffEnabled(enabled: Boolean)
    external fun resetXRuns()

    external fun getTelemetry(outValues: FloatArray): Boolean
    external fun getScopeSamples(inputValues: FloatArray, outputValues: FloatArray): Boolean

    fun readTelemetry(buffer: FloatArray = FloatArray(TELEMETRY_SIZE)): TelemetrySnapshot {
        if (!nativeLoaded || !getTelemetry(buffer)) {
            return TelemetrySnapshot.silence()
        }
        return TelemetrySnapshot(
            guitarInDbfs = buffer[0],
            masterOutDbfs = buffer[1],
            stageInDbfs = listOf(buffer[2], buffer[3], buffer[4], buffer[5]),
            stageOutDbfs = listOf(buffer[6], buffer[7], buffer[8], buffer[9]),
            latencyMs = buffer[10],
            dspLoadPercent = buffer[11],
            xRunCount = buffer[12].toInt().coerceAtLeast(0)
        )
    }
}
