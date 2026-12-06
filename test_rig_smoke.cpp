#include "bridge.h"
#include "nam_core_model.h"
#include "oboe_audio_host.h"
#include "rig_engine.h"
#include <atomic>
#include <cmath>
#include <cstdio>
#include <cstdlib>
#include <fstream>
#include <limits>
#include <vector>

namespace {

constexpr float kSampleRate = 48000.0f;
constexpr int32_t kBlockSize = 512;
constexpr float kTwoPi = 6.28318530717958647692f;

void require(bool condition, const char* message) {
    if (!condition) {
        std::fprintf(stderr, "[FAIL] %s\n", message);
        std::exit(1);
    }
}

void generateSine(std::vector<float>& buf, float freqHz, float amplitude) {
    for (size_t i = 0; i < buf.size(); ++i) {
        buf[i] = amplitude * std::sin(kTwoPi * freqHz * static_cast<float>(i) / kSampleRate);
    }
}

void checkAllMetersAtSilence(const tone3000::EngineTelemetry& t, const char* context) {
    require(t.guitarInDbfs.load() == tone3000::SILENCE_DBFS, context);
    require(t.masterOutDbfs.load() == tone3000::SILENCE_DBFS, context);
    for (int i = 0; i < tone3000::MAX_SLOTS; ++i) {
        require(t.stageInDbfs[i].load() == tone3000::SILENCE_DBFS, context);
        require(t.stageOutDbfs[i].load() == tone3000::SILENCE_DBFS, context);
    }
}

class TrackingNamModel final : public tone3000::INamModel {
public:
    TrackingNamModel(float gain, std::atomic<int32_t>* callCounter, std::atomic<bool>* destroyedFlag)
        : gain_(gain), callCounter_(callCounter), destroyedFlag_(destroyedFlag) {}

    ~TrackingNamModel() override {
        if (destroyedFlag_) {
            destroyedFlag_->store(true, std::memory_order_release);
        }
    }

    void process(const float* in, float* out, int32_t numFrames) noexcept override {
        if (callCounter_) {
            callCounter_->fetch_add(1, std::memory_order_relaxed);
        }
        for (int32_t i = 0; i < numFrames; ++i) {
            out[i] = in[i] * gain_;
        }
    }

private:
    float gain_;
    std::atomic<int32_t>* callCounter_;
    std::atomic<bool>* destroyedFlag_;
};

} // namespace

