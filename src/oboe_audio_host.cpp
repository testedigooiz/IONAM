#include "oboe_audio_host.h"
#include <algorithm>
#include <chrono>
#include <cmath>
#include <cstring>

#if defined(__ANDROID__)
#include <android/log.h>
#include <dlfcn.h>
#include <unistd.h>
#define TONE3000_LOGI(...) __android_log_print(ANDROID_LOG_INFO, "Tone3000Oboe", __VA_ARGS__)
#define TONE3000_LOGW(...) __android_log_print(ANDROID_LOG_WARN, "Tone3000Oboe", __VA_ARGS__)
#define TONE3000_LOGE(...) __android_log_print(ANDROID_LOG_ERROR, "Tone3000Oboe", __VA_ARGS__)
#endif

namespace tone3000 {

OboeAudioHost::OboeAudioHost(RigEngine& engine) noexcept : engine_(engine) {
#if defined(HAVE_OBOE)
    initAdpfSymbols();
#endif
}

OboeAudioHost::~OboeAudioHost() {
    stop();
#if defined(HAVE_OBOE) && defined(__ANDROID__)
    if (androidLibHandle_) {
        dlclose(androidLibHandle_);
        androidLibHandle_ = nullptr;
    }
#endif
}

void OboeAudioHost::updateTelemetryTiming(double elapsedUs, int32_t numFrames,
                                          float latencyMs, uint32_t totalXRuns) noexcept {
    const int32_t sr = sampleRate_.load(std::memory_order_relaxed);
    const double budgetUs = (sr > 0 && numFrames > 0)
                                ? (static_cast<double>(numFrames) / static_cast<double>(sr)) * 1e6
                                : 0.0;
    const float dspLoad = (budgetUs > 0.0)
                              ? static_cast<float>(std::min(100.0, (elapsedUs / budgetUs) * 100.0))
                              : 0.0f;

    auto& telemetry = engine_.mutableTelemetry();
    telemetry.dspLoadPercent.store(dspLoad, std::memory_order_relaxed);
    if (latencyMs >= 0.0f) {
        telemetry.latencyMs.store(latencyMs, std::memory_order_relaxed);
    }
    telemetry.xRunCount.store(totalXRuns, std::memory_order_relaxed);
}

void OboeAudioHost::processSimulatedBlock(const float* input, float* output,
                                          int32_t numFrames, uint32_t xRunDelta) noexcept {
    const auto tStart = std::chrono::steady_clock::now();
    engine_.processBlock(input, output, numFrames);
    const auto tEnd = std::chrono::steady_clock::now();

    const double elapsedUs =
        std::chrono::duration<double, std::micro>(tEnd - tStart).count();
    const int32_t sr = sampleRate_.load(std::memory_order_relaxed);
    const int32_t burst = framesPerBurst_.load(std::memory_order_relaxed);
    const float estLatencyMs = (sr > 0)
                                   ? (static_cast<float>(burst * 2) / static_cast<float>(sr)) * 1000.0f
                                   : 0.0f;
    const uint32_t prevXRuns =
        engine_.telemetry().xRunCount.load(std::memory_order_relaxed);
    updateTelemetryTiming(elapsedUs, numFrames, estLatencyMs, prevXRuns + xRunDelta);
}

#if defined(HAVE_OBOE)

int32_t OboeAudioHost::burstMultiplierForSlots(int32_t activeNamSlots) noexcept {
    if (activeNamSlots >= 3) return 4;
    if (activeNamSlots == 2) return 3;
    return 2;
}

void OboeAudioHost::initAdpfSymbols() {
#if defined(__ANDROID__)
    androidLibHandle_ = dlopen("libandroid.so", RTLD_NOW);
    if (!androidLibHandle_) return;
    fnAdpfGetManager_ = reinterpret_cast<FnGetManager>(
        dlsym(androidLibHandle_, "APerformanceHint_getManager"));
    fnAdpfCreateSession_ = reinterpret_cast<FnCreateSession>(
        dlsym(androidLibHandle_, "APerformanceHint_createSession"));
    fnAdpfReportDuration_ = reinterpret_cast<FnReportDuration>(
        dlsym(androidLibHandle_, "APerformanceHint_reportActualWorkDuration"));
    fnAdpfCloseSession_ = reinterpret_cast<FnCloseSession>(
        dlsym(androidLibHandle_, "APerformanceHint_closeSession"));
    if (fnAdpfGetManager_) {
        adpfManager_ = fnAdpfGetManager_();
    }
#endif
}

void OboeAudioHost::closeAdpfSessionLocked() {
    void* session = adpfSession_.exchange(nullptr, std::memory_order_acq_rel);
    if (session && fnAdpfCloseSession_) {
        fnAdpfCloseSession_(session);
    }
    audioThreadTid_.store(0, std::memory_order_release);
}

void OboeAudioHost::ensureAdpfSession() {
#if defined(__ANDROID__)
    if (!running_.load(std::memory_order_acquire)) return;
    if (adpfSession_.load(std::memory_order_acquire) != nullptr) return;
    if (!adpfManager_ || !fnAdpfCreateSession_) return;

    const int32_t tid = audioThreadTid_.load(std::memory_order_acquire);
    if (tid <= 0) return;

    std::lock_guard<std::mutex> lock(streamMutex_);
    if (adpfSession_.load(std::memory_order_acquire) != nullptr) return;

    const int32_t sr = std::max<int32_t>(8000, sampleRate_.load(std::memory_order_relaxed));
    const int32_t burst = std::max<int32_t>(64, framesPerBurst_.load(std::memory_order_relaxed));
    const int64_t targetDurationNs =
        static_cast<int64_t>((static_cast<double>(burst) / static_cast<double>(sr)) * 1e9);

    void* session = fnAdpfCreateSession_(adpfManager_, &tid, 1u, targetDurationNs);
    if (session) {
        adpfSession_.store(session, std::memory_order_release);
        TONE3000_LOGI("ADPF session active: tid=%d targetNs=%lld",
                      tid, static_cast<long long>(targetDurationNs));
    }
#endif
}

void OboeAudioHost::setPreferredDevices(int32_t inputDeviceId, int32_t outputDeviceId) {
    setAudioRouteTargets(inputDeviceId, inputDeviceId > 0, outputDeviceId, outputDeviceId > 0);
}

void OboeAudioHost::setAudioRouteTargets(int32_t inputDeviceId, bool inputAvailable,
                                         int32_t outputDeviceId, bool outputAvailable) {
    bool shouldRestart = false;
    {
        std::lock_guard<std::mutex> lock(streamMutex_);
        if (preferredInputDeviceId_ != inputDeviceId || inputAvailable_ != inputAvailable ||
            preferredOutputDeviceId_ != outputDeviceId || outputAvailable_ != outputAvailable) {
            preferredInputDeviceId_ = inputDeviceId;
            inputAvailable_ = inputAvailable;
            preferredOutputDeviceId_ = outputDeviceId;
            outputAvailable_ = outputAvailable;
            shouldRestart = running_.load(std::memory_order_acquire);
        }
    }
#if defined(__ANDROID__)
    __android_log_print(ANDROID_LOG_INFO, "CordexAudioRoute",
                        "setAudioRouteTargets: reqInId=%d inAvail=%d reqOutId=%d outAvail=%d shouldRestart=%d",
                        inputDeviceId, inputAvailable ? 1 : 0, outputDeviceId, outputAvailable ? 1 : 0, shouldRestart ? 1 : 0);
#endif
    if (shouldRestart) {
        restart();
    }
}

void OboeAudioHost::updateAdaptiveBuffer(int32_t activeNamSlots) {
    std::lock_guard<std::mutex> lock(streamMutex_);
    if (!outputStream_) return;
    const int32_t burst = std::max<int32_t>(64, framesPerBurst_.load(std::memory_order_relaxed));
    const int32_t mult = burstMultiplierForSlots(activeNamSlots);
    const int32_t targetFrames = burst * mult;
    const auto res = outputStream_->setBufferSizeInFrames(targetFrames);
#if defined(__ANDROID__)
    if (res == oboe::Result::OK) {
        TONE3000_LOGI("Adaptive outBuf updated: activeSlots=%d mult=%dx frames=%d",
                      activeNamSlots, mult, res.value());
    }
#else
    (void)res;
#endif
}

bool OboeAudioHost::openStreamsLocked(int32_t reqSampleRate, int32_t reqFramesPerBurst) {
    closeStreamsLocked();

    const int32_t activeSlots = engine_.countActiveNamSlots();
    const int32_t burstMult = burstMultiplierForSlots(activeSlots);

    auto openWithSharing = [&](oboe::Direction direction,
                               oboe::SharingMode sharing,
                               int32_t targetRate,
                               int32_t targetBurst,
                               bool attachCallbacks,
                               oboe::InputPreset inputPreset,
                               std::shared_ptr<oboe::AudioStream>& outStream) -> oboe::Result {
        oboe::AudioStreamBuilder builder;
        builder.setDirection(direction)
            ->setAudioApi(oboe::AudioApi::AAudio)
            ->setPerformanceMode(oboe::PerformanceMode::LowLatency)
            ->setSharingMode(sharing)
            ->setFormat(oboe::AudioFormat::Float)
            ->setChannelCount(oboe::ChannelCount::Mono)
            ->setSampleRate(targetRate);

        if (direction == oboe::Direction::Input) {
            builder.setInputPreset(inputPreset);
            if (inputAvailable_ && preferredInputDeviceId_ > 0) {
                builder.setDeviceId(preferredInputDeviceId_);
            }
        } else if (outputAvailable_ && preferredOutputDeviceId_ > 0) {
            builder.setDeviceId(preferredOutputDeviceId_);
        }
        if (targetBurst > 0) {
            builder.setBufferCapacityInFrames(targetBurst * 6);
            if (attachCallbacks) {
                builder.setFramesPerDataCallback(targetBurst);
            }
        }
        if (attachCallbacks) {
            builder.setDataCallback(this)->setErrorCallback(this);
        }
        return builder.openStream(outStream);
    };

    // 1. Open Output stream (Exclusive first, fallback to Shared)
    oboe::Result outRes = openWithSharing(
        oboe::Direction::Output, oboe::SharingMode::Exclusive,
        reqSampleRate, reqFramesPerBurst, true, oboe::InputPreset::Unprocessed, outputStream_);
    if (outRes != oboe::Result::OK) {
        outRes = openWithSharing(
            oboe::Direction::Output, oboe::SharingMode::Shared,
            reqSampleRate, reqFramesPerBurst, true, oboe::InputPreset::Unprocessed, outputStream_);
    }
    if (outRes != oboe::Result::OK || !outputStream_) {
#if defined(__ANDROID__)
        TONE3000_LOGE("Failed to open Oboe output stream: %s", oboe::convertToText(outRes));
#endif
        closeStreamsLocked();
        return false;
    }

    const int32_t actualRate = outputStream_->getSampleRate();
    const int32_t actualBurst = std::max<int32_t>(64, outputStream_->getFramesPerBurst());
    outputStream_->setBufferSizeInFrames(actualBurst * burstMult);

    // 2. Open Input stream matching output sample rate:
    // If input is not available or deviceId <= 0, do not open input stream at all.
    if (!inputAvailable_ || preferredInputDeviceId_ <= 0) {
        inputStream_.reset();
        actualInputDeviceId_.store(-1, std::memory_order_relaxed);
    } else {
        oboe::Result inRes = openWithSharing(
            oboe::Direction::Input, oboe::SharingMode::Exclusive,
            actualRate, actualBurst, false, oboe::InputPreset::Unprocessed, inputStream_);
        if (inRes != oboe::Result::OK) {
            inRes = openWithSharing(
                oboe::Direction::Input, oboe::SharingMode::Shared,
                actualRate, actualBurst, false, oboe::InputPreset::Unprocessed, inputStream_);
        }
        if (inRes != oboe::Result::OK) {
            inRes = openWithSharing(
                oboe::Direction::Input, oboe::SharingMode::Exclusive,
                actualRate, actualBurst, false, oboe::InputPreset::VoiceRecognition, inputStream_);
        }
        if (inRes != oboe::Result::OK) {
            inRes = openWithSharing(
                oboe::Direction::Input, oboe::SharingMode::Shared,
                actualRate, actualBurst, false, oboe::InputPreset::VoiceRecognition, inputStream_);
        }
        if (inRes != oboe::Result::OK || !inputStream_) {
#if defined(__ANDROID__)
            TONE3000_LOGW("Failed to open Oboe input stream (%s); running output-only.",
                          oboe::convertToText(inRes));
#endif
            inputStream_.reset();
            actualInputDeviceId_.store(-1, std::memory_order_relaxed);
        } else {
            actualInputDeviceId_.store(inputStream_->getDeviceId(), std::memory_order_relaxed);
        }
    }

    const int32_t actOutId = (outputAvailable_ && preferredOutputDeviceId_ > 0 && outputStream_)
                                 ? outputStream_->getDeviceId()
                                 : -1;
    actualOutputDeviceId_.store(actOutId, std::memory_order_relaxed);
    const int32_t actInId = actualInputDeviceId_.load(std::memory_order_relaxed);

    sampleRate_.store(actualRate, std::memory_order_relaxed);
    framesPerBurst_.store(actualBurst, std::memory_order_relaxed);
    maxBlockFrames_ = std::max<int32_t>(1024, actualBurst * 4);
    inputScratch_.assign(static_cast<size_t>(maxBlockFrames_), 0.0f);

#if defined(__ANDROID__)
    TONE3000_LOGI(
        "ACTIVE_STREAM | inReq=%d/%s inActual=%d | outReq=%d/%s outActual=%d | xRuns=%u",
        preferredInputDeviceId_, inputAvailable_ ? "true" : "false", actInId,
        preferredOutputDeviceId_, outputAvailable_ ? "true" : "false", actOutId,
        engine_.telemetry().xRunCount.load(std::memory_order_relaxed));
    __android_log_print(
        ANDROID_LOG_INFO, "CordexAudioRoute",
        "ACTIVE_STREAM | inReq=%d/%s inActual=%d | outReq=%d/%s outActual=%d | xRuns=%u",
        preferredInputDeviceId_, inputAvailable_ ? "true" : "false", actInId,
        preferredOutputDeviceId_, outputAvailable_ ? "true" : "false", actOutId,
        engine_.telemetry().xRunCount.load(std::memory_order_relaxed));
    __android_log_print(
        ANDROID_LOG_INFO, "CordexMatrixAudit",
        "STREAM_DEVICE_AUDIT: actualInId=%d actualOutId=%d fullDuplex=%d",
        actInId, actOutId, inputStream_ ? 1 : 0);
#endif

    engine_.prepare(static_cast<float>(actualRate), maxBlockFrames_);
    return true;
}

void OboeAudioHost::closeStreamsLocked() {
    closeAdpfSessionLocked();
    actualInputDeviceId_.store(-1, std::memory_order_relaxed);
    actualOutputDeviceId_.store(-1, std::memory_order_relaxed);
    if (outputStream_) {
        outputStream_->stop();
        outputStream_->close();
        outputStream_.reset();
    }
    if (inputStream_) {
        inputStream_->stop();
        inputStream_->close();
        inputStream_.reset();
    }
}

bool OboeAudioHost::start(int32_t preferredSampleRate, int32_t preferredFramesPerBurst) {
    std::lock_guard<std::mutex> lock(streamMutex_);
    preferredSampleRate_ = (preferredSampleRate > 0) ? preferredSampleRate : 48000;
    preferredFramesPerBurst_ = (preferredFramesPerBurst > 0) ? preferredFramesPerBurst : 192;

    if (!openStreamsLocked(preferredSampleRate_, preferredFramesPerBurst_)) {
        running_.store(false, std::memory_order_release);
        engine_.setEngineRunning(false);
        return false;
    }

    if (inputStream_) {
        const oboe::Result inStart = inputStream_->requestStart();
        if (inStart != oboe::Result::OK) {
#if defined(__ANDROID__)
            TONE3000_LOGW("Input stream start failed: %s", oboe::convertToText(inStart));
#endif
            inputStream_->close();
            inputStream_.reset();
        }
    }

    engine_.setEngineRunning(true);
    const oboe::Result outStart = outputStream_->requestStart();
    if (outStart != oboe::Result::OK) {
#if defined(__ANDROID__)
        TONE3000_LOGE("Output stream start failed: %s", oboe::convertToText(outStart));
#endif
        engine_.setEngineRunning(false);
        closeStreamsLocked();
        running_.store(false, std::memory_order_release);
        return false;
    }

    running_.store(true, std::memory_order_release);
    return true;
}

void OboeAudioHost::stop() {
    std::lock_guard<std::mutex> lock(streamMutex_);
#if defined(__ANDROID__)
    if (running_.load(std::memory_order_acquire)) {
        const auto& t = engine_.telemetry();
        TONE3000_LOGI(
            "Oboe session stats: latencyMs=%.2f dspLoad=%.1f%% xRuns=%u guitarIn=%.1fdBFS masterOut=%.1fdBFS",
            t.latencyMs.load(std::memory_order_relaxed),
            t.dspLoadPercent.load(std::memory_order_relaxed),
            t.xRunCount.load(std::memory_order_relaxed),
            t.guitarInDbfs.load(std::memory_order_relaxed),
            t.masterOutDbfs.load(std::memory_order_relaxed));
    }
#endif
    running_.store(false, std::memory_order_release);
    engine_.setEngineRunning(false);
    closeStreamsLocked();
}

bool OboeAudioHost::restart() {
    stop();
    const bool ok = start(preferredSampleRate_, preferredFramesPerBurst_);
    if (ok) {
        engine_.triggerMicroFade();
    }
    return ok;
}

oboe::DataCallbackResult OboeAudioHost::onAudioReady(
    oboe::AudioStream* audioStream,
    void* audioData,
    int32_t numFrames) {
    if (!audioData || numFrames <= 0) {
        return oboe::DataCallbackResult::Continue;
    }

#if defined(__ANDROID__)
    if (audioThreadTid_.load(std::memory_order_relaxed) == 0) {
        audioThreadTid_.store(static_cast<int32_t>(gettid()), std::memory_order_release);
    }
#endif

    const auto tStart = std::chrono::steady_clock::now();
    const int32_t frames = std::min(numFrames, maxBlockFrames_);
    auto* outBuf = static_cast<float*>(audioData);

    int32_t framesRead = 0;
    if (testRiffEnabled_.load(std::memory_order_acquire)) {
        static constexpr double kPi = 3.14159265358979323846;
        static constexpr double kNotes[] = {82.41, 82.41, 98.0, 110.0, 82.41, 146.83, 123.47, 110.0};
        const double sampleRate = static_cast<double>(audioStream->getSampleRate());
        const uint64_t noteFrames = static_cast<uint64_t>(sampleRate * 0.38);
        for (int32_t i = 0; i < frames; ++i, ++riffSampleIndex_) {
            const uint64_t noteStep = noteFrames > 0 ? riffSampleIndex_ / noteFrames : 0;
            const uint64_t noteOffset = noteFrames > 0 ? riffSampleIndex_ % noteFrames : 0;
            const double time = static_cast<double>(noteOffset) / sampleRate;
            const double frequency = kNotes[noteStep % (sizeof(kNotes) / sizeof(kNotes[0]))];
            const double attack = std::min(1.0, time / 0.008);
            const double envelope = 0.85 * attack * std::exp(-20.2 * time);
            const double fundamentalPhase = 2.0 * kPi * frequency * time;
            const double fifthPhase = 2.0 * kPi * frequency * 1.498 * time;
            inputScratch_[i] = static_cast<float>(
                0.28 * envelope *
                (std::sin(fundamentalPhase) + 0.35 * std::sin(2.0 * fundamentalPhase) +
                 0.65 * std::sin(fifthPhase))
            );
        }
        framesRead = frames;
    } else {
        // Non-blocking read from input stream (zero timeout, zero alloc).
        if (inputAvailable_ && inputStream_) {
            const auto readRes = inputStream_->read(inputScratch_.data(), frames, 0);
            if (readRes == oboe::Result::OK && readRes.value() > 0) {
                framesRead = std::min(readRes.value(), frames);
            }
        }
    }
    if (framesRead < frames) {
        std::memset(inputScratch_.data() + framesRead, 0,
                    static_cast<size_t>(frames - framesRead) * sizeof(float));
    }

    engine_.processBlock(inputScratch_.data(), outBuf, frames);

    // If output is marked unavailable, completely mute and zero the output buffer before hardware
    if (!outputAvailable_ || preferredOutputDeviceId_ <= 0) {
        std::memset(outBuf, 0, static_cast<size_t>(numFrames) * sizeof(float));
    } else if (frames < numFrames) {
        std::memset(outBuf + frames, 0,
                    static_cast<size_t>(numFrames - frames) * sizeof(float));
    }

    const auto tEnd = std::chrono::steady_clock::now();
    const auto elapsedNs =
        std::chrono::duration_cast<std::chrono::nanoseconds>(tEnd - tStart).count();
    const double elapsedUs = static_cast<double>(elapsedNs) * 0.001;

    // Report actual callback duration to Android ADPF (real-time safe)
    void* session = adpfSession_.load(std::memory_order_acquire);
    if (session && fnAdpfReportDuration_ && elapsedNs > 0) {
        fnAdpfReportDuration_(session, static_cast<int64_t>(elapsedNs));
    }

    float latencyMs = -1.0f;
    uint32_t xRuns = engine_.telemetry().xRunCount.load(std::memory_order_relaxed);
    if (audioStream) {
        const auto latRes = audioStream->calculateLatencyMillis();
        if (latRes == oboe::Result::OK) {
            latencyMs = static_cast<float>(latRes.value());
        }
        const auto xRunRes = audioStream->getXRunCount();
        if (xRunRes == oboe::Result::OK && xRunRes.value() >= 0) {
            const uint32_t rawXRuns = static_cast<uint32_t>(xRunRes.value());
            const uint32_t baseline = xRunBaseline_.load(std::memory_order_relaxed);
            xRuns = (rawXRuns >= baseline) ? (rawXRuns - baseline) : 0u;
        }
    }

    updateTelemetryTiming(elapsedUs, frames, latencyMs, xRuns);
    return oboe::DataCallbackResult::Continue;
}

void OboeAudioHost::onErrorAfterClose(
    oboe::AudioStream* audioStream,
    oboe::Result error) {
    (void)audioStream;
#if defined(__ANDROID__)
    TONE3000_LOGW("Oboe stream closed with error: %s — recreating stream",
                  oboe::convertToText(error));
#endif
    if (error == oboe::Result::ErrorDisconnected && running_.load(std::memory_order_acquire)) {
        restart();
    }
}

void OboeAudioHost::resetXRuns() noexcept {
    std::lock_guard<std::mutex> lock(streamMutex_);
    if (outputStream_) {
        const auto xRunRes = outputStream_->getXRunCount();
        if (xRunRes == oboe::Result::OK && xRunRes.value() >= 0) {
            xRunBaseline_.store(static_cast<uint32_t>(xRunRes.value()), std::memory_order_relaxed);
        }
    }
    engine_.mutableTelemetry().xRunCount.store(0u, std::memory_order_relaxed);
}

#else // Standalone build without Oboe SDK

void OboeAudioHost::setPreferredDevices(int32_t inputDeviceId, int32_t outputDeviceId) {
    setAudioRouteTargets(inputDeviceId, inputDeviceId > 0, outputDeviceId, outputDeviceId > 0);
}

void OboeAudioHost::setAudioRouteTargets(int32_t inputDeviceId, bool inputAvailable,
                                         int32_t outputDeviceId, bool outputAvailable) {
    bool shouldRestart = false;
    {
        std::lock_guard<std::mutex> lock(streamMutex_);
        if (preferredInputDeviceId_ != inputDeviceId || inputAvailable_ != inputAvailable ||
            preferredOutputDeviceId_ != outputDeviceId || outputAvailable_ != outputAvailable) {
            preferredInputDeviceId_ = inputDeviceId;
            inputAvailable_ = inputAvailable;
            preferredOutputDeviceId_ = outputDeviceId;
            outputAvailable_ = outputAvailable;
            shouldRestart = running_.load(std::memory_order_acquire);
        }
    }
#if defined(__ANDROID__)
    __android_log_print(ANDROID_LOG_INFO, "CordexAudioRoute",
                        "setAudioRouteTargets: reqInId=%d inAvail=%d reqOutId=%d outAvail=%d shouldRestart=%d",
                        inputDeviceId, inputAvailable ? 1 : 0, outputDeviceId, outputAvailable ? 1 : 0, shouldRestart ? 1 : 0);
#endif
    if (shouldRestart) {
        restart();
    }
}

void OboeAudioHost::updateAdaptiveBuffer(int32_t activeNamSlots) {
    (void)activeNamSlots;
}

void OboeAudioHost::ensureAdpfSession() {}

bool OboeAudioHost::start(int32_t preferredSampleRate, int32_t preferredFramesPerBurst) {
    std::lock_guard<std::mutex> lock(streamMutex_);
    preferredSampleRate_ = (preferredSampleRate > 0) ? preferredSampleRate : 48000;
    preferredFramesPerBurst_ = (preferredFramesPerBurst > 0) ? preferredFramesPerBurst : 192;

    sampleRate_.store(preferredSampleRate_, std::memory_order_relaxed);
    framesPerBurst_.store(preferredFramesPerBurst_, std::memory_order_relaxed);
    maxBlockFrames_ = std::max<int32_t>(1024, preferredFramesPerBurst_ * 4);
    inputScratch_.assign(static_cast<size_t>(maxBlockFrames_), 0.0f);

    engine_.prepare(static_cast<float>(preferredSampleRate_), maxBlockFrames_);
    engine_.setEngineRunning(true);

    const float estLatencyMs =
        (static_cast<float>(preferredFramesPerBurst_ * 2) / static_cast<float>(preferredSampleRate_)) * 1000.0f;
    engine_.mutableTelemetry().latencyMs.store(estLatencyMs, std::memory_order_relaxed);
    engine_.mutableTelemetry().xRunCount.store(0u, std::memory_order_relaxed);

    running_.store(true, std::memory_order_release);
    return true;
}

void OboeAudioHost::stop() {
    std::lock_guard<std::mutex> lock(streamMutex_);
    running_.store(false, std::memory_order_release);
    engine_.setEngineRunning(false);
}

bool OboeAudioHost::restart() {
    stop();
    const bool ok = start(preferredSampleRate_, preferredFramesPerBurst_);
    if (ok) {
        engine_.triggerMicroFade();
    }
    return ok;
}

void OboeAudioHost::resetXRuns() noexcept {
    std::lock_guard<std::mutex> lock(streamMutex_);
    engine_.mutableTelemetry().xRunCount.store(0u, std::memory_order_relaxed);
}

#endif // HAVE_OBOE

} // namespace tone3000
