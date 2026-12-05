import React, { useEffect, useRef, useState } from 'react';
import { GripVertical, Plus } from 'lucide-react';
import {
  CENAS_CATEGORY_STYLES,
  CenasCategory,
  DSP_KIND_LABEL,
  getGearSurfacePattern,
  MasterIoState,
  NamAssetItem,
  resolveCenasCategory,
  resolveSlotHardwareColors,
  SILENCE_DBFS,
  SlotBypassState,
  SlotState,
  StageCellCoord,
  TelemetrySnapshot,
} from '../../model/rigModels';
import { CordexStrings } from '../../i18n/cordexStrings';
import { AnalogFootSwitch, VintageJewelLed } from '../../components/HardwareIcons';
import { CategoryIcon } from './CategoryIcon';
import {
  buildStageLanes,
  CenasInspectTarget,
  LaneCapacities,
  resolveStageMetrics,
  sameCoord,
  StageLaneIndex,
  StageLaneItem,
} from './cenasChainLogic';

interface SignalChainStripProps {
  strings: CordexStrings;
  orderedSlots: SlotState[];
  addAnchor: StageCellCoord | null;
  masterIo: MasterIoState;
  telemetry: TelemetrySnapshot;
  engineRunning: boolean;
  inspectTarget: CenasInspectTarget | null;
  acervoItems: NamAssetItem[];
  onSelectTarget: (target: CenasInspectTarget) => void;
  onOpenAddModal: (
    slotIndex: number,
    coord?: StageCellCoord,
    capacities?: LaneCapacities
  ) => void;
  onToggleSlotBypass: (slotIndex: number) => void;
  onMoveSlotToCoord: (
    fromSlotIndex: number,
    targetCoord: StageCellCoord,
    capacities: LaneCapacities
  ) => void;
  onMoveAddAnchor: (targetCoord: StageCellCoord) => void;
  onUpdateMasterIo: (patch: Partial<MasterIoState>) => void;
}

type DragPayload =
  | { kind: 'slot'; slotIndex: number; label: string; originCoord: StageCellCoord }
  | { kind: 'add'; label: string; originCoord: StageCellCoord };

function dbToMeterPercent(dbfs: number): number {
  if (!Number.isFinite(dbfs) || dbfs <= SILENCE_DBFS) return 0;
  return Math.max(0, Math.min(100, ((dbfs + 60) / 60) * 100));
}

function findClosestDropCoord(
  clientX: number,
  clientY: number,
  allowOccupied: boolean
): StageCellCoord | null {
  const nodes = document.querySelectorAll<HTMLElement>('[data-drop-lane][data-drop-col]');
  let bestCoord: StageCellCoord | null = null;
  let bestDist = Infinity;

  nodes.forEach((node) => {
    const isOccupied = node.dataset.dropOccupied === '1';
    if (!allowOccupied && isOccupied) return;

    const lane = Number(node.dataset.dropLane);
    const col = Number(node.dataset.dropCol);
    if ((lane !== 0 && lane !== 1 && lane !== 2) || !Number.isFinite(col)) return;

    const rect = node.getBoundingClientRect();
    if (
      clientX >= rect.left &&
      clientX <= rect.right &&
      clientY >= rect.top &&
      clientY <= rect.bottom
    ) {
      bestCoord = { lane: lane as StageLaneIndex, col };
      bestDist = 0;
      return;
    }

    const clampedX = Math.max(rect.left, Math.min(clientX, rect.right));
    const clampedY = Math.max(rect.top, Math.min(clientY, rect.bottom));
    const dist = Math.hypot(clientX - clampedX, clientY - clampedY);
    if (dist <= 65 && dist < bestDist) {
      bestDist = dist;
      bestCoord = { lane: lane as StageLaneIndex, col };
    }
  });

  return bestCoord;
}

