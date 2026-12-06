export const TARGET_PRESET_LATENCY_MS = 20.0;
export const LATENCY_WARNING_THRESHOLD_MS = 30.0;
export const MAX_NATIVE_SLOTS = 32;
export const SILENCE_DBFS = -96.0;

export enum AppTab {
  INICIO = 'INICIO',
  CENAS = 'CENAS',
  ACERVO = 'ACERVO',
  MONITOR = 'MONITOR',
}

export enum SlotModuleType {
  NONE = 'NONE',
  NAM_AMP = 'NAM_AMP',
  DSP_EFFECT = 'DSP_EFFECT',
}

export enum SlotBypassState {
  ACTIVE = 'ACTIVE',
  TRUE_BYPASS = 'TRUE_BYPASS',
}

export enum KnobIndex {
  PRE_GAIN = 'PRE_GAIN',
  BASS = 'BASS',
  MID = 'MID',
  TREBLE = 'TREBLE',
  MASTER_LVL = 'MASTER_LVL',
}

export enum NamCategory {
  TODOS = 'TODOS',
  PEDAIS = 'PEDAIS',
  CABECOTES = 'CABECOTES',
  GABINETES = 'GABINETES',
  IR = 'IR',
  AMPS_COMPLETOS = 'AMPS_COMPLETOS',
  DSP = 'DSP',
  IMPORTADOS = 'IMPORTADOS',
}

export const NAM_CATEGORY_META: Record<
  NamCategory,
  { label: string; labelEn: string; shortBadge: string; isAssignable: boolean }
> = {
  [NamCategory.TODOS]: { label: 'Todos', labelEn: 'All', shortBadge: 'TODOS', isAssignable: false },
  [NamCategory.PEDAIS]: { label: 'Pedal', labelEn: 'Pedal', shortBadge: 'PEDAL', isAssignable: true },
  [NamCategory.CABECOTES]: { label: 'Cabeçote', labelEn: 'Amp Head', shortBadge: 'HEAD', isAssignable: true },
  [NamCategory.GABINETES]: { label: 'Gabinete', labelEn: 'Cabinet', shortBadge: 'CAB', isAssignable: true },
  [NamCategory.IR]: { label: 'IR', labelEn: 'IR', shortBadge: 'IR', isAssignable: true },
  [NamCategory.AMPS_COMPLETOS]: { label: 'Amp + Caixa', labelEn: 'Amp + Cab', shortBadge: 'AMP + CAB', isAssignable: true },
  [NamCategory.DSP]: { label: 'DSP', labelEn: 'DSP', shortBadge: 'DSP', isAssignable: false },
  [NamCategory.IMPORTADOS]: { label: 'Importados', labelEn: 'Imported', shortBadge: 'IMPORT', isAssignable: false },
};

export const ACERVO_VISIBLE_CATEGORIES: NamCategory[] = [
  NamCategory.TODOS,
  NamCategory.PEDAIS,
  NamCategory.CABECOTES,
  NamCategory.GABINETES,
  NamCategory.IR,
  NamCategory.AMPS_COMPLETOS,
];

export const ASSIGNABLE_CATEGORIES: NamCategory[] = [
  NamCategory.PEDAIS,
  NamCategory.CABECOTES,
  NamCategory.GABINETES,
  NamCategory.IR,
  NamCategory.AMPS_COMPLETOS,
];

export enum DspEffectKind {
  CHORUS = 'CHORUS',
  DELAY = 'DELAY',
  REVERB = 'REVERB',
  COMPRESSOR = 'COMPRESSOR',
  WHAMMY = 'WHAMMY',
  OCTAVER = 'OCTAVER',
}

export const DSP_KIND_LABEL: Record<DspEffectKind, string> = {
  [DspEffectKind.CHORUS]: 'CHORUS',
  [DspEffectKind.DELAY]: 'DELAY',
  [DspEffectKind.REVERB]: 'REVERB',
  [DspEffectKind.COMPRESSOR]: 'COMPRESSOR',
  [DspEffectKind.WHAMMY]: 'WHAMMY',
  [DspEffectKind.OCTAVER]: 'OCTAVER',
};

export enum GearType {
  UNKNOWN = 'UNKNOWN',
  NOISE_GATE = 'NOISE_GATE',
  COMPRESSOR = 'COMPRESSOR',
  PRE_AMP = 'PRE_AMP',
  BOOSTER = 'BOOSTER',
  OVERDRIVE = 'OVERDRIVE',
  DISTORTION = 'DISTORTION',
  DISTORTION_HIGH_GAIN = 'DISTORTION_HIGH_GAIN',
  FUZZ = 'FUZZ',
  FLANGER = 'FLANGER',
  REVERB = 'REVERB',
  DELAY = 'DELAY',
  CHORUS = 'CHORUS',
  WHAMMY = 'WHAMMY',
  OCTAVER = 'OCTAVER',
  AMP_COMBO = 'AMP_COMBO',
  AMP_HEAD = 'AMP_HEAD',
  CABINET = 'CABINET',
  HIGH_GAIN = 'HIGH_GAIN',
}

