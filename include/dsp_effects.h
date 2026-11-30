#pragma once
#include <algorithm>
#include <atomic>
#include <cmath>
#include <cstdint>
#include <vector>

namespace tone3000 {

constexpr float kPi = 3.14159265358979323846f;
constexpr float kTwoPi = 2.0f * kPi;
constexpr float kAntiDenormal = 1e-25f;

inline float sanitizeDenormal(float x) noexcept {
    if (!std::isfinite(x)) return 0.0f;
    return (std::fabs(x) < 1e-20f) ? 0.0f : x;
}

inline float sanitizeInput(float x) noexcept {
    if (!std::isfinite(x)) return 0.0f;
    if (x > 8.0f) return 8.0f;
    if (x < -8.0f) return -8.0f;
    return x;
}

inline float onePoleLowpassAlpha(float cutoffHz, float sampleRate) noexcept {
    const float fc = std::clamp(cutoffHz, 80.0f, sampleRate * 0.45f);
    const float w = kTwoPi * fc / sampleRate;
    return std::clamp(w / (1.0f + w), 0.001f, 0.999f);
}

/**
 * Real-time safe Chorus effect (Boss CE-2 style) with smooth sine LFO,
 * linear-interpolated delay line, wet Tone lowpass filter, per-sample
 * parameter smoothing, and denormal/NaN protection.
 */
class ChorusEffect {
public:
    void prepare(float sampleRate) {
        sampleRate_ = (sampleRate > 8000.0f) ? sampleRate : 48000.0f;
        maxDelaySamples_ = static_cast<int32_t>(sampleRate_ * 0.045f); // 45ms pre-allocated
        if (maxDelaySamples_ < 256) maxDelaySamples_ = 256;
        buffer_.assign(static_cast<size_t>(maxDelaySamples_), 0.0f);
        writeIndex_ = 0;
        lfoPhase_ = 0.0f;
        toneFilterState_ = 0.0f;

        // Initialize smoothed values to current atomics (zero jump on prepare)
        rateSmoothed_ = rateHz_.load(std::memory_order_relaxed);
        depthSmoothed_ = depth_.load(std::memory_order_relaxed);
        toneSmoothed_ = tone_.load(std::memory_order_relaxed);
        wetMixSmoothed_ = enabled_.load(std::memory_order_relaxed)
                              ? mix_.load(std::memory_order_relaxed)
                              : 0.0f;
    }

    void reset() noexcept {
        std::fill(buffer_.begin(), buffer_.end(), 0.0f);
        writeIndex_ = 0;
        lfoPhase_ = 0.0f;
        toneFilterState_ = 0.0f;
        wetMixSmoothed_ = 0.0f;
    }

    void setParams(bool enabled, float rateHz, float depth, float tone, float mix) noexcept {
        enabled_.store(enabled, std::memory_order_relaxed);
        rateHz_.store(std::clamp(rateHz, 0.2f, 5.0f), std::memory_order_relaxed);
        depth_.store(std::clamp(depth, 0.0f, 1.0f), std::memory_order_relaxed);
        tone_.store(std::clamp(tone, 0.0f, 1.0f), std::memory_order_relaxed);
        mix_.store(std::clamp(mix, 0.0f, 1.0f), std::memory_order_relaxed);
    }

    bool isEnabled() const noexcept {
        return enabled_.load(std::memory_order_relaxed);
    }

