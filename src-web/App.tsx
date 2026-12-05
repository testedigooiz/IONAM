import React, { useCallback, useEffect, useLayoutEffect, useMemo, useRef, useState } from 'react';
import { Activity, ChevronDown, FolderOpen, Home, Layers, Plus, Settings, Trash2, X } from 'lucide-react';
import {
  APP_CHANNEL_LABELS,
  AppChannelMode,
  AppLanguage,
  AppTab,
  AudioInputSourceMode,
  cloneSlotState,
  CompressorParams,
  CompressorProfile,
  createEmptyScene,
  createEmptySlot,
  defaultDspEffects,
  DSP_KIND_LABEL,
  DspEffectKind,
  DspEffectsState,
  GearType,
  getCategoryControls,
  InputRouteMode,
  LATENCY_WARNING_THRESHOLD_MS,
  MasterIoState,
  NamAssetItem,
  NamCategory,
  OutputRouteMode,
  resolveCenasCategoryFromAsset,
  resolveSlotDspParams,
  RigScene,
  silenceTelemetry,
  SlotBypassState,
  SlotModuleType,
  SlotState,
  StageCellCoord,
  TARGET_PRESET_LATENCY_MS,
  TelemetrySnapshot,
} from './model/rigModels';
import {
  computeRoutingOrderFromPositions,
  LaneCapacities,
  moveSlotToStageCoord,
} from './screens/cenas/cenasChainLogic';
import { resolveCordexStrings } from './i18n/cordexStrings';
import {
  CordexPreferences,
  importFilesToAcervo,
  inspectImportNeedsDistortionChoice,
  loadAcervo,
  loadPreferences,
  loadScenes,
  saveAcervo,
  savePreferences,
  saveScenes,
} from './data/rigStorage';
import { rigEngine } from './audio/webAudioRigEngine';
import { CenasNavIcon, HexBoltScrew, MetronomeIcon, TunerIcon, VintageJewelLed } from './components/HardwareIcons';
import { TunerSheet } from './components/TunerSheet';
import { MetronomeSheet } from './components/MetronomeSheet';
import { BetaLabModal } from './components/BetaLabModal';
import { DistortionChoiceModal } from './components/DistortionChoiceModal';
import { InicioScreen } from './screens/InicioScreen';
import { CenasScreen } from './screens/CenasScreen';
import { AcervoScreen } from './screens/AcervoScreen';
import { MonitorScreen } from './screens/MonitorScreen';

const IS_DEBUG_BUILD = Boolean(import.meta.env?.DEV);
const NAV_TAB_ORDER: AppTab[] = [AppTab.INICIO, AppTab.CENAS, AppTab.ACERVO, AppTab.MONITOR];

