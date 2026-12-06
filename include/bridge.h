#pragma once
#include "engine_types.h"
#include "nam_slot_interface.h"
#include <cstdint>

#ifdef __cplusplus
extern "C" {
#endif

// The packed telemetry ABI is intentionally frozen at 13 floats:
// 2 master + 4 stage-in + 4 stage-out + latency + dspLoad + xRuns.
// EngineTelemetry itself scales with MAX_SLOTS, but only the first
// TELEMETRY_VISIBLE_SLOTS meters cross the JNI boundary, so widening the
// slot count cannot shift the offsets consumed by Kotlin.
constexpr int32_t TELEMETRY_VISIBLE_SLOTS = 4;

struct Tone3000TelemetrySnapshot {
    float guitarInDbfs;
    float masterOutDbfs;
    float stageInDbfs[tone3000::MAX_SLOTS];
    float stageOutDbfs[tone3000::MAX_SLOTS];
    float latencyMs;
    float dspLoadPercent;
    uint32_t xRunCount;
};

void enginePrepare(float sampleRate, int32_t maxBlockSize);
void engineSetRunning(bool running);
bool engineIsRunning();
void setTunerMode(bool enabled, bool monitorCleanSignal);
void engineProcessBlock(const float* input, float* output, int32_t numFrames);

bool audioHostStart(int32_t preferredSampleRate, int32_t preferredFramesPerBurst);
void audioHostStop();
bool audioHostIsRunning();
void audioHostApplyAdaptiveBuffer(int32_t activeNamSlots);

void setSlotSlimmableSize(int32_t slotIdx, float size);
void setGlobalSlimmableSize(float size);

void setMasterIo(float inputGainDb, float outputGainDb,
                 bool eqEnabled, float lowDb, float midDb, float highDb);
void setInputGate(bool enabled, float thresholdDb);

void setSlotConfig(int32_t slotIdx, int32_t moduleType, int32_t bypassState,
                   bool gateEnabled, float gateThreshDb);
void setSlotEqEnabled(int32_t slotIdx, bool enabled);

void setSlotKnob(int32_t slotIdx, int32_t knobIdx, float valueDb);
// Array-based routing: keeps the ABI stable when the slot count changes.
void setSlotOrder(const int32_t* order, int32_t count);

// Unified chain and C++ DSP effects
void setUnifiedChainOrder(const int32_t* nodeIds, int32_t count);
void setDspChorusParams(bool enabled, float rateHz, float depth, float tone, float mix);
void setDspDelayParams(bool enabled, float timeMs, float feedback, float tone, float mix);
void setDspReverbParams(bool enabled, float decaySec, float tone, float mix);
void setDspCompressorParams(bool enabled, float thresholdDb, float ratio,
                            float attackMs, float releaseMs, float makeupDb,
                            float kneeDb, float mix);
void setDspWhammyParams(bool enabled, float semitones, float pedal, float dryMix);
void setDspOctaverParams(bool enabled, float sub1, float sub2, float octUp,
                         float dry, float tone);
void setSlotDspChorusParams(int32_t slotIdx, bool enabled, float rateHz, float depth,
                            float tone, float mix);
void setSlotDspDelayParams(int32_t slotIdx, bool enabled, float timeMs, float feedback,
                           float tone, float mix);
void setSlotDspReverbParams(int32_t slotIdx, bool enabled, float decaySec, float tone, float mix);
void setSlotDspCompressorParams(int32_t slotIdx, bool enabled, float thresholdDb, float ratio,
                                float attackMs, float releaseMs, float makeupDb,
                                float kneeDb, float mix);
void setSlotDspWhammyParams(int32_t slotIdx, bool enabled, float semitones, float pedal,
                            float dryMix);
void setSlotDspOctaverParams(int32_t slotIdx, bool enabled, float sub1, float sub2,
                             float octUp, float dry, float tone);

// Control/UI thread only: build INamModel from .nam JSON or file outside processBlock.
tone3000::INamModel* createNamModelFromJson(const char* jsonText, double sampleRate);
tone3000::INamModel* createNamModelFromFile(const char* filePath, double sampleRate);
void destroyNamModel(tone3000::INamModel* model);

// Control/UI thread only: build & atomically install into slot (retiring old model safely).
bool loadSlotNamModelFromJson(int32_t slotIdx, const char* jsonText, double sampleRate);
bool loadSlotNamModelFromFile(int32_t slotIdx, const char* filePath, double sampleRate);

// Takes ownership of newModel and safely retires the previous model outside the audio thread.
void setSlotNamModel(int32_t slotIdx, tone3000::INamModel* newModel);

void getEngineTelemetry(Tone3000TelemetrySnapshot* outSnapshot);
void getEngineScopeSamples(float* input, float* output, int32_t count);
void setPreferredAudioDevices(int32_t inputDeviceId, int32_t outputDeviceId);
void setAudioRouteTargets(int32_t inputDeviceId, bool inputAvailable,
                          int32_t outputDeviceId, bool outputAvailable);
void setTestRiffEnabled(bool enabled);
void audioHostResetXRuns();

#ifdef __cplusplus
}
#endif
