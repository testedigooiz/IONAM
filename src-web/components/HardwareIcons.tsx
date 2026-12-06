import React from 'react';
import { CabSpeakerLayout } from '../model/rigModels';

interface IconProps {
  color?: string;
  size?: number;
  className?: string;
}

export const CenasNavIcon: React.FC<IconProps> = ({ color = 'currentColor', size = 20, className }) => (
  <svg width={size} height={size} viewBox="0 0 24 24" fill="none" className={className}>
    <rect x="3" y="4" width="18" height="4.5" rx="1.2" stroke={color} strokeWidth="1.7" />
    <circle cx="6.5" cy="6.25" r="0.9" fill={color} />
    <rect x="3" y="10" width="18" height="4.5" rx="1.2" stroke={color} strokeWidth="1.7" />
    <circle cx="6.5" cy="12.25" r="0.9" fill={color} />
    <rect x="3" y="16" width="18" height="4.5" rx="1.2" stroke={color} strokeWidth="1.7" />
    <circle cx="6.5" cy="18.25" r="0.9" fill={color} />
  </svg>
);

export const StompBoxIcon: React.FC<IconProps> = ({ color = 'currentColor', size = 20, className }) => (
  <svg width={size} height={size} viewBox="0 0 24 24" fill="none" className={className}>
    <rect x="4.8" y="1" width="14.4" height="22" rx="2.2" stroke={color} strokeWidth="1.6" />
    <rect x="1.2" y="11.3" width="3.6" height="2.4" rx="1.2" stroke={color} strokeWidth="1.1" />
    <rect x="19.2" y="11.3" width="3.6" height="2.4" rx="1.2" stroke={color} strokeWidth="1.1" />
    <circle cx="2" cy="12.5" r="0.6" stroke={color} strokeWidth="0.8" />
    <circle cx="22" cy="12.5" r="0.6" stroke={color} strokeWidth="0.8" />
    {[
      { x: 8.4, y: 6.5 },
      { x: 15.6, y: 6.5 },
      { x: 12, y: 10 },
    ].map(({ x, y }) => (
      <g key={x}>
        <circle cx={x} cy={y} r="1.3" stroke={color} strokeWidth="1" />
        <line x1={x} y1={y} x2={x + 0.5} y2={y - 0.7} stroke={color} strokeWidth="0.9" strokeLinecap="round" />
      </g>
    ))}
    <circle cx="7.2" cy="16.6" r="0.6" fill={color} />
    <circle cx="7.2" cy="18.5" r="0.6" fill={color} />
    <circle cx="12" cy="17.5" r="1.8" stroke={color} strokeWidth="1.3" />
    <circle cx="12" cy="17.5" r="1" stroke={color} strokeWidth="0.9" />
  </svg>
);

export const ProCoRatIcon: React.FC<IconProps> = ({ color = 'currentColor', size = 20, className }) => (
  <svg width={size} height={size} viewBox="0 0 24 24" fill="none" className={className}>
    <rect x="4.5" y="2.2" width="15" height="19.6" rx="2.2" stroke={color} strokeWidth="1.7" />
    <circle cx="8" cy="6.2" r="1.25" fill={color} />
    <circle cx="12" cy="6.2" r="1.25" fill={color} />
    <circle cx="16" cy="6.2" r="1.25" fill={color} />
    <rect x="6.8" y="9" width="10.4" height="5" rx="1" stroke={color} strokeWidth="1.4" />
    <circle cx="12" cy="17.4" r="2" stroke={color} strokeWidth="1.5" />
    <circle cx="12" cy="17.4" r="0.7" fill={color} />
  </svg>
);

export const ComboAmpIcon: React.FC<IconProps> = ({ color = 'currentColor', size = 20, className }) => (
  <svg width={size} height={size} viewBox="0 0 24 24" fill="none" className={className}>
    <rect x="2" y="2.5" width="20" height="19" rx="2.2" stroke={color} strokeWidth="1.9" />
    <line x1="2.8" y1="8.2" x2="21.2" y2="8.2" stroke={color} strokeWidth="1.6" />
    <circle cx="5.8" cy="5.35" r="1.05" fill={color} />
    <circle cx="9.1" cy="5.35" r="1.05" fill={color} />
    <circle cx="12.4" cy="5.35" r="1.05" fill={color} />
    <circle cx="15.7" cy="5.35" r="1.05" fill={color} />
    <rect x="18" y="4.4" width="1.8" height="1.9" rx="0.4" fill={color} />
    <circle cx="12" cy="14.8" r="5" stroke={color} strokeWidth="1.7" />
    <circle cx="12" cy="14.8" r="2.9" stroke={color} strokeWidth="1" />
    <circle cx="12" cy="14.8" r="1.4" fill={color} />
  </svg>
);

