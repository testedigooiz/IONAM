#pragma once
#include <atomic>
#include <cstdint>
#include <mutex>
#include <vector>

namespace tone3000 {

class INamModel {
public:
    virtual ~INamModel() = default;
    virtual void process(const float* in, float* out, int32_t numFrames) noexcept = 0;
    virtual void reset() noexcept {}
    // Control/UI thread only (NOT real-time safe): 1.0f = Full, 0.5f = Lite/Eco.
    virtual void setSlimmableSize(float size) { (void)size; }
    virtual bool supportsSlimmable() const noexcept { return false; }
};

class StubNamModel final : public INamModel {
public:
    explicit StubNamModel(float gain = 1.0f) noexcept : gain_(gain) {}

    void process(const float* in, float* out, int32_t numFrames) noexcept override {
        if (!in || !out || numFrames <= 0) return;
        for (int32_t i = 0; i < numFrames; ++i) {
            out[i] = in[i] * gain_;
        }
    }

private:
    float gain_{1.0f};
};

// Lock-free on the audio thread (wait-free atomic epoch + acquire load).
// Control/UI thread performs atomic pointer exchange and retires old models
// safely outside processBlock.
class NamSlotManager {
public:
    NamSlotManager() = default;

    ~NamSlotManager() {
        INamModel* current = activeModel_.exchange(nullptr, std::memory_order_acq_rel);
        delete current;
        std::lock_guard<std::mutex> lock(retireMutex_);
        for (auto& entry : retired_) {
            delete entry.model;
        }
        retired_.clear();
    }

    NamSlotManager(const NamSlotManager&) = delete;
    NamSlotManager& operator=(const NamSlotManager&) = delete;

    // Called ONLY on the audio thread. Zero allocations, zero locks, zero deletes.
    bool processAudio(const float* in, float* out, int32_t numFrames) noexcept {
        audioEpoch_.fetch_add(1, std::memory_order_acq_rel); // odd: audio in progress
        INamModel* model = activeModel_.load(std::memory_order_acquire);
        bool processed = false;
        if (model != nullptr) {
            model->process(in, out, numFrames);
            processed = true;
        }
        audioEpoch_.fetch_add(1, std::memory_order_release); // even: audio idle
        return processed;
    }

    // Called ONLY on the control/UI thread. Takes ownership of newModel.
    void swapModel(INamModel* newModel) {
        std::lock_guard<std::mutex> lock(retireMutex_);
        if (newModel != nullptr) {
            newModel->setSlimmableSize(slimmableSize_);
        }
        INamModel* oldModel = activeModel_.exchange(newModel, std::memory_order_acq_rel);
        const uint64_t observedEpoch = audioEpoch_.load(std::memory_order_acquire);

        if (oldModel != nullptr) {
            retired_.push_back(RetiredEntry{oldModel, observedEpoch});
        }
        reclaimLocked();
    }

    // Called ONLY on the control/UI thread (thread-safe with ContainerModel::SetSlimmableSize).
    void setSlimmableSize(float size) {
        std::lock_guard<std::mutex> lock(retireMutex_);
        slimmableSize_ = (size < 0.0f) ? 0.0f : ((size > 1.0f) ? 1.0f : size);
        INamModel* current = activeModel_.load(std::memory_order_acquire);
        if (current != nullptr) {
            current->setSlimmableSize(slimmableSize_);
        }
    }

    float slimmableSize() const noexcept { return slimmableSize_; }

    // Called ONLY on the control/UI thread to flush any deferred retired models.
    void reclaimRetired() {
        std::lock_guard<std::mutex> lock(retireMutex_);
        reclaimLocked();
    }

    bool hasActiveModel() const noexcept {
        return activeModel_.load(std::memory_order_acquire) != nullptr;
    }

private:
    struct RetiredEntry {
        INamModel* model;
        uint64_t epochAtSwap;
    };

    void reclaimLocked() {
        const uint64_t currentEpoch = audioEpoch_.load(std::memory_order_acquire);
        size_t writeIdx = 0;
        for (size_t i = 0; i < retired_.size(); ++i) {
            const RetiredEntry& entry = retired_[i];
            const bool audioWasIdle = (entry.epochAtSwap & 1ULL) == 0ULL;
            const bool audioMovedPast = (currentEpoch != entry.epochAtSwap);
            if (audioWasIdle || audioMovedPast) {
                delete entry.model;
            } else {
                retired_[writeIdx++] = entry;
            }
        }
        retired_.resize(writeIdx);
    }

    std::atomic<INamModel*> activeModel_{nullptr};
    std::atomic<uint64_t> audioEpoch_{0};
    std::mutex retireMutex_;
    std::vector<RetiredEntry> retired_;
    float slimmableSize_{1.0f};
};

} // namespace tone3000
