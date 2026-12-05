import React from 'react';
import { X } from 'lucide-react';
import { GEAR_TYPE_META, GearType } from '../model/rigModels';
import { ProCoRatIcon, StompBoxIcon } from './HardwareIcons';

interface DistortionChoiceModalProps {
  isEn: boolean;
  sampleName: string;
  onSelect: (gearType: GearType) => void;
  onCancel: () => void;
}

export const DistortionChoiceModal: React.FC<DistortionChoiceModalProps> = ({
  isEn,
  sampleName,
  onSelect,
  onCancel,
}) => {
  const classicMeta = GEAR_TYPE_META[GearType.DISTORTION];
  const ratMeta = GEAR_TYPE_META[GearType.DISTORTION_HIGH_GAIN];
  const fuzzMeta = GEAR_TYPE_META[GearType.FUZZ];
  const odMeta = GEAR_TYPE_META[GearType.OVERDRIVE];

  return (
    <div
      className="fixed inset-0 z-50 flex items-center justify-center bg-[#07090D] p-3"
      role="dialog"
      aria-modal="true"
      aria-label={isEn ? 'Choose distortion typology' : 'Escolher tipologia de distorção'}
    >
      <div className="w-full max-w-lg rounded-xl border p-4 shadow-2xl flex flex-col gap-3 bg-[#1A2028] border-[#5A6B7E] text-slate-100">
        <div className="flex items-start justify-between gap-2">
          <div className="min-w-0">
            <h3 className="font-mono-tech text-xs font-bold uppercase tracking-wider text-white">
              {isEn ? 'PEDAL / DISTORTION TYPE' : 'TIPO DE DISTORÇÃO / PEDAL'}
            </h3>
            <p className="text-[11px] text-slate-300 mt-1 leading-snug">
              {isEn
                ? `JSON metadata for "${sampleName}" did not specify Classic vs High Gain. Choose the pedal color:`
                : `O JSON de "${sampleName}" não especificou Classic vs High Gain. Escolha para aplicar a cor:`}
            </p>
          </div>
          <button
            type="button"
            onClick={onCancel}
            className="p-1 rounded border border-slate-600 bg-[#12171D] text-slate-300 hover:text-white hover:border-white cursor-pointer shrink-0"
            aria-label={isEn ? 'Cancel' : 'Cancelar'}
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        {/* Primary Classic vs Pro Co RAT High Gain */}
        <div className="grid grid-cols-1 sm:grid-cols-2 gap-2.5">
          <button
            type="button"
            onClick={() => onSelect(GearType.DISTORTION)}
            style={{
              backgroundColor: classicMeta.faceplate,
              borderColor: classicMeta.accentBorder,
              color: classicMeta.ink,
            }}
            className="p-3 rounded-xl border-2 text-left flex items-center gap-3 cursor-pointer transition-all hover:brightness-110 hover:ring-2 hover:ring-white"
          >
            <div
              className="w-10 h-10 rounded-lg bg-[#0B0E14] border flex items-center justify-center shrink-0"
              style={{ borderColor: classicMeta.accentBorder }}
            >
              <StompBoxIcon size={24} color={classicMeta.accentBorder} />
            </div>
            <div className="min-w-0">
              <div className="text-xs font-extrabold" style={{ color: classicMeta.ink }}>
                {isEn ? 'Classic Distortion' : 'Distorção Clássica'}
              </div>
              <div className="text-[10px] font-bold font-mono-tech mt-0.5" style={{ color: classicMeta.ink }}>
                {isEn ? 'Always Orange • DS-1 / Crunch' : 'Sempre Laranja • DS-1 / Crunch'}
              </div>
            </div>
          </button>

          <button
            type="button"
            onClick={() => onSelect(GearType.DISTORTION_HIGH_GAIN)}
            style={{
              backgroundColor: ratMeta.faceplate,
              borderColor: ratMeta.accentBorder,
              color: ratMeta.ink,
            }}
            className="p-3 rounded-xl border-2 text-left flex items-center gap-3 cursor-pointer transition-all hover:brightness-105 hover:ring-2 hover:ring-white"
          >
            <div
              className="w-10 h-10 rounded-lg bg-[#0B0E14] border flex items-center justify-center shrink-0"
              style={{ borderColor: ratMeta.accentBorder }}
            >
              <ProCoRatIcon size={24} color={ratMeta.accentBorder} />
            </div>
            <div className="min-w-0">
              <div className="text-xs font-extrabold" style={{ color: ratMeta.ink }}>
                {isEn ? 'High Gain Distortion' : 'Distorção High Gain'}
              </div>
              <div className="text-[10px] font-bold font-mono-tech mt-0.5" style={{ color: ratMeta.ink }}>
                Pro Co Whiteface RAT
              </div>
            </div>
          </button>
        </div>

        {/* Secondary Fuzz (Always Red) & Overdrive (Always Green) */}
        <div className="grid grid-cols-2 gap-2">
          <button
            type="button"
            onClick={() => onSelect(GearType.FUZZ)}
            style={{
              backgroundColor: fuzzMeta.faceplate,
              borderColor: fuzzMeta.accentBorder,
              color: fuzzMeta.ink,
            }}
            className="px-3 py-2 rounded-lg border-[1.5px] text-left flex items-center gap-2 cursor-pointer transition-all hover:brightness-110 hover:ring-2 hover:ring-white"
          >
            <div className="w-7 h-7 rounded bg-[#0B0E14] flex items-center justify-center shrink-0">
              <StompBoxIcon size={17} color={fuzzMeta.accentBorder} />
            </div>
            <div className="min-w-0">
              <div className="text-[11px] font-extrabold truncate" style={{ color: fuzzMeta.ink }}>
                Fuzz
              </div>
              <div className="text-[9px] font-mono-tech font-bold truncate" style={{ color: fuzzMeta.ink }}>
                {isEn ? 'Always Red' : 'Sempre Vermelho'}
              </div>
            </div>
          </button>

          <button
            type="button"
            onClick={() => onSelect(GearType.OVERDRIVE)}
            style={{
              backgroundColor: odMeta.faceplate,
              borderColor: odMeta.accentBorder,
              color: odMeta.ink,
            }}
            className="px-3 py-2 rounded-lg border-[1.5px] text-left flex items-center gap-2 cursor-pointer transition-all hover:brightness-110 hover:ring-2 hover:ring-white"
          >
            <div className="w-7 h-7 rounded bg-[#0B0E14] flex items-center justify-center shrink-0">
              <StompBoxIcon size={17} color={odMeta.accentBorder} />
            </div>
            <div className="min-w-0">
              <div className="text-[11px] font-extrabold truncate" style={{ color: odMeta.ink }}>
                Overdrive
              </div>
              <div className="text-[9px] font-mono-tech font-bold truncate" style={{ color: odMeta.ink }}>
                {isEn ? 'Always Green (Any Gain)' : 'Sempre Verde (Qualquer Ganho)'}
              </div>
            </div>
          </button>
        </div>

        <button
          type="button"
          onClick={onCancel}
          className="w-full py-1.5 rounded-lg border border-slate-600 bg-[#12171D] text-slate-200 hover:bg-[#252D36] hover:text-white font-mono-tech text-[11px] font-bold cursor-pointer"
        >
          {isEn ? 'Cancel Import' : 'Cancelar Importação'}
        </button>
      </div>
    </div>
  );
};
