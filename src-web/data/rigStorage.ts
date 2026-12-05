import JSZip from 'jszip';
import {
  AppChannelMode,
  AppLanguage,
  AudioInputSourceMode,
  CabSpeakerLayout,
  cloneDspEffects,
  cloneSlotState,
  COMPRESSOR_PRESETS,
  CompressorProfile,
  createEmptyScene,
  createEmptySlot,
  defaultDspEffects,
  defaultMasterIo,
  DspEffectKind,
  DspEffectsState,
  GEAR_TYPE_META,
  GearType,
  inferGearTypeFromName,
  InputRouteMode,
  isSlotOccupied,
  NamAssetItem,
  NamCategory,
  OutputRouteMode,
  resolveSlotDspParams,
  RigScene,
  RouteChangePolicy,
  SlotBypassState,
  SlotModuleType,
  SlotState,
} from '../model/rigModels';

export { inferGearTypeFromName };

const SCENES_KEY = 'tone3000_scenes_v1';
const ACERVO_KEY = 'tone3000_acervo_v1';
const PREFS_KEY = 'cordex_prefs_v1';
const IR_CACHE_KEY = 'cordex_ir_cache_v1';

export interface CordexPreferences {
  channelMode: AppChannelMode;
  hasBetaPass: boolean;
  language: AppLanguage;
  keepLiveInBackground: boolean;
  routeChangePolicy: RouteChangePolicy;
  safeStartInStandby: boolean;
  inputRoute: InputRouteMode;
  outputRoute: OutputRouteMode;
  audioInputSourceMode: AudioInputSourceMode;
  ecoModeEnabled: boolean;
  autoEcoProtection: boolean;
  lastSceneId: string | null;
}

export const defaultPreferences = (): CordexPreferences => ({
  channelMode: AppChannelMode.RELEASE,
  hasBetaPass: false,
  language: AppLanguage.SYSTEM,
  keepLiveInBackground: false,
  routeChangePolicy: RouteChangePolicy.REOPEN,
  safeStartInStandby: true,
  inputRoute: InputRouteMode.AUTO,
  outputRoute: OutputRouteMode.AUTO,
  audioInputSourceMode: 'test-riff',
  ecoModeEnabled: false,
  autoEcoProtection: true,
  lastSceneId: null,
});

export function loadPreferences(): CordexPreferences {
  try {
    const raw = localStorage.getItem(PREFS_KEY);
    if (!raw) return defaultPreferences();
    return { ...defaultPreferences(), ...JSON.parse(raw) };
  } catch {
    return defaultPreferences();
  }
}

export function savePreferences(prefs: CordexPreferences): void {
  try {
    localStorage.setItem(PREFS_KEY, JSON.stringify(prefs));
  } catch {
    // ignore storage quota errors
  }
}