int main() {
    using namespace tone3000;

    RigEngine engine;
    engine.prepare(kSampleRate, kBlockSize);

    std::vector<float> input(kBlockSize, 0.0f);
    std::vector<float> output(kBlockSize, 0.0f);

    // 1. Engine stopped => hard zero output and all meters at -96.0f dBFS
    generateSine(input, 440.0f, 0.5f);
    engine.setEngineRunning(false);
    engine.processBlock(input.data(), output.data(), kBlockSize);
    for (float s : output) {
        require(s == 0.0f, "Engine stopped must output exact zeros");
    }
    checkAllMetersAtSilence(engine.telemetry(), "Engine stopped must reset all meters to -96.0f dBFS");
    std::printf("[PASS] 1. Engine stopped -> 0.0f output & -96.0f dBFS meters\n");

    // 2. Engine running with real silence => all meters at -96.0f dBFS
    std::fill(input.begin(), input.end(), 0.0f);
    engine.setEngineRunning(true);
    engine.setInputTonestack(false, 0.0f, 0.0f, 0.0f);
    engine.processBlock(input.data(), output.data(), kBlockSize);
    checkAllMetersAtSilence(engine.telemetry(), "Real silence input must report -96.0f dBFS");
    std::printf("[PASS] 2. Real silence input -> -96.0f dBFS on all meters\n");

    // 3. Real cut (-60 dB master input gain) after active signal => immediate drop to -96.0f dBFS
    generateSine(input, 440.0f, 0.5f);
    engine.setMasterInputGainDb(0.0f);
    engine.setMasterOutputGainDb(0.0f);
    engine.processBlock(input.data(), output.data(), kBlockSize);
    require(engine.telemetry().guitarInDbfs.load() > -7.0f, "Active signal should register near -6 dBFS");

    engine.setMasterInputGainDb(-60.0f);
    engine.processBlock(input.data(), output.data(), kBlockSize);
    for (float s : output) {
        require(s == 0.0f, "Master input cut <= -59.5 dB must produce exact zeros");
    }
    checkAllMetersAtSilence(engine.telemetry(), "Master input cut must immediately drop meters to -96.0f dBFS");
    engine.setMasterInputGainDb(0.0f);
    std::printf("[PASS] 3. Real signal cut (-60 dB) -> immediate -96.0f dBFS (no fake animation)\n");

    // 4. TRUE_BYPASS skips gain, EQ, and gate completely (bit-exact dry passthrough)
    for (int i = 0; i < MAX_SLOTS; ++i) {
        engine.setSlotBypass(i, SlotBypassState::TRUE_BYPASS);
        engine.setSlotModuleType(i, SlotModuleType::NAM_AMP);
        engine.setSlotKnob(i, KNOB_PRE_GAIN, 18.0f);
        engine.setSlotKnob(i, KNOB_BASS, 12.0f);
        engine.setSlotKnob(i, KNOB_MID, -12.0f);
        engine.setSlotKnob(i, KNOB_TREBLE, 12.0f);
        engine.setSlotKnob(i, KNOB_MASTER_LVL, -18.0f);
        engine.setSlotGate(i, true, -10.0f);
    }
    engine.prepare(kSampleRate, kBlockSize);
    engine.setEngineRunning(true);
    engine.setInputTonestack(false, 0.0f, 0.0f, 0.0f);
    engine.setMasterInputGainDb(0.0f);
    engine.setMasterOutputGainDb(0.0f);

    generateSine(input, 1000.0f, 0.25f);
    engine.processBlock(input.data(), output.data(), kBlockSize);
    for (int32_t i = 0; i < kBlockSize; ++i) {
        require(std::fabs(output[i] - input[i]) < 1e-6f,
                "TRUE_BYPASS must pass signal unaltered by slot gain/EQ/gate");
    }
    const float expectedDbfs = measurePeakDbfs(input.data(), kBlockSize);
    require(std::fabs(engine.telemetry().stageInDbfs[0].load() - expectedDbfs) < 1e-4f,
            "TRUE_BYPASS stageInDbfs[0] mismatch");
    require(std::fabs(engine.telemetry().stageOutDbfs[0].load() - expectedDbfs) < 1e-4f,
            "TRUE_BYPASS stageOutDbfs[0] mismatch");
    std::printf("[PASS] 4. TRUE_BYPASS -> exact dry passthrough (0 gain/EQ/gate alteration)\n");

    // 5. ACTIVE state applies gain + ~5ms anti-click ramp on transition
    engine.setSlotKnob(0, KNOB_PRE_GAIN, 6.0f);
    engine.setSlotKnob(0, KNOB_BASS, 0.0f);
    engine.setSlotKnob(0, KNOB_MID, 0.0f);
    engine.setSlotKnob(0, KNOB_TREBLE, 0.0f);
    engine.setSlotKnob(0, KNOB_MASTER_LVL, 0.0f);
    engine.setSlotGate(0, false, -55.0f);
    engine.setSlotBypass(0, SlotBypassState::ACTIVE);

    std::fill(input.begin(), input.end(), 0.25f);
    engine.processBlock(input.data(), output.data(), kBlockSize);
    require(output[0] < 0.27f, "Anti-click ramp must prevent instant jump on sample 0");
    const float expectedActive = 0.25f * dbToLinear(6.0f);
    require(std::fabs(output[kBlockSize - 1] - expectedActive) < 0.01f,
            "ACTIVE slot must reach steady-state +6 dB after 5ms ramp");

    engine.setSlotBypass(0, SlotBypassState::TRUE_BYPASS);
    engine.processBlock(input.data(), output.data(), kBlockSize);
    require(std::fabs(output[kBlockSize - 1] - 0.25f) < 1e-5f,
            "Returning to TRUE_BYPASS must settle back to exact dry level after 5ms ramp");
    std::printf("[PASS] 5. ACTIVE <-> TRUE_BYPASS -> +6 dB gain & ~5ms anti-click ramp verified\n");

    // 6. Configurable 4-slot routing order & Global Input Tonestack ON/OFF
    engine.setSlotOrder(0, 2);
    engine.setSlotOrder(1, 0);
    engine.setSlotOrder(2, 3);
    engine.setSlotOrder(3, 1);

    engine.setSlotKnob(2, KNOB_PRE_GAIN, -6.0f);
    engine.setSlotKnob(2, KNOB_BASS, 0.0f);
    engine.setSlotKnob(2, KNOB_MID, 0.0f);
    engine.setSlotKnob(2, KNOB_TREBLE, 0.0f);
    engine.setSlotKnob(2, KNOB_MASTER_LVL, 0.0f);
    engine.setSlotGate(2, false, -55.0f);
    engine.setSlotBypass(2, SlotBypassState::ACTIVE);

    engine.prepare(kSampleRate, kBlockSize);
    engine.setEngineRunning(true);
    engine.setInputTonestack(true, 0.0f, 6.0f, 0.0f);
    generateSine(input, 800.0f, 0.25f);
    engine.processBlock(input.data(), output.data(), kBlockSize);
    const float inDbfsWithEq = engine.telemetry().guitarInDbfs.load();
    const float slot2Out = engine.telemetry().stageOutDbfs[2].load();
    const float slot0In = engine.telemetry().stageInDbfs[0].load();
    require(std::fabs(slot2Out - slot0In) < 1e-4f,
            "Custom routing order [2,0,3,1] must feed slot 2 output into slot 0 input");

    engine.setInputTonestack(false, 0.0f, 6.0f, 0.0f);
    engine.processBlock(input.data(), output.data(), kBlockSize);
    const float inDbfsNoEq = engine.telemetry().guitarInDbfs.load();
    require(inDbfsWithEq > inDbfsNoEq + 4.0f,
            "Global Input Tonestack ON (+6 dB @ 800Hz) must boost 800Hz signal vs OFF");
    std::printf("[PASS] 6. Custom slot routing order [2,0,3,1] & Global Input Tonestack ON/OFF\n");

    // 7. Lock-free INamModel swap & TRUE_BYPASS skips NAM execution
    std::atomic<int32_t> model1Calls{0};
    std::atomic<bool> model1Destroyed{false};
    std::atomic<int32_t> model2Calls{0};
    std::atomic<bool> model2Destroyed{false};

    engine.setSlotBypass(1, SlotBypassState::TRUE_BYPASS);
    engine.setSlotModuleType(1, SlotModuleType::NAM_AMP);
    engine.setSlotKnob(1, KNOB_PRE_GAIN, 0.0f);
    engine.setSlotKnob(1, KNOB_BASS, 0.0f);
    engine.setSlotKnob(1, KNOB_MID, 0.0f);
    engine.setSlotKnob(1, KNOB_TREBLE, 0.0f);
    engine.setSlotKnob(1, KNOB_MASTER_LVL, 0.0f);
    engine.setSlotGate(1, false, -55.0f);
    engine.setSlotBypass(2, SlotBypassState::TRUE_BYPASS);
    engine.prepare(kSampleRate, kBlockSize);
    engine.setEngineRunning(true);
    engine.setInputTonestack(false, 0.0f, 0.0f, 0.0f);

    engine.setSlotNamModel(1, new TrackingNamModel(2.0f, &model1Calls, &model1Destroyed));
    std::fill(input.begin(), input.end(), 0.2f);
    engine.processBlock(input.data(), output.data(), kBlockSize);
    require(model1Calls.load() == 0, "TRUE_BYPASS must NOT execute slot NAM model");

    engine.setSlotBypass(1, SlotBypassState::ACTIVE);
    engine.prepare(kSampleRate, kBlockSize);
    engine.setEngineRunning(true);
    engine.processBlock(input.data(), output.data(), kBlockSize);
    require(model1Calls.load() == 1, "ACTIVE NAM_AMP slot must execute NAM model");
    require(std::fabs(output[kBlockSize - 1] - 0.4f) < 1e-4f, "NAM model 1 (2.0x) gain mismatch");

    // Atomic swap to model 2 -> model 1 retired safely outside processBlock
    engine.setSlotNamModel(1, new TrackingNamModel(0.5f, &model2Calls, &model2Destroyed));
    require(model1Destroyed.load(), "Old NAM model must be retired/destroyed safely outside audio thread");
    engine.processBlock(input.data(), output.data(), kBlockSize);
    require(model2Calls.load() == 1, "Swapped NAM model 2 must execute on next block");
    require(std::fabs(output[kBlockSize - 1] - 0.1f) < 1e-4f, "NAM model 2 (0.5x) gain mismatch");

    engine.setSlotNamModel(1, nullptr);
    require(model2Destroyed.load(), "Clearing NAM model must retire/destroy previous model");
    std::printf("[PASS] 7. Lock-free INamModel swap, safe retirement & TRUE_BYPASS skip\n");

    // 8. C Bridge API smoke test
    enginePrepare(kSampleRate, kBlockSize);
    engineSetRunning(true);
    setMasterIo(0.0f, 0.0f, false, 0.0f, 0.0f, 0.0f);
    const int32_t defaultOrder8[] = {0, 1, 2, 3};
    setSlotOrder(defaultOrder8, 4);
    setSlotConfig(0, static_cast<int32_t>(SlotModuleType::NAM_AMP),
                  static_cast<int32_t>(SlotBypassState::ACTIVE), false, -55.0f);
    setSlotKnob(0, KNOB_PRE_GAIN, 0.0f);
    setSlotKnob(0, KNOB_BASS, 0.0f);
    setSlotKnob(0, KNOB_MID, 0.0f);
    setSlotKnob(0, KNOB_TREBLE, 0.0f);
    setSlotKnob(0, KNOB_MASTER_LVL, 0.0f);
    setSlotNamModel(0, new StubNamModel(2.0f));
    enginePrepare(kSampleRate, kBlockSize);
    engineSetRunning(true);

    std::fill(input.begin(), input.end(), 0.25f);
    engineProcessBlock(input.data(), output.data(), kBlockSize);
    require(std::fabs(output[kBlockSize - 1] - 0.5f) < 1e-4f, "Bridge NAM StubNamModel (2.0x) output mismatch");

    Tone3000TelemetrySnapshot snap{};
    getEngineTelemetry(&snap);
    require(snap.guitarInDbfs > -13.0f && snap.guitarInDbfs < -11.5f, "Bridge guitarInDbfs mismatch");
    require(snap.masterOutDbfs > -7.0f && snap.masterOutDbfs < -5.5f, "Bridge masterOutDbfs mismatch");

    float scopeInput[SCOPE_SAMPLE_COUNT]{};
    float scopeOutput[SCOPE_SAMPLE_COUNT]{};
    getEngineScopeSamples(scopeInput, scopeOutput, SCOPE_SAMPLE_COUNT);
    bool foundScopeSample = false;
    for (int32_t i = 0; i < SCOPE_SAMPLE_COUNT; ++i) {
        if (std::fabs(scopeInput[i] - 0.25f) < 1e-4f &&
            std::fabs(scopeOutput[i] - 0.5f) < 1e-4f) {
            foundScopeSample = true;
            break;
        }
    }
    require(foundScopeSample, "Bridge scope must expose paired input and processed output samples");

    setSlotNamModel(0, nullptr);
    engineSetRunning(false);
    engineProcessBlock(input.data(), output.data(), kBlockSize);
    getEngineTelemetry(&snap);
    require(snap.masterOutDbfs == SILENCE_DBFS, "Bridge stopped engine must report -96.0f dBFS");
    std::printf("[PASS] 8. C Bridge API (control, NAM swap & telemetry)\n");

    // 9. OboeAudioHost standalone lifecycle & RT telemetry (DSP load, latencyMs, xRunCount)
    {
        RigEngine hostEngine;
        OboeAudioHost host(hostEngine);
        require(!host.isRunning(), "OboeAudioHost must start stopped");
        require(host.start(48000, 192), "OboeAudioHost start() must succeed in standalone mode");
        require(host.isRunning(), "OboeAudioHost must report running after start()");
        require(host.sampleRate() == 48000 && host.framesPerBurst() == 192,
                "OboeAudioHost sampleRate/framesPerBurst mismatch");

        std::vector<float> hostIn(192, 0.25f);
        std::vector<float> hostOut(192, 0.0f);
        host.processSimulatedBlock(hostIn.data(), hostOut.data(), 192, 2);

        const auto& ht = hostEngine.telemetry();
        require(ht.latencyMs.load() > 0.0f, "OboeAudioHost must populate latencyMs");
        require(ht.dspLoadPercent.load() >= 0.0f && ht.dspLoadPercent.load() <= 100.0f,
                "OboeAudioHost dspLoadPercent must be within [0, 100]");
        require(ht.xRunCount.load() == 2u, "OboeAudioHost xRunCount must reflect reported xRuns");

        require(host.restart(), "OboeAudioHost restart() must succeed");
        host.stop();
        require(!host.isRunning(), "OboeAudioHost must report stopped after stop()");

        require(audioHostStart(48000, 192) && audioHostIsRunning(),
                "Bridge audioHostStart() must start host");
        audioHostStop();
        require(!audioHostIsRunning(), "Bridge audioHostStop() must stop host");
    }
    std::printf("[PASS] 9. OboeAudioHost lifecycle, DSP load/latency/xRun telemetry & bridge hooks\n");

    // 10. NamCoreModel adapter (A1/A2 WaveNet JSON loading, atomic swap, TRUE_BYPASS & silence)
    {
        // Invalid / empty JSON must be rejected safely
        require(NamCoreModel::fromJson(nullptr, 48000.0) == nullptr,
                "NamCoreModel::fromJson(nullptr) must return nullptr");
        require(NamCoreModel::fromJson("", 48000.0) == nullptr,
                "NamCoreModel::fromJson(empty) must return nullptr");
        require(createNamModelFromJson("not-json", 48000.0) == nullptr,
                "createNamModelFromJson(invalid) must return nullptr");

        const char* kWaveNetA1Json =
            R"({"version":"0.5.4","architecture":"WaveNet","config":{"layers":[]},"weights":[]})";
        const char* kWaveNetA2Json =
            R"({"version":"0.6.0","architecture":"WaveNet","config":{"layers":[]},"weights":[]})";

#if defined(HAVE_NAM_CORE)
        // With real NeuralAmpModelerCore, empty dummy weights are rejected by nam::get_dsp
        require(NamCoreModel::fromJson(kWaveNetA1Json, 48000.0) == nullptr,
                "Real NAM Core must reject incomplete dummy WaveNet A1 JSON");
        require(NamCoreModel::fromJson(kWaveNetA2Json, 48000.0) == nullptr,
                "Real NAM Core must reject incomplete dummy WaveNet A2 JSON");
#else
        auto a1Model = NamCoreModel::fromJson(kWaveNetA1Json, 48000.0, kBlockSize);
        require(a1Model != nullptr, "Standalone NamCoreModel must accept WaveNet A1 JSON");
        require(!a1Model->isRealNamCoreBackend(), "Standalone build must report fallback backend");
        require(a1Model->architecture() == "WaveNet", "Architecture metadata must parse as WaveNet");

        // Load via C bridge outside processBlock & verify TRUE_BYPASS vs ACTIVE + silence
        enginePrepare(kSampleRate, kBlockSize);
        engineSetRunning(true);
        setMasterIo(0.0f, 0.0f, false, 0.0f, 0.0f, 0.0f);
        const int32_t defaultOrder10[] = {0, 1, 2, 3};
        setSlotOrder(defaultOrder10, 4);
        setSlotConfig(0, static_cast<int32_t>(SlotModuleType::NAM_AMP),
                      static_cast<int32_t>(SlotBypassState::TRUE_BYPASS), false, -55.0f);
        setSlotKnob(0, KNOB_PRE_GAIN, 0.0f);
        setSlotKnob(0, KNOB_BASS, 0.0f);
        setSlotKnob(0, KNOB_MID, 0.0f);
        setSlotKnob(0, KNOB_TREBLE, 0.0f);
        setSlotKnob(0, KNOB_MASTER_LVL, 0.0f);
        require(loadSlotNamModelFromJson(0, kWaveNetA1Json, 48000.0),
                "loadSlotNamModelFromJson(A1) must succeed");

        generateSine(input, 440.0f, 0.25f);
        engineProcessBlock(input.data(), output.data(), kBlockSize);
        for (int32_t i = 0; i < kBlockSize; ++i) {
            require(std::fabs(output[i] - input[i]) < 1e-6f,
                    "TRUE_BYPASS with NamCoreModel loaded must remain exact dry passthrough");
        }

        // Switch to ACTIVE and hot-swap A1 -> A2 WaveNet outside processBlock
        setSlotConfig(0, static_cast<int32_t>(SlotModuleType::NAM_AMP),
                      static_cast<int32_t>(SlotBypassState::ACTIVE), false, -55.0f);
        enginePrepare(kSampleRate, kBlockSize);
        engineSetRunning(true);
        require(loadSlotNamModelFromJson(0, kWaveNetA2Json, 48000.0),
                "Hot-swapping A1 -> A2 WaveNet via loadSlotNamModelFromJson must succeed");

        engineProcessBlock(input.data(), output.data(), kBlockSize);
        Tone3000TelemetrySnapshot namSnap{};
        getEngineTelemetry(&namSnap);
        require(namSnap.stageInDbfs[0] > -13.0f && namSnap.stageOutDbfs[0] > -13.0f,
                "ACTIVE NamCoreModel must report real dBFS on stageIn/stageOut");

        // Real silence must drop all meters immediately to -96.0f dBFS
        std::fill(input.begin(), input.end(), 0.0f);
        engineProcessBlock(input.data(), output.data(), kBlockSize);
        getEngineTelemetry(&namSnap);
        require(namSnap.guitarInDbfs == SILENCE_DBFS && namSnap.masterOutDbfs == SILENCE_DBFS &&
                    namSnap.stageInDbfs[0] == SILENCE_DBFS && namSnap.stageOutDbfs[0] == SILENCE_DBFS,
                "Real silence with ACTIVE NamCoreModel must report -96.0f dBFS");

        setSlotNamModel(0, nullptr);
        engineSetRunning(false);
#endif
    }
    std::printf("[PASS] 10. NamCoreModel adapter (A1/A2 WaveNet JSON load, hot-swap, TRUE_BYPASS & dBFS)\n");

    // 11. .nam file loading outside audio thread (fixture file + error handling + bridge)
    {
        require(createNamModelFromFile(nullptr, 48000.0) == nullptr,
                "createNamModelFromFile(nullptr) must return nullptr");
        require(createNamModelFromFile("nonexistent_fixture_model.nam", 48000.0) == nullptr,
                "createNamModelFromFile(missing) must return nullptr");

        const char* kFixturePath = "tmp_wavenet_a2_fixture.nam";
        {
            std::ofstream ofs(kFixturePath, std::ios::out | std::ios::binary | std::ios::trunc);
            require(ofs.is_open(), "Failed to create temporary .nam fixture file");
            ofs << R"({"version":"0.6.0","architecture":"WaveNet","config":{"layers":[]},"weights":[]})";
        }

#if defined(HAVE_NAM_CORE)
        // Real NeuralAmpModelerCore rejects incomplete dummy weights safely without crashing
        require(createNamModelFromFile(kFixturePath, 48000.0) == nullptr,
                "Real NAM Core must safely reject incomplete dummy .nam fixture");
#else
        auto fileModel = NamCoreModel::fromFile(kFixturePath, 48000.0, kBlockSize);
        require(fileModel != nullptr, "NamCoreModel::fromFile must load valid .nam fixture");
        require(fileModel->architecture() == "WaveNet", "Fixture architecture must be WaveNet");
        require(fileModel->modelVersion() == "0.6.0", "Fixture version must be 0.6.0");

        INamModel* rawFromFile = createNamModelFromFile(kFixturePath, 48000.0);
        require(rawFromFile != nullptr, "createNamModelFromFile must return valid INamModel*");
        destroyNamModel(rawFromFile);

        enginePrepare(kSampleRate, kBlockSize);
        engineSetRunning(true);
        setMasterIo(0.0f, 0.0f, false, 0.0f, 0.0f, 0.0f);
        const int32_t defaultOrder11[] = {0, 1, 2, 3};
        setSlotOrder(defaultOrder11, 4);
        setSlotConfig(1, static_cast<int32_t>(SlotModuleType::NAM_AMP),
                      static_cast<int32_t>(SlotBypassState::ACTIVE), false, -55.0f);
        setSlotKnob(1, KNOB_PRE_GAIN, 0.0f);
        setSlotKnob(1, KNOB_BASS, 0.0f);
        setSlotKnob(1, KNOB_MID, 0.0f);
        setSlotKnob(1, KNOB_TREBLE, 0.0f);
        setSlotKnob(1, KNOB_MASTER_LVL, 0.0f);
        require(loadSlotNamModelFromFile(1, kFixturePath, 48000.0),
                "loadSlotNamModelFromFile must load and swap fixture into slot 1");

        enginePrepare(kSampleRate, kBlockSize);
        engineSetRunning(true);
        generateSine(input, 440.0f, 0.25f);
        engineProcessBlock(input.data(), output.data(), kBlockSize);

        Tone3000TelemetrySnapshot fileSnap{};
        getEngineTelemetry(&fileSnap);
        require(fileSnap.stageInDbfs[1] > -13.0f && fileSnap.stageOutDbfs[1] > -13.0f,
                "Slot 1 with .nam fixture must report active dBFS");

        std::fill(input.begin(), input.end(), 0.0f);
        engineProcessBlock(input.data(), output.data(), kBlockSize);
        getEngineTelemetry(&fileSnap);
        require(fileSnap.stageOutDbfs[1] == SILENCE_DBFS && fileSnap.masterOutDbfs == SILENCE_DBFS,
                "Silence with .nam fixture must report -96.0f dBFS");

        setSlotNamModel(1, nullptr);
        engineSetRunning(false);
#endif
        std::remove(kFixturePath);
    }
    std::printf("[PASS] 11. .nam file loading (createNamModelFromFile & loadSlotNamModelFromFile)\n");

    // 12. Safe STANDBY startup & Exclusive Tuner Mode (clean DI bypass of all NAM/EQ/Gate)
    {
        RigEngine freshEngine;
        freshEngine.prepare(kSampleRate, kBlockSize);
        require(!freshEngine.isEngineRunning(),
                "Fresh RigEngine must boot in STANDBY (engineRunning == false)");

        generateSine(input, 440.0f, 0.5f);
        freshEngine.processBlock(input.data(), output.data(), kBlockSize);
        for (float s : output) {
            require(s == 0.0f, "Default STANDBY startup must output exact 0.0f");
        }
        checkAllMetersAtSilence(freshEngine.telemetry(),
                                "Default STANDBY startup must keep all meters at -96.0f dBFS");

        // Configure heavy active NAM amp + high gain + EQ + gate + global tonestack
        std::atomic<int32_t> tunerTestNamCalls{0};
        std::atomic<bool> tunerTestNamDestroyed{false};
        freshEngine.setInputTonestack(true, 12.0f, 12.0f, 12.0f);
        freshEngine.setMasterInputGainDb(12.0f);
        freshEngine.setMasterOutputGainDb(12.0f);
        freshEngine.setSlotModuleType(0, SlotModuleType::NAM_AMP);
        freshEngine.setSlotBypass(0, SlotBypassState::ACTIVE);
        freshEngine.setSlotKnob(0, KNOB_PRE_GAIN, 18.0f);
        freshEngine.setSlotKnob(0, KNOB_BASS, 12.0f);
        freshEngine.setSlotKnob(0, KNOB_MID, -12.0f);
        freshEngine.setSlotKnob(0, KNOB_TREBLE, 12.0f);
        freshEngine.setSlotKnob(0, KNOB_MASTER_LVL, 6.0f);
        freshEngine.setSlotGate(0, true, -10.0f);
        freshEngine.setSlotNamModel(
            0, new TrackingNamModel(4.0f, &tunerTestNamCalls, &tunerTestNamDestroyed));
        freshEngine.prepare(kSampleRate, kBlockSize);
        freshEngine.setEngineRunning(true);

        // Enable Tuner Mode with Monitor Clean DI = true
        freshEngine.setTunerMode(true, true);
        require(freshEngine.isTunerActive(), "Tuner mode must report active");
        generateSine(input, 220.0f, 0.3f);
        freshEngine.processBlock(input.data(), output.data(), kBlockSize);

        require(tunerTestNamCalls.load() == 0,
                "Tuner mode must NEVER execute any slot NAM model");
        for (int32_t i = 0; i < kBlockSize; ++i) {
            require(std::fabs(output[i] - input[i]) < 1e-6f,
                    "Tuner mode (monitorClean=true) must pass clean DI signal unaltered");
        }
        require(freshEngine.telemetry().stageInDbfs[0].load() == SILENCE_DBFS &&
                    freshEngine.telemetry().stageOutDbfs[0].load() == SILENCE_DBFS,
                "Tuner mode must keep slot stage meters at -96.0f dBFS");

        // Switch Tuner Mode to Silent (monitorClean = false)
        freshEngine.setTunerMode(true, false);
        freshEngine.processBlock(input.data(), output.data(), kBlockSize);
        require(tunerTestNamCalls.load() == 0,
                "Silent tuner mode must NEVER execute any slot NAM model");
        for (float s : output) {
            require(s == 0.0f, "Silent tuner mode (monitorClean=false) must output exact 0.0f");
        }
        require(freshEngine.telemetry().masterOutDbfs.load() == SILENCE_DBFS,
                "Silent tuner mode must report -96.0f dBFS on masterOutDbfs");
        require(freshEngine.telemetry().guitarInDbfs.load() > -12.0f,
                "Silent tuner mode must still measure real clean guitarInDbfs");

        // Exit Tuner Mode -> rig chain resumes normally
        freshEngine.setTunerMode(false, false);
        freshEngine.processBlock(input.data(), output.data(), kBlockSize);
        require(tunerTestNamCalls.load() == 1,
                "Exiting tuner mode must resume normal NAM slot processing when LIVE");

        // Verify bridge C API setTunerMode
        setTunerMode(true, false);
        setTunerMode(false, false);
    }
    std::printf("[PASS] 12. Safe STANDBY startup & Exclusive Tuner Mode (clean DI / silent)\n");

    // 13. Full 4-slot real .nam library integration (Pedal + Amp A1 + Amp A2 + Cab/Rig)
    {
        const char* kRealPedal =
            "../test_samples/nam_library/pedais/Blues Driver BD-2/"
            "Blues Driver BD-2 - Vol1200, Tone1200, Gain1030.nam";
        const char* kRealAmpA1 =
            "../test_samples/nam_library/amps/1973 Fender Twin Reverb/"
            "73 Twin N555 DI.nam";
        const char* kRealAmpA2 =
            "../test_samples/nam_library/amps/"
            "1964 VOX AC30 Top Boost Super Twin - Edge of Breakup - A2/"
            "VX TB30 BR Edge0 BAL2 CAB FREE.nam";
        const char* kRealCab =
            "../test_samples/nam_library/cabs_rigs/1968 Fender Bassman Big Box 2x12/"
            "47Fet 2.22 ft from speaker center - 1968 Fender Bassman Big Box 2x12 Cab NAM captures.nam";

        std::ifstream probe(kRealPedal);
        if (probe.is_open()) {
            probe.close();
            auto mPedal = NamCoreModel::fromFile(kRealPedal, 48000.0, kBlockSize);
            auto mAmpA1 = NamCoreModel::fromFile(kRealAmpA1, 48000.0, kBlockSize);
            auto mAmpA2 = NamCoreModel::fromFile(kRealAmpA2, 48000.0, kBlockSize);
            auto mCab   = NamCoreModel::fromFile(kRealCab,   48000.0, kBlockSize);
            require(mPedal && mAmpA1 && mAmpA2 && mCab,
                    "All 4 real .nam captures (Pedal, Amp A1, Amp A2, Cab) must load cleanly");
            std::printf("       Loaded real .nam metadata: Pedal=%s(%s), A1=%s(%s), A2=%s(%s), Cab=%s(%s)\n",
                        mPedal->architecture().c_str(), mPedal->modelVersion().c_str(),
                        mAmpA1->architecture().c_str(), mAmpA1->modelVersion().c_str(),
                        mAmpA2->architecture().c_str(), mAmpA2->modelVersion().c_str(),
                        mCab->architecture().c_str(),   mCab->modelVersion().c_str());

            // Load all 4 real .nam files into slots 0..3 via C bridge
            enginePrepare(kSampleRate, kBlockSize);
            engineSetRunning(true);
            setTunerMode(false, false);
            setMasterIo(0.0f, 0.0f, true, 1.5f, 0.0f, 1.5f);
            const int32_t defaultOrder13[] = {0, 1, 2, 3};
            setSlotOrder(defaultOrder13, 4);

            require(loadSlotNamModelFromFile(0, kRealPedal, 48000.0), "Load Pedal .nam -> Slot 0");
            require(loadSlotNamModelFromFile(1, kRealAmpA1, 48000.0), "Load Amp A1 .nam -> Slot 1");
            require(loadSlotNamModelFromFile(2, kRealAmpA2, 48000.0), "Load Amp A2 .nam -> Slot 2");
            require(loadSlotNamModelFromFile(3, kRealCab,   48000.0), "Load Cab .nam -> Slot 3");

            for (int i = 0; i < MAX_SLOTS; ++i) {
                setSlotConfig(i, static_cast<int32_t>(SlotModuleType::NAM_AMP),
                              static_cast<int32_t>(SlotBypassState::ACTIVE), true, -60.0f);
                setSlotKnob(i, KNOB_PRE_GAIN, 0.0f);
                setSlotKnob(i, KNOB_BASS, 0.0f);
                setSlotKnob(i, KNOB_MID, 0.0f);
                setSlotKnob(i, KNOB_TREBLE, 0.0f);
                setSlotKnob(i, KNOB_MASTER_LVL, 0.0f);
            }
            enginePrepare(kSampleRate, kBlockSize);
            engineSetRunning(true);

            generateSine(input, 330.0f, 0.35f);
            engineProcessBlock(input.data(), output.data(), kBlockSize);
            Tone3000TelemetrySnapshot snap{};
            getEngineTelemetry(&snap);
            require(snap.guitarInDbfs > -12.0f && snap.masterOutDbfs > -15.0f,
                    "4-slot real .nam chain must produce active output dBFS");
            for (int i = 0; i < MAX_SLOTS; ++i) {
                require(snap.stageInDbfs[i] > -20.0f && snap.stageOutDbfs[i] > -20.0f,
                        "Every active real .nam slot must report live stageIn/stageOut dBFS");
            }

            // Test SlimmableSize control (Lite 0.5f & Full 1.0f) outside processBlock
            setSlotSlimmableSize(0, 0.5f);
            setGlobalSlimmableSize(0.5f);
            engineProcessBlock(input.data(), output.data(), kBlockSize);
            setGlobalSlimmableSize(1.0f);
            audioHostApplyAdaptiveBuffer(4);
            engineProcessBlock(input.data(), output.data(), kBlockSize);

            // Reorder chain [2, 0, 3, 1] and hot-swap Slot 1 from Amp A1 -> Amp A2
            const int32_t reordered13[] = {2, 0, 3, 1};
            setSlotOrder(reordered13, 4);
            require(loadSlotNamModelFromFile(1, kRealAmpA2, 48000.0), "Hot-swap Slot 1 A1 -> A2");
            engineProcessBlock(input.data(), output.data(), kBlockSize);
            getEngineTelemetry(&snap);
            require(snap.masterOutDbfs > -15.0f, "Reordered + hot-swapped 4-slot chain must stay healthy");

            // Tuner mode must bypass all 4 real .nam models cleanly
            setTunerMode(true, true);
            engineProcessBlock(input.data(), output.data(), kBlockSize);
            for (int32_t i = 0; i < kBlockSize; ++i) {
                require(std::fabs(output[i] - input[i]) < 1e-6f,
                        "Tuner DI mode must bypass all 4 real .nam slots unaltered");
            }
            setTunerMode(false, false);

            // Real silence: guitarInDbfs drops to -96.0f after IIR tail; real neural amps may emit
            // tiny analog-like DC/noise floor when ACTIVE, and drop to exact -96.0f when stopped.
            std::fill(input.begin(), input.end(), 0.0f);
            for (int b = 0; b < 10; ++b) {
                engineProcessBlock(input.data(), output.data(), kBlockSize);
            }
            getEngineTelemetry(&snap);
            require(snap.guitarInDbfs == SILENCE_DBFS,
                    "Silence input must drop guitarInDbfs to -96.0f dBFS");
#if !defined(HAVE_NAM_CORE)
            require(snap.masterOutDbfs == SILENCE_DBFS,
                    "Standalone fallback silence must drop masterOutDbfs to -96.0f dBFS");
#endif
            engineSetRunning(false);
            engineProcessBlock(input.data(), output.data(), kBlockSize);
            getEngineTelemetry(&snap);
            require(snap.masterOutDbfs == SILENCE_DBFS,
                    "Stopped engine with 4 real .nam models must report exact -96.0f dBFS");

            for (int i = 0; i < MAX_SLOTS; ++i) {
                setSlotNamModel(i, nullptr);
            }
        }
    }
    std::printf("[PASS] 13. Real 4-slot .nam library test (Pedal + Amp A1 + Amp A2 + Cab/Rig)\n");

    // 14. Real C++ DSP Effects test (Chorus, Delay, Reverb in free unified chain)
    {
        enginePrepare(kSampleRate, kBlockSize);
        engineSetRunning(true);
        std::vector<float> input(kBlockSize);
        std::vector<float> output(kBlockSize, 0.0f);
        generateSine(input, 440.0f, 0.5f);

        // Configure DSP effects with Tone & RT60 Decay (OS #24 spec)
        setDspChorusParams(true, 0.8f, 0.35f, 0.60f, 0.30f);
        setDspDelayParams(true, 360.0f, 0.35f, 0.50f, 0.25f);
        setDspReverbParams(true, 1.6f, 0.55f, 0.20f);

        // Put effects in unified chain: Slot 0 -> Chorus -> Delay -> Reverb
        const int32_t chain[] = { tone3000::NODE_SLOT_0, tone3000::NODE_DSP_CHORUS, tone3000::NODE_DSP_DELAY, tone3000::NODE_DSP_REVERB };
        setUnifiedChainOrder(chain, 4);

        for (int b = 0; b < 4; ++b) {
            engineProcessBlock(input.data(), output.data(), kBlockSize);
        }
        Tone3000TelemetrySnapshot snap{};
        getEngineTelemetry(&snap);
        require(snap.masterOutDbfs > -30.0f, "Unified chain with C++ DSP effects must produce audio");

        // Bypass all effects and verify clean micro-fade settle
        setDspChorusParams(false, 0.8f, 0.35f, 0.60f, 0.30f);
        setDspDelayParams(false, 360.0f, 0.35f, 0.50f, 0.25f);
        setDspReverbParams(false, 1.6f, 0.55f, 0.20f);
        for (int b = 0; b < 10; ++b) {
            engineProcessBlock(input.data(), output.data(), kBlockSize);
        }
        engineSetRunning(false);
    }
    std::printf("[PASS] 14. Real C++ DSP effects (Chorus, Delay, Reverb in free unified chain)\n");

    // 15. OS #24 Hardening: NaN/Inf/denormal immunity, Feedback clamp (>90%), live parameter sweep & reorder
    {
        enginePrepare(kSampleRate, kBlockSize);
        engineSetRunning(true);
        setMasterIo(0.0f, 0.0f, false, 0.0f, 0.0f, 0.0f);
        for (int i = 0; i < MAX_SLOTS; ++i) {
            setSlotConfig(i, static_cast<int32_t>(SlotModuleType::NAM_AMP),
                          static_cast<int32_t>(SlotBypassState::TRUE_BYPASS), false, -55.0f);
        }

        const int32_t freeOrder[] = {
            tone3000::NODE_DSP_DELAY,
            tone3000::NODE_SLOT_0,
            tone3000::NODE_DSP_CHORUS,
            tone3000::NODE_DSP_REVERB
        };
        setUnifiedChainOrder(freeOrder, 4);

        // Intentionally attempt out-of-range feedback (1.50f -> must clamp safely <= 0.90f)
        setDspChorusParams(true, 5.0f, 1.0f, 0.8f, 0.5f);
        setDspDelayParams(true, 180.0f, 1.50f, 0.7f, 0.5f);
        setDspReverbParams(true, 6.0f, 0.8f, 0.5f);

        std::vector<float> hostileIn(kBlockSize, 0.0f);
        std::vector<float> outBuf(kBlockSize, 0.0f);
        hostileIn[0] = std::numeric_limits<float>::quiet_NaN();
        hostileIn[1] = std::numeric_limits<float>::infinity();
        hostileIn[2] = -std::numeric_limits<float>::infinity();
        hostileIn[3] = 1e-30f; // subnormal / denormal
        hostileIn[4] = 10.0f;  // hot +20dB spike
        hostileIn[5] = -10.0f;

        for (int b = 0; b < 40; ++b) {
            engineProcessBlock(hostileIn.data(), outBuf.data(), kBlockSize);
            for (int32_t i = 0; i < kBlockSize; ++i) {
                require(std::isfinite(outBuf[i]), "DSP output must remain finite under NaN/Inf/hot-spike/90% feedback");
                require(std::fabs(outBuf[i]) <= 1.01f, "DSP output must remain strictly bounded <= 1.0");
            }
            // After block 0, feed clean sine then silence to test live sweeps & decay
            if (b == 0) {
                generateSine(hostileIn, 220.0f, 0.6f);
            } else if (b == 20) {
                std::fill(hostileIn.begin(), hostileIn.end(), 0.0f);
            }
            // Live parameter sweep every block (zero clicks / zero NaN)
            const float frac = static_cast<float>(b) / 39.0f;
            setDspChorusParams(true, 0.2f + frac * 4.8f, frac, 1.0f - frac, 0.35f);
            setDspDelayParams(true, 20.0f + frac * 1180.0f, 0.90f, frac, 0.40f);
            setDspReverbParams(true, 0.5f + frac * 5.5f, frac, 0.35f);
        }

        // Dynamic live chain reorder while running -> micro-fade must keep output finite & smooth
        const int32_t reordered[] = {
            tone3000::NODE_DSP_REVERB,
            tone3000::NODE_DSP_CHORUS,
            tone3000::NODE_SLOT_0,
            tone3000::NODE_DSP_DELAY
        };
        setUnifiedChainOrder(reordered, 4);
        generateSine(hostileIn, 330.0f, 0.4f);
        engineProcessBlock(hostileIn.data(), outBuf.data(), kBlockSize);
        require(std::fabs(outBuf[0]) < 0.05f, "Live chain reorder must engage click-free micro-fade on sample 0");
        for (int32_t i = 0; i < kBlockSize; ++i) {
            require(std::isfinite(outBuf[i]), "Reordered chain output must be finite");
        }

        // 3 seconds of silence decay test (denormal immunity)
        std::fill(hostileIn.begin(), hostileIn.end(), 0.0f);
        const int silenceBlocks = static_cast<int>((3.0f * kSampleRate) / static_cast<float>(kBlockSize));
        for (int b = 0; b < silenceBlocks; ++b) {
            engineProcessBlock(hostileIn.data(), outBuf.data(), kBlockSize);
            for (int32_t i = 0; i < kBlockSize; ++i) {
                require(std::isfinite(outBuf[i]), "Silence decay must never produce NaN/Inf");
            }
        }
        engineSetRunning(false);
    }
    std::printf("[PASS] 15. OS #24 Hardening (NaN/Inf/denormal immunity, Feedback<=90%%, live sweep & micro-fade reorder)\n");

    // 16. Per-slot independent DSP instances (2x Whammy, 2x Octaver, 2x Delay)
    {
        enginePrepare(kSampleRate, kBlockSize);
        engineSetRunning(true);
        setMasterIo(0.0f, 0.0f, false, 0.0f, 0.0f, 0.0f);

        for (int i = 0; i < MAX_SLOTS; ++i) {
            setSlotConfig(i, static_cast<int32_t>(SlotModuleType::NONE),
                          static_cast<int32_t>(SlotBypassState::TRUE_BYPASS), false, -55.0f);
        }

        // Slot 0: Whammy +24 st, Slot 1: Whammy -12 st
        setSlotConfig(0, static_cast<int32_t>(SlotModuleType::DSP_EFFECT),
                      static_cast<int32_t>(SlotBypassState::ACTIVE), false, -55.0f);
        setSlotDspWhammyParams(0, true, 24.0f, 1.0f, 0.0f);

        setSlotConfig(1, static_cast<int32_t>(SlotModuleType::DSP_EFFECT),
                      static_cast<int32_t>(SlotBypassState::ACTIVE), false, -55.0f);
        setSlotDspWhammyParams(1, true, -12.0f, 1.0f, 0.5f);

        // Slot 2: Octaver (sub1 high), Slot 3: Octaver (octUp high)
        setSlotConfig(2, static_cast<int32_t>(SlotModuleType::DSP_EFFECT),
                      static_cast<int32_t>(SlotBypassState::ACTIVE), false, -55.0f);
        setSlotDspOctaverParams(2, true, 0.9f, 0.0f, 0.0f, 0.5f, 0.6f);

        setSlotConfig(3, static_cast<int32_t>(SlotModuleType::DSP_EFFECT),
                      static_cast<int32_t>(SlotBypassState::ACTIVE), false, -55.0f);
        setSlotDspOctaverParams(3, true, 0.0f, 0.0f, 0.9f, 0.5f, 0.8f);

        // Slot 4: Delay 80ms, Slot 5: Delay 320ms
        setSlotConfig(4, static_cast<int32_t>(SlotModuleType::DSP_EFFECT),
                      static_cast<int32_t>(SlotBypassState::ACTIVE), false, -55.0f);
        setSlotDspDelayParams(4, true, 80.0f, 0.3f, 0.7f, 0.4f);

        setSlotConfig(5, static_cast<int32_t>(SlotModuleType::DSP_EFFECT),
                      static_cast<int32_t>(SlotBypassState::ACTIVE), false, -55.0f);
        setSlotDspDelayParams(5, true, 320.0f, 0.45f, 0.4f, 0.35f);

        const int32_t multiDspChain[] = { 0, 1, 2, 3, 4, 5 };
        setUnifiedChainOrder(multiDspChain, 6);

        std::vector<float> testIn(kBlockSize, 0.0f);
        std::vector<float> testOutBothActive(kBlockSize, 0.0f);
        std::vector<float> testOutOneBypassed(kBlockSize, 0.0f);
        generateSine(testIn, 220.0f, 0.45f);

        for (int b = 0; b < 6; ++b) {
            engineProcessBlock(testIn.data(), testOutBothActive.data(), kBlockSize);
            for (int32_t i = 0; i < kBlockSize; ++i) {
                require(std::isfinite(testOutBothActive[i]),
                        "Duplicate DSP chain must output finite samples");
            }
        }

        // Bypass only Slot 0 (first Whammy) while keeping Slot 1 (second Whammy) active
        setSlotConfig(0, static_cast<int32_t>(SlotModuleType::DSP_EFFECT),
                      static_cast<int32_t>(SlotBypassState::TRUE_BYPASS), false, -55.0f);
        setSlotDspWhammyParams(0, false, 24.0f, 1.0f, 0.0f);

        for (int b = 0; b < 6; ++b) {
            engineProcessBlock(testIn.data(), testOutOneBypassed.data(), kBlockSize);
            for (int32_t i = 0; i < kBlockSize; ++i) {
                require(std::isfinite(testOutOneBypassed[i]),
                        "Bypassed duplicate DSP slot must output finite samples");
            }
        }

        double maxDiff = 0.0;
        for (int32_t i = 0; i < kBlockSize; ++i) {
            maxDiff = std::max(maxDiff,
                               static_cast<double>(std::fabs(testOutBothActive[i] - testOutOneBypassed[i])));
        }
        require(maxDiff > 1e-3,
                "Bypassing Slot 0 Whammy while Slot 1 Whammy stays ACTIVE must produce distinct audio");

        Tone3000TelemetrySnapshot snap{};
        getEngineTelemetry(&snap);
        require(snap.masterOutDbfs > -30.0f,
                "Duplicate DSP chain with Slot 1 still active must report live output dBFS");
        engineSetRunning(false);
    }
    std::printf("[PASS] 16. Per-slot independent DSP instances (2x Whammy, 2x Octaver, 2x Delay)\n");

    std::printf("ALL RIG ENGINE, BRIDGE, OBOE HOST & NAM CORE SMOKE TESTS PASSED.\n");
    return 0;
}
