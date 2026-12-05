import React, { useMemo, useRef, useState } from 'react';
import { ChevronDown, FolderUp, LayoutGrid, List, Search, Star, Trash2, Upload, X } from 'lucide-react';
import {
  ACERVO_VISIBLE_CATEGORIES,
  ASSIGNABLE_CATEGORIES,
  CenasCategory,
  GEAR_TYPE_META,
  GearType,
  getGearSurfacePattern,
  NAM_CATEGORY_META,
  NamAssetGroup,
  NamAssetItem,
  NamCategory,
  PICKER_GEAR_TYPES,
  resolveAssetHardwareColors,
  resolveCenasCategoryFromAsset,
} from '../model/rigModels';
import { buildGroups } from '../data/namGrouping';
import { CordexStrings } from '../i18n/cordexStrings';
import { VariantPickerDialog } from '../components/VariantPickerDialog';
import { CategoryIcon } from './cenas/CategoryIcon';

interface AcervoScreenProps {
  strings: CordexStrings;
  items: NamAssetItem[];
  slotCount: number;
  selectedCategory: NamCategory;
  searchQuery: string;
  onChangeCategory: (cat: NamCategory) => void;
  onChangeSearch: (q: string) => void;
  onImportFiles: (files: FileList | File[], targetCat: NamCategory, gearType: GearType) => Promise<void>;
  onAssignToSlot: (item: NamAssetItem, slotIndex: number) => void;
  onToggleFavorite: (itemId: string) => void;
  onDeleteGroup: (itemIds: string[]) => void;
}

type LibraryViewMode = 'list' | 'grid3';

