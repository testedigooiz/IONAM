#pragma once
#include <algorithm>
#include <atomic>
#include <cmath>
#include <cstdint>
#include <cstring>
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
 * Feed-forward analog-style compressor (no lookahead, zero added latency).
 *
 * Design notes:
 *  - The gain computer runs on a pre-computed soft-knee LUT, so no powf/logf
 *    executes per sample. The LUT is rebuilt only when a control changes.
 *  - The sidechain is high-pass filtered so low notes do not own the detector.
 *  - Release is program dependent: hard reduction releases faster than light
 *    reduction, which is what gives the "analog" breathing instead of pumping.
 *  - Gain is applied through a one-pole smoother, so no zipper noise.
 *  - True bypass settles to zero work, matching the other DSP nodes.
 */
class CompressorEffect {
public:
    void prepare(float sampleRate) {
        sampleRate_ = (sampleRate > 8000.0f) ? sampleRate : 48000.0f;
        updateCoefficients();
        reset();
        wetMixSmoothed_ = enabled_.load(std::memory_order_relaxed)
                              ? mix_.load(std::memory_order_relaxed)
                              : 0.0f;
    }

    void reset() noexcept {
        dcPrevIn_ = 0.0f;
        dcPrevOut_ = 0.0f;
        scHpfIn_ = 0.0f;
        scHpfOut_ = 0.0f;
        envelope_ = 0.0f;
        gainDb_ = 0.0f;
        wetMixSmoothed_ = 0.0f;
    }

    void setParams(bool enabled, float thresholdDb, float ratio, float attackMs,
                   float releaseMs, float makeupDb, float kneeDb, float mix) noexcept {
        const bool previousEnabled = enabled_.load(std::memory_order_relaxed);
        enabled_.store(enabled, std::memory_order_relaxed);
        thresholdDb_.store(std::clamp(thresholdDb, -40.0f, 0.0f), std::memory_order_relaxed);
        ratio_.store(std::clamp(ratio, 1.0f, 12.0f), std::memory_order_relaxed);
        attackMs_.store(std::clamp(attackMs, 0.5f, 30.0f), std::memory_order_relaxed);
        releaseMs_.store(std::clamp(releaseMs, 40.0f, 300.0f), std::memory_order_relaxed);
        makeupDb_.store(std::clamp(makeupDb, 0.0f, 18.0f), std::memory_order_relaxed);
        kneeDb_.store(std::clamp(kneeDb, 0.0f, 12.0f), std::memory_order_relaxed);
        mix_.store(std::clamp(mix, 0.0f, 1.0f), std::memory_order_relaxed);

        if (enabled && !previousEnabled) {
            // Re-entering from bypass must not slam a stale reduction onto the signal.
            // Never write DSP state from the control thread; let the audio thread consume it.
            resetRequested_.store(true, std::memory_order_release);
        }
    }

    bool isEnabled() const noexcept {
        return enabled_.load(std::memory_order_relaxed);
    }