export const HeadAmpIcon: React.FC<IconProps> = ({ color = 'currentColor', size = 20, className }) => (
  <svg width={size} height={size} viewBox="0 0 24 24" fill="none" className={className}>
    <path d="M9 5.5V4C9 3.4 9.5 3 10.1 3H13.9C14.5 3 15 3.4 15 4V5.5" stroke={color} strokeWidth="1.5" />
    <rect x="2.5" y="6" width="19" height="12" rx="1.8" stroke={color} strokeWidth="1.7" />
    <line x1="3" y1="12.5" x2="21" y2="12.5" stroke={color} strokeWidth="1.3" />
    <circle cx="6.2" cy="15.5" r="1" fill={color} />
    <circle cx="9.6" cy="15.5" r="1" fill={color} />
    <circle cx="13" cy="15.5" r="1" fill={color} />
    <circle cx="16.4" cy="15.5" r="1" fill={color} />
    <rect x="17.8" y="14.5" width="1.8" height="2" rx="0.5" fill={color} />
  </svg>
);

interface CabIconProps extends IconProps {
  speakerLayout?: CabSpeakerLayout;
}

export const CabSpeaker4x12Icon: React.FC<CabIconProps> = ({
  color = 'currentColor',
  size = 20,
  className,
  speakerLayout = '2x2',
}) => (
  <svg width={size} height={size} viewBox="0 0 24 24" fill="none" className={className}>
    <rect x="3.5" y="3" width="17" height="18" rx="1.8" stroke={color} strokeWidth="1.7" />
    {speakerLayout === '1x1' ? (
      <>
        <circle cx="12" cy="12" r="5.2" stroke={color} strokeWidth="1.6" />
        <circle cx="12" cy="12" r="1.6" fill={color} />
      </>
    ) : speakerLayout === '1x2' ? (
      <>
        <circle cx="8.3" cy="12" r="2.9" stroke={color} strokeWidth="1.4" />
        <circle cx="8.3" cy="12" r="0.9" fill={color} />
        <circle cx="15.7" cy="12" r="2.9" stroke={color} strokeWidth="1.4" />
        <circle cx="15.7" cy="12" r="0.9" fill={color} />
      </>
    ) : speakerLayout === '2x1' ? (
      <>
        <circle cx="12" cy="8.1" r="2.9" stroke={color} strokeWidth="1.4" />
        <circle cx="12" cy="8.1" r="0.9" fill={color} />
        <circle cx="12" cy="15.9" r="2.9" stroke={color} strokeWidth="1.4" />
        <circle cx="12" cy="15.9" r="0.9" fill={color} />
      </>
    ) : (
      <>
        <circle cx="8.5" cy="8.2" r="2.7" stroke={color} strokeWidth="1.4" />
        <circle cx="8.5" cy="8.2" r="0.8" fill={color} />
        <circle cx="15.5" cy="8.2" r="2.7" stroke={color} strokeWidth="1.4" />
        <circle cx="15.5" cy="8.2" r="0.8" fill={color} />
        <circle cx="8.5" cy="15.8" r="2.7" stroke={color} strokeWidth="1.4" />
        <circle cx="8.5" cy="15.8" r="0.8" fill={color} />
        <circle cx="15.5" cy="15.8" r="2.7" stroke={color} strokeWidth="1.4" />
        <circle cx="15.5" cy="15.8" r="0.8" fill={color} />
      </>
    )}
  </svg>
);

export const RigStackIcon: React.FC<IconProps> = ({ color = 'currentColor', size = 20, className }) => (
  <svg width={size} height={size} viewBox="0 0 24 24" fill="none" className={className}>
    <rect x="4" y="2.5" width="16" height="6" rx="1.3" stroke={color} strokeWidth="1.6" />
    <circle cx="7.5" cy="5.5" r="0.8" fill={color} />
    <circle cx="10.5" cy="5.5" r="0.8" fill={color} />
    <circle cx="13.5" cy="5.5" r="0.8" fill={color} />
    <rect x="3.5" y="10" width="17" height="11.5" rx="1.6" stroke={color} strokeWidth="1.6" />
    <circle cx="8.5" cy="15.75" r="2.4" stroke={color} strokeWidth="1.3" />
    <circle cx="15.5" cy="15.75" r="2.4" stroke={color} strokeWidth="1.3" />
  </svg>
);

