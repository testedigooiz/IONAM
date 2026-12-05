import React from 'react';
import { SILENCE_DBFS } from '../model/rigModels';

interface HardwareMeterBarProps {
  dbfs: number;
  label?: string;
  segments?: number;
  compact?: boolean;
  vertical?: boolean;
  labelColor?: string;
}

export const HardwareMeterBar: React.FC<HardwareMeterBarProps> = ({
  dbfs,
  label,
  segments = 24,
  compact = false,
  vertical = false,
  labelColor,
}) => {
  const clamped = Math.max(SILENCE_DBFS, Math.min(0, dbfs));
  // Map -60..0 dBFS onto 0..1
  const norm = Math.max(0, Math.min(1, (clamped + 60) / 60));
  const litCount = Math.round(norm * segments);

  if (vertical) {
    const vSegments = Math.min(segments, 14);
    const vLitCount = Math.round(norm * vSegments);
    return (
      <div className="h-full min-h-0 flex flex-col items-center gap-1 select-none">
        <div className="flex-1 min-h-0 w-full max-w-[20px] flex flex-col-reverse gap-[2px] rounded px-1 py-1 bg-[#12171D] border border-[#334155]">
          {Array.from({ length: vSegments }, (_, i) => {
            const isLit = i < vLitCount;
            const ratio = (i + 1) / vSegments;
            let activeColor = '#22FF9E';
            if (ratio > 0.85) activeColor = '#F43F5E';
            else if (ratio > 0.68) activeColor = '#E2E8F0';

            return (
              <div
                key={i}
                className="flex-1 min-h-[2px] w-full rounded-[1px] transition-colors duration-75"
                style={{
                  backgroundColor: isLit ? activeColor : '#1E2732',
                  boxShadow: isLit ? `0 0 4px ${activeColor}88` : undefined,
                }}
              />
            );
          })}
        </div>
        {label !== undefined && (
          <div className="flex flex-col items-center leading-none gap-0.5 shrink-0">
            <span
              className="font-mono-tech text-[8px] font-bold tracking-wider uppercase"
              style={labelColor ? { color: labelColor } : undefined}
            >
              {label}
            </span>
            <span
              className={`font-mono-tech text-[8px] font-bold tnum ${
                clamped <= -90
                  ? 'text-slate-500'
                  : clamped > -3
                    ? 'text-rose-400'
                    : clamped > -12
                      ? 'text-white'
                      : 'text-emerald-400'
              }`}
            >
              {clamped <= -90 ? '-∞' : `${clamped.toFixed(0)}`}
            </span>
          </div>
        )}
      </div>
    );
  }

  return (
    <div className={`flex flex-col ${compact ? 'gap-0.5' : 'gap-1'} w-full`}>
      {label !== undefined && (
        <div className={`flex items-center justify-between ${compact ? 'text-[9px] leading-none' : 'text-[10px]'} font-mono-tech`}>
          <span className="text-slate-400 font-semibold tracking-wider">{label}</span>
          <span
            className={`tnum font-bold ${
              clamped > -3
                ? 'text-rose-400'
                : clamped > -12
                  ? 'text-white'
                  : 'text-emerald-400'
            }`}
          >
            {clamped <= -90 ? '-∞ dB' : `${clamped.toFixed(1)} dB`}
          </span>
        </div>
      )}
      <div className={`flex items-center gap-[2px] rounded px-1 ${compact ? 'py-0.5' : 'py-1'} bg-[#12171D] border border-[#334155]`}>
        {Array.from({ length: segments }, (_, i) => {
          const isLit = i < litCount;
          const ratio = (i + 1) / segments;
          let activeColor = '#22FF9E';
          if (ratio > 0.85) activeColor = '#F43F5E';
          else if (ratio > 0.68) activeColor = '#E2E8F0';

          return (
            <div
              key={i}
              className="flex-1 rounded-[1px] transition-colors duration-75"
              style={{
                height: compact ? 5 : 10,
                backgroundColor: isLit ? activeColor : '#1E2732',
                boxShadow: isLit ? `0 0 4px ${activeColor}88` : undefined,
              }}
            />
          );
        })}
      </div>
    </div>
  );
};
