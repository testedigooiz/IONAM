#pragma once
#include "nam_slot_interface.h"
#include <cstdint>
#include <memory>
#include <string>
#include <vector>

#if defined(HAVE_NAM_CORE)
#include <NAM/dsp.h>
#include <NAM/slimmable.h>
#endif

namespace tone3000 {

class NamCoreModel final : public INamModel {
public:
    static std::unique_ptr<NamCoreModel> fromJson(
        const char* jsonText,
        double sampleRate,
        int32_t maxBlockSize = 1024);

    static std::unique_ptr<NamCoreModel> fromFile(
        const char* filePath,
        double sampleRate,
        int32_t maxBlockSize = 1024);

    ~NamCoreModel() override = default;

    NamCoreModel(const NamCoreModel&) = delete;
    NamCoreModel& operator=(const NamCoreModel&) = delete;

    // Real-time safe: zero allocations, zero locks, zero I/O.
    void process(const float* in, float* out, int32_t numFrames) noexcept override;
    void reset() noexcept override;

    // Control/UI thread only: 1.0f = Full, 0.5f = Lite/Eco.
    void setSlimmableSize(float size) override;
    bool supportsSlimmable() const noexcept override;

    bool isRealNamCoreBackend() const noexcept;
    bool isA2FastEnabled() const noexcept;
    const std::string& architecture() const noexcept { return architecture_; }
    const std::string& modelVersion() const noexcept { return modelVersion_; }
    double sampleRate() const noexcept { return sampleRate_; }

private:
#if defined(HAVE_NAM_CORE)
    NamCoreModel(std::unique_ptr<nam::DSP> dsp,
                 double sampleRate,
                 int32_t maxBlockSize,
                 std::string architecture,
                 std::string modelVersion);

    std::unique_ptr<nam::DSP> dsp_;
    nam::SlimmableModel* slimmable_{nullptr};
    int32_t inChannels_{1};
    int32_t outChannels_{1};
    std::vector<NAM_SAMPLE> inStorage_;
    std::vector<NAM_SAMPLE> outStorage_;
    std::vector<NAM_SAMPLE*> inChannelPtrs_;
    std::vector<NAM_SAMPLE*> outChannelPtrs_;
#else
    NamCoreModel(double sampleRate,
                 int32_t maxBlockSize,
                 std::string architecture,
                 std::string modelVersion);
#endif

    double sampleRate_{48000.0};
    int32_t maxBlockSize_{1024};
    std::string architecture_;
    std::string modelVersion_;
};

} // namespace tone3000