export function createSeedAcervo(): NamAssetItem[] {
  return [
    {
      id: 'seed-ts9-clean',
      name: 'TS9 Green Overdrive - Drive 25',
      category: NamCategory.PEDAIS,
      filePath: 'builtin://pedals/ts9_drive25.nam',
      architecture: 'A1',
      modelWeightBadge: 'LITE',
      groupId: 'seed:ts9-green',
      groupTitle: 'TS9 Green Overdrive',
      variantLabel: 'Drive 25',
      isFavorite: false,
      gearType: GearType.OVERDRIVE,
      voicingHint: 'pedal',
    },
    {
      id: 'seed-ts9-mid',
      name: 'TS9 Green Overdrive - Drive 50',
      category: NamCategory.PEDAIS,
      filePath: 'builtin://pedals/ts9_drive50.nam',
      architecture: 'A1',
      modelWeightBadge: 'LITE',
      groupId: 'seed:ts9-green',
      groupTitle: 'TS9 Green Overdrive',
      variantLabel: 'Drive 50',
      isFavorite: true,
      gearType: GearType.OVERDRIVE,
      voicingHint: 'pedal',
    },
    {
      id: 'seed-ts9-hot',
      name: 'TS9 Green Overdrive - Boost 85',
      category: NamCategory.PEDAIS,
      filePath: 'builtin://pedals/ts9_boost85.nam',
      architecture: 'A1',
      modelWeightBadge: 'LITE',
      groupId: 'seed:ts9-green',
      groupTitle: 'TS9 Green Overdrive',
      variantLabel: 'Boost 85',
      isFavorite: false,
      gearType: GearType.OVERDRIVE,
      voicingHint: 'pedal',
    },
    {
      id: 'seed-fuzz-face',
      name: 'Silicon Fuzz Classic',
      category: NamCategory.PEDAIS,
      filePath: 'builtin://pedals/silicon_fuzz.nam',
      architecture: 'A1',
      modelWeightBadge: 'FULL',
      groupId: null,
      groupTitle: null,
      variantLabel: 'Silicon Fuzz Classic',
      isFavorite: false,
      gearType: GearType.FUZZ,
      voicingHint: 'highgain',
    },
    {
      id: 'seed-ep-booster',
      name: 'EP Clean Booster',
      category: NamCategory.PEDAIS,
      filePath: 'builtin://pedals/ep_booster.nam',
      architecture: 'A1',
      modelWeightBadge: 'LITE',
      groupId: null,
      groupTitle: null,
      variantLabel: 'EP Clean Booster',
      isFavorite: false,
      gearType: GearType.BOOSTER,
      voicingHint: 'clean',
    },
    {
      id: 'seed-ds1-dist',
      name: 'DS-1 Classic Distortion',
      category: NamCategory.PEDAIS,
      filePath: 'builtin://pedals/ds1_distortion.nam',
      architecture: 'A1',
      modelWeightBadge: 'LITE',
      groupId: null,
      groupTitle: null,
      variantLabel: 'DS-1 Classic Distortion',
      isFavorite: false,
      gearType: GearType.DISTORTION,
      voicingHint: 'highgain',
    },
    {
      id: 'seed-proco-rat',
      name: 'Pro Co Whiteface RAT - High Gain',
      category: NamCategory.PEDAIS,
      filePath: 'builtin://pedals/proco_whiteface_rat.nam',
      architecture: 'A1',
      modelWeightBadge: 'LITE',
      groupId: null,
      groupTitle: null,
      variantLabel: 'Pro Co Whiteface RAT',
      isFavorite: false,
      gearType: GearType.DISTORTION_HIGH_GAIN,
      voicingHint: 'highgain',
    },
    {
      id: 'seed-bf2-flanger',
      name: 'BF-2 Analog Flanger',
      category: NamCategory.PEDAIS,
      filePath: 'builtin://pedals/bf2_flanger.nam',
      architecture: 'A1',
      modelWeightBadge: 'LITE',
      groupId: null,
      groupTitle: null,
      variantLabel: 'BF-2 Analog Flanger',
      isFavorite: false,
      gearType: GearType.FLANGER,
      voicingHint: 'pedal',
    },
    {
      id: 'seed-plexi-normal',
      name: 'Plexi 1959 - Normal Ch',
      category: NamCategory.CABECOTES,
      filePath: 'builtin://heads/plexi_1959_normal.nam',
      architecture: 'A1',
      modelWeightBadge: 'FULL',
      groupId: 'seed:plexi-1959',
      groupTitle: 'Plexi 1959',
      variantLabel: 'Normal Ch',
      isFavorite: false,
      gearType: GearType.AMP_HEAD,
      voicingHint: 'crunch',
    },
    {
      id: 'seed-plexi-bright',
      name: 'Plexi 1959 - Bright Jumped',
      category: NamCategory.CABECOTES,
      filePath: 'builtin://heads/plexi_1959_bright.nam',
      architecture: 'A1',
      modelWeightBadge: 'FULL',
      groupId: 'seed:plexi-1959',
      groupTitle: 'Plexi 1959',
      variantLabel: 'Bright Jumped',
      isFavorite: true,
      gearType: GearType.AMP_HEAD,
      voicingHint: 'crunch',
    },
    {
      id: 'seed-5150-crunch',
      name: '5150 III Lead - Blue Crunch',
      category: NamCategory.CABECOTES,
      filePath: 'builtin://heads/5150_blue.nam',
      architecture: 'A2',
      modelWeightBadge: 'SLIM',
      groupId: 'seed:5150-iii',
      groupTitle: '5150 III Lead',
      variantLabel: 'Blue Crunch',
      isFavorite: false,
      gearType: GearType.HIGH_GAIN,
      voicingHint: 'highgain',
    },
    {
      id: 'seed-5150-red',
      name: '5150 III Lead - Red High Gain',
      category: NamCategory.CABECOTES,
      filePath: 'builtin://heads/5150_red.nam',
      architecture: 'A2',
      modelWeightBadge: 'FULL',
      groupId: 'seed:5150-iii',
      groupTitle: '5150 III Lead',
      variantLabel: 'Red High Gain',
      isFavorite: true,
      gearType: GearType.HIGH_GAIN,
      voicingHint: 'highgain',
    },
    {
      id: 'seed-twin-combo',
      name: 'Twin Reverb 65 Combo - Clean',
      category: NamCategory.AMPS_COMPLETOS,
      filePath: 'builtin://amps/twin_reverb_65.nam',
      architecture: 'A1',
      modelWeightBadge: 'FULL',
      groupId: 'seed:twin-65',
      groupTitle: 'Twin Reverb 65 Combo',
      variantLabel: 'Clean',
      isFavorite: true,
      gearType: GearType.AMP_COMBO,
      voicingHint: 'clean',
    },
    {
      id: 'seed-twin-edge',
      name: 'Twin Reverb 65 Combo - Edge Breakup',
      category: NamCategory.AMPS_COMPLETOS,
      filePath: 'builtin://amps/twin_reverb_edge.nam',
      architecture: 'A1',
      modelWeightBadge: 'FULL',
      groupId: 'seed:twin-65',
      groupTitle: 'Twin Reverb 65 Combo',
      variantLabel: 'Edge Breakup',
      isFavorite: false,
      gearType: GearType.AMP_COMBO,
      voicingHint: 'crunch',
    },
    {
      id: 'seed-v30-sm57',
      name: '4x12 V30 Cab IR - SM57 Center',
      category: NamCategory.IR,
      filePath: 'builtin://ir/4x12_v30_sm57.wav',
      architecture: 'IR',
      modelWeightBadge: 'WAV',
      groupId: 'seed:4x12-v30',
      groupTitle: '4x12 V30 Cab IR',
      variantLabel: 'SM57 Center',
      isFavorite: true,
      gearType: GearType.CABINET,
      voicingHint: 'cab',
    },
    {
      id: 'seed-v30-r121',
      name: '4x12 V30 Cab IR - R121 Warm',
      category: NamCategory.IR,
      filePath: 'builtin://ir/4x12_v30_r121.wav',
      architecture: 'IR',
      modelWeightBadge: 'WAV',
      groupId: 'seed:4x12-v30',
      groupTitle: '4x12 V30 Cab IR',
      variantLabel: 'R121 Warm',
      isFavorite: false,
      gearType: GearType.CABINET,
      voicingHint: 'cab',
    },
    {
      id: 'seed-djent-rig',
      name: 'Modern Djent Full Rig',
      category: NamCategory.AMPS_COMPLETOS,
      filePath: 'builtin://rigs/modern_djent_rig.nam',
      architecture: 'A2',
      modelWeightBadge: 'FULL',
      groupId: null,
      groupTitle: null,
      variantLabel: 'Modern Djent Full Rig',
      isFavorite: false,
      gearType: GearType.AMP_COMBO,
      voicingHint: 'highgain',
    },
  ];
}

