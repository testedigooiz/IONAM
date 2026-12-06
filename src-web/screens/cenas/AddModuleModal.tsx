import React, { useEffect, useMemo, useState } from 'react';
import { ChevronLeft, ChevronRight, Star, Upload, X } from 'lucide-react';
import {
  CENAS_CATEGORY_STYLES,
  CenasCategory,
  DspEffectKind,
  getCategorySurfacePattern,
  getGearSurfacePattern,
  NamAssetItem,
  NamCategory,
  resolveAssetHardwareColors,
} from '../../model/rigModels';
import { CordexStrings } from '../../i18n/cordexStrings';
import { DSP_MODULE_LIST } from '../../dsp/dspRegistry';
import { CategoryIcon } from './CategoryIcon';

interface AddModuleModalProps {
  strings: CordexStrings;
  slotIndex: number;
  selectedCategory: CenasCategory | null;
  acervoItems: NamAssetItem[];
  onSelectCategory: (cat: CenasCategory | null) => void;
  onClose: () => void;
  onAssignDsp: (kind: DspEffectKind, slotIndex: number) => void;
  onAssignNam: (item: NamAssetItem, slotIndex: number) => void;
  onTriggerUpload: () => void;
}

const ITEMS_PER_PAGE = 6;

export const AddModuleModal: React.FC<AddModuleModalProps> = ({
  strings,
  slotIndex,
  selectedCategory,
  acervoItems,
  onSelectCategory,
  onClose,
  onAssignDsp,
  onAssignNam,
  onTriggerUpload,
}) => {
  const [page, setPage] = useState(0);

  const matchingAcervo = useMemo(() => {
    if (!selectedCategory || selectedCategory === CenasCategory.DSP) return [];
    return acervoItems.filter((item) => {
      if (selectedCategory === CenasCategory.PEDAL) return item.category === NamCategory.PEDAIS;
      if (selectedCategory === CenasCategory.HEAD) return item.category === NamCategory.CABECOTES;
      if (selectedCategory === CenasCategory.CAB_IR)
        return item.category === NamCategory.GABINETES || item.category === NamCategory.IR;
      if (selectedCategory === CenasCategory.AMP)
        return item.category === NamCategory.AMPS_COMPLETOS;
      return true;
    });
  }, [selectedCategory, acervoItems]);

  const totalPages = Math.max(1, Math.ceil(matchingAcervo.length / ITEMS_PER_PAGE));

  useEffect(() => {
    setPage(0);
  }, [selectedCategory]);

  const visibleItems = matchingAcervo.slice(page * ITEMS_PER_PAGE, (page + 1) * ITEMS_PER_PAGE);

  return (
    <div
      className="fixed top-[38px] [@media(max-height:500px)]:top-[32px] inset-x-0 bottom-0 z-50 flex items-center justify-center bg-[#06080B]/65 backdrop-blur-[2px] p-3 [@media(max-height:500px)]:p-2"
      onClick={onClose}
    >
      <div
        onClick={(e) => e.stopPropagation()}
        className="w-full max-w-2xl max-h-[94vh] rounded-xl border shadow-2xl flex flex-col overflow-hidden bg-[#181C23] border-[#5A6B7E] text-slate-100"
      >
        <div className="flex items-center justify-between px-4 py-2.5 [@media(max-height:500px)]:py-1.5 border-b bg-[#12151A] border-slate-800 shrink-0">
          <div className="flex items-center gap-2">
            {selectedCategory && (
              <button
                type="button"
                onClick={() => onSelectCategory(null)}
                className="text-xs font-bold text-white hover:underline cursor-pointer"
              >
                {strings.backLabel}
              </button>
            )}
            <span className="font-mono-tech text-xs font-bold uppercase">
              {selectedCategory
                ? `SLOT #${slotIndex + 1} • ${
                    strings.isEn
                      ? CENAS_CATEGORY_STYLES[selectedCategory].displayNameEn
                      : CENAS_CATEGORY_STYLES[selectedCategory].displayNamePt
                  }`
                : `${strings.selectTypeStep} • SLOT #${slotIndex + 1}`}
            </span>
          </div>

          <div className="flex items-center gap-2">
            {selectedCategory && selectedCategory !== CenasCategory.DSP && totalPages > 1 && (
              <div className="flex items-center gap-1">
                <button
                  type="button"
                  disabled={page === 0}
                  onClick={() => setPage((p) => Math.max(0, p - 1))}
                  className="p-0.5 rounded border border-slate-600 bg-[#181C23] disabled:text-[#475569] disabled:border-[#334155] cursor-pointer disabled:cursor-default"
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
                  className="p-0.5 rounded border border-slate-600 bg-[#181C23] disabled:text-[#475569] disabled:border-[#334155] cursor-pointer disabled:cursor-default"
                >
                  <ChevronRight className="w-3.5 h-3.5" />
                </button>
              </div>
            )}
            <button type="button" onClick={onClose} className="cursor-pointer">
              <X className="w-4 h-4" />
            </button>
          </div>
        </div>

        <div className="p-3.5 [@media(max-height:500px)]:p-2.5 overflow-y-auto min-h-0">
          {!selectedCategory ? (
            <div className="grid grid-cols-3 gap-2">
              {Object.values(CenasCategory).map((cat) => {
                const style = CENAS_CATEGORY_STYLES[cat];
                return (
                  <button
                    key={cat}
                    type="button"
                    onClick={() => onSelectCategory(cat)}
                    style={{
                      backgroundColor: style.fillColor,
                      backgroundImage: getCategorySurfacePattern(cat),
                      borderColor: style.accentColor,
                      color: style.textColor,
                    }}
                    className="p-3 rounded-xl border-[1.5px] text-left flex items-center gap-2.5 cursor-pointer transition-all hover:brightness-110 hover:ring-2 hover:ring-white"
                  >
                    <div className="w-9 h-9 rounded-lg flex items-center justify-center shrink-0 bg-[#0B0E14] border border-[#05070A]">
                      <CategoryIcon category={cat} color={style.accentColor} size={22} />
                    </div>
                    <div className="min-w-0">
                      <div className="text-xs font-extrabold truncate" style={{ color: style.textColor }}>
                        {strings.isEn ? style.displayNameEn : style.displayNamePt}
                      </div>
                      <div className="font-mono-tech text-[9.5px] font-bold" style={{ color: style.textColor }}>
                        {style.label}
                      </div>
                      {style.descriptionEn && style.descriptionPt && (
                        <div className="mt-1 text-[9px] leading-tight font-medium" style={{ color: style.textColor }}>
                          {strings.isEn ? style.descriptionEn : style.descriptionPt}
                        </div>
                      )}
                    </div>
                  </button>
                );
              })}
            </div>
          ) : selectedCategory === CenasCategory.DIGITAL_CHAOS ? (
            <div
              className="min-h-28 rounded-xl border-[1.5px] p-4 flex flex-col items-center justify-center text-center gap-2"
              style={{
                backgroundColor: CENAS_CATEGORY_STYLES[selectedCategory].fillColor,
                borderColor: CENAS_CATEGORY_STYLES[selectedCategory].accentColor,
                color: CENAS_CATEGORY_STYLES[selectedCategory].textColor,
              }}
            >
              <span className="font-mono-tech text-[10px] font-bold text-violet-300">
                {strings.isEn ? 'COMING SOON' : 'EM BREVE'}
              </span>
              <p className="text-sm font-semibold">
                {strings.isEn
                  ? CENAS_CATEGORY_STYLES[selectedCategory].descriptionEn
                  : CENAS_CATEGORY_STYLES[selectedCategory].descriptionPt}
              </p>
            </div>
          ) : selectedCategory === CenasCategory.DSP ? (
            <div className="grid grid-cols-2 sm:grid-cols-3 gap-2">
              {DSP_MODULE_LIST.map((module) => (
                <button
                  key={module.kind}
                  type="button"
                  onClick={() => onAssignDsp(module.kind, slotIndex)}
                  style={{
                    backgroundColor: module.faceplateColor,
                    borderColor: module.accentColor,
                    color: module.textColor,
                  }}
                  className="p-2.5 rounded-xl border-[1.5px] text-left flex items-center justify-between cursor-pointer transition-all hover:brightness-110 hover:ring-2 hover:ring-white"
                >
                  <div className="min-w-0 pr-2">
                    <div className="text-xs font-extrabold truncate" style={{ color: module.textColor }}>
                      {strings.isEn ? module.titleEn : module.titlePt}
                    </div>
                    <div className="text-[10px] font-semibold truncate" style={{ color: module.textColor }}>
                      {strings.isEn ? module.descEn : module.descPt}
                    </div>
                  </div>
                  <div className="w-8 h-8 rounded-lg bg-[#0B0E14] border border-[#05070A] flex items-center justify-center shrink-0">
                    <CategoryIcon
                      category={CenasCategory.DSP}
                      dspKind={module.kind}
                      size={18}
                      color={module.accentColor}
                    />
                  </div>
                </button>
              ))}
            </div>
          ) : (
            <div className="flex flex-col gap-2">
              <button
                type="button"
                onClick={onTriggerUpload}
                className="w-full py-2 px-3 rounded-lg border border-dashed text-xs font-bold flex items-center justify-center gap-2 cursor-pointer transition-all border-[#64748B] text-white bg-[#232A36] hover:bg-[#2E3847] hover:border-white"
              >
                <Upload className="w-4 h-4" />
                {strings.isEn ? 'Import .NAM / .WAV / .ZIP to Slot' : 'Importar .NAM / .WAV / .ZIP neste Slot'}
              </button>

              <div className="grid grid-cols-2 gap-2">
                {visibleItems.map((item) => {
                  const hw = resolveAssetHardwareColors(item, selectedCategory);
                  return (
                    <button
                      key={item.id}
                      type="button"
                      onClick={() => onAssignNam(item, slotIndex)}
                      style={{
                        backgroundColor: hw.faceplate,
                        backgroundImage: getGearSurfacePattern(hw.gearType),
                        borderColor: hw.accentBorder,
                        color: hw.ink,
                      }}
                      className="px-3 py-2 rounded-lg border-[1.5px] text-left flex items-center justify-between gap-2 cursor-pointer transition-all hover:brightness-110 hover:ring-2 hover:ring-white"
                    >
                      <div className="min-w-0 flex-1">
                        <div className="text-xs font-extrabold truncate" style={{ color: hw.ink }}>
                          {item.name}
                        </div>
                        <div className="mt-0.5 inline-flex items-center gap-1 px-1.5 py-0.5 rounded bg-[#0B0E14] text-white text-[9px] font-mono-tech font-bold">
                          <span>{item.architecture}</span>
                          <span>•</span>
                          <span>{item.modelWeightBadge}</span>
                          <span>•</span>
                          <span>{hw.label}</span>
                        </div>
                      </div>
                      {item.isFavorite && (
                        <span className="p-1 rounded bg-[#0B0E14] border border-white text-white shrink-0">
                          <Star className="w-3 h-3 fill-current" />
                        </span>
                      )}
                    </button>
                  );
                })}
              </div>
            </div>
          )}
        </div>
      </div>
    </div>
  );
};
