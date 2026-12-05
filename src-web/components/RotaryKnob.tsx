import React, { useId, useRef, useState } from 'react';

interface AmpKnobProps {
  label: string;
  value: number;
  min: number;
  max: number;
  defaultValue?: number;
  step?: number;
  unit?: string;
  decimals?: number;
  size?: number;
  accentColor?: string;
  dimmed?: boolean;
  onChange: (value: number) => void;
  formatValue?: (val: number) => string;
}

const KNURLED_NOTCH_ANGLES = Array.from({ length: 18 }, (_, i) => i * 20);
const SCALE_TICKS = Array.from({ length: 11 }, (_, i) => -135 + i * 27);

export const AmpKnob: React.FC<AmpKnobProps> = ({
  label,
  value,
  min,
  max,
  defaultValue,
  step = 0.1,
  unit = '',
  decimals = 1,
  size = 56,
  accentColor,
  dimmed = false,
  onChange,
  formatValue,
}) => {
  const uid = useId().replace(/:/g, '');
  const [dragging, setDragging] = useState(false);
  const startRef = useRef<{ y: number; x: number; startVal: number } | null>(null);

  const clamped = Math.min(max, Math.max(min, value));
  const norm = max === min ? 0.5 : (clamped - min) / (max - min);
  // Sweep from -135 deg to +135 deg (270 deg total), where 0 deg is 12 o'clock
  const angleDeg = -135 + norm * 270;

  const activeAccent = accentColor ?? '#FFFFFF';
  const cx = 50;
  const cy = 50;
  const arcRadius = 44;

  const polarToCartesian = (deg: number, r: number) => {
    const rad = ((deg - 90) * Math.PI) / 180;
    return {
      x: cx + r * Math.cos(rad),
      y: cy + r * Math.sin(rad),
    };
  };

  const describeArc = (startAngle: number, endAngle: number, r: number) => {
    const start = polarToCartesian(endAngle, r);
    const end = polarToCartesian(startAngle, r);
    const largeArcFlag = endAngle - startAngle <= 180 ? '0' : '1';
    return `M ${start.x} ${start.y} A ${r} ${r} 0 ${largeArcFlag} 0 ${end.x} ${end.y}`;
  };

  const commitValue = (next: number) => {
    const snapped = Math.round(next / step) * step;
    const bounded = Math.min(max, Math.max(min, Number(snapped.toFixed(4))));
    onChange(bounded);
  };

  const handlePointerDown = (e: React.PointerEvent<HTMLDivElement>) => {
    e.preventDefault();
    e.currentTarget.setPointerCapture(e.pointerId);
    setDragging(true);
    startRef.current = { y: e.clientY, x: e.clientX, startVal: clamped };
  };

  const handlePointerMove = (e: React.PointerEvent<HTMLDivElement>) => {
    if (!dragging || !startRef.current) return;
    const dy = startRef.current.y - e.clientY;
    const dx = e.clientX - startRef.current.x;
    const deltaPx = dy + dx * 0.45;
    const range = max - min;
    const sensitivity = e.shiftKey ? 360 : 140;
    commitValue(startRef.current.startVal + (deltaPx / sensitivity) * range);
  };

  const handlePointerUp = (e: React.PointerEvent<HTMLDivElement>) => {
    if (dragging) {
      try {
        e.currentTarget.releasePointerCapture(e.pointerId);
      } catch {
        // ignore
      }
      setDragging(false);
      startRef.current = null;
    }
  };

  const handleWheel = (e: React.WheelEvent<HTMLDivElement>) => {
    e.preventDefault();
    const dir = e.deltaY < 0 ? 1 : -1;
    const delta = (max - min) * 0.025 * dir;
    commitValue(clamped + delta);
  };

  const handleDoubleClick = () => {
    if (defaultValue !== undefined) {
      onChange(defaultValue);
    } else if (min < 0 && max > 0) {
      onChange(0);
    } else {
      onChange(Number(((min + max) / 2).toFixed(2)));
    }
  };

  const displayText = formatValue
    ? formatValue(clamped)
    : `${clamped > 0 && min < 0 ? '+' : ''}${clamped.toFixed(decimals)}${unit}`;

  const socketId = `knob-socket-${uid}`;
  const skirtId = `knob-skirt-${uid}`;
  const capId = `knob-cap-${uid}`;
  const sheenId = `knob-sheen-${uid}`;
  const shadowId = `knob-shadow-${uid}`;

  return (
    <div
      className="flex flex-col items-center select-none shrink-0"
      style={{ width: formatValue ? Math.max(size + 42, 108) : Math.max(size + 12, 64) }}
    >
      <div
        onPointerDown={handlePointerDown}
        onPointerMove={handlePointerMove}
        onPointerUp={handlePointerUp}
        onPointerCancel={handlePointerUp}
        onWheel={handleWheel}
        onDoubleClick={handleDoubleClick}
        title={`${label}: ${displayText} (arraste ou duplo-clique para resetar)`}
        className="relative cursor-ns-resize touch-none group"
        style={{ width: size, height: size }}
      >
        <svg viewBox="0 0 100 100" className="w-full h-full overflow-hidden">
          <defs>
            {/* Recessed chassis well gradient */}
            <radialGradient id={socketId} cx="50%" cy="50%" r="50%">
              <stop offset="68%" stopColor="#070A0E" />
              <stop offset="92%" stopColor="#121820" />
              <stop offset="100%" stopColor="#26313E" />
            </radialGradient>

            {/* Anodized dark skirt body */}
            <linearGradient id={skirtId} x1="15%" y1="10%" x2="85%" y2="90%">
              <stop offset="0%" stopColor="#3B4654" />
              <stop offset="45%" stopColor="#1B2129" />
              <stop offset="100%" stopColor="#0E1217" />
            </linearGradient>

            {/* Machined aluminum top cap */}
            <linearGradient id={capId} x1="18%" y1="12%" x2="82%" y2="88%">
              <stop offset="0%" stopColor="#5D6B7D" />
              <stop offset="32%" stopColor="#394452" />
              <stop offset="72%" stopColor="#1D242D" />
              <stop offset="100%" stopColor="#323D4B" />
            </linearGradient>

            {/* Brushed radial sheen overlay */}
            <radialGradient id={sheenId} cx="35%" cy="28%" r="70%">
              <stop offset="0%" stopColor="#FFFFFF" stopOpacity="0.22" />
              <stop offset="55%" stopColor="#FFFFFF" stopOpacity="0.03" />
              <stop offset="100%" stopColor="#000000" stopOpacity="0.35" />
            </radialGradient>

            {/* Cast drop shadow beneath floating dial */}
            <filter id={shadowId} x="-30%" y="-30%" width="160%" height="160%">
              <feDropShadow dx="0" dy="3.2" stdDeviation="2.4" floodColor="#000000" floodOpacity="0.78" />
            </filter>
          </defs>

          {/* Outer scale ticks (faceplate silkscreen, cleanly inside LED arc) */}
          {SCALE_TICKS.map((tickDeg, idx) => {
            const isCenter = idx === 5;
            const inner = polarToCartesian(tickDeg, 35.5);
            const outer = polarToCartesian(tickDeg, isCenter ? 39.2 : 38.0);
            const lit = tickDeg <= angleDeg + 1;
            const tickColor = dimmed
              ? lit
                ? '#64748B'
                : '#334155'
              : lit
                ? activeAccent
                : '#475569';
            return (
              <line
                key={tickDeg}
                x1={inner.x}
                y1={inner.y}
                x2={outer.x}
                y2={outer.y}
                stroke={tickColor}
                strokeWidth={isCenter ? '1.5' : '1.05'}
                strokeLinecap="round"
              />
            );
          })}

          {/* Subtle LED collar arc */}
          <path
            d={describeArc(-135, 135, arcRadius)}
            fill="none"
            stroke="#161D25"
            strokeWidth="2.6"
            strokeLinecap="round"
          />
          {norm > 0.005 && (
            <path
              d={describeArc(-135, angleDeg, arcRadius)}
              fill="none"
              stroke={dimmed ? '#475569' : activeAccent}
              strokeWidth="2.6"
              strokeLinecap="round"
              style={{
                filter: !dimmed && dragging ? `drop-shadow(0 0 3px ${activeAccent})` : undefined,
              }}
            />
          )}

          {/* Machined recessed nut / well with unified accent collar */}
          <circle
            cx={cx}
            cy={cy}
            r="32.5"
            fill={`url(#${socketId})`}
            stroke={dimmed ? '#334155' : activeAccent}
            strokeWidth="1.15"
          />

          {/* Rotating hardware dial body (knurled skirt + brushed cap + engraved pointer) */}
          <g transform={`rotate(${angleDeg} ${cx} ${cy})`} filter={`url(#${shadowId})`}>
            {/* Fluted anodized skirt */}
            <circle
              cx={cx}
              cy={cy}
              r="29"
              fill={`url(#${skirtId})`}
              stroke={dimmed ? '#334155' : activeAccent}
              strokeWidth="1.2"
            />

            {/* Tactile knurling flutes around the edge */}
            {KNURLED_NOTCH_ANGLES.map((deg) => {
              const rad = (deg * Math.PI) / 180;
              const x1 = cx + 25.2 * Math.cos(rad);
              const y1 = cy + 25.2 * Math.sin(rad);
              const x2 = cx + 28.8 * Math.cos(rad);
              const y2 = cy + 28.8 * Math.sin(rad);
              return (
                <line
                  key={deg}
                  x1={x1}
                  y1={y1}
                  x2={x2}
                  y2={y2}
                  stroke="#0B0F14"
                  strokeWidth="1.8"
                  strokeLinecap="round"
                />
              );
            })}

            {/* Skirt inner step shadow */}
            <circle cx={cx} cy={cy} r="23.5" fill="#0C1016" />

            {/* Brushed metal center cap */}
            <circle cx={cx} cy={cy} r="22" fill={`url(#${capId})`} />
            <circle
              cx={cx}
              cy={cy}
              r="21.5"
              fill={`url(#${sheenId})`}
              stroke={dimmed ? '#475569' : activeAccent}
              strokeWidth="1.05"
            />

            {/* Lathe concentric groove rings */}
            <circle cx={cx} cy={cy} r="15" fill="none" stroke="#2D3748" strokeWidth="0.7" />
            <circle cx={cx} cy={cy} r="9" fill="none" stroke="#11161D" strokeWidth="0.7" />

            {/* Recessed indicator groove + crisp hardware pointer line (contained cleanly inside cap bevel) */}
            <line
              x1={cx}
              y1={cy - 5}
              x2={cx}
              y2={cy - 21.5}
              stroke="#070A0E"
              strokeWidth="4.4"
              strokeLinecap="round"
            />
            <line
              x1={cx}
              y1={cy - 6}
              x2={cx}
              y2={cy - 20.8}
              stroke={dimmed ? '#64748B' : activeAccent}
              strokeWidth="2.4"
              strokeLinecap="round"
            />
          </g>
        </svg>
      </div>
      <span
        className={`${
          size <= 38
            ? 'mt-0 text-[8px] leading-[10px]'
            : size >= 68
              ? 'mt-1.5 text-[10.5px]'
              : 'mt-1 text-[10px]'
        } font-bold tracking-wider uppercase truncate max-w-full text-slate-300`}
      >
        {label}
      </span>
      <span
        className={`font-mono-tech ${
          size <= 38
            ? 'text-[8.5px] leading-[10px]'
            : size >= 68
              ? 'text-[10.5px]'
              : 'text-[10px]'
        } font-semibold tnum text-slate-100 truncate max-w-full text-center`}
        title={displayText}
      >
        {displayText}
      </span>
    </div>
  );
};
