#include "bridge.h"

#if defined(__ANDROID__)
#include <jni.h>

extern "C" {

JNIEXPORT void JNICALL
Java_com_tone3000_nam_NativeRigBridge_prepare(
    JNIEnv* env, jobject thiz, jfloat sampleRate, jint maxBlockSize) {
    (void)env;
    (void)thiz;
    enginePrepare(static_cast<float>(sampleRate), static_cast<int32_t>(maxBlockSize));
}

JNIEXPORT void JNICALL
Java_com_tone3000_nam_NativeRigBridge_setRunning(
    JNIEnv* env, jobject thiz, jboolean running) {
    (void)env;
    (void)thiz;
    engineSetRunning(running == JNI_TRUE);
}

JNIEXPORT void JNICALL
Java_com_tone3000_nam_NativeRigBridge_setTunerMode(
    JNIEnv* env, jobject thiz, jboolean enabled, jboolean monitorCleanSignal) {
    (void)env;
    (void)thiz;
    setTunerMode(enabled == JNI_TRUE, monitorCleanSignal == JNI_TRUE);
}

JNIEXPORT jboolean JNICALL
Java_com_tone3000_nam_NativeRigBridge_startAudioHost(
    JNIEnv* env, jobject thiz, jint preferredSampleRate, jint preferredFramesPerBurst) {
    (void)env;
    (void)thiz;
    return audioHostStart(
        static_cast<int32_t>(preferredSampleRate),
        static_cast<int32_t>(preferredFramesPerBurst)) ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT void JNICALL
Java_com_tone3000_nam_NativeRigBridge_stopAudioHost(
    JNIEnv* env, jobject thiz) {
    (void)env;
    (void)thiz;
    audioHostStop();
}

JNIEXPORT jboolean JNICALL
Java_com_tone3000_nam_NativeRigBridge_isAudioHostRunning(
    JNIEnv* env, jobject thiz) {
    (void)env;
    (void)thiz;
    return audioHostIsRunning() ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT void JNICALL
Java_com_tone3000_nam_NativeRigBridge_applyAdaptiveBuffer(
    JNIEnv* env, jobject thiz, jint activeNamSlots) {
    (void)env;
    (void)thiz;
    audioHostApplyAdaptiveBuffer(static_cast<int32_t>(activeNamSlots));
}

JNIEXPORT void JNICALL
Java_com_tone3000_nam_NativeRigBridge_setSlotSlimmableSize(
    JNIEnv* env, jobject thiz, jint slotIdx, jfloat size) {
    (void)env;
    (void)thiz;
    setSlotSlimmableSize(static_cast<int32_t>(slotIdx), static_cast<float>(size));
}

JNIEXPORT void JNICALL
Java_com_tone3000_nam_NativeRigBridge_setGlobalSlimmableSize(
    JNIEnv* env, jobject thiz, jfloat size) {
    (void)env;
    (void)thiz;
    setGlobalSlimmableSize(static_cast<float>(size));
}

JNIEXPORT void JNICALL
Java_com_tone3000_nam_NativeRigBridge_setMasterIo(
    JNIEnv* env, jobject thiz,
    jfloat inputGainDb, jfloat outputGainDb,
    jboolean eqEnabled, jfloat lowDb, jfloat midDb, jfloat highDb) {
    (void)env;
    (void)thiz;
    setMasterIo(
        static_cast<float>(inputGainDb),
        static_cast<float>(outputGainDb),
        eqEnabled == JNI_TRUE,
        static_cast<float>(lowDb),
        static_cast<float>(midDb),
        static_cast<float>(highDb));
}

JNIEXPORT void JNICALL
Java_com_tone3000_nam_NativeRigBridge_setInputGate(
    JNIEnv* env, jobject thiz,
    jboolean enabled, jfloat thresholdDb) {
    (void)env;
    (void)thiz;
    setInputGate(enabled == JNI_TRUE, static_cast<float>(thresholdDb));
}

JNIEXPORT void JNICALL
Java_com_tone3000_nam_NativeRigBridge_setSlotConfig(
    JNIEnv* env, jobject thiz,
    jint slotIdx, jint moduleType, jint bypassState,
    jboolean gateEnabled, jfloat gateThreshDb) {
    (void)env;
    (void)thiz;
    setSlotConfig(
        static_cast<int32_t>(slotIdx),
        static_cast<int32_t>(moduleType),
        static_cast<int32_t>(bypassState),
        gateEnabled == JNI_TRUE,
        static_cast<float>(gateThreshDb));
}

JNIEXPORT void JNICALL
Java_com_tone3000_nam_NativeRigBridge_setSlotEqEnabled(
    JNIEnv* env, jobject thiz,
    jint slotIdx, jboolean enabled) {
    (void)env;
    (void)thiz;
    setSlotEqEnabled(static_cast<int32_t>(slotIdx), enabled == JNI_TRUE);
}

JNIEXPORT void JNICALL
Java_com_tone3000_nam_NativeRigBridge_setSlotKnob(
    JNIEnv* env, jobject thiz, jint slotIdx, jint knobIdx, jfloat valueDb) {
    (void)env;
    (void)thiz;
    setSlotKnob(
        static_cast<int32_t>(slotIdx),
        static_cast<int32_t>(knobIdx),
        static_cast<float>(valueDb));
}

JNIEXPORT void JNICALL
Java_com_tone3000_nam_NativeRigBridge_setSlotOrder(
    JNIEnv* env, jobject thiz, jintArray order) {
    (void)thiz;
    if (!env || !order) return;
    const jsize len = env->GetArrayLength(order);
    if (len <= 0) return;
    jint* elements = env->GetIntArrayElements(order, nullptr);
    if (!elements) return;
    setSlotOrder(reinterpret_cast<const int32_t*>(elements), static_cast<int32_t>(len));
    env->ReleaseIntArrayElements(order, elements, JNI_ABORT);
}

JNIEXPORT void JNICALL
Java_com_tone3000_nam_NativeRigBridge_setUnifiedChainOrder(
    JNIEnv* env, jobject thiz, jintArray nodeIds) {
    (void)thiz;
    if (!env || !nodeIds) return;
    const jsize len = env->GetArrayLength(nodeIds);
    if (len <= 0) return;
    jint* elements = env->GetIntArrayElements(nodeIds, nullptr);
    if (!elements) return;
    setUnifiedChainOrder(reinterpret_cast<const int32_t*>(elements), static_cast<int32_t>(len));
    env->ReleaseIntArrayElements(nodeIds, elements, JNI_ABORT);
}

JNIEXPORT void JNICALL
Java_com_tone3000_nam_NativeRigBridge_setDspChorusParams(
    JNIEnv* env, jobject thiz, jboolean enabled, jfloat rateHz, jfloat depth, jfloat tone, jfloat mix) {
    (void)env;
    (void)thiz;
    setDspChorusParams(enabled == JNI_TRUE, static_cast<float>(rateHz),
                       static_cast<float>(depth), static_cast<float>(tone), static_cast<float>(mix));
}

JNIEXPORT void JNICALL
Java_com_tone3000_nam_NativeRigBridge_setDspDelayParams(
    JNIEnv* env, jobject thiz, jboolean enabled, jfloat timeMs, jfloat feedback, jfloat tone, jfloat mix) {
    (void)env;
    (void)thiz;
    setDspDelayParams(enabled == JNI_TRUE, static_cast<float>(timeMs),
                      static_cast<float>(feedback), static_cast<float>(tone), static_cast<float>(mix));
}

JNIEXPORT void JNICALL
Java_com_tone3000_nam_NativeRigBridge_setDspReverbParams(
    JNIEnv* env, jobject thiz, jboolean enabled, jfloat decaySec, jfloat tone, jfloat mix) {
    (void)env;
    (void)thiz;
    setDspReverbParams(enabled == JNI_TRUE, static_cast<float>(decaySec),
                       static_cast<float>(tone), static_cast<float>(mix));
}

JNIEXPORT void JNICALL
Java_com_tone3000_nam_NativeRigBridge_setDspCompressorParams(
    JNIEnv* env, jobject thiz, jboolean enabled, jfloat thresholdDb, jfloat ratio,
    jfloat attackMs, jfloat releaseMs, jfloat makeupDb, jfloat kneeDb, jfloat mix) {
    (void)env;
    (void)thiz;
    setDspCompressorParams(
        enabled == JNI_TRUE,
        static_cast<float>(thresholdDb), static_cast<float>(ratio),
        static_cast<float>(attackMs), static_cast<float>(releaseMs),
        static_cast<float>(makeupDb), static_cast<float>(kneeDb),
        static_cast<float>(mix));
}

JNIEXPORT void JNICALL
Java_com_tone3000_nam_NativeRigBridge_setDspWhammyParams(
    JNIEnv* env, jobject thiz, jboolean enabled, jfloat semitones, jfloat pedal, jfloat dryMix) {
    (void)env;
    (void)thiz;
    setDspWhammyParams(enabled == JNI_TRUE, static_cast<float>(semitones),
                       static_cast<float>(pedal), static_cast<float>(dryMix));
}

JNIEXPORT void JNICALL
Java_com_tone3000_nam_NativeRigBridge_setDspOctaverParams(
    JNIEnv* env, jobject thiz, jboolean enabled, jfloat sub1, jfloat sub2,
    jfloat octUp, jfloat dry, jfloat tone) {
    (void)env;
    (void)thiz;
    setDspOctaverParams(enabled == JNI_TRUE, static_cast<float>(sub1), static_cast<float>(sub2),
                        static_cast<float>(octUp), static_cast<float>(dry), static_cast<float>(tone));
}

JNIEXPORT void JNICALL
Java_com_tone3000_nam_NativeRigBridge_setSlotDspChorusParams(
    JNIEnv* env, jobject thiz, jint slotIdx, jboolean enabled, jfloat rateHz,
    jfloat depth, jfloat tone, jfloat mix) {
    (void)env;
    (void)thiz;
    setSlotDspChorusParams(static_cast<int32_t>(slotIdx), enabled == JNI_TRUE,
                           static_cast<float>(rateHz), static_cast<float>(depth),
                           static_cast<float>(tone), static_cast<float>(mix));
}

JNIEXPORT void JNICALL
Java_com_tone3000_nam_NativeRigBridge_setSlotDspDelayParams(
    JNIEnv* env, jobject thiz, jint slotIdx, jboolean enabled, jfloat timeMs,
    jfloat feedback, jfloat tone, jfloat mix) {
    (void)env;
    (void)thiz;
    setSlotDspDelayParams(static_cast<int32_t>(slotIdx), enabled == JNI_TRUE,
                          static_cast<float>(timeMs), static_cast<float>(feedback),
                          static_cast<float>(tone), static_cast<float>(mix));
}

JNIEXPORT void JNICALL
Java_com_tone3000_nam_NativeRigBridge_setSlotDspReverbParams(
    JNIEnv* env, jobject thiz, jint slotIdx, jboolean enabled, jfloat decaySec,
    jfloat tone, jfloat mix) {
    (void)env;
    (void)thiz;
    setSlotDspReverbParams(static_cast<int32_t>(slotIdx), enabled == JNI_TRUE,
                           static_cast<float>(decaySec), static_cast<float>(tone),
                           static_cast<float>(mix));
}

JNIEXPORT void JNICALL
Java_com_tone3000_nam_NativeRigBridge_setSlotDspCompressorParams(
    JNIEnv* env, jobject thiz, jint slotIdx, jboolean enabled, jfloat thresholdDb,
    jfloat ratio, jfloat attackMs, jfloat releaseMs, jfloat makeupDb,
    jfloat kneeDb, jfloat mix) {
    (void)env;
    (void)thiz;
    setSlotDspCompressorParams(
        static_cast<int32_t>(slotIdx), enabled == JNI_TRUE,
        static_cast<float>(thresholdDb), static_cast<float>(ratio),
        static_cast<float>(attackMs), static_cast<float>(releaseMs),
        static_cast<float>(makeupDb), static_cast<float>(kneeDb),
        static_cast<float>(mix));
}

JNIEXPORT void JNICALL
Java_com_tone3000_nam_NativeRigBridge_setSlotDspWhammyParams(
    JNIEnv* env, jobject thiz, jint slotIdx, jboolean enabled, jfloat semitones,
    jfloat pedal, jfloat dryMix) {
    (void)env;
    (void)thiz;
    setSlotDspWhammyParams(static_cast<int32_t>(slotIdx), enabled == JNI_TRUE,
                           static_cast<float>(semitones), static_cast<float>(pedal),
                           static_cast<float>(dryMix));
}

JNIEXPORT void JNICALL
Java_com_tone3000_nam_NativeRigBridge_setSlotDspOctaverParams(
    JNIEnv* env, jobject thiz, jint slotIdx, jboolean enabled, jfloat sub1,
    jfloat sub2, jfloat octUp, jfloat dry, jfloat tone) {
    (void)env;
    (void)thiz;
    setSlotDspOctaverParams(static_cast<int32_t>(slotIdx), enabled == JNI_TRUE,
                            static_cast<float>(sub1), static_cast<float>(sub2),
                            static_cast<float>(octUp), static_cast<float>(dry),
                            static_cast<float>(tone));
}

JNIEXPORT jboolean JNICALL
Java_com_tone3000_nam_NativeRigBridge_loadSlotNamFromFile(
    JNIEnv* env, jobject thiz, jint slotIdx, jstring filePath, jdouble sampleRate) {
    (void)thiz;
    if (!env || !filePath) return JNI_FALSE;
    const char* chars = env->GetStringUTFChars(filePath, nullptr);
    if (!chars) return JNI_FALSE;
    const bool ok = loadSlotNamModelFromFile(
        static_cast<int32_t>(slotIdx), chars, static_cast<double>(sampleRate));
    env->ReleaseStringUTFChars(filePath, chars);
    return ok ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT jboolean JNICALL
Java_com_tone3000_nam_NativeRigBridge_loadSlotNamFromJson(
    JNIEnv* env, jobject thiz, jint slotIdx, jstring jsonText, jdouble sampleRate) {
    (void)thiz;
    if (!env || !jsonText) return JNI_FALSE;
    const char* chars = env->GetStringUTFChars(jsonText, nullptr);
    if (!chars) return JNI_FALSE;
    const bool ok = loadSlotNamModelFromJson(
        static_cast<int32_t>(slotIdx), chars, static_cast<double>(sampleRate));
    env->ReleaseStringUTFChars(jsonText, chars);
    return ok ? JNI_TRUE : JNI_FALSE;
}

JNIEXPORT void JNICALL
Java_com_tone3000_nam_NativeRigBridge_clearSlotNamModel(
    JNIEnv* env, jobject thiz, jint slotIdx) {
    (void)env;
    (void)thiz;
    setSlotNamModel(static_cast<int32_t>(slotIdx), nullptr);
}

JNIEXPORT void JNICALL
Java_com_tone3000_nam_NativeRigBridge_setPreferredAudioDevices(
    JNIEnv* env, jobject thiz, jint inputDeviceId, jint outputDeviceId) {
    (void)env;
    (void)thiz;
    setAudioRouteTargets(static_cast<int32_t>(inputDeviceId), inputDeviceId > 0,
                         static_cast<int32_t>(outputDeviceId), outputDeviceId > 0);
}

JNIEXPORT void JNICALL
Java_com_tone3000_nam_NativeRigBridge_setAudioRouteTargets(
    JNIEnv* env, jobject thiz,
    jint inputDeviceId, jboolean inputAvailable,
    jint outputDeviceId, jboolean outputAvailable) {
    (void)env;
    (void)thiz;
    setAudioRouteTargets(
        static_cast<int32_t>(inputDeviceId), inputAvailable == JNI_TRUE,
        static_cast<int32_t>(outputDeviceId), outputAvailable == JNI_TRUE);
}

JNIEXPORT void JNICALL
Java_com_tone3000_nam_NativeRigBridge_setTestRiffEnabled(
    JNIEnv* env, jobject thiz, jboolean enabled) {
    (void)env;
    (void)thiz;
    setTestRiffEnabled(enabled == JNI_TRUE);
}

// Writes 13 floats:
// [0] guitarInDbfs, [1] masterOutDbfs,
// [2..5] stageInDbfs[0..3], [6..9] stageOutDbfs[0..3],
// [10] latencyMs, [11] dspLoadPercent, [12] static_cast<float>(xRunCount)
JNIEXPORT jboolean JNICALL
Java_com_tone3000_nam_NativeRigBridge_getTelemetry(
    JNIEnv* env, jobject thiz, jfloatArray outValues) {
    (void)thiz;
    if (!env || !outValues) return JNI_FALSE;
    // Packed ABI stays at 13 floats regardless of MAX_SLOTS. Only the first
    // TELEMETRY_VISIBLE_SLOTS stage meters are published to Kotlin; widening
    // the native slot count must never shift these offsets.
    constexpr jsize kExpectedLen = 13;
    if (env->GetArrayLength(outValues) < kExpectedLen) return JNI_FALSE;

    Tone3000TelemetrySnapshot snap{};
    getEngineTelemetry(&snap);

    jfloat packed[kExpectedLen] = {
        snap.guitarInDbfs,
        snap.masterOutDbfs,
        snap.stageInDbfs[0],
        snap.stageInDbfs[1],
        snap.stageInDbfs[2],
        snap.stageInDbfs[3],
        snap.stageOutDbfs[0],
        snap.stageOutDbfs[1],
        snap.stageOutDbfs[2],
        snap.stageOutDbfs[3],
        snap.latencyMs,
        snap.dspLoadPercent,
        static_cast<jfloat>(snap.xRunCount)
    };
    env->SetFloatArrayRegion(outValues, 0, kExpectedLen, packed);
    return JNI_TRUE;
}

JNIEXPORT jboolean JNICALL
Java_com_tone3000_nam_NativeRigBridge_getScopeSamples(
    JNIEnv* env, jobject thiz, jfloatArray inputValues, jfloatArray outputValues) {
    (void)thiz;
    if (!env || !inputValues || !outputValues) return JNI_FALSE;
    constexpr jsize kExpectedLen = tone3000::SCOPE_SAMPLE_COUNT;
    if (env->GetArrayLength(inputValues) < kExpectedLen ||
        env->GetArrayLength(outputValues) < kExpectedLen) {
        return JNI_FALSE;
    }

    jfloat input[kExpectedLen];
    jfloat output[kExpectedLen];
    getEngineScopeSamples(input, output, kExpectedLen);
    env->SetFloatArrayRegion(inputValues, 0, kExpectedLen, input);
    env->SetFloatArrayRegion(outputValues, 0, kExpectedLen, output);
    return JNI_TRUE;
}

JNIEXPORT void JNICALL
Java_com_tone3000_nam_NativeRigBridge_resetXRuns(
    JNIEnv* /*env*/,
    jobject /*thiz*/) {
    audioHostResetXRuns();
}

} // extern "C"

#endif // __ANDROID__