export const PICKER_GEAR_TYPES: GearType[] = [
  GearType.UNKNOWN,
  GearType.OVERDRIVE,
  GearType.DISTORTION,
  GearType.DISTORTION_HIGH_GAIN,
  GearType.FUZZ,
  GearType.BOOSTER,
  GearType.PRE_AMP,
  GearType.FLANGER,
  GearType.CHORUS,
  GearType.DELAY,
  GearType.REVERB,
  GearType.COMPRESSOR,
  GearType.WHAMMY,
  GearType.OCTAVER,
  GearType.NOISE_GATE,
  GearType.AMP_COMBO,
  GearType.AMP_HEAD,
  GearType.CABINET,
];

export interface GearTypeMeta {
  label: string;
  faceplate: string;
  ink: string;
  accentBorder: string;
  mutedBg: string;
  kind: 'generic' | 'pedal' | 'amp' | 'cab';
}

export const GEAR_TYPE_META: Record<GearType, GearTypeMeta> = {
  [GearType.UNKNOWN]: {
    label: 'Automático',
    faceplate: '#475569',
    ink: '#FFFFFF',
    accentBorder: '#94A3B8',
    mutedBg: '#334155',
    kind: 'generic',
  },
  [GearType.NOISE_GATE]: {
    label: 'Noise Gate',
    faceplate: '#526075',
    ink: '#FFFFFF',
    accentBorder: '#CBD5E1',
    mutedBg: '#3E4B5E',
    kind: 'pedal',
  },
  [GearType.COMPRESSOR]: {
    label: 'Compressor',
    faceplate: '#4E607A',
    ink: '#FFFFFF',
    accentBorder: '#94A3B8',
    mutedBg: '#3B4B62',
    kind: 'pedal',
  },
  [GearType.PRE_AMP]: {
    label: 'Pre Amp',
    faceplate: '#5B8728',
    ink: '#FFFFFF',
    accentBorder: '#A3E635',
    mutedBg: '#466B1D',
    kind: 'pedal',
  },
  [GearType.BOOSTER]: {
    label: 'Booster',
    faceplate: '#B8144E',
    ink: '#FFFFFF',
    accentBorder: '#F472B6',
    mutedBg: '#9D174D',
    kind: 'pedal',
  },
  [GearType.OVERDRIVE]: {
    label: 'Overdrive',
    faceplate: '#1E6F3A',
    ink: '#FFFFFF',
    accentBorder: '#4ADE80',
    mutedBg: '#0E2417',
    kind: 'pedal',
  },
  [GearType.DISTORTION]: {
    label: 'Dist. Classic',
    faceplate: '#C84A12',
    ink: '#FFFFFF',
    accentBorder: '#FB923C',
    mutedBg: '#28150C',
    kind: 'pedal',
  },
  [GearType.DISTORTION_HIGH_GAIN]: {
    label: 'RAT High Gain',
    faceplate: '#EAE2CC',
    ink: '#14120E',
    accentBorder: '#FACC15',
    mutedBg: '#332B12',
    kind: 'pedal',
  },
  [GearType.FUZZ]: {
    label: 'Fuzz',
    faceplate: '#9E1B24',
    ink: '#FFFFFF',
    accentBorder: '#FB7185',
    mutedBg: '#260F13',
    kind: 'pedal',
  },
  [GearType.FLANGER]: {
    label: 'Flanger',
    faceplate: '#7D266B',
    ink: '#FFFFFF',
    accentBorder: '#E879F9',
    mutedBg: '#221120',
    kind: 'pedal',
  },
  [GearType.REVERB]: {
    label: 'Reverb',
    faceplate: '#5B3B8C',
    ink: '#FFFFFF',
    accentBorder: '#A78BFA',
    mutedBg: '#1B1429',
    kind: 'pedal',
  },
  [GearType.DELAY]: {
    label: 'Delay',
    faceplate: '#1D4B8F',
    ink: '#FFFFFF',
    accentBorder: '#60A5FA',
    mutedBg: '#101B2E',
    kind: 'pedal',
  },
  [GearType.CHORUS]: {
    label: 'Chorus',
    faceplate: '#0D7490',
    ink: '#FFFFFF',
    accentBorder: '#22D3EE',
    mutedBg: '#0E232B',
    kind: 'pedal',
  },
  [GearType.WHAMMY]: {
    label: 'Whammy',
    faceplate: '#4338CA',
    ink: '#FFFFFF',
    accentBorder: '#818CF8',
    mutedBg: '#1E1B4B',
    kind: 'pedal',
  },
  [GearType.OCTAVER]: {
    label: 'Octaver',
    faceplate: '#0D9488',
    ink: '#FFFFFF',
    accentBorder: '#5EEAD4',
    mutedBg: '#0F2E2B',
    kind: 'pedal',
  },
  [GearType.AMP_COMBO]: {
    label: 'Amp + Cab',
    faceplate: '#B8C0C8',
    ink: '#0D1117',
    accentBorder: '#DCE3EA',
    mutedBg: '#1C2127',
    kind: 'amp',
  },
  [GearType.AMP_HEAD]: {
    label: 'Amp Head',
    faceplate: '#C29838',
    ink: '#12100B',
    accentBorder: '#F2CA63',
    mutedBg: '#241D0C',
    kind: 'amp',
  },
  [GearType.CABINET]: {
    label: 'Cabinet',
    faceplate: '#4E2C1A',
    ink: '#FAF5EF',
    accentBorder: '#C48B5C',
    mutedBg: '#17110D',
    kind: 'cab',
  },
  [GearType.HIGH_GAIN]: {
    label: 'Amp Head',
    faceplate: '#C29838',
    ink: '#12100B',
    accentBorder: '#F2CA63',
    mutedBg: '#241D0C',
    kind: 'amp',
  },
};