export const AcervoScreen: React.FC<AcervoScreenProps> = ({
  strings,
  items,
  slotCount,
  selectedCategory,
  searchQuery,
  onChangeCategory,
  onChangeSearch,
  onImportFiles,
  onAssignToSlot,
  onToggleFavorite,
  onDeleteGroup,
}) => {
  const fileInputRef = useRef<HTMLInputElement | null>(null);
  const dirInputRef = useRef<HTMLInputElement | null>(null);

  const [importModalMode, setImportModalMode] = useState<'file' | 'dir' | null>(null);
  const [importCat, setImportCat] = useState<NamCategory>(NamCategory.CABECOTES);
  const [importGearType, setImportGearType] = useState<GearType>(GearType.UNKNOWN);
  const [activeGroupModal, setActiveGroupModal] = useState<NamAssetGroup | null>(null);
  const [viewMode, setViewMode] = useState<LibraryViewMode>('list');

  const allGroups = useMemo(() => buildGroups(items), [items]);

  const categoryGroupCounts = useMemo(() => {
    const counts: Record<string, number> = { [NamCategory.TODOS]: allGroups.length };
    for (const g of allGroups) {
      counts[g.category] = (counts[g.category] ?? 0) + 1;
    }
    return counts;
  }, [allGroups]);

  const filteredItems = useMemo(() => {
    return items.filter((item) => {
      if (selectedCategory !== NamCategory.TODOS && item.category !== selectedCategory) return false;
      if (searchQuery.trim().length > 0) {
        const q = searchQuery.trim().toLowerCase();
        const hay = `${item.name} ${item.groupTitle ?? ''} ${item.variantLabel} ${item.architecture}`.toLowerCase();
        if (!hay.includes(q)) return false;
      }
      return true;
    });
  }, [items, selectedCategory, searchQuery]);

  const groups = useMemo(() => buildGroups(filteredItems), [filteredItems]);

  const handleTriggerImport = (mode: 'file' | 'dir') => {
    setImportModalMode(mode);
  };

  const confirmAndOpenPicker = () => {
    const mode = importModalMode;
    setImportModalMode(null);
    if (mode === 'file') fileInputRef.current?.click();
    else if (mode === 'dir') dirInputRef.current?.click();
  };

  return (
    <div className="h-full flex flex-col overflow-hidden p-2.5 gap-2">
      {/* Hidden inputs for .nam / .zip / .wav & directory */}
      <input
        ref={fileInputRef}
        type="file"
        multiple
        accept=".nam,.json,.zip,.wav"
        className="hidden"
        onChange={async (e) => {
          if (e.target.files && e.target.files.length > 0) {
            await onImportFiles(e.target.files, importCat, importGearType);
          }
          e.target.value = '';
        }}
      />
      <input
        ref={dirInputRef}
        type="file"
        multiple
        webkitdirectory=""
        className="hidden"
        onChange={async (e) => {
          if (e.target.files && e.target.files.length > 0) {
            await onImportFiles(e.target.files, importCat, importGearType);
          }
          e.target.value = '';
        }}
      />

      {/* Top Search, View Mode & Import Bar */}
      <div className="flex flex-col gap-1.5 shrink-0">
        <div className="flex items-center gap-2">
          <div className="flex-1 flex items-center gap-2 px-3 py-1.5 rounded-lg border bg-[#12171D] border-slate-600 text-slate-100">
            <Search className="w-3.5 h-3.5 text-[#94A3B8] shrink-0" />
            <input
              type="text"
              value={searchQuery}
              onChange={(e) => onChangeSearch(e.target.value)}
              placeholder={strings.isEn ? 'Search captures, packs, IRs...' : 'Buscar capturas, packs, IRs...'}
              className="w-full bg-transparent text-xs outline-none"
            />
            {searchQuery && (
              <button type="button" onClick={() => onChangeSearch('')} className="text-[#94A3B8] hover:text-white cursor-pointer">
                <X className="w-3.5 h-3.5" />
              </button>
            )}
          </div>

          {/* List vs 3-Column Directory Toggle */}
          <div
            role="group"
            aria-label={strings.isEn ? 'Library layout' : 'Visualização da biblioteca'}
            className="flex items-center rounded-lg border border-slate-600 bg-[#12171D] p-0.5 shrink-0"
          >
            <button
              type="button"
              onClick={() => setViewMode('list')}
              className={`px-2 py-1 rounded-md text-[10.5px] font-bold flex items-center gap-1 cursor-pointer transition-colors ${
                viewMode === 'list'
                  ? 'bg-white text-[#0E1318]'
                  : 'text-slate-300 hover:text-white hover:bg-[#1E2530]'
              }`}
              title={strings.isEn ? 'List view' : 'Lista'}
            >
              <List className="w-3.5 h-3.5" />
              <span className="hidden sm:inline">{strings.isEn ? 'List' : 'Lista'}</span>
            </button>
            <button
              type="button"
              onClick={() => setViewMode('grid3')}
              className={`px-2 py-1 rounded-md text-[10.5px] font-bold flex items-center gap-1 cursor-pointer transition-colors ${
                viewMode === 'grid3'
                  ? 'bg-white text-[#0E1318]'
                  : 'text-slate-300 hover:text-white hover:bg-[#1E2530]'
              }`}
              title={strings.isEn ? '3 columns' : '3 colunas'}
            >
              <LayoutGrid className="w-3.5 h-3.5" />
              <span className="hidden sm:inline">{strings.isEn ? '3 Col' : '3 Col'}</span>
            </button>
          </div>

          <button
            type="button"
            onClick={() => handleTriggerImport('dir')}
            className="px-2.5 py-1.5 rounded-lg text-[11px] font-bold flex items-center gap-1.5 cursor-pointer border transition-all bg-[#252D36] border-slate-600 text-slate-200 hover:bg-[#283242] hover:border-white hover:text-white shrink-0"
          >
            <FolderUp className="w-3.5 h-3.5 text-slate-200" />
            {strings.folderLabel}
          </button>

          <button
            type="button"
            onClick={() => handleTriggerImport('file')}
            className="px-2.5 py-1.5 rounded-lg text-[11px] font-bold flex items-center gap-1.5 cursor-pointer transition-all bg-white text-[#0E1318] hover:bg-slate-200 shrink-0"
          >
            <Upload className="w-3.5 h-3.5" />
            {strings.importLabel}
          </button>
        </div>

        {/* 6 Category Tabs with Item Counts */}
        <div className="grid grid-cols-6 gap-1.5">
          {ACERVO_VISIBLE_CATEGORIES.map((cat) => {
            const active = selectedCategory === cat;
            const meta = NAM_CATEGORY_META[cat];
            const count = categoryGroupCounts[cat] ?? 0;
            return (
              <button
                key={cat}
                type="button"
                onClick={() => onChangeCategory(cat)}
                className={`py-1 px-2 rounded-lg text-[10.5px] font-bold truncate cursor-pointer border transition-all flex items-center justify-center gap-1.5 ${
                  active
                    ? 'bg-white border-white text-[#0E1318]'
                    : 'bg-[#1A2028] border-slate-700 text-slate-300 hover:bg-[#283242] hover:border-white hover:text-white'
                }`}
              >
                <span className="truncate">{strings.isEn ? meta.labelEn : meta.label}</span>
                <span
                  className={`px-1 rounded text-[9px] font-mono-tech font-bold tnum shrink-0 ${
                    active ? 'bg-[#0B0E14] text-white' : 'bg-[#0B0E14] text-slate-300'
                  }`}
                >
                  {count}
                </span>
              </button>
            );
          })}
        </div>
      </div>

      {/* Directory Content: All items in selected guide (1-col List or compact 3-Col Strips) */}
      {groups.length === 0 ? (
        <div className="flex-1 flex items-center justify-center text-xs text-[#94A3B8]">
          {strings.isEn
            ? 'No NAM / IR captures found. Use Import to load .nam, .wav or .zip packs.'
            : 'Nenhuma captura encontrada. Use Importar para carregar arquivos .nam, .wav ou .zip.'}
        </div>
      ) : viewMode === 'list' ? (
        <div className="flex-1 min-h-0 overflow-y-auto pr-0.5 flex flex-col gap-1.5 content-start">
          {groups.map((group) => {
            const primary = group.variants.find((v) => v.isFavorite) ?? group.variants[0];
            const favCount = group.variants.filter((v) => v.isFavorite).length;
            const hw = resolveAssetHardwareColors(primary);
            const cenasCat = resolveCenasCategoryFromAsset(primary);
            const catMeta = NAM_CATEGORY_META[group.category];
            const maxVisibleSlots = Math.min(slotCount, 4);
            const isLightSurface = hw.ink !== '#FFFFFF' && hw.ink !== '#FAF5EF';
            const subtitleColor = isLightSurface ? '#1E1A12' : '#F1F5F9';

            return (
              <div
                key={group.groupId}
                style={{
                  backgroundColor: hw.faceplate,
                  backgroundImage: getGearSurfacePattern(hw.gearType),
                  borderColor: hw.accentBorder,
                  color: hw.ink,
                }}
                className="rounded-lg border-[1.5px] px-2.5 py-1.5 flex items-center justify-between gap-2 shrink-0"
              >
                {/* Left: Hardware Icon + Badges + Name */}
                <div className="flex items-center gap-2 min-w-0 flex-1">
                  <div
                    className="w-7 h-7 rounded-md bg-[#0B0E14] border flex items-center justify-center shrink-0"
                    style={{ borderColor: hw.accentBorder }}
                  >
                    <CategoryIcon
                      category={cenasCat}
                      color={hw.accentBorder}
                      size={17}
                      speakerLayout={cenasCat === CenasCategory.CAB_IR ? primary.cabSpeakerLayout : undefined}
                      gearType={hw.gearType}
                    />
                  </div>

                  <div className="hidden md:flex items-center gap-1 shrink-0">
                    <span
                      className="px-1.5 py-0.5 rounded border text-[8.5px] font-mono-tech font-bold bg-[#0B0E14]"
                      style={{
                        color: hw.accentBorder,
                        borderColor: hw.accentBorder,
                      }}
                    >
                      {catMeta.shortBadge}
                    </span>
                    <span className="px-1.5 py-0.5 rounded text-[8.5px] font-mono-tech font-bold bg-[#0B0E14] border border-[#2C3545] text-white">
                      {primary.architecture} · {primary.modelWeightBadge}
                    </span>
                  </div>

                  <div className="min-w-0 flex-1 flex flex-col">
                    <div className="flex items-center gap-2 min-w-0">
                      <span className="text-xs font-extrabold truncate" style={{ color: hw.ink }}>
                        {group.title}
                      </span>
                      <span
                        className="md:hidden px-1 rounded text-[8px] font-mono-tech font-bold bg-[#0B0E14] shrink-0"
                        style={{ color: hw.accentBorder }}
                      >
                        {catMeta.shortBadge}
                      </span>
                    </div>
                    {group.variants.length > 1 && (
                      <span className="text-[10px] font-semibold truncate" style={{ color: subtitleColor }}>
                        {strings.isEn ? 'Default:' : 'Padrão:'} {primary.variantLabel} ({group.variants.length})
                      </span>
                    )}
                  </div>
                </div>

                {/* Right: Variants/Fav + Direct Slot Routing + Delete */}
                <div className="flex items-center gap-1.5 shrink-0">
                  {group.variants.length > 1 ? (
                    <button
                      type="button"
                      onClick={() => setActiveGroupModal(group)}
                      className="px-1.5 py-1 rounded text-[9.5px] font-mono-tech font-bold flex items-center gap-0.5 cursor-pointer border transition-all bg-[#0B0E14] border-[#3E4B5F] text-white hover:bg-[#1E2533] hover:border-white"
                    >
                      <span>{group.variants.length}V</span>
                      {favCount > 0 && <span>★</span>}
                      <ChevronDown className="w-2.5 h-2.5" />
                    </button>
                  ) : (
                    <button
                      type="button"
                      onClick={() => onToggleFavorite(primary.id)}
                      className={`p-1.5 rounded border cursor-pointer transition-colors bg-[#0B0E14] ${
                        primary.isFavorite
                          ? 'border-white text-white'
                          : 'border-[#334155] text-slate-300 hover:text-white hover:border-white'
                      }`}
                    >
                      <Star className="w-3.5 h-3.5" fill={primary.isFavorite ? 'currentColor' : 'none'} />
                    </button>
                  )}

                  <div className="px-1.5 py-1 rounded-md bg-[#0B0E14] border border-[#1E2633] flex items-center gap-1">
                    <span className="hidden sm:inline text-[8.5px] font-mono-tech font-bold text-[#94A3B8] mr-0.5">
                      {strings.isEn ? 'TO:' : 'SLOT:'}
                    </span>
                    {Array.from({ length: maxVisibleSlots }, (_, idx) => (
                      <button
                        key={idx}
                        type="button"
                        onClick={() => onAssignToSlot(primary, idx)}
                        className="px-1.5 py-0.5 rounded text-[9.5px] font-mono-tech font-bold shrink-0 cursor-pointer transition-colors bg-[#1A212D] border border-[#334155] text-white hover:bg-white hover:text-[#0E1318] hover:border-white"
                      >
                        #{idx + 1}
                      </button>
                    ))}
                    <button
                      type="button"
                      onClick={() => onAssignToSlot(primary, slotCount)}
                      className="px-2 py-0.5 rounded text-[9.5px] font-mono-tech font-bold shrink-0 cursor-pointer transition-colors border bg-white border-white text-[#0B0E14] hover:bg-slate-200"
                    >
                      {strings.isEn ? '+ Add' : '+ Novo'}
                    </button>
                  </div>

                  <button
                    type="button"
                    onClick={() => onDeleteGroup(group.variants.map((v) => v.id))}
                    className="p-1.5 rounded border border-[#334155] bg-[#0B0E14] text-slate-300 hover:bg-[#B91C1C] hover:border-[#FCA5A5] hover:text-white cursor-pointer transition-colors"
                    title={strings.isEn ? 'Remove pack' : 'Remover do acervo'}
                  >
                    <Trash2 className="w-3.5 h-3.5" />
                  </button>
                </div>
              </div>
            );
          })}
        </div>
      ) : (
        <div className="flex-1 min-h-0 overflow-y-auto pr-0.5 grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-2 content-start">
          {groups.map((group) => {
            const primary = group.variants.find((v) => v.isFavorite) ?? group.variants[0];
            const favCount = group.variants.filter((v) => v.isFavorite).length;
            const hw = resolveAssetHardwareColors(primary);
            const cenasCat = resolveCenasCategoryFromAsset(primary);
            const catMeta = NAM_CATEGORY_META[group.category];
            const maxVisibleSlots = Math.min(slotCount, 4);
            const isLightSurface = hw.ink !== '#FFFFFF' && hw.ink !== '#FAF5EF';
            const subtitleColor = isLightSurface ? '#1E1A12' : '#F1F5F9';

            return (
              <div
                key={group.groupId}
                style={{
                  backgroundColor: hw.faceplate,
                  backgroundImage: getGearSurfacePattern(hw.gearType),
                  borderColor: hw.accentBorder,
                  color: hw.ink,
                }}
                className="rounded-xl border-[1.5px] flex flex-col overflow-hidden"
              >
                <div className="px-2.5 py-2 flex items-start justify-between gap-1.5">
                  <div className="flex items-start gap-2 min-w-0 flex-1">
                    <div
                      className="w-6 h-6 rounded-md bg-[#0B0E14] border flex items-center justify-center shrink-0 mt-0.5"
                      style={{ borderColor: hw.accentBorder }}
                    >
                      <CategoryIcon
                        category={cenasCat}
                        color={hw.accentBorder}
                        size={15}
                        speakerLayout={cenasCat === CenasCategory.CAB_IR ? primary.cabSpeakerLayout : undefined}
                        gearType={hw.gearType}
                      />
                    </div>
                    <div className="min-w-0 flex-1">
                      <div className="flex items-center gap-1 flex-wrap">
                        <span
                          className="px-1.5 py-0.2 rounded border text-[8px] font-mono-tech font-bold bg-[#0B0E14]"
                          style={{
                            color: hw.accentBorder,
                            borderColor: hw.accentBorder,
                          }}
                        >
                          {catMeta.shortBadge}
                        </span>
                        <span className="px-1.5 py-0.2 rounded text-[8px] font-mono-tech font-bold bg-[#0B0E14] border border-[#2C3545] text-white">
                          {primary.architecture} · {primary.modelWeightBadge}
                        </span>
                      </div>
                      <h4 className="text-xs font-extrabold truncate mt-1" style={{ color: hw.ink }}>
                        {group.title}
                      </h4>
                      {group.variants.length > 1 && (
                        <div className="text-[10px] font-semibold truncate" style={{ color: subtitleColor }}>
                          {strings.isEn ? 'Default:' : 'Padrão:'} {primary.variantLabel}
                        </div>
                      )}
                    </div>
                  </div>

                  <div className="flex items-center gap-1 shrink-0">
                    {group.variants.length > 1 ? (
                      <button
                        type="button"
                        onClick={() => setActiveGroupModal(group)}
                        className="px-1.5 py-0.5 rounded text-[9px] font-mono-tech font-bold flex items-center gap-0.5 cursor-pointer border transition-all bg-[#0B0E14] border-[#3E4B5F] text-white hover:bg-[#1E2533] hover:border-white"
                      >
                        <span>{group.variants.length}V</span>
                        {favCount > 0 && <span>★</span>}
                        <ChevronDown className="w-2.5 h-2.5" />
                      </button>
                    ) : (
                      <button
                        type="button"
                        onClick={() => onToggleFavorite(primary.id)}
                        className={`p-1 rounded border cursor-pointer transition-colors bg-[#0B0E14] ${
                          primary.isFavorite
                            ? 'border-white text-white'
                            : 'border-[#334155] text-slate-300 hover:text-white hover:border-white'
                        }`}
                      >
                        <Star className="w-3.5 h-3.5" fill={primary.isFavorite ? 'currentColor' : 'none'} />
                      </button>
                    )}

                    <button
                      type="button"
                      onClick={() => onDeleteGroup(group.variants.map((v) => v.id))}
                      className="p-1 rounded border border-[#334155] bg-[#0B0E14] text-slate-300 hover:bg-[#B91C1C] hover:border-[#FCA5A5] hover:text-white cursor-pointer transition-colors"
                      title={strings.isEn ? 'Remove pack' : 'Remover do acervo'}
                    >
                      <Trash2 className="w-3.5 h-3.5" />
                    </button>
                  </div>
                </div>

                <div className="mt-auto px-2.5 py-1.5 bg-[#0B0E14] border-t border-[#05070A] flex items-center gap-1 shrink-0">
                  <span className="text-[8.5px] font-mono-tech font-bold text-[#94A3B8] shrink-0">
                    {strings.isEn ? 'TO:' : 'SLOT:'}
                  </span>
                  {Array.from({ length: maxVisibleSlots }, (_, idx) => (
                    <button
                      key={idx}
                      type="button"
                      onClick={() => onAssignToSlot(primary, idx)}
                      className="px-1.5 py-0.5 rounded text-[9.5px] font-mono-tech font-bold shrink-0 cursor-pointer transition-colors bg-[#1A212D] border border-[#334155] text-white hover:bg-white hover:text-[#0E1318] hover:border-white"
                    >
                      #{idx + 1}
                    </button>
                  ))}
                  <button
                    type="button"
                    onClick={() => onAssignToSlot(primary, slotCount)}
                    className="ml-auto px-2 py-0.5 rounded text-[9.5px] font-mono-tech font-bold shrink-0 cursor-pointer transition-colors border bg-white border-white text-[#0B0E14] hover:bg-slate-200"
                  >
                    {strings.isEn ? '+ Add' : '+ Novo'}
                  </button>
                </div>
              </div>
            );
          })}
        </div>
      )}

      {/* Typology Dialog before File / Directory Import — 2-column Zero-Scroll */}
      {importModalMode && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-[#07090D] p-3">
          <div className="w-full max-w-2xl rounded-xl border p-3.5 shadow-2xl flex flex-col gap-3 bg-[#1A2028] border-[#5A6B7E] text-slate-100">
            <div className="flex items-center justify-between">
              <h3 className="font-mono-tech text-xs font-bold uppercase tracking-wider">
                {strings.isEn ? 'IMPORT TYPOLOGY (.NAM / .WAV / .ZIP)' : 'TIPOLOGIA DA IMPORTAÇÃO (.NAM / .WAV / .ZIP)'}
              </h3>
              <button type="button" onClick={() => setImportModalMode(null)} className="cursor-pointer">
                <X className="w-4 h-4" />
              </button>
            </div>

            <div className="flex flex-col gap-1">
              <span className="text-[10px] font-mono-tech font-bold uppercase text-[#94A3B8]">
                {strings.isEn ? 'ACERVO CATEGORY' : 'CATEGORIA DO ACERVO'}
              </span>
              <div className="grid grid-cols-5 gap-1.5">
                {ASSIGNABLE_CATEGORIES.map((cat) => (
                  <button
                    key={cat}
                    type="button"
                    onClick={() => setImportCat(cat)}
                    className={`py-1.5 px-2 rounded text-[10.5px] font-bold cursor-pointer border transition-all truncate ${
                      importCat === cat
                        ? 'bg-white border-white text-[#0E1318]'
                        : 'bg-[#252D36] border-slate-700 text-slate-300 hover:bg-[#2E394B] hover:border-white hover:text-white'
                    }`}
                  >
                    {strings.isEn ? NAM_CATEGORY_META[cat].labelEn : NAM_CATEGORY_META[cat].label}
                  </button>
                ))}
              </div>
            </div>

            <div className="flex flex-col gap-1">
              <span className="text-[10px] font-mono-tech font-bold uppercase text-[#94A3B8]">
                {strings.isEn ? 'HARDWARE CHASSIS SKIN' : 'TIPO DE CHASSIS / SKIN'}
              </span>
              <div className="grid grid-cols-4 gap-1.5">
                {PICKER_GEAR_TYPES.map((gt) => {
                  const meta = GEAR_TYPE_META[gt];
                  const selected = importGearType === gt;
                  return (
                    <button
                      key={gt}
                      type="button"
                      onClick={() => setImportGearType(gt)}
                      style={{
                        backgroundColor: meta.faceplate,
                        backgroundImage: getGearSurfacePattern(gt),
                        borderColor: selected ? '#FFFFFF' : meta.accentBorder,
                        color: meta.ink,
                      }}
                      className={`px-2 py-1.5 rounded text-[10px] font-extrabold text-left truncate cursor-pointer border transition-all ${
                        selected ? 'ring-2 ring-white brightness-110' : 'hover:brightness-110'
                      }`}
                    >
                      {meta.label}
                    </button>
                  );
                })}
              </div>
            </div>

            <button
              type="button"
              onClick={confirmAndOpenPicker}
              className="w-full py-2 rounded-lg font-bold text-xs cursor-pointer transition-colors bg-white text-[#0E1318] hover:bg-slate-200"
            >
              {importModalMode === 'dir'
                ? strings.isEn
                  ? 'Select Directory...'
                  : 'Selecionar Diretório...'
                : strings.isEn
                  ? 'Select .nam / .wav / .zip Files...'
                  : 'Selecionar Arquivos .nam / .wav / .zip...'}
            </button>
          </div>
        </div>
      )}

      {/* Variant Picker Dialog */}
      {activeGroupModal && (
        <VariantPickerDialog
          group={activeGroupModal}
          isEn={strings.isEn}
          slotCount={slotCount}
          targetSlotIndex={slotCount}
          onClose={() => setActiveGroupModal(null)}
          onAssignVariant={onAssignToSlot}
          onToggleFavorite={onToggleFavorite}
        />
      )}
    </div>
  );
};