export const DspFxIcon: React.FC<IconProps> = ({ color = 'currentColor', size = 20, className }) => (
  <svg width={size} height={size} viewBox="0 0 24 24" fill="none" className={className}>
    <rect x="5" y="5" width="14" height="14" rx="2.4" stroke={color} strokeWidth="1.7" />
    <line x1="8.5" y1="2.2" x2="8.5" y2="5" stroke={color} strokeWidth="1.5" strokeLinecap="round" />
    <line x1="12" y1="2.2" x2="12" y2="5" stroke={color} strokeWidth="1.5" strokeLinecap="round" />
    <line x1="15.5" y1="2.2" x2="15.5" y2="5" stroke={color} strokeWidth="1.5" strokeLinecap="round" />
    <line x1="8.5" y1="19" x2="8.5" y2="21.8" stroke={color} strokeWidth="1.5" strokeLinecap="round" />
    <line x1="12" y1="19" x2="12" y2="21.8" stroke={color} strokeWidth="1.5" strokeLinecap="round" />
    <line x1="15.5" y1="19" x2="15.5" y2="21.8" stroke={color} strokeWidth="1.5" strokeLinecap="round" />
    <line x1="2.2" y1="8.5" x2="5" y2="8.5" stroke={color} strokeWidth="1.5" strokeLinecap="round" />
    <line x1="2.2" y1="12" x2="5" y2="12" stroke={color} strokeWidth="1.5" strokeLinecap="round" />
    <line x1="2.2" y1="15.5" x2="5" y2="15.5" stroke={color} strokeWidth="1.5" strokeLinecap="round" />
    <line x1="19" y1="8.5" x2="21.8" y2="8.5" stroke={color} strokeWidth="1.5" strokeLinecap="round" />
    <line x1="19" y1="12" x2="21.8" y2="12" stroke={color} strokeWidth="1.5" strokeLinecap="round" />
    <line x1="19" y1="15.5" x2="21.8" y2="15.5" stroke={color} strokeWidth="1.5" strokeLinecap="round" />
    <path
      d="M7.3 13.4C8.6 9.8 10 9.8 11.2 13.4C12.3 16.4 13.6 16.4 14.9 13"
      stroke={color}
      strokeWidth="1.7"
      strokeLinecap="round"
    />
    <path
      d="M15.8 7L16.3 8.2L17.5 8.7L16.3 9.2L15.8 10.4L15.3 9.2L14.1 8.7L15.3 8.2Z"
      fill={color}
    />
  </svg>
);

export const DspSlidersIcon = DspFxIcon;

export const WhammyIcon: React.FC<IconProps> = ({ color = 'currentColor', size = 20, className }) => (
  <svg width={size} height={size} viewBox="0 0 24 24" fill="none" className={className}>
    <rect x="4" y="3" width="16" height="18" rx="2.4" stroke={color} strokeWidth="1.7" />
    <path d="M8 14L12 8.5L16 14" stroke={color} strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round" />
    <path d="M9 17.5H15" stroke={color} strokeWidth="1.8" strokeLinecap="round" />
    <circle cx="12" cy="5.8" r="1.1" fill={color} />
  </svg>
);

export const OctaverIcon: React.FC<IconProps> = ({ color = 'currentColor', size = 20, className }) => (
  <svg width={size} height={size} viewBox="0 0 24 24" fill="none" className={className}>
    <rect x="4" y="3" width="16" height="18" rx="2.4" stroke={color} strokeWidth="1.7" />
    <path d="M6.8 14.5H9.8V10H13.5V16.5H17.2" stroke={color} strokeWidth="1.7" strokeLinecap="round" strokeLinejoin="round" />
    <circle cx="9.2" cy="6.4" r="1.1" fill={color} />
    <circle cx="14.8" cy="6.4" r="1.1" fill={color} />
  </svg>
);