export type CabSpeakerLayout = '1x1' | '1x2' | '2x1' | '2x2';

export interface StageCellCoord {
  lane: 0 | 1 | 2;
  col: number;
}

export interface SlotState {
  slotIndex: number;
  title: string;
  moduleType: SlotModuleType;
  bypassState: SlotBypassState;
  eqEnabled: boolean;
  preGainDb: number;
  bassDb: number;
  midDb: number;
  trebleDb: number;
  masterLevelDb: number;
  gateEnabled: boolean;
  gateThresholdDb: number;
  namModelName: string | null;
  namFilePath: string | null;
  namModelWeightBadge: string | null;
  dspKind: DspEffectKind | null;
  namGroupId: string | null;
  namGroupTitle: string | null;
  namVariantLabel: string | null;
  slimmableSize: number;
  stagePosition?: StageCellCoord;
  cabSpeakerLayout?: CabSpeakerLayout;
  dspParams?: DspEffectsState;
}

export function createEmptySlot(slotIndex: number): SlotState {
  return {
    slotIndex,
    title: `Slot ${slotIndex + 1}`,
    moduleType: SlotModuleType.NONE,
    bypassState: SlotBypassState.TRUE_BYPASS,
    eqEnabled: true,
    preGainDb: 0,
    bassDb: 0,
    midDb: 0,
    trebleDb: 0,
    masterLevelDb: 0,
    gateEnabled: false,
    gateThresholdDb: -55,
    namModelName: null,
    namFilePath: null,
    namModelWeightBadge: null,
    dspKind: null,
    namGroupId: null,
    namGroupTitle: null,
    namVariantLabel: null,
    slimmableSize: 1.0,
    cabSpeakerLayout: undefined,
    dspParams: undefined,
  };
}

export function isSlotOccupied(slot: SlotState | null | undefined): boolean {
  if (!slot) return false;
  return (slot.namFilePath !== null && slot.namFilePath.trim().length > 0) || slot.dspKind !== null;
}

export interface MasterIoState {
  inputGainDb: number;
  outputGainDb: number;
  inputGateEnabled: boolean;
  inputGateThresholdDb: number;
  inputEqEnabled: boolean;
  lowDb: number;
  midDb: number;
  highDb: number;
}

export const defaultMasterIo = (): MasterIoState => ({
  inputGainDb: 0,
  outputGainDb: 0,
  inputGateEnabled: false,
  inputGateThresholdDb: -55,
  inputEqEnabled: true,
  lowDb: 0,
  midDb: 0,
  highDb: 0,
});

export interface ChorusParams {
  rateHz: number;
  depth: number;
  tone: number;
  mix: number;
}

export interface DelayParams {
  timeMs: number;
  feedback: number;
  tone: number;
  mix: number;
}

export interface ReverbParams {
  decaySec: number;
  tone: number;
  mix: number;
}

export interface CompressorParams {
  thresholdDb: number;
  ratio: number;
  attackMs: number;
  releaseMs: number;
  makeupDb: number;
  kneeDb: number;
  mix: number;
}

export enum CompressorProfile {
  LIGHT = 'LIGHT',
  MEDIUM = 'MEDIUM',
  HIGH = 'HIGH',
  CUSTOM = 'CUSTOM',
}

export const COMPRESSOR_PRESETS: Record<CompressorProfile, CompressorParams> = {
  [CompressorProfile.LIGHT]: {
    thresholdDb: -24,
    ratio: 2.0,
    attackMs: 12.0,
    releaseMs: 220.0,
    makeupDb: 2.0,
    kneeDb: 10.0,
    mix: 1.0,
  },
  [CompressorProfile.MEDIUM]: {
    thresholdDb: -18,
    ratio: 4.0,
    attackMs: 3.0,
    releaseMs: 120.0,
    makeupDb: 4.0,
    kneeDb: 6.0,
    mix: 1.0,
  },
  [CompressorProfile.HIGH]: {
    thresholdDb: -30,
    ratio: 8.0,
    attackMs: 1.0,
    releaseMs: 60.0,
    makeupDb: 8.0,
    kneeDb: 3.0,
    mix: 1.0,
  },
  [CompressorProfile.CUSTOM]: {
    thresholdDb: -18,
    ratio: 4.0,
    attackMs: 3.0,
    releaseMs: 120.0,
    makeupDb: 4.0,
    kneeDb: 6.0,
    mix: 1.0,
  },
};

