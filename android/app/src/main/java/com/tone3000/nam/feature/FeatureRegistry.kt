package com.tone3000.nam.feature

import com.tone3000.nam.model.AppChannelMode

/**
 * Estágios de maturidade de cada funcionalidade no mesmo aplicativo:
 * - INTERNAL_DEV: visível apenas em builds debug locais durante implementação inicial.
 * - BETA: visível no canal BETA LAB; pode exigir Beta Pass (monetização Early Access via Google Play Billing).
 * - STABLE: já validada e promovida para a build principal (RELEASE).
 */
enum class FeatureStage {
    INTERNAL_DEV,
    BETA,
    STABLE
}

enum class AppFeature(
    val id: String,
    val titlePt: String,
    val titleEn: String,
    val descriptionPt: String,
    val descriptionEn: String,
    val stage: FeatureStage,
    val monetizedInBeta: Boolean = false
) {
    DYNAMIC_SIGNAL_CHAIN(
        id = "dynamic_signal_chain",
        titlePt = "Cadeia Dinâmica Sem Limite",
        titleEn = "Unlimited Signal Chain",
        descriptionPt = "Adição livre de módulos NAM, IR e DSP com alerta de latência em 30 ms.",
        descriptionEn = "Free-order NAM, IR & DSP module chain with live 30 ms latency guardrail.",
        stage = FeatureStage.STABLE,
        monetizedInBeta = false
    ),
    BETA_PARALLEL_SPLIT(
        id = "beta_parallel_split",
        titlePt = "Cadeia Paralela A/B (Split)",
        titleEn = "Parallel Dual-Path Chain",
        descriptionPt = "Roteamento paralelo para misturar dois amplificadores ou DI limpa.",
        descriptionEn = "Parallel routing to blend two amps or clean DI signal.",
        stage = FeatureStage.BETA,
        monetizedInBeta = true
    ),
    BETA_MULTIBAND_COMP(
        id = "beta_multiband_comp",
        titlePt = "Compressor Dinâmico Multibanda",
        titleEn = "Multiband Dynamics Rack",
        descriptionPt = "Controle dinâmico independente de graves e médios para palm-mute.",
        descriptionEn = "Independent low/mid dynamics control for tight palm-mutes.",
        stage = FeatureStage.BETA,
        monetizedInBeta = true
    ),
    BETA_EXPERT_ENGINE_TUNING(
        id = "beta_expert_engine_tuning",
        titlePt = "Ajuste Fino de Buffer & ADPF",
        titleEn = "Expert Buffer & ADPF Tuning",
        descriptionPt = "Controle manual de frames/burst do host Oboe e afinidade de CPU.",
        descriptionEn = "Manual Oboe frames-per-burst tuning and CPU thread affinity.",
        stage = FeatureStage.BETA,
        monetizedInBeta = true
    ),
    INTERNAL_NEURAL_TRAINER_SYNC(
        id = "internal_neural_trainer_sync",
        titlePt = "Inspector Interno de Captura",
        titleEn = "Internal Capture Inspector",
        descriptionPt = "Ferramenta interna de diagnóstico para prototipagem no build debug.",
        descriptionEn = "Internal diagnostic inspector visible only in local debug builds.",
        stage = FeatureStage.INTERNAL_DEV,
        monetizedInBeta = false
    )
}

object FeatureGateEvaluator {

    fun isVisible(
        feature: AppFeature,
        channelMode: AppChannelMode,
        isDebugBuild: Boolean
    ): Boolean = when (feature.stage) {
        FeatureStage.STABLE -> true
        FeatureStage.BETA -> channelMode == AppChannelMode.BETA_LAB
        FeatureStage.INTERNAL_DEV -> isDebugBuild && channelMode == AppChannelMode.BETA_LAB
    }

    fun isUnlocked(
        feature: AppFeature,
        channelMode: AppChannelMode,
        hasBetaPass: Boolean,
        isDebugBuild: Boolean
    ): Boolean = when (feature.stage) {
        FeatureStage.STABLE -> true
        FeatureStage.INTERNAL_DEV -> isDebugBuild && channelMode == AppChannelMode.BETA_LAB
        FeatureStage.BETA -> {
            if (channelMode != AppChannelMode.BETA_LAB) false
            else !feature.monetizedInBeta || hasBetaPass
        }
    }

    fun visibleFeatures(
        channelMode: AppChannelMode,
        isDebugBuild: Boolean
    ): List<AppFeature> = AppFeature.entries.filter { isVisible(it, channelMode, isDebugBuild) }
}