export const TunerIcon: React.FC<IconProps> = ({ color = 'currentColor', size = 20, className }) => (
  <svg width={size} height={size} viewBox="0 0 24 24" fill="none" className={className}>
    <path d="M4.5 16.5A8 8 0 0 1 19.5 16.5" stroke={color} strokeWidth="1.8" strokeLinecap="round" />
    <line x1="12" y1="16.5" x2="15.5" y2="8.5" stroke={color} strokeWidth="1.8" strokeLinecap="round" />
    <circle cx="12" cy="16.5" r="1.6" fill={color} />
    <line x1="12" y1="6.5" x2="12" y2="8.5" stroke={color} strokeWidth="1.6" strokeLinecap="round" />
  </svg>
);

export const MetronomeIcon: React.FC<IconProps> = ({ color = 'currentColor', size = 20, className }) => (
  <svg width={size} height={size} viewBox="0 0 24 24" fill="none" className={className}>
    <path d="M7.5 20L10.5 4.5H13.5L16.5 20H7.5Z" stroke={color} strokeWidth="1.7" strokeLinejoin="round" />
    <line x1="12" y1="17" x2="17" y2="7.5" stroke={color} strokeWidth="1.7" strokeLinecap="round" />
    <circle cx="15.4" cy="10.6" r="1.5" fill={color} />
  </svg>
);

export const HexBoltScrew: React.FC<{ size?: number }> = ({ size = 10 }) => (
  <svg width={size} height={size} viewBox="0 0 16 16" className="shrink-0">
    <circle
      cx="8"
      cy="8"
      r="7"
      fill="#1A2028"
      stroke="#5A6B7E"
      strokeWidth="1.2"
    />
    <line
      x1="4.5"
      y1="8"
      x2="11.5"
      y2="8"
      stroke="#64748B"
      strokeWidth="1.5"
      strokeLinecap="round"
    />
  </svg>
);

export const VintageJewelLed: React.FC<{ active: boolean; activeColor?: string; size?: number }> = ({
  active,
  activeColor = '#FFFFFF',
  size = 11,
}) => (
  <span
    className="inline-block rounded-full shrink-0 transition-all duration-150"
    style={{
      width: size,
      height: size,
      background: active
        ? `radial-gradient(circle at 35% 35%, #FFFFFF 0%, ${activeColor} 55%, ${activeColor} 100%)`
        : 'radial-gradient(circle at 35% 35%, #64748B 0%, #334155 60%, #1E293B 100%)',
      boxShadow: active ? `0 0 8px ${activeColor}, inset 0 0 2px #FFFFFF` : 'inset 0 1px 2px #05080D',
      border: '1px solid #0F172A',
    }}
  />
);

export const AnalogFootSwitch: React.FC<{
  active: boolean;
  onClick?: (e: React.MouseEvent) => void;
  size?: number;
  pulseColor?: string;
  asSpan?: boolean;
}> = ({ active, onClick, size = 24, pulseColor = '#22FF9E', asSpan = false }) => {
  const innerSize = Math.max(6, Math.round(size * 0.44));
  const ledClass = active ? 'rounded-full cordex-switch-led-pulse' : 'rounded-full';
  const ledStyle: React.CSSProperties = active
    ? ({
        width: innerSize,
        height: innerSize,
        border: '1px solid #0B0E14',
        '--led-pulse-color': pulseColor,
      } as React.CSSProperties)
    : {
        width: innerSize,
        height: innerSize,
        backgroundColor: '#334155',
        border: '1px solid #0F172A',
      };

  const shellStyle: React.CSSProperties = {
    width: size,
    height: size,
    background: 'radial-gradient(circle at 35% 30%, #94A3B8 0%, #475569 55%, #1E293B 100%)',
    border: `1.5px solid ${active ? '#FFFFFF' : '#475569'}`,
    boxShadow: active
      ? '0 0 0 1px #FFFFFF, inset 0 1px 1px #CBD5E1'
      : '0 2px 3px #090D12, inset 0 1px 1px #94A3B8',
  };

  if (asSpan) {
    return (
      <span
        aria-hidden="true"
        className="rounded-full flex items-center justify-center shrink-0 transition-transform"
        style={shellStyle}
      >
        <span className={ledClass} style={ledStyle} />
      </span>
    );
  }

  return (
    <button
      type="button"
      onClick={onClick}
      title={active ? 'Ativo (clique para Bypass)' : 'True Bypass (clique para Ativar)'}
      className="rounded-full flex items-center justify-center shrink-0 transition-all hover:scale-105 active:scale-95 cursor-pointer"
      style={shellStyle}
    >
      <span className={ledClass} style={ledStyle} />
    </button>
  );
};