export type WhammyMode = '+2_OCT' | '+1_OCT' | '+5TH' | 'DETUNE' | '-5TH' | '-1_OCT' | '-2_OCT';

export interface WhammyParams {
  semitones: number;
  pedal: number;
  dryMix: number;
  mode: WhammyMode;
}

export interface OctaverParams {
  sub1: number;
  sub2: number;
  octUp: number;
  dry: number;
  tone: number;
}

export interface DspEffectsState {
  chorus: ChorusParams;
  delay: DelayParams;
  reverb: ReverbParams;
  compressor: CompressorParams;
  compressorProfile: CompressorProfile;
  whammy: WhammyParams;
  octaver: OctaverParams;
}

export const defaultDspEffects = (): DspEffectsState => ({
  chorus: { rateHz: 0.8, depth: 0.35, tone: 0.6, mix: 0.3 },
  delay: { timeMs: 360, feedback: 0.35, tone: 0.5, mix: 0.25 },
  reverb: { decaySec: 1.6, tone: 0.55, mix: 0.2 },
  compressor: { ...COMPRESSOR_PRESETS[CompressorProfile.MEDIUM] },
  compressorProfile: CompressorProfile.MEDIUM,
  whammy: { semitones: 12, pedal: 1.0, dryMix: 0.0, mode: '+1_OCT' },
  octaver: { sub1: 0.55, sub2: 0.25, octUp: 0.0, dry: 0.85, tone: 0.6 },
});

export function cloneDspEffects(dsp?: Partial<DspEffectsState> | null): DspEffectsState {
  const def = defaultDspEffects();
  if (!dsp) return def;
  const profile = dsp.compressorProfile ?? def.compressorProfile;
  const compSource =
    profile !== CompressorProfile.CUSTOM && COMPRESSOR_PRESETS[profile]
      ? COMPRESSOR_PRESETS[profile]
      : { ...def.compressor, ...(dsp.compressor ?? {}) };
  return {
    chorus: { ...def.chorus, ...(dsp.chorus ?? {}) },
    delay: { ...def.delay, ...(dsp.delay ?? {}) },
    reverb: { ...def.reverb, ...(dsp.reverb ?? {}) },
    compressor: { ...compSource },
    compressorProfile: profile,
    whammy: { ...def.whammy, ...(dsp.whammy ?? {}) },
    octaver: { ...def.octaver, ...(dsp.octaver ?? {}) },
  };
}

export function resolveSlotDspParams(
  slot: SlotState | null | undefined,
  fallback?: DspEffectsState | null
): DspEffectsState {
  if (slot?.dspParams) {
    return cloneDspEffects(slot.dspParams);
  }
  if (fallback) {
    return cloneDspEffects(fallback);
  }
  return defaultDspEffects();
}

export function cloneSlotState(slot: SlotState): SlotState {
  return {
    ...slot,
    stagePosition: slot.stagePosition ? { ...slot.stagePosition } : undefined,
    dspParams: slot.dspParams ? cloneDspEffects(slot.dspParams) : undefined,
  };
}

export interface SubSceneState {
  id: 'A' | 'B' | 'C';
  routingOrder: number[];
  slots: SlotState[];
  addAnchor?: StageCellCoord | null;
}

export interface RigScene {
  id: string;
  name: string;
  masterIo: MasterIoState;
  routingOrder: number[];
  slots: SlotState[];
  dspEffects: DspEffectsState;
  activeSubScene: 'A' | 'B' | 'C';
  subScenes: Record<'A' | 'B' | 'C', SubSceneState>;
  addAnchor?: StageCellCoord | null;
  isDirty: boolean;
}

export function createEmptyScene(name = 'Nova Cena', id?: string): RigScene {
  return {
    id: id ?? crypto.randomUUID(),
    name,
    masterIo: defaultMasterIo(),
    routingOrder: [],
    slots: [],
    dspEffects: defaultDspEffects(),
    activeSubScene: 'A',
    subScenes: {
      A: { id: 'A', routingOrder: [], slots: [] },
      B: { id: 'B', routingOrder: [], slots: [] },
      C: { id: 'C', routingOrder: [], slots: [] },
    },
    isDirty: false,
  };
}

export interface NamAssetItem {
  id: string;
  name: string;
  category: NamCategory;
  filePath: string;
  architecture: string;
  modelWeightBadge: string;
  groupId: string | null;
  groupTitle: string | null;
  variantLabel: string;
  isFavorite: boolean;
  gearType: GearType;
  /** Optional raw model metadata or WAV IR summary for WebAudio DSP voicing */
  voicingHint?: 'clean' | 'crunch' | 'highgain' | 'pedal' | 'cab';
  /** Optional speaker layout extracted strictly from .nam/.json metadata */
  cabSpeakerLayout?: CabSpeakerLayout;
}

export interface NamAssetGroup {
  groupId: string;
  title: string;
  category: NamCategory;
  variants: NamAssetItem[];
}

export interface TelemetrySnapshot {
  guitarInDbfs: number;
  inputPostDbfs: number;
  masterOutDbfs: number;
  stageInDbfs: number[];
  stageOutDbfs: number[];
  latencyMs: number;
  dspLoadPercent: number;
  xRunCount: number;
}