    void processBlock(float* buffer, int32_t numFrames) noexcept {
        if (!buffer || numFrames <= 0 || buffer_.empty()) return;

        const bool enabled = enabled_.load(std::memory_order_relaxed);
        const float targetMix = enabled ? mix_.load(std::memory_order_relaxed) : 0.0f;
        const float targetRate = rateHz_.load(std::memory_order_relaxed);
        const float targetDepth = depth_.load(std::memory_order_relaxed);
        const float targetTone = tone_.load(std::memory_order_relaxed);

        // True zero-CPU bypass once micro-fade settles to zero
        if (!enabled && wetMixSmoothed_ <= 1e-5f) {
            wetMixSmoothed_ = 0.0f;
            return;
        }

        const int32_t bufSize = static_cast<int32_t>(buffer_.size());
        const float invSr = 1.0f / sampleRate_;
        const float baseDelay = sampleRate_ * 0.012f; // 12ms center delay
        const float maxModDepth = sampleRate_ * 0.0065f; // +/- 6.5ms modulation
        const float paramAlpha = 1.0f - std::exp(-1.0f / (0.007f * sampleRate_)); // ~7ms smoothing

        for (int32_t i = 0; i < numFrames; ++i) {
            wetMixSmoothed_ += paramAlpha * (targetMix - wetMixSmoothed_);
            rateSmoothed_ += paramAlpha * (targetRate - rateSmoothed_);
            depthSmoothed_ += paramAlpha * (targetDepth - depthSmoothed_);
            toneSmoothed_ += paramAlpha * (targetTone - toneSmoothed_);

            const float in = sanitizeInput(buffer[i]);
            buffer_[static_cast<size_t>(writeIndex_)] = sanitizeDenormal(in);

            const float lfoInc = kTwoPi * rateSmoothed_ * invSr;
            const float mod = (maxModDepth * depthSmoothed_) * std::sin(lfoPhase_);
            lfoPhase_ += lfoInc;
            if (lfoPhase_ >= kTwoPi) lfoPhase_ -= kTwoPi;

            float readPos = static_cast<float>(writeIndex_) - (baseDelay + mod);
            while (readPos < 0.0f) readPos += static_cast<float>(bufSize);
            while (readPos >= static_cast<float>(bufSize)) readPos -= static_cast<float>(bufSize);

            const int32_t r0 = static_cast<int32_t>(readPos);
            const int32_t r1 = (r0 + 1) % bufSize;
            const float frac = readPos - static_cast<float>(r0);
            const float rawWet = buffer_[static_cast<size_t>(r0)] +
                                 frac * (buffer_[static_cast<size_t>(r1)] - buffer_[static_cast<size_t>(r0)]);

            // Wet tone shaping: 1200 Hz (dark warm analog) to 14000 Hz (bright shimmer)
            const float cutoffHz = 1200.0f + toneSmoothed_ * toneSmoothed_ * 12800.0f;
            const float toneAlpha = onePoleLowpassAlpha(cutoffHz, sampleRate_);
            toneFilterState_ = sanitizeDenormal(
                toneFilterState_ + toneAlpha * (rawWet - toneFilterState_) + kAntiDenormal);

            writeIndex_ = (writeIndex_ + 1) % bufSize;

            const float out = (1.0f - wetMixSmoothed_) * in + wetMixSmoothed_ * toneFilterState_;
            buffer[i] = sanitizeDenormal(out);
        }
    }

private:
    float sampleRate_{48000.0f};
    int32_t maxDelaySamples_{2160};
    std::vector<float> buffer_;
    int32_t writeIndex_{0};
    float lfoPhase_{0.0f};
    float toneFilterState_{0.0f};

    float rateSmoothed_{0.8f};
    float depthSmoothed_{0.35f};
    float toneSmoothed_{0.60f};
    float wetMixSmoothed_{0.0f};

    std::atomic<bool> enabled_{false};
    std::atomic<float> rateHz_{0.8f};
    std::atomic<float> depth_{0.35f};
    std::atomic<float> tone_{0.60f};
    std::atomic<float> mix_{0.30f};
};

/**
 * Real-time safe Delay effect (Boss DM-2 / analog tape style) with pre-allocated
 * circular buffer, smooth interpolated delay time, Tone-controlled feedback damping,
 * feedback soft-limiting (max 90%), and denormal/NaN protection.
 */
class DelayEffect {
public:
    void prepare(float sampleRate) {
        sampleRate_ = (sampleRate > 8000.0f) ? sampleRate : 48000.0f;
        // Pre-allocate up to 1.5 seconds delay buffer (covers 1200ms + safety margin)
        maxBufferSamples_ = static_cast<int32_t>(sampleRate_ * 1.5f);
        if (maxBufferSamples_ < 2048) maxBufferSamples_ = 2048;
        buffer_.assign(static_cast<size_t>(maxBufferSamples_), 0.0f);
        writeIndex_ = 0;
        filterState_ = 0.0f;

        delaySamplesSmoothed_ = std::clamp(
            timeMs_.load(std::memory_order_relaxed) * 0.001f * sampleRate_,
            1.0f,
            static_cast<float>(maxBufferSamples_ - 2));
        feedbackSmoothed_ = feedback_.load(std::memory_order_relaxed);
        toneSmoothed_ = tone_.load(std::memory_order_relaxed);
        wetMixSmoothed_ = enabled_.load(std::memory_order_relaxed)
                              ? mix_.load(std::memory_order_relaxed)
                              : 0.0f;
    }