export const App: React.FC = () => {
  const [prefs, setPrefs] = useState<CordexPreferences>(() => loadPreferences());
  const [acervoItems, setAcervoItems] = useState<NamAssetItem[]>(() => loadAcervo());
  const [savedScenes, setSavedScenes] = useState<RigScene[]>(() => loadScenes(loadAcervo()));

  const initialScene = useMemo(() => {
    const found = savedScenes.find((s) => s.id === prefs.lastSceneId);
    return found ?? savedScenes[0];
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  const [activeSceneId, setActiveSceneId] = useState<string>(initialScene.id);
  const [currentTab, setCurrentTab] = useState<AppTab>(AppTab.INICIO);
  const [tabTransitionDir, setTabTransitionDir] = useState<'down' | 'up'>('down');
  const currentTabRef = useRef<AppTab>(currentTab);
  currentTabRef.current = currentTab;
  const [selectedSlotIndex, setSelectedSlotIndex] = useState<number>(0);
  const [selectedCategory, setSelectedCategory] = useState<NamCategory>(NamCategory.TODOS);
  const [searchQuery, setSearchQuery] = useState<string>('');

  const [engineRunning, setEngineRunning] = useState<boolean>(false);
  const [activeInputLabel, setActiveInputLabel] = useState<string>('DI Guitar Test Riff');
  const [activeOutputLabel, setActiveOutputLabel] = useState<string>('System Audio Output');
  const [telemetry, setTelemetry] = useState<TelemetrySnapshot>(() => silenceTelemetry());

  const [tunerOpen, setTunerOpen] = useState<boolean>(false);
  const [tunerMonitorClean, setTunerMonitorClean] = useState<boolean>(false);
  const [metronomeOpen, setMetronomeOpen] = useState<boolean>(false);
  const [settingsOpen, setSettingsOpen] = useState<boolean>(false);
  const [betaLabOpen, setBetaLabOpen] = useState<boolean>(false);
  const [sceneMenuOpen, setSceneMenuOpen] = useState<boolean>(false);
  const sceneMenuRef = useRef<HTMLDivElement | null>(null);
  const [pendingDistortionImport, setPendingDistortionImport] = useState<{
    files: File[];
    targetCat: NamCategory;
    slotIndex: number | null;
    sampleName: string;
  } | null>(null);
  const [statusMessage, setStatusMessage] = useState<string | null>(null);

  const activeScene = useMemo(
    () => savedScenes.find((s) => s.id === activeSceneId) ?? savedScenes[0],
    [savedScenes, activeSceneId]
  );

  const strings = useMemo(() => resolveCordexStrings(prefs.language), [prefs.language]);

  const showToast = useCallback((msg: string) => {
    setStatusMessage(msg);
  }, []);

  const switchTab = useCallback((nextTab: AppTab) => {
    const prev = currentTabRef.current;
    if (prev === nextTab) return;
    const prevIdx = NAV_TAB_ORDER.indexOf(prev);
    const nextIdx = NAV_TAB_ORDER.indexOf(nextTab);
    setTabTransitionDir(nextIdx >= prevIdx ? 'down' : 'up');
    setCurrentTab(nextTab);
  }, []);

  useEffect(() => {
    if (!statusMessage) return;
    const t = window.setTimeout(() => setStatusMessage(null), 3400);
    return () => window.clearTimeout(t);
  }, [statusMessage]);

  useEffect(() => {
    if (!sceneMenuOpen) return;
    const onPointerDown = (e: PointerEvent) => {
      if (sceneMenuRef.current && !sceneMenuRef.current.contains(e.target as Node)) {
        setSceneMenuOpen(false);
      }
    };
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') setSceneMenuOpen(false);
    };
    window.addEventListener('pointerdown', onPointerDown);
    window.addEventListener('keydown', onKeyDown);
    return () => {
      window.removeEventListener('pointerdown', onPointerDown);
      window.removeEventListener('keydown', onKeyDown);
    };
  }, [sceneMenuOpen]);

  // Persist preferences
  useEffect(() => {
    savePreferences({ ...prefs, lastSceneId: activeSceneId });
  }, [prefs, activeSceneId]);

  // Persist acervo
  useEffect(() => {
    saveAcervo(acervoItems);
  }, [acervoItems]);

  // Persist scenes
  useEffect(() => {
    saveScenes(savedScenes);
  }, [savedScenes]);

  // Sync active scene to WebAudioRigEngine
  useEffect(() => {
    rigEngine.setEcoMode(prefs.ecoModeEnabled);
    rigEngine.syncScene(
      activeScene.masterIo,
      activeScene.slots,
      activeScene.routingOrder,
      activeScene.dspEffects
    );
  }, [activeScene, prefs.ecoModeEnabled]);

  // Poll telemetry while running
  useEffect(() => {
    if (!engineRunning) {
      setTelemetry(silenceTelemetry());
      return;
    }
    const id = window.setInterval(() => {
      const snap = rigEngine.getTelemetry();
      setTelemetry(snap);
      if (prefs.autoEcoProtection && !prefs.ecoModeEnabled && snap.dspLoadPercent > 82) {
        setPrefs((p) => ({ ...p, ecoModeEnabled: true }));
        showToast(strings.isEn ? 'Auto Eco Protection activated (high DSP load).' : 'Eco Mode automático ativado (carga DSP alta).');
      }
    }, 65);
    return () => window.clearInterval(id);
  }, [engineRunning, prefs.autoEcoProtection, prefs.ecoModeEnabled, showToast, strings.isEn]);

  const updateActiveScene = useCallback(
    (updater: (scene: RigScene) => RigScene) => {
      setSavedScenes((prev) =>
        prev.map((s) => {
          if (s.id !== activeScene.id) return s;
          const updated = updater(s);
          return {
            ...updated,
            subScenes: {
              ...updated.subScenes,
              [updated.activeSubScene]: {
                id: updated.activeSubScene,
                routingOrder: [...updated.routingOrder],
                slots: updated.slots.map(cloneSlotState),
                addAnchor: updated.addAnchor ?? null,
              },
            },
          };
        })
      );
    },
    [activeScene.id]
  );

  const handleToggleEngine = async () => {
    if (engineRunning) {
      rigEngine.stop();
      setEngineRunning(false);
      showToast(strings.isEn ? 'Audio Engine Standby' : 'Audio Engine em Standby');
    } else {
      const res = await rigEngine.start(prefs.audioInputSourceMode);
      if (res.ok) {
        setEngineRunning(true);
        if (res.label) setActiveInputLabel(res.label);
        rigEngine.syncScene(
          activeScene.masterIo,
          activeScene.slots,
          activeScene.routingOrder,
          activeScene.dspEffects
        );
        if (res.error) showToast(res.error);
      } else {
        showToast(res.error ?? 'Failed to start Web Audio');
      }
    }
  };

  const handleChangeInputSourceMode = async (mode: AudioInputSourceMode) => {
    setPrefs((p) => ({ ...p, audioInputSourceMode: mode }));
    setActiveInputLabel(mode === 'test-riff' ? 'DI Guitar Test Riff' : 'Audio Interface / Mic');
    if (engineRunning) {
      const res = await rigEngine.start(mode);
      if (res.label) setActiveInputLabel(res.label);
      if (res.error) showToast(res.error);
      rigEngine.syncScene(
        activeScene.masterIo,
        activeScene.slots,
        activeScene.routingOrder,
        activeScene.dspEffects
      );
    }
  };

  const handleChangeInputRoute = (mode: InputRouteMode) => {
    setPrefs((p) => ({ ...p, inputRoute: mode }));
    if (mode === InputRouteMode.MIC || mode === InputRouteMode.USB || mode === InputRouteMode.P2) {
      void handleChangeInputSourceMode('mic');
    }
  };

  const handleChangeOutputRoute = (mode: OutputRouteMode) => {
    setPrefs((p) => ({ ...p, outputRoute: mode }));
    const labelMap: Record<OutputRouteMode, string> = {
      [OutputRouteMode.AUTO]: 'System Audio Output',
      [OutputRouteMode.USB]: 'USB Audio Interface Out',
      [OutputRouteMode.P2]: 'Headphone / Line Out (P2)',
      [OutputRouteMode.SPEAKER]: 'Built-in Monitors / Speaker',
      [OutputRouteMode.BL]: 'Bluetooth Audio (High Latency)',
    };
    setActiveOutputLabel(labelMap[mode]);
  };

  const handleCreateNewScene = () => {
    const idx = savedScenes.length + 1;
    const next = createEmptyScene(strings.isEn ? `Scene ${idx}` : `Cena ${idx}`);
    setSavedScenes((prev) => [...prev, next]);
    setActiveSceneId(next.id);
    setSelectedSlotIndex(0);
    switchTab(AppTab.CENAS);
    showToast(strings.isEn ? `Created "${next.name}"` : `Cena "${next.name}" criada`);
  };

  const handleRenameScene = (sceneId: string, newName: string) => {
    setSavedScenes((prev) =>
      prev.map((s) => (s.id === sceneId ? { ...s, name: newName, isDirty: false } : s))
    );
  };

  const handleDeleteScene = (sceneId: string) => {
    if (savedScenes.length <= 1) return;
    const remaining = savedScenes.filter((s) => s.id !== sceneId);
    setSavedScenes(remaining);
    if (activeSceneId === sceneId) {
      setActiveSceneId(remaining[0].id);
    }
  };

  const handleSaveScene = () => {
    setSavedScenes((prev) =>
      prev.map((s) => (s.id === activeScene.id ? { ...s, isDirty: false } : s))
    );
    showToast(strings.isEn ? `Scene "${activeScene.name}" saved.` : `Cena "${activeScene.name}" salva.`);
  };

  const handleSelectSubScene = (sub: 'A' | 'B' | 'C') => {
    if (sub === activeScene.activeSubScene) return;
    setSavedScenes((prev) =>
      prev.map((s) => {
        if (s.id !== activeScene.id) return s;
        const target = s.subScenes[sub];
        return {
          ...s,
          activeSubScene: sub,
          routingOrder: [...target.routingOrder],
          slots: target.slots.map(cloneSlotState),
          addAnchor: target.addAnchor ?? null,
        };
      })
    );
  };

  const handleToggleSlotBypass = (slotIndex: number) => {
    updateActiveScene((scene) => ({
      ...scene,
      isDirty: true,
      slots: scene.slots.map((sl) =>
        sl.slotIndex === slotIndex
          ? {
              ...sl,
              bypassState:
                sl.bypassState === SlotBypassState.ACTIVE
                  ? SlotBypassState.TRUE_BYPASS
                  : SlotBypassState.ACTIVE,
            }
          : sl
      ),
    }));
  };

  const handleMoveSlotOrder = (slotIndex: number, direction: -1 | 1) => {
    updateActiveScene((scene) => {
      const order = [...scene.routingOrder];
      const pos = order.indexOf(slotIndex);
      if (pos < 0) return scene;
      const targetPos = pos + direction;
      if (targetPos < 0 || targetPos >= order.length) return scene;
      const temp = order[pos];
      order[pos] = order[targetPos];
      order[targetPos] = temp;
      return { ...scene, isDirty: true, routingOrder: order };
    });
  };

  const handleReorderSlot = (fromSlotIndex: number, toSlotIndex: number) => {
    if (fromSlotIndex === toSlotIndex) return;
    updateActiveScene((scene) => {
      const order = [...scene.routingOrder];
      const fromPos = order.indexOf(fromSlotIndex);
      if (fromPos < 0) return scene;
      if (toSlotIndex < 0) {
        const [moved] = order.splice(fromPos, 1);
        order.push(moved);
        return { ...scene, isDirty: true, routingOrder: order };
      }
      const toPos = order.indexOf(toSlotIndex);
      if (toPos < 0) return scene;
      const [moved] = order.splice(fromPos, 1);
      order.splice(toPos, 0, moved);
      return { ...scene, isDirty: true, routingOrder: order };
    });
  };

  const handleMoveSlotToCoord = (
    fromSlotIndex: number,
    targetCoord: StageCellCoord,
    capacities: LaneCapacities
  ) => {
    updateActiveScene((scene) => {
      const moved = moveSlotToStageCoord(
        scene.slots,
        fromSlotIndex,
        targetCoord,
        capacities,
        scene.addAnchor ?? null
      );
      return {
        ...scene,
        isDirty: true,
        slots: moved.slots,
        routingOrder: moved.routingOrder,
        addAnchor: moved.addAnchor,
      };
    });
  };

  const handleMoveAddAnchor = (targetCoord: StageCellCoord) => {
    updateActiveScene((scene) => ({
      ...scene,
      isDirty: true,
      addAnchor: targetCoord,
    }));
  };

  const handleUpdateSlot = (slotIndex: number, patch: Partial<SlotState>) => {
    updateActiveScene((scene) => ({
      ...scene,
      isDirty: true,
      slots: scene.slots.map((sl) => (sl.slotIndex === slotIndex ? { ...sl, ...patch } : sl)),
    }));
  };

  const handleAssignNamToSlot = (
    item: NamAssetItem,
    slotIndex: number,
    targetCoord?: StageCellCoord,
    capacities?: LaneCapacities
  ) => {
    const cat = resolveCenasCategoryFromAsset(item);
    const controls = getCategoryControls(cat);
    let targetSlotIdx = slotIndex;
    updateActiveScene((scene) => {
      if (slotIndex >= scene.slots.length || slotIndex < 0) {
        const nextIdx = scene.slots.length;
        targetSlotIdx = nextIdx;
        const newSlot: SlotState = {
          ...createEmptySlot(nextIdx),
          title: item.name,
          moduleType: SlotModuleType.NAM_AMP,
          bypassState: SlotBypassState.ACTIVE,
          eqEnabled: controls.hasToneStack,
          gateEnabled: false,
          preGainDb: 0,
          namModelName: item.name,
          namFilePath: item.filePath,
          namModelWeightBadge: item.modelWeightBadge,
          dspKind: null,
          namGroupId: item.groupId,
          namGroupTitle: item.groupTitle,
          namVariantLabel: item.variantLabel,
          stagePosition: targetCoord,
          cabSpeakerLayout: item.cabSpeakerLayout,
        };
        const nextSlots = [...scene.slots, newSlot];
        const nextOrder =
          targetCoord && capacities
            ? computeRoutingOrderFromPositions(nextSlots, capacities)
            : [...scene.routingOrder, nextIdx];
        return {
          ...scene,
          isDirty: true,
          slots: nextSlots,
          routingOrder: nextOrder,
          addAnchor: null,
        };
      }
      return {
        ...scene,
        isDirty: true,
        slots: scene.slots.map((sl) =>
          sl.slotIndex === slotIndex
            ? {
                ...sl,
                title: item.name,
                moduleType: SlotModuleType.NAM_AMP,
                bypassState: SlotBypassState.ACTIVE,
                eqEnabled: controls.hasToneStack,
                gateEnabled: false,
                preGainDb: controls.hasPreGain ? sl.preGainDb : 0,
                namModelName: item.name,
                namFilePath: item.filePath,
                namModelWeightBadge: item.modelWeightBadge,
                dspKind: null,
                namGroupId: item.groupId,
                namGroupTitle: item.groupTitle,
                namVariantLabel: item.variantLabel,
                stagePosition: targetCoord ?? sl.stagePosition,
                cabSpeakerLayout: item.cabSpeakerLayout,
                dspParams: undefined,
              }
            : sl
        ),
      };
    });
    setSelectedSlotIndex(targetSlotIdx);
    switchTab(AppTab.CENAS);
    showToast(`${item.name} → #${targetSlotIdx + 1}`);
  };

  const handleAssignDspToSlot = (
    kind: DspEffectKind,
    slotIndex: number,
    targetCoord?: StageCellCoord,
    capacities?: LaneCapacities
  ) => {
    let targetSlotIdx = slotIndex;
    updateActiveScene((scene) => {
      if (slotIndex >= scene.slots.length || slotIndex < 0) {
        const nextIdx = scene.slots.length;
        targetSlotIdx = nextIdx;
        const newSlot: SlotState = {
          ...createEmptySlot(nextIdx),
          title: DSP_KIND_LABEL[kind],
          moduleType: SlotModuleType.DSP_EFFECT,
          bypassState: SlotBypassState.ACTIVE,
          dspKind: kind,
          dspParams: defaultDspEffects(),
          namModelName: null,
          namFilePath: null,
          namModelWeightBadge: null,
          namGroupId: null,
          namGroupTitle: null,
          namVariantLabel: null,
          stagePosition: targetCoord,
        };
        const nextSlots = [...scene.slots, newSlot];
        const nextOrder =
          targetCoord && capacities
            ? computeRoutingOrderFromPositions(nextSlots, capacities)
            : [...scene.routingOrder, nextIdx];
        return {
          ...scene,
          isDirty: true,
          slots: nextSlots,
          routingOrder: nextOrder,
          addAnchor: null,
        };
      }
      return {
        ...scene,
        isDirty: true,
        slots: scene.slots.map((sl) =>
          sl.slotIndex === slotIndex
            ? {
                ...sl,
                title: DSP_KIND_LABEL[kind],
                moduleType: SlotModuleType.DSP_EFFECT,
                bypassState: SlotBypassState.ACTIVE,
                dspKind: kind,
                dspParams: defaultDspEffects(),
                namModelName: null,
                namFilePath: null,
                namModelWeightBadge: null,
                namGroupId: null,
                namGroupTitle: null,
                namVariantLabel: null,
                stagePosition: targetCoord ?? sl.stagePosition,
                cabSpeakerLayout: undefined,
              }
            : sl
        ),
      };
    });
    setSelectedSlotIndex(targetSlotIdx);
  };

  const handleClearSlot = (slotIndex: number) => {
    const nextLength = Math.max(0, activeScene.slots.length - 1);
    updateActiveScene((scene) => {
      const remaining = scene.slots
        .filter((sl) => sl.slotIndex !== slotIndex)
        .map((sl, newIdx) => ({ ...sl, slotIndex: newIdx }));
      const remap = new Map<number, number>();
      let cursor = 0;
      for (const sl of scene.slots) {
        if (sl.slotIndex !== slotIndex) {
          remap.set(sl.slotIndex, cursor++);
        }
      }
      const nextOrder = scene.routingOrder
        .filter((oldIdx) => oldIdx !== slotIndex)
        .map((oldIdx) => remap.get(oldIdx))
        .filter((idx): idx is number => idx !== undefined);
      return {
        ...scene,
        isDirty: true,
        slots: remaining,
        routingOrder: nextOrder,
      };
    });
    setSelectedSlotIndex((prev) => (nextLength === 0 ? 0 : Math.min(prev, nextLength - 1)));
  };

  const handleToggleFavoriteItem = (itemId: string) => {
    setAcervoItems((prev) =>
      prev.map((it) => (it.id === itemId ? { ...it, isFavorite: !it.isFavorite } : it))
    );
  };

  const finalizeImportFiles = async (
    fileArray: File[],
    targetCat: NamCategory,
    gearType: GearType,
    slotIndex: number | null,
    distortionOverride?: GearType
  ) => {
    const imported = await importFilesToAcervo(fileArray, targetCat, gearType, distortionOverride);
    if (imported.length === 0) {
      showToast(
        strings.isEn
          ? 'No valid .nam, .wav or .zip files found.'
          : 'Nenhum arquivo .nam, .wav ou .zip válido encontrado.'
      );
      return;
    }
    setAcervoItems((prev) => [...imported, ...prev]);
    if (slotIndex !== null) {
      handleAssignNamToSlot(imported[0], slotIndex);
    } else {
      showToast(
        strings.isEn
          ? `Imported ${imported.length} capture(s) to Library.`
          : `${imported.length} captura(s) importada(s) para o Acervo.`
      );
    }
  };

  const handleImportFiles = async (
    files: FileList | File[],
    targetCat: NamCategory,
    gearType: GearType
  ) => {
    const fileArray = Array.from(files);
    if (fileArray.length === 0) return;
    const inspection = await inspectImportNeedsDistortionChoice(fileArray, targetCat, gearType);
    if (inspection.needsChoice) {
      setPendingDistortionImport({
        files: fileArray,
        targetCat,
        slotIndex: null,
        sampleName: inspection.sampleName,
      });
      return;
    }
    await finalizeImportFiles(fileArray, targetCat, gearType, null);
  };

  const handleImportFilesForSlot = async (
    files: FileList | File[],
    targetCat: NamCategory,
    gearType: GearType,
    slotIndex: number
  ) => {
    const fileArray = Array.from(files);
    if (fileArray.length === 0) return;
    const inspection = await inspectImportNeedsDistortionChoice(fileArray, targetCat, gearType);
    if (inspection.needsChoice) {
      setPendingDistortionImport({
        files: fileArray,
        targetCat,
        slotIndex,
        sampleName: inspection.sampleName,
      });
      return;
    }
    await finalizeImportFiles(fileArray, targetCat, gearType, slotIndex);
  };

  const setChannelMode = useCallback((mode: AppChannelMode) => {
    setPrefs((p) => ({ ...p, channelMode: mode }));
  }, []);

  const toggleChannelMode = useCallback(() => {
    setPrefs((p) => ({
      ...p,
      channelMode:
        p.channelMode === AppChannelMode.RELEASE ? AppChannelMode.BETA_LAB : AppChannelMode.RELEASE,
    }));
  }, []);

  const setDebugBetaPass = useCallback((enabled: boolean) => {
    if (!IS_DEBUG_BUILD) return;
    setPrefs((p) => ({ ...p, hasBetaPass: enabled }));
  }, []);

  const navItems: Array<{ tab: AppTab; label: string; icon: (active: boolean) => React.ReactNode }> = [
    {
      tab: AppTab.INICIO,
      label: strings.tabHome,
      icon: (active) => <Home className="w-5 h-5" color={active ? '#0E1318' : 'currentColor'} />,
    },
    {
      tab: AppTab.CENAS,
      label: strings.tabScenes,
      icon: (active) => <CenasNavIcon size={20} color={active ? '#0E1318' : 'currentColor'} />,
    },
    {
      tab: AppTab.ACERVO,
      label: strings.tabLibrary,
      icon: (active) => <FolderOpen className="w-5 h-5" color={active ? '#0E1318' : 'currentColor'} />,
    },
    {
      tab: AppTab.MONITOR,
      label: strings.tabMonitor,
      icon: (active) => <Activity className="w-5 h-5" color={active ? '#0E1318' : 'currentColor'} />,
    },
  ];

  const isBetaLab = prefs.channelMode === AppChannelMode.BETA_LAB;

  const navRef = useRef<HTMLElement | null>(null);
  const navButtonRefs = useRef<Array<HTMLButtonElement | null>>([]);
  const scrubStateRef = useRef<{
    pointerId: number | null;
    startY: number;
    didScrub: boolean;
  }>({ pointerId: null, startY: 0, didScrub: false });
  const [navIndicator, setNavIndicator] = useState<{
    top: number;
    left: number;
    width: number;
    height: number;
  } | null>(null);

  const syncNavIndicator = useCallback(() => {
    const idx = NAV_TAB_ORDER.indexOf(currentTab);
    const btn = navButtonRefs.current[idx];
    if (!btn) return;
    setNavIndicator({
      top: btn.offsetTop,
      left: btn.offsetLeft,
      width: btn.offsetWidth,
      height: btn.offsetHeight,
    });
  }, [currentTab]);

  useLayoutEffect(() => {
    syncNavIndicator();
  }, [syncNavIndicator, prefs.language]);

  useEffect(() => {
    const navEl = navRef.current;
    if (!navEl || typeof ResizeObserver === 'undefined') return;
    const ro = new ResizeObserver(() => syncNavIndicator());
    ro.observe(navEl);
    return () => ro.disconnect();
  }, [syncNavIndicator]);

  const resolveTabFromClientY = useCallback((clientY: number): AppTab | null => {
    let bestTab: AppTab | null = null;
    let bestDist = Number.POSITIVE_INFINITY;
    for (let i = 0; i < NAV_TAB_ORDER.length; i++) {
      const btn = navButtonRefs.current[i];
      if (!btn) continue;
      const rect = btn.getBoundingClientRect();
      if (clientY >= rect.top && clientY <= rect.bottom) {
        return NAV_TAB_ORDER[i];
      }
      const dist = clientY < rect.top ? rect.top - clientY : clientY - rect.bottom;
      if (dist < bestDist) {
        bestDist = dist;
        bestTab = NAV_TAB_ORDER[i];
      }
    }
    return bestTab;
  }, []);

  const handleNavPointerDown = (e: React.PointerEvent<HTMLElement>) => {
    scrubStateRef.current = {
      pointerId: e.pointerId,
      startY: e.clientY,
      didScrub: false,
    };
  };

  const handleNavPointerMove = (e: React.PointerEvent<HTMLElement>) => {
    const state = scrubStateRef.current;
    if (state.pointerId !== e.pointerId) return;
    if (!state.didScrub && Math.abs(e.clientY - state.startY) > 6) {
      state.didScrub = true;
      try {
        e.currentTarget.setPointerCapture(e.pointerId);
      } catch {
        // ignore
      }
    }
    if (state.didScrub) {
      const hitTab = resolveTabFromClientY(e.clientY);
      if (hitTab) {
        switchTab(hitTab);
      }
    }
  };

  const handleNavPointerUp = (e: React.PointerEvent<HTMLElement>) => {
    const state = scrubStateRef.current;
    if (state.pointerId !== e.pointerId) return;
    if (state.didScrub) {
      try {
        e.currentTarget.releasePointerCapture(e.pointerId);
      } catch {
        // ignore
      }
      window.setTimeout(() => {
        scrubStateRef.current.didScrub = false;
      }, 0);
    }
    state.pointerId = null;
  };

  return (
    <div className="h-screen w-screen overflow-hidden flex flex-col bg-[#1E242B] text-slate-100">
      {/* Top Status Strip (adapts down to 32px in compact phone landscape) */}
      <header className="h-[38px] [@media(max-height:500px)]:h-[32px] shrink-0 px-3 border-b flex items-center justify-between gap-2 bg-[#12171D] border-[#3E4C5E]">
        <div className="flex items-center gap-2 min-w-0">
          <HexBoltScrew size={9} />
          <span className="font-mono-tech text-xs font-bold tracking-[0.22em]">IONAM</span>
          <span className="hidden sm:inline-block text-[10px] font-mono-tech px-1.5 py-0.5 rounded bg-[#252D36] text-slate-300">
            CORDEX
          </span>

          {/* Single quick RELEASE / BETA LAB channel toggle pill */}
          <button
            type="button"
            onClick={toggleChannelMode}
            className={`px-2 py-0.5 rounded font-mono-tech text-[9px] font-bold border cursor-pointer transition-colors ${
              isBetaLab
                ? 'bg-[#0369A1] border-[#38BDF8] text-white hover:bg-[#0284C7]'
                : 'bg-[#242D3B] border-[#4B5B73] text-white hover:bg-[#323E50] hover:border-white'
            }`}
            title={strings.isEn ? 'Switch RELEASE / BETA LAB channel' : 'Alternar canal RELEASE / BETA LAB'}
          >
            {APP_CHANNEL_LABELS[prefs.channelMode]}
          </button>

          {isBetaLab && (
            <button
              type="button"
              onClick={() => setBetaLabOpen(true)}
              className={`px-1.5 py-0.5 rounded font-mono-tech text-[9px] font-bold border cursor-pointer ${
                prefs.hasBetaPass
                  ? 'bg-[#0369A1] border-[#38BDF8] text-white hover:bg-[#0284C7]'
                  : 'bg-[#252D36] border-[#38BDF8] text-white hover:bg-[#2E394B]'
              }`}
              title="Beta Lab & Beta Pass"
            >
              {prefs.hasBetaPass ? 'PASS ON' : 'PASS'}
            </button>
          )}

          <div className="flex items-center gap-1.5 ml-1">
            <VintageJewelLed
              active={engineRunning}
              activeColor={
                telemetry.latencyMs >= LATENCY_WARNING_THRESHOLD_MS ? '#F43F5E' : '#22FF9E'
              }
              size={8}
            />
            <span
              className={`font-mono-tech text-[10px] font-bold tnum ${
                !engineRunning
                  ? ''
                  : telemetry.latencyMs >= LATENCY_WARNING_THRESHOLD_MS
                    ? 'text-rose-400'
                    : telemetry.latencyMs > TARGET_PRESET_LATENCY_MS
                      ? 'text-slate-200'
                      : 'text-emerald-400'
              }`}
            >
              {engineRunning
                ? `${telemetry.latencyMs.toFixed(1)}ms${
                    telemetry.latencyMs >= LATENCY_WARNING_THRESHOLD_MS ? ' ⚠' : ''
                  } • ${telemetry.dspLoadPercent.toFixed(0)}%`
                : 'STANDBY'}
            </span>
          </div>
        </div>

        {/* Center Actions: Active Saved Scenes Dropdown + New Scene between IONAM and Tuner */}
        <div ref={sceneMenuRef} className="relative flex items-center gap-1.5 shrink-0">
          <button
            type="button"
            onClick={() => setSceneMenuOpen((v) => !v)}
            aria-haspopup="menu"
            aria-expanded={sceneMenuOpen}
            className={`max-w-[190px] [@media(max-width:640px)]:max-w-[120px] px-2.5 [@media(max-height:500px)]:px-2 py-1 [@media(max-height:500px)]:py-0.5 rounded-md border font-mono-tech text-[10.5px] [@media(max-height:500px)]:text-[9.5px] font-bold flex items-center gap-1.5 cursor-pointer transition-all whitespace-nowrap shrink-0 ${
              sceneMenuOpen
                ? 'bg-white text-[#0E1318] border-white'
                : 'bg-[#1B222A] border-[#475569] text-slate-100 hover:bg-[#283242] hover:border-white'
            }`}
            title={strings.savedScenes}
          >
            <Layers className="w-3.5 h-3.5 shrink-0" />
            <span className="truncate">{activeScene.name}</span>
            <span className="text-[9.5px] opacity-70 tnum shrink-0">({savedScenes.length})</span>
            <ChevronDown
              className={`w-3.5 h-3.5 shrink-0 transition-transform duration-150 ${
                sceneMenuOpen ? 'rotate-180' : ''
              }`}
            />
          </button>

          <button
            type="button"
            onClick={() => {
              setSceneMenuOpen(false);
              handleCreateNewScene();
            }}
            className="px-3 [@media(max-height:500px)]:px-2.5 py-1 [@media(max-height:500px)]:py-0.5 rounded-md border border-white bg-white text-[#0E1318] hover:bg-slate-200 font-mono-tech text-[10.5px] [@media(max-height:500px)]:text-[9.5px] font-bold flex items-center gap-1 cursor-pointer transition-all whitespace-nowrap shrink-0"
            title={strings.newSceneSub}
          >
            <Plus className="w-3.5 h-3.5 shrink-0" />
            <span>{strings.newScene.replace(/^\+\s*/, '')}</span>
          </button>

          {sceneMenuOpen && (
            <div
              role="menu"
              aria-label={strings.savedScenes}
              className="absolute top-[calc(100%+6px)] left-0 z-50 w-72 max-h-72 overflow-y-auto rounded-xl border border-[#3E4C5E] bg-[#121720] shadow-2xl p-1.5 flex flex-col gap-1"
            >
              <div className="px-2 py-1 text-[9.5px] font-mono-tech font-bold uppercase tracking-wider text-slate-400 flex items-center justify-between border-b border-[#242C3A] mb-0.5">
                <span>{strings.savedScenes}</span>
                <span className="tnum">{savedScenes.length}</span>
              </div>
              {savedScenes.map((scene) => {
                const isCurrent = scene.id === activeScene.id;
                const occupiedCount = scene.slots.filter((s) => s.namFilePath || s.dspKind).length;
                return (
                  <div
                    key={scene.id}
                    className={`rounded-lg border flex items-center justify-between gap-1 transition-colors shrink-0 ${
                      isCurrent
                        ? 'bg-white text-[#0E1318] border-white'
                        : 'bg-[#181E27] border-[#293242] text-slate-100 hover:bg-[#232C3B] hover:border-[#64748B]'
                    }`}
                  >
                    <button
                      type="button"
                      role="menuitem"
                      onClick={() => {
                        setActiveSceneId(scene.id);
                        setSceneMenuOpen(false);
                      }}
                      className="flex-1 min-w-0 px-2.5 py-1.5 flex items-center justify-between gap-2 text-left cursor-pointer"
                    >
                      <div className="min-w-0">
                        <div className="text-xs font-bold truncate">{scene.name}</div>
                        <div
                          className={`text-[9.5px] font-mono-tech truncate tnum ${
                            isCurrent ? 'text-[#334155]' : 'text-[#94A3B8]'
                          }`}
                        >
                          {occupiedCount} {strings.isEn ? 'mod' : 'mód'} · SUB {scene.activeSubScene}
                        </div>
                      </div>
                    </button>
                    {savedScenes.length > 1 && (
                      <button
                        type="button"
                        onClick={(e) => {
                          e.stopPropagation();
                          handleDeleteScene(scene.id);
                        }}
                        aria-label={strings.isEn ? `Delete ${scene.name}` : `Excluir ${scene.name}`}
                        className={`mr-1.5 p-1 rounded cursor-pointer shrink-0 transition-colors ${
                          isCurrent
                            ? 'text-[#334155] hover:text-white hover:bg-[#B91C1C]'
                            : 'text-slate-400 hover:text-white hover:bg-[#B91C1C]'
                        }`}
                        title={strings.isEn ? 'Delete Scene' : 'Excluir Cena'}
                      >
                        <Trash2 className="w-3.5 h-3.5" />
                      </button>
                    )}
                  </div>
                );
              })}
            </div>
          )}
        </div>

        <div className="flex items-center gap-1.5 shrink-0">
          <button
            type="button"
            onClick={() => {
              if (tunerOpen) {
                setTunerOpen(false);
                setTunerMonitorClean(false);
                rigEngine.setTunerCleanMonitor(false);
              } else {
                setMetronomeOpen(false);
                setSettingsOpen(false);
                setTunerOpen(true);
              }
            }}
            aria-label={strings.chromaticTuner}
            className={`px-2.5 [@media(max-height:500px)]:px-2 py-1 rounded-md border font-mono-tech text-[10.5px] font-bold flex items-center gap-1.5 cursor-pointer transition-all whitespace-nowrap shrink-0 ${
              tunerOpen
                ? 'bg-white text-[#0E1318] border-white'
                : 'bg-[#1B222A] border-[#475569] text-slate-200 hover:bg-[#283242] hover:border-white hover:text-white'
            }`}
            title={strings.chromaticTuner}
          >
            <TunerIcon size={15} color="currentColor" />
            <span className="hidden sm:inline">{strings.chromaticTuner}</span>
          </button>

          <button
            type="button"
            onClick={() => {
              if (metronomeOpen) {
                setMetronomeOpen(false);
              } else {
                setTunerOpen(false);
                setTunerMonitorClean(false);
                rigEngine.setTunerCleanMonitor(false);
                setSettingsOpen(false);
                setMetronomeOpen(true);
              }
            }}
            aria-label={strings.metronome}
            className={`px-2.5 [@media(max-height:500px)]:px-2 py-1 rounded-md border font-mono-tech text-[10.5px] font-bold flex items-center gap-1.5 cursor-pointer transition-all whitespace-nowrap shrink-0 ${
              metronomeOpen
                ? 'bg-white text-[#0E1318] border-white'
                : 'bg-[#1B222A] border-[#475569] text-slate-200 hover:bg-[#283242] hover:border-white hover:text-white'
            }`}
            title={strings.metronome}
          >
            <MetronomeIcon size={15} color="currentColor" />
            <span className="hidden sm:inline">{strings.metronome}</span>
          </button>

          <button
            type="button"
            onClick={() => {
              if (settingsOpen) {
                setSettingsOpen(false);
              } else {
                setTunerOpen(false);
                setTunerMonitorClean(false);
                rigEngine.setTunerCleanMonitor(false);
                setMetronomeOpen(false);
                setSettingsOpen(true);
              }
            }}
            aria-label={strings.settingsTitle}
            className={`p-1.5 rounded-md border cursor-pointer transition-all shrink-0 ${
              settingsOpen
                ? 'bg-white text-[#0E1318] border-white'
                : 'border-transparent hover:bg-[#283242] hover:border-[#64748B] text-slate-300 hover:text-white'
            }`}
            title={strings.settingsTitle}
          >
            <Settings className="w-4 h-4" />
          </button>
        </div>
      </header>

      {/* Main Workspace: Landscape-only Left Rail + Rack Chassis */}
      <div className="flex-1 flex overflow-hidden relative">
        {/* Landscape Left Navigation Rail with point-to-point sliding highlight & vertical swipe scrubbing */}
        <nav
          ref={navRef}
          onPointerDown={handleNavPointerDown}
          onPointerMove={handleNavPointerMove}
          onPointerUp={handleNavPointerUp}
          onPointerCancel={handleNavPointerUp}
          className="relative w-[72px] [@media(max-height:500px)]:w-[58px] [@media(max-width:920px)]:w-[58px] shrink-0 border-r flex flex-col items-center py-3 [@media(max-height:500px)]:py-1 gap-2 [@media(max-height:500px)]:gap-0.5 overflow-y-auto overflow-x-hidden touch-none select-none bg-[#161B21] border-[#3E4C5E]"
        >
          {navIndicator && (
            <div
              aria-hidden="true"
              className="pointer-events-none absolute top-0 left-0 rounded-xl bg-white border border-white transition-[transform,width,height] duration-200 ease-[cubic-bezier(0.22,1,0.36,1)] will-change-transform z-0"
              style={{
                width: navIndicator.width,
                height: navIndicator.height,
                transform: `translate3d(${navIndicator.left}px, ${navIndicator.top}px, 0)`,
              }}
            />
          )}
          {navItems.map((item, idx) => {
            const active = currentTab === item.tab;
            return (
              <button
                key={item.tab}
                ref={(el) => {
                  navButtonRefs.current[idx] = el;
                }}
                type="button"
                aria-current={active ? 'page' : undefined}
                onClick={() => {
                  if (scrubStateRef.current.didScrub) return;
                  switchTab(item.tab);
                }}
                className={`relative z-10 w-14 [@media(max-height:500px)]:w-12 [@media(max-width:920px)]:w-12 py-2 [@media(max-height:500px)]:py-1 shrink-0 rounded-xl flex flex-col items-center justify-center gap-1 [@media(max-height:500px)]:gap-0.5 transition-colors cursor-pointer ${
                  active
                    ? 'text-[#0E1318] border border-transparent'
                    : 'text-slate-400 border border-transparent hover:text-white hover:bg-[#1F2733] hover:border-[#475569]'
                }`}
              >
                {item.icon(active)}
                <span className="font-mono-tech text-[9px] [@media(max-height:500px)]:text-[8px] font-bold tracking-wider">{item.label}</span>
              </button>
            );
          })}
        </nav>

        {/* Left Hardware Rack Rail (hidden on compact phone screens to maximize stage width) */}
        <div className="hidden lg:flex [@media(max-height:500px)]:hidden w-3.5 shrink-0 flex-col justify-between items-center py-3 border-r bg-[#161B21] border-slate-800">
          <HexBoltScrew size={8} />
          <HexBoltScrew size={8} />
          <HexBoltScrew size={8} />
        </div>

        {/* Screen Content */}
        <main className="flex-1 overflow-hidden relative flex justify-center">
          <div
            key={currentTab}
            className={`h-full w-full ${
              tabTransitionDir === 'down' ? 'cordex-tab-enter-down' : 'cordex-tab-enter-up'
            }`}
          >
            {currentTab === AppTab.INICIO && (
              <InicioScreen
                strings={strings}
                engineRunning={engineRunning}
                audioInputSourceMode={prefs.audioInputSourceMode}
                activeInputLabel={activeInputLabel}
                activeOutputLabel={activeOutputLabel}
                inputRoute={prefs.inputRoute}
                outputRoute={prefs.outputRoute}
                activeScene={activeScene}
                telemetry={telemetry}
                onToggleEngine={handleToggleEngine}
                onChangeInputSourceMode={handleChangeInputSourceMode}
                onChangeInputRoute={handleChangeInputRoute}
                onChangeOutputRoute={handleChangeOutputRoute}
                onUpdateMasterIo={(patch: Partial<MasterIoState>) =>
                  updateActiveScene((s) => ({
                    ...s,
                    isDirty: true,
                    masterIo: { ...s.masterIo, ...patch },
                  }))
                }
              />
            )}

            {currentTab === AppTab.CENAS && (
              <CenasScreen
                strings={strings}
                activeScene={activeScene}
                savedScenes={savedScenes}
                selectedSlotIndex={selectedSlotIndex}
                acervoItems={acervoItems}
                engineRunning={engineRunning}
                telemetry={telemetry}
                ecoModeEnabled={prefs.ecoModeEnabled}
                onToggleEcoMode={(enabled) => setPrefs((p) => ({ ...p, ecoModeEnabled: enabled }))}
                onSelectSlot={setSelectedSlotIndex}
                onRenameScene={handleRenameScene}
                onDeleteScene={handleDeleteScene}
                onSaveScene={handleSaveScene}
                onSelectSubScene={handleSelectSubScene}
                onUpdateMasterIo={(patch: Partial<MasterIoState>) =>
                  updateActiveScene((s) => ({
                    ...s,
                    isDirty: true,
                    masterIo: { ...s.masterIo, ...patch },
                  }))
                }
                onApplyTemplateSlots={(slots, templateLabel) => {
                  updateActiveScene((s) => ({
                    ...s,
                    isDirty: true,
                    slots,
                    routingOrder: slots.map((_, idx) => idx),
                  }));
                  showToast(
                    strings.isEn
                      ? `Template ${templateLabel} loaded`
                      : `Template ${templateLabel} aplicado`
                  );
                }}
                onToggleSlotBypass={handleToggleSlotBypass}
                onMoveSlotOrder={handleMoveSlotOrder}
                onReorderSlot={handleReorderSlot}
                onMoveSlotToCoord={handleMoveSlotToCoord}
                onMoveAddAnchor={handleMoveAddAnchor}
                onUpdateSlot={handleUpdateSlot}
                onAssignNamToSlot={handleAssignNamToSlot}
                onAssignDspToSlot={handleAssignDspToSlot}
                onClearSlot={handleClearSlot}
                onToggleFavoriteItem={handleToggleFavoriteItem}
                onUpdateDsp={(slotIndex: number, patch: Partial<DspEffectsState>) =>
                  updateActiveScene((s) => ({
                    ...s,
                    isDirty: true,
                    slots: s.slots.map((sl) =>
                      sl.slotIndex === slotIndex
                        ? {
                            ...sl,
                            dspParams: {
                              ...resolveSlotDspParams(sl, s.dspEffects),
                              ...patch,
                            },
                          }
                        : sl
                    ),
                  }))
                }
                onUpdateCompressor={(slotIndex: number, params: CompressorParams, profile: CompressorProfile) =>
                  updateActiveScene((s) => ({
                    ...s,
                    isDirty: true,
                    slots: s.slots.map((sl) =>
                      sl.slotIndex === slotIndex
                        ? {
                            ...sl,
                            dspParams: {
                              ...resolveSlotDspParams(sl, s.dspEffects),
                              compressor: { ...params },
                              compressorProfile: profile,
                            },
                          }
                        : sl
                    ),
                  }))
                }
                onImportFilesForSlot={handleImportFilesForSlot}
              />
            )}

            {currentTab === AppTab.ACERVO && (
              <AcervoScreen
                strings={strings}
                items={acervoItems}
                slotCount={activeScene.slots.length}
                selectedCategory={selectedCategory}
                searchQuery={searchQuery}
                onChangeCategory={setSelectedCategory}
                onChangeSearch={setSearchQuery}
                onImportFiles={handleImportFiles}
                onAssignToSlot={handleAssignNamToSlot}
                onToggleFavorite={handleToggleFavoriteItem}
                onDeleteGroup={(ids) => {
                  const idSet = new Set(ids);
                  setAcervoItems((prev) => prev.filter((it) => !idSet.has(it.id)));
                }}
              />
            )}

            {currentTab === AppTab.MONITOR && (
              <MonitorScreen
                isEn={strings.isEn}
                engineRunning={engineRunning}
                telemetry={telemetry}
                slots={activeScene.slots}
                routingOrder={activeScene.routingOrder}
                acervoItems={acervoItems}
              />
            )}
          </div>

          {/* Toast Status Message anchored in top bar center so stage cards are never covered */}
          {statusMessage && (
            <div className="fixed top-1 left-1/2 -translate-x-1/2 z-50 px-3 py-1 rounded-md bg-[#12171D] border border-[#94A3B8] text-[11px] font-mono-tech text-white shadow-xl pointer-events-none whitespace-nowrap">
              {statusMessage}
            </div>
          )}
        </main>

        {/* Right Hardware Rack Rail (hidden on compact phone screens to maximize stage width) */}
        <div className="hidden lg:flex [@media(max-height:500px)]:hidden w-3.5 shrink-0 flex-col justify-between items-center py-3 border-l bg-[#161B21] border-slate-800">
          <HexBoltScrew size={8} />
          <HexBoltScrew size={8} />
          <HexBoltScrew size={8} />
        </div>
      </div>

      {/* Tuner & Metronome Modals */}
      <TunerSheet
        isOpen={tunerOpen}
        isEn={strings.isEn}
        monitorClean={tunerMonitorClean}
        onToggleMonitorClean={(en) => {
          setTunerMonitorClean(en);
          rigEngine.setTunerCleanMonitor(en);
        }}
        onClose={() => {
          setTunerOpen(false);
          setTunerMonitorClean(false);
          rigEngine.setTunerCleanMonitor(false);
        }}
      />

      <MetronomeSheet
        isOpen={metronomeOpen}
        isEn={strings.isEn}
        onClose={() => setMetronomeOpen(false)}
      />

      {/* Beta Lab & Channel Modal */}
      {betaLabOpen && (
        <BetaLabModal
          channelMode={prefs.channelMode}
          hasBetaPass={prefs.hasBetaPass}
          isDebugBuild={IS_DEBUG_BUILD}
          isEn={strings.isEn}
          onSetChannelMode={setChannelMode}
          onSetDebugBetaPass={setDebugBetaPass}
          onClose={() => setBetaLabOpen(false)}
        />
      )}

      {pendingDistortionImport && (
        <DistortionChoiceModal
          isEn={strings.isEn}
          sampleName={pendingDistortionImport.sampleName}
          onSelect={(chosenGear) => {
            const pending = pendingDistortionImport;
            setPendingDistortionImport(null);
            void finalizeImportFiles(
              pending.files,
              pending.targetCat,
              GearType.UNKNOWN,
              pending.slotIndex,
              chosenGear
            );
          }}
          onCancel={() => setPendingDistortionImport(null)}
        />
      )}

      {/* Settings Modal — Landscape 2-col zero-scroll */}
      {settingsOpen && (
        <div
          className="fixed top-[38px] [@media(max-height:500px)]:top-[32px] inset-x-0 bottom-0 z-50 flex items-center justify-center bg-[#06080B]/70 backdrop-blur-[2px] p-3 [@media(max-height:500px)]:p-2"
          onClick={() => setSettingsOpen(false)}
        >
          <div
            onClick={(e) => e.stopPropagation()}
            className="w-full max-w-2xl max-h-[94vh] rounded-xl border shadow-2xl overflow-hidden flex flex-col bg-[#1A2028] border-[#5A6B7E] text-slate-100"
          >
            <div className="flex items-center justify-between px-4 py-2.5 [@media(max-height:500px)]:py-1.5 border-b bg-[#12171D] border-slate-700 shrink-0">
              <span className="font-mono-tech text-xs font-bold tracking-wider">{strings.settingsTitle}</span>
              <button type="button" onClick={() => setSettingsOpen(false)} className="cursor-pointer">
                <X className="w-4 h-4" />
              </button>
            </div>

            <div className="p-3.5 [@media(max-height:500px)]:p-2.5 grid grid-cols-2 gap-3 text-xs overflow-y-auto min-h-0">
              {/* Left col: Canal + Idioma */}
              <div className="flex flex-col gap-3">
                <div className="flex flex-col gap-1.5">
                  <div className="flex items-center justify-between">
                    <span className="font-mono-tech text-[10px] font-bold uppercase text-[#94A3B8]">
                      {strings.isEn ? 'APP CHANNEL / VERSION' : 'CANAL / VERSÃO DO APP'}
                    </span>
                    <button
                      type="button"
                      onClick={() => {
                        setSettingsOpen(false);
                        setBetaLabOpen(true);
                      }}
                      className="font-mono-tech text-[10px] font-bold text-sky-300 cursor-pointer hover:underline"
                    >
                      {strings.isEn ? 'OPEN LAB ▸' : 'ABRIR LAB ▸'}
                    </button>
                  </div>
                  <div className="grid grid-cols-2 gap-2">
                    {([AppChannelMode.RELEASE, AppChannelMode.BETA_LAB] as const).map((mode) => {
                      const sel = prefs.channelMode === mode;
                      const isBeta = mode === AppChannelMode.BETA_LAB;
                      return (
                        <button
                          key={mode}
                          type="button"
                          onClick={() => setChannelMode(mode)}
                          className={`py-2 px-3 rounded-lg font-mono-tech font-bold border cursor-pointer transition-all ${
                            sel
                              ? isBeta
                                ? 'bg-[#0369A1] border-[#38BDF8] text-white'
                                : 'bg-white border-white text-[#0E1318]'
                              : 'bg-[#252D36] border-slate-700 text-slate-300 hover:bg-[#323E50] hover:border-white hover:text-white'
                          }`}
                        >
                          {APP_CHANNEL_LABELS[mode]}
                        </button>
                      );
                    })}
                  </div>
                </div>

                <div className="flex flex-col gap-1.5">
                  <span className="font-mono-tech text-[10px] font-bold uppercase text-[#94A3B8]">
                    {strings.isEn ? 'LANGUAGE' : 'IDIOMA'}
                  </span>
                  <div className="grid grid-cols-3 gap-2">
                    {[
                      { id: AppLanguage.SYSTEM, label: 'AUTO' },
                      { id: AppLanguage.PT_BR, label: 'PT-BR' },
                      { id: AppLanguage.EN_US, label: 'EN-US' },
                    ].map((opt) => (
                      <button
                        key={opt.id}
                        type="button"
                        onClick={() => setPrefs((p) => ({ ...p, language: opt.id }))}
                        className={`py-1.5 rounded font-mono-tech font-bold border cursor-pointer transition-all ${
                          prefs.language === opt.id
                            ? 'bg-white text-[#0E1318] border-white'
                            : 'bg-[#252D36] border-slate-700 text-slate-300 hover:bg-[#323E50] hover:border-white hover:text-white'
                        }`}
                      >
                        {opt.label}
                      </button>
                    ))}
                  </div>
                </div>
              </div>

              {/* Right col: Audio Performance */}
              <div className="flex flex-col gap-2.5 justify-between rounded-lg border border-[#334155] bg-[#12171D] p-3">
                <span className="font-mono-tech text-[10px] font-bold uppercase text-[#94A3B8]">
                  {strings.isEn ? 'DSP PERFORMANCE' : 'DESEMPENHO DSP'}
                </span>
                <label className="flex items-center justify-between gap-2 cursor-pointer">
                  <span className="font-bold text-[11px]">Eco Mode (2x → 1x Oversampling)</span>
                  <input
                    type="checkbox"
                    checked={prefs.ecoModeEnabled}
                    onChange={(e) => setPrefs((p) => ({ ...p, ecoModeEnabled: e.target.checked }))}
                    className="accent-white w-4 h-4 shrink-0"
                  />
                </label>
                <label className="flex items-center justify-between gap-2 cursor-pointer">
                  <span className="font-bold text-[11px]">Auto Eco Protection (&gt;82% DSP)</span>
                  <input
                    type="checkbox"
                    checked={prefs.autoEcoProtection}
                    onChange={(e) => setPrefs((p) => ({ ...p, autoEcoProtection: e.target.checked }))}
                    className="accent-white w-4 h-4 shrink-0"
                  />
                </label>
              </div>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
export default App;