export const silenceTelemetry = (): TelemetrySnapshot => ({
  guitarInDbfs: SILENCE_DBFS,
  inputPostDbfs: SILENCE_DBFS,
  masterOutDbfs: SILENCE_DBFS,
  stageInDbfs: [],
  stageOutDbfs: [],
  latencyMs: 0,
  dspLoadPercent: 0,
  xRunCount: 0,
});

export enum AppChannelMode {
  RELEASE = 'RELEASE',
  BETA_LAB = 'BETA_LAB',
}

export const APP_CHANNEL_LABELS: Record<AppChannelMode, string> = {
  [AppChannelMode.RELEASE]: 'RELEASE',
  [AppChannelMode.BETA_LAB]: 'BETA LAB',
};

export enum AppLanguage {
  SYSTEM = 'SYSTEM',
  PT_BR = 'PT_BR',
  EN_US = 'EN_US',
}

export enum RouteChangePolicy {
  REOPEN = 'REOPEN',
  STANDBY = 'STANDBY',
}

export enum InputRouteMode {
  AUTO = 'AUTO',
  USB = 'USB',
  P2 = 'P2',
  MIC = 'MIC',
  BL = 'BL',
}

export enum OutputRouteMode {
  AUTO = 'AUTO',
  USB = 'USB',
  P2 = 'P2',
  SPEAKER = 'SPEAKER',
  BL = 'BL',
}

export interface RouteTarget {
  deviceId: number;
  isAvailable: boolean;
  displayName: string;
  isHighLatencyBt?: boolean;
}

export type AudioInputSourceMode = 'mic' | 'test-riff';

export interface RigUiState {
  currentTab: AppTab;
  channelMode: AppChannelMode;
  hasBetaPass: boolean;
  isDebugBuild: boolean;
  language: AppLanguage;
  keepLiveInBackground: boolean;
  routeChangePolicy: RouteChangePolicy;
  safeStartInStandby: boolean;
  inputRoute: InputRouteMode;
  outputRoute: OutputRouteMode;
  audioInputSourceMode: AudioInputSourceMode;
  activeInputDeviceLabel: string;
  activeOutputDeviceLabel: string;
  activeInputRouteTarget: RouteTarget;
  activeOutputRouteTarget: RouteTarget;
  ecoModeEnabled: boolean;
  autoEcoProtection: boolean;
  engineRunning: boolean;
  tunerActive: boolean;
  tunerMonitorClean: boolean;
  activeScene: RigScene;
  savedScenes: RigScene[];
  acervoItems: NamAssetItem[];
  selectedCategory: NamCategory;
  searchQuery: string;
  statusMessage: string | null;
}

export enum CenasCategory {
  PEDAL = 'PEDAL',
  AMP = 'AMP',
  HEAD = 'HEAD',
  CAB_IR = 'CAB_IR',
  DIGITAL_CHAOS = 'DIGITAL_CHAOS',
  DSP = 'DSP',
}

export interface CenasCategoryStyle {
  id: CenasCategory;
  label: string;
  displayNamePt: string;
  displayNameEn: string;
  descriptionPt?: string;
  descriptionEn?: string;
  accentColor: string;
  fillColor: string;
  textColor: string;
  chassisBg: string;
  chassisGradientEnd: string;
}

export const CENAS_CATEGORY_STYLES: Record<CenasCategory, CenasCategoryStyle> = {
  [CenasCategory.PEDAL]: {
    id: CenasCategory.PEDAL,
    label: 'PEDAL',
    displayNamePt: 'Pedal',
    displayNameEn: 'Pedal',
    accentColor: '#4ADE80',
    fillColor: '#1E6F3A',
    textColor: '#FFFFFF',
    chassisBg: '#1E6F3A',
    chassisGradientEnd: '#134A26',
  },
  [CenasCategory.AMP]: {
    id: CenasCategory.AMP,
    label: 'AMP + CAB',
    displayNamePt: 'Amp + Caixa',
    displayNameEn: 'Amp + Cab',
    accentColor: '#DCE3EA',
    fillColor: '#B8C0C8',
    textColor: '#0D1117',
    chassisBg: '#B8C0C8',
    chassisGradientEnd: '#8B949E',
  },
  [CenasCategory.HEAD]: {
    id: CenasCategory.HEAD,
    label: 'HEAD',
    displayNamePt: 'Cabeçote',
    displayNameEn: 'Amp Head',
    accentColor: '#F2CA63',
    fillColor: '#C29838',
    textColor: '#12100B',
    chassisBg: '#C29838',
    chassisGradientEnd: '#9E7825',
  },
  [CenasCategory.CAB_IR]: {
    id: CenasCategory.CAB_IR,
    label: 'CAB IR',
    displayNamePt: 'Gabinete / IR',
    displayNameEn: 'Cabinet / IR',
    accentColor: '#C48B5C',
    fillColor: '#4E2C1A',
    textColor: '#FAF5EF',
    chassisBg: '#4E2C1A',
    chassisGradientEnd: '#2E1A10',
  },
  [CenasCategory.DIGITAL_CHAOS]: {
    id: CenasCategory.DIGITAL_CHAOS,
    label: 'DIGITAL',
    displayNamePt: 'Digital Chaos',
    displayNameEn: 'Digital Chaos',
    descriptionPt: 'Futuros plugins CLAP e outros sons digitais',
    descriptionEn: 'Future CLAP plug-ins and other digital sounds',
    accentColor: '#A78BFA',
    fillColor: '#40315F',
    textColor: '#FFFFFF',
    chassisBg: '#40315F',
    chassisGradientEnd: '#2C2144',
  },
  [CenasCategory.DSP]: {
    id: CenasCategory.DSP,
    label: 'DSP',
    displayNamePt: 'DSP / Efeitos',
    displayNameEn: 'DSP / FX',
    accentColor: '#A78BFA',
    fillColor: '#5B3B8C',
    textColor: '#FFFFFF',
    chassisBg: '#5B3B8C',
    chassisGradientEnd: '#3B255E',
  },
};