export function createSeedScenes(acervo: NamAssetItem[]): RigScene[] {
  const find = (id: string) => acervo.find((i) => i.id === id);

  // Scene 1: Studio Clean (targets <= 20ms latency)
  const clean = createEmptyScene('Studio Clean', 'scene-studio-clean');
  const twin = find('seed-twin-combo');
  const v30 = find('seed-v30-sm57');
  const cleanSlots: SlotState[] = [];
  cleanSlots.push({
    ...createEmptySlot(cleanSlots.length),
    title: 'COMPRESSOR',
    moduleType: SlotModuleType.DSP_EFFECT,
    bypassState: SlotBypassState.ACTIVE,
    dspKind: DspEffectKind.COMPRESSOR,
    dspParams: {
      ...defaultDspEffects(),
      compressor: { ...COMPRESSOR_PRESETS[CompressorProfile.LIGHT] },
      compressorProfile: CompressorProfile.LIGHT,
    },
  });
  if (twin) {
    cleanSlots.push({
      ...createEmptySlot(cleanSlots.length),
      title: twin.name,
      moduleType: SlotModuleType.NAM_AMP,
      bypassState: SlotBypassState.ACTIVE,
      namModelName: twin.name,
      namFilePath: twin.filePath,
      namModelWeightBadge: twin.modelWeightBadge,
      namGroupId: twin.groupId,
      namGroupTitle: twin.groupTitle,
      namVariantLabel: twin.variantLabel,
      preGainDb: -2,
      bassDb: 1.5,
      midDb: -0.5,
      trebleDb: 2.0,
    });
  }
  if (v30) {
    cleanSlots.push({
      ...createEmptySlot(cleanSlots.length),
      title: v30.name,
      moduleType: SlotModuleType.NAM_AMP,
      bypassState: SlotBypassState.ACTIVE,
      namModelName: v30.name,
      namFilePath: v30.filePath,
      namModelWeightBadge: v30.modelWeightBadge,
      namGroupId: v30.groupId,
      namGroupTitle: v30.groupTitle,
      namVariantLabel: v30.variantLabel,
    });
  }
  const chorusIdx = cleanSlots.length;
  cleanSlots.push({
    ...createEmptySlot(chorusIdx),
    title: 'CHORUS',
    moduleType: SlotModuleType.DSP_EFFECT,
    bypassState: SlotBypassState.ACTIVE,
    dspKind: DspEffectKind.CHORUS,
    dspParams: defaultDspEffects(),
  });
  cleanSlots.push({
    ...createEmptySlot(cleanSlots.length),
    title: 'REVERB',
    moduleType: SlotModuleType.DSP_EFFECT,
    bypassState: SlotBypassState.ACTIVE,
    dspKind: DspEffectKind.REVERB,
    dspParams: defaultDspEffects(),
  });
  clean.slots = cleanSlots;
  clean.routingOrder = cleanSlots.map((_, i) => i);
  clean.dspEffects.compressorProfile = CompressorProfile.LIGHT;
  clean.dspEffects.compressor = { ...COMPRESSOR_PRESETS[CompressorProfile.LIGHT] };
  clean.subScenes.A = { id: 'A', routingOrder: [...clean.routingOrder], slots: clean.slots.map(cloneSlotState) };
  clean.subScenes.B = {
    id: 'B',
    routingOrder: [...clean.routingOrder],
    slots: clean.slots.map((s, idx) => {
      const cloned = cloneSlotState(s);
      return idx === chorusIdx ? { ...cloned, bypassState: SlotBypassState.TRUE_BYPASS } : cloned;
    }),
  };
  clean.subScenes.C = {
    id: 'C',
    routingOrder: [...clean.routingOrder],
    slots: clean.slots.map((s, idx) => {
      const cloned = cloneSlotState(s);
      return idx === 1 ? { ...cloned, preGainDb: 4, midDb: 2 } : cloned;
    }),
  };

  // Scene 2: British Crunch (targets <= 20ms latency)
  const crunch = createEmptyScene('British Crunch', 'scene-british-crunch');
  const ts9 = find('seed-ts9-mid');
  const plexi = find('seed-plexi-bright');
  const crunchSlots: SlotState[] = [];
  if (ts9) {
    crunchSlots.push({
      ...createEmptySlot(crunchSlots.length),
      title: ts9.name,
      moduleType: SlotModuleType.NAM_AMP,
      bypassState: SlotBypassState.ACTIVE,
      eqEnabled: false,
      gateEnabled: false,
      namModelName: ts9.name,
      namFilePath: ts9.filePath,
      namModelWeightBadge: ts9.modelWeightBadge,
      namGroupId: ts9.groupId,
      namGroupTitle: ts9.groupTitle,
      namVariantLabel: ts9.variantLabel,
      preGainDb: 3,
    });
  }
  const plexiIdx = crunchSlots.length;
  if (plexi) {
    crunchSlots.push({
      ...createEmptySlot(plexiIdx),
      title: plexi.name,
      moduleType: SlotModuleType.NAM_AMP,
      bypassState: SlotBypassState.ACTIVE,
      eqEnabled: true,
      gateEnabled: false,
      gateThresholdDb: -56,
      namModelName: plexi.name,
      namFilePath: plexi.filePath,
      namModelWeightBadge: plexi.modelWeightBadge,
      namGroupId: plexi.groupId,
      namGroupTitle: plexi.groupTitle,
      namVariantLabel: plexi.variantLabel,
      preGainDb: 4.5,
      bassDb: 1,
      midDb: 2.5,
      trebleDb: 1.5,
    });
  }
  if (v30) {
    crunchSlots.push({
      ...createEmptySlot(crunchSlots.length),
      title: v30.name,
      moduleType: SlotModuleType.NAM_AMP,
      bypassState: SlotBypassState.ACTIVE,
      eqEnabled: false,
      gateEnabled: false,
      namModelName: v30.name,
      namFilePath: v30.filePath,
      namModelWeightBadge: v30.modelWeightBadge,
      namGroupId: v30.groupId,
      namGroupTitle: v30.groupTitle,
      namVariantLabel: v30.variantLabel,
    });
  }
  crunchSlots.push({
    ...createEmptySlot(crunchSlots.length),
    title: 'DELAY',
    moduleType: SlotModuleType.DSP_EFFECT,
    bypassState: SlotBypassState.ACTIVE,
    dspKind: DspEffectKind.DELAY,
    dspParams: defaultDspEffects(),
  });
  crunch.slots = crunchSlots;
  crunch.routingOrder = crunchSlots.map((_, i) => i);
  crunch.subScenes.A = { id: 'A', routingOrder: [...crunch.routingOrder], slots: crunch.slots.map(cloneSlotState) };
  crunch.subScenes.B = {
    id: 'B',
    routingOrder: [...crunch.routingOrder],
    slots: crunch.slots.map((s, idx) => {
      const cloned = cloneSlotState(s);
      return idx === 0 ? { ...cloned, bypassState: SlotBypassState.TRUE_BYPASS } : cloned;
    }),
  };
  crunch.subScenes.C = {
    id: 'C',
    routingOrder: [...crunch.routingOrder],
    slots: crunch.slots.map((s, idx) => {
      const cloned = cloneSlotState(s);
      return idx === plexiIdx ? { ...cloned, masterLevelDb: 3.5 } : cloned;
    }),
  };

  // Scene 3: Modern High-Gain (targets <= 20ms latency)
  const highGain = createEmptyScene('Modern High-Gain', 'scene-modern-high-gain');
  const amp5150 = find('seed-5150-red');
  const highSlots: SlotState[] = [];
  if (ts9) {
    highSlots.push({
      ...createEmptySlot(highSlots.length),
      title: ts9.name,
      moduleType: SlotModuleType.NAM_AMP,
      bypassState: SlotBypassState.ACTIVE,
      eqEnabled: false,
      gateEnabled: false,
      gateThresholdDb: -48,
      namModelName: ts9.name,
      namFilePath: ts9.filePath,
      namModelWeightBadge: ts9.modelWeightBadge,
      namGroupId: ts9.groupId,
      namGroupTitle: ts9.groupTitle,
      namVariantLabel: ts9.variantLabel,
      preGainDb: 1.5,
      masterLevelDb: 2.0,
    });
  }
  if (amp5150) {
    highSlots.push({
      ...createEmptySlot(highSlots.length),
      title: amp5150.name,
      moduleType: SlotModuleType.NAM_AMP,
      bypassState: SlotBypassState.ACTIVE,
      eqEnabled: true,
      gateEnabled: false,
      gateThresholdDb: -46,
      namModelName: amp5150.name,
      namFilePath: amp5150.filePath,
      namModelWeightBadge: amp5150.modelWeightBadge,
      namGroupId: amp5150.groupId,
      namGroupTitle: amp5150.groupTitle,
      namVariantLabel: amp5150.variantLabel,
      preGainDb: 6.0,
      bassDb: 2.0,
      midDb: -1.5,
      trebleDb: 2.5,
    });
  }
  if (v30) {
    highSlots.push({
      ...createEmptySlot(highSlots.length),
      title: v30.name,
      moduleType: SlotModuleType.NAM_AMP,
      bypassState: SlotBypassState.ACTIVE,
      eqEnabled: false,
      gateEnabled: false,
      namModelName: v30.name,
      namFilePath: v30.filePath,
      namModelWeightBadge: v30.modelWeightBadge,
      namGroupId: v30.groupId,
      namGroupTitle: v30.groupTitle,
      namVariantLabel: v30.variantLabel,
    });
  }
  highSlots.push({
    ...createEmptySlot(highSlots.length),
    title: 'REVERB',
    moduleType: SlotModuleType.DSP_EFFECT,
    bypassState: SlotBypassState.ACTIVE,
    dspKind: DspEffectKind.REVERB,
    dspParams: defaultDspEffects(),
  });
  highGain.slots = highSlots;
  highGain.routingOrder = highSlots.map((_, i) => i);
  highGain.subScenes.A = {
    id: 'A',
    routingOrder: [...highGain.routingOrder],
    slots: highGain.slots.map(cloneSlotState),
  };
  highGain.subScenes.B = { id: 'B', routingOrder: [...highGain.routingOrder], slots: highGain.slots.map(cloneSlotState) };
  highGain.subScenes.C = { id: 'C', routingOrder: [...highGain.routingOrder], slots: highGain.slots.map(cloneSlotState) };

  return [clean, crunch, highGain];
}

