import test from 'node:test';
import assert from 'node:assert/strict';
import {
  buildRailPageItems,
  buildStageLanes,
  computeLaneCapacities,
  moveSlotToStageCoord,
  RAIL_SLOTS_PER_PAGE,
  reorderChainSlot,
  resolveStageMetrics,
  resolveTemplateSlots,
  summarizeSubScene,
} from './cenasChainLogic';
import {
  createEmptySlot,
  DSP_KIND_LABEL,
  DspEffectKind,
  GearType,
  NamAssetItem,
  NamCategory,
  SlotBypassState,
  SlotModuleType,
} from '../../model/rigModels';

const SAMPLE_ACERVO: NamAssetItem[] = [
  {
    id: 'p1',
    name: 'Tube Screamer TS9',
    category: NamCategory.PEDAIS,
    filePath: '/pedals/ts9.nam',
    architecture: 'NAM',
    modelWeightBadge: 'SLIM',
    groupId: 'g-ts9',
    groupTitle: 'TS9',
    variantLabel: 'Stock',
    isFavorite: false,
    gearType: GearType.OVERDRIVE,
    voicingHint: 'pedal',
  },
  {
    id: 'h1',
    name: 'Fender Twin Clean',
    category: NamCategory.AMPS_COMPLETOS,
    filePath: '/amps/twin.nam',
    architecture: 'A2',
    modelWeightBadge: 'FULL',
    groupId: 'g-twin',
    groupTitle: 'Twin',
    variantLabel: 'Bright',
    isFavorite: true,
    gearType: GearType.AMP_COMBO,
    voicingHint: 'clean',
  },
  {
    id: 'h2',
    name: '5150 Red Channel',
    category: NamCategory.CABECOTES,
    filePath: '/heads/5150.nam',
    architecture: 'A2',
    modelWeightBadge: 'FULL',
    groupId: 'g-5150',
    groupTitle: '5150',
    variantLabel: 'Red',
    isFavorite: false,
    gearType: GearType.HIGH_GAIN,
    voicingHint: 'highgain',
  },
  {
    id: 'c1',
    name: '4x12 V30 SM57',
    category: NamCategory.IR,
    filePath: '/ir/v30.wav',
    architecture: 'WAV',
    modelWeightBadge: 'IR',
    groupId: 'g-v30',
    groupTitle: 'V30',
    variantLabel: 'Cap Edge',
    isFavorite: false,
    gearType: GearType.CABINET,
    voicingHint: 'cab',
  },
];

test('resolveStageMetrics adapts from 3-per-row minimum (9) on phone up to 20 on desktop while keeping legible widths', () => {
  const desktop = resolveStageMetrics(1296, 680);
  assert.equal(desktop.isCompact, false);
  assert.equal(desktop.cardWidthPx, 156);
  assert.equal(desktop.cardHeightPx, 122);
  assert.deepEqual(desktop.capacities, { lane1: 7, lane2: 7, lane3: 6, total: 20 });

  const phone800 = resolveStageMetrics(708, 200);
  assert.equal(phone800.isCompact, true);
  assert.equal(phone800.cardWidthPx, 168);
  assert.equal(phone800.cardHeightPx, 64);
  assert.deepEqual(phone800.capacities, { lane1: 3, lane2: 3, lane3: 3, total: 9 });

  const ultraShort = resolveStageMetrics(708, 120);
  assert.equal(ultraShort.cardHeightPx, 64);

  const phone915 = resolveStageMetrics(823, 252);
  assert.equal(phone915.isCompact, true);
  assert.deepEqual(phone915.capacities, { lane1: 4, lane2: 4, lane3: 3, total: 11 });
});