export interface CenasCategoryControls {
  hasPreGain: boolean;
  hasToneStack: boolean;
  hasNoiseGate: boolean;
  hasMasterLevel: boolean;
}

export function getCategoryControls(cat: CenasCategory): CenasCategoryControls {
  switch (cat) {
    case CenasCategory.PEDAL:
      return { hasPreGain: true, hasToneStack: false, hasNoiseGate: false, hasMasterLevel: true };
    case CenasCategory.CAB_IR:
      return { hasPreGain: false, hasToneStack: false, hasNoiseGate: false, hasMasterLevel: true };
    case CenasCategory.HEAD:
    case CenasCategory.AMP:
      return { hasPreGain: true, hasToneStack: true, hasNoiseGate: true, hasMasterLevel: true };
    case CenasCategory.DIGITAL_CHAOS:
      return { hasPreGain: false, hasToneStack: false, hasNoiseGate: false, hasMasterLevel: false };
    case CenasCategory.DSP:
      return { hasPreGain: false, hasToneStack: false, hasNoiseGate: false, hasMasterLevel: false };
  }
}

export function inferGearTypeFromName(name: string, category: NamCategory): GearType {
  const t = name.toLowerCase();
  if (/\b(fuzz|muff|fuzz\s*face|tone\s*bender)\b/.test(t) || t.includes('fuzz') || t.includes('muff')) {
    return GearType.FUZZ;
  }
  if (t.includes('flanger') || t.includes('bf-2') || t.includes('bf2') || t.includes('bf-3')) {
    return GearType.FLANGER;
  }
  if (t.includes('whammy') || t.includes('pitch')) {
    return GearType.WHAMMY;
  }
  if (t.includes('octav') || t.includes('pog') || t.includes('oc-2') || t.includes('oc2') || t.includes('oc-5')) {
    return GearType.OCTAVER;
  }
  if (t.includes('chorus') || t.includes('ce-2') || t.includes('ce2') || t.includes('small clone')) {
    return GearType.CHORUS;
  }
  if (t.includes('delay') || t.includes('dd-3') || t.includes('dd3') || t.includes('echo')) {
    return GearType.DELAY;
  }
  if (t.includes('reverb') || t.includes('hall') || t.includes('plate') || t.includes('spring')) {
    return GearType.REVERB;
  }
  // Overdrive is ALWAYS Green regardless of gain modifiers ("High Gain Overdrive", "TS9 Hot Mod", etc.)
  if (
    t.includes('overdrive') ||
    t.includes('ts9') ||
    t.includes('ts-9') ||
    t.includes('ts808') ||
    t.includes('ts-808') ||
    t.includes('sd1') ||
    t.includes('sd-1') ||
    t.includes('od-1') ||
    t.includes('od1') ||
    t.includes('tubescreamer') ||
    t.includes('tube screamer') ||
    t.includes('blues driver') ||
    t.includes('bd-2') ||
    t.includes('bd2') ||
    (/\bod\b/.test(t) && !/\bbe-?od\b/.test(t))
  ) {
    return GearType.OVERDRIVE;
  }
  if (t.includes('booster') || t.includes('boost') || t.includes('micro amp') || t.includes('klon') || t.includes('ep ')) {
    return GearType.BOOSTER;
  }
  if (
    category !== NamCategory.CABECOTES &&
    category !== NamCategory.AMPS_COMPLETOS &&
    (/\b(pro\s*co|proco|whiteface|turbo\s*rat|dirty\s*rat|rat|hm-?2|mt-?2|metal\s*zone|heavy\s*metal|ml-?2|md-?2|be-?od|revv|riot|shredmaster)\b/.test(
      t
    ) ||
      ((t.includes('dist') || category === NamCategory.PEDAIS) &&
        /\b(high[\s_-]*gain|hi[\s_-]*gain|modern|metal|heavy|ultra|extreme|shred)\b/.test(t)))
  ) {
    return GearType.DISTORTION_HIGH_GAIN;
  }
  if (
    t.includes('dist') ||
    t.includes('ds1') ||
    t.includes('ds-1') ||
    t.includes('ds2') ||
    t.includes('ds-2')
  ) {
    return GearType.DISTORTION;
  }
  if (t.includes('gate')) return GearType.NOISE_GATE;
  if (t.includes('comp')) return GearType.COMPRESSOR;
  if (t.includes('preamp') || t.includes('pre amp') || t.includes('pre-amp')) return GearType.PRE_AMP;
  if (t.includes('5150') || t.includes('recto') || t.includes('diezel') || t.includes('high') || t.includes('djent')) {
    return GearType.HIGH_GAIN;
  }
  if (t.includes('combo') || t.includes('twin') || t.includes('deluxe') || t.includes('ac30') || t.includes('tweed')) {
    return GearType.AMP_COMBO;
  }
  if (t.includes('cab') || t.includes('4x12') || t.includes('2x12') || t.includes('v30') || t.includes('.wav')) {
    return GearType.CABINET;
  }
  if (t.includes('head') || t.includes('plexi') || t.includes('jcm') || t.includes('cabeçote')) {
    return GearType.AMP_HEAD;
  }
  if (category === NamCategory.PEDAIS) return GearType.OVERDRIVE;
  if (category === NamCategory.CABECOTES) return GearType.AMP_HEAD;
  if (category === NamCategory.GABINETES || category === NamCategory.IR) return GearType.CABINET;
  if (category === NamCategory.AMPS_COMPLETOS) return GearType.AMP_COMBO;
  return GearType.UNKNOWN;
}