    void reset() noexcept {
        std::fill(buffer_.begin(), buffer_.end(), 0.0f);
        writeIndex_ = 0;
        filterState_ = 0.0f;
        wetMixSmoothed_ = 0.0f;
    }

    void setParams(bool enabled, float timeMs, float feedback, float tone, float mix) noexcept {
        enabled_.store(enabled, std::memory_order_relaxed);
        timeMs_.store(std::clamp(timeMs, 20.0f, 1200.0f), std::memory_order_relaxed);
        feedback_.store(std::clamp(feedback, 0.0f, 0.90f), std::memory_order_relaxed);
        tone_.store(std::clamp(tone, 0.0f, 1.0f), std::memory_order_relaxed);
        mix_.store(std::clamp(mix, 0.0f, 1.0f), std::memory_order_relaxed);
    }

    bool isEnabled() const noexcept {
        return enabled_.load(std::memory_order_relaxed);
    }

    void processBlock(float* buffer, int32_t numFrames) noexcept {
        if (!buffer || numFrames <= 0 || buffer_.empty()) return;

        const bool enabled = enabled_.load(std::memory_order_relaxed);
        const float targetMix = enabled ? mix_.load(std::memory_order_relaxed) : 0.0f;
        const float targetTimeMs = timeMs_.load(std::memory_order_relaxed);
        const float targetFeedback = std::clamp(feedback_.load(std::memory_order_relaxed), 0.0f, 0.90f);
        const float targetTone = tone_.load(std::memory_order_relaxed);

        // True zero-CPU bypass once micro-fade settles to zero
        if (!enabled && wetMixSmoothed_ <= 1e-5f) {
            wetMixSmoothed_ = 0.0f;
            return;
        }

        const int32_t bufSize = static_cast<int32_t>(buffer_.size());
        const float targetDelaySamples = std::clamp(
            targetTimeMs * 0.001f * sampleRate_,
            1.0f,
            static_cast<float>(bufSize - 2));

        const float paramAlpha = 1.0f - std::exp(-1.0f / (0.007f * sampleRate_));  // ~7ms mix/fb/tone
        const float timeAlpha = 1.0f - std::exp(-1.0f / (0.035f * sampleRate_));   // ~35ms smooth tape glide

        for (int32_t i = 0; i < numFrames; ++i) {
            wetMixSmoothed_ += paramAlpha * (targetMix - wetMixSmoothed_);
            feedbackSmoothed_ += paramAlpha * (targetFeedback - feedbackSmoothed_);
            toneSmoothed_ += paramAlpha * (targetTone - toneSmoothed_);
            delaySamplesSmoothed_ += timeAlpha * (targetDelaySamples - delaySamplesSmoothed_);

            const float in = sanitizeInput(buffer[i]);

            // Linear-interpolated read from circular buffer for click-free live time sweeps
            float readPos = static_cast<float>(writeIndex_) - delaySamplesSmoothed_;
            while (readPos < 0.0f) readPos += static_cast<float>(bufSize);
            while (readPos >= static_cast<float>(bufSize)) readPos -= static_cast<float>(bufSize);

            const int32_t r0 = static_cast<int32_t>(readPos);
            const int32_t r1 = (r0 + 1) % bufSize;
            const float frac = readPos - static_cast<float>(r0);
            const float delayedSample = sanitizeDenormal(
                buffer_[static_cast<size_t>(r0)] +
                frac * (buffer_[static_cast<size_t>(r1)] - buffer_[static_cast<size_t>(r0)]));

            // Tone-controlled lowpass damping in feedback loop (700 Hz warm BBD -> 12 kHz crisp)
            const float cutoffHz = 700.0f + toneSmoothed_ * toneSmoothed_ * 11300.0f;
            const float dampAlpha = onePoleLowpassAlpha(cutoffHz, sampleRate_);
            filterState_ = sanitizeDenormal(
                filterState_ + dampAlpha * (delayedSample - filterState_) + kAntiDenormal);

            // Soft-limited feedback write prevents runaway oscillation even at 90% feedback
            const float fbWrite = std::tanh((in + filterState_ * feedbackSmoothed_) * 0.85f) / 0.85f;
            buffer_[static_cast<size_t>(writeIndex_)] = sanitizeDenormal(fbWrite);

            writeIndex_ = (writeIndex_ + 1) % bufSize;

            const float out = (1.0f - wetMixSmoothed_) * in + wetMixSmoothed_ * delayedSample;
            buffer[i] = sanitizeDenormal(out);
        }
    }

private:
    float sampleRate_{48000.0f};
    int32_t maxBufferSamples_{72000};
    std::vector<float> buffer_;
    int32_t writeIndex_{0};
    float filterState_{0.0f};