export function loadAcervo(): NamAssetItem[] {
  try {
    const raw = localStorage.getItem(ACERVO_KEY);
    if (!raw) {
      const seeded = createSeedAcervo();
      saveAcervo(seeded);
      return seeded;
    }
    const parsed = JSON.parse(raw) as NamAssetItem[];
    return Array.isArray(parsed) && parsed.length > 0 ? parsed : createSeedAcervo();
  } catch {
    return createSeedAcervo();
  }
}

export function saveAcervo(items: NamAssetItem[]): void {
  try {
    localStorage.setItem(ACERVO_KEY, JSON.stringify(items));
  } catch {
    // ignore
  }
}

export function loadScenes(acervo: NamAssetItem[]): RigScene[] {
  try {
    const raw = localStorage.getItem(SCENES_KEY);
    if (!raw) {
      const seeded = createSeedScenes(acervo);
      saveScenes(seeded);
      return seeded;
    }
    const parsed = JSON.parse(raw) as RigScene[];
    if (!Array.isArray(parsed) || parsed.length === 0) {
      const seeded = createSeedScenes(acervo);
      saveScenes(seeded);
      return seeded;
    }
    return parsed.map((scene) => normalizeScene(scene));
  } catch {
    return createSeedScenes(acervo);
  }
}

export function saveScenes(scenes: RigScene[]): void {
  try {
    localStorage.setItem(SCENES_KEY, JSON.stringify(scenes));
  } catch {
    // ignore
  }
}

function compactSlotsAndOrder(
  rawSlots: SlotState[] | undefined,
  rawOrder: number[] | undefined,
  fallbackDsp: DspEffectsState
): { slots: SlotState[]; routingOrder: number[] } {
  const source = Array.isArray(rawSlots) ? rawSlots : [];
  const indexMap = new Map<number, number>();
  const compacted: SlotState[] = [];

  source.forEach((slot, arrIdx) => {
    if (isSlotOccupied(slot)) {
      const oldIdx = typeof slot.slotIndex === 'number' ? slot.slotIndex : arrIdx;
      const newIdx = compacted.length;
      indexMap.set(oldIdx, newIdx);
      indexMap.set(arrIdx, newIdx);
      const isDsp = slot.moduleType === SlotModuleType.DSP_EFFECT || slot.dspKind !== null;
      const cloned = cloneSlotState(slot);
      compacted.push({
        ...cloned,
        slotIndex: newIdx,
        dspParams: isDsp ? resolveSlotDspParams(cloned, fallbackDsp) : cloned.dspParams,
      });
    }
  });

  const nextOrder: number[] = [];
  const seen = new Set<number>();
  if (Array.isArray(rawOrder)) {
    for (const oldIdx of rawOrder) {
      const mapped = indexMap.get(oldIdx);
      if (mapped !== undefined && !seen.has(mapped)) {
        seen.add(mapped);
        nextOrder.push(mapped);
      }
    }
  }
  for (let i = 0; i < compacted.length; i++) {
    if (!seen.has(i)) {
      seen.add(i);
      nextOrder.push(i);
    }
  }

  return { slots: compacted, routingOrder: nextOrder };
}

