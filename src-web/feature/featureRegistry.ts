import { AppChannelMode } from '../model/rigModels';

export enum FeatureStage {
  INTERNAL_DEV = 'INTERNAL_DEV',
  BETA = 'BETA',
  STABLE = 'STABLE',
}

export interface AppFeatureDescriptor {
  id: string;
  titlePt: string;
  titleEn: string;
  descriptionPt: string;
  descriptionEn: string;
  stage: FeatureStage;
  monetizedInBeta: boolean;
}

export const APP_FEATURES: AppFeatureDescriptor[] = [
  {
    id: 'dynamic_signal_chain',
    titlePt: 'Cadeia Dinâmica Sem Limite',
    titleEn: 'Unlimited Signal Chain',
    descriptionPt: 'Adição livre de módulos NAM, IR e DSP com alerta de latência em 30 ms.',
    descriptionEn: 'Free-order NAM, IR & DSP module chain with live 30 ms latency guardrail.',
    stage: FeatureStage.STABLE,
    monetizedInBeta: false,
  },
  {
    id: 'beta_parallel_split',
    titlePt: 'Cadeia Paralela A/B (Split)',
    titleEn: 'Parallel Dual-Path Chain',
    descriptionPt: 'Roteamento paralelo para misturar dois amplificadores ou DI limpa.',
    descriptionEn: 'Parallel routing to blend two amps or clean DI signal.',
    stage: FeatureStage.BETA,
    monetizedInBeta: true,
  },
  {
    id: 'beta_multiband_comp',
    titlePt: 'Compressor Dinâmico Multibanda',
    titleEn: 'Multiband Dynamics Rack',
    descriptionPt: 'Controle dinâmico independente de graves e médios para palm-mute.',
    descriptionEn: 'Independent low/mid dynamics control for tight palm-mutes.',
    stage: FeatureStage.BETA,
    monetizedInBeta: true,
  },
  {
    id: 'beta_expert_engine_tuning',
    titlePt: 'Ajuste Fino de Buffer & ADPF',
    titleEn: 'Expert Buffer & ADPF Tuning',
    descriptionPt: 'Controle manual de frames/burst do host Oboe e afinidade de CPU.',
    descriptionEn: 'Manual Oboe frames-per-burst tuning and CPU thread affinity.',
    stage: FeatureStage.BETA,
    monetizedInBeta: true,
  },
  {
    id: 'internal_neural_trainer_sync',
    titlePt: 'Inspector Interno de Captura',
    titleEn: 'Internal Capture Inspector',
    descriptionPt: 'Ferramenta interna de diagnóstico para prototipagem no build debug.',
    descriptionEn: 'Internal diagnostic inspector visible only in local debug builds.',
    stage: FeatureStage.INTERNAL_DEV,
    monetizedInBeta: false,
  },
];

export const FeatureGateEvaluator = {
  isVisible(feature: AppFeatureDescriptor, channelMode: AppChannelMode, isDebugBuild: boolean): boolean {
    switch (feature.stage) {
      case FeatureStage.STABLE:
        return true;
      case FeatureStage.BETA:
        return channelMode === AppChannelMode.BETA_LAB;
      case FeatureStage.INTERNAL_DEV:
        return isDebugBuild && channelMode === AppChannelMode.BETA_LAB;
    }
  },

  isUnlocked(
    feature: AppFeatureDescriptor,
    channelMode: AppChannelMode,
    hasBetaPass: boolean,
    isDebugBuild: boolean
  ): boolean {
    switch (feature.stage) {
      case FeatureStage.STABLE:
        return true;
      case FeatureStage.INTERNAL_DEV:
        return isDebugBuild && channelMode === AppChannelMode.BETA_LAB;
      case FeatureStage.BETA:
        if (channelMode !== AppChannelMode.BETA_LAB) return false;
        return !feature.monetizedInBeta || hasBetaPass;
    }
  },

  visibleFeatures(channelMode: AppChannelMode, isDebugBuild: boolean): AppFeatureDescriptor[] {
    return APP_FEATURES.filter((f) => this.isVisible(f, channelMode, isDebugBuild));
  },
};
