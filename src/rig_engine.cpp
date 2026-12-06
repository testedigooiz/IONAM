#include "rig_engine.h"
#include <algorithm>
#include <cstring>

namespace tone3000 {

RigEngine::RigEngine() {
    for (int32_t i = 0; i < MAX_SLOTS; ++i) {
        routingOrder_[i].store(i, std::memory_order_relaxed);
        slotWetMix_[i] = 0.0f;
    }
    for (int32_t i = 0; i < MAX_CHAIN_NODES; ++i) {
        // Only real slot ids are defaults; higher chain positions start empty.
        unifiedChainOrder_[i].store(i < MAX_SLOTS ? i : -1, std::memory_order_relaxed);
    }
    unifiedChainLength_.store(MAX_SLOTS, std::memory_order_relaxed);
}

void RigEngine::prepare(float sampleRate, int32_t maxBlockSize) {
    sampleRate_ = (sampleRate > 0.0f) ? sampleRate : 48000.0f;
    maxBlockSize_ = std::max<int32_t>(64, maxBlockSize);

    workBuffer_.assign(static_cast<size_t>(maxBlockSize_), 0.0f);
    dryBypassBuffer_.assign(static_cast<size_t>(maxBlockSize_), 0.0f);
    namOutBuffer_.assign(static_cast<size_t>(maxBlockSize_), 0.0f);
    scopeWritePos_ = 0;
    scopeDecimationCounter_ = 0;
    scopePublishedWritePos_.store(0u, std::memory_order_relaxed);
    for (int32_t i = 0; i < SCOPE_SAMPLE_COUNT; ++i) {
        scopeInput_[i].store(0.0f, std::memory_order_relaxed);
        scopeOutput_[i].store(0.0f, std::memory_order_relaxed);
    }

    chorus_.prepare(sampleRate_);
    delay_.prepare(sampleRate_);
    reverb_.prepare(sampleRate_);
    compressor_.prepare(sampleRate_);
    whammy_.prepare(sampleRate_);
    octaver_.prepare(sampleRate_);

    inputGate_.reset();
    inputTonestack_.reset();
    for (int32_t i = 0; i < MAX_SLOTS; ++i) {
        slotDsps_[i].chorus.prepare(sampleRate_);
        slotDsps_[i].delay.prepare(sampleRate_);
        slotDsps_[i].reverb.prepare(sampleRate_);
        slotDsps_[i].compressor.prepare(sampleRate_);
        slotDsps_[i].whammy.prepare(sampleRate_);
        slotDsps_[i].octaver.prepare(sampleRate_);
        slotEqs_[i].reset();
        slotGates_[i].reset();
        const bool isActive = (slots_[i].bypassState.load(std::memory_order_relaxed) ==
                               static_cast<int32_t>(SlotBypassState::ACTIVE));
        slotWetMix_[i] = isActive ? 1.0f : 0.0f;
    }
    microFadeRequested_.store(false, std::memory_order_release);
    microFadeGain_ = 1.0f;
    telemetry_.resetMeters();
}

void RigEngine::processBlock(const float* input, float* output, int32_t numFrames) noexcept {
    if (!output || numFrames <= 0) return;
    const int32_t frames = std::min(numFrames, maxBlockSize_);

    // Exclusive Tuner Mode: clean DI input directly to tuner buffer; ZERO slot/NAM/EQ/Gate processing.
    if (globalIo_.tunerActive.load(std::memory_order_acquire)) {
        if (!input) {
            std::memset(output, 0, static_cast<size_t>(numFrames) * sizeof(float));
            telemetry_.resetMeters();
            return;
        }

        telemetry_.guitarInDbfs.store(measurePeakDbfs(input, frames), std::memory_order_relaxed);
        for (int32_t i = 0; i < MAX_SLOTS; ++i) {
            telemetry_.stageInDbfs[i].store(SILENCE_DBFS, std::memory_order_relaxed);
            telemetry_.stageOutDbfs[i].store(SILENCE_DBFS, std::memory_order_relaxed);
        }

        if (globalIo_.tunerMonitorClean.load(std::memory_order_acquire)) {
            for (int32_t i = 0; i < frames; ++i) {
                float s = input[i];
                if (s > 1.0f) s = 1.0f;
                else if (s < -1.0f) s = -1.0f;
                output[i] = s;
            }
            if (frames < numFrames) {
                std::memset(output + frames, 0, static_cast<size_t>(numFrames - frames) * sizeof(float));
            }
            telemetry_.masterOutDbfs.store(measurePeakDbfs(output, frames), std::memory_order_relaxed);
            recordScopeSamples(input, output, frames);
        } else {
            std::memset(output, 0, static_cast<size_t>(numFrames) * sizeof(float));
            telemetry_.masterOutDbfs.store(SILENCE_DBFS, std::memory_order_relaxed);
        }
        return;
    }

    if (!globalIo_.engineRunning.load(std::memory_order_acquire) || !input) {
        std::memset(output, 0, static_cast<size_t>(numFrames) * sizeof(float));
        telemetry_.resetMeters();
        return;
    }

    const float masterInLin = dbToLinear(globalIo_.masterInputGainDb.load(std::memory_order_relaxed));
    for (int32_t i = 0; i < frames; ++i) {
        const float raw = std::isfinite(input[i]) ? input[i] : 0.0f;
        workBuffer_[i] = sanitizeDenormal(raw * masterInLin);
    }

    if (globalIo_.inputGateEnabled.load(std::memory_order_relaxed)) {
        inputGate_.processBlock(
            workBuffer_.data(), frames, sampleRate_,
            globalIo_.inputGateThresholdDb.load(std::memory_order_relaxed));
    }

    if (globalIo_.inputEqEnabled.load(std::memory_order_relaxed)) {
        inputTonestack_.processBlock(
            workBuffer_.data(), frames, sampleRate_,
            globalIo_.inputLowDb.load(std::memory_order_relaxed),
            globalIo_.inputMidDb.load(std::memory_order_relaxed),
            globalIo_.inputHighDb.load(std::memory_order_relaxed));
    }

    telemetry_.guitarInDbfs.store(measurePeakDbfs(workBuffer_.data(), frames), std::memory_order_relaxed);

    const int32_t chainLen = unifiedChainLength_.load(std::memory_order_acquire);
    for (int32_t step = 0; step < chainLen; ++step) {
        const int32_t nodeId = unifiedChainOrder_[step].load(std::memory_order_acquire);
        if (nodeId >= 0 && nodeId < MAX_SLOTS) {
            telemetry_.stageInDbfs[nodeId].store(
                measurePeakDbfs(workBuffer_.data(), frames), std::memory_order_relaxed);
            processSingleSlot(nodeId, workBuffer_.data(), frames);
            telemetry_.stageOutDbfs[nodeId].store(
                measurePeakDbfs(workBuffer_.data(), frames), std::memory_order_relaxed);
        } else if (nodeId == NODE_DSP_CHORUS) {
            chorus_.processBlock(workBuffer_.data(), frames);
        } else if (nodeId == NODE_DSP_DELAY) {
            delay_.processBlock(workBuffer_.data(), frames);
        } else if (nodeId == NODE_DSP_REVERB) {
            reverb_.processBlock(workBuffer_.data(), frames);
        } else if (nodeId == NODE_DSP_COMPRESSOR) {
            compressor_.processBlock(workBuffer_.data(), frames);
        } else if (nodeId == NODE_DSP_WHAMMY) {
            whammy_.processBlock(workBuffer_.data(), frames);
        } else if (nodeId == NODE_DSP_OCTAVER) {
            octaver_.processBlock(workBuffer_.data(), frames);
        }
    }

    if (microFadeRequested_.exchange(false, std::memory_order_acq_rel)) {
        microFadeGain_ = 0.0f;
    }
    const float fadeStep = 1.0f / std::max(1.0f, 0.007f * sampleRate_); // ~7ms click-free micro-fade

    const float masterOutLin = dbToLinear(globalIo_.masterOutputGainDb.load(std::memory_order_relaxed));
    constexpr float kSoftKnee = 0.92f;
    constexpr float kHeadroom = 1.0f - kSoftKnee;
    for (int32_t i = 0; i < frames; ++i) {
        if (microFadeGain_ < 1.0f) {
            microFadeGain_ = std::min(1.0f, microFadeGain_ + fadeStep);
        }
        float sample = sanitizeDenormal(workBuffer_[i]) * masterOutLin * microFadeGain_;
        if (sample > kSoftKnee) {
            sample = kSoftKnee + kHeadroom * std::tanh((sample - kSoftKnee) / kHeadroom);
        } else if (sample < -kSoftKnee) {
            sample = -kSoftKnee + kHeadroom * std::tanh((sample + kSoftKnee) / kHeadroom);
        }
        output[i] = sanitizeDenormal(sample);
    }

    if (frames < numFrames) {
        std::memset(output + frames, 0, static_cast<size_t>(numFrames - frames) * sizeof(float));
    }

    telemetry_.masterOutDbfs.store(measurePeakDbfs(output, frames), std::memory_order_relaxed);
    recordScopeSamples(input, output, frames);
}

void RigEngine::recordScopeSamples(
    const float* input, const float* output, int32_t numFrames) noexcept {
    if (!input || !output || numFrames <= 0) return;

    for (int32_t i = 0; i < numFrames; ++i) {
        if (++scopeDecimationCounter_ < 4u) continue;
        scopeDecimationCounter_ = 0;
        scopeInput_[scopeWritePos_].store(input[i], std::memory_order_relaxed);
        scopeOutput_[scopeWritePos_].store(output[i], std::memory_order_relaxed);
        scopeWritePos_ = (scopeWritePos_ + 1u) % SCOPE_SAMPLE_COUNT;
    }
    scopePublishedWritePos_.store(scopeWritePos_, std::memory_order_release);
}

void RigEngine::readScopeSamples(float* input, float* output, int32_t count) const noexcept {
    if (!input || !output || count <= 0) return;
    const int32_t samples = std::min(count, SCOPE_SAMPLE_COUNT);
    const uint32_t writePos = scopePublishedWritePos_.load(std::memory_order_acquire);
    const uint32_t start = (writePos + SCOPE_SAMPLE_COUNT - static_cast<uint32_t>(samples)) %
        SCOPE_SAMPLE_COUNT;

    for (int32_t i = 0; i < samples; ++i) {
        const uint32_t index = (start + static_cast<uint32_t>(i)) % SCOPE_SAMPLE_COUNT;
        input[i] = scopeInput_[index].load(std::memory_order_relaxed);
        output[i] = scopeOutput_[index].load(std::memory_order_relaxed);
    }
    for (int32_t i = samples; i < count; ++i) {
        input[i] = 0.0f;
        output[i] = 0.0f;
    }
}

void RigEngine::processSingleSlot(int32_t slotIndex, float* buffer, int32_t numFrames) noexcept {
    SlotControlState& slot = slots_[slotIndex];
    const auto bypassState = static_cast<SlotBypassState>(
        slot.bypassState.load(std::memory_order_acquire));

    const float targetMix = (bypassState == SlotBypassState::ACTIVE) ? 1.0f : 0.0f;
    float currentMix = slotWetMix_[slotIndex];

    // TRUE_BYPASS settled: skip gate, NAM model, EQ, and gain completely.
    if (targetMix == 0.0f && currentMix <= 0.0001f) {
        slotWetMix_[slotIndex] = 0.0f;
        return;
    }

    const bool inTransition = std::fabs(targetMix - currentMix) > 0.0001f;
    if (inTransition) {
        std::memcpy(dryBypassBuffer_.data(), buffer, static_cast<size_t>(numFrames) * sizeof(float));
    }

    const auto moduleType = static_cast<SlotModuleType>(
        slot.moduleType.load(std::memory_order_acquire));
    if (moduleType == SlotModuleType::DSP_EFFECT) {
        const auto dspKind = static_cast<SlotDspKind>(
            slot.dspKind.load(std::memory_order_acquire));
        switch (dspKind) {
            case SlotDspKind::CHORUS:
                slotDsps_[slotIndex].chorus.processBlock(buffer, numFrames);
                break;
            case SlotDspKind::DELAY:
                slotDsps_[slotIndex].delay.processBlock(buffer, numFrames);
                break;
            case SlotDspKind::REVERB:
                slotDsps_[slotIndex].reverb.processBlock(buffer, numFrames);
                break;
            case SlotDspKind::COMPRESSOR:
                slotDsps_[slotIndex].compressor.processBlock(buffer, numFrames);
                break;
            case SlotDspKind::WHAMMY:
                slotDsps_[slotIndex].whammy.processBlock(buffer, numFrames);
                break;
            case SlotDspKind::OCTAVER:
                slotDsps_[slotIndex].octaver.processBlock(buffer, numFrames);
                break;
            case SlotDspKind::NONE:
            default:
                break;
        }
        if (inTransition) {
            const float step = 1.0f / (0.005f * sampleRate_);
            for (int32_t i = 0; i < numFrames; ++i) {
                if (currentMix < targetMix) currentMix = std::min(targetMix, currentMix + step);
                else if (currentMix > targetMix) currentMix = std::max(targetMix, currentMix - step);
                buffer[i] = dryBypassBuffer_[i] * (1.0f - currentMix) + buffer[i] * currentMix;
            }
            slotWetMix_[slotIndex] = currentMix;
        }
        return;
    }

    if (slot.gateEnabled.load(std::memory_order_relaxed)) {
        slotGates_[slotIndex].processBlock(
            buffer, numFrames, sampleRate_,
            slot.gateThresholdDb.load(std::memory_order_relaxed));
    }

    const float preGainLin = dbToLinear(slot.knobs[KNOB_PRE_GAIN].load(std::memory_order_relaxed));
    for (int32_t i = 0; i < numFrames; ++i) {
        buffer[i] *= preGainLin;
    }

    if (moduleType == SlotModuleType::NAM_AMP) {
        if (slotNamModels_[slotIndex].processAudio(buffer, namOutBuffer_.data(), numFrames)) {
            std::memcpy(buffer, namOutBuffer_.data(), static_cast<size_t>(numFrames) * sizeof(float));
        }
    }

    if (slot.eqEnabled.load(std::memory_order_relaxed)) {
        slotEqs_[slotIndex].processBlock(
            buffer, numFrames, sampleRate_,
            slot.knobs[KNOB_BASS].load(std::memory_order_relaxed),
            slot.knobs[KNOB_MID].load(std::memory_order_relaxed),
            slot.knobs[KNOB_TREBLE].load(std::memory_order_relaxed));
    }

    const float slotOutLin = dbToLinear(slot.knobs[KNOB_MASTER_LVL].load(std::memory_order_relaxed));
    for (int32_t i = 0; i < numFrames; ++i) {
        buffer[i] *= slotOutLin;
    }

    if (inTransition) {
        const float step = 1.0f / (0.005f * sampleRate_);
        for (int32_t i = 0; i < numFrames; ++i) {
            if (currentMix < targetMix) currentMix = std::min(targetMix, currentMix + step);
            else if (currentMix > targetMix) currentMix = std::max(targetMix, currentMix - step);
            buffer[i] = dryBypassBuffer_[i] * (1.0f - currentMix) + buffer[i] * currentMix;
        }
        slotWetMix_[slotIndex] = currentMix;
    }
}

void RigEngine::setEngineRunning(bool running) noexcept {
    globalIo_.engineRunning.store(running, std::memory_order_release);
}
bool RigEngine::isEngineRunning() const noexcept {
    return globalIo_.engineRunning.load(std::memory_order_acquire);
}
void RigEngine::setTunerMode(bool enabled, bool monitorCleanSignal) noexcept {
    globalIo_.tunerMonitorClean.store(monitorCleanSignal, std::memory_order_release);
    globalIo_.tunerActive.store(enabled, std::memory_order_release);
}
bool RigEngine::isTunerActive() const noexcept {
    return globalIo_.tunerActive.load(std::memory_order_acquire);
}
void RigEngine::setMasterInputGainDb(float db) noexcept {
    globalIo_.masterInputGainDb.store(db, std::memory_order_relaxed);
}
void RigEngine::setMasterOutputGainDb(float db) noexcept {
    globalIo_.masterOutputGainDb.store(db, std::memory_order_relaxed);
}
void RigEngine::setInputTonestack(bool enabled, float lowDb, float midDb, float highDb) noexcept {
    globalIo_.inputEqEnabled.store(enabled, std::memory_order_relaxed);
    globalIo_.inputLowDb.store(lowDb, std::memory_order_relaxed);
    globalIo_.inputMidDb.store(midDb, std::memory_order_relaxed);
    globalIo_.inputHighDb.store(highDb, std::memory_order_relaxed);
}
void RigEngine::setInputGate(bool enabled, float thresholdDb) noexcept {
    globalIo_.inputGateEnabled.store(enabled, std::memory_order_relaxed);
    globalIo_.inputGateThresholdDb.store(thresholdDb, std::memory_order_relaxed);
}
void RigEngine::setSlotOrder(int32_t position, int32_t slotIndex) noexcept {
    if (position >= 0 && position < MAX_SLOTS && slotIndex >= 0 && slotIndex < MAX_SLOTS) {
        routingOrder_[position].store(slotIndex, std::memory_order_release);
        unifiedChainOrder_[position].store(slotIndex, std::memory_order_release);
    }
}
void RigEngine::setSlotModuleType(int32_t slotIndex, SlotModuleType type) noexcept {
    if (slotIndex >= 0 && slotIndex < MAX_SLOTS) {
        slots_[slotIndex].moduleType.store(static_cast<int32_t>(type), std::memory_order_release);
    }
}
void RigEngine::setSlotBypass(int32_t slotIndex, SlotBypassState state) noexcept {
    if (slotIndex >= 0 && slotIndex < MAX_SLOTS) {
        slots_[slotIndex].bypassState.store(static_cast<int32_t>(state), std::memory_order_release);
    }
}
void RigEngine::setSlotKnob(int32_t slotIndex, int32_t knobIndex, float valueDb) noexcept {
    if (slotIndex >= 0 && slotIndex < MAX_SLOTS && knobIndex >= 0 && knobIndex < KNOBS_PER_SLOT) {
        slots_[slotIndex].knobs[knobIndex].store(valueDb, std::memory_order_relaxed);
    }
}
void RigEngine::setSlotEqEnabled(int32_t slotIndex, bool enabled) noexcept {
    if (slotIndex >= 0 && slotIndex < MAX_SLOTS) {
        slots_[slotIndex].eqEnabled.store(enabled, std::memory_order_relaxed);
    }
}
void RigEngine::setSlotGate(int32_t slotIndex, bool enabled, float thresholdDb) noexcept {
    if (slotIndex >= 0 && slotIndex < MAX_SLOTS) {
        slots_[slotIndex].gateEnabled.store(enabled, std::memory_order_relaxed);
        slots_[slotIndex].gateThresholdDb.store(thresholdDb, std::memory_order_relaxed);
    }
}
void RigEngine::setSlotNamModel(int32_t slotIndex, INamModel* newModel) {
    if (slotIndex >= 0 && slotIndex < MAX_SLOTS) {
        slotNamModels_[slotIndex].swapModel(newModel);
        const bool isSlotActive =
            (slots_[slotIndex].bypassState.load(std::memory_order_acquire) ==
             static_cast<int32_t>(SlotBypassState::ACTIVE));
        if (isEngineRunning() && isSlotActive) {
            triggerMicroFade();
        }
    } else {
        delete newModel;
    }
}
void RigEngine::setSlotSlimmableSize(int32_t slotIndex, float size) {
    if (slotIndex >= 0 && slotIndex < MAX_SLOTS) {
        slotNamModels_[slotIndex].setSlimmableSize(size);
    }
}
void RigEngine::setGlobalSlimmableSize(float size) {
    for (int32_t i = 0; i < MAX_SLOTS; ++i) {
        slotNamModels_[i].setSlimmableSize(size);
    }
}
int32_t RigEngine::countActiveNamSlots() const noexcept {
    int32_t count = 0;
    for (int32_t i = 0; i < MAX_SLOTS; ++i) {
        const bool isActive = (slots_[i].bypassState.load(std::memory_order_acquire) ==
                               static_cast<int32_t>(SlotBypassState::ACTIVE));
        const bool isNam = (slots_[i].moduleType.load(std::memory_order_acquire) ==
                            static_cast<int32_t>(SlotModuleType::NAM_AMP));
        if (isActive && isNam && slotNamModels_[i].hasActiveModel()) {
            ++count;
        }
    }
    return count;
}
void RigEngine::reclaimRetiredModels() {
    for (int32_t i = 0; i < MAX_SLOTS; ++i) {
        slotNamModels_[i].reclaimRetired();
    }
}

void RigEngine::setUnifiedChainOrder(const int32_t* nodeIds, int32_t count) noexcept {
    if (!nodeIds || count < 0 || count > MAX_CHAIN_NODES) {
        // Reject the whole update instead of truncating a scene silently.
        // Node ids form a namespace of NODE_ID_COUNT entries, but only
        // MAX_CHAIN_NODES of them may be scheduled in one chain.
        return;
    }
    for (int32_t i = 0; i < count; ++i) {
        if (nodeIds[i] < 0 || nodeIds[i] >= NODE_ID_COUNT) return;
    }
    const int32_t n = count;
    bool changed = (unifiedChainLength_.load(std::memory_order_relaxed) != n);
    for (int32_t i = 0; i < n; ++i) {
        if (unifiedChainOrder_[i].load(std::memory_order_relaxed) != nodeIds[i]) {
            changed = true;
        }
        unifiedChainOrder_[i].store(nodeIds[i], std::memory_order_release);
    }
    unifiedChainLength_.store(n, std::memory_order_release);
    if (changed && isEngineRunning()) {
        triggerMicroFade();
    }
}

void RigEngine::setDspChorusParams(bool enabled, float rateHz, float depth, float tone, float mix) noexcept {
    chorus_.setParams(enabled, rateHz, depth, tone, mix);
}

void RigEngine::setDspDelayParams(bool enabled, float timeMs, float feedback, float tone, float mix) noexcept {
    delay_.setParams(enabled, timeMs, feedback, tone, mix);
}

void RigEngine::setDspReverbParams(bool enabled, float decaySec, float tone, float mix) noexcept {
    reverb_.setParams(enabled, decaySec, tone, mix);
}

void RigEngine::setDspCompressorParams(bool enabled, float thresholdDb, float ratio,
                                       float attackMs, float releaseMs, float makeupDb,
                                       float kneeDb, float mix) noexcept {
    compressor_.setParams(enabled, thresholdDb, ratio, attackMs, releaseMs,
                          makeupDb, kneeDb, mix);
}

void RigEngine::setDspWhammyParams(bool enabled, float semitones, float pedal, float dryMix) noexcept {
    whammy_.setParams(enabled, semitones, pedal, dryMix);
}

void RigEngine::setDspOctaverParams(bool enabled, float sub1, float sub2, float octUp,
                                    float dry, float tone) noexcept {
    octaver_.setParams(enabled, sub1, sub2, octUp, dry, tone);
}

void RigEngine::setSlotDspChorusParams(int32_t slotIndex, bool enabled, float rateHz,
                                       float depth, float tone, float mix) noexcept {
    if (slotIndex < 0 || slotIndex >= MAX_SLOTS) return;
    slots_[slotIndex].dspKind.store(static_cast<int32_t>(SlotDspKind::CHORUS), std::memory_order_release);
    slotDsps_[slotIndex].chorus.setParams(enabled, rateHz, depth, tone, mix);
}

void RigEngine::setSlotDspDelayParams(int32_t slotIndex, bool enabled, float timeMs,
                                      float feedback, float tone, float mix) noexcept {
    if (slotIndex < 0 || slotIndex >= MAX_SLOTS) return;
    slots_[slotIndex].dspKind.store(static_cast<int32_t>(SlotDspKind::DELAY), std::memory_order_release);
    slotDsps_[slotIndex].delay.setParams(enabled, timeMs, feedback, tone, mix);
}

void RigEngine::setSlotDspReverbParams(int32_t slotIndex, bool enabled, float decaySec,
                                       float tone, float mix) noexcept {
    if (slotIndex < 0 || slotIndex >= MAX_SLOTS) return;
    slots_[slotIndex].dspKind.store(static_cast<int32_t>(SlotDspKind::REVERB), std::memory_order_release);
    slotDsps_[slotIndex].reverb.setParams(enabled, decaySec, tone, mix);
}

void RigEngine::setSlotDspCompressorParams(int32_t slotIndex, bool enabled, float thresholdDb,
                                           float ratio, float attackMs, float releaseMs,
                                           float makeupDb, float kneeDb, float mix) noexcept {
    if (slotIndex < 0 || slotIndex >= MAX_SLOTS) return;
    slots_[slotIndex].dspKind.store(static_cast<int32_t>(SlotDspKind::COMPRESSOR), std::memory_order_release);
    slotDsps_[slotIndex].compressor.setParams(enabled, thresholdDb, ratio, attackMs, releaseMs,
                                              makeupDb, kneeDb, mix);
}

void RigEngine::setSlotDspWhammyParams(int32_t slotIndex, bool enabled, float semitones,
                                       float pedal, float dryMix) noexcept {
    if (slotIndex < 0 || slotIndex >= MAX_SLOTS) return;
    slots_[slotIndex].dspKind.store(static_cast<int32_t>(SlotDspKind::WHAMMY), std::memory_order_release);
    slotDsps_[slotIndex].whammy.setParams(enabled, semitones, pedal, dryMix);
}

void RigEngine::setSlotDspOctaverParams(int32_t slotIndex, bool enabled, float sub1,
                                        float sub2, float octUp, float dry, float tone) noexcept {
    if (slotIndex < 0 || slotIndex >= MAX_SLOTS) return;
    slots_[slotIndex].dspKind.store(static_cast<int32_t>(SlotDspKind::OCTAVER), std::memory_order_release);
    slotDsps_[slotIndex].octaver.setParams(enabled, sub1, sub2, octUp, dry, tone);
}

void RigEngine::triggerMicroFade() noexcept {
    microFadeRequested_.store(true, std::memory_order_release);
}

} // namespace tone3000
