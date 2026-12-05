import { AppLanguage } from '../model/rigModels';

export interface CordexStrings {
  isEn: boolean;
  tabHome: string;
  tabScenes: string;
  tabLibrary: string;
  tabMonitor: string;
  newScene: string;
  newSceneSub: string;
  neuralLibrary: string;
  chromaticTuner: string;
  metronome: string;
  quickShortcuts: string;
  savedScenes: string;
  emptySlotTitle: string;
  emptySlotHint: string;
  selectTypeStep: string;
  fullRigs: string;
  swapLabel: string;
  removeLabel: string;
  folderLabel: string;
  importLabel: string;
  settingsTitle: string;
  closeLabel: string;
  chainHeaderTitle: string;
  chainHeaderTip: string;
  chainHeaderFull: string;
  importNamIrDsp: string;
  backLabel: string;
  presetTargetLabel: string;
  highLatencyTitle: string;
  highLatencyBody: string;
}

export function isEnglishLocale(language: AppLanguage): boolean {
  if (language === AppLanguage.EN_US) return true;
  if (language === AppLanguage.PT_BR) return false;
  const navLang = typeof navigator !== 'undefined' ? navigator.language : 'pt-BR';
  return !navLang.toLowerCase().startsWith('pt');
}

export function resolveCordexStrings(language: AppLanguage): CordexStrings {
  const isEn = isEnglishLocale(language);
  if (isEn) {
    return {
      isEn: true,
      tabHome: 'HOME',
      tabScenes: 'SCENES',
      tabLibrary: 'LIBRARY',
      tabMonitor: 'MONITOR',
      newScene: '+ New Scene',
      newSceneSub: 'Free chain • ≤ 20ms',
      neuralLibrary: 'Neural Library',
      chromaticTuner: 'Tuner',
      metronome: 'Metronome',
      quickShortcuts: 'QUICK ACCESS',
      savedScenes: 'MY SAVED SCENES',
      emptySlotTitle: 'Empty Chain',
      emptySlotHint: 'Tap + Add to insert a module',
      selectTypeStep: '1/3 SELECT TYPE',
      fullRigs: 'Full Rigs',
      swapLabel: 'SWAP',
      removeLabel: 'REMOVE',
      folderLabel: 'Folder',
      importLabel: 'Import',
      settingsTitle: 'SETTINGS • IONAM',
      closeLabel: 'CLOSE',
      chainHeaderTitle: 'SCENE CHAIN • FREE',
      chainHeaderTip: 'Pedals → Amp → Cab/IR → DSP • Target ≤ 20ms',
      chainHeaderFull: 'SCENE CHAIN • FREE ORDER (Pedals → Amp → Cab/IR → DSP • Target ≤ 20ms)',
      importNamIrDsp: '+ Add NAM / IR / DSP',
      backLabel: '← Back',
      presetTargetLabel: 'TARGET ≤ 20ms',
      highLatencyTitle: 'HIGH LATENCY DETECTED (≥ 30ms)',
      highLatencyBody: 'Perceptible timing delay on pick attack. Bypass modules or enable Eco Mode to return below 20–30ms.',
    };
  }
  return {
    isEn: false,
    tabHome: 'INÍCIO',
    tabScenes: 'CENAS',
    tabLibrary: 'ACERVO',
    tabMonitor: 'MONITOR',
    newScene: '+ Nova Cena',
    newSceneSub: 'Cadeia livre • ≤ 20ms',
    neuralLibrary: 'Acervo Neural',
    chromaticTuner: 'Afinador',
    metronome: 'Metrônomo',
    quickShortcuts: 'ACESSO RÁPIDO',
    savedScenes: 'MINHAS CENAS SALVAS',
    emptySlotTitle: 'Cadeia Vazia',
    emptySlotHint: 'Toque em + Adicionar para montar',
    selectTypeStep: '1/3 ESCOLHER TIPO',
    fullRigs: 'Rigs Completos',
    swapLabel: 'TROCAR',
    removeLabel: 'REMOVER',
    folderLabel: 'Diretório',
    importLabel: 'Importar',
    settingsTitle: 'CONFIGURAÇÕES • IONAM',
    closeLabel: 'FECHAR',
    chainHeaderTitle: 'CADEIA DA CENA • LIVRE',
    chainHeaderTip: 'Pedais → Amp → Cab/IR → DSP • Meta ≤ 20ms',
    chainHeaderFull: 'CADEIA DA CENA • ORDEM LIVRE (Pedais → Amp → Cab/IR → DSP • Meta ≤ 20ms)',
    importNamIrDsp: '+ Adicionar NAM / IR / DSP',
    backLabel: '← Voltar',
    presetTargetLabel: 'META ≤ 20ms',
    highLatencyTitle: 'LATÊNCIA ALTA DETECTADA (≥ 30ms)',
    highLatencyBody: 'Atraso perceptível na palhetada. Faça bypass em módulos ou ative o Eco Mode para voltar abaixo de 20–30ms.',
  };
}