export function normalizeScene(scene: RigScene): RigScene {
  const normalizedDsp = cloneDspEffects(scene.dspEffects);
  const main = compactSlotsAndOrder(scene.slots, scene.routingOrder, normalizedDsp);
  const subA = compactSlotsAndOrder(
    scene.subScenes?.A?.slots ?? scene.slots,
    scene.subScenes?.A?.routingOrder ?? scene.routingOrder,
    normalizedDsp
  );
  const subB = compactSlotsAndOrder(
    scene.subScenes?.B?.slots ?? scene.slots,
    scene.subScenes?.B?.routingOrder ?? scene.routingOrder,
    normalizedDsp
  );
  const subC = compactSlotsAndOrder(
    scene.subScenes?.C?.slots ?? scene.slots,
    scene.subScenes?.C?.routingOrder ?? scene.routingOrder,
    normalizedDsp
  );

  return {
    ...scene,
    masterIo: { ...defaultMasterIo(), ...(scene.masterIo ?? {}) },
    dspEffects: normalizedDsp,
    slots: main.slots,
    routingOrder: main.routingOrder,
    addAnchor: scene.addAnchor ?? null,
    subScenes: {
      A: { id: 'A', routingOrder: subA.routingOrder, slots: subA.slots, addAnchor: scene.subScenes?.A?.addAnchor ?? null },
      B: { id: 'B', routingOrder: subB.routingOrder, slots: subB.slots, addAnchor: scene.subScenes?.B?.addAnchor ?? null },
      C: { id: 'C', routingOrder: subC.routingOrder, slots: subC.slots, addAnchor: scene.subScenes?.C?.addAnchor ?? null },
    },
  };
}

// Store imported WAV IRs in memory + lightweight localStorage base64 cache
const irDataCache = new Map<string, ArrayBuffer>();

export function getCachedIrBuffer(filePath: string): ArrayBuffer | undefined {
  if (irDataCache.has(filePath)) return irDataCache.get(filePath);
  try {
    const raw = localStorage.getItem(IR_CACHE_KEY);
    if (!raw) return undefined;
    const map = JSON.parse(raw) as Record<string, string>;
    const b64 = map[filePath];
    if (!b64) return undefined;
    const bin = atob(b64);
    const bytes = new Uint8Array(bin.length);
    for (let i = 0; i < bin.length; i++) bytes[i] = bin.charCodeAt(i);
    irDataCache.set(filePath, bytes.buffer);
    return bytes.buffer;
  } catch {
    return undefined;
  }
}

function storeIrBuffer(filePath: string, buf: ArrayBuffer): void {
  irDataCache.set(filePath, buf);
  if (buf.byteLength > 350_000) return; // keep localStorage safe
  try {
    const raw = localStorage.getItem(IR_CACHE_KEY);
    const map: Record<string, string> = raw ? JSON.parse(raw) : {};
    const bytes = new Uint8Array(buf);
    let bin = '';
    for (let i = 0; i < bytes.length; i++) bin += String.fromCharCode(bytes[i]);
    map[filePath] = btoa(bin);
    localStorage.setItem(IR_CACHE_KEY, JSON.stringify(map));
  } catch {
    // ignore quota
  }
}

const CAB_SPEAKER_KEYS = new Set([
  'speaker_config',
  'speakerconfig',
  'speaker_layout',
  'speakerlayout',
  'speakers',
  'speaker',
  'speaker_count',
  'speakercount',
  'speakers_count',
  'num_speakers',
  'cab',
  'cabinet',
  'cab_type',
  'cabtype',
  'cabinet_type',
  'cabinettype',
  'model',
  'description',
  'name',
  'title',
  'gear',
  'rig',
]);

function parseSpeakerLayoutString(raw: string): CabSpeakerLayout | undefined {
  const s = raw.trim().toLowerCase();
  if (!s) return undefined;
  if (/\b1\s*[x×]\s*2\b/.test(s) || /\b2\s*[x×]\s*(?:12|10|15|8)\b/.test(s) || /\b2\s*speakers?\b/.test(s)) {
    return '1x2';
  }
  if (/\b2\s*[x×]\s*1\b/.test(s)) {
    return '2x1';
  }
  if (/\b1\s*[x×]\s*(?:1|8|10|12|15)\b/.test(s) || /\b1\s*speakers?\b/.test(s)) {
    return '1x1';
  }
  if (/\b(?:2\s*[x×]\s*2|4\s*[x×]\s*(?:12|10|8|15))\b/.test(s) || /\b4\s*speakers?\b/.test(s)) {
    return '2x2';
  }
  return undefined;
}

export function extractCabSpeakerLayoutFromJson(parsed: unknown): CabSpeakerLayout | undefined {
  if (!parsed || typeof parsed !== 'object') return undefined;

  const visit = (node: unknown, depth: number, inMetadataContainer: boolean): CabSpeakerLayout | undefined => {
    if (depth > 4 || node === null || node === undefined) return undefined;
    if (Array.isArray(node)) {
      if (node.length > 24) return undefined; // never scan weight arrays
      for (const item of node) {
        if (typeof item === 'string') {
          const hit = parseSpeakerLayoutString(item);
          if (hit) return hit;
        } else if (item && typeof item === 'object') {
          const hit = visit(item, depth + 1, inMetadataContainer);
          if (hit) return hit;
        }
      }
      return undefined;
    }
    if (typeof node !== 'object') return undefined;

    const obj = node as Record<string, unknown>;
    for (const [key, val] of Object.entries(obj)) {
      const k = key.toLowerCase();
      if (k === 'weights' || k === 'weight' || k === 'sample_rate') continue;

      if (typeof val === 'number' && (k.includes('speaker') || k === 'num_speakers')) {
        if (val === 1) return '1x1';
        if (val === 2) return '1x2';
        if (val === 4) return '2x2';
      }

      if (typeof val === 'string' && (CAB_SPEAKER_KEYS.has(k) || inMetadataContainer)) {
        const hit = parseSpeakerLayoutString(val);
        if (hit) return hit;
      }

      if (val && typeof val === 'object') {
        const isMetaContainer =
          inMetadataContainer || k === 'metadata' || k === 'info' || k === 'cab' || k === 'cabinet';
        const hit = visit(val, depth + 1, isMetaContainer);
        if (hit) return hit;
      }
    }
    return undefined;
  };

  return visit(parsed, 0, false);
}

