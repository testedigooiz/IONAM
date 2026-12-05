import {
  CenasCategory,
  createEmptySlot,
  defaultDspEffects,
  DSP_KIND_LABEL,
  DspEffectKind,
  getCategoryControls,
  isSlotOccupied,
  NamAssetItem,
  NamCategory,
  resolveCenasCategory,
  resolveCenasCategoryFromAsset,
  SlotBypassState,
  SlotModuleType,
  SlotState,
  SubSceneState,
} from '../../model/rigModels';

export const RAIL_SLOTS_PER_PAGE = 6;

export type CenasInspectTarget =
  | { kind: 'input' }
  | { kind: 'output' }
  | { kind: 'slot'; slotIndex: number };

export type RailCell =
  | { kind: 'slot'; slot: SlotState; orderIdx: number; positionIndex: number }
  | { kind: 'add'; targetSlotIndex: number; positionIndex: number }
  | { kind: 'wire'; targetSlotIndex: number; positionIndex: number };

export interface RailPageResult {
  cells: RailCell[];
  page: number;
  totalPages: number;
  occupiedCount: number;
}

export function buildRailPageItems(
  orderedSlots: SlotState[],
  requestedPage: number,
  slotsPerPage: number = RAIL_SLOTS_PER_PAGE
): RailPageResult {
  const occupiedSlots = orderedSlots.filter((s) => isSlotOccupied(s));
  const occupiedCount = occupiedSlots.length;
  const totalRealNodes = occupiedCount + 1;
  const totalPages = Math.max(1, Math.ceil(totalRealNodes / slotsPerPage));
  const safePage = Math.max(0, Math.min(requestedPage, totalPages - 1));

  const start = safePage * slotsPerPage;
  const cells: RailCell[] = [];

  for (let offset = 0; offset < slotsPerPage; offset++) {
    const absPos = start + offset;
    if (absPos < occupiedCount) {
      cells.push({
        kind: 'slot',
        slot: occupiedSlots[absPos],
        orderIdx: absPos,
        positionIndex: absPos,
      });
    } else if (absPos === occupiedCount) {
      cells.push({
        kind: 'add',
        targetSlotIndex: occupiedCount,
        positionIndex: absPos,
      });
    } else {
      cells.push({
        kind: 'wire',
        targetSlotIndex: occupiedCount,
        positionIndex: absPos,
      });
    }
  }

  return {
    cells,
    page: safePage,
    totalPages,
    occupiedCount,
  };
}

export type StageLaneIndex = 0 | 1 | 2;

export interface StageCellCoord {
  lane: StageLaneIndex;
  col: number;
}

export type StageLaneItem =
  | { kind: 'slot'; slot: SlotState; orderIdx: number; coord: StageCellCoord }
  | { kind: 'add'; targetSlotIndex: number; coord: StageCellCoord }
  | { kind: 'empty'; coord: StageCellCoord };

export interface StageLanesLayout {
  lanes: [StageLaneItem[], StageLaneItem[], StageLaneItem[]];
  lane1: StageLaneItem[];
  lane2: StageLaneItem[];
  lane3: StageLaneItem[];
  occupiedCount: number;
  resolvedPositions: Map<number, StageCellCoord>;
  resolvedAddCoord: StageCellCoord | null;
}

export interface LaneCapacities {
  lane1: number;
  lane2: number;
  lane3: number;
  total: number;
}

export interface StageMetrics {
  isCompact: boolean;
  cardWidthPx: number;
  cardHeightPx: number;
  terminalWidthPx: number;
  terminalHeightPx: number;
  gapPx: number;
  laneIndentPx: number;
  capacities: LaneCapacities;
}

export const STAGE_CARD_WIDTH_PX = 148;
export const STAGE_TERMINAL_WIDTH_PX = 88;
export const STAGE_GAP_PX = 12;