test('buildStageLanes supports hidden sparse coordinates, movable + Inserir, and hides + at full capacity (9 on phone)', () => {
  const caps = computeLaneCapacities(708, 200); // 3+3+3 = 9
  const emptyLanes = buildStageLanes([], caps);
  assert.equal(emptyLanes.occupiedCount, 0);
  assert.equal(emptyLanes.lane1[0].kind, 'add');
  assert.equal(emptyLanes.lane1.filter((c) => c.kind === 'empty').length, 2);
  assert.equal(emptyLanes.lane2.every((c) => c.kind === 'empty'), true);
  assert.equal(emptyLanes.lane3.every((c) => c.kind === 'empty'), true);

  // Economic rig on Lane 1 + bypassed Reverb near OUT on Lane 3 + custom addAnchor on Lane 2
  const sparseSlots = [
    {
      ...createEmptySlot(0),
      moduleType: SlotModuleType.DSP_EFFECT,
      bypassState: SlotBypassState.ACTIVE,
      dspKind: DspEffectKind.COMPRESSOR,
      title: 'COMPRESSOR',
      stagePosition: { lane: 0 as const, col: 0 },
    },
    {
      ...createEmptySlot(1),
      moduleType: SlotModuleType.DSP_EFFECT,
      bypassState: SlotBypassState.TRUE_BYPASS,
      dspKind: DspEffectKind.REVERB,
      title: 'REVERB',
      stagePosition: { lane: 2 as const, col: 2 },
    },
  ];
  const sparseLayout = buildStageLanes(sparseSlots, caps, { lane: 1, col: 1 });
  assert.equal(sparseLayout.lane1[0].kind, 'slot');
  assert.equal(sparseLayout.lane1[1].kind, 'empty');
  assert.equal(sparseLayout.lane2[1].kind, 'add');
  assert.equal(sparseLayout.lane3[2].kind, 'slot');

  const nineSlots = Array.from({ length: 9 }, (_, i) => ({
    ...createEmptySlot(i),
    moduleType: SlotModuleType.DSP_EFFECT,
    bypassState: SlotBypassState.ACTIVE,
    dspKind: DspEffectKind.DELAY,
    title: `Delay ${i + 1}`,
  }));
  const fullLayout = buildStageLanes(nineSlots, caps);
  assert.equal(fullLayout.occupiedCount, 9);
  assert.equal(fullLayout.resolvedAddCoord, null);
  assert.ok(fullLayout.lanes.flat().every((item) => item.kind === 'slot'));
});

test('moveSlotToStageCoord places modules on hidden empty cells and keeps audio routingOrder in reading order', () => {
  const caps = computeLaneCapacities(708, 200); // 3+3+3
  const slots = [
    {
      ...createEmptySlot(0),
      moduleType: SlotModuleType.DSP_EFFECT,
      bypassState: SlotBypassState.ACTIVE,
      dspKind: DspEffectKind.COMPRESSOR,
      title: 'COMPRESSOR',
      stagePosition: { lane: 0 as const, col: 0 },
    },
    {
      ...createEmptySlot(1),
      moduleType: SlotModuleType.DSP_EFFECT,
      bypassState: SlotBypassState.ACTIVE,
      dspKind: DspEffectKind.REVERB,
      title: 'REVERB',
      stagePosition: { lane: 0 as const, col: 1 },
    },
  ];

  // Move COMP (slot 0) past REVERB onto Lane 3 near OUT -> audio order becomes [1, 0]
  const moved = moveSlotToStageCoord(slots, 0, { lane: 2, col: 2 }, caps, { lane: 0, col: 2 });
  assert.deepEqual(moved.slots[0].stagePosition, { lane: 2, col: 2 });
  assert.deepEqual(moved.slots[1].stagePosition, { lane: 0, col: 1 });
  assert.deepEqual(moved.routingOrder, [1, 0]);
});

test('reorderChainSlot moves modules to any target position or end without dropping items', () => {
  const order = [0, 1, 2, 3];
  assert.deepEqual(reorderChainSlot(order, 0, 3), [1, 2, 3, 0]);
  assert.deepEqual(reorderChainSlot(order, 3, 1), [0, 3, 1, 2]);
  assert.deepEqual(reorderChainSlot(order, 1, -1), [0, 2, 3, 1]);
  assert.deepEqual(reorderChainSlot(order, 2, 2), [0, 1, 2, 3]);
});

test('buildRailPageItems fills empty scene with primary add slot and structured wire slots', () => {
  const res = buildRailPageItems([], 0, RAIL_SLOTS_PER_PAGE);
  assert.equal(res.totalPages, 1);
  assert.equal(res.occupiedCount, 0);
  assert.equal(res.cells.length, 6);
  assert.equal(res.cells[0].kind, 'add');
  assert.equal(res.cells[1].kind, 'wire');
  assert.equal(res.cells[5].kind, 'wire');
});