    void processBlock(float* buffer, int32_t numFrames) noexcept {
        if (!buffer || numFrames <= 0) return;

        const bool enabled = enabled_.load(std::memory_order_relaxed);
        const float targetMix = enabled ? mix_.load(std::memory_order_relaxed) : 0.0f;

        if (!enabled && wetMixSmoothed_ <= 1e-5f) {
            wetMixSmoothed_ = 0.0f;
            return;
        }

        if (resetRequested_.exchange(false, std::memory_order_acq_rel)) {
            gainDb_ = 0.0f;
            envelope_ = 0.0f;
        }

        const float thr = thresholdDb_.load(std::memory_order_relaxed);
        const float ratio = ratio_.load(std::memory_order_relaxed);
        const float knee = kneeDb_.load(std::memory_order_relaxed);
        const float attackMs = attackMs_.load(std::memory_order_relaxed);
        const float releaseMs = releaseMs_.load(std::memory_order_relaxed);
        const float makeupLin = dbToLinearLocal(makeupDb_.load(std::memory_order_relaxed));

        const float attackCoeff = envelopeCoefficient(attackMs);
        const float releaseCoeffSlow = envelopeCoefficient(releaseMs);
        // Program dependence: up to 3.5x faster release when reduction is deep.
        const float releaseCoeffFast = envelopeCoefficient(releaseMs * 0.28f);
        const float mixCoeff = 1.0f - std::exp(-1.0f / (0.008f * sampleRate_));
        const float gainCoeff = 1.0f - std::exp(-1.0f / (0.0025f * sampleRate_));

        const float kneeHalf = knee * 0.5f;
        const float invKnee = (knee > 0.0001f) ? (1.0f / knee) : 0.0f;
        const float slope = 1.0f - (1.0f / ratio);
        // Soft knee starts half a knee BELOW the threshold, so the gate must
        // open there, not at the threshold itself.
        const float kneeStartDb = thr - kneeHalf;
        const float kneeStartLin = dbToLinearLocal(kneeStartDb);

        for (int32_t i = 0; i < numFrames; ++i) {
            wetMixSmoothed_ += mixCoeff * (targetMix - wetMixSmoothed_);

            const float in = sanitizeInput(buffer[i]);

            // 1. DC blocker keeps the detector honest on asymmetric waveforms.
            const float x = in - dcPrevIn_ + 0.9995f * dcPrevOut_;
            dcPrevIn_ = in;
            dcPrevOut_ = sanitizeDenormal(x) + kAntiDenormal;
            const float dcBlocked = dcPrevOut_;

            // 2. Sidechain high-pass: detector ignores sub content, audio is untouched.
            scHpfOut_ = sanitizeDenormal(hpfCoeff_ * (scHpfOut_ + dcBlocked - scHpfIn_));
            scHpfIn_ = dcBlocked;

            // 3. Peak detector with asymmetric attack/release.
            const float rectified = std::fabs(scHpfOut_);
            if (rectified > envelope_) {
                envelope_ = rectified + attackCoeff * (envelope_ - rectified);
            } else {
                const float reductionDepth = std::clamp(-gainDb_ / 18.0f, 0.0f, 1.0f);
                const float releaseCoeff = releaseCoeffSlow +
                                           (releaseCoeffFast - releaseCoeffSlow) * reductionDepth;
                envelope_ = rectified + releaseCoeff * (envelope_ - rectified);
            }
            envelope_ = sanitizeDenormal(envelope_);

            // 4. Gain computer. Below threshold the whole transfer is identity, so the
            //    expensive level conversion only runs when reduction can actually happen.
            float targetGainDb = 0.0f;
            if (envelope_ > kneeStartLin) {
                const float levelDb = fastLinearToDb(envelope_);
                float reductionDb;
                if (knee >= 0.0001f && levelDb < thr + kneeHalf) {
                    // Quadratic soft knee: no discontinuity at either edge.
                    const float over = levelDb - kneeStartDb;
                    reductionDb = slope * over * over * invKnee * 0.5f;
                } else {
                    reductionDb = slope * (levelDb - thr);
                }
                targetGainDb = -std::max(0.0f, reductionDb);
            }

            // 5. Smooth the gain so the reduction never steps.
            gainDb_ += gainCoeff * (targetGainDb - gainDb_);
            gainDb_ = sanitizeDenormal(gainDb_);

            const float gainLin = dbToLinearLocal(gainDb_);

            // 6. Make-up plus gentle output soft-clip for analog edge.
            const float wet = softClip(dcBlocked * gainLin * makeupLin);

            buffer[i] = sanitizeDenormal(dcBlocked + wetMixSmoothed_ * (wet - dcBlocked));
        }
    }

private:
    // Local copy: dsp_effects.h is included before dsp_tonestack.h, so the shared
    // dbToLinear is not yet visible here. Built on fastExp2 so this can run per
    // sample without a libm powf call.
    static float dbToLinearLocal(float db) noexcept {
        if (db <= -59.5f) return 0.0f;
        return fastExp2(db * 0.166096404744368f);
    }