export function resolveStageMetrics(
  stageInnerWidthPx: number,
  stageInnerHeightPx: number = 600
): StageMetrics {
  const isCompact = stageInnerHeightPx < 340 || stageInnerWidthPx < 860;
  const isNarrow = stageInnerWidthPx < 660;
  const cardWidthPx = isNarrow
    ? Math.max(132, Math.min(156, Math.floor((stageInnerWidthPx - 140) / 2)))
    : isCompact
      ? 168
      : 156;
  const cardHeightPx = isCompact
    ? Math.max(64, Math.min(88, Math.floor((stageInnerHeightPx - 22) / 3)))
    : 122;
  const terminalWidthPx = isNarrow ? 56 : isCompact ? 68 : STAGE_TERMINAL_WIDTH_PX;
  const terminalHeightPx = cardHeightPx;
  const gapPx = isNarrow ? 6 : isCompact ? 10 : STAGE_GAP_PX;
  const laneIndentPx = terminalWidthPx + gapPx;

  const pitch = cardWidthPx + gapPx;
  const minPerLane = isNarrow ? 1 : 3;
  const lane1 = Math.max(minPerLane, Math.floor((stageInnerWidthPx - laneIndentPx + gapPx) / pitch));
  const lane2 = lane1;
  const lane3 = Math.max(minPerLane, Math.floor((stageInnerWidthPx - laneIndentPx * 2 + gapPx) / pitch));

  return {
    isCompact,
    cardWidthPx,
    cardHeightPx,
    terminalWidthPx,
    terminalHeightPx,
    gapPx,
    laneIndentPx,
    capacities: {
      lane1,
      lane2,
      lane3,
      total: lane1 + lane2 + lane3,
    },
  };
}

export function computeLaneCapacities(
  stageInnerWidthPx: number,
  stageInnerHeightPx: number = 600
): LaneCapacities {
  return resolveStageMetrics(stageInnerWidthPx, stageInnerHeightPx).capacities;
}

export function sameCoord(a: StageCellCoord | null | undefined, b: StageCellCoord | null | undefined): boolean {
  return Boolean(a && b && a.lane === b.lane && a.col === b.col);
}

export function compareCoords(a: StageCellCoord, b: StageCellCoord): number {
  return a.lane !== b.lane ? a.lane - b.lane : a.col - b.col;
}

function laneLimit(capacities: LaneCapacities, lane: StageLaneIndex): number {
  if (lane === 0) return capacities.lane1;
  if (lane === 1) return capacities.lane2;
  return capacities.lane3;
}

function listAllCoords(capacities: LaneCapacities): StageCellCoord[] {
  const coords: StageCellCoord[] = [];
  ([0, 1, 2] as const).forEach((lane) => {
    const limit = laneLimit(capacities, lane);
    for (let col = 0; col < limit; col++) {
      coords.push({ lane, col });
    }
  });
  return coords;
}

function isValidCoord(coord: StageCellCoord | null | undefined, capacities: LaneCapacities): coord is StageCellCoord {
  if (!coord) return false;
  if (coord.lane !== 0 && coord.lane !== 1 && coord.lane !== 2) return false;
  return coord.col >= 0 && coord.col < laneLimit(capacities, coord.lane);
}

function coordKey(coord: StageCellCoord): string {
  return `${coord.lane}:${coord.col}`;
}

/**
 * Hidden sparse 3-lane stage layout:
 * - Empty cells hold invisible coordinate slots with zero visible borders/outlines at rest.
 * - Any module or '+' Insert button can sit in any valid (lane, col) across the 3 lanes.
 * - Signal processing order always follows natural left-to-right, top-to-bottom reading order.
 */