    float delaySamplesSmoothed_{17280.0f};
    float feedbackSmoothed_{0.35f};
    float toneSmoothed_{0.50f};
    float wetMixSmoothed_{0.0f};

    std::atomic<bool> enabled_{false};
    std::atomic<float> timeMs_{360.0f};
    std::atomic<float> feedback_{0.35f};
    std::atomic<float> tone_{0.50f};
    std::atomic<float> mix_{0.25f};
};

/**
 * Lightweight Studio Reverb effect (Schroeder/Freeverb topology: 4 parallel damped
 * comb filters + 2 serial all-pass diffusers), with physical RT60 Decay (0.5–6.0 s),
 * Tone damping, per-sample parameter smoothing, and full denormal/NaN protection.
 */
class ReverbEffect {
public:
    void prepare(float sampleRate) {
        sampleRate_ = (sampleRate > 8000.0f) ? sampleRate : 48000.0f;
        const float scale = sampleRate_ / 48000.0f;

        // Tuned mutually prime delay lengths (in samples at 48kHz)
        combLengths_[0] = std::max<size_t>(64, static_cast<size_t>(1116.0f * scale));
        combLengths_[1] = std::max<size_t>(64, static_cast<size_t>(1188.0f * scale));
        combLengths_[2] = std::max<size_t>(64, static_cast<size_t>(1277.0f * scale));
        combLengths_[3] = std::max<size_t>(64, static_cast<size_t>(1356.0f * scale));

        allpassLengths_[0] = std::max<size_t>(32, static_cast<size_t>(225.0f * scale));
        allpassLengths_[1] = std::max<size_t>(32, static_cast<size_t>(341.0f * scale));

        const float initDecay = decaySec_.load(std::memory_order_relaxed);
        for (int i = 0; i < 4; ++i) {
            combBuffers_[i].assign(combLengths_[i], 0.0f);
            combIndices_[i] = 0;
            combFilters_[i] = 0.0f;
            combFeedbackSmoothed_[i] = computeCombFeedback(combLengths_[i], initDecay);
        }

        for (int i = 0; i < 2; ++i) {
            allpassBuffers_[i].assign(allpassLengths_[i], 0.0f);
            allpassIndices_[i] = 0;
        }

        dampSmoothed_ = computeDamp(tone_.load(std::memory_order_relaxed));
        wetMixSmoothed_ = enabled_.load(std::memory_order_relaxed)
                              ? mix_.load(std::memory_order_relaxed)
                              : 0.0f;
    }

    void reset() noexcept {
        for (int i = 0; i < 4; ++i) {
            std::fill(combBuffers_[i].begin(), combBuffers_[i].end(), 0.0f);
            combIndices_[i] = 0;
            combFilters_[i] = 0.0f;
        }
        for (int i = 0; i < 2; ++i) {
            std::fill(allpassBuffers_[i].begin(), allpassBuffers_[i].end(), 0.0f);
            allpassIndices_[i] = 0;
        }
        wetMixSmoothed_ = 0.0f;
    }

    void setParams(bool enabled, float decaySec, float tone, float mix) noexcept {
        enabled_.store(enabled, std::memory_order_relaxed);
        decaySec_.store(std::clamp(decaySec, 0.5f, 6.0f), std::memory_order_relaxed);
        tone_.store(std::clamp(tone, 0.0f, 1.0f), std::memory_order_relaxed);
        mix_.store(std::clamp(mix, 0.0f, 1.0f), std::memory_order_relaxed);
    }

    bool isEnabled() const noexcept {
        return enabled_.load(std::memory_order_relaxed);
    }

