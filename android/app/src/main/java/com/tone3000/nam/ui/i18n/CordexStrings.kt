package com.tone3000.nam.ui.i18n

import com.tone3000.nam.model.AppLanguage
import java.util.Locale

data class CordexStrings(
    val tabHome: String,
    val tabScenes: String,
    val tabLibrary: String,
    val tabMonitor: String,
    val newScene: String,
    val newSceneSub: String,
    val neuralLibrary: String,
    val chromaticTuner: String,
    val metronome: String,
    val quickShortcuts: String,
    val savedScenes: String,
    val emptySlotTitle: String,
    val emptySlotHint: String,
    val selectTypeStep: String,
    val fullRigs: String,
    val swapLabel: String,
    val removeLabel: String,
    val folderLabel: String,
    val importLabel: String,
    val settingsTitle: String,
    val closeLabel: String,
    val chainHeaderTitle: String,
    val chainHeaderTip: String,
    val chainHeaderFull: String,
    val importNamIrDsp: String,
    val backLabel: String,
    val presetTargetLabel: String,
    val highLatencyTitle: String,
    val highLatencyBody: String
)

fun resolveCordexStrings(language: AppLanguage): CordexStrings {
    val isEn = when (language) {
        AppLanguage.EN_US -> true
        AppLanguage.PT_BR -> false
        AppLanguage.SYSTEM -> !Locale.getDefault().language.equals("pt", ignoreCase = true)
    }
    return if (isEn) {
        CordexStrings(
            tabHome = "HOME",
            tabScenes = "SCENES",
            tabLibrary = "LIBRARY",
            tabMonitor = "MONITOR",
            newScene = "+ New Scene",
            newSceneSub = "Free chain • Target ≤ 20ms",
            neuralLibrary = "Neural Library",
            chromaticTuner = "Tuner",
            metronome = "Metronome",
            quickShortcuts = "QUICK ACCESS",
            savedScenes = "MY SAVED SCENES",
            emptySlotTitle = "Empty",
            emptySlotHint = "Tap to load",
            selectTypeStep = "1/3 SELECT TYPE",
            fullRigs = "Full Rigs",
            swapLabel = "SWAP",
            removeLabel = "CLEAR",
            folderLabel = "Folder",
            importLabel = "Import",
            settingsTitle = "SETTINGS • IONAM",
            closeLabel = "CLOSE",
            chainHeaderTitle = "SCENE CHAIN • FREE ORDER",
            chainHeaderTip = "Tip: Pedals → Amp / Head → Cab / IR → DSP • Target ≤ 20ms",
            chainHeaderFull = "SCENE CHAIN • FREE ORDER (Target ≤ 20ms • Alert ≥ 30ms)",
            importNamIrDsp = "+ Import NAM / IR / DSP",
            backLabel = "← Back",
            presetTargetLabel = "TARGET ≤ 20ms",
            highLatencyTitle = "HIGH LATENCY DETECTED",
            highLatencyBody = "Perceptible rhythmic lag (≥ 30 ms). Remove heavy modules or enable ECO."
        )
    } else {
        CordexStrings(
            tabHome = "INÍCIO",
            tabScenes = "CENAS",
            tabLibrary = "ACERVO",
            tabMonitor = "MONITOR",
            newScene = "+ Nova Cena",
            newSceneSub = "Cadeia livre • Meta ≤ 20ms",
            neuralLibrary = "Acervo Neural",
            chromaticTuner = "Afinador",
            metronome = "Metrônomo",
            quickShortcuts = "ACESSO RÁPIDO",
            savedScenes = "MINHAS CENAS SALVAS",
            emptySlotTitle = "Vazio",
            emptySlotHint = "Toque para carregar",
            selectTypeStep = "1/3 ESCOLHER TIPO",
            fullRigs = "Rigs Completos",
            swapLabel = "TROCAR",
            removeLabel = "REMOVER",
            folderLabel = "Diretório",
            importLabel = "Importar",
            settingsTitle = "CONFIGURAÇÕES • IONAM",
            closeLabel = "FECHAR",
            chainHeaderTitle = "CADEIA DA CENA • ORDEM LIVRE",
            chainHeaderTip = "Sugestão: Pedais → Amp / Head → Cab / IR → DSP • Meta ≤ 20ms",
            chainHeaderFull = "CADEIA DA CENA • ORDEM LIVRE (Meta ≤ 20ms • Alerta ≥ 30ms)",
            importNamIrDsp = "+ Importar NAM / IR / DSP",
            backLabel = "← Voltar",
            presetTargetLabel = "META ≤ 20ms",
            highLatencyTitle = "LATÊNCIA ALTA DETECTADA",
            highLatencyBody = "Atraso perceptível na execução (≥ 30 ms). Reduza módulos pesados ou ative ECO."
        )
    }
}