export function buildStageLanes(
  orderedSlots: SlotState[],
  capacities: LaneCapacities = { lane1: 7, lane2: 7, lane3: 6, total: 20 },
  addAnchor: StageCellCoord | null = null
): StageLanesLayout {
  const occupied = orderedSlots.filter((s) => isSlotOccupied(s));
  const allCoords = listAllCoords(capacities);
  const taken = new Set<string>();
  const resolvedPositions = new Map<number, StageCellCoord>();
  const pendingSlots: SlotState[] = [];

  for (const slot of occupied) {
    const pos = slot.stagePosition;
    if (isValidCoord(pos, capacities) && !taken.has(coordKey(pos))) {
      taken.add(coordKey(pos));
      resolvedPositions.set(slot.slotIndex, pos);
    } else {
      pendingSlots.push(slot);
    }
  }

  for (const slot of pendingSlots) {
    const firstFree = allCoords.find((c) => !taken.has(coordKey(c)));
    if (firstFree) {
      taken.add(coordKey(firstFree));
      resolvedPositions.set(slot.slotIndex, firstFree);
    }
  }

  // Sort occupied slots strictly in visual signal order (Lane 0->2, Col 0->N)
  const placedSlots = occupied
    .map((slot) => ({
      slot,
      coord: resolvedPositions.get(slot.slotIndex) ?? { lane: 0 as StageLaneIndex, col: 0 },
    }))
    .sort((a, b) => compareCoords(a.coord, b.coord));

  let resolvedAddCoord: StageCellCoord | null = null;
  if (occupied.length < capacities.total) {
    if (isValidCoord(addAnchor, capacities) && !taken.has(coordKey(addAnchor))) {
      resolvedAddCoord = addAnchor;
    } else {
      const lastPlaced = placedSlots[placedSlots.length - 1]?.coord;
      const afterLast = lastPlaced
        ? allCoords.find((c) => compareCoords(c, lastPlaced) > 0 && !taken.has(coordKey(c)))
        : undefined;
      resolvedAddCoord = afterLast ?? allCoords.find((c) => !taken.has(coordKey(c))) ?? null;
    }
  }

  const cellMap = new Map<string, StageLaneItem>();
  placedSlots.forEach((entry, orderIdx) => {
    cellMap.set(coordKey(entry.coord), {
      kind: 'slot',
      slot: entry.slot,
      orderIdx,
      coord: entry.coord,
    });
  });

  if (resolvedAddCoord) {
    cellMap.set(coordKey(resolvedAddCoord), {
      kind: 'add',
      targetSlotIndex: occupied.length,
      coord: resolvedAddCoord,
    });
  }

  const lanes: [StageLaneItem[], StageLaneItem[], StageLaneItem[]] = [[], [], []];
  for (const coord of allCoords) {
    const existing = cellMap.get(coordKey(coord));
    lanes[coord.lane].push(existing ?? { kind: 'empty', coord });
  }

  return {
    lanes,
    lane1: lanes[0],
    lane2: lanes[1],
    lane3: lanes[2],
    occupiedCount: occupied.length,
    resolvedPositions,
    resolvedAddCoord,
  };
}

export function computeRoutingOrderFromPositions(
  slots: SlotState[],
  capacities: LaneCapacities
): number[] {
  const layout = buildStageLanes(slots, capacities, null);
  const occupied = slots
    .filter((s) => isSlotOccupied(s))
    .map((s) => ({
      slotIndex: s.slotIndex,
      coord: layout.resolvedPositions.get(s.slotIndex) ?? { lane: 0 as StageLaneIndex, col: 0 },
    }))
    .sort((a, b) => compareCoords(a.coord, b.coord))
    .map((entry) => entry.slotIndex);

  const emptyIndices = slots
    .filter((s) => !isSlotOccupied(s))
    .map((s) => s.slotIndex);

  return [...occupied, ...emptyIndices];
}

export function moveSlotToStageCoord(
  slots: SlotState[],
  fromSlotIndex: number,
  targetCoord: StageCellCoord,
  capacities: LaneCapacities,
  currentAddAnchor: StageCellCoord | null = null
): { slots: SlotState[]; routingOrder: number[]; addAnchor: StageCellCoord | null } {
  const layout = buildStageLanes(slots, capacities, currentAddAnchor);
  const fromCoord = layout.resolvedPositions.get(fromSlotIndex);
  if (!fromCoord || sameCoord(fromCoord, targetCoord)) {
    return {
      slots,
      routingOrder: computeRoutingOrderFromPositions(slots, capacities),
      addAnchor: currentAddAnchor,
    };
  }

  // Check if another occupied slot sits at targetCoord
  let occupantSlotIndex: number | null = null;
  for (const [idx, coord] of layout.resolvedPositions.entries()) {
    if (sameCoord(coord, targetCoord)) {
      occupantSlotIndex = idx;
      break;
    }
  }

  const nextSlots = slots.map((sl) => {
    if (sl.slotIndex === fromSlotIndex) {
      return { ...sl, stagePosition: targetCoord };
    }
    if (occupantSlotIndex !== null && sl.slotIndex === occupantSlotIndex) {
      return { ...sl, stagePosition: fromCoord };
    }
    const resolved = layout.resolvedPositions.get(sl.slotIndex);
    return resolved && !sl.stagePosition ? { ...sl, stagePosition: resolved } : sl;
  });

  // If dropped directly onto addAnchor, shift addAnchor to the vacated slot position
  const nextAddAnchor =
    occupantSlotIndex === null && sameCoord(layout.resolvedAddCoord, targetCoord)
      ? fromCoord
      : currentAddAnchor;

  return {
    slots: nextSlots,
    routingOrder: computeRoutingOrderFromPositions(nextSlots, capacities),
    addAnchor: nextAddAnchor,
  };
}

