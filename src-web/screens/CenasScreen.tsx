import React, { useMemo, useRef, useState } from 'react';
import {
  CenasCategory,
  CompressorParams,
  CompressorProfile,
  DspEffectKind,
  DspEffectsState,
  GearType,
  MasterIoState,
  NamAssetItem,
  NamCategory,
  RigScene,
  SlotModuleType,
  SlotState,
  StageCellCoord,
  TelemetrySnapshot,
  isSlotOccupied,
} from '../model/rigModels';
import { resolveSiblingVariants } from '../data/namGrouping';
import { CordexStrings } from '../i18n/cordexStrings';
import { VariantPickerDialog } from '../components/VariantPickerDialog';
import { SceneTopBar } from './cenas/SceneTopBar';
import { SignalChainStrip } from './cenas/SignalChainStrip';
import { SlotInspectorPanel } from './cenas/SlotInspectorPanel';
import { SubSceneFootbar } from './cenas/SubSceneFootbar';
import { AddModuleModal } from './cenas/AddModuleModal';
import { RenameSceneModal } from './cenas/RenameSceneModal';
import {
  CenasInspectTarget,
  LaneCapacities,
  resolveTemplateSlots,
  SceneTemplateId,
} from './cenas/cenasChainLogic';

interface CenasScreenProps {
  strings: CordexStrings;
  activeScene: RigScene;
  savedScenes: RigScene[];
  selectedSlotIndex: number;
  acervoItems: NamAssetItem[];
  engineRunning: boolean;
  telemetry: TelemetrySnapshot;
  ecoModeEnabled: boolean;
  onToggleEcoMode: (enabled: boolean) => void;
  onSelectSlot: (slotIndex: number) => void;
  onRenameScene: (sceneId: string, newName: string) => void;
  onDeleteScene: (sceneId: string) => void;
  onSaveScene: () => void;
  onSelectSubScene: (sub: 'A' | 'B' | 'C') => void;
  onUpdateMasterIo: (patch: Partial<MasterIoState>) => void;
  onApplyTemplateSlots: (slots: SlotState[], templateLabel: string) => void;
  onToggleSlotBypass: (slotIndex: number) => void;
  onMoveSlotOrder: (slotIndex: number, direction: -1 | 1) => void;
  onReorderSlot: (fromSlotIndex: number, toSlotIndex: number) => void;
  onMoveSlotToCoord: (fromSlotIndex: number, targetCoord: StageCellCoord, capacities: LaneCapacities) => void;
  onMoveAddAnchor: (targetCoord: StageCellCoord) => void;
  onUpdateSlot: (slotIndex: number, patch: Partial<SlotState>) => void;
  onAssignNamToSlot: (
    item: NamAssetItem,
    slotIndex: number,
    targetCoord?: StageCellCoord,
    capacities?: LaneCapacities
  ) => void;
  onAssignDspToSlot: (
    kind: DspEffectKind,
    slotIndex: number,
    targetCoord?: StageCellCoord,
    capacities?: LaneCapacities
  ) => void;
  onClearSlot: (slotIndex: number) => void;
  onToggleFavoriteItem: (itemId: string) => void;
  onUpdateDsp: (slotIndex: number, patch: Partial<DspEffectsState>) => void;
  onUpdateCompressor: (slotIndex: number, params: CompressorParams, profile: CompressorProfile) => void;
  onImportFilesForSlot: (files: FileList | File[], category: NamCategory, gearType: GearType, slotIndex: number) => Promise<void>;
}

const mapCenasToNamCategory = (cat: CenasCategory | null): NamCategory => {
  switch (cat) {
    case CenasCategory.PEDAL:
      return NamCategory.PEDAIS;
    case CenasCategory.HEAD:
      return NamCategory.CABECOTES;
    case CenasCategory.CAB_IR:
      return NamCategory.IR;
    case CenasCategory.AMP:
    case CenasCategory.RIG:
      return NamCategory.AMPS_COMPLETOS;
    default:
      return NamCategory.CABECOTES;
  }
};