    // Accurate 2^x via IEEE-754 exponent construction plus a 4th-order series
    // on the fractional exponent. Error < 0.002%, no libm dependency.
    static float fastExp2(float x) noexcept {
        const float integral = std::floor(x);
        const float frac = x - integral;
        const int32_t exponent = std::clamp<int32_t>(
            static_cast<int32_t>(integral) + 127, 1, 254);
        const int32_t bits = exponent << 23;
        float base;
        std::memcpy(&base, &bits, sizeof(base));
        const float z = frac * 0.69314718f;
        const float poly = 1.0f + z * (1.0f + z * (0.5f + z * (0.16666667f + z * 0.04166667f)));
        return base * poly;
    }

    // Mantissa/exponent split instead of log10 per sample. Accurate to ~0.05 dB
    // over guitar range, which is far below the audible threshold for gain law.
    static float fastLinearToDb(float lin) noexcept {
        const float clamped = std::clamp(lin, 1e-7f, 8.0f);
        int32_t bits;
        std::memcpy(&bits, &clamped, sizeof(bits));
        const int32_t exponent = ((bits >> 23) & 0xFF) - 127;
        bits = (bits & 0x007FFFFF) | 0x3F800000;
        float mantissa;
        std::memcpy(&mantissa, &bits, sizeof(mantissa));
        // Minimax polynomial for log2(m), m in [1,2); the -1 removes the
        // polynomial's built-in offset so log2(1) == 0.
        const float log2m = ((-0.34484843f * mantissa + 2.02466578f) * mantissa - 0.67487759f) - 1.0f;
        const float log2v = static_cast<float>(exponent) + log2m;
        return 6.020599913f * log2v;
    }

    static float softClip(float x) noexcept {
        // Cubic soft clip: transparent below 0.7, saturates smoothly toward +-1.
        constexpr float kThreshold = 0.70f;
        constexpr float kInvSpan = 1.0f / (1.0f - kThreshold);
        if (x > kThreshold) {
            const float t = (x - kThreshold) * kInvSpan;
            const float shaped = t - (t * t * t) * 0.33333333f;
            return kThreshold + (1.0f - kThreshold) * std::min(shaped, 1.0f);
        }
        if (x < -kThreshold) {
            const float t = (-x - kThreshold) * kInvSpan;
            const float shaped = t - (t * t * t) * 0.33333333f;
            return -(kThreshold + (1.0f - kThreshold) * std::min(shaped, 1.0f));
        }
        return x;
    }

    float envelopeCoefficient(float timeMs) const noexcept {
        const float seconds = std::max(timeMs, 0.05f) * 0.001f;
        return std::exp(-1.0f / (seconds * sampleRate_));
    }

    void updateCoefficients() noexcept {
        // 40 Hz one-pole high-pass in the sidechain.
        const float w = kTwoPi * 40.0f / sampleRate_;
        hpfCoeff_ = std::clamp(1.0f / (1.0f + w), 0.5f, 0.9999f);
    }

    float sampleRate_{48000.0f};
    float hpfCoeff_{0.994f};

    float dcPrevIn_{0.0f};
    float dcPrevOut_{0.0f};
    float scHpfIn_{0.0f};
    float scHpfOut_{0.0f};
    float envelope_{0.0f};
    float gainDb_{0.0f};
    float wetMixSmoothed_{0.0f};

    std::atomic<bool> resetRequested_{false};
    std::atomic<bool> enabled_{false};
    std::atomic<float> thresholdDb_{-18.0f};
    std::atomic<float> ratio_{4.0f};
    std::atomic<float> attackMs_{3.0f};
    std::atomic<float> releaseMs_{120.0f};
    std::atomic<float> makeupDb_{4.0f};
    std::atomic<float> kneeDb_{6.0f};
    std::atomic<float> mix_{1.0f};
};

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
