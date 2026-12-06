#pragma once
#include "dsp_effects.h"
#include "dsp_tonestack.h"
#include "engine_types.h"
#include "nam_slot_interface.h"
#include <array>
#include <cstdint>
#include <vector>

namespace tone3000 {

class RigEngine {
public:
    RigEngine();
    ~RigEngine() = default;

    void prepare(float sampleRate, int32_t maxBlockSize);
    void processBlock(const float* input, float* output, int32_t numFrames) noexcept;

    void setEngineRunning(bool running) noexcept;
    bool isEngineRunning() const noexcept;
    void setTunerMode(bool enabled, bool monitorCleanSignal) noexcept;
    bool isTunerActive() const noexcept;
    void setMasterInputGainDb(float db) noexcept;
    void setMasterOutputGainDb(float db) noexcept;
    void setInputTonestack(bool enabled, float lowDb, float midDb, float highDb) noexcept;
    void setInputGate(bool enabled, float thresholdDb) noexcept;

    void setSlotOrder(int32_t position, int32_t slotIndex) noexcept;
    void setSlotModuleType(int32_t slotIndex, SlotModuleType type) noexcept;
    void setSlotBypass(int32_t slotIndex, SlotBypassState state) noexcept;
    void setSlotKnob(int32_t slotIndex, int32_t knobIndex, float valueDb) noexcept;
    void setSlotEqEnabled(int32_t slotIndex, bool enabled) noexcept;
    void setSlotGate(int32_t slotIndex, bool enabled, float thresholdDb) noexcept;

    // Unified Chain and DSP effects
    void setUnifiedChainOrder(const int32_t* nodeIds, int32_t count) noexcept;
    void setDspChorusParams(bool enabled, float rateHz, float depth, float tone, float mix) noexcept;
    void setDspDelayParams(bool enabled, float timeMs, float feedback, float tone, float mix) noexcept;
    void setDspReverbParams(bool enabled, float decaySec, float tone, float mix) noexcept;
    void setDspCompressorParams(bool enabled, float thresholdDb, float ratio,
                                float attackMs, float releaseMs, float makeupDb,
                                float kneeDb, float mix) noexcept;
    void setDspWhammyParams(bool enabled, float semitones, float pedal, float dryMix) noexcept;
    void setDspOctaverParams(bool enabled, float sub1, float sub2, float octUp,
                             float dry, float tone) noexcept;

    // Per-slot independent DSP effect parameters
    void setSlotDspChorusParams(int32_t slotIndex, bool enabled, float rateHz,
                                float depth, float tone, float mix) noexcept;
    void setSlotDspDelayParams(int32_t slotIndex, bool enabled, float timeMs,
                               float feedback, float tone, float mix) noexcept;
    void setSlotDspReverbParams(int32_t slotIndex, bool enabled, float decaySec,
                                float tone, float mix) noexcept;
    void setSlotDspCompressorParams(int32_t slotIndex, bool enabled, float thresholdDb,
                                    float ratio, float attackMs, float releaseMs,
                                    float makeupDb, float kneeDb, float mix) noexcept;
    void setSlotDspWhammyParams(int32_t slotIndex, bool enabled, float semitones,
                                float pedal, float dryMix) noexcept;
    void setSlotDspOctaverParams(int32_t slotIndex, bool enabled, float sub1,
                                 float sub2, float octUp, float dry, float tone) noexcept;
    void triggerMicroFade() noexcept;

    // Control/UI thread only: atomically swaps slot's NAM model and retires the previous one.
    void setSlotNamModel(int32_t slotIndex, INamModel* newModel);
    void setSlotSlimmableSize(int32_t slotIndex, float size);
    void setGlobalSlimmableSize(float size);
    int32_t countActiveNamSlots() const noexcept;
    void reclaimRetiredModels();

    const EngineTelemetry& telemetry() const noexcept { return telemetry_; }
    EngineTelemetry& mutableTelemetry() noexcept { return telemetry_; }
    void readScopeSamples(float* input, float* output, int32_t count) const noexcept;

private:
    void processSingleSlot(int32_t slotIndex, float* buffer, int32_t numFrames) noexcept;
    void recordScopeSamples(const float* input, const float* output, int32_t numFrames) noexcept;

    float sampleRate_{48000.0f};
    int32_t maxBlockSize_{1024};

    GlobalIoState globalIo_;
    std::array<SlotControlState, MAX_SLOTS> slots_;
    std::array<std::atomic<int32_t>, MAX_SLOTS> routingOrder_;

    struct SlotDspInstance {
        ChorusEffect chorus;
        DelayEffect delay;
        ReverbEffect reverb;
        CompressorEffect compressor;
        WhammyEffect whammy;
        OctaverEffect octaver;
    };

    // Unified chain nodes and DSP effects
    std::array<std::atomic<int32_t>, MAX_CHAIN_NODES> unifiedChainOrder_;
    std::atomic<int32_t> unifiedChainLength_{MAX_SLOTS};
    std::array<SlotDspInstance, MAX_SLOTS> slotDsps_;
    ChorusEffect chorus_;
    DelayEffect delay_;
    ReverbEffect reverb_;
    CompressorEffect compressor_;
    WhammyEffect whammy_;
    OctaverEffect octaver_;

    SimpleNoiseGate inputGate_;
    ThreeBandTonestack inputTonestack_;
    std::array<ThreeBandTonestack, MAX_SLOTS> slotEqs_;
    std::array<SimpleNoiseGate, MAX_SLOTS> slotGates_;
    std::array<NamSlotManager, MAX_SLOTS> slotNamModels_;
    std::array<float, MAX_SLOTS> slotWetMix_;
    std::atomic<bool> microFadeRequested_{false};
    float microFadeGain_{1.0f};

    std::vector<float> workBuffer_;
    std::vector<float> dryBypassBuffer_;
    std::vector<float> namOutBuffer_;
    std::array<std::atomic<float>, SCOPE_SAMPLE_COUNT> scopeInput_{};
    std::array<std::atomic<float>, SCOPE_SAMPLE_COUNT> scopeOutput_{};
    std::atomic<uint32_t> scopePublishedWritePos_{0};
    uint32_t scopeWritePos_{0};
    uint32_t scopeDecimationCounter_{0};
    EngineTelemetry telemetry_;
};

} // namespace tone3000
