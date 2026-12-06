#pragma once
#include <atomic>
#include <array>
#include <cstdint>

namespace tone3000 {

// Slot capacity and chain capacity are deliberately separate axes.
// MAX_SLOTS is how many independent NAM/effect slot states exist.
// MAX_CHAIN_NODES is how many nodes can be scheduled in one unified chain.
// NODE_ID_COUNT is the size of the node-id namespace (slots + global DSP nodes).
// A scene may own more node ids than it can schedule at once; ids are never
// reused for two different purposes.
constexpr int MAX_SLOTS = 32;
constexpr int MAX_CHAIN_NODES = 40;
constexpr int NODE_ID_COUNT = 38;
constexpr int32_t SCOPE_SAMPLE_COUNT = 128;

constexpr int NODE_SLOT_0 = 0;
constexpr int NODE_SLOT_1 = 1;
constexpr int NODE_SLOT_2 = 2;
constexpr int NODE_SLOT_3 = 3;
constexpr int NODE_SLOT_4 = 4;
constexpr int NODE_SLOT_5 = 5;

// DSP node ids live after the slot ids so a slot id can never alias an effect.
constexpr int NODE_DSP_CHORUS = 32;
constexpr int NODE_DSP_DELAY = 33;
constexpr int NODE_DSP_REVERB = 34;
constexpr int NODE_DSP_COMPRESSOR = 35;
constexpr int NODE_DSP_WHAMMY = 36;
constexpr int NODE_DSP_OCTAVER = 37;
constexpr int KNOBS_PER_SLOT = 5;
constexpr float SILENCE_DBFS = -96.0f;

enum class SlotModuleType : int32_t { NONE = 0, NAM_AMP = 1, DSP_EFFECT = 2 };
enum class SlotBypassState : int32_t { ACTIVE = 0, TRUE_BYPASS = 1 };
enum class SlotDspKind : int32_t {
    NONE = -1,
    CHORUS = 0,
    DELAY = 1,
    REVERB = 2,
    COMPRESSOR = 3,
    WHAMMY = 4,
    OCTAVER = 5
};

enum KnobIndex : int32_t {
    KNOB_PRE_GAIN = 0,
    KNOB_BASS = 1,
    KNOB_MID = 2,
    KNOB_TREBLE = 3,
    KNOB_MASTER_LVL = 4
};

struct SlotControlState {
    std::atomic<int32_t> moduleType{static_cast<int32_t>(SlotModuleType::NONE)};
    std::atomic<int32_t> bypassState{static_cast<int32_t>(SlotBypassState::TRUE_BYPASS)};
    std::atomic<int32_t> dspKind{static_cast<int32_t>(SlotDspKind::NONE)};
    std::atomic<float> knobs[KNOBS_PER_SLOT];
    std::atomic<bool> eqEnabled{true};
    std::atomic<bool> gateEnabled{false};
    std::atomic<float> gateThresholdDb{-55.0f};

    SlotControlState() {
        for (int i = 0; i < KNOBS_PER_SLOT; ++i) {
            knobs[i].store(0.0f, std::memory_order_relaxed);
        }
    }
};

struct GlobalIoState {
    std::atomic<bool> engineRunning{false};
    std::atomic<bool> tunerActive{false};
    std::atomic<bool> tunerMonitorClean{false};
    std::atomic<float> masterInputGainDb{0.0f};
    std::atomic<float> masterOutputGainDb{0.0f};
    std::atomic<bool> inputGateEnabled{false};
    std::atomic<float> inputGateThresholdDb{-55.0f};
    std::atomic<bool> inputEqEnabled{true};
    std::atomic<float> inputLowDb{0.0f};
    std::atomic<float> inputMidDb{0.0f};
    std::atomic<float> inputHighDb{0.0f};
};

struct EngineTelemetry {
    std::atomic<float> guitarInDbfs{SILENCE_DBFS};
    std::atomic<float> masterOutDbfs{SILENCE_DBFS};
    std::array<std::atomic<float>, MAX_SLOTS> stageInDbfs;
    std::array<std::atomic<float>, MAX_SLOTS> stageOutDbfs;
    std::atomic<float> latencyMs{0.0f};
    std::atomic<float> dspLoadPercent{0.0f};
    std::atomic<uint32_t> xRunCount{0};

    EngineTelemetry() { resetMeters(); }

    void resetMeters() noexcept {
        guitarInDbfs.store(SILENCE_DBFS, std::memory_order_relaxed);
        masterOutDbfs.store(SILENCE_DBFS, std::memory_order_relaxed);
        for (int i = 0; i < MAX_SLOTS; ++i) {
            stageInDbfs[i].store(SILENCE_DBFS, std::memory_order_relaxed);
            stageOutDbfs[i].store(SILENCE_DBFS, std::memory_order_relaxed);
        }
    }
};

} // namespace tone3000
