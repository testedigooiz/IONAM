import React from 'react';
import { COMPRESSOR_PRESETS, CompressorParams, CompressorProfile } from '../model/rigModels';
import { AmpKnob } from './RotaryKnob';
import { useCompactViewportHeight } from '../hooks/useCompactViewportHeight';

interface CompressorKnobRackProps {
  params: CompressorParams;
  profile: CompressorProfile;
  accentColor?: string;
  onSelectProfile: (profile: CompressorProfile) => void;
  onChangeParams: (next: CompressorParams) => void;
}

export const CompressorKnobRack: React.FC<CompressorKnobRackProps> = ({
  params,
  profile,
  accentColor = '#94A3B8',
  onSelectProfile,
  onChangeParams,
}) => {
  const isCompactHeight = useCompactViewportHeight();
  const knobSize = isCompactHeight ? 50 : 60;
  const profiles: CompressorProfile[] = [
    CompressorProfile.LIGHT,
    CompressorProfile.MEDIUM,
    CompressorProfile.HIGH,
    CompressorProfile.CUSTOM,
  ];

  const updateField = (patch: Partial<CompressorParams>) => {
    onChangeParams({ ...params, ...patch });
  };

  return (
    <div className="flex flex-col gap-2">
      {/* Preset Profile Selector */}
      <div className="grid grid-cols-4 gap-1">
        {profiles.map((p) => {
          const active = profile === p;
          return (
            <button
              key={p}
              type="button"
              onClick={() => {
                onSelectProfile(p);
              }}
              className={`py-1 rounded text-[9.5px] font-mono-tech font-bold tracking-wider transition-all cursor-pointer ${
                active
                  ? 'bg-white text-[#0B0D10]'
                  : 'bg-[#181E26] text-slate-300 border border-slate-700 hover:bg-[#283242] hover:border-white hover:text-white'
              }`}
            >
              {p}
            </button>
          );
        })}
      </div>

      {/* 6 Compressor Knobs in single-row hardware layout */}
      <div className="grid grid-cols-3 sm:grid-cols-6 gap-2 justify-items-center">
        <AmpKnob
          label="THRESH"
          value={params.thresholdDb}
          min={-48}
          max={0}
          step={0.5}
          unit="dB"
          decimals={1}
          size={knobSize}
          accentColor={accentColor}
          onChange={(v) => updateField({ thresholdDb: v })}
        />
        <AmpKnob
          label="RATIO"
          value={params.ratio}
          min={1}
          max={12}
          step={0.2}
          decimals={1}
          size={knobSize}
          accentColor={accentColor}
          formatValue={(v) => `${v.toFixed(1)}:1`}
          onChange={(v) => updateField({ ratio: v })}
        />
        <AmpKnob
          label="ATTACK"
          value={params.attackMs}
          min={0.5}
          max={50}
          step={0.5}
          unit="ms"
          decimals={1}
          size={knobSize}
          accentColor={accentColor}
          onChange={(v) => updateField({ attackMs: v })}
        />
        <AmpKnob
          label="RELEASE"
          value={params.releaseMs}
          min={20}
          max={500}
          step={5}
          unit="ms"
          decimals={0}
          size={knobSize}
          accentColor={accentColor}
          onChange={(v) => updateField({ releaseMs: v })}
        />
        <AmpKnob
          label="MAKEUP"
          value={params.makeupDb}
          min={-6}
          max={18}
          step={0.5}
          unit="dB"
          decimals={1}
          size={knobSize}
          accentColor={accentColor}
          onChange={(v) => updateField({ makeupDb: v })}
        />
        <AmpKnob
          label="MIX"
          value={params.mix * 100}
          min={0}
          max={100}
          step={1}
          unit="%"
          decimals={0}
          size={knobSize}
          accentColor={accentColor}
          onChange={(v) => updateField({ mix: v / 100 })}
        />
      </div>
    </div>
  );
};