export interface SlotHardwareColors extends GearTypeMeta {
  gearType: GearType;
}

export function resolveSlotHardwareColors(
  slot: SlotState,
  acervoItems: NamAssetItem[]
): SlotHardwareColors {
  if (slot.dspKind !== null || slot.moduleType === SlotModuleType.DSP_EFFECT) {
    let gearType = GearType.REVERB;
    switch (slot.dspKind) {
      case DspEffectKind.COMPRESSOR:
        gearType = GearType.COMPRESSOR;
        break;
      case DspEffectKind.CHORUS:
        gearType = GearType.CHORUS;
        break;
      case DspEffectKind.DELAY:
        gearType = GearType.DELAY;
        break;
      case DspEffectKind.WHAMMY:
        gearType = GearType.WHAMMY;
        break;
      case DspEffectKind.OCTAVER:
        gearType = GearType.OCTAVER;
        break;
      case DspEffectKind.REVERB:
      default:
        gearType = GearType.REVERB;
        break;
    }
    return { gearType, ...GEAR_TYPE_META[gearType] };
  }

  const resolvedCat = resolveCenasCategory(slot, acervoItems);
  if (resolvedCat === CenasCategory.AMP) {
    return { gearType: GearType.AMP_COMBO, ...GEAR_TYPE_META[GearType.AMP_COMBO] };
  }
  if (resolvedCat === CenasCategory.HEAD) {
    return { gearType: GearType.AMP_HEAD, ...GEAR_TYPE_META[GearType.AMP_HEAD] };
  }
  if (resolvedCat === CenasCategory.CAB_IR) {
    return { gearType: GearType.CABINET, ...GEAR_TYPE_META[GearType.CABINET] };
  }

  const matchedItem = acervoItems.find((i) => i.filePath === slot.namFilePath);
  if (matchedItem && matchedItem.gearType !== GearType.UNKNOWN) {
    return { gearType: matchedItem.gearType, ...GEAR_TYPE_META[matchedItem.gearType] };
  }

  const fallbackCat = matchedItem?.category ?? NamCategory.CABECOTES;
  const inferred = inferGearTypeFromName(
    `${slot.namModelName ?? ''} ${slot.title}`,
    fallbackCat
  );
  return { gearType: inferred, ...GEAR_TYPE_META[inferred] };
}

export function getGearSurfacePattern(gearType: GearType): string {
  switch (gearType) {
    case GearType.AMP_COMBO:
      return 'repeating-linear-gradient(0deg, #B8C0C8 0px, #B8C0C8 2px, #CBD3DC 2px, #CBD3DC 3px, #A5AEB8 3px, #A5AEB8 4px)';
    case GearType.AMP_HEAD:
    case GearType.HIGH_GAIN:
      return 'repeating-linear-gradient(0deg, #C29838 0px, #C29838 2px, #D6AE4F 2px, #D6AE4F 3px, #AA822B 3px, #AA822B 4px)';
    case GearType.CABINET:
      return 'repeating-linear-gradient(0deg, #4E2C1A 0px, #4E2C1A 3px, #3E2112 3px, #3E2112 5px, #5C3520 5px, #5C3520 6px)';
    default:
      return 'none';
  }
}

export function getCategorySurfacePattern(category: CenasCategory): string {
  switch (category) {
    case CenasCategory.AMP:
      return getGearSurfacePattern(GearType.AMP_COMBO);
    case CenasCategory.HEAD:
      return getGearSurfacePattern(GearType.AMP_HEAD);
    case CenasCategory.CAB_IR:
      return getGearSurfacePattern(GearType.CABINET);
    default:
      return 'none';
  }
}