test('resolveTemplateSlots enforces per-category EQ and OFF-first Gate defaults', () => {
  const crunchSlots = resolveTemplateSlots('crunch', SAMPLE_ACERVO);
  assert.equal(crunchSlots.length, 4);
  assert.equal(crunchSlots[0].eqEnabled, false);
  assert.equal(crunchSlots[0].gateEnabled, false);
  assert.equal(crunchSlots[1].eqEnabled, true);
  assert.equal(crunchSlots[1].gateEnabled, false);
  assert.equal(crunchSlots[2].eqEnabled, false);
  assert.equal(crunchSlots[2].gateEnabled, false);
  assert.equal(crunchSlots[3].dspKind, DspEffectKind.DELAY);
});

test('summarizeSubScene reports empty state and active count clearly', () => {
  const emptySummary = summarizeSubScene({ id: 'B', routingOrder: [], slots: [] }, SAMPLE_ACERVO);
  assert.equal(emptySummary.totalCount, 0);
  assert.match(emptySummary.summaryTextPt, /Vazia/);

  const crunchSlots = resolveTemplateSlots('highgain', SAMPLE_ACERVO);
  crunchSlots[0].bypassState = SlotBypassState.TRUE_BYPASS;
  const activeSummary = summarizeSubScene(
    { id: 'A', routingOrder: [0, 1, 2], slots: crunchSlots },
    SAMPLE_ACERVO
  );
  assert.equal(activeSummary.totalCount, 3);
  assert.equal(activeSummary.activeCount, 2);
  assert.match(activeSummary.summaryTextPt, /2\/3 ativos/);
});

