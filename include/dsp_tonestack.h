#pragma once
#include "engine_types.h"
#include <algorithm>
#include <cmath>
#include <cstdint>

namespace tone3000 {

inline float dbToLinear(float db) noexcept {
    if (db <= -59.5f) return 0.0f;
    return std::pow(10.0f, db * 0.05f);
}

inline float measurePeakDbfs(const float* buffer, int32_t numFrames) noexcept {
    if (!buffer || numFrames <= 0) return SILENCE_DBFS;
    float peak = 0.0f;
    for (int32_t i = 0; i < numFrames; ++i) {
        const float absVal = std::fabs(buffer[i]);
        if (absVal > peak) peak = absVal;
    }
    if (peak <= 1.584893e-5f) return SILENCE_DBFS;
    return std::max(SILENCE_DBFS, 20.0f * std::log10(peak));
}

class BiquadFilter {
public:
    void reset() noexcept { z1_ = 0.0f; z2_ = 0.0f; }

    void setLowShelf(float sampleRate, float freqHz, float gainDb, float q = 0.707f) noexcept {
        if (std::fabs(gainDb - lastGainDb_) < 0.01f && sampleRate == lastSampleRate_) return;
        lastGainDb_ = gainDb; lastSampleRate_ = sampleRate;
        const float A = std::pow(10.0f, gainDb / 40.0f);
        const float w0 = 2.0f * 3.14159265358979323846f * (freqHz / sampleRate);
        const float cosW0 = std::cos(w0), sinW0 = std::sin(w0);
        const float alpha = sinW0 / (2.0f * q);
        const float twoSqrtAAlpha = 2.0f * std::sqrt(A) * alpha;
        normalize(
            A * ((A + 1.0f) - (A - 1.0f) * cosW0 + twoSqrtAAlpha),
            2.0f * A * ((A - 1.0f) - (A + 1.0f) * cosW0),
            A * ((A + 1.0f) - (A - 1.0f) * cosW0 - twoSqrtAAlpha),
            (A + 1.0f) + (A - 1.0f) * cosW0 + twoSqrtAAlpha,
            -2.0f * ((A - 1.0f) + (A + 1.0f) * cosW0),
            (A + 1.0f) + (A - 1.0f) * cosW0 - twoSqrtAAlpha);
    }

    void setPeaking(float sampleRate, float freqHz, float gainDb, float q = 1.0f) noexcept {
        if (std::fabs(gainDb - lastGainDb_) < 0.01f && sampleRate == lastSampleRate_) return;
        lastGainDb_ = gainDb; lastSampleRate_ = sampleRate;
        const float A = std::pow(10.0f, gainDb / 40.0f);
        const float w0 = 2.0f * 3.14159265358979323846f * (freqHz / sampleRate);
        const float cosW0 = std::cos(w0), sinW0 = std::sin(w0);
        const float alpha = sinW0 / (2.0f * q);
        normalize(
            1.0f + alpha * A, -2.0f * cosW0, 1.0f - alpha * A,
            1.0f + alpha / A, -2.0f * cosW0, 1.0f - alpha / A);
    }

    void setHighShelf(float sampleRate, float freqHz, float gainDb, float q = 0.707f) noexcept {
        if (std::fabs(gainDb - lastGainDb_) < 0.01f && sampleRate == lastSampleRate_) return;
        lastGainDb_ = gainDb; lastSampleRate_ = sampleRate;
        const float A = std::pow(10.0f, gainDb / 40.0f);
        const float w0 = 2.0f * 3.14159265358979323846f * (freqHz / sampleRate);
        const float cosW0 = std::cos(w0), sinW0 = std::sin(w0);
        const float alpha = sinW0 / (2.0f * q);
        const float twoSqrtAAlpha = 2.0f * std::sqrt(A) * alpha;
        normalize(
            A * ((A + 1.0f) + (A - 1.0f) * cosW0 + twoSqrtAAlpha),
            -2.0f * A * ((A - 1.0f) + (A + 1.0f) * cosW0),
            A * ((A + 1.0f) + (A - 1.0f) * cosW0 - twoSqrtAAlpha),
            (A + 1.0f) - (A - 1.0f) * cosW0 + twoSqrtAAlpha,
            2.0f * ((A - 1.0f) - (A + 1.0f) * cosW0),
            (A + 1.0f) - (A - 1.0f) * cosW0 - twoSqrtAAlpha);
    }

    inline float processSample(float x) noexcept {
        const float y = b0_ * x + z1_;
        z1_ = b1_ * x - a1_ * y + z2_;
        z2_ = b2_ * x - a2_ * y;
        if (std::fabs(z1_) < 1e-18f) z1_ = 0.0f;
        if (std::fabs(z2_) < 1e-18f) z2_ = 0.0f;
        return y;
    }

private:
    void normalize(float b0, float b1, float b2, float a0, float a1, float a2) noexcept {
        const float invA0 = 1.0f / a0;
        b0_ = b0 * invA0; b1_ = b1 * invA0; b2_ = b2 * invA0;
        a1_ = a1 * invA0; a2_ = a2 * invA0;
    }
    float b0_{1.0f}, b1_{0.0f}, b2_{0.0f}, a1_{0.0f}, a2_{0.0f};
    float z1_{0.0f}, z2_{0.0f};
    float lastGainDb_{-999.0f}, lastSampleRate_{0.0f};
};

class ThreeBandTonestack {
public:
    void reset() noexcept { low_.reset(); mid_.reset(); high_.reset(); }

    void processBlock(float* buffer, int32_t numFrames, float sampleRate,
                      float lowDb, float midDb, float highDb) noexcept {
        low_.setLowShelf(sampleRate, 120.0f, lowDb, 0.707f);
        mid_.setPeaking(sampleRate, 800.0f, midDb, 1.1f);
        high_.setHighShelf(sampleRate, 3200.0f, highDb, 0.707f);
        for (int32_t i = 0; i < numFrames; ++i) {
            float s = low_.processSample(buffer[i]);
            s = mid_.processSample(s);
            buffer[i] = high_.processSample(s);
        }
    }

private:
    BiquadFilter low_, mid_, high_;
};

class SimpleNoiseGate {
public:
    void reset() noexcept { envelope_ = 0.0f; gain_ = 1.0f; }

    void processBlock(float* buffer, int32_t numFrames, float sampleRate, float thresholdDb) noexcept {
        const float threshLin = dbToLinear(thresholdDb);
        const float attackCoeff = std::exp(-1.0f / (0.002f * sampleRate));
        const float releaseCoeff = std::exp(-1.0f / (0.060f * sampleRate));
        for (int32_t i = 0; i < numFrames; ++i) {
            const float absIn = std::fabs(buffer[i]);
            envelope_ = ((absIn > envelope_) ? attackCoeff : releaseCoeff) * envelope_ +
                        (1.0f - ((absIn > envelope_) ? attackCoeff : releaseCoeff)) * absIn;
            const float targetGain = (envelope_ >= threshLin) ? 1.0f : 0.0f;
            const float smoothCoeff = (targetGain > gain_) ? attackCoeff : releaseCoeff;
            gain_ = smoothCoeff * gain_ + (1.0f - smoothCoeff) * targetGain;
            buffer[i] *= gain_;
        }
    }

private:
    float envelope_{0.0f};
    float gain_{1.0f};
};

} // namespace tone3000
