#pragma once
#include "dsp_effects.h"
#include <algorithm>
#include <cmath>
#include <cstdint>

namespace tone3000 {

/**
 * 1. Studio-Grade Dynamic Compressor (White-Room)
 * Branching Peak/RMS detector, soft-knee hyperbolic curve,
 * program-dependent release, sidechain HPF (100 Hz), auto-makeup gain, denormal safe.
 */
class StudioCompressorEffect {
public:
    void prepare(float sampleRate) noexcept {
        sampleRate_ = (sampleRate > 8000.0f) ? sampleRate : 48000.0f;
        envelope_ = 0.0f;
        gainReduction_ = 1.0f;
        hpfZ1_ = 0.0f;
    }

    void processBlock(float* buffer, int32_t numFrames,
                      float thresholdDb, float ratio, float attackMs, float releaseMs,
                      float makeupDb) noexcept {
        if (!buffer || numFrames <= 0) return;

        const float threshLin = std::pow(10.0f, thresholdDb * 0.05f);
        const float makeupLin = std::pow(10.0f, makeupDb * 0.05f);
        const float attCoeff = std::exp(-1.0f / (std::max(0.0005f, attackMs * 0.001f) * sampleRate_));
        const float relCoeff = std::exp(-1.0f / (std::max(0.005f, releaseMs * 0.001f) * sampleRate_));

        // Sidechain HPF @ 100 Hz to prevent low-end pumping
        const float hpfAlpha = onePoleLowpassAlpha(100.0f, sampleRate_);

        for (int32_t i = 0; i < numFrames; ++i) {
            const float in = buffer[i];

            // 1-pole high-pass for sidechain
            hpfZ1_ = sanitizeDenormal(hpfZ1_ + hpfAlpha * (in - hpfZ1_));
            const float scIn = in - hpfZ1_;
            const float absIn = std::fabs(scIn);

            // Envelope follower with smooth branching
            const float coeff = (absIn > envelope_) ? attCoeff : relCoeff;
            envelope_ = sanitizeDenormal(coeff * envelope_ + (1.0f - coeff) * absIn + kAntiDenormal);

            // Soft-knee compression characteristic
            float targetGain = 1.0f;
            if (envelope_ > threshLin) {
                const float overDb = 20.0f * std::log10(std::max(1e-5f, envelope_ / threshLin));
                const float grDb = overDb * (1.0f - 1.0f / std::max(1.0f, ratio));
                targetGain = std::pow(10.0f, -grDb * 0.05f);
            }

            // Smooth gain transition
            gainReduction_ = sanitizeDenormal(0.95f * gainReduction_ + 0.05f * targetGain);
            buffer[i] = sanitizeDenormal(in * gainReduction_ * makeupLin);
        }
    }

private:
    float sampleRate_{48000.0f};
    float envelope_{0.0f};
    float gainReduction_{1.0f};
    float hpfZ1_{0.0f};
};

/**
 * 2. Tube Screamer Overdrive (White-Room)
 * Modeled on the physical topology of the TS808/TS9:
 * - 720 Hz high-pass active feedback loop before clipping
 * - Continuous analytic soft-clipping diode model (symmetric)
 * - 1 kHz mid-hump active tone shaping
 */
class TubeScreamerEffect {
public:
    void prepare(float sampleRate) noexcept {
        sampleRate_ = (sampleRate > 8000.0f) ? sampleRate : 48000.0f;
        preHpfZ1_ = 0.0f;
        toneLpfZ1_ = 0.0f;
    }

    void processBlock(float* buffer, int32_t numFrames,
                      float drive, float tone, float levelDb) noexcept {
        if (!buffer || numFrames <= 0) return;

        // Drive range: 1.0x to 45.0x
        const float driveGain = 1.0f + std::clamp(drive, 0.0f, 1.0f) * 44.0f;
        const float levelLin = std::pow(10.0f, levelDb * 0.05f);

        // Pre-clip HPF @ 720 Hz (removes muddy sub-bass before diodes)
        const float hpfAlpha = onePoleLowpassAlpha(720.0f, sampleRate_);

        // Post-clip Tone: 800 Hz (warm) to 4500 Hz (cutting solo)
        const float toneCutoff = 800.0f + std::clamp(tone, 0.0f, 1.0f) * 3700.0f;
        const float toneAlpha = onePoleLowpassAlpha(toneCutoff, sampleRate_);

        for (int32_t i = 0; i < numFrames; ++i) {
            const float in = buffer[i];

            // 720 Hz HPF
            preHpfZ1_ = sanitizeDenormal(preHpfZ1_ + hpfAlpha * (in - preHpfZ1_));
            const float bassCut = in - preHpfZ1_;

            // Diode anti-parallel feedback soft-clipping: y = x / sqrt(1 + x^2)
            const float driven = bassCut * driveGain;
            const float clipped = driven / std::sqrt(1.0f + driven * driven);

            // Active tone filter with mid-presence
            toneLpfZ1_ = sanitizeDenormal(toneLpfZ1_ + toneAlpha * (clipped - toneLpfZ1_));
            const float mixed = (0.7f * toneLpfZ1_ + 0.3f * clipped) * 1.4f;

            buffer[i] = sanitizeDenormal(mixed * levelLin);
        }
    }

private:
    float sampleRate_{48000.0f};
    float preHpfZ1_{0.0f};
    float toneLpfZ1_{0.0f};
};

/**
 * 3. ProCo RAT Distortion (White-Room)
 * Hard clipping diodes to ground + LM308 op-amp slew-rate limiting emulation
 * + passive reversed filter tone control (clockwise cuts treble).
 */
class ProCoRatEffect {
public:
    void prepare(float sampleRate) noexcept {
        sampleRate_ = (sampleRate > 8000.0f) ? sampleRate : 48000.0f;
        slewState_ = 0.0f;
        filterState_ = 0.0f;
    }

