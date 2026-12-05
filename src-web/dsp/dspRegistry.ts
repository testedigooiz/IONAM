import { DspEffectKind, DspEffectsState, WhammyMode } from '../model/rigModels';

export interface DspParamDescriptor {
  key: string;
  label: string;
  min: number;
  max: number;
  step: number;
  unit?: string;
  decimals?: number;
  getValue: (dsp: DspEffectsState) => number;
  patchDsp: (dsp: DspEffectsState, value: number) => Partial<DspEffectsState>;
}

export interface DspModuleDescriptor {
  kind: DspEffectKind;
  shortBadge: string;
  titlePt: string;
  titleEn: string;
  descPt: string;
  descEn: string;
  accentColor: string;
  faceplateColor: string;
  textColor: string;
  estimatedLatencyMs: number;
  params: DspParamDescriptor[];
}

export const WHAMMY_MODE_PRESETS: Array<{ mode: WhammyMode; label: string; semitones: number }> = [
  { mode: '+2_OCT', label: '+2 OCT', semitones: 24 },
  { mode: '+1_OCT', label: '+1 OCT', semitones: 12 },
  { mode: '+5TH', label: '+5TH', semitones: 7 },
  { mode: 'DETUNE', label: 'DETUNE', semitones: 0.25 },
  { mode: '-5TH', label: '-5TH', semitones: -7 },
  { mode: '-1_OCT', label: '-1 OCT', semitones: -12 },
  { mode: '-2_OCT', label: '-2 OCT', semitones: -24 },
];

