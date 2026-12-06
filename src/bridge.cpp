#include "bridge.h"
#include "nam_core_model.h"
#include "oboe_audio_host.h"
#include "rig_engine.h"
#include <algorithm>
#include <atomic>

namespace {

tone3000::RigEngine& globalEngine() noexcept {
    static tone3000::RigEngine instance;
    return instance;
}

tone3000::OboeAudioHost& globalAudioHost() noexcept {
    static tone3000::OboeAudioHost host(globalEngine());
    return host;
}

} // namespace

extern "C" {

void enginePrepare(float sampleRate, int32_t maxBlockSize) {
    globalEngine().prepare(sampleRate, maxBlockSize);
}

void engineSetRunning(bool running) {
    globalEngine().setEngineRunning(running);
}

bool engineIsRunning() {
    return globalEngine().isEngineRunning();
}

void setTunerMode(bool enabled, bool monitorCleanSignal) {
    globalEngine().setTunerMode(enabled, monitorCleanSignal);
}

void engineProcessBlock(const float* input, float* output, int32_t numFrames) {
    globalEngine().processBlock(input, output, numFrames);
}

bool audioHostStart(int32_t preferredSampleRate, int32_t preferredFramesPerBurst) {
    return globalAudioHost().start(preferredSampleRate, preferredFramesPerBurst);
}

void audioHostStop() {
    globalAudioHost().stop();
}

bool audioHostIsRunning() {
    return globalAudioHost().isRunning();
}

void audioHostApplyAdaptiveBuffer(int32_t activeNamSlots) {
    globalAudioHost().updateAdaptiveBuffer(activeNamSlots);
}

void setSlotSlimmableSize(int32_t slotIdx, float size) {
    globalEngine().setSlotSlimmableSize(slotIdx, size);
}

void setGlobalSlimmableSize(float size) {
    globalEngine().setGlobalSlimmableSize(size);
}

void setMasterIo(float inputGainDb, float outputGainDb,
                 bool eqEnabled, float lowDb, float midDb, float highDb) {
    auto& engine = globalEngine();
    engine.setMasterInputGainDb(inputGainDb);
    engine.setMasterOutputGainDb(outputGainDb);
    engine.setInputTonestack(eqEnabled, lowDb, midDb, highDb);
}

void setInputGate(bool enabled, float thresholdDb) {
    globalEngine().setInputGate(enabled, thresholdDb);
}

void setSlotConfig(int32_t slotIdx, int32_t moduleType, int32_t bypassState,
                   bool gateEnabled, float gateThreshDb) {
    auto& engine = globalEngine();
    engine.setSlotModuleType(slotIdx, static_cast<tone3000::SlotModuleType>(moduleType));
    engine.setSlotBypass(slotIdx, static_cast<tone3000::SlotBypassState>(bypassState));
    engine.setSlotGate(slotIdx, gateEnabled, gateThreshDb);
}

void setSlotEqEnabled(int32_t slotIdx, bool enabled) {
    globalEngine().setSlotEqEnabled(slotIdx, enabled);
}

void setSlotKnob(int32_t slotIdx, int32_t knobIdx, float valueDb) {
    globalEngine().setSlotKnob(slotIdx, knobIdx, valueDb);
}

void setSlotOrder(const int32_t* order, int32_t count) {
    if (!order) return;
    auto& engine = globalEngine();
    const int32_t n = std::min<int32_t>(count, tone3000::MAX_SLOTS);
    for (int32_t i = 0; i < n; ++i) {
        // Clamp out-of-range slot indices instead of dropping the whole update.
        const int32_t slot = std::clamp<int32_t>(order[i], 0, tone3000::MAX_SLOTS - 1);
        engine.setSlotOrder(i, slot);
    }
}

void setUnifiedChainOrder(const int32_t* nodeIds, int32_t count) {
    globalEngine().setUnifiedChainOrder(nodeIds, count);
}

void setDspChorusParams(bool enabled, float rateHz, float depth, float tone, float mix) {
    globalEngine().setDspChorusParams(enabled, rateHz, depth, tone, mix);
}

void setDspDelayParams(bool enabled, float timeMs, float feedback, float tone, float mix) {
    globalEngine().setDspDelayParams(enabled, timeMs, feedback, tone, mix);
}

void setDspReverbParams(bool enabled, float decaySec, float tone, float mix) {
    globalEngine().setDspReverbParams(enabled, decaySec, tone, mix);
}

void setDspCompressorParams(bool enabled, float thresholdDb, float ratio,
                            float attackMs, float releaseMs, float makeupDb,
                            float kneeDb, float mix) {
    globalEngine().setDspCompressorParams(enabled, thresholdDb, ratio, attackMs,
                                          releaseMs, makeupDb, kneeDb, mix);
}

void setDspWhammyParams(bool enabled, float semitones, float pedal, float dryMix) {
    globalEngine().setDspWhammyParams(enabled, semitones, pedal, dryMix);
}

void setDspOctaverParams(bool enabled, float sub1, float sub2, float octUp,
                         float dry, float tone) {
    globalEngine().setDspOctaverParams(enabled, sub1, sub2, octUp, dry, tone);
}

void setSlotDspChorusParams(int32_t slotIdx, bool enabled, float rateHz, float depth,
                            float tone, float mix) {
    globalEngine().setSlotDspChorusParams(slotIdx, enabled, rateHz, depth, tone, mix);
}

void setSlotDspDelayParams(int32_t slotIdx, bool enabled, float timeMs, float feedback,
                           float tone, float mix) {
    globalEngine().setSlotDspDelayParams(slotIdx, enabled, timeMs, feedback, tone, mix);
}

void setSlotDspReverbParams(int32_t slotIdx, bool enabled, float decaySec, float tone, float mix) {
    globalEngine().setSlotDspReverbParams(slotIdx, enabled, decaySec, tone, mix);
}

void setSlotDspCompressorParams(int32_t slotIdx, bool enabled, float thresholdDb, float ratio,
                                float attackMs, float releaseMs, float makeupDb,
                                float kneeDb, float mix) {
    globalEngine().setSlotDspCompressorParams(slotIdx, enabled, thresholdDb, ratio, attackMs,
                                              releaseMs, makeupDb, kneeDb, mix);
}

void setSlotDspWhammyParams(int32_t slotIdx, bool enabled, float semitones, float pedal,
                            float dryMix) {
    globalEngine().setSlotDspWhammyParams(slotIdx, enabled, semitones, pedal, dryMix);
}

void setSlotDspOctaverParams(int32_t slotIdx, bool enabled, float sub1, float sub2,
                             float octUp, float dry, float tone) {
    globalEngine().setSlotDspOctaverParams(slotIdx, enabled, sub1, sub2, octUp, dry, tone);
}

tone3000::INamModel* createNamModelFromJson(const char* jsonText, double sampleRate) {
    auto model = tone3000::NamCoreModel::fromJson(jsonText, sampleRate);
    return model.release();
}

tone3000::INamModel* createNamModelFromFile(const char* filePath, double sampleRate) {
    auto model = tone3000::NamCoreModel::fromFile(filePath, sampleRate);
    return model.release();
}

void destroyNamModel(tone3000::INamModel* model) {
    delete model;
}

bool loadSlotNamModelFromJson(int32_t slotIdx, const char* jsonText, double sampleRate) {
    if (slotIdx < 0 || slotIdx >= tone3000::MAX_SLOTS) return false;
    auto model = tone3000::NamCoreModel::fromJson(jsonText, sampleRate);
    if (!model) return false;
    globalEngine().setSlotNamModel(slotIdx, model.release());
    return true;
}

bool loadSlotNamModelFromFile(int32_t slotIdx, const char* filePath, double sampleRate) {
    if (slotIdx < 0 || slotIdx >= tone3000::MAX_SLOTS) return false;
    auto model = tone3000::NamCoreModel::fromFile(filePath, sampleRate);
    if (!model) return false;
    globalEngine().setSlotNamModel(slotIdx, model.release());
    return true;
}

void setSlotNamModel(int32_t slotIdx, tone3000::INamModel* newModel) {
    globalEngine().setSlotNamModel(slotIdx, newModel);
}

void setPreferredAudioDevices(int32_t inputDeviceId, int32_t outputDeviceId) {
    globalAudioHost().setAudioRouteTargets(inputDeviceId, inputDeviceId > 0, outputDeviceId, outputDeviceId > 0);
}

void setAudioRouteTargets(int32_t inputDeviceId, bool inputAvailable,
                          int32_t outputDeviceId, bool outputAvailable) {
    globalAudioHost().setAudioRouteTargets(inputDeviceId, inputAvailable, outputDeviceId, outputAvailable);
}

void setTestRiffEnabled(bool enabled) {
    globalAudioHost().setTestRiffEnabled(enabled);
}

void audioHostResetXRuns() {
    globalAudioHost().resetXRuns();
}

void getEngineTelemetry(Tone3000TelemetrySnapshot* outSnapshot) {
    if (!outSnapshot) return;
    globalAudioHost().ensureAdpfSession();
    const auto& t = globalEngine().telemetry();
    outSnapshot->guitarInDbfs = t.guitarInDbfs.load(std::memory_order_relaxed);
    outSnapshot->masterOutDbfs = t.masterOutDbfs.load(std::memory_order_relaxed);
    for (int32_t i = 0; i < tone3000::MAX_SLOTS; ++i) {
        outSnapshot->stageInDbfs[i] = t.stageInDbfs[i].load(std::memory_order_relaxed);
        outSnapshot->stageOutDbfs[i] = t.stageOutDbfs[i].load(std::memory_order_relaxed);
    }
    outSnapshot->latencyMs = t.latencyMs.load(std::memory_order_relaxed);
    outSnapshot->dspLoadPercent = t.dspLoadPercent.load(std::memory_order_relaxed);
    outSnapshot->xRunCount = t.xRunCount.load(std::memory_order_relaxed);
}

void getEngineScopeSamples(float* input, float* output, int32_t count) {
    globalEngine().readScopeSamples(input, output, count);
}

} // extern "C"