export function parseNamJsonMetadata(
  rawText: string,
  fileName: string
): {
  architecture: string;
  weightBadge: string;
  voicingHint: NamAssetItem['voicingHint'];
  cabSpeakerLayout?: CabSpeakerLayout;
} {
  try {
    const parsed = JSON.parse(rawText);
    const archRaw = String(parsed.architecture ?? '').toLowerCase();
    const configStr = JSON.stringify(parsed.config ?? {});
    const isA2 = archRaw.includes('a2') || configStr.includes('Slimmable');
    const architecture = isA2 ? 'A2' : 'A1';

    let weightBadge = 'FULL';
    if (configStr.includes('SlimmableContainer')) {
      weightBadge = 'SLIM';
    } else {
      const channels = parsed?.config?.layers?.[0]?.channels ?? parsed?.config?.channels ?? 16;
      if (typeof channels === 'number' && channels < 14) {
        weightBadge = 'LITE';
      }
    }

    const lower = fileName.toLowerCase();
    let voicingHint: NamAssetItem['voicingHint'] = 'crunch';
    if (lower.includes('clean') || lower.includes('twin') || lower.includes('jazz')) voicingHint = 'clean';
    else if (lower.includes('5150') || lower.includes('high') || lower.includes('lead') || lower.includes('metal'))
      voicingHint = 'highgain';
    else if (lower.includes('ts9') || lower.includes('od') || lower.includes('drive')) voicingHint = 'pedal';
    else if (lower.includes('cab') || lower.includes('ir')) voicingHint = 'cab';

    const cabSpeakerLayout = extractCabSpeakerLayoutFromJson(parsed);

    return { architecture, weightBadge, voicingHint, cabSpeakerLayout };
  } catch {
    return { architecture: 'A1', weightBadge: 'FULL', voicingHint: 'crunch' };
  }
}

const PEDAL_META_KEYS = new Set([
  'metadata',
  'info',
  'tags',
  'tag',
  'gear_type',
  'geartype',
  'gear_model',
  'gearmodel',
  'gear_make',
  'gearmake',
  'tone_type',
  'tonetype',
  'distortion_type',
  'distortiontype',
  'gain_level',
  'gainlevel',
  'gain',
  'pedal',
  'effect',
  'category',
  'type',
  'description',
  'notes',
  'model',
  'title',
  'name',
  'gear',
  'rig',
]);

function collectJsonPedalMetadataStrings(parsed: unknown): string[] {
  if (!parsed || typeof parsed !== 'object') return [];
  const collected: string[] = [];

  const visit = (node: unknown, depth: number, inMetaContainer: boolean): void => {
    if (depth > 4 || node === null || node === undefined) return;
    if (Array.isArray(node)) {
      if (node.length > 24) return;
      for (const item of node) {
        if (typeof item === 'string' && inMetaContainer) {
          collected.push(item);
        } else if (item && typeof item === 'object') {
          visit(item, depth + 1, inMetaContainer);
        }
      }
      return;
    }
    if (typeof node !== 'object') return;

    const obj = node as Record<string, unknown>;
    for (const [key, val] of Object.entries(obj)) {
      const k = key.toLowerCase();
      if (k === 'weights' || k === 'weight' || k === 'sample_rate' || k === 'config' || k === 'layers') {
        continue;
      }
      if (typeof val === 'string' && (PEDAL_META_KEYS.has(k) || inMetaContainer)) {
        collected.push(val);
      } else if (val && typeof val === 'object') {
        const nextMeta =
          inMetaContainer ||
          k === 'metadata' ||
          k === 'info' ||
          k === 'tags' ||
          k === 'tag' ||
          k === 'gear' ||
          k === 'rig' ||
          k === 'pedal' ||
          k === 'effect';
        visit(val, depth + 1, nextMeta);
      }
    }
  };

  visit(parsed, 0, false);
  return collected;
}

function classifyPedalOrGearText(
  rawText: string,
  targetCategory: NamCategory,
  allowCategoryDefaultForDistortion: boolean
): { type: GearType; ambiguousDistortion: boolean } {
  const t = rawText.toLowerCase().trim();
  if (!t) return { type: GearType.UNKNOWN, ambiguousDistortion: false };

  // Fuzz -> ALWAYS Red
  if (/\b(fuzz|muff|fuzz\s*face|tone\s*bender)\b/.test(t) || t.includes('fuzz') || t.includes('muff')) {
    return { type: GearType.FUZZ, ambiguousDistortion: false };
  }

  // Overdrive -> ALWAYS Green regardless of gain modifiers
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
    return { type: GearType.OVERDRIVE, ambiguousDistortion: false };
  }

  // Modulation / Time / Utility pedals
  if (t.includes('flanger') || t.includes('bf-2') || t.includes('bf2') || t.includes('bf-3')) {
    return { type: GearType.FLANGER, ambiguousDistortion: false };
  }
  if (t.includes('whammy') || t.includes('pitch')) {
    return { type: GearType.WHAMMY, ambiguousDistortion: false };
  }
  if (t.includes('octav') || t.includes('pog') || t.includes('oc-2') || t.includes('oc2') || t.includes('oc-5')) {
    return { type: GearType.OCTAVER, ambiguousDistortion: false };
  }
  if (t.includes('chorus') || t.includes('ce-2') || t.includes('ce2') || t.includes('small clone')) {
    return { type: GearType.CHORUS, ambiguousDistortion: false };
  }
  if (t.includes('delay') || t.includes('dd-3') || t.includes('dd3') || t.includes('echo')) {
    return { type: GearType.DELAY, ambiguousDistortion: false };
  }
  if (t.includes('reverb') || t.includes('hall') || t.includes('plate') || t.includes('spring')) {
    return { type: GearType.REVERB, ambiguousDistortion: false };
  }
  if (t.includes('booster') || t.includes('boost') || t.includes('micro amp') || t.includes('klon') || t.includes('ep ')) {
    return { type: GearType.BOOSTER, ambiguousDistortion: false };
  }
  if (t.includes('gate')) {
    return { type: GearType.NOISE_GATE, ambiguousDistortion: false };
  }
  if (t.includes('comp')) {
    return { type: GearType.COMPRESSOR, ambiguousDistortion: false };
  }
  if (t.includes('preamp') || t.includes('pre amp') || t.includes('pre-amp')) {
    return { type: GearType.PRE_AMP, ambiguousDistortion: false };
  }

  const isNonPedalCategory =
    targetCategory === NamCategory.CABECOTES ||
    targetCategory === NamCategory.AMPS_COMPLETOS ||
    targetCategory === NamCategory.GABINETES ||
    targetCategory === NamCategory.IR;

  const hasDistWord = /\bdist(?:ortion)?\b/.test(t) || t.includes('dist');
  const hasHighGainTerm = /\b(high[\s_-]*gain|hi[\s_-]*gain|modern|metal|heavy|ultra|extreme|shred)\b/.test(t);
  const hasRatOrHighGainPedal =
    /\b(pro\s*co|proco|whiteface|turbo\s*rat|dirty\s*rat|rat|hm-?2|mt-?2|metal\s*zone|heavy\s*metal|ml-?2|md-?2|be-?od|revv|riot|shredmaster)\b/.test(
      t
    );
  const hasClassicPedalOrTerm =
    /\b(ds-?1|ds-?2|distortion\+|mxr\s*dist|classic|classica|clássica|vintage|crunch|low[\s_-]*gain|mid[\s_-]*gain)\b/.test(
      t
    );

  if (!isNonPedalCategory || hasDistWord || hasRatOrHighGainPedal) {
    if (hasRatOrHighGainPedal || ((hasDistWord || allowCategoryDefaultForDistortion) && hasHighGainTerm)) {
      return { type: GearType.DISTORTION_HIGH_GAIN, ambiguousDistortion: false };
    }
    if ((hasDistWord || allowCategoryDefaultForDistortion) && hasClassicPedalOrTerm) {
      return { type: GearType.DISTORTION, ambiguousDistortion: false };
    }
    if (/\b(ds-?1|ds-?2|distortion\+|mxr\s*dist)\b/.test(t)) {
      return { type: GearType.DISTORTION, ambiguousDistortion: false };
    }
    if (hasDistWord) {
      return { type: GearType.UNKNOWN, ambiguousDistortion: true };
    }
  }

  // Amps / Heads / Cabinets
  if (t.includes('5150') || t.includes('recto') || t.includes('diezel') || t.includes('djent')) {
    return { type: GearType.HIGH_GAIN, ambiguousDistortion: false };
  }
  if (t.includes('combo') || t.includes('twin') || t.includes('deluxe') || t.includes('ac30') || t.includes('tweed')) {
    return { type: GearType.AMP_COMBO, ambiguousDistortion: false };
  }
  if (t.includes('cab') || t.includes('4x12') || t.includes('2x12') || t.includes('v30') || t.includes('.wav')) {
    return { type: GearType.CABINET, ambiguousDistortion: false };
  }
  if (t.includes('head') || t.includes('plexi') || t.includes('jcm') || t.includes('cabeçote')) {
    return { type: GearType.AMP_HEAD, ambiguousDistortion: false };
  }

  return { type: GearType.UNKNOWN, ambiguousDistortion: false };
}