export function resolveAssetHardwareColors(
  item: NamAssetItem,
  fallbackCat?: CenasCategory
): SlotHardwareColors {
  const cat = fallbackCat ?? resolveCenasCategoryFromAsset(item);
  if (cat === CenasCategory.AMP) {
    return { gearType: GearType.AMP_COMBO, ...GEAR_TYPE_META[GearType.AMP_COMBO] };
  }
  if (cat === CenasCategory.HEAD) {
    return { gearType: GearType.AMP_HEAD, ...GEAR_TYPE_META[GearType.AMP_HEAD] };
  }
  if (cat === CenasCategory.CAB_IR) {
    return { gearType: GearType.CABINET, ...GEAR_TYPE_META[GearType.CABINET] };
  }
  if (item.gearType !== GearType.UNKNOWN) {
    return { gearType: item.gearType, ...GEAR_TYPE_META[item.gearType] };
  }
  const inferred = inferGearTypeFromName(`${item.name} ${item.groupTitle ?? ''}`, item.category);
  if (inferred !== GearType.UNKNOWN) {
    return { gearType: inferred, ...GEAR_TYPE_META[inferred] };
  }
  const style = CENAS_CATEGORY_STYLES[cat];
  const mappedGear =
    cat === CenasCategory.PEDAL
      ? GearType.OVERDRIVE
      : cat === CenasCategory.DSP
        ? GearType.REVERB
        : GearType.AMP_HEAD;
  return {
    gearType: mappedGear,
    label: style.label,
    faceplate: style.fillColor,
    ink: style.textColor,
    accentBorder: style.accentColor,
    mutedBg: style.fillColor,
    kind: mappedGear === GearType.OVERDRIVE ? 'pedal' : 'amp',
  };
}

export function resolveCenasCategoryFromAsset(item: NamAssetItem): CenasCategory {
  if (item.category === NamCategory.PEDAIS) return CenasCategory.PEDAL;
  if (item.category === NamCategory.AMPS_COMPLETOS) return CenasCategory.AMP;
  if (item.category === NamCategory.CABECOTES) return CenasCategory.HEAD;
  if (item.category === NamCategory.GABINETES || item.category === NamCategory.IR) return CenasCategory.CAB_IR;
  const t = `${item.name} ${item.groupTitle ?? ''}`.toLowerCase();
  if (
    t.includes('pedal') ||
    t.includes('drive') ||
    t.includes('ts9') ||
    t.includes('fuzz') ||
    t.includes('muff') ||
    t.includes('dist') ||
    t.includes('rat') ||
    t.includes('boost') ||
    t.includes('flanger')
  )
    return CenasCategory.PEDAL;
  if (t.includes('combo') || t.includes('twin')) return CenasCategory.AMP;
  if (t.includes('head') || t.includes('cabeçote') || t.includes('plexi') || t.includes('5150')) return CenasCategory.HEAD;
  if (t.includes('cab') || t.includes('ir') || t.includes('4x12') || t.includes('v30')) return CenasCategory.CAB_IR;
  if (t.includes('rig')) return CenasCategory.AMP;
  return CenasCategory.HEAD;
}

export function resolveCenasCategory(slot: SlotState, acervoItems: NamAssetItem[]): CenasCategory {
  if (slot.dspKind !== null || slot.moduleType === SlotModuleType.DSP_EFFECT) return CenasCategory.DSP;
  const item = acervoItems.find((i) => i.filePath === slot.namFilePath);
  if (item?.category === NamCategory.PEDAIS) return CenasCategory.PEDAL;
  if (item?.category === NamCategory.AMPS_COMPLETOS) return CenasCategory.AMP;
  if (item?.category === NamCategory.CABECOTES) return CenasCategory.HEAD;
  if (item?.category === NamCategory.GABINETES || item?.category === NamCategory.IR) return CenasCategory.CAB_IR;
  const t = `${slot.title} ${slot.namModelName ?? ''}`.toLowerCase();
  if (
    t.includes('pedal') ||
    t.includes('drive') ||
    t.includes('ts9') ||
    t.includes('fuzz') ||
    t.includes('muff') ||
    t.includes('dist') ||
    t.includes('rat') ||
    t.includes('boost') ||
    t.includes('flanger')
  )
    return CenasCategory.PEDAL;
  if (t.includes('combo') || t.includes('twin')) return CenasCategory.AMP;
  if (t.includes('head') || t.includes('cabeçote') || t.includes('plexi') || t.includes('5150')) return CenasCategory.HEAD;
  if (t.includes('cab') || t.includes('ir') || t.includes('4x12') || t.includes('v30')) return CenasCategory.CAB_IR;
  if (t.includes('rig')) return CenasCategory.AMP;
  return CenasCategory.HEAD;
}

export function categoryAccentColor(cat: NamCategory): string {
  switch (cat) {
    case NamCategory.PEDAIS:
      return '#4ADE80';
    case NamCategory.CABECOTES:
      return '#F2CA63';
    case NamCategory.GABINETES:
    case NamCategory.IR:
      return '#C48B5C';
    case NamCategory.AMPS_COMPLETOS:
      return '#DCE3EA';
    case NamCategory.DSP:
      return '#A78BFA';
    default:
      return '#F8FAFC';
  }
}