export function reorderChainSlot(
  routingOrder: number[],
  fromSlotIndex: number,
  toSlotIndex: number
): number[] {
  if (fromSlotIndex === toSlotIndex) return routingOrder;
  const fromPos = routingOrder.indexOf(fromSlotIndex);
  if (fromPos < 0) return routingOrder;

  if (toSlotIndex < 0) {
    const next = [...routingOrder];
    const [moved] = next.splice(fromPos, 1);
    next.push(moved);
    return next;
  }

  const toPos = routingOrder.indexOf(toSlotIndex);
  if (toPos < 0) return routingOrder;
  const next = [...routingOrder];
  const [moved] = next.splice(fromPos, 1);
  next.splice(toPos, 0, moved);
  return next;
}

export type SceneTemplateId = 'clean' | 'crunch' | 'highgain' | 'ambient';

export interface SceneTemplatePreset {
  id: SceneTemplateId;
  titlePt: string;
  titleEn: string;
  subtitlePt: string;
  subtitleEn: string;
  chainSummary: string;
  accentColor: string;
}

export const SCENE_TEMPLATES: SceneTemplatePreset[] = [
  {
    id: 'clean',
    titlePt: 'Clean Studio',
    titleEn: 'Clean Studio',
    subtitlePt: 'Dinâmica limpa com ambiência sutil',
    subtitleEn: 'Crisp studio dynamic with subtle space',
    chainSummary: 'COMP → AMP/HEAD → CAB → REVERB',
    accentColor: '#F8FAFC',
  },
  {
    id: 'crunch',
    titlePt: 'Rock Crunch',
    titleEn: 'Rock Crunch',
    subtitlePt: 'Drive orgânico empurrando cabeçote clássico',
    subtitleEn: 'Organic overdrive pushing classic head',
    chainSummary: 'PEDAL → HEAD → CAB → DELAY',
    accentColor: '#CBD5E1',
  },
  {
    id: 'highgain',
    titlePt: 'High-Gain Moderno',
    titleEn: 'Modern High-Gain',
    subtitlePt: 'Ataque fechado e definição em graves',
    subtitleEn: 'Tight low-end attack and focused bite',
    chainSummary: 'PEDAL → HEAD → CAB',
    accentColor: '#F43F5E',
  },
  {
    id: 'ambient',
    titlePt: 'Ambient Stereo',
    titleEn: 'Ambient Stereo',
    subtitlePt: 'Modulação larga, eco e cauda longa',
    subtitleEn: 'Wide modulation, echo and lush tail',
    chainSummary: 'AMP → CHORUS → DELAY → REVERB',
    accentColor: '#A855F7',
  },
];

function makeNamSlot(slotIndex: number, item: NamAssetItem, preGainDb = 0, masterLevelDb = 0): SlotState {
  const cat = resolveCenasCategoryFromAsset(item);
  const controls = getCategoryControls(cat);
  return {
    ...createEmptySlot(slotIndex),
    title: item.name,
    moduleType: SlotModuleType.NAM_AMP,
    bypassState: SlotBypassState.ACTIVE,
    eqEnabled: controls.hasToneStack,
    gateEnabled: false,
    preGainDb: controls.hasPreGain ? preGainDb : 0,
    masterLevelDb,
    namModelName: item.name,
    namFilePath: item.filePath,
    namModelWeightBadge: item.modelWeightBadge,
    dspKind: null,
    namGroupId: item.groupId,
    namGroupTitle: item.groupTitle,
    namVariantLabel: item.variantLabel,
    cabSpeakerLayout: item.cabSpeakerLayout,
  };
}

function makeDspSlot(slotIndex: number, kind: DspEffectKind): SlotState {
  return {
    ...createEmptySlot(slotIndex),
    title: DSP_KIND_LABEL[kind],
    moduleType: SlotModuleType.DSP_EFFECT,
    bypassState: SlotBypassState.ACTIVE,
    eqEnabled: false,
    gateEnabled: false,
    dspKind: kind,
    dspParams: defaultDspEffects(),
  };
}

function pickFirstMatching(
  acervoItems: NamAssetItem[],
  categories: NamCategory[],
  voicingHint?: NamAssetItem['voicingHint']
): NamAssetItem | undefined {
  const pool = acervoItems.filter((it) => categories.includes(it.category));
  if (pool.length === 0) return undefined;
  if (voicingHint) {
    const hinted = pool.find((it) => it.voicingHint === voicingHint);
    if (hinted) return hinted;
  }
  return pool[0];
}