test('resolveSlotHardwareColors maps all hardware types with vivid opaque ink and unified master designs', async () => {
  const { resolveSlotHardwareColors, NamCategory: Cat } = await import('../../model/rigModels');

  const cases: Array<{
    name: string;
    category: typeof Cat[keyof typeof Cat];
    gearType: GearType;
    dspKind?: DspEffectKind;
    expectedBg: string;
    expectedInk: string;
    expectedAccent: string;
  }> = [
    { name: 'TS9 Green Overdrive - Boost 85', category: Cat.PEDAIS, gearType: GearType.OVERDRIVE, expectedBg: '#1E6F3A', expectedInk: '#FFFFFF', expectedAccent: '#4ADE80' },
    { name: 'EP Clean Booster', category: Cat.PEDAIS, gearType: GearType.BOOSTER, expectedBg: '#B8144E', expectedInk: '#FFFFFF', expectedAccent: '#F472B6' },
    { name: 'DS-1 Classic Distortion', category: Cat.PEDAIS, gearType: GearType.DISTORTION, expectedBg: '#C84A12', expectedInk: '#FFFFFF', expectedAccent: '#FB923C' },
    { name: 'Pro Co Whiteface RAT - High Gain', category: Cat.PEDAIS, gearType: GearType.DISTORTION_HIGH_GAIN, expectedBg: '#EAE2CC', expectedInk: '#14120E', expectedAccent: '#FACC15' },
    { name: 'BF-2 Analog Flanger', category: Cat.PEDAIS, gearType: GearType.FLANGER, expectedBg: '#7D266B', expectedInk: '#FFFFFF', expectedAccent: '#E879F9' },
    { name: 'Custom Pre Amp Drive', category: Cat.PEDAIS, gearType: GearType.PRE_AMP, expectedBg: '#5B8728', expectedInk: '#FFFFFF', expectedAccent: '#A3E635' },
    { name: 'Smart Noise Gate', category: Cat.PEDAIS, gearType: GearType.NOISE_GATE, expectedBg: '#526075', expectedInk: '#FFFFFF', expectedAccent: '#CBD5E1' },
    { name: 'COMPRESSOR', category: Cat.DSP, gearType: GearType.COMPRESSOR, dspKind: DspEffectKind.COMPRESSOR, expectedBg: '#4E607A', expectedInk: '#FFFFFF', expectedAccent: '#94A3B8' },
    { name: 'CHORUS', category: Cat.DSP, gearType: GearType.CHORUS, dspKind: DspEffectKind.CHORUS, expectedBg: '#0D7490', expectedInk: '#FFFFFF', expectedAccent: '#22D3EE' },
    { name: 'Silicon Fuzz Classic', category: Cat.PEDAIS, gearType: GearType.FUZZ, expectedBg: '#9E1B24', expectedInk: '#FFFFFF', expectedAccent: '#FB7185' },
    { name: 'Twin Reverb 65 Combo - Clean', category: Cat.AMPS_COMPLETOS, gearType: GearType.AMP_COMBO, expectedBg: '#B8C0C8', expectedInk: '#0D1117', expectedAccent: '#DCE3EA' },
    { name: '4x12 V30 Cab IR - SM57 Center', category: Cat.IR, gearType: GearType.CABINET, expectedBg: '#4E2C1A', expectedInk: '#FAF5EF', expectedAccent: '#C48B5C' },
    { name: 'Plexi 1959 - Normal Ch', category: Cat.CABECOTES, gearType: GearType.AMP_HEAD, expectedBg: '#C29838', expectedInk: '#12100B', expectedAccent: '#F2CA63' },
    { name: '5150 III Lead - Red High Gain', category: Cat.CABECOTES, gearType: GearType.HIGH_GAIN, expectedBg: '#C29838', expectedInk: '#12100B', expectedAccent: '#F2CA63' },
    { name: 'DELAY', category: Cat.DSP, gearType: GearType.DELAY, dspKind: DspEffectKind.DELAY, expectedBg: '#1D4B8F', expectedInk: '#FFFFFF', expectedAccent: '#60A5FA' },
    { name: 'REVERB', category: Cat.DSP, gearType: GearType.REVERB, dspKind: DspEffectKind.REVERB, expectedBg: '#5B3B8C', expectedInk: '#FFFFFF', expectedAccent: '#A78BFA' },
  ];

  const items: NamAssetItem[] = cases
    .map((c, idx) => ({ c, idx }))
    .filter(({ c }) => !c.dspKind)
    .map(({ c, idx }) => ({
      id: `item-${idx}`,
      name: c.name,
      category: c.category,
      filePath: `/test/${idx}.nam`,
      architecture: 'A1',
      modelWeightBadge: 'LITE',
      groupId: null,
      groupTitle: null,
      variantLabel: c.name,
      isFavorite: false,
      gearType: c.gearType,
    }));

  cases.forEach((c, idx) => {
    const slot = c.dspKind
      ? {
          ...createEmptySlot(idx),
          moduleType: SlotModuleType.DSP_EFFECT,
          bypassState: SlotBypassState.ACTIVE,
          dspKind: c.dspKind,
          title: c.name,
        }
      : {
          ...createEmptySlot(idx),
          moduleType: SlotModuleType.NAM_AMP,
          bypassState: SlotBypassState.ACTIVE,
          namModelName: c.name,
          namFilePath: `/test/${idx}.nam`,
          title: c.name,
        };
    const colors = resolveSlotHardwareColors(slot, items);
    assert.equal(colors.faceplate, c.expectedBg, `faceplate mismatch for ${c.name}`);
    assert.equal(colors.ink, c.expectedInk, `ink mismatch for ${c.name}`);
    assert.equal(colors.accentBorder, c.expectedAccent, `accentBorder mismatch for ${c.name}`);
  });

  // Fallback name inference when item is not in acervoItems
  const fallbackFuzz = resolveSlotHardwareColors(
    {
      ...createEmptySlot(99),
      moduleType: SlotModuleType.NAM_AMP,
      bypassState: SlotBypassState.ACTIVE,
      namModelName: 'Modern Extreme Big Muff Fuzz',
      namFilePath: '/unlisted/muff.nam',
      title: 'Modern Extreme Big Muff Fuzz',
    },
    items
  );
  assert.equal(fallbackFuzz.faceplate, '#9E1B24');

  const fallbackHighGainOverdrive = resolveSlotHardwareColors(
    {
      ...createEmptySlot(100),
      moduleType: SlotModuleType.NAM_AMP,
      bypassState: SlotBypassState.ACTIVE,
      namModelName: 'High Gain TS9 Overdrive',
      namFilePath: '/unlisted/ts9_hot.nam',
      title: 'High Gain TS9 Overdrive',
    },
    items
  );
  assert.equal(fallbackHighGainOverdrive.gearType, GearType.OVERDRIVE);
  assert.equal(fallbackHighGainOverdrive.faceplate, '#1E6F3A');
  assert.equal(DSP_KIND_LABEL[DspEffectKind.COMPRESSOR], 'COMPRESSOR');
});