export const CenasScreen: React.FC<CenasScreenProps> = ({
  strings,
  activeScene,
  savedScenes,
  acervoItems,
  engineRunning,
  telemetry,
  ecoModeEnabled,
  onToggleEcoMode,
  onSelectSlot,
  onRenameScene,
  onDeleteScene,
  onSaveScene,
  onSelectSubScene,
  onUpdateMasterIo,
  onApplyTemplateSlots,
  onToggleSlotBypass,
  onReorderSlot,
  onMoveSlotToCoord,
  onMoveAddAnchor,
  onUpdateSlot,
  onAssignNamToSlot,
  onAssignDspToSlot,
  onClearSlot,
  onToggleFavoriteItem,
  onUpdateDsp,
  onUpdateCompressor,
  onImportFilesForSlot,
}) => {
  // Null by default -> open clean black canvas with zero exposed knobs
  const [inspectTarget, setInspectTarget] = useState<CenasInspectTarget | null>(null);
  const [showPresetsDrawer, setShowPresetsDrawer] = useState<boolean>(false);
  const [addSheetSlotIndex, setAddSheetSlotIndex] = useState<number | null>(null);
  const [addSheetCoord, setAddSheetCoord] = useState<StageCellCoord | undefined>(undefined);
  const [addSheetCaps, setAddSheetCaps] = useState<LaneCapacities | undefined>(undefined);
  const [addStepCat, setAddStepCat] = useState<CenasCategory | null>(null);
  const [showRenameModal, setShowRenameModal] = useState(false);
  const [renameDraft, setRenameDraft] = useState(activeScene.name);
  const [showVariantModal, setShowVariantModal] = useState(false);
  const uploadForSlotRef = useRef<HTMLInputElement | null>(null);

  const orderedSlots = useMemo(
    () => activeScene.routingOrder.map((idx) => activeScene.slots[idx]).filter(Boolean),
    [activeScene.routingOrder, activeScene.slots]
  );

  const occupiedOrderedSlots = useMemo(
    () => orderedSlots.filter((s) => isSlotOccupied(s)),
    [orderedSlots]
  );

  const activeModuleCount = occupiedOrderedSlots.length;

  const selectedSlot: SlotState | undefined =
    inspectTarget?.kind === 'slot'
      ? activeScene.slots[inspectTarget.slotIndex]
      : undefined;

  const selectedOrderIndex = selectedSlot
    ? occupiedOrderedSlots.findIndex((s) => s.slotIndex === selectedSlot.slotIndex)
    : -1;

  const siblingVariants = useMemo(() => {
    if (!selectedSlot || selectedSlot.moduleType !== SlotModuleType.NAM_AMP) return [];
    return resolveSiblingVariants(acervoItems, selectedSlot.namFilePath, selectedSlot.namGroupId);
  }, [acervoItems, selectedSlot]);

  const matchedAcervoItem = selectedSlot
    ? acervoItems.find((i) => i.filePath === selectedSlot.namFilePath)
    : undefined;

  const currentVariantIdx = selectedSlot
    ? siblingVariants.findIndex((v) => v.filePath === selectedSlot.namFilePath)
    : -1;

  const cycleSibling = (delta: -1 | 1) => {
    if (!selectedSlot || siblingVariants.length < 2) return;
    const base = currentVariantIdx >= 0 ? currentVariantIdx : 0;
    const nextIdx = (base + delta + siblingVariants.length) % siblingVariants.length;
    onAssignNamToSlot(siblingVariants[nextIdx], selectedSlot.slotIndex);
  };

  const selectSiblingAtIndex = (index: number) => {
    if (!selectedSlot || siblingVariants.length < 2) return;
    const bounded = Math.max(0, Math.min(siblingVariants.length - 1, Math.round(index)));
    const target = siblingVariants[bounded];
    if (target && target.filePath !== selectedSlot.namFilePath) {
      onAssignNamToSlot(target, selectedSlot.slotIndex);
    }
  };

  const openAddModal = (
    slotIndex: number,
    coord?: StageCellCoord,
    capacities?: LaneCapacities
  ) => {
    setAddSheetSlotIndex(slotIndex);
    setAddSheetCoord(coord);
    setAddSheetCaps(capacities);
    setAddStepCat(null);
  };

  const closeAddModal = () => {
    setAddSheetSlotIndex(null);
    setAddSheetCoord(undefined);
    setAddSheetCaps(undefined);
    setAddStepCat(null);
  };

  const handleSelectTarget = (target: CenasInspectTarget) => {
    setShowPresetsDrawer(false);
    setInspectTarget(target);
    if (target.kind === 'slot') {
      onSelectSlot(target.slotIndex);
    }
  };

  const handleApplyTemplate = (templateId: SceneTemplateId) => {
    const slots = resolveTemplateSlots(templateId, acervoItems);
    if (slots.length === 0) return;
    onApplyTemplateSlots(slots, templateId.toUpperCase());
    setShowPresetsDrawer(false);
    setInspectTarget(null);
  };

  return (
    <div className="h-full flex flex-col overflow-hidden bg-[#06080B] text-slate-100">
      <input
        ref={uploadForSlotRef}
        type="file"
        accept=".nam,.json,.wav,.zip"
        className="hidden"
        onChange={async (e) => {
          if (e.target.files && e.target.files.length > 0 && addSheetSlotIndex !== null) {
            await onImportFilesForSlot(
              e.target.files,
              mapCenasToNamCategory(addStepCat),
              GearType.UNKNOWN,
              addSheetSlotIndex
            );
            setShowPresetsDrawer(false);
            closeAddModal();
          }
          e.target.value = '';
        }}
      />

      {/* 1. Top Info Bar */}
      <SceneTopBar
        strings={strings}
        activeScene={activeScene}
        canDeleteScene={savedScenes.length > 1}
        activeModuleCount={activeModuleCount}
        engineRunning={engineRunning}
        telemetry={telemetry}
        ecoModeEnabled={ecoModeEnabled}
        onToggleEcoMode={onToggleEcoMode}
        onOpenRename={() => {
          setRenameDraft(activeScene.name);
          setShowRenameModal(true);
        }}
        onDeleteScene={onDeleteScene}
        onSaveScene={onSaveScene}
      />

      {/* 2. Open Black 3-Lane Stage */}
      <div className="flex-1 min-h-0 flex p-3 [@media(max-height:500px)]:p-1.5 overflow-hidden">
        <SignalChainStrip
          strings={strings}
          orderedSlots={orderedSlots}
          addAnchor={activeScene.addAnchor ?? null}
          masterIo={activeScene.masterIo}
          telemetry={telemetry}
          engineRunning={engineRunning}
          inspectTarget={inspectTarget}
          acervoItems={acervoItems}
          onSelectTarget={handleSelectTarget}
          onOpenAddModal={openAddModal}
          onToggleSlotBypass={onToggleSlotBypass}
          onMoveSlotToCoord={onMoveSlotToCoord}
          onMoveAddAnchor={onMoveAddAnchor}
          onUpdateMasterIo={onUpdateMasterIo}
        />
      </div>

      {/* 3. Bottom Bar: Only A / B / C + Presets beside C */}
      <SubSceneFootbar
        strings={strings}
        activeScene={activeScene}
        acervoItems={acervoItems}
        presetsOpen={showPresetsDrawer}
        onSelectSubScene={(sub) => {
          setShowPresetsDrawer(false);
          setInspectTarget(null);
          onSelectSubScene(sub);
        }}
        onTogglePresets={() => {
          setInspectTarget(null);
          setShowPresetsDrawer((v) => !v);
        }}
      />

      {/* On-Demand Floating Hardware Controls (Only open when clicking a node or Presets) */}
      <SlotInspectorPanel
        strings={strings}
        inspectTarget={inspectTarget}
        showPresetsDrawer={showPresetsDrawer}
        selectedSlot={selectedSlot}
        selectedOrderIndex={selectedOrderIndex}
        masterIo={activeScene.masterIo}
        acervoItems={acervoItems}
        siblingVariants={siblingVariants}
        matchedAcervoItem={matchedAcervoItem}
        dspEffects={activeScene.dspEffects}
        telemetry={telemetry}
        engineRunning={engineRunning}
        onClose={() => {
          setInspectTarget(null);
          setShowPresetsDrawer(false);
        }}
        onApplyTemplate={handleApplyTemplate}
        onUpdateMasterIo={onUpdateMasterIo}
        onCycleSibling={cycleSibling}
        onSelectSiblingIndex={selectSiblingAtIndex}
        onOpenVariantModal={() => setShowVariantModal(true)}
        onToggleFavoriteItem={onToggleFavoriteItem}
        onOpenAddModal={openAddModal}
        onToggleSlotBypass={onToggleSlotBypass}
        onClearSlot={onClearSlot}
        onUpdateSlot={onUpdateSlot}
        onUpdateDsp={onUpdateDsp}
        onUpdateCompressor={onUpdateCompressor}
      />

      {addSheetSlotIndex !== null && (
        <AddModuleModal
          strings={strings}
          slotIndex={addSheetSlotIndex}
          selectedCategory={addStepCat}
          acervoItems={acervoItems}
          onSelectCategory={setAddStepCat}
          onClose={closeAddModal}
          onAssignDsp={(kind, slotIndex) => {
            onAssignDspToSlot(kind, slotIndex, addSheetCoord, addSheetCaps);
            setShowPresetsDrawer(false);
            setInspectTarget(null);
            closeAddModal();
          }}
          onAssignNam={(item, slotIndex) => {
            onAssignNamToSlot(item, slotIndex, addSheetCoord, addSheetCaps);
            setShowPresetsDrawer(false);
            setInspectTarget(null);
            closeAddModal();
          }}
          onTriggerUpload={() => uploadForSlotRef.current?.click()}
        />
      )}

      {showRenameModal && (
        <RenameSceneModal
          strings={strings}
          value={renameDraft}
          onChange={setRenameDraft}
          onCancel={() => setShowRenameModal(false)}
          onConfirm={() => {
            if (renameDraft.trim()) onRenameScene(activeScene.id, renameDraft.trim());
            setShowRenameModal(false);
          }}
        />
      )}

      {showVariantModal && selectedSlot && siblingVariants.length >= 2 && (
        <VariantPickerDialog
          group={{
            groupId: selectedSlot.namGroupId ?? 'group',
            title: selectedSlot.namGroupTitle ?? selectedSlot.title,
            category: NamCategory.CABECOTES,
            variants: siblingVariants,
          }}
          isEn={strings.isEn}
          slotCount={activeScene.slots.length}
          targetSlotIndex={selectedSlot.slotIndex}
          onClose={() => setShowVariantModal(false)}
          onAssignVariant={onAssignNamToSlot}
          onToggleFavorite={onToggleFavoriteItem}
        />
      )}
    </div>
  );
};