    void processBlock(float* buffer, int32_t numFrames) noexcept {
        if (!buffer || numFrames <= 0 || combBuffers_[0].empty()) return;

        const bool enabled = enabled_.load(std::memory_order_relaxed);
        const float targetMix = enabled ? mix_.load(std::memory_order_relaxed) : 0.0f;
        const float targetDecaySec = decaySec_.load(std::memory_order_relaxed);
        const float targetDamp = computeDamp(tone_.load(std::memory_order_relaxed));

        // True zero-CPU bypass once micro-fade settles to zero
        if (!enabled && wetMixSmoothed_ <= 1e-5f) {
            wetMixSmoothed_ = 0.0f;
            return;
        }

        float targetFb[4];
        for (int c = 0; c < 4; ++c) {
            targetFb[c] = computeCombFeedback(combLengths_[c], targetDecaySec);
        }

        const float paramAlpha = 1.0f - std::exp(-1.0f / (0.008f * sampleRate_)); // ~8ms smoothing
        constexpr float kAllpassGain = 0.5f;

        for (int32_t i = 0; i < numFrames; ++i) {
            wetMixSmoothed_ += paramAlpha * (targetMix - wetMixSmoothed_);
            dampSmoothed_ += paramAlpha * (targetDamp - dampSmoothed_);
            const float damp = dampSmoothed_;
            const float oneMinusDamp = 1.0f - damp;

            const float in = sanitizeInput(buffer[i]);

            // 4 Parallel Damped Comb Filters
            float combOut = 0.0f;
            for (int c = 0; c < 4; ++c) {
                combFeedbackSmoothed_[c] += paramAlpha * (targetFb[c] - combFeedbackSmoothed_[c]);
                const size_t len = combLengths_[c];
                size_t idx = combIndices_[c];
                const float out = sanitizeDenormal(combBuffers_[c][idx]);

                combFilters_[c] = sanitizeDenormal(
                    out * oneMinusDamp + combFilters_[c] * damp + kAntiDenormal);
                const float fbSample = in + combFilters_[c] * combFeedbackSmoothed_[c];
                combBuffers_[c][idx] = sanitizeDenormal(fbSample);

                combIndices_[c] = (idx + 1) % len;
                combOut += out;
            }
            combOut *= 0.25f;

            // 2 Serial All-Pass Diffusers
            float apOut = combOut;
            for (int a = 0; a < 2; ++a) {
                const size_t len = allpassLengths_[a];
                size_t idx = allpassIndices_[a];
                const float bufOut = sanitizeDenormal(allpassBuffers_[a][idx]);

                const float apIn = apOut;
                apOut = sanitizeDenormal(-apIn + bufOut);
                allpassBuffers_[a][idx] = sanitizeDenormal(apIn + (bufOut * kAllpassGain) + kAntiDenormal);

                allpassIndices_[a] = (idx + 1) % len;
            }

            const float out = (1.0f - wetMixSmoothed_) * in + wetMixSmoothed_ * apOut;
            buffer[i] = sanitizeDenormal(out);
        }
    }

private:
    float computeCombFeedback(size_t combLen, float decaySec) const noexcept {
        const float delaySec = static_cast<float>(combLen) / sampleRate_;
        const float clampedDecay = std::clamp(decaySec, 0.5f, 6.0f);
        // RT60 formula: g = 10^(-3 * delaySec / decaySec), clamped strictly <= 0.94
        const float g = std::pow(10.0f, -3.0f * delaySec / clampedDecay);
        return std::clamp(g, 0.15f, 0.94f);
    }

    static float computeDamp(float tone) noexcept {
        const float t = std::clamp(tone, 0.0f, 1.0f);
        // Tone 1.0 -> bright (damp 0.10), Tone 0.0 -> warm dark (damp 0.75)
        return 0.10f + 0.65f * (1.0f - t);
    }

    float sampleRate_{48000.0f};

    size_t combLengths_[4]{};
    std::vector<float> combBuffers_[4];
    size_t combIndices_[4]{};
    float combFilters_[4]{};
    float combFeedbackSmoothed_[4]{0.75f, 0.75f, 0.75f, 0.75f};

    size_t allpassLengths_[2]{};
    std::vector<float> allpassBuffers_[2];
    size_t allpassIndices_[2]{};

    float dampSmoothed_{0.39f};
    float wetMixSmoothed_{0.0f};

    std::atomic<bool> enabled_{false};
    std::atomic<float> decaySec_{1.6f};
    std::atomic<float> tone_{0.55f};
    std::atomic<float> mix_{0.20f};
};

} // namespace tone3000
