import React from 'react';
import { CordexStrings } from '../../i18n/cordexStrings';

interface RenameSceneModalProps {
  strings: CordexStrings;
  value: string;
  onChange: (value: string) => void;
  onCancel: () => void;
  onConfirm: () => void;
}

export const RenameSceneModal: React.FC<RenameSceneModalProps> = ({
  strings,
  value,
  onChange,
  onCancel,
  onConfirm,
}) => (
  <div className="fixed inset-0 z-50 flex items-center justify-center bg-[#07090D] p-4">
    <div className="w-full max-w-sm rounded-xl border p-4 shadow-2xl flex flex-col gap-3 bg-[#1A2028] border-[#5A6B7E] text-slate-100">
      <div className="font-mono-tech text-xs font-bold uppercase">
        {strings.isEn ? 'RENAME SCENE' : 'RENOMEAR CENA'}
      </div>
      <input
        type="text"
        value={value}
        onChange={(e) => onChange(e.target.value)}
        className="px-3 py-2 rounded-lg border text-xs outline-none bg-[#12171D] border-slate-600 text-slate-100"
        autoFocus
      />
      <div className="flex justify-end gap-2">
        <button
          type="button"
          onClick={onCancel}
          className="px-3 py-1.5 rounded text-xs font-bold bg-[#252D36] text-slate-200 hover:bg-[#323E50] hover:text-white cursor-pointer transition-all"
        >
          {strings.isEn ? 'Cancel' : 'Cancelar'}
        </button>
        <button
          type="button"
          onClick={onConfirm}
          className="px-3 py-1.5 rounded text-xs font-bold cursor-pointer bg-white text-[#0B0D10] hover:bg-slate-200 transition-colors"
        >
          OK
        </button>
      </div>
    </div>
  </div>
);
