import React from 'react';
import {
  COMPRESSOR_PRESETS,
  CompressorParams,
  CompressorProfile,
  DspEffectKind,
  DspEffectsState,
} from '../model/rigModels';
import { AmpKnob } from '../components/RotaryKnob';
import { CompressorKnobRack } from '../components/CompressorKnobRack';
import { getDspModuleDescriptor, WHAMMY_MODE_PRESETS } from './dspRegistry';
import { useCompactViewportHeight } from '../hooks/useCompactViewportHeight';

interface DspInspectorPanelProps {
  dspKind: DspEffectKind | null;
  dspEffects: DspEffectsState;
  isEn: boolean;
  onUpdateDsp: (patch: Partial<DspEffectsState>) => void;
  onUpdateCompressor: (params: CompressorParams, profile: CompressorProfile) => void;
}

export const DspInspectorPanel: React.FC<DspInspectorPanelProps> = ({
  dspKind,
  dspEffects,
  isEn,
  onUpdateDsp,
  onUpdateCompressor,
}) => {
  const isCompactHeight = useCompactViewportHeight();
  if (!dspKind) return null;

  const descriptor = getDspModuleDescriptor(dspKind);
  const accentColor = descriptor.accentColor;
  const dspKnobSize = isCompactHeight ? 58 : 68;

  return (
    <div className="flex flex-col gap-2">
      <div className="flex items-center justify-between gap-2 text-[11px]">
        <span className="font-mono-tech font-bold uppercase tracking-wide truncate" style={{ color: accentColor }}>
          {isEn ? descriptor.titleEn : descriptor.titlePt}
        </span>
        <span className="font-mono-tech text-[10px] text-[#94A3B8] truncate">
          {isEn ? descriptor.descEn : descriptor.descPt}
        </span>
      </div>

      {dspKind === DspEffectKind.WHAMMY && (
        <div className="flex flex-wrap items-center justify-center gap-1.5 pb-1">
          {WHAMMY_MODE_PRESETS.map((preset) => {
            const active = dspEffects.whammy.mode === preset.mode;
            return (
              <button
                key={preset.mode}
                type="button"
                onClick={() =>
                  onUpdateDsp({
                    whammy: {
                      ...dspEffects.whammy,
                      mode: preset.mode,
                      semitones: preset.semitones,
                    },
                  })
                }
                className={`px-2.5 py-1 rounded-lg border font-mono-tech text-[10px] font-bold cursor-pointer transition-all ${
                  active
                    ? 'bg-white text-[#0E1318] border-white'
                    : 'bg-[#181E27] border-[#2C3545] text-slate-300 hover:bg-[#283242] hover:border-white hover:text-white'
                }`}
              >
                {preset.label}
              </button>
            );
          })}
        </div>
      )}

      {dspKind === DspEffectKind.COMPRESSOR ? (
        <CompressorKnobRack
          params={dspEffects.compressor}
          profile={dspEffects.compressorProfile}
          accentColor={accentColor}
          onSelectProfile={(prof) =>
            onUpdateCompressor(
              prof === CompressorProfile.CUSTOM
                ? dspEffects.compressor
                : { ...COMPRESSOR_PRESETS[prof] },
              prof
            )
          }
          onChangeParams={(params) => onUpdateCompressor(params, CompressorProfile.CUSTOM)}
        />
      ) : (
        <div className="flex flex-wrap items-center justify-center gap-3 sm:gap-6 py-1">
          {descriptor.params.map((param) => (
            <AmpKnob
              key={param.key}
              label={param.label}
              value={param.getValue(dspEffects)}
              min={param.min}
              max={param.max}
              step={param.step}
              unit={param.unit}
              decimals={param.decimals}
              size={dspKnobSize}
              accentColor={accentColor}
              onChange={(value) => onUpdateDsp(param.patchDsp(dspEffects, value))}
            />
          ))}
        </div>
      )}
    </div>
  );
};