test('extractCabSpeakerLayoutFromJson and parseNamJsonMetadata read speaker layout strictly from JSON metadata', async () => {
  const { extractCabSpeakerLayoutFromJson, parseNamJsonMetadata } = await import('../../data/rigStorage');

  assert.equal(extractCabSpeakerLayoutFromJson({ metadata: { speaker_config: '1x2' } }), '1x2');
  assert.equal(extractCabSpeakerLayoutFromJson({ metadata: { cab_type: '2x12 V30' } }), '1x2');
  assert.equal(extractCabSpeakerLayoutFromJson({ info: { speaker_config: '2x1' } }), '2x1');
  assert.equal(extractCabSpeakerLayoutFromJson({ metadata: { speaker_config: '1x1' } }), '1x1');
  assert.equal(extractCabSpeakerLayoutFromJson({ metadata: { cabinet: '4x12 Greenback' } }), '2x2');
  assert.equal(extractCabSpeakerLayoutFromJson({ metadata: { speaker_count: 2 } }), '1x2');

  const metaWithSpeaker = parseNamJsonMetadata(
    JSON.stringify({ architecture: 'WaveNet', metadata: { speaker_config: '1x2' } }),
    'Custom_Cab.nam'
  );
  assert.equal(metaWithSpeaker.cabSpeakerLayout, '1x2');

  // Never infer speaker layout from filename when JSON metadata omits it
  const metaWithoutSpeaker = parseNamJsonMetadata(
    JSON.stringify({ architecture: 'WaveNet', config: { channels: 16 }, weights: [1, 2, 3] }),
    'Marshall_2x12_V30.nam'
  );
  assert.equal(metaWithoutSpeaker.cabSpeakerLayout, undefined);
});

test('analyzeNamPedalJsonMetadata and inspectImportNeedsDistortionChoice enforce pedal colors and prompt on missing classic vs high-gain info', async () => {
  const {
    analyzeNamPedalJsonMetadata,
    importFilesToAcervo,
    inspectImportNeedsDistortionChoice,
  } = await import('../../data/rigStorage');

  // Overdrive is always Green regardless of gain modifiers
  const hotOverdrive = analyzeNamPedalJsonMetadata(
    JSON.stringify({ metadata: { tone_type: 'High Gain Overdrive' } }),
    'Pedal_Capture',
    NamCategory.PEDAIS
  );
  assert.equal(hotOverdrive.resolvedGearType, GearType.OVERDRIVE);
  assert.equal(hotOverdrive.needsDistortionChoice, false);

  // Fuzz is always Red regardless of modern/high-gain modifiers
  const modernFuzz = analyzeNamPedalJsonMetadata(
    JSON.stringify({ metadata: { gear_model: 'Modern High Gain Fuzz' } }),
    'Pedal_Capture',
    NamCategory.PEDAIS
  );
  assert.equal(modernFuzz.resolvedGearType, GearType.FUZZ);
  assert.equal(modernFuzz.needsDistortionChoice, false);

  // Pro Co RAT / high gain distortion JSON resolves automatically to DISTORTION_HIGH_GAIN
  const ratJson = analyzeNamPedalJsonMetadata(
    JSON.stringify({ metadata: { gear_model: 'Pro Co RAT' } }),
    'Unknown_Pedal',
    NamCategory.PEDAIS
  );
  assert.equal(ratJson.resolvedGearType, GearType.DISTORTION_HIGH_GAIN);
  assert.equal(ratJson.needsDistortionChoice, false);

  // Classic distortion JSON resolves automatically to DISTORTION (Orange)
  const classicJson = analyzeNamPedalJsonMetadata(
    JSON.stringify({ metadata: { tone_type: 'Classic Distortion' } }),
    'Unknown_Pedal',
    NamCategory.PEDAIS
  );
  assert.equal(classicJson.resolvedGearType, GearType.DISTORTION);
  assert.equal(classicJson.needsDistortionChoice, false);

  // Ambiguous distortion JSON without classic/high-gain info triggers user prompt
  const ambiguousDist = analyzeNamPedalJsonMetadata(
    JSON.stringify({ metadata: { tone_type: 'distortion' } }),
    'Mystery_Box',
    NamCategory.CABECOTES
  );
  assert.equal(ambiguousDist.needsDistortionChoice, true);

  // PEDAIS capture with empty metadata also triggers prompt instead of guessing color
  const emptyPedalMeta = analyzeNamPedalJsonMetadata(
    JSON.stringify({ architecture: 'WaveNet', config: { channels: 12 }, weights: [0.1, 0.2] }),
    'Custom_Pedal_A',
    NamCategory.PEDAIS
  );
  assert.equal(emptyPedalMeta.needsDistortionChoice, true);

  // File-level inspection & override import flow
  const ambiguousFile = new File(
    [JSON.stringify({ architecture: 'WaveNet', metadata: { category: 'distortion' } })],
    'Mystery_Distortion.nam',
    { type: 'application/json' }
  );
  const promptResult = await inspectImportNeedsDistortionChoice(
    [ambiguousFile],
    NamCategory.CABECOTES,
    GearType.UNKNOWN
  );
  assert.equal(promptResult.needsChoice, true);
  assert.equal(promptResult.sampleName, 'Mystery_Distortion');

  // Explicit gear selection bypasses prompt
  const explicitResult = await inspectImportNeedsDistortionChoice(
    [ambiguousFile],
    NamCategory.CABECOTES,
    GearType.DISTORTION
  );
  assert.equal(explicitResult.needsChoice, false);

  // Applying DISTORTION_HIGH_GAIN choice promotes category to PEDAIS and stores Pro Co RAT gearType
  const importedRat = await importFilesToAcervo(
    [ambiguousFile],
    NamCategory.CABECOTES,
    GearType.UNKNOWN,
    GearType.DISTORTION_HIGH_GAIN
  );
  assert.equal(importedRat.length, 1);
  assert.equal(importedRat[0].category, NamCategory.PEDAIS);
  assert.equal(importedRat[0].gearType, GearType.DISTORTION_HIGH_GAIN);
});

