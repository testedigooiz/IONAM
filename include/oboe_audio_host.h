#pragma once
#include "rig_engine.h"
#include <atomic>
#include <cstdint>
#include <mutex>
#include <vector>

#if defined(HAVE_OBOE)
#include <oboe/Oboe.h>
#endif

namespace tone3000 {

class OboeAudioHost
#if defined(HAVE_OBOE)
    : public oboe::AudioStreamDataCallback,
      public oboe::AudioStreamErrorCallback
#endif
{
public:
    explicit OboeAudioHost(RigEngine& engine) noexcept;
    ~OboeAudioHost()
#if defined(HAVE_OBOE)
        override
#endif
        ;

    OboeAudioHost(const OboeAudioHost&) = delete;
    OboeAudioHost& operator=(const OboeAudioHost&) = delete;

    bool start(int32_t preferredSampleRate = 48000, int32_t preferredFramesPerBurst = 192);
    void stop();
    bool restart();
    void setPreferredDevices(int32_t inputDeviceId, int32_t outputDeviceId);
    void setAudioRouteTargets(int32_t inputDeviceId, bool inputAvailable,
                              int32_t outputDeviceId, bool outputAvailable);
    void setTestRiffEnabled(bool enabled) noexcept {
        testRiffEnabled_.store(enabled, std::memory_order_release);
    }
    int32_t actualInputDeviceId() const noexcept { return actualInputDeviceId_.load(std::memory_order_relaxed); }
    int32_t actualOutputDeviceId() const noexcept { return actualOutputDeviceId_.load(std::memory_order_relaxed); }
    void resetXRuns() noexcept;

    // Control/UI thread: adjusts output buffer size adaptively (2x/3x/4x burst) and manages ADPF session.
    void updateAdaptiveBuffer(int32_t activeNamSlots);
    void ensureAdpfSession();

    bool isRunning() const noexcept { return running_.load(std::memory_order_acquire); }
    int32_t sampleRate() const noexcept { return sampleRate_.load(std::memory_order_relaxed); }
    int32_t framesPerBurst() const noexcept { return framesPerBurst_.load(std::memory_order_relaxed); }

    // Standalone / deterministic test entry point using the same RT timing & telemetry update.
    void processSimulatedBlock(const float* input, float* output,
                               int32_t numFrames, uint32_t xRunDelta = 0) noexcept;

#if defined(HAVE_OBOE)
    oboe::DataCallbackResult onAudioReady(
        oboe::AudioStream* audioStream,
        void* audioData,
        int32_t numFrames) override;

    void onErrorAfterClose(
        oboe::AudioStream* audioStream,
        oboe::Result error) override;
#endif

private:
    void updateTelemetryTiming(double elapsedUs, int32_t numFrames,
                               float latencyMs, uint32_t totalXRuns) noexcept;

    RigEngine& engine_;
    std::mutex streamMutex_;
    std::atomic<bool> running_{false};
    std::atomic<bool> testRiffEnabled_{false};
    std::atomic<int32_t> sampleRate_{48000};
    std::atomic<int32_t> framesPerBurst_{192};
    int32_t preferredSampleRate_{48000};
    int32_t preferredFramesPerBurst_{192};
    int32_t preferredInputDeviceId_{0};
    bool inputAvailable_{true};
    int32_t preferredOutputDeviceId_{0};
    bool outputAvailable_{true};
    std::atomic<int32_t> actualInputDeviceId_{-1};
    std::atomic<int32_t> actualOutputDeviceId_{-1};
    std::atomic<uint32_t> xRunBaseline_{0};
    int32_t maxBlockFrames_{1024};
    uint64_t riffSampleIndex_{0};

    std::vector<float> inputScratch_;

#if defined(HAVE_OBOE)
    bool openStreamsLocked(int32_t reqSampleRate, int32_t reqFramesPerBurst);
    void closeStreamsLocked();
    void initAdpfSymbols();
    void closeAdpfSessionLocked();
    static int32_t burstMultiplierForSlots(int32_t activeNamSlots) noexcept;

    std::shared_ptr<oboe::AudioStream> outputStream_;
    std::shared_ptr<oboe::AudioStream> inputStream_;

    // ADPF (APerformanceHintManager, Android API 31+) loaded dynamically for API 29+ compat
    void* androidLibHandle_{nullptr};
    void* adpfManager_{nullptr};
    std::atomic<void*> adpfSession_{nullptr};
    std::atomic<int32_t> audioThreadTid_{0};
    using FnGetManager = void* (*)();
    using FnCreateSession = void* (*)(void*, const int32_t*, size_t, int64_t);
    using FnReportDuration = int (*)(void*, int64_t);
    using FnCloseSession = void (*)(void*);
    FnGetManager fnAdpfGetManager_{nullptr};
    FnCreateSession fnAdpfCreateSession_{nullptr};
    FnReportDuration fnAdpfReportDuration_{nullptr};
    FnCloseSession fnAdpfCloseSession_{nullptr};
#endif
};

} // namespace tone3000
