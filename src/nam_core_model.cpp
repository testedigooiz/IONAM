#include "nam_core_model.h"
#include <algorithm>
#include <cstdio>
#include <cstring>
#include <fstream>
#include <sstream>
#include <type_traits>

#if defined(HAVE_NAM_CORE)
#include <NAM/get_dsp.h>
#endif

#if defined(__ANDROID__)
#include <android/log.h>
#define TONE3000_NAM_LOGI(...) __android_log_print(ANDROID_LOG_INFO, "Tone3000NAM", __VA_ARGS__)
#define TONE3000_NAM_LOGE(...) __android_log_print(ANDROID_LOG_ERROR, "Tone3000NAM", __VA_ARGS__)
#endif

namespace tone3000 {

namespace {

bool hasBasicJsonObjectShape(const char* text) noexcept {
    if (!text) return false;
    const char* p = text;
    while (*p == ' ' || *p == '\t' || *p == '\r' || *p == '\n') {
        ++p;
    }
    if (*p != '{') return false;
    const size_t len = std::strlen(p);
    if (len < 2) return false;
    size_t end = len;
    while (end > 0 && (p[end - 1] == ' ' || p[end - 1] == '\t' ||
                       p[end - 1] == '\r' || p[end - 1] == '\n')) {
        --end;
    }
    return end >= 2 && p[end - 1] == '}';
}

#if !defined(HAVE_NAM_CORE)
std::string extractJsonStringField(const std::string& jsonStr,
                                   const char* keyName,
                                   const char* fallbackValue) {
    const std::string needle = std::string("\"") + keyName + "\"";
    const size_t keyPos = jsonStr.find(needle);
    if (keyPos == std::string::npos) return fallbackValue;
    const size_t colonPos = jsonStr.find(':', keyPos + needle.size());
    if (colonPos == std::string::npos) return fallbackValue;
    const size_t firstQuote = jsonStr.find('"', colonPos + 1);
    if (firstQuote == std::string::npos) return fallbackValue;
    const size_t secondQuote = jsonStr.find('"', firstQuote + 1);
    if (secondQuote == std::string::npos || secondQuote <= firstQuote + 1) return fallbackValue;
    return jsonStr.substr(firstQuote + 1, secondQuote - firstQuote - 1);
}
#endif

} // namespace

#if defined(HAVE_NAM_CORE)

NamCoreModel::NamCoreModel(std::unique_ptr<nam::DSP> dsp,
                           double sampleRate,
                           int32_t maxBlockSize,
                           std::string architecture,
                           std::string modelVersion)
    : dsp_(std::move(dsp)),
      slimmable_(dynamic_cast<nam::SlimmableModel*>(dsp_.get())),
      inChannels_(dsp_ ? std::max<int32_t>(1, dsp_->NumInputChannels()) : 1),
      outChannels_(dsp_ ? std::max<int32_t>(1, dsp_->NumOutputChannels()) : 1),
      sampleRate_(sampleRate > 0.0 ? sampleRate : 48000.0),
      maxBlockSize_(std::max<int32_t>(64, maxBlockSize)),
      architecture_(std::move(architecture)),
      modelVersion_(std::move(modelVersion)) {
    const size_t blockSz = static_cast<size_t>(maxBlockSize_);
    inStorage_.assign(static_cast<size_t>(inChannels_) * blockSz, static_cast<NAM_SAMPLE>(0));
    outStorage_.assign(static_cast<size_t>(outChannels_) * blockSz, static_cast<NAM_SAMPLE>(0));
    inChannelPtrs_.resize(static_cast<size_t>(inChannels_));
    outChannelPtrs_.resize(static_cast<size_t>(outChannels_));
    for (int32_t ch = 0; ch < inChannels_; ++ch) {
        inChannelPtrs_[static_cast<size_t>(ch)] = inStorage_.data() + static_cast<size_t>(ch) * blockSz;
    }
    for (int32_t ch = 0; ch < outChannels_; ++ch) {
        outChannelPtrs_[static_cast<size_t>(ch)] = outStorage_.data() + static_cast<size_t>(ch) * blockSz;
    }

    if (dsp_) {
        dsp_->ResetAndPrewarm(sampleRate_, maxBlockSize_);
    }
}

std::unique_ptr<NamCoreModel> NamCoreModel::fromJson(
    const char* jsonText,
    double sampleRate,
    int32_t maxBlockSize) {
    if (!hasBasicJsonObjectShape(jsonText)) {
        return nullptr;
    }
    try {
        auto parsed = nlohmann::json::parse(jsonText);
        if (!parsed.is_object() ||
            !parsed.contains("architecture") || !parsed["architecture"].is_string() ||
            !parsed.contains("config") || !parsed["config"].is_object()) {
            return nullptr;
        }
        std::string arch = parsed["architecture"].get<std::string>();
        if (arch == "SlimmableContainer") {
            if (!parsed["config"].contains("submodels") ||
                !parsed["config"]["submodels"].is_array() ||
                parsed["config"]["submodels"].empty()) {
                return nullptr;
            }
        } else if (parsed.contains("weights") &&
                   (!parsed["weights"].is_array() || parsed["weights"].empty())) {
            return nullptr;
        }
        std::string version = "0.0.0";
        if (parsed.contains("version") && parsed["version"].is_string()) {
            version = parsed["version"].get<std::string>();
        }
        nam::dspData conf{};
        nam::DspLoadOptions opts{};
        opts.prewarm = false; // ResetAndPrewarm runs once in NamCoreModel ctor
        std::unique_ptr<nam::DSP> dsp = nam::get_dsp(parsed, conf, opts);
        if (!dsp) {
            return nullptr;
        }
#if defined(__ANDROID__)
        TONE3000_NAM_LOGI(
            "Loaded REAL NeuralAmpModelerCore model: arch=%s version=%s inCh=%d outCh=%d a2Fast=%d",
            arch.c_str(), version.c_str(),
            dsp->NumInputChannels(), dsp->NumOutputChannels(),
            
#if defined(TONE3000_NAM_A2_FAST)
            1
#else
            0
#endif
        );
#endif
        return std::unique_ptr<NamCoreModel>(
            new NamCoreModel(std::move(dsp), sampleRate, maxBlockSize,
                             std::move(arch), std::move(version)));
    } catch (const std::exception& ex) {
#if defined(__ANDROID__)
        TONE3000_NAM_LOGE("Failed to load NAM Core model from JSON: %s", ex.what());
#else
        std::fprintf(stderr, "[NamCoreModel] load error: %s\n", ex.what());
#endif
        return nullptr;
    } catch (...) {
        return nullptr;
    }
}

void NamCoreModel::process(const float* in, float* out, int32_t numFrames) noexcept {
    if (!in || !out || numFrames <= 0) return;
    if (!dsp_) {
        std::memcpy(out, in, static_cast<size_t>(numFrames) * sizeof(float));
        return;
    }

    int32_t offset = 0;
    while (offset < numFrames) {
        const int32_t chunk = std::min(numFrames - offset, maxBlockSize_);
        for (int32_t ch = 0; ch < inChannels_; ++ch) {
            NAM_SAMPLE* dst = inChannelPtrs_[static_cast<size_t>(ch)];
            if constexpr (std::is_same_v<NAM_SAMPLE, float>) {
                std::memcpy(dst, in + offset, static_cast<size_t>(chunk) * sizeof(float));
            } else {
                for (int32_t i = 0; i < chunk; ++i) {
                    dst[i] = static_cast<NAM_SAMPLE>(in[offset + i]);
                }
            }
        }

        dsp_->process(inChannelPtrs_.data(), outChannelPtrs_.data(), chunk);

        const NAM_SAMPLE* src0 = outChannelPtrs_[0];
        if constexpr (std::is_same_v<NAM_SAMPLE, float>) {
            std::memcpy(out + offset, src0, static_cast<size_t>(chunk) * sizeof(float));
        } else {
            for (int32_t i = 0; i < chunk; ++i) {
                out[offset + i] = static_cast<float>(src0[i]);
            }
        }
        offset += chunk;
    }
}

void NamCoreModel::reset() noexcept {
    if (dsp_) {
        dsp_->Reset(sampleRate_, maxBlockSize_);
    }
}

void NamCoreModel::setSlimmableSize(float size) {
    if (!slimmable_) return;
    const float clamped = std::clamp(size, 0.0f, 1.0f);
    // ContainerModel thresholds are exclusive upper bounds (val < max_value).
    // Mapping 0.5f -> 0.49 selects the Lite submodel (max_value=0.5), while 1.0f selects Full.
    const double target = (clamped >= 0.99f) ? 1.0 : std::max(0.0, static_cast<double>(clamped) - 0.01);
    slimmable_->SetSlimmableSize(target);
#if defined(__ANDROID__)
    TONE3000_NAM_LOGI("SetSlimmableSize: requested=%.2f applied=%.2f (arch=%s)",
                      clamped, target, architecture_.c_str());
#endif
}

bool NamCoreModel::supportsSlimmable() const noexcept {
    return slimmable_ != nullptr;
}

bool NamCoreModel::isRealNamCoreBackend() const noexcept {
    return true;
}

bool NamCoreModel::isA2FastEnabled() const noexcept {
#if defined(TONE3000_NAM_A2_FAST)
    return true;
#else
    return false;
#endif
}

#else // Standalone fallback without NeuralAmpModelerCore

NamCoreModel::NamCoreModel(double sampleRate,
                           int32_t maxBlockSize,
                           std::string architecture,
                           std::string modelVersion)
    : sampleRate_(sampleRate > 0.0 ? sampleRate : 48000.0),
      maxBlockSize_(std::max<int32_t>(64, maxBlockSize)),
      architecture_(std::move(architecture)),
      modelVersion_(std::move(modelVersion)) {}

std::unique_ptr<NamCoreModel> NamCoreModel::fromJson(
    const char* jsonText,
    double sampleRate,
    int32_t maxBlockSize) {
    if (!hasBasicJsonObjectShape(jsonText)) {
        return nullptr;
    }
    const std::string raw(jsonText);
    std::string arch = extractJsonStringField(raw, "architecture", "Unknown");
    std::string version = extractJsonStringField(raw, "version", "0.0.0");
    return std::unique_ptr<NamCoreModel>(
        new NamCoreModel(sampleRate, maxBlockSize, std::move(arch), std::move(version)));
}

void NamCoreModel::process(const float* in, float* out, int32_t numFrames) noexcept {
    if (!in || !out || numFrames <= 0) return;
    if (in != out) {
        std::memcpy(out, in, static_cast<size_t>(numFrames) * sizeof(float));
    }
}

void NamCoreModel::reset() noexcept {}

void NamCoreModel::setSlimmableSize(float size) { (void)size; }

bool NamCoreModel::supportsSlimmable() const noexcept { return false; }

bool NamCoreModel::isRealNamCoreBackend() const noexcept {
    return false;
}

bool NamCoreModel::isA2FastEnabled() const noexcept {
    return false;
}

#endif // HAVE_NAM_CORE

std::unique_ptr<NamCoreModel> NamCoreModel::fromFile(
    const char* filePath,
    double sampleRate,
    int32_t maxBlockSize) {
    if (!filePath || filePath[0] == '\0') {
        return nullptr;
    }
    std::ifstream ifs(filePath, std::ios::in | std::ios::binary);
    if (!ifs.is_open()) {
        return nullptr;
    }
    std::ostringstream oss;
    oss << ifs.rdbuf();
    const std::string contents = oss.str();
    return fromJson(contents.c_str(), sampleRate, maxBlockSize);
}

} // namespace tone3000