export function analyzeNamPedalJsonMetadata(
  rawText: string,
  combinedName: string,
  targetCategory: NamCategory
): { resolvedGearType: GearType; needsDistortionChoice: boolean } {
  let jsonText = '';
  try {
    const parsed = JSON.parse(rawText);
    jsonText = collectJsonPedalMetadataStrings(parsed).join(' ').trim();
  } catch {
    jsonText = '';
  }

  if (jsonText.length > 0) {
    const jsonRes = classifyPedalOrGearText(jsonText, targetCategory, targetCategory === NamCategory.PEDAIS);
    if (jsonRes.type !== GearType.UNKNOWN) {
      return { resolvedGearType: jsonRes.type, needsDistortionChoice: false };
    }
    if (jsonRes.ambiguousDistortion) {
      return { resolvedGearType: GearType.UNKNOWN, needsDistortionChoice: true };
    }
  }

  const nameRes = classifyPedalOrGearText(combinedName, targetCategory, false);
  if (nameRes.type !== GearType.UNKNOWN) {
    return { resolvedGearType: nameRes.type, needsDistortionChoice: false };
  }
  if (nameRes.ambiguousDistortion || targetCategory === NamCategory.PEDAIS) {
    return { resolvedGearType: GearType.UNKNOWN, needsDistortionChoice: true };
  }

  return {
    resolvedGearType: inferGearTypeFromName(combinedName, targetCategory),
    needsDistortionChoice: false,
  };
}

export async function inspectImportNeedsDistortionChoice(
  files: FileList | File[],
  targetCategory: NamCategory,
  chosenGearType: GearType
): Promise<{ needsChoice: boolean; sampleName: string }> {
  if (chosenGearType !== GearType.UNKNOWN) {
    return { needsChoice: false, sampleName: '' };
  }

  const fileArray = Array.from(files);
  for (const file of fileArray) {
    const lower = file.name.toLowerCase();
    if (lower.endsWith('.nam') || lower.endsWith('.json')) {
      const text = await file.text();
      const cleanName = file.name.replace(/\.(nam|json)$/i, '');
      const analysis = analyzeNamPedalJsonMetadata(text, cleanName, targetCategory);
      if (analysis.needsDistortionChoice) {
        return { needsChoice: true, sampleName: cleanName };
      }
    } else if (lower.endsWith('.zip')) {
      try {
        const zipBuf = await file.arrayBuffer();
        const zip = await JSZip.loadAsync(zipBuf);
        const packName = file.name.replace(/\.zip$/i, '');
        const entries = Object.values(zip.files).filter((f) => !f.dir);
        for (const entry of entries) {
          const entryLower = entry.name.toLowerCase();
          if (entryLower.endsWith('.nam') || entryLower.endsWith('.json')) {
            const text = await entry.async('text');
            const entryParts = entry.name.split('/').filter(Boolean);
            const baseName = entryParts[entryParts.length - 1] ?? entry.name;
            const subFolder = entryParts.length >= 2 ? entryParts[entryParts.length - 2] : packName;
            const cleanName = baseName.replace(/\.(nam|json)$/i, '');
            const analysis = analyzeNamPedalJsonMetadata(text, `${subFolder} ${cleanName}`, targetCategory);
            if (analysis.needsDistortionChoice) {
              return { needsChoice: true, sampleName: cleanName };
            }
          }
        }
      } catch {
        // ignore invalid zip during pre-inspection
      }
    }
  }

  return { needsChoice: false, sampleName: '' };
}

