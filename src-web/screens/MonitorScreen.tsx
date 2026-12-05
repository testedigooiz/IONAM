import React, { useEffect, useState } from 'react';
import { AlertTriangle, ChevronLeft, ChevronRight } from 'lucide-react';
import {
  getGearSurfacePattern,
  isSlotOccupied,
  LATENCY_WARNING_THRESHOLD_MS,
  NamAssetItem,
  resolveCenasCategory,
  resolveSlotHardwareColors,
  CENAS_CATEGORY_STYLES,
  SlotBypassState,
  SlotState,
  TARGET_PRESET_LATENCY_MS,
  TelemetrySnapshot,
} from '../model/rigModels';
import { HardwareMeterBar } from '../components/HardwareMeterBar';
import { VintageJewelLed } from '../components/HardwareIcons';

interface MonitorScreenProps {
  isEn: boolean;
  engineRunning: boolean;
  telemetry: TelemetrySnapshot;
  slots: SlotState[];
  routingOrder: number[];
  acervoItems: NamAssetItem[];
}

const STAGES_PER_PAGE = 8;

export const MonitorScreen: React.FC<MonitorScreenProps> = ({
  isEn,
  engineRunning,
  telemetry,
  slots,
  routingOrder,
  acervoItems,
}) => {
  const [page, setPage] = useState(0);
  const cardClass = 'bg-[#252D36] border border-[#4B5B73] text-slate-100';

  const orderedSlots = routingOrder.map((idx) => slots[idx]).filter(Boolean);
  const totalPages = Math.max(1, Math.ceil(orderedSlots.length / STAGES_PER_PAGE));

  useEffect(() => {
    if (page >= totalPages) setPage(Math.max(0, totalPages - 1));
  }, [page, totalPages]);

  const visibleSlots = orderedSlots.slice(page * STAGES_PER_PAGE, (page + 1) * STAGES_PER_PAGE);

  const isHighLatency = engineRunning && telemetry.latencyMs >= LATENCY_WARNING_THRESHOLD_MS;
  const isAboveTarget = engineRunning && telemetry.latencyMs > TARGET_PRESET_LATENCY_MS;

  return (
    <div className="h-full overflow-hidden p-2.5 [@media(max-height:500px)]:p-1.5 flex flex-col gap-2.5 [@media(max-height:500px)]:gap-1.5">
      {/* Top Deck: Telemetry KPIs + Master I/O side-by-side */}
      <div className="grid grid-cols-[1.35fr_1fr] gap-2.5 [@media(max-height:500px)]:gap-1.5 shrink-0">
        {/* KPIs */}
        <div className={`rounded-xl p-2.5 [@media(max-height:500px)]:p-1.5 grid grid-cols-4 gap-2 [@media(max-height:500px)]:gap-1.5 ${cardClass}`}>
          <div className="rounded-lg px-2.5 py-2 [@media(max-height:500px)]:px-2 [@media(max-height:500px)]:py-1 border bg-[#12171D] border-slate-700 flex flex-col justify-center">
            <div className="text-[9px] [@media(max-height:500px)]:text-[8px] font-mono-tech text-slate-400 uppercase">STATUS</div>
            <div className="flex items-center gap-1.5 mt-0.5">
              <VintageJewelLed active={engineRunning} activeColor="#22FF9E" size={9} />
              <span className={`font-mono-tech text-xs [@media(max-height:500px)]:text-[10.5px] font-bold ${engineRunning ? 'text-[#22FF9E]' : 'text-slate-400'}`}>
                {engineRunning ? 'ONLINE' : 'STANDBY'}
              </span>
            </div>
          </div>

          <div
            className={`rounded-lg px-2.5 py-2 [@media(max-height:500px)]:px-2 [@media(max-height:500px)]:py-1 border flex flex-col justify-center ${
              isHighLatency ? 'bg-[#450A0A] border-[#EF4444] text-white' : 'bg-[#12171D] border-slate-700'
            }`}
          >
            <div className="text-[9px] [@media(max-height:500px)]:text-[8px] font-mono-tech text-slate-400 uppercase truncate">
              {isEn ? 'LATENCY (≤20)' : 'LATÊNCIA (≤20)'}
            </div>
            <div
              className={`font-mono-tech text-xs [@media(max-height:500px)]:text-[10.5px] font-bold tnum mt-0.5 ${
                !engineRunning
                  ? 'text-slate-400'
                  : isHighLatency
                    ? 'text-rose-400'
                    : isAboveTarget
                      ? 'text-slate-200'
                      : 'text-white'
              }`}
            >
              {telemetry.latencyMs.toFixed(1)} ms{isHighLatency ? ' ⚠' : ''}
            </div>
          </div>

          <div className="rounded-lg px-2.5 py-2 [@media(max-height:500px)]:px-2 [@media(max-height:500px)]:py-1 border bg-[#12171D] border-slate-700 flex flex-col justify-center">
            <div className="text-[9px] [@media(max-height:500px)]:text-[8px] font-mono-tech text-slate-400 uppercase">DSP LOAD</div>
            <div
              className={`font-mono-tech text-xs [@media(max-height:500px)]:text-[10.5px] font-bold tnum mt-0.5 ${
                telemetry.dspLoadPercent > 75 ? 'text-slate-200' : 'text-emerald-400'
              }`}
            >
              {telemetry.dspLoadPercent.toFixed(1)}%
            </div>
          </div>

          <div className="rounded-lg px-2.5 py-2 [@media(max-height:500px)]:px-2 [@media(max-height:500px)]:py-1 border bg-[#12171D] border-slate-700 flex flex-col justify-center">
            <div className="text-[9px] [@media(max-height:500px)]:text-[8px] font-mono-tech text-slate-400 uppercase">xRUNS</div>
            <div className="font-mono-tech text-xs [@media(max-height:500px)]:text-[10.5px] font-bold text-slate-200 tnum mt-0.5">
              {telemetry.xRunCount}
            </div>
          </div>
        </div>

        {/* Master I/O Vertical Telemetry */}
        <div className={`rounded-xl p-2.5 [@media(max-height:500px)]:p-1.5 flex items-center justify-between gap-3 ${cardClass}`}>
          <div className="flex flex-col justify-between h-full min-w-0">
            <span className="font-mono-tech text-[9.5px] [@media(max-height:500px)]:text-[8.5px] font-bold tracking-widest uppercase text-[#94A3B8]">
              {isEn ? 'MASTER I/O' : 'MASTER I/O'}
            </span>
            <div className="text-[10px] font-mono-tech text-slate-300 truncate">
              {isEn ? 'IN vs OUT (dBFS)' : 'ENTRADA × SAÍDA (dBFS)'}
            </div>
            {isHighLatency && (
              <span className="inline-flex items-center gap-1 px-2 py-0.5 rounded bg-[#4C0519] border border-[#EF4444] text-rose-200 font-mono-tech text-[9px] font-bold w-fit">
                <AlertTriangle className="w-3 h-3" />
                ≥ 30ms
              </span>
            )}
          </div>
          <div className="h-[68px] [@media(max-height:500px)]:h-[52px] flex items-stretch gap-3 px-3 py-1.5 rounded-lg bg-[#0B0E14] border border-[#05070A] shrink-0">
            <HardwareMeterBar dbfs={telemetry.guitarInDbfs} label="IN" vertical segments={10} labelColor="#38BDF8" />
            <HardwareMeterBar dbfs={telemetry.masterOutDbfs} label="OUT" vertical segments={10} labelColor="#22FF9E" />
          </div>
        </div>
      </div>

      {/* Bottom Area: Compact Vertical Meter Bridge Row (occupies minimal vertical space) */}
      <div className={`rounded-xl p-3 [@media(max-height:500px)]:p-2 flex-1 flex flex-col gap-2 [@media(max-height:500px)]:gap-1 min-h-0 overflow-hidden ${cardClass}`}>
        <div className="flex items-center justify-between shrink-0">
          <div className="font-mono-tech text-[10px] [@media(max-height:500px)]:text-[9px] font-bold tracking-widest uppercase text-[#94A3B8]">
            {isEn
              ? `SIGNAL CHAIN STAGES (${orderedSlots.length})`
              : `ESTÁGIOS DA CADEIA DE SINAL (${orderedSlots.length})`}
          </div>

          {totalPages > 1 && (
            <div className="flex items-center gap-1">
              <button
                type="button"
                disabled={page === 0}
                onClick={() => setPage((p) => Math.max(0, p - 1))}
                className="p-0.5 rounded border border-slate-600 bg-[#12171D] text-slate-100 disabled:bg-[#0D1117] disabled:border-[#242C3A] disabled:text-[#475569] cursor-pointer"
              >
                <ChevronLeft className="w-3.5 h-3.5" />
              </button>
              <span className="font-mono-tech text-[10px] font-bold tnum px-1">
                {page + 1}/{totalPages}
              </span>
              <button
                type="button"
                disabled={page >= totalPages - 1}
                onClick={() => setPage((p) => Math.min(totalPages - 1, p + 1))}
                className="p-0.5 rounded border border-slate-600 bg-[#12171D] text-slate-100 disabled:bg-[#0D1117] disabled:border-[#242C3A] disabled:text-[#475569] cursor-pointer"
              >
                <ChevronRight className="w-3.5 h-3.5" />
              </button>
            </div>
          )}
        </div>

        {orderedSlots.length === 0 ? (
          <div className="flex-1 flex items-center justify-center text-xs text-[#94A3B8]">
            {isEn
              ? 'No modules in the active chain yet.'
              : 'Nenhum módulo inserido na cadeia ativa ainda.'}
          </div>
        ) : (
          <div className="flex-1 min-h-0 grid grid-cols-4 md:grid-cols-8 gap-2 [@media(max-height:500px)]:gap-1.5 items-stretch">
            {visibleSlots.map((slot) => {
              const occupied = isSlotOccupied(slot);
              const active = occupied && slot.bypassState === SlotBypassState.ACTIVE;
              const cat = resolveCenasCategory(slot, acervoItems);
              const style = CENAS_CATEGORY_STYLES[cat];
              const hw = resolveSlotHardwareColors(slot, acervoItems);
              const inDb = telemetry.stageInDbfs[slot.slotIndex] ?? -96;
              const outDb = telemetry.stageOutDbfs[slot.slotIndex] ?? -96;

              return (
                <div
                  key={slot.slotIndex}
                  style={{
                    backgroundColor: occupied ? hw.faceplate : '#12171D',
                    backgroundImage: occupied ? getGearSurfacePattern(hw.gearType) : 'none',
                    borderColor: occupied ? hw.accentBorder : '#334155',
                    color: occupied ? hw.ink : '#94A3B8',
                  }}
                  className="rounded-lg p-2 [@media(max-height:500px)]:p-1.5 border-[1.5px] flex flex-col justify-between gap-1.5 [@media(max-height:500px)]:gap-1 min-h-0 overflow-hidden"
                >
                  <div className="flex items-center justify-between gap-1 shrink-0">
                    <span
                      className="px-1.5 py-0.5 [@media(max-height:500px)]:py-0 rounded border font-mono-tech text-[8.5px] [@media(max-height:500px)]:text-[8px] font-bold truncate bg-[#0B0E14]"
                      style={{
                        color: occupied ? hw.accentBorder : '#94A3B8',
                        borderColor: occupied ? hw.accentBorder : '#334155',
                      }}
                    >
                      #{slot.slotIndex + 1} {style.label}
                    </span>
                    <span className="p-0.5 rounded-full bg-[#0B0E14] border border-[#05070A] flex items-center justify-center shrink-0">
                      <VintageJewelLed active={active} activeColor={hw.accentBorder} size={7} />
                    </span>
                  </div>

                  <div
                    className="text-[10.5px] [@media(max-height:500px)]:text-[9px] font-extrabold leading-tight truncate shrink-0"
                    style={{ color: occupied ? hw.ink : '#94A3B8' }}
                  >
                    {occupied ? slot.title : isEn ? 'Bypass / Empty' : 'Vazio'}
                  </div>

                  <div className="flex-1 min-h-0 rounded-md px-2 py-1.5 [@media(max-height:500px)]:p-1 bg-[#0B0E14] border border-[#05070A] flex items-stretch justify-center gap-3">
                    <HardwareMeterBar dbfs={inDb} label="IN" vertical segments={12} labelColor="#38BDF8" />
                    <HardwareMeterBar dbfs={outDb} label="OUT" vertical segments={12} labelColor="#22FF9E" />
                  </div>
                </div>
              );
            })}
          </div>
        )}
      </div>
    </div>
  );
};
