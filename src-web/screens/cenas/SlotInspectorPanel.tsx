import React from 'react';
import {
  ChevronLeft,
  ChevronRight,
  List,
  RefreshCw,
  Shield,
  Star,
  Trash2,
  X,
} from 'lucide-react';
import {
  CENAS_CATEGORY_STYLES,
  CenasCategory,
  CompressorParams,
  CompressorProfile,
  DspEffectsState,
  getCategoryControls,
  MasterIoState,
  NamAssetItem,
  resolveCenasCategory,
  resolveSlotDspParams,
  resolveSlotHardwareColors,
  SILENCE_DBFS,
  SlotBypassState,
  SlotModuleType,
  SlotState,
  TelemetrySnapshot,
} from '../../model/rigModels';
import { CordexStrings } from '../../i18n/cordexStrings';
import { AmpKnob } from '../../components/RotaryKnob';
import { DspInspectorPanel } from '../../dsp/DspInspectorPanel';
import { CategoryIcon } from './CategoryIcon';
import { useCompactViewportHeight } from '../../hooks/useCompactViewportHeight';
import {
  CenasInspectTarget,
  SCENE_TEMPLATES,
  SceneTemplateId,
} from './cenasChainLogic';

interface SlotInspectorPanelProps {
  strings: CordexStrings;
  inspectTarget: CenasInspectTarget | null;
  showPresetsDrawer: boolean;
  selectedSlot: SlotState | undefined;
  selectedOrderIndex: number;
  masterIo: MasterIoState;
  acervoItems: NamAssetItem[];
  siblingVariants: NamAssetItem[];
  matchedAcervoItem: NamAssetItem | undefined;
  dspEffects: DspEffectsState;
  telemetry: TelemetrySnapshot;
  engineRunning: boolean;
  onClose: () => void;
  onApplyTemplate: (templateId: SceneTemplateId) => void;
  onUpdateMasterIo: (patch: Partial<MasterIoState>) => void;
  onCycleSibling: (delta: -1 | 1) => void;
  onSelectSiblingIndex: (index: number) => void;
  onOpenVariantModal: () => void;
  onToggleFavoriteItem: (itemId: string) => void;
  onOpenAddModal: (slotIndex: number) => void;
  onToggleSlotBypass: (slotIndex: number) => void;
  onClearSlot: (slotIndex: number) => void;
  onUpdateSlot: (slotIndex: number, patch: Partial<SlotState>) => void;
  onUpdateDsp: (slotIndex: number, patch: Partial<DspEffectsState>) => void;
  onUpdateCompressor: (slotIndex: number, params: CompressorParams, profile: CompressorProfile) => void;
}

function dbToMeterWidth(dbfs: number): number {
  if (!Number.isFinite(dbfs) || dbfs <= SILENCE_DBFS) return 0;
  return Math.max(0, Math.min(100, ((dbfs + 60) / 60) * 100));
}