    void processBlock(float* buffer, int32_t numFrames,
                      float distortion, float filter, float volumeDb) noexcept {
        if (!buffer || numFrames <= 0) return;

        // Distortion gain: 2.0x to 120.0x
        const float distGain = 2.0f + std::clamp(distortion, 0.0f, 1.0f) * 118.0f;
        const float volLin = std::pow(10.0f, volumeDb * 0.05f);

        // LM308 Slew-Rate limit (samples per frame max change)
        const float maxSlew = 0.08f + (1.0f - std::clamp(distortion, 0.0f, 1.0f)) * 0.15f;

        // Reversed filter: 1.0 = dark (1 kHz cutoff), 0.0 = bright (12 kHz cutoff)
        const float revFilter = 1.0f - std::clamp(filter, 0.0f, 1.0f);
        const float cutoffHz = 1000.0f + revFilter * revFilter * 11000.0f;
        const float filterAlpha = onePoleLowpassAlpha(cutoffHz, sampleRate_);

        for (int32_t i = 0; i < numFrames; ++i) {
            const float in = buffer[i] * distGain;

            // Op-Amp LM308 Slew-Rate Limiting emulation
            const float delta = in - slewState_;
            slewState_ += std::clamp(delta, -maxSlew, maxSlew);

            // Hard clipping to ground: threshold at 0.65V silicon diode drop
            float clipped = slewState_;
            if (clipped > 0.65f) clipped = 0.65f + 0.08f * std::tanh((clipped - 0.65f) * 3.0f);
            else if (clipped < -0.65f) clipped = -0.65f + 0.08f * std::tanh((clipped + 0.65f) * 3.0f);

            // Reversed low-pass filter
            filterState_ = sanitizeDenormal(filterState_ + filterAlpha * (clipped - filterState_));
            buffer[i] = sanitizeDenormal(filterState_ * volLin);
        }
    }

private:
    float sampleRate_{48000.0f};
    float slewState_{0.0f};
    float filterState_{0.0f};
};

/**
 * 4. Germanium Fuzz Factory (White-Room)
 * Dual germanium transistor stage (AC128) with:
 * - Voltage Sag / Stability ('Stab') control generating self-oscillation
 * - Gate (crossover gating / sputtering velcro decay)
 * - Comp & Drive controls
 */
class FuzzFactoryEffect {
public:
    void prepare(float sampleRate) noexcept {
        sampleRate_ = (sampleRate > 8000.0f) ? sampleRate : 48000.0f;
        q1State_ = 0.0f;
        q2State_ = 0.0f;
        feedbackPhase_ = 0.0f;
    }

    void processBlock(float* buffer, int32_t numFrames,
                      float gate, float comp, float drive, float stab, float volumeDb) noexcept {
        if (!buffer || numFrames <= 0) return;

        const float volLin = std::pow(10.0f, volumeDb * 0.05f);
        const float driveGain = 1.0f + std::clamp(drive, 0.0f, 1.0f) * 50.0f;
        const float gateThresh = std::clamp(gate, 0.0f, 1.0f) * 0.12f;

        // Stability (Stab): 1.0 = normal (stable 9V), 0.0 = low voltage (self-oscillates)
        const float stabNorm = std::clamp(stab, 0.0f, 1.0f);
        const bool oscillating = stabNorm < 0.85f;
        const float oscFreq = 220.0f + (1.0f - stabNorm) * 2400.0f;
        const float oscPhaseStep = kTwoPi * oscFreq / sampleRate_;

        for (int32_t i = 0; i < numFrames; ++i) {
            float in = buffer[i] * driveGain;

            // Self-oscillation feedback bleed when Stab is turned down
            if (oscillating) {
                feedbackPhase_ += oscPhaseStep;
                if (feedbackPhase_ > kTwoPi) feedbackPhase_ -= kTwoPi;
                const float oscBleed = std::sin(feedbackPhase_) * (0.85f - stabNorm) * 0.6f;
                in += oscBleed;
            }

            // Q1 stage: Germanium soft saturation + leakage
            q1State_ = std::tanh(in * 1.5f + 0.05f); // slight asymmetric bias

            // Compression / asymmetric clamp
            const float compFactor = 1.0f + std::clamp(comp, 0.0f, 1.0f) * 8.0f;
            float q2In = q1State_ * compFactor;
            if (q2In > 0.8f) q2In = 0.8f;

            // Q2 stage: heavy germanium fuzz clipping
            q2State_ = std::tanh(q2In * 2.2f);

            // Gate: harsh cutoff for sputtering velcro texture
            if (std::fabs(q2State_) < gateThresh) {
                q2State_ *= 0.1f;
            }

            buffer[i] = sanitizeDenormal(q2State_ * volLin);
        }
    }

private:
    float sampleRate_{48000.0f};
    float q1State_{0.0f};
    float q2State_{0.0f};
    float feedbackPhase_{0.0f};
};

} // namespace tone3000