export async function importFilesToAcervo(
  files: FileList | File[],
  targetCategory: NamCategory,
  chosenGearType: GearType,
  distortionChoiceOverride?: GearType
): Promise<NamAssetItem[]> {
  const results: NamAssetItem[] = [];
  const fileArray = Array.from(files);
  const batchStamp = Date.now();

  const resolveRelativeDir = (relPath: string | undefined): { key: string; title: string } | null => {
    if (!relPath) return null;
    const parts = relPath.split('/').filter(Boolean);
    if (parts.length < 2) return null;
    const folderTitle = parts[parts.length - 2];
    const folderPath = parts.slice(0, -1).join('/').toLowerCase();
    return { key: folderPath, title: folderTitle };
  };

  const resolveEffectiveCategory = (resolvedGear: GearType, usedOverride: boolean): NamCategory => {
    const baseCat = targetCategory === NamCategory.TODOS ? NamCategory.CABECOTES : targetCategory;
    if (
      GEAR_TYPE_META[resolvedGear].kind === 'pedal' &&
      (usedOverride ||
        chosenGearType === GearType.UNKNOWN ||
        targetCategory === NamCategory.TODOS ||
        targetCategory === NamCategory.IMPORTADOS)
    ) {
      return NamCategory.PEDAIS;
    }
    return baseCat;
  };

  const dirCounts = new Map<string, number>();
  for (const file of fileArray) {
    const lower = file.name.toLowerCase();
    if (lower.endsWith('.nam') || lower.endsWith('.json') || lower.endsWith('.wav')) {
      const rel = (file as File & { webkitRelativePath?: string }).webkitRelativePath;
      const dir = resolveRelativeDir(rel);
      if (dir) {
        dirCounts.set(dir.key, (dirCounts.get(dir.key) ?? 0) + 1);
      }
    }
  }

  for (const file of fileArray) {
    const lower = file.name.toLowerCase();
    const rel = (file as File & { webkitRelativePath?: string }).webkitRelativePath;
    const dir = resolveRelativeDir(rel);
    const hasDirGroup = dir !== null && (dirCounts.get(dir.key) ?? 0) >= 2;
    const dirGroupId = hasDirGroup ? `dir:${dir.key}` : null;
    const dirGroupTitle = hasDirGroup ? dir.title : null;

    if (lower.endsWith('.nam') || lower.endsWith('.json')) {
      const text = await file.text();
      const cleanName = file.name.replace(/\.(nam|json)$/i, '');
      const meta = parseNamJsonMetadata(text, cleanName);
      let finalGearType = chosenGearType;
      let usedOverride = false;
      if (chosenGearType === GearType.UNKNOWN) {
        const analysis = analyzeNamPedalJsonMetadata(text, `${dirGroupTitle ?? ''} ${cleanName}`, targetCategory);
        if (analysis.needsDistortionChoice) {
          finalGearType = distortionChoiceOverride ?? GearType.DISTORTION;
          usedOverride = true;
        } else {
          finalGearType = analysis.resolvedGearType;
        }
      }
      const item: NamAssetItem = {
        id: crypto.randomUUID(),
        name: cleanName,
        category: resolveEffectiveCategory(finalGearType, usedOverride),
        filePath: `local://nam/${batchStamp}_${rel || file.name}`,
        architecture: meta.architecture,
        modelWeightBadge: meta.weightBadge,
        groupId: dirGroupId,
        groupTitle: dirGroupTitle,
        variantLabel: cleanName,
        isFavorite: false,
        gearType: finalGearType,
        voicingHint: meta.voicingHint,
        cabSpeakerLayout: meta.cabSpeakerLayout,
      };
      results.push(item);
    } else if (lower.endsWith('.wav')) {
      const buf = await file.arrayBuffer();
      const cleanName = file.name.replace(/\.wav$/i, '');
      const filePath = `local://ir/${batchStamp}_${rel || file.name}`;
      storeIrBuffer(filePath, buf);
      results.push({
        id: crypto.randomUUID(),
        name: cleanName,
        category: targetCategory === NamCategory.TODOS ? NamCategory.IR : targetCategory,
        filePath,
        architecture: 'IR',
        modelWeightBadge: 'WAV',
        groupId: dirGroupId,
        groupTitle: dirGroupTitle,
        variantLabel: cleanName,
        isFavorite: false,
        gearType: chosenGearType === GearType.UNKNOWN ? GearType.CABINET : chosenGearType,
        voicingHint: 'cab',
      });
    } else if (lower.endsWith('.zip')) {
      const zipBuf = await file.arrayBuffer();
      const zip = await JSZip.loadAsync(zipBuf);
      const packName = file.name.replace(/\.zip$/i, '');
      const entries = Object.values(zip.files).filter((f) => !f.dir);
      for (const entry of entries) {
        const entryLower = entry.name.toLowerCase();
        const entryParts = entry.name.split('/').filter(Boolean);
        const baseName = entryParts[entryParts.length - 1] ?? entry.name;
        const subFolder = entryParts.length >= 2 ? entryParts[entryParts.length - 2] : packName;
        const groupId = `zip:${packName.toLowerCase()}:${subFolder.toLowerCase()}:${batchStamp}`;

        if (entryLower.endsWith('.nam') || entryLower.endsWith('.json')) {
          const text = await entry.async('text');
          const cleanName = baseName.replace(/\.(nam|json)$/i, '');
          const meta = parseNamJsonMetadata(text, cleanName);
          let finalGearType = chosenGearType;
          let usedOverride = false;
          if (chosenGearType === GearType.UNKNOWN) {
            const analysis = analyzeNamPedalJsonMetadata(text, `${subFolder} ${cleanName}`, targetCategory);
            if (analysis.needsDistortionChoice) {
              finalGearType = distortionChoiceOverride ?? GearType.DISTORTION;
              usedOverride = true;
            } else {
              finalGearType = analysis.resolvedGearType;
            }
          }
          results.push({
            id: crypto.randomUUID(),
            name: cleanName,
            category: resolveEffectiveCategory(finalGearType, usedOverride),
            filePath: `local://zip/${groupId}/${baseName}`,
            architecture: meta.architecture,
            modelWeightBadge: meta.weightBadge,
            groupId,
            groupTitle: subFolder,
            variantLabel: cleanName,
            isFavorite: false,
            gearType: finalGearType,
            voicingHint: meta.voicingHint,
            cabSpeakerLayout: meta.cabSpeakerLayout,
          });
        } else if (entryLower.endsWith('.wav')) {
          const buf = await entry.async('arraybuffer');
          const cleanName = baseName.replace(/\.wav$/i, '');
          const filePath = `local://zip-ir/${groupId}/${baseName}`;
          storeIrBuffer(filePath, buf);
          results.push({
            id: crypto.randomUUID(),
            name: cleanName,
            category: targetCategory === NamCategory.TODOS ? NamCategory.IR : targetCategory,
            filePath,
            architecture: 'IR',
            modelWeightBadge: 'WAV',
            groupId,
            groupTitle: subFolder,
            variantLabel: cleanName,
            isFavorite: false,
            gearType: chosenGearType === GearType.UNKNOWN ? GearType.CABINET : chosenGearType,
            voicingHint: 'cab',
          });
        }
      }
    }
  }

  return results;
}