export const DSP_MODULES: Record<DspEffectKind, DspModuleDescriptor> = {
  [DspEffectKind.CHORUS]: {
    kind: DspEffectKind.CHORUS,
    shortBadge: 'CHORUS',
    titlePt: 'Chorus Analógico',
    titleEn: 'Analog Chorus',
    descPt: 'Modulação estéreo quente',
    descEn: 'Warm stereo modulation',
    accentColor: '#22D3EE',
    faceplateColor: '#0D7490',
    textColor: '#FFFFFF',
    estimatedLatencyMs: 1.4,
    params: [
      {
        key: 'rateHz',
        label: 'RATE',
        min: 0.1,
        max: 5.0,
        step: 0.05,
        unit: 'Hz',
        decimals: 2,
        getValue: (dsp) => dsp.chorus.rateHz,
        patchDsp: (dsp, value) => ({ chorus: { ...dsp.chorus, rateHz: value } }),
      },
      {
        key: 'depth',
        label: 'DEPTH',
        min: 0,
        max: 100,
        step: 1,
        unit: '%',
        decimals: 0,
        getValue: (dsp) => dsp.chorus.depth * 100,
        patchDsp: (dsp, value) => ({ chorus: { ...dsp.chorus, depth: value / 100 } }),
      },
      {
        key: 'tone',
        label: 'TONE',
        min: 0,
        max: 100,
        step: 1,
        unit: '%',
        decimals: 0,
        getValue: (dsp) => dsp.chorus.tone * 100,
        patchDsp: (dsp, value) => ({ chorus: { ...dsp.chorus, tone: value / 100 } }),
      },
      {
        key: 'mix',
        label: 'MIX',
        min: 0,
        max: 100,
        step: 1,
        unit: '%',
        decimals: 0,
        getValue: (dsp) => dsp.chorus.mix * 100,
        patchDsp: (dsp, value) => ({ chorus: { ...dsp.chorus, mix: value / 100 } }),
      },
    ],
  },
  [DspEffectKind.DELAY]: {
    kind: DspEffectKind.DELAY,
    shortBadge: 'DELAY',
    titlePt: 'Delay Digital',
    titleEn: 'Digital Delay',
    descPt: 'Eco com filtro analógico',
    descEn: 'Echo with analog tone filter',
    accentColor: '#60A5FA',
    faceplateColor: '#1D4B8F',
    textColor: '#FFFFFF',
    estimatedLatencyMs: 1.4,
    params: [
      {
        key: 'timeMs',
        label: 'TIME',
        min: 40,
        max: 1200,
        step: 5,
        unit: 'ms',
        decimals: 0,
        getValue: (dsp) => dsp.delay.timeMs,
        patchDsp: (dsp, value) => ({ delay: { ...dsp.delay, timeMs: value } }),
      },
      {
        key: 'feedback',
        label: 'FEEDBACK',
        min: 0,
        max: 85,
        step: 1,
        unit: '%',
        decimals: 0,
        getValue: (dsp) => dsp.delay.feedback * 100,
        patchDsp: (dsp, value) => ({ delay: { ...dsp.delay, feedback: value / 100 } }),
      },
      {
        key: 'tone',
        label: 'TONE',
        min: 0,
        max: 100,
        step: 1,
        unit: '%',
        decimals: 0,
        getValue: (dsp) => dsp.delay.tone * 100,
        patchDsp: (dsp, value) => ({ delay: { ...dsp.delay, tone: value / 100 } }),
      },
      {
        key: 'mix',
        label: 'MIX',
        min: 0,
        max: 100,
        step: 1,
        unit: '%',
        decimals: 0,
        getValue: (dsp) => dsp.delay.mix * 100,
        patchDsp: (dsp, value) => ({ delay: { ...dsp.delay, mix: value / 100 } }),
      },
    ],
  },
  [DspEffectKind.REVERB]: {
    kind: DspEffectKind.REVERB,
    shortBadge: 'REVERB',
    titlePt: 'Reverb Convolucional',
    titleEn: 'Convolution Reverb',
    descPt: 'Ambiência de estúdio',
    descEn: 'Studio room ambience',
    accentColor: '#A78BFA',
    faceplateColor: '#5B3B8C',
    textColor: '#FFFFFF',
    estimatedLatencyMs: 1.4,
    params: [
      {
        key: 'decaySec',
        label: 'DECAY',
        min: 0.4,
        max: 4.0,
        step: 0.1,
        unit: 's',
        decimals: 1,
        getValue: (dsp) => dsp.reverb.decaySec,
        patchDsp: (dsp, value) => ({ reverb: { ...dsp.reverb, decaySec: value } }),
      },
      {
        key: 'tone',
        label: 'TONE',
        min: 0,
        max: 100,
        step: 1,
        unit: '%',
        decimals: 0,
        getValue: (dsp) => dsp.reverb.tone * 100,
        patchDsp: (dsp, value) => ({ reverb: { ...dsp.reverb, tone: value / 100 } }),
      },
      {
        key: 'mix',
        label: 'MIX',
        min: 0,
        max: 100,
        step: 1,
        unit: '%',
        decimals: 0,
        getValue: (dsp) => dsp.reverb.mix * 100,
        patchDsp: (dsp, value) => ({ reverb: { ...dsp.reverb, mix: value / 100 } }),
      },
    ],
  },
  [DspEffectKind.COMPRESSOR]: {
    kind: DspEffectKind.COMPRESSOR,
    shortBadge: 'COMPRESSOR',
    titlePt: 'Comp Analógico',
    titleEn: 'Analog Compressor',
    descPt: 'Feed-forward, soft knee, 0 ms',
    descEn: 'Feed-forward, soft knee, 0 ms',
    accentColor: '#94A3B8',
    faceplateColor: '#4E607A',
    textColor: '#FFFFFF',
    estimatedLatencyMs: 0.6,
    params: [],
  },
  [DspEffectKind.WHAMMY]: {
    kind: DspEffectKind.WHAMMY,
    shortBadge: 'WHAMMY',
    titlePt: 'Whammy Pitch',
    titleEn: 'Whammy Pitch',
    descPt: 'WSOLA fase-alinhado ±2 oitavas',
    descEn: 'Phase-aligned WSOLA ±2 octaves',
    accentColor: '#818CF8',
    faceplateColor: '#4338CA',
    textColor: '#FFFFFF',
    estimatedLatencyMs: 5.5,
    params: [
      {
        key: 'pedal',
        label: 'PEDAL',
        min: 0,
        max: 100,
        step: 1,
        unit: '%',
        decimals: 0,
        getValue: (dsp) => dsp.whammy.pedal * 100,
        patchDsp: (dsp, value) => ({ whammy: { ...dsp.whammy, pedal: value / 100 } }),
      },
      {
        key: 'semitones',
        label: 'SHIFT',
        min: -24,
        max: 24,
        step: 1,
        unit: ' st',
        decimals: 0,
        getValue: (dsp) => dsp.whammy.semitones,
        patchDsp: (dsp, value) => ({ whammy: { ...dsp.whammy, semitones: value } }),
      },
      {
        key: 'dryMix',
        label: 'DRY MIX',
        min: 0,
        max: 100,
        step: 1,
        unit: '%',
        decimals: 0,
        getValue: (dsp) => dsp.whammy.dryMix * 100,
        patchDsp: (dsp, value) => ({ whammy: { ...dsp.whammy, dryMix: value / 100 } }),
      },
    ],
  },
  [DspEffectKind.OCTAVER]: {
    kind: DspEffectKind.OCTAVER,
    shortBadge: 'OCTAVER',
    titlePt: 'Octaver YIN',
    titleEn: 'YIN Octaver',
    descPt: 'Sub-oitavas YIN +1 / -1 / -2',
    descEn: 'YIN tracking -1 / -2 & +1 octaves',
    accentColor: '#5EEAD4',
    faceplateColor: '#0D9488',
    textColor: '#FFFFFF',
    estimatedLatencyMs: 4.5,
    params: [
      {
        key: 'sub1',
        label: 'SUB -1',
        min: 0,
        max: 100,
        step: 1,
        unit: '%',
        decimals: 0,
        getValue: (dsp) => dsp.octaver.sub1 * 100,
        patchDsp: (dsp, value) => ({ octaver: { ...dsp.octaver, sub1: value / 100 } }),
      },
      {
        key: 'sub2',
        label: 'SUB -2',
        min: 0,
        max: 100,
        step: 1,
        unit: '%',
        decimals: 0,
        getValue: (dsp) => dsp.octaver.sub2 * 100,
        patchDsp: (dsp, value) => ({ octaver: { ...dsp.octaver, sub2: value / 100 } }),
      },
      {
        key: 'octUp',
        label: 'OCT +1',
        min: 0,
        max: 100,
        step: 1,
        unit: '%',
        decimals: 0,
        getValue: (dsp) => dsp.octaver.octUp * 100,
        patchDsp: (dsp, value) => ({ octaver: { ...dsp.octaver, octUp: value / 100 } }),
      },
      {
        key: 'dry',
        label: 'DRY',
        min: 0,
        max: 100,
        step: 1,
        unit: '%',
        decimals: 0,
        getValue: (dsp) => dsp.octaver.dry * 100,
        patchDsp: (dsp, value) => ({ octaver: { ...dsp.octaver, dry: value / 100 } }),
      },
      {
        key: 'tone',
        label: 'TONE',
        min: 0,
        max: 100,
        step: 1,
        unit: '%',
        decimals: 0,
        getValue: (dsp) => dsp.octaver.tone * 100,
        patchDsp: (dsp, value) => ({ octaver: { ...dsp.octaver, tone: value / 100 } }),
      },
    ],
  },
};

export const DSP_MODULE_LIST: DspModuleDescriptor[] = Object.values(DSP_MODULES);

export function getDspModuleDescriptor(kind: DspEffectKind): DspModuleDescriptor {
  return DSP_MODULES[kind];
}