export const SignalChainStrip: React.FC<SignalChainStripProps> = ({
  strings,
  orderedSlots,
  addAnchor,
  masterIo,
  telemetry,
  engineRunning,
  inspectTarget,
  acervoItems,
  onSelectTarget,
  onOpenAddModal,
  onToggleSlotBypass,
  onMoveSlotToCoord,
  onMoveAddAnchor,
  onUpdateMasterIo,
}) => {
  const stageRef = useRef<HTMLElement | null>(null);
  const [stageSize, setStageSize] = useState<{ w: number; h: number }>({ w: 1260, h: 680 });

  useEffect(() => {
    const el = stageRef.current;
    if (!el) return;
    const measure = () => {
      const style = window.getComputedStyle(el);
      const padX =
        (parseFloat(style.paddingLeft) || 0) + (parseFloat(style.paddingRight) || 0);
      const padY =
        (parseFloat(style.paddingTop) || 0) + (parseFloat(style.paddingBottom) || 0);
      setStageSize({
        w: Math.max(320, el.clientWidth - padX),
        h: Math.max(180, el.clientHeight - padY),
      });
    };
    measure();
    const observer = new ResizeObserver(measure);
    observer.observe(el);
    return () => observer.disconnect();
  }, []);

  const metrics = resolveStageMetrics(stageSize.w, stageSize.h);
  const lanes = buildStageLanes(orderedSlots, metrics.capacities, addAnchor);
  const inRawPct = engineRunning ? dbToMeterPercent(telemetry.guitarInDbfs) : 0;
  const inPostPct = engineRunning ? dbToMeterPercent(telemetry.inputPostDbfs) : 0;
  const outPct = engineRunning ? dbToMeterPercent(telemetry.masterOutDbfs) : 0;
  const isInputSelected = inspectTarget?.kind === 'input';
  const isOutputSelected = inspectTarget?.kind === 'output';

  // Touch & pointer drag-and-drop state for BOTH module cards and '+ Insert'
  const [draggingItem, setDraggingItem] = useState<DragPayload | null>(null);
  const [dropTargetCoord, setDropTargetCoord] = useState<StageCellCoord | null>(null);
  const [dragPos, setDragPos] = useState<{ x: number; y: number } | null>(null);

  const dragMetaRef = useRef<{
    payload: DragPayload;
    startX: number;
    startY: number;
    active: boolean;
  } | null>(null);
  const dropCoordRef = useRef<StageCellCoord | null>(null);
  const suppressClickRef = useRef(false);
  const inputScrubRef = useRef<{
    pointerId: number | null;
    startY: number;
    startGain: number;
    scrubbed: boolean;
  }>({ pointerId: null, startY: 0, startGain: 0, scrubbed: false });
  const suppressInputClickRef = useRef(false);
  const moveSlotRef = useRef(onMoveSlotToCoord);
  const moveAddRef = useRef(onMoveAddAnchor);
  const capsRef = useRef(metrics.capacities);

  useEffect(() => {
    moveSlotRef.current = onMoveSlotToCoord;
    moveAddRef.current = onMoveAddAnchor;
    capsRef.current = metrics.capacities;
  }, [onMoveSlotToCoord, onMoveAddAnchor, metrics.capacities]);

  useEffect(() => {
    const handlePointerMove = (e: PointerEvent) => {
      const meta = dragMetaRef.current;
      if (!meta) return;
      const dist = Math.hypot(e.clientX - meta.startX, e.clientY - meta.startY);
      if (!meta.active && dist > 6) {
        meta.active = true;
        setDraggingItem(meta.payload);
      }
      if (meta.active) {
        setDragPos({ x: e.clientX, y: e.clientY });
        const targetCoord = findClosestDropCoord(
          e.clientX,
          e.clientY,
          meta.payload.kind === 'slot'
        );
        dropCoordRef.current = targetCoord;
        setDropTargetCoord(targetCoord);
      }
    };

    const handlePointerUp = () => {
      const meta = dragMetaRef.current;
      if (!meta) return;
      const toCoord = dropCoordRef.current;
      const wasActive = meta.active;

      if (wasActive) {
        suppressClickRef.current = true;
        setTimeout(() => {
          suppressClickRef.current = false;
        }, 70);

        if (toCoord && !sameCoord(toCoord, meta.payload.originCoord)) {
          if (meta.payload.kind === 'slot') {
            moveSlotRef.current(meta.payload.slotIndex, toCoord, capsRef.current);
          } else {
            moveAddRef.current(toCoord);
          }
        }
      }

      dragMetaRef.current = null;
      dropCoordRef.current = null;
      setDraggingItem(null);
      setDropTargetCoord(null);
      setDragPos(null);
    };

    window.addEventListener('pointermove', handlePointerMove, { passive: true });
    window.addEventListener('pointerup', handlePointerUp);
    window.addEventListener('pointercancel', handlePointerUp);
    return () => {
      window.removeEventListener('pointermove', handlePointerMove);
      window.removeEventListener('pointerup', handlePointerUp);
      window.removeEventListener('pointercancel', handlePointerUp);
    };
  }, []);

  const startPointerDrag = (payload: DragPayload, e: React.PointerEvent) => {
    if (e.button !== 0 && e.pointerType === 'mouse') return;
    dragMetaRef.current = {
      payload,
      startX: e.clientX,
      startY: e.clientY,
      active: false,
    };
  };

  const clampInputGain = (val: number) =>
    Math.min(24, Math.max(-24, Math.round(val * 2) / 2));

  const handleInputPointerDown = (e: React.PointerEvent<HTMLButtonElement>) => {
    if (e.button !== 0 && e.pointerType === 'mouse') return;
    inputScrubRef.current = {
      pointerId: e.pointerId,
      startY: e.clientY,
      startGain: masterIo.inputGainDb,
      scrubbed: false,
    };
  };

  const handleInputPointerMove = (e: React.PointerEvent<HTMLButtonElement>) => {
    const st = inputScrubRef.current;
    if (st.pointerId !== e.pointerId) return;
    const dy = st.startY - e.clientY;
    if (!st.scrubbed && Math.abs(dy) > 5) {
      st.scrubbed = true;
      try {
        e.currentTarget.setPointerCapture(e.pointerId);
      } catch {
        // ignore
      }
    }
    if (st.scrubbed) {
      onUpdateMasterIo({ inputGainDb: clampInputGain(st.startGain + dy * 0.25) });
    }
  };

  const handleInputPointerUp = (e: React.PointerEvent<HTMLButtonElement>) => {
    const st = inputScrubRef.current;
    if (st.pointerId !== e.pointerId) return;
    if (st.scrubbed) {
      suppressInputClickRef.current = true;
      window.setTimeout(() => {
        suppressInputClickRef.current = false;
      }, 60);
      try {
        e.currentTarget.releasePointerCapture(e.pointerId);
      } catch {
        // ignore
      }
    }
    st.pointerId = null;
  };

  const renderLaneItem = (item: StageLaneItem) => {
    const cellStyle: React.CSSProperties = {
      width: metrics.cardWidthPx,
      height: metrics.cardHeightPx,
    };

    // 1. HIDDEN CELL: 100% invisible at rest; reveals subtle magnetic guide ONLY while dragging
    if (item.kind === 'empty') {
      const isSnapTarget =
        draggingItem !== null && sameCoord(dropTargetCoord, item.coord);

      return (
        <div
          key={`empty-${item.coord.lane}-${item.coord.col}`}
          data-drop-lane={item.coord.lane}
          data-drop-col={item.coord.col}
          data-drop-occupied="0"
          style={cellStyle}
          aria-hidden="true"
          className={`shrink-0 rounded-2xl transition-all pointer-events-none ${
            draggingItem === null
              ? 'border border-transparent bg-transparent'
              : isSnapTarget
                ? 'border-2 border-dashed border-white bg-[#232C3B] scale-[1.03]'
                : 'border border-dashed border-[#475569] bg-[#0C1118]'
          }`}
        />
      );
    }

    // 2. FREELY MOVABLE '+' INSERT BUTTON
    if (item.kind === 'add') {
      const isDraggingAdd = draggingItem?.kind === 'add';
      const isDropTarget =
        draggingItem?.kind === 'slot' && sameCoord(dropTargetCoord, item.coord);

      return (
        <button
          key="stage-add-button"
          type="button"
          data-drop-slot={-1}
          data-drop-lane={item.coord.lane}
          data-drop-col={item.coord.col}
          data-drop-occupied="0"
          style={cellStyle}
          onPointerDown={(e) =>
            startPointerDrag(
              {
                kind: 'add',
                label: strings.isEn ? '+ Insert' : '+ Inserir',
                originCoord: item.coord,
              },
              e
            )
          }
          onClick={() => {
            if (suppressClickRef.current) return;
            onOpenAddModal(item.targetSlotIndex, item.coord, metrics.capacities);
          }}
          aria-label={strings.isEn ? 'Insert module' : 'Inserir módulo'}
          className={`shrink-0 rounded-2xl border-2 border-dashed flex ${
            metrics.isCompact ? 'flex-row gap-2 px-2.5' : 'flex-col gap-1.5'
          } items-center justify-center cursor-grab active:cursor-grabbing transition-all select-none touch-none ${
            isDropTarget
              ? 'border-white bg-[#232C3B] ring-2 ring-white scale-[1.03]'
              : 'border-[#64748B] bg-[#0C1218] hover:bg-[#192230] hover:border-white hover:scale-[1.02]'
          } ${isDraggingAdd ? 'bg-[#141A22] border-[#94A3B8] scale-95' : ''}`}
        >
          <div
            className={`${
              metrics.isCompact ? 'w-7 h-7' : 'w-9 h-9'
            } rounded-full bg-[#1C2533] border border-[#94A3B8] flex items-center justify-center text-white shrink-0`}
          >
            <Plus className="w-4 h-4" />
          </div>
          <span className={`${metrics.isCompact ? 'text-[11px]' : 'text-xs'} font-bold text-white`}>
            {isDropTarget
              ? strings.isEn
                ? 'Drop here'
                : 'Soltar aqui'
              : strings.isEn
                ? 'Insert'
                : 'Inserir'}
          </span>
        </button>
      );
    }

    // 3. OCCUPIED HARDWARE MODULE CARD
    const { slot, orderIdx, coord } = item;
    const active = slot.bypassState === SlotBypassState.ACTIVE;
    const isSelected =
      inspectTarget?.kind === 'slot' && inspectTarget.slotIndex === slot.slotIndex;
    const isDragging =
      draggingItem?.kind === 'slot' && draggingItem.slotIndex === slot.slotIndex;
    const isDropTarget =
      draggingItem?.kind === 'slot' &&
      draggingItem.slotIndex !== slot.slotIndex &&
      sameCoord(dropTargetCoord, coord);
    const resolvedCat = resolveCenasCategory(slot, acervoItems);
    const style = CENAS_CATEGORY_STYLES[resolvedCat];
    const hw = resolveSlotHardwareColors(slot, acervoItems);
    const matchedItem = acervoItems.find((i) => i.filePath === slot.namFilePath);
    const cabSpeakerLayout =
      resolvedCat === CenasCategory.CAB_IR
        ? (matchedItem?.cabSpeakerLayout ?? slot.cabSpeakerLayout)
        : undefined;
    const displayCatLabel = resolvedCat === CenasCategory.CAB_IR ? 'CAB' : style.label;
    const cardBg = hw.faceplate;
    const cardInk = hw.ink;
    const cardBorder = isDropTarget || isSelected ? '#FFFFFF' : active ? hw.accentBorder : '#475569';
    const surfacePattern = getGearSurfacePattern(hw.gearType);
    const cardStyle: React.CSSProperties = {
      ...cellStyle,
      backgroundColor: cardBg,
      backgroundImage: surfacePattern,
      borderColor: cardBorder,
    };

    return (
      <div
        key={`stage-slot-${slot.slotIndex}`}
        data-drop-slot={slot.slotIndex}
        data-drop-lane={coord.lane}
        data-drop-col={coord.col}
        data-drop-occupied="1"
        data-gear-type={hw.gearType}
        style={cardStyle}
        className={`relative shrink-0 rounded-2xl border-[1.5px] flex flex-col justify-between overflow-hidden transition-all select-none touch-none shadow-[0_6px_18px_#000000] ${
          isDropTarget
            ? 'ring-2 ring-white scale-[1.03]'
            : isSelected
              ? 'ring-2 ring-white'
              : active
                ? 'hover:brightness-110 hover:ring-2 hover:ring-white hover:-translate-y-0.5'
                : 'hover:ring-1 hover:ring-white'
        } ${isDragging ? 'brightness-75 scale-95' : ''}`}
      >
        <button
          type="button"
          onPointerDown={(e) =>
            startPointerDrag(
              {
                kind: 'slot',
                slotIndex: slot.slotIndex,
                label: slot.namModelName ?? slot.title,
                originCoord: coord,
              },
              e
            )
          }
          onClick={() => {
            if (suppressClickRef.current) return;
            onSelectTarget({ kind: 'slot', slotIndex: slot.slotIndex });
          }}
          aria-label={`${slot.namModelName ?? slot.title} ${displayCatLabel} #${orderIdx + 1}`}
          className={`flex-1 min-h-0 overflow-hidden w-full ${
            metrics.isCompact ? 'px-2 pt-1 pb-0.5' : 'px-2.5 pt-2 pb-1.5'
          } flex flex-col items-center justify-between text-center cursor-grab active:cursor-grabbing focus-visible:outline-none touch-none`}
        >
          <div className="w-full flex items-center justify-between text-[9px] leading-none font-mono-tech shrink-0">
            <span
              className="flex items-center gap-0.5 font-semibold"
              style={{ color: cardInk }}
            >
              <GripVertical className="w-2.5 h-2.5" />
              #{orderIdx + 1}
            </span>
            <span
              className="font-bold tracking-wide"
              style={{ color: cardInk }}
            >
              {displayCatLabel}
            </span>
          </div>

          {metrics.isCompact ? (
            <div className="w-full flex items-center justify-center gap-2.5 px-0.5 my-auto min-w-0 min-h-0">
              <CategoryIcon
                category={style.id}
                color={cardInk}
                size={30}
                speakerLayout={cabSpeakerLayout}
                gearType={hw.gearType}
                dspKind={slot.dspKind}
              />
              <span
                className="text-[10px] leading-[11.5px] font-bold line-clamp-2 text-left break-normal"
                style={{ color: cardInk }}
              >
                {slot.dspKind ? DSP_KIND_LABEL[slot.dspKind] : (slot.namModelName ?? slot.title)}
              </span>
            </div>
          ) : (
            <>
              <div className="my-auto">
                <CategoryIcon
                  category={style.id}
                  color={cardInk}
                  size={38}
                  speakerLayout={cabSpeakerLayout}
                  gearType={hw.gearType}
                  dspKind={slot.dspKind}
                />
              </div>
              <div
                className="w-full text-[11px] font-bold leading-[13.5px] line-clamp-2 break-normal px-0.5"
                style={{ color: cardInk }}
              >
                {slot.dspKind ? DSP_KIND_LABEL[slot.dspKind] : (slot.namModelName ?? slot.title)}
              </div>
            </>
          )}
        </button>

        <button
          type="button"
          onPointerDown={(e) => e.stopPropagation()}
          onClick={() => onToggleSlotBypass(slot.slotIndex)}
          aria-label={
            active
              ? `${slot.namModelName ?? slot.title}: ${strings.isEn ? 'Active, tap to bypass' : 'Ativo, toque para bypass'}`
              : `${slot.namModelName ?? slot.title}: ${strings.isEn ? 'Bypassed, tap to activate' : 'Bypass, toque para ativar'}`
          }
          title={active ? (strings.isEn ? 'Active (tap bar to bypass)' : 'Ativo (toque na barra para Bypass)') : (strings.isEn ? 'Bypass (tap bar to enable)' : 'Bypass (toque na barra para Ativar)')}
          className={`w-full shrink-0 ${
            metrics.isCompact ? 'h-[22px] px-2' : 'h-[28px] px-2.5'
          } border-t border-[#05070A] bg-[#0B0E14] hover:bg-[#131924] active:bg-[#1A2230] flex items-center justify-between cursor-pointer transition-colors`}
        >
          <span className="w-6 shrink-0" aria-hidden="true" />
          <AnalogFootSwitch
            asSpan
            active={active}
            pulseColor={hw.accentBorder}
            size={metrics.isCompact ? 15 : 19}
          />
          <span
            className={`w-6 text-right font-mono-tech text-[8.5px] font-bold ${
              active ? 'text-white' : 'text-slate-500'
            }`}
          >
            {active ? 'ON' : 'OFF'}
          </span>
        </button>
      </div>
    );
  };

  const terminalStyle: React.CSSProperties = {
    width: metrics.terminalWidthPx,
    height: metrics.terminalHeightPx,
  };
  const laneRowStyle: React.CSSProperties = {
    minHeight: metrics.cardHeightPx,
    gap: metrics.gapPx,
  };
  const wireInsetPad = metrics.isCompact ? 10 : 16;
  const topBottomWireOffset = wireInsetPad + metrics.cardHeightPx / 2;

  return (
    <section
      ref={stageRef}
      aria-label={strings.isEn ? 'Open signal chain canvas' : 'Vão livre da cadeia de sinal'}
      className={`flex-1 min-h-0 rounded-2xl border border-[#1B212C] bg-[#06080B] ${
        metrics.isCompact ? 'p-2 gap-1.5' : 'p-4'
      } flex flex-col justify-between relative overflow-y-auto overflow-x-hidden select-none`}
    >
      {/* Subtle Horizontal Guide Lines for 3 Lanes */}
      <div
        aria-hidden="true"
        style={{ top: topBottomWireOffset }}
        className="pointer-events-none absolute inset-x-10 h-[2px] bg-[#1E2736]"
      />
      <div
        aria-hidden="true"
        className="pointer-events-none absolute inset-x-10 top-1/2 -translate-y-1/2 h-[2px] bg-[#1E2736]"
      />
      <div
        aria-hidden="true"
        style={{ bottom: topBottomWireOffset }}
        className="pointer-events-none absolute inset-x-10 h-[2px] bg-[#1E2736]"
      />

      {/* LANE 1 (Top): Interactive IN on Left + movable slots / + Insert */}
      <div className="relative z-10 flex items-center justify-start" style={laneRowStyle}>
        <button
          type="button"
          onPointerDown={handleInputPointerDown}
          onPointerMove={handleInputPointerMove}
          onPointerUp={handleInputPointerUp}
          onPointerCancel={handleInputPointerUp}
          onWheel={(e) => {
            e.preventDefault();
            const delta = e.deltaY < 0 ? 1 : -1;
            onUpdateMasterIo({ inputGainDb: clampInputGain(masterIo.inputGainDb + delta) });
          }}
          onClick={() => {
            if (suppressInputClickRef.current) return;
            onSelectTarget({ kind: 'input' });
          }}
          style={terminalStyle}
          aria-label={strings.isEn ? 'Input node settings' : 'Configurações de Entrada IN'}
          title={
            strings.isEn
              ? 'Tap for Input Stage · Drag up/down to adjust input level'
              : 'Toque para Estágio IN · Arraste para ajustar ganho de entrada'
          }
          className={`shrink-0 rounded-2xl border ${
            metrics.isCompact ? 'p-1.5' : 'p-2.5'
          } flex flex-col justify-between items-center cursor-ns-resize touch-none transition-all ${
            isInputSelected
              ? 'bg-white text-[#0E1318] border-white ring-2 ring-white'
              : 'bg-[#10141C] text-white border-[#252E3D] hover:bg-[#19212E] hover:border-white'
          }`}
        >
          <div className="w-full flex items-center justify-between">
            <span
              className={`font-mono-tech text-[10px] font-bold tracking-wider ${
                isInputSelected ? 'text-[#0E1318]' : 'text-white'
              }`}
            >
              IN
            </span>
            <VintageJewelLed
              active={masterIo.inputGateEnabled}
              activeColor={isInputSelected ? '#059669' : '#22FF9E'}
              size={7}
            />
          </div>

          {/* Dual real-time ENT (DI raw) vs SAI (post gain/gate/EQ) signal bars */}
          <div className="flex items-end gap-1" title="ENTRA (DI) / SAI (IN STAGE)">
            <div className="flex flex-col items-center gap-0.5">
              <div
                className={`${
                  metrics.isCompact ? 'w-1.5 h-5' : 'w-2 h-11'
                } rounded-full bg-[#06080B] border border-[#242D3B] p-0.5 flex flex-col justify-end overflow-hidden`}
              >
                <div
                  className="w-full rounded-full transition-all duration-75 bg-[#38BDF8]"
                  style={{ height: `${inRawPct}%` }}
                />
              </div>
              {!metrics.isCompact && (
                <span
                  className={`font-mono-tech text-[7px] font-bold leading-none ${
                    isInputSelected ? 'text-[#334155]' : 'text-slate-400'
                  }`}
                >
                  E
                </span>
              )}
            </div>
            <div className="flex flex-col items-center gap-0.5">
              <div
                className={`${
                  metrics.isCompact ? 'w-1.5 h-5' : 'w-2 h-11'
                } rounded-full bg-[#06080B] border border-[#242D3B] p-0.5 flex flex-col justify-end overflow-hidden`}
              >
                <div
                  className="w-full rounded-full transition-all duration-75 bg-[#22FF9E]"
                  style={{ height: `${inPostPct}%` }}
                />
              </div>
              {!metrics.isCompact && (
                <span
                  className={`font-mono-tech text-[7px] font-bold leading-none ${
                    isInputSelected ? 'text-[#334155]' : 'text-slate-400'
                  }`}
                >
                  S
                </span>
              )}
            </div>
          </div>

          <div className="text-center leading-tight">
            <div
              className={`font-mono-tech text-[9px] font-semibold tnum ${
                isInputSelected ? 'text-[#0E1318]' : 'text-slate-200'
              }`}
            >
              {masterIo.inputGainDb >= 0 ? '+' : ''}
              {masterIo.inputGainDb.toFixed(0)} dB
            </div>
            {!metrics.isCompact && (
              <div
                className={`font-mono-tech text-[8.5px] ${
                  isInputSelected ? 'text-[#334155]' : 'text-slate-400'
                }`}
              >
                {masterIo.inputGateEnabled ? 'GATE' : 'DIRECT'}
              </div>
            )}
          </div>
        </button>

        <div className="flex items-center justify-start min-w-0" style={{ gap: metrics.gapPx }}>
          {lanes.lane1.map(renderLaneItem)}
        </div>
      </div>

      {/* LANE 2 (Middle): Free hidden grid cells */}
      <div
        className="relative z-10 flex items-center justify-start"
        style={{ ...laneRowStyle, paddingLeft: metrics.laneIndentPx }}
      >
        {lanes.lane2.map(renderLaneItem)}
      </div>

      {/* LANE 3 (Bottom): Free hidden grid cells + OUT at far right */}
      <div
        className="relative z-10 flex items-center justify-between"
        style={{ ...laneRowStyle, paddingLeft: metrics.laneIndentPx }}
      >
        <div className="flex items-center justify-start min-w-0" style={{ gap: metrics.gapPx }}>
          {lanes.lane3.map(renderLaneItem)}
        </div>

        <button
          type="button"
          onClick={() => onSelectTarget({ kind: 'output' })}
          style={terminalStyle}
          aria-label={strings.isEn ? 'Output node settings' : 'Configurações de Saída OUT'}
          className={`shrink-0 rounded-2xl border ${
            metrics.isCompact ? 'p-1.5' : 'p-2.5'
          } flex flex-col justify-between items-center cursor-pointer transition-all ${
            isOutputSelected
              ? 'bg-white text-[#0E1318] border-white ring-2 ring-white'
              : 'bg-[#10141C] text-white border-[#252E3D] hover:bg-[#19212E] hover:border-white'
          }`}
        >
          <div className="w-full flex items-center justify-between">
            <span
              className={`font-mono-tech text-[10px] font-bold tracking-wider ${
                isOutputSelected ? 'text-[#0E1318]' : 'text-white'
              }`}
            >
              OUT
            </span>
            <VintageJewelLed
              active={engineRunning}
              activeColor={isOutputSelected ? '#059669' : '#22FF9E'}
              size={7}
            />
          </div>

          <div
            className={`${
              metrics.isCompact ? 'w-2 h-5' : 'w-2.5 h-11'
            } rounded-full bg-[#06080B] border border-[#242D3B] p-0.5 flex flex-col justify-end overflow-hidden`}
          >
            <div
              className={`w-full rounded-full transition-all duration-75 ${
                outPct > 90
                  ? 'bg-gradient-to-t from-slate-200 to-rose-500'
                  : 'bg-gradient-to-t from-emerald-400 to-white'
              }`}
              style={{ height: `${outPct}%` }}
            />
          </div>

          <div className="text-center leading-tight">
            <div
              className={`font-mono-tech text-[9px] font-semibold tnum ${
                isOutputSelected ? 'text-[#0E1318]' : 'text-slate-200'
              }`}
            >
              {masterIo.outputGainDb >= 0 ? '+' : ''}
              {masterIo.outputGainDb.toFixed(0)} dB
            </div>
            {!metrics.isCompact && (
              <div
                className={`font-mono-tech text-[8.5px] ${
                  isOutputSelected ? 'text-[#334155]' : 'text-slate-400'
                }`}
              >
                MASTER
              </div>
            )}
          </div>
        </button>
      </div>

      {/* Floating Touch/Mouse Drag Card (Module or '+ Insert') */}
      {draggingItem && dragPos && (
        <div
          className="fixed z-50 pointer-events-none -translate-x-1/2 -translate-y-1/2 px-3.5 py-2 rounded-xl border border-white bg-[#101822] text-xs font-bold text-white shadow-2xl flex items-center gap-1.5"
          style={{ left: dragPos.x, top: dragPos.y }}
        >
          <GripVertical className="w-3.5 h-3.5" />
          {draggingItem.label}
        </div>
      )}
    </section>
  );
};