test('Whammy and Octaver DSP modules resolve distinct hardware colors, presets, and legacy scene defaults', async () => {
  const { createEmptyScene, resolveSlotHardwareColors } = await import('../../model/rigModels');
  const { DSP_MODULES, WHAMMY_MODE_PRESETS } = await import('../../dsp/dspRegistry');
  const { normalizeScene } = await import('../../data/rigStorage');

  assert.equal(DSP_KIND_LABEL[DspEffectKind.WHAMMY], 'WHAMMY');
  assert.equal(DSP_KIND_LABEL[DspEffectKind.OCTAVER], 'OCTAVER');

  const whammyColors = resolveSlotHardwareColors(
    {
      ...createEmptySlot(0),
      moduleType: SlotModuleType.DSP_EFFECT,
      bypassState: SlotBypassState.ACTIVE,
      dspKind: DspEffectKind.WHAMMY,
      title: 'WHAMMY',
    },
    []
  );
  assert.equal(whammyColors.faceplate, '#4338CA');
  assert.equal(whammyColors.accentBorder, '#818CF8');
  assert.equal(whammyColors.ink, '#FFFFFF');

  const octaverColors = resolveSlotHardwareColors(
    {
      ...createEmptySlot(1),
      moduleType: SlotModuleType.DSP_EFFECT,
      bypassState: SlotBypassState.ACTIVE,
      dspKind: DspEffectKind.OCTAVER,
      title: 'OCTAVER',
    },
    []
  );
  assert.equal(octaverColors.faceplate, '#0D9488');
  assert.equal(octaverColors.accentBorder, '#5EEAD4');
  assert.equal(octaverColors.ink, '#FFFFFF');

  assert.equal(WHAMMY_MODE_PRESETS.length, 7);
  assert.equal(WHAMMY_MODE_PRESETS[0].semitones, 24);
  assert.equal(WHAMMY_MODE_PRESETS[6].semitones, -24);
  assert.equal(DSP_MODULES[DspEffectKind.WHAMMY].params.length, 3);
  assert.equal(DSP_MODULES[DspEffectKind.OCTAVER].params.length, 5);

  const legacyScene = createEmptyScene('Legacy Rig');
  const legacyRaw = {
    ...legacyScene,
    dspEffects: {
      chorus: legacyScene.dspEffects.chorus,
      delay: legacyScene.dspEffects.delay,
      reverb: legacyScene.dspEffects.reverb,
      compressor: legacyScene.dspEffects.compressor,
      compressorProfile: legacyScene.dspEffects.compressorProfile,
    },
  } as unknown as ReturnType<typeof createEmptyScene>;

  const hydrated = normalizeScene(legacyRaw);
  assert.equal(hydrated.dspEffects.whammy.mode, '+1_OCT');
  assert.equal(hydrated.dspEffects.whammy.semitones, 12);
  assert.equal(hydrated.dspEffects.octaver.sub1, 0.55);
  assert.equal(hydrated.dspEffects.octaver.dry, 0.85);
});



