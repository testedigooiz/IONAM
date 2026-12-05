import React, { useEffect, useMemo, useState } from 'react';
import { ChevronLeft, ChevronRight, Search, Star, X } from 'lucide-react';
import {
  getGearSurfacePattern,
  NamAssetGroup,
  NamAssetItem,
  resolveAssetHardwareColors,
} from '../model/rigModels';
import { extractFilterTags } from '../data/namGrouping';

interface VariantPickerDialogProps {
  group: NamAssetGroup;
  isEn: boolean;
  slotCount?: number;
  targetSlotIndex: number | null;
  onClose: () => void;
  onAssignVariant: (item: NamAssetItem, slotIndex: number) => void;
  onToggleFavorite: (itemId: string) => void;
}

const VARIANTS_PER_PAGE = 9; // 3 cols x 3 rows

export const VariantPickerDialog: React.FC<VariantPickerDialogProps> = ({
  group,
  isEn,
  slotCount,
  targetSlotIndex,
  onClose,
  onAssignVariant,
  onToggleFavorite,
}) => {
  const effectiveSlotCount = slotCount ?? (targetSlotIndex !== null ? Math.max(targetSlotIndex, 0) : 0);
  const [query, setQuery] = useState('');
  const [favOnly, setFavOnly] = useState(false);
  const [activeTag, setActiveTag] = useState<string | null>(null);
  const [selectedSlot, setSelectedSlot] = useState<number>(targetSlotIndex ?? effectiveSlotCount);
  const [page, setPage] = useState(0);

  const tags = useMemo(() => extractFilterTags(group.variants, 6), [group.variants]);

  const filtered = useMemo(() => {
    return group.variants.filter((v) => {
      if (favOnly && !v.isFavorite) return false;
      if (activeTag && !v.variantLabel.toLowerCase().includes(activeTag.toLowerCase())) return false;
      if (query.trim().length > 0) {
        const q = query.trim().toLowerCase();
        if (!v.variantLabel.toLowerCase().includes(q) && !v.name.toLowerCase().includes(q)) {
          return false;
        }
      }
      return true;
    });
  }, [group.variants, favOnly, activeTag, query]);

  const totalPages = Math.max(1, Math.ceil(filtered.length / VARIANTS_PER_PAGE));

  useEffect(() => {
    setPage(0);
  }, [favOnly, activeTag, query]);

  useEffect(() => {
    if (page >= totalPages) setPage(Math.max(0, totalPages - 1));
  }, [page, totalPages]);

  const visibleVariants = filtered.slice(page * VARIANTS_PER_PAGE, (page + 1) * VARIANTS_PER_PAGE);

  return (
    <div
      className="fixed top-[38px] [@media(max-height:500px)]:top-[32px] inset-x-0 bottom-0 z-50 flex items-center justify-center bg-[#06080B]/65 backdrop-blur-[2px] p-3 [@media(max-height:500px)]:p-2"
      onClick={onClose}
    >
      <div
        onClick={(e) => e.stopPropagation()}
        className="w-full max-w-3xl max-h-[94vh] flex flex-col rounded-xl border shadow-2xl overflow-hidden bg-[#1A2028] border-[#5A6B7E] text-slate-100"
      >
        {/* Header */}
        <div className="flex items-center justify-between px-4 py-2.5 border-b bg-[#12171D] border-slate-700">
          <div className="min-w-0">
            <div className="text-[9.5px] font-mono-tech uppercase tracking-widest text-[#94A3B8]">
              {group.variants.length} {isEn ? 'CAPTURES IN PACK' : 'CAPTURAS NO PACK'}
            </div>
            <h3 className="text-sm font-bold truncate">{group.title}</h3>
          </div>
          <div className="flex items-center gap-2 shrink-0">
            {totalPages > 1 && (
              <div className="flex items-center gap-1">
                <button
                  type="button"
                  disabled={page === 0}
                  onClick={() => setPage((p) => Math.max(0, p - 1))}
                  className="p-1 rounded border border-slate-600 bg-[#1A2028] disabled:text-[#475569] disabled:border-[#334155] cursor-pointer disabled:cursor-default"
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
                  className="p-1 rounded border border-slate-600 bg-[#1A2028] disabled:text-[#475569] disabled:border-[#334155] cursor-pointer disabled:cursor-default"
                >
                  <ChevronRight className="w-3.5 h-3.5" />
                </button>
              </div>
            )}
            <button
              type="button"
              onClick={onClose}
              className="p-1 rounded-lg cursor-pointer hover:bg-slate-800 text-slate-300"
            >
              <X className="w-4 h-4" />
            </button>
          </div>
        </div>

        {/* Target Slot + Search + Filters */}
        <div className="px-4 py-2 flex flex-col gap-1.5 border-b border-[#2D3748] bg-[#1E252F]">
          <div className="flex items-center gap-2">
            <span className="text-[9.5px] font-mono-tech font-bold uppercase text-[#94A3B8] shrink-0">
              {isEn ? 'TARGET:' : 'DESTINO:'}
            </span>
            <div className="flex items-center gap-1">
              {Array.from({ length: Math.min(effectiveSlotCount, 6) }, (_, idx) => {
                const active = selectedSlot === idx;
                return (
                  <button
                    key={idx}
                    type="button"
                    onClick={() => setSelectedSlot(idx)}
                    className={`px-2 py-0.5 rounded text-[10px] font-mono-tech font-bold shrink-0 cursor-pointer transition-all ${
                      active
                        ? 'bg-white text-[#0E1318]'
                        : 'bg-[#12171D] text-slate-300 border border-slate-700 hover:bg-[#283242] hover:border-white hover:text-white'
                    }`}
                  >
                    #{idx + 1}
                  </button>
                );
              })}
              <button
                type="button"
                onClick={() => setSelectedSlot(effectiveSlotCount)}
                className={`px-2 py-0.5 rounded text-[10px] font-mono-tech font-bold shrink-0 cursor-pointer border transition-all ${
                  selectedSlot === effectiveSlotCount
                    ? 'bg-white text-[#0E1318] border-white'
                    : 'bg-[#283242] text-white border-[#94A3B8] hover:bg-white hover:text-[#0E1318]'
                }`}
              >
                {isEn ? `+ New (#${effectiveSlotCount + 1})` : `+ Novo (#${effectiveSlotCount + 1})`}
              </button>
            </div>

            <div className="flex-1 flex items-center gap-1.5 px-2.5 py-1 rounded-lg border bg-[#12171D] border-slate-700 ml-2">
              <Search className="w-3.5 h-3.5 text-[#94A3B8] shrink-0" />
              <input
                type="text"
                value={query}
                onChange={(e) => setQuery(e.target.value)}
                placeholder={isEn ? 'Filter variants...' : 'Filtrar variações...'}
                className="w-full bg-transparent text-xs outline-none"
              />
            </div>
            <button
              type="button"
              onClick={() => setFavOnly(!favOnly)}
              className={`px-2.5 py-1 rounded-lg text-[10.5px] font-bold flex items-center gap-1 cursor-pointer border shrink-0 transition-all ${
                favOnly
                  ? 'bg-white text-[#0E1318] border-white'
                  : 'bg-[#12171D] border-slate-700 text-slate-300 hover:bg-[#283242] hover:border-white hover:text-white'
              }`}
            >
              <Star className="w-3 h-3" fill={favOnly ? 'currentColor' : 'none'} />
              {isEn ? 'Fav' : 'Fav'}
            </button>
          </div>

          {tags.length > 0 && (
            <div className="flex items-center gap-1.5">
              {tags.map((tag) => {
                const active = activeTag === tag;
                return (
                  <button
                    key={tag}
                    type="button"
                    onClick={() => setActiveTag(active ? null : tag)}
                    className={`px-2 py-0.5 rounded text-[9.5px] font-mono-tech font-bold shrink-0 cursor-pointer transition-all ${
                      active
                        ? 'bg-white text-[#0E1318]'
                        : 'bg-[#252D36] text-slate-300 border border-slate-700 hover:bg-[#283242] hover:border-white hover:text-white'
                    }`}
                  >
                    {tag}
                  </button>
                );
              })}
            </div>
          )}
        </div>

        {/* Fixed 3x3 Grid of Variants — Zero Scroll */}
        <div className="p-3 grid grid-cols-3 gap-2">
          {visibleVariants.map((variant) => {
            const hw = resolveAssetHardwareColors(variant);
            return (
              <div
                key={variant.id}
                style={{
                  backgroundColor: hw.faceplate,
                  backgroundImage: getGearSurfacePattern(hw.gearType),
                  borderColor: hw.accentBorder,
                  color: hw.ink,
                }}
                className="flex items-center justify-between gap-1.5 px-2.5 py-2 rounded-lg border-[1.5px] transition-all hover:brightness-110"
              >
                <div className="min-w-0 flex-1">
                  <div className="text-[11px] font-extrabold truncate" style={{ color: hw.ink }}>
                    {variant.variantLabel}
                  </div>
                  <div className="flex items-center gap-1 mt-0.5">
                    <span className="text-[8.5px] font-mono-tech font-bold px-1 rounded bg-[#0B0E14] text-white">
                      {variant.architecture}
                    </span>
                    <span className="text-[8.5px] font-mono-tech font-bold px-1 rounded bg-[#0B0E14] text-white">
                      {variant.modelWeightBadge}
                    </span>
                  </div>
                </div>

                <div className="flex items-center gap-1 shrink-0">
                  <button
                    type="button"
                    onClick={() => onToggleFavorite(variant.id)}
                    className={`p-1 rounded border cursor-pointer transition-colors bg-[#0B0E14] ${
                      variant.isFavorite
                        ? 'border-white text-white'
                        : 'border-[#334155] text-slate-300 hover:text-white hover:border-white'
                    }`}
                    title="Favoritar"
                  >
                    <Star className="w-3.5 h-3.5" fill={variant.isFavorite ? 'currentColor' : 'none'} />
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      onAssignVariant(variant, selectedSlot);
                      onClose();
                    }}
                    className="px-2 py-1 rounded text-[10px] font-bold cursor-pointer transition-colors bg-[#0B0E14] border border-white text-white hover:bg-white hover:text-[#0E1318]"
                  >
                    #{selectedSlot + 1}
                  </button>
                </div>
              </div>
            );
          })}
          {filtered.length === 0 && (
            <div className="col-span-3 py-8 text-center text-xs text-[#94A3B8]">
              {isEn ? 'No variants match your filter.' : 'Nenhuma variação encontrada.'}
            </div>
          )}
        </div>
      </div>
    </div>
  );
};