export function resolveTemplateSlots(
  templateId: SceneTemplateId,
  acervoItems: NamAssetItem[]
): SlotState[] {
  const pedal = pickFirstMatching(acervoItems, [NamCategory.PEDAIS], 'pedal');
  const cleanHead =
    pickFirstMatching(acervoItems, [NamCategory.AMPS_COMPLETOS, NamCategory.CABECOTES], 'clean') ??
    pickFirstMatching(acervoItems, [NamCategory.CABECOTES, NamCategory.AMPS_COMPLETOS]);
  const crunchHead =
    pickFirstMatching(acervoItems, [NamCategory.CABECOTES, NamCategory.AMPS_COMPLETOS], 'crunch') ??
    pickFirstMatching(acervoItems, [NamCategory.CABECOTES, NamCategory.AMPS_COMPLETOS]);
  const highGainHead =
    pickFirstMatching(acervoItems, [NamCategory.CABECOTES, NamCategory.AMPS_COMPLETOS], 'highgain') ??
    crunchHead;
  const cab = pickFirstMatching(acervoItems, [NamCategory.GABINETES, NamCategory.IR], 'cab');

  const slots: SlotState[] = [];
  const pushNam = (item: NamAssetItem | undefined, pre = 0, out = 0) => {
    if (!item) return;
    slots.push(makeNamSlot(slots.length, item, pre, out));
  };
  const pushDsp = (kind: DspEffectKind) => {
    slots.push(makeDspSlot(slots.length, kind));
  };

  switch (templateId) {
    case 'clean':
      pushDsp(DspEffectKind.COMPRESSOR);
      pushNam(cleanHead, -1.5, 0);
      pushNam(cab, 0, 0);
      pushDsp(DspEffectKind.REVERB);
      break;
    case 'crunch':
      pushNam(pedal, 1.5, 1.0);
      pushNam(crunchHead, 1.0, 0);
      pushNam(cab, 0, 0);
      pushDsp(DspEffectKind.DELAY);
      break;
    case 'highgain':
      pushNam(pedal, 2.5, 2.0);
      pushNam(highGainHead, 2.0, -1.0);
      pushNam(cab, 0, 0);
      break;
    case 'ambient':
      pushNam(cleanHead, -2.0, 0);
      pushNam(cab, 0, 0);
      pushDsp(DspEffectKind.CHORUS);
      pushDsp(DspEffectKind.DELAY);
      pushDsp(DspEffectKind.REVERB);
      break;
  }

  return slots;
}

export interface SubSceneSummary {
  id: 'A' | 'B' | 'C';
  totalCount: number;
  activeCount: number;
  summaryTextPt: string;
  summaryTextEn: string;
}

export function summarizeSubScene(
  sub: SubSceneState,
  acervoItems: NamAssetItem[]
): SubSceneSummary {
  const occupied = sub.slots.filter((s) => isSlotOccupied(s));
  const active = occupied.filter((s) => s.bypassState === SlotBypassState.ACTIVE);

  if (occupied.length === 0) {
    return {
      id: sub.id,
      totalCount: 0,
      activeCount: 0,
      summaryTextPt: 'Vazia · Toque + para inserir',
      summaryTextEn: 'Empty · Tap + to insert',
    };
  }

  const primaryCats = Array.from(
    new Set(
      active.slice(0, 2).map((s) => {
        const cat = resolveCenasCategory(s, acervoItems);
        switch (cat) {
          case CenasCategory.PEDAL:
            return 'Pedal';
          case CenasCategory.HEAD:
            return 'Head';
          case CenasCategory.AMP:
            return 'Amp';
          case CenasCategory.CAB_IR:
            return 'Cab';
          case CenasCategory.RIG:
            return 'Rig';
          case CenasCategory.DSP:
            return s.dspKind ?? 'DSP';
        }
      })
    )
  );

  const label = primaryCats.length > 0 ? primaryCats.join(' + ') : 'Bypass';
  return {
    id: sub.id,
    totalCount: occupied.length,
    activeCount: active.length,
    summaryTextPt: `${active.length}/${occupied.length} ativos · ${label}`,
    summaryTextEn: `${active.length}/${occupied.length} active · ${label}`,
  };
}