export const SlotInspectorPanel: React.FC<SlotInspectorPanelProps> = ({
  strings,
  inspectTarget,
  showPresetsDrawer,
  selectedSlot,
  selectedOrderIndex,
  masterIo,
  acervoItems,
  siblingVariants,
  matchedAcervoItem,
  dspEffects,
  telemetry,
  engineRunning,
  onClose,
  onApplyTemplate,
  onUpdateMasterIo,
  onCycleSibling,
  onSelectSiblingIndex,
  onOpenVariantModal,
  onToggleFavoriteItem,
  onOpenAddModal,
  onToggleSlotBypass,
  onClearSlot,
  onUpdateSlot,
  onUpdateDsp,
  onUpdateCompressor,
}) => {
  const isCompactHeight = useCompactViewportHeight();

  // Hidden by default so the open black canvas stays 100% clean until user taps a node or Presets
  if (!showPresetsDrawer && !inspectTarget) {
    return null;
  }

  const inputKnobSize = isCompactHeight ? 64 : 74;
  const outputKnobSize = isCompactHeight ? 74 : 88;
  const pedalKnobSize = isCompactHeight ? 66 : 78;
  const cabKnobSize = isCompactHeight ? 68 : 82;
  const ampKnobSize = isCompactHeight ? 58 : 70;

  const closeButton = (
    <button
      type="button"
      onClick={onClose}
      aria-label={strings.isEn ? 'Close controls' : 'Fechar controles'}
      className="h-8 w-8 rounded-lg border border-[#2C3545] bg-[#181E27] text-slate-300 hover:text-white hover:bg-[#283242] hover:border-white flex items-center justify-center cursor-pointer transition-all shrink-0"
    >
      <X className="w-4 h-4" />
    </button>
  );

  // 1. Recommended Presets Drawer (triggered beside C)
  if (showPresetsDrawer) {
    const presetTheme: Record<SceneTemplateId, { bg: string; ink: string; subInk: string; border: string }> = {
      clean: { bg: '#B8C0C8', ink: '#0D1117', subInk: '#1E242E', border: '#DCE3EA' },
      crunch: { bg: '#C29838', ink: '#12100B', subInk: '#261E0D', border: '#F2CA63' },
      highgain: { bg: '#9E1B24', ink: '#FFFFFF', subInk: '#FFE4E6', border: '#FB7185' },
      ambient: { bg: '#5B3B8C', ink: '#FFFFFF', subInk: '#EDE9FE', border: '#A78BFA' },
    };
    return (
      <div
        className="fixed top-[38px] [@media(max-height:500px)]:top-[32px] inset-x-0 bottom-0 z-40 bg-[#06080B]/55 backdrop-blur-[2px] flex items-end justify-center p-4"
        onClick={onClose}
      >
        <section
          aria-label={strings.isEn ? 'Recommended presets' : 'Presets recomendados'}
          onClick={(e) => e.stopPropagation()}
          className="w-full max-w-4xl rounded-2xl border bg-[#121720] border-[#293242] p-5 shadow-2xl flex flex-col gap-4"
        >
          <div className="flex items-center justify-between gap-3">
            <div>
              <h2 className="text-sm font-bold text-slate-100">
                {strings.isEn ? 'Recommended Presets' : 'Presets Recomendados'}
              </h2>
              <p className="text-xs text-slate-400">
                {strings.isEn
                  ? 'Load a ready-to-play signal chain into the active scene.'
                  : 'Carregue uma cadeia pronta na cena ativa em 1 toque.'}
              </p>
            </div>
            {closeButton}
          </div>

          <div className="grid grid-cols-2 md:grid-cols-4 gap-3">
            {SCENE_TEMPLATES.map((tpl) => {
              const theme = presetTheme[tpl.id];
              return (
                <button
                  key={tpl.id}
                  type="button"
                  onClick={() => onApplyTemplate(tpl.id)}
                  style={{
                    backgroundColor: theme.bg,
                    borderColor: theme.border,
                    color: theme.ink,
                  }}
                  className="rounded-xl border-[1.5px] overflow-hidden text-left flex flex-col justify-between cursor-pointer transition-all hover:brightness-110 hover:ring-2 hover:ring-white"
                >
                  <div className="p-3.5 flex flex-col gap-1.5">
                    <span className="text-xs font-extrabold" style={{ color: theme.ink }}>
                      {strings.isEn ? tpl.titleEn : tpl.titlePt}
                    </span>
                    <p className="text-[11px] font-semibold leading-snug" style={{ color: theme.subInk }}>
                      {strings.isEn ? tpl.subtitleEn : tpl.subtitlePt}
                    </p>
                  </div>
                  <div className="px-3 py-2 bg-[#0B0E14] border-t border-[#05070A] font-mono-tech text-[10px] font-bold text-white truncate">
                    {tpl.chainSummary}
                  </div>
                </button>
              );
            })}
          </div>
        </section>
      </div>
    );
  }

  // 2. Input Stage Overlay (triggered on IN tap)
  if (inspectTarget?.kind === 'input') {
    return (
      <div
        className="fixed top-[38px] [@media(max-height:500px)]:top-[32px] inset-x-0 bottom-0 z-40 bg-[#06080B]/55 backdrop-blur-[2px] flex items-end justify-center p-4 [@media(max-height:500px)]:p-2"
        onClick={onClose}
      >
        <section
          aria-label={strings.isEn ? 'Input stage hardware controls' : 'Controles do estágio de entrada'}
          onClick={(e) => e.stopPropagation()}
          className="w-full max-w-3xl max-h-[82vh] overflow-y-auto overflow-x-hidden rounded-2xl border bg-[#121720] border-[#293242] px-4 sm:px-5 py-3.5 [@media(max-height:500px)]:py-2.5 shadow-2xl flex flex-col gap-3 [@media(max-height:500px)]:gap-2"
        >
          <div className="flex flex-wrap items-center justify-between gap-2 pb-2.5 border-b border-[#242C3A]">
            <div className="flex items-center gap-2 text-xs min-w-0">
              <span className="font-mono-tech font-bold text-white shrink-0">IN</span>
              <span className="text-slate-500" aria-hidden="true">·</span>
              <span className="font-semibold text-slate-200 truncate">
                {strings.isEn ? 'Input Gain, Signal Metering & Noise Gate' : 'Ganho de Entrada, Medição & Noise Gate'}
              </span>
            </div>

            <div className="flex flex-wrap items-center gap-1.5">
              <button
                type="button"
                onClick={() => onUpdateMasterIo({ inputGateEnabled: !masterIo.inputGateEnabled })}
                className={`h-8 px-3 rounded-lg font-mono-tech text-[11px] font-bold border cursor-pointer transition-all whitespace-nowrap shrink-0 ${
                  masterIo.inputGateEnabled
                    ? 'bg-white text-[#0B0D10] border-white hover:bg-slate-200'
                    : 'bg-[#181E27] border-[#2D3748] text-slate-300 hover:bg-[#252E3D] hover:border-white hover:text-white'
                }`}
              >
                GATE {masterIo.inputGateEnabled ? 'ON' : 'OFF'}
              </button>
              {closeButton}
            </div>
          </div>

          {/* Live Signal Flow Strip: DI Raw In -> Signal Out -> Master Out */}
          <div className="grid grid-cols-3 gap-2 rounded-xl border border-[#242C3A] bg-[#0B0E14] px-3 py-2">
            {[
              {
                label: strings.isEn ? 'SIGNAL IN (DI)' : 'SINAL ENTRA (DI)',
                dbfs: telemetry.guitarInDbfs,
                barColor: '#38BDF8',
              },
              {
                label: strings.isEn ? 'SIGNAL OUT (POST)' : 'SINAL SAI (PÓS-IN)',
                dbfs: telemetry.inputPostDbfs,
                barColor: '#22FF9E',
              },
              {
                label: strings.isEn ? 'MASTER OUT' : 'SAÍDA MASTER',
                dbfs: telemetry.masterOutDbfs,
                barColor: '#FFFFFF',
              },
            ].map((ch) => (
              <div key={ch.label} className="flex flex-col gap-1 min-w-0">
                <div className="flex items-center justify-between gap-1 text-[9.5px] font-mono-tech">
                  <span className="font-bold text-slate-400 truncate">{ch.label}</span>
                  <span className="font-bold text-white tnum shrink-0">
                    {engineRunning && ch.dbfs > SILENCE_DBFS ? `${ch.dbfs.toFixed(1)} dB` : '-- dB'}
                  </span>
                </div>
                <div className="h-2 rounded-full bg-[#161B23] border border-[#252E3D] overflow-hidden">
                  <div
                    className="h-full rounded-full transition-all duration-75"
                    style={{
                      width: `${engineRunning ? dbToMeterWidth(ch.dbfs) : 0}%`,
                      backgroundColor: ch.barColor,
                    }}
                  />
                </div>
              </div>
            ))}
          </div>

          <div className="flex flex-col items-center gap-2 py-1">
            <div className="flex flex-wrap items-center justify-center gap-8 sm:gap-14">
              <AmpKnob
                label="IN GAIN"
                value={masterIo.inputGainDb}
                min={-24}
                max={24}
                step={0.5}
                unit="dB"
                size={inputKnobSize}
                accentColor="#FFFFFF"
                onChange={(v) => onUpdateMasterIo({ inputGainDb: v })}
              />
              {masterIo.inputGateEnabled ? (
                <AmpKnob
                  label="GATE THR"
                  value={masterIo.inputGateThresholdDb}
                  min={-80}
                  max={-15}
                  step={1}
                  unit="dB"
                  decimals={0}
                  size={inputKnobSize}
                  accentColor="#FFFFFF"
                  onChange={(v) => onUpdateMasterIo({ inputGateThresholdDb: v })}
                />
              ) : (
                <button
                  type="button"
                  onClick={() => onUpdateMasterIo({ inputGateEnabled: true })}
                  className={`${
                    isCompactHeight ? 'w-[76px] h-[76px]' : 'w-[88px] h-[88px]'
                  } rounded-xl border border-dashed border-[#475569] bg-[#0B0E14] flex flex-col items-center justify-center gap-1 cursor-pointer hover:bg-[#192230] hover:border-white transition-all`}
                >
                  <Shield className="w-4 h-4 text-slate-300" />
                  <span className="font-mono-tech text-[10px] font-bold text-slate-200 whitespace-nowrap">GATE</span>
                  <span className="font-mono-tech text-[9.5px] text-slate-400 whitespace-nowrap">OFF</span>
                </button>
              )}
            </div>
            <span className="font-mono-tech text-[10px] text-slate-400 text-center">
              {strings.isEn
                ? 'Input Tone Stack (Low / Mid / High) is controlled once in Home → Master I/O'
                : 'Equalização de entrada (Grave / Médio / Agudo) centralizada em Início → Master I/O'}
            </span>
          </div>
        </section>
      </div>
    );
  }

  // 3. Output Stage Overlay (triggered on OUT tap)
  if (inspectTarget?.kind === 'output') {
    return (
      <div
        className="fixed top-[38px] [@media(max-height:500px)]:top-[32px] inset-x-0 bottom-0 z-40 bg-[#06080B]/55 backdrop-blur-[2px] flex items-end justify-center p-4"
        onClick={onClose}
      >
        <section
          aria-label={strings.isEn ? 'Output stage hardware controls' : 'Controles do estágio de saída'}
          onClick={(e) => e.stopPropagation()}
          className="w-full max-w-xl rounded-2xl border bg-[#121720] border-[#293242] px-5 py-4 shadow-2xl flex flex-col gap-4"
        >
          <div className="flex items-center justify-between gap-4 pb-2.5 border-b border-[#242C3A]">
            <div className="flex items-center gap-2 text-xs">
              <span className="font-mono-tech font-bold text-white">OUTPUT STAGE</span>
              <span className="text-slate-500" aria-hidden="true">·</span>
              <span className="font-semibold text-slate-200">
                {strings.isEn ? 'Master Output Volume' : 'Volume Final de Saída'}
              </span>
            </div>
            {closeButton}
          </div>

          <div className="flex items-center justify-center py-2">
            <AmpKnob
              label="MASTER OUT"
              value={masterIo.outputGainDb}
              min={-24}
              max={24}
              step={0.5}
              unit="dB"
              size={outputKnobSize}
              accentColor="#E2E8F0"
              onChange={(v) => onUpdateMasterIo({ outputGainDb: v })}
            />
          </div>
        </section>
      </div>
    );
  }

  // 4. Module Hardware Controls Overlay (opened ONLY when clicking a module)
  if (!selectedSlot) return null;
  const selectedCat = resolveCenasCategory(selectedSlot, acervoItems);
  const selectedStyle = CENAS_CATEGORY_STYLES[selectedCat];
  const hwColors = resolveSlotHardwareColors(selectedSlot, acervoItems);
  const accentColor = hwColors.accentBorder;
  const controls = getCategoryControls(selectedCat);
  const isActive = selectedSlot.bypassState === SlotBypassState.ACTIVE;
  const currentVarIdx = siblingVariants.findIndex((v) => v.filePath === selectedSlot.namFilePath);

  const activeVariantIdx = currentVarIdx >= 0 ? currentVarIdx : 0;
  const renderCapturasKnob = (knobSize: number) => {
    if (siblingVariants.length < 2) return null;
    return (
      <AmpKnob
        label={strings.isEn ? 'CAPTURES' : 'CAPTURAS'}
        value={activeVariantIdx}
        min={0}
        max={siblingVariants.length - 1}
        defaultValue={0}
        step={1}
        decimals={0}
        size={knobSize}
        accentColor={accentColor}
        formatValue={(v) => {
          const idx = Math.max(0, Math.min(siblingVariants.length - 1, Math.round(v)));
          return siblingVariants[idx]?.variantLabel ?? `${idx + 1}/${siblingVariants.length}`;
        }}
        onChange={(v) => {
          const idx = Math.max(0, Math.min(siblingVariants.length - 1, Math.round(v)));
          if (idx !== activeVariantIdx) {
            onSelectSiblingIndex(idx);
          }
        }}
      />
    );
  };

  return (
    <div
      className="fixed top-[38px] [@media(max-height:500px)]:top-[32px] inset-x-0 bottom-0 z-40 bg-[#06080B]/55 backdrop-blur-[2px] flex items-end justify-center p-4 [@media(max-height:500px)]:p-2"
      onClick={onClose}
    >
      <section
        aria-label={selectedSlot.title}
        onClick={(e) => e.stopPropagation()}
        className="w-full max-w-5xl max-h-[94vh] overflow-y-auto overflow-x-hidden rounded-2xl border bg-[#121720] border-[#293242] px-4 sm:px-5 py-3.5 [@media(max-height:500px)]:px-3 [@media(max-height:500px)]:py-2 shadow-2xl flex flex-col gap-3 [@media(max-height:500px)]:gap-1.5"
      >
        <div className="flex flex-wrap items-center justify-between gap-2 pb-2 border-b border-[#242C3A]">
          <div className="flex items-center gap-2 min-w-0">
            <CategoryIcon
              category={selectedStyle.id}
              color={accentColor}
              size={24}
              speakerLayout={
                selectedCat === CenasCategory.CAB_IR
                  ? (matchedAcervoItem?.cabSpeakerLayout ?? selectedSlot.cabSpeakerLayout)
                  : undefined
              }
              gearType={hwColors.gearType}
              dspKind={selectedSlot.dspKind}
            />
            <span className="font-mono-tech text-xs font-bold shrink-0" style={{ color: accentColor }}>
              #{selectedOrderIndex + 1} · {selectedStyle.label}
            </span>
            <span className="text-slate-500" aria-hidden="true">·</span>
            <h3 className="text-sm font-bold text-slate-100 truncate">
              {selectedSlot.namModelName ?? selectedSlot.title}
            </h3>
          </div>

          <div className="flex flex-wrap items-center gap-1.5 min-w-0">
            {siblingVariants.length >= 2 && (
              <div className="flex items-center gap-1">
                <button
                  type="button"
                  onClick={() => onCycleSibling(-1)}
                  aria-label={strings.isEn ? 'Previous variant' : 'Variante anterior'}
                  className="h-7 sm:h-8 w-7 rounded-lg border border-[#2C3545] bg-[#181E27] text-slate-200 hover:bg-[#283242] hover:border-white hover:text-white cursor-pointer flex items-center justify-center transition-all shrink-0"
                >
                  <ChevronLeft className="w-3.5 h-3.5" />
                </button>
                <button
                  type="button"
                  onClick={onOpenVariantModal}
                  className="h-7 sm:h-8 px-2 rounded-lg border border-[#2C3545] bg-[#181E27] text-[11px] font-mono-tech font-semibold text-white hover:bg-[#283242] hover:border-white cursor-pointer flex items-center gap-1 transition-all tnum whitespace-nowrap shrink-0"
                >
                  <List className="w-3 h-3" />
                  {currentVarIdx >= 0 ? `${currentVarIdx + 1}/${siblingVariants.length}` : siblingVariants.length}
                </button>
                <button
                  type="button"
                  onClick={() => onCycleSibling(1)}
                  aria-label={strings.isEn ? 'Next variant' : 'Próxima variante'}
                  className="h-7 sm:h-8 w-7 rounded-lg border border-[#2C3545] bg-[#181E27] text-slate-200 hover:bg-[#283242] hover:border-white hover:text-white cursor-pointer flex items-center justify-center transition-all shrink-0"
                >
                  <ChevronRight className="w-3.5 h-3.5" />
                </button>
              </div>
            )}

            {matchedAcervoItem && (
              <button
                type="button"
                onClick={() => onToggleFavoriteItem(matchedAcervoItem.id)}
                aria-label={strings.isEn ? 'Toggle favorite' : 'Favoritar modelo'}
                className={`h-7 sm:h-8 w-7 sm:w-8 rounded-lg border flex items-center justify-center cursor-pointer transition-colors shrink-0 ${
                  matchedAcervoItem.isFavorite
                    ? 'border-white bg-[#2C3748] text-white'
                    : 'border-[#2C3545] bg-[#181E27] text-slate-400 hover:text-white hover:bg-[#283242] hover:border-white'
                }`}
              >
                <Star className="w-3.5 h-3.5" fill={matchedAcervoItem.isFavorite ? 'currentColor' : 'none'} />
              </button>
            )}

            <button
              type="button"
              onClick={() => onOpenAddModal(selectedSlot.slotIndex)}
              className="h-7 sm:h-8 px-2 rounded-lg border border-[#2C3545] bg-[#181E27] text-[10.5px] sm:text-[11px] font-semibold text-slate-200 hover:bg-[#283242] hover:border-white hover:text-white cursor-pointer flex items-center gap-1 transition-all whitespace-nowrap shrink-0"
            >
              <RefreshCw className="w-3 h-3" />
              {strings.swapLabel}
            </button>

            <button
              type="button"
              onClick={() => {
                onClearSlot(selectedSlot.slotIndex);
                onClose();
              }}
              aria-label={strings.removeLabel}
              className="h-7 sm:h-8 px-2.5 rounded-lg border border-[#EF4444] bg-[#B91C1C] text-[10.5px] sm:text-[11px] font-bold text-white hover:bg-[#DC2626] hover:border-[#FCA5A5] cursor-pointer flex items-center gap-1 transition-all whitespace-nowrap shrink-0"
            >
              <Trash2 className="w-3.5 h-3.5" />
              {strings.removeLabel}
            </button>

            <button
              type="button"
              onClick={() => onToggleSlotBypass(selectedSlot.slotIndex)}
              className={`h-7 sm:h-8 px-2.5 sm:px-3 rounded-lg border font-mono-tech text-[10.5px] sm:text-[11px] font-bold cursor-pointer transition-all whitespace-nowrap shrink-0 ${
                isActive
                  ? 'bg-white text-[#0B0D10] border-white hover:bg-slate-200'
                  : 'bg-[#181E27] border-[#2D3748] text-slate-300 hover:bg-[#283242] hover:border-white hover:text-white'
              }`}
            >
              {isActive ? 'ATIVO' : 'BYPASS'}
            </button>

            {closeButton}
          </div>
        </div>

        {/* Category Knobs */}
        {selectedSlot.moduleType === SlotModuleType.NAM_AMP ? (
          <div className="py-1">
            {!controls.hasToneStack && controls.hasPreGain && (
              <div className="flex flex-col items-center justify-center gap-2">
                <div className="flex flex-wrap items-center justify-center gap-4 sm:gap-12">
                  <AmpKnob
                    label="IN"
                    value={selectedSlot.preGainDb}
                    min={-24}
                    max={24}
                    step={0.5}
                    unit="dB"
                    size={pedalKnobSize}
                    accentColor={accentColor}
                    onChange={(v) => onUpdateSlot(selectedSlot.slotIndex, { preGainDb: v })}
                  />
                  {renderCapturasKnob(pedalKnobSize)}
                  <AmpKnob
                    label="OUT"
                    value={selectedSlot.masterLevelDb}
                    min={-24}
                    max={24}
                    step={0.5}
                    unit="dB"
                    size={pedalKnobSize}
                    accentColor={accentColor}
                    onChange={(v) => onUpdateSlot(selectedSlot.slotIndex, { masterLevelDb: v })}
                  />
                </div>
                <span className="font-mono-tech text-[10px] text-slate-400">
                  {strings.isEn
                    ? 'Stompbox Gain Staging · Input & Output Level'
                    : 'Ganho do Pedal · Sinal de Entrada e Saída'}
                </span>
              </div>
            )}

            {!controls.hasToneStack && !controls.hasPreGain && (
              <div className="flex flex-col items-center justify-center gap-2">
                <div className="flex flex-wrap items-center justify-center gap-4 sm:gap-12">
                  {renderCapturasKnob(cabKnobSize)}
                  <AmpKnob
                    label="OUT LEVEL"
                    value={selectedSlot.masterLevelDb}
                    min={-24}
                    max={24}
                    step={0.5}
                    unit="dB"
                    size={cabKnobSize}
                    accentColor={accentColor}
                    onChange={(v) => onUpdateSlot(selectedSlot.slotIndex, { masterLevelDb: v })}
                  />
                </div>
                <span className="font-mono-tech text-[10px] text-slate-400">
                  {strings.isEn
                    ? 'Cabinet / IR Convolution Output Level'
                    : 'Gabinete / IR · Volume de Saída Puro'}
                </span>
              </div>
            )}

            {controls.hasToneStack && (
              <div className="flex flex-col gap-3">
                <div className="flex items-center justify-between gap-2 min-w-0">
                  <div className="flex items-center gap-2 shrink-0">
                    <button
                      type="button"
                      onClick={() => onUpdateSlot(selectedSlot.slotIndex, { gateEnabled: !selectedSlot.gateEnabled })}
                      className={`h-7 px-3 rounded-lg font-mono-tech text-[10.5px] font-bold cursor-pointer border transition-all whitespace-nowrap shrink-0 ${
                        selectedSlot.gateEnabled
                          ? 'bg-white text-[#0B0D10] border-white hover:bg-slate-200'
                          : 'bg-[#181E27] border-[#2C3545] text-slate-300 hover:bg-[#283242] hover:border-white hover:text-white'
                      }`}
                    >
                      GATE {selectedSlot.gateEnabled ? 'ON' : 'OFF'}
                    </button>
                    <button
                      type="button"
                      onClick={() => onUpdateSlot(selectedSlot.slotIndex, { eqEnabled: !selectedSlot.eqEnabled })}
                      className={`h-7 px-3 rounded-lg font-mono-tech text-[10.5px] font-bold cursor-pointer border transition-all whitespace-nowrap shrink-0 ${
                        selectedSlot.eqEnabled
                          ? 'bg-white text-[#0B0D10] border-white hover:bg-slate-200'
                          : 'bg-[#181E27] border-[#2C3545] text-slate-300 hover:bg-[#283242] hover:border-white hover:text-white'
                      }`}
                    >
                      EQ {selectedSlot.eqEnabled ? 'ON' : 'OFF'}
                    </button>
                  </div>

                  <span className="font-mono-tech text-[10px] text-slate-400 truncate min-w-0">
                    {strings.isEn ? 'Amp Faceplate · Tone Stack & Gate' : 'Faceplate do Amp · Tone Stack & Gate'}
                  </span>
                </div>

                <div className="flex flex-wrap items-center justify-center sm:justify-evenly gap-x-2 gap-y-2 py-1">
                  <AmpKnob
                    label="IN"
                    value={selectedSlot.preGainDb}
                    min={-24}
                    max={24}
                    step={0.5}
                    unit="dB"
                    size={ampKnobSize}
                    accentColor={accentColor}
                    onChange={(v) => onUpdateSlot(selectedSlot.slotIndex, { preGainDb: v })}
                  />
                  <AmpKnob
                    label={strings.isEn ? 'BASS' : 'GRAVE'}
                    value={selectedSlot.bassDb}
                    min={-12}
                    max={12}
                    step={0.5}
                    unit="dB"
                    size={ampKnobSize}
                    accentColor={accentColor}
                    dimmed={!selectedSlot.eqEnabled}
                    onChange={(v) => onUpdateSlot(selectedSlot.slotIndex, { bassDb: v })}
                  />
                  <AmpKnob
                    label={strings.isEn ? 'MID' : 'MÉDIO'}
                    value={selectedSlot.midDb}
                    min={-12}
                    max={12}
                    step={0.5}
                    unit="dB"
                    size={ampKnobSize}
                    accentColor={accentColor}
                    dimmed={!selectedSlot.eqEnabled}
                    onChange={(v) => onUpdateSlot(selectedSlot.slotIndex, { midDb: v })}
                  />
                  <AmpKnob
                    label={strings.isEn ? 'TREBLE' : 'AGUDO'}
                    value={selectedSlot.trebleDb}
                    min={-12}
                    max={12}
                    step={0.5}
                    unit="dB"
                    size={ampKnobSize}
                    accentColor={accentColor}
                    dimmed={!selectedSlot.eqEnabled}
                    onChange={(v) => onUpdateSlot(selectedSlot.slotIndex, { trebleDb: v })}
                  />
                  {renderCapturasKnob(ampKnobSize)}
                  <AmpKnob
                    label="OUT"
                    value={selectedSlot.masterLevelDb}
                    min={-24}
                    max={24}
                    step={0.5}
                    unit="dB"
                    size={ampKnobSize}
                    accentColor={accentColor}
                    onChange={(v) => onUpdateSlot(selectedSlot.slotIndex, { masterLevelDb: v })}
                  />
                  {selectedSlot.gateEnabled ? (
                    <AmpKnob
                      label="GATE THR"
                      value={selectedSlot.gateThresholdDb}
                      min={-80}
                      max={-20}
                      step={1}
                      unit="dB"
                      decimals={0}
                      size={ampKnobSize}
                      accentColor={accentColor}
                      onChange={(v) => onUpdateSlot(selectedSlot.slotIndex, { gateThresholdDb: v })}
                    />
                  ) : (
                    <button
                      type="button"
                      onClick={() => onUpdateSlot(selectedSlot.slotIndex, { gateEnabled: true })}
                      style={{ borderColor: accentColor }}
                      className={`${
                        isCompactHeight ? 'w-[72px] h-[72px]' : 'w-[84px] h-[84px]'
                      } rounded-xl border border-dashed bg-[#0B0E14] flex flex-col items-center justify-center gap-1 cursor-pointer hover:bg-[#192230] transition-all`}
                    >
                      <Shield className="w-4 h-4" style={{ color: accentColor }} />
                      <span className="font-mono-tech text-[10px] font-bold text-slate-200 whitespace-nowrap">GATE</span>
                      <span className="font-mono-tech text-[9.5px] text-slate-400 whitespace-nowrap">OFF</span>
                    </button>
                  )}
                </div>
              </div>
            )}
          </div>
        ) : (
          <div className="py-1">
            <DspInspectorPanel
              dspKind={selectedSlot.dspKind}
              dspEffects={resolveSlotDspParams(selectedSlot, dspEffects)}
              isEn={strings.isEn}
              onUpdateDsp={(patch) => onUpdateDsp(selectedSlot.slotIndex, patch)}
              onUpdateCompressor={(params, profile) =>
                onUpdateCompressor(selectedSlot.slotIndex, params, profile)
              }
            />
          </div>
        )}
      </section>
    </div>
  );
};
