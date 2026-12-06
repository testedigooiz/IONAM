package com.tone3000.nam.viewmodel

import android.app.Application
import android.content.Context
import android.content.pm.ApplicationInfo
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tone3000.nam.NativeRigBridge
import com.tone3000.nam.data.RigStorage
import com.tone3000.nam.model.AppChannelMode
import com.tone3000.nam.model.AppLanguage
import com.tone3000.nam.model.AppTab
import com.tone3000.nam.model.AudioWaveformSnapshot
import com.tone3000.nam.model.AudioInputSourceMode
import com.tone3000.nam.model.ChainNode
import com.tone3000.nam.model.ChorusParams
import com.tone3000.nam.model.GearType
import com.tone3000.nam.model.CompressorParams
import com.tone3000.nam.model.CompressorProfile
import com.tone3000.nam.model.DelayParams
import com.tone3000.nam.model.DspEffectKind
import com.tone3000.nam.model.DspEffectsState
import com.tone3000.nam.model.InputRouteMode
import com.tone3000.nam.model.KnobIndex
import com.tone3000.nam.model.MAX_NATIVE_SLOTS
import com.tone3000.nam.model.NODE_DSP_CHORUS_ID
import com.tone3000.nam.model.NODE_DSP_COMPRESSOR_ID
import com.tone3000.nam.model.NODE_DSP_DELAY_ID
import com.tone3000.nam.model.NODE_DSP_OCTAVER_ID
import com.tone3000.nam.model.NODE_DSP_REVERB_ID
import com.tone3000.nam.model.NODE_DSP_WHAMMY_ID
import com.tone3000.nam.model.MasterIoState
import com.tone3000.nam.model.NamAssetItem
import com.tone3000.nam.model.NamCategory
import com.tone3000.nam.model.OctaverParams
import com.tone3000.nam.model.OutputRouteMode
import com.tone3000.nam.model.PendingDistortionImport
import com.tone3000.nam.model.ReverbParams
import com.tone3000.nam.model.RigScene
import com.tone3000.nam.model.RigUiState
import com.tone3000.nam.model.RouteChangePolicy
import com.tone3000.nam.model.RouteTarget
import com.tone3000.nam.model.SlotBypassState
import com.tone3000.nam.model.SlotModuleType
import com.tone3000.nam.model.SlotState
import com.tone3000.nam.model.StageCellCoord
import com.tone3000.nam.model.SubSceneState
import com.tone3000.nam.model.TelemetrySnapshot
import com.tone3000.nam.model.WhammyMode
import com.tone3000.nam.model.WhammyParams
import com.tone3000.nam.service.CordexAudioService
import com.tone3000.nam.ui.screens.cenas.CenasCategory
import com.tone3000.nam.ui.screens.cenas.StageLaneCapacities
import com.tone3000.nam.ui.screens.cenas.buildStageLanes
import com.tone3000.nam.ui.screens.cenas.moveSlotToStagePosition as moveSlotToStagePositionInLayout
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.UUID

class RigViewModel(application: Application) : AndroidViewModel(application) {

    private val storage = RigStorage(application)
    private val telemetryScratch = FloatArray(NativeRigBridge.TELEMETRY_SIZE)
    private val scopeInputScratch = FloatArray(NativeRigBridge.SCOPE_SIZE)
    private val scopeOutputScratch = FloatArray(NativeRigBridge.SCOPE_SIZE)

    private val _uiState = MutableStateFlow(RigUiState())
    val uiState: StateFlow<RigUiState> = _uiState.asStateFlow()

    private val _telemetry = MutableStateFlow(TelemetrySnapshot.silence())
    val telemetry: StateFlow<TelemetrySnapshot> = _telemetry.asStateFlow()

    private val _waveform = MutableStateFlow(AudioWaveformSnapshot.silence())
    val waveform: StateFlow<AudioWaveformSnapshot> = _waveform.asStateFlow()

    private var wasEngineRunningBeforeTuner: Boolean = false
    private val audioManager: AudioManager? =
        application.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private val audioDeviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
            handleAudioDeviceHotplug()
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
            handleAudioDeviceHotplug()
        }
    }

    private val isDebugBuild: Boolean =
        (application.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0

    init {
        val p = prefs()
        val savedChannelMode = AppChannelMode.entries.firstOrNull { it.name == p.getString("channel_mode", null) }
            ?: AppChannelMode.RELEASE
        val savedBetaPass = if (isDebugBuild) p.getBoolean("debug_beta_pass", false) else false
        val savedLang = AppLanguage.entries.firstOrNull { it.name == p.getString("app_language", null) }
            ?: AppLanguage.SYSTEM
        val savedKeepLiveBg = p.getBoolean("keep_live_bg", true)
        val savedRoutePolicy = RouteChangePolicy.entries.firstOrNull { it.name == p.getString("route_policy", null) }
            ?: RouteChangePolicy.REOPEN
        val savedSafeStandby = p.getBoolean("safe_start_standby", true)
        val savedInputRoute = InputRouteMode.entries.firstOrNull { it.name == p.getString("input_route", null) }
            ?: InputRouteMode.AUTO
        val savedOutputRoute = OutputRouteMode.entries.firstOrNull { it.name == p.getString("output_route", null) }
            ?: OutputRouteMode.AUTO
        val savedInputSourceMode = AudioInputSourceMode.entries.firstOrNull {
            it.name == p.getString("audio_input_source", null)
        } ?: AudioInputSourceMode.TEST_RIFF

        val savedScenes = storage.loadScenes()
        val acervo = storage.loadAcervo()
        val initialScene = savedScenes.firstOrNull() ?: RigScene(name = "Studio Clean")
        val savedEcoMode = p.getBoolean("eco_mode_enabled", false)
        val masterIoPreferenceKey = "mixer_input_gain_db"
        val hasSavedMasterIo = p.contains(masterIoPreferenceKey)
        val savedMasterIo = if (hasSavedMasterIo) {
            MasterIoState(
                inputGainDb = p.getFloat("mixer_input_gain_db", 0.0f),
                outputGainDb = p.getFloat("mixer_output_gain_db", 0.0f),
                inputEqEnabled = p.getBoolean("mixer_input_eq_enabled", true),
                lowDb = p.getFloat("mixer_low_db", 0.0f),
                midDb = p.getFloat("mixer_mid_db", 0.0f),
                highDb = p.getFloat("mixer_high_db", 0.0f),
                inputGateEnabled = p.getBoolean("mixer_input_gate_enabled", false),
                inputGateThresholdDb = p.getFloat("mixer_input_gate_threshold_db", -55.0f)
            )
        } else {
            initialScene.masterIo.also(::saveMasterIoPreferences)
        }
        val resolvedInitialScene = initialScene.copy(masterIo = savedMasterIo)

        _uiState.update {
            it.copy(
                channelMode = savedChannelMode,
                hasBetaPass = savedBetaPass,
                isDebugBuild = isDebugBuild,
                language = savedLang,
                keepLiveInBackground = savedKeepLiveBg,
                routeChangePolicy = savedRoutePolicy,
                safeStartInStandby = savedSafeStandby,
                inputRoute = savedInputRoute,
                outputRoute = savedOutputRoute,
                audioInputSourceMode = savedInputSourceMode,
                chainNodes = resolvedInitialScene.chainNodes,
                engineRunning = false, // Mandatory safe STANDBY startup
                tunerActive = false,
                tunerMonitorClean = false,
                ecoModeEnabled = savedEcoMode,
                masterIo = savedMasterIo,
                activeScene = resolvedInitialScene,
                savedScenes = savedScenes,
                acervoItems = acervo
            )
        }

        if (NativeRigBridge.isNativeAvailable()) {
            NativeRigBridge.prepare(48000.0f, 1024)
            NativeRigBridge.setTunerMode(false, false)
            NativeRigBridge.setRunning(false) // Never start audio capture on app launch
            NativeRigBridge.setTestRiffEnabled(savedInputSourceMode == AudioInputSourceMode.TEST_RIFF)
            pushSceneToNative(resolvedInitialScene)
        }

        resolveAndApplyAudioDevices()
        audioManager?.registerAudioDeviceCallback(audioDeviceCallback, Handler(Looper.getMainLooper()))
        startTelemetryPolling()
    }

    private fun handleAudioDeviceHotplug() {
        val state = _uiState.value
        if (state.engineRunning && state.routeChangePolicy == RouteChangePolicy.STANDBY) {
            toggleEngineRunning()
        }
        resolveAndApplyAudioDevices()
    }

    private fun startTelemetryPolling() {
        viewModelScope.launch {
            var highLoadTicks = 0
            var scopeWasRunning = false
            while (isActive) {
                val state = _uiState.value
                val shouldPoll = (state.engineRunning || state.tunerActive) && NativeRigBridge.isNativeAvailable()
                val snap = if (shouldPoll) {
                    NativeRigBridge.readTelemetry(telemetryScratch)
                } else {
                    TelemetrySnapshot.silence()
                }
                _telemetry.value = snap

                if (state.engineRunning && NativeRigBridge.isNativeAvailable()) {
                    if (NativeRigBridge.getScopeSamples(scopeInputScratch, scopeOutputScratch)) {
                        _waveform.value = AudioWaveformSnapshot(
                            input = scopeInputScratch.copyOf(),
                            output = scopeOutputScratch.copyOf()
                        )
                    } else {
                        _waveform.value = AudioWaveformSnapshot.silence()
                    }
                    scopeWasRunning = true
                } else if (scopeWasRunning) {
                    _waveform.value = AudioWaveformSnapshot.silence()
                    scopeWasRunning = false
                }

                // Optional auto-eco protection: if DSP load stays > 80% for ~0.5s, drop slimmable to Lite (0.5f)
                if (state.engineRunning && state.autoEcoProtection && !state.ecoModeEnabled && snap.dspLoadPercent > 80.0f) {
                    highLoadTicks++
                    if (highLoadTicks >= 20) {
                        highLoadTicks = 0
                        setGlobalEcoMode(true)
                    }
                } else {
                    highLoadTicks = 0
                }
                delay(25L) // ~40 Hz real atomic polling, zero fake animation
            }
        }
    }

    fun setGlobalEcoMode(enabled: Boolean) {
        val targetSize = if (enabled) 0.5f else 1.0f
        savePrefBoolean("eco_mode_enabled", enabled)
        val updatedSlots = _uiState.value.activeScene.slots.map { it.copy(slimmableSize = targetSize) }
        _uiState.update {
            it.copy(
                ecoModeEnabled = enabled,
                activeScene = it.activeScene.copy(slots = updatedSlots),
                statusMessage = if (enabled) "Modo Lite/Eco (0.5) ativado" else "Modo Full (1.0) ativado"
            )
        }
        if (NativeRigBridge.isNativeAvailable()) {
            viewModelScope.launch(Dispatchers.IO) {
                NativeRigBridge.setGlobalSlimmableSize(targetSize)
            }
        }
    }

    fun setAutoEcoProtection(enabled: Boolean) {
        _uiState.update { it.copy(autoEcoProtection = enabled) }
        applyAdaptivePolicy()
    }

    fun resolveNativeNamSlot(slotIndex: Int): Int = slotIndex.coerceIn(0, MAX_NATIVE_SLOTS - 1)

    fun setSlotSlimmableSize(slotIndex: Int, size: Float) {
        val currentSlots = _uiState.value.activeScene.slots
        if (slotIndex !in currentSlots.indices) return
        val clamped = size.coerceIn(0.0f, 1.0f)
        val slots = currentSlots.toMutableList()
        slots[slotIndex] = slots[slotIndex].copy(slimmableSize = clamped)
        _uiState.update { it.copy(activeScene = it.activeScene.copy(slots = slots)) }
        if (NativeRigBridge.isNativeAvailable() && slotIndex < MAX_NATIVE_SLOTS) {
            val nativeSlot = resolveNativeNamSlot(slotIndex)
            viewModelScope.launch(Dispatchers.IO) {
                NativeRigBridge.setSlotSlimmableSize(nativeSlot, clamped)
            }
        }
    }

    private fun applyAdaptivePolicy() {
        val state = _uiState.value
        val activeNamCount = state.activeScene.slots.count {
            it.bypassState == SlotBypassState.ACTIVE && !it.namFilePath.isNullOrBlank()
        }
        if (NativeRigBridge.isNativeAvailable()) {
            NativeRigBridge.applyAdaptiveBuffer(activeNamCount)
        }
        if (state.autoEcoProtection && activeNamCount >= 2 && !state.ecoModeEnabled) {
            setGlobalEcoMode(true)
        }
    }

    fun setTunerState(active: Boolean, monitorCleanSignal: Boolean) {
        val prevActive = _uiState.value.tunerActive
        if (active && !prevActive) {
            wasEngineRunningBeforeTuner = _uiState.value.engineRunning
        }

        if (active) {
            if (NativeRigBridge.isNativeAvailable()) {
                NativeRigBridge.setTunerMode(true, monitorCleanSignal)
                if (monitorCleanSignal && !NativeRigBridge.isAudioHostRunning()) {
                    NativeRigBridge.startAudioHost(48000, 192)
                }
            }
            _uiState.update {
                it.copy(
                    tunerActive = true,
                    tunerMonitorClean = monitorCleanSignal,
                    statusMessage = if (monitorCleanSignal) "Afinador ativo (Monitor Limpo DI)" else "Afinador ativo (Silencioso)"
                )
            }
        } else {
            val restoreLive = wasEngineRunningBeforeTuner
            if (NativeRigBridge.isNativeAvailable()) {
                NativeRigBridge.setTunerMode(false, false)
                if (restoreLive) {
                    if (!NativeRigBridge.isAudioHostRunning()) {
                        NativeRigBridge.startAudioHost(48000, 192)
                    }
                    NativeRigBridge.setRunning(true)
                } else {
                    NativeRigBridge.setRunning(false)
                    NativeRigBridge.stopAudioHost()
                }
            }
            _uiState.update {
                it.copy(
                    tunerActive = false,
                    tunerMonitorClean = false,
                    engineRunning = restoreLive,
                    statusMessage = if (restoreLive) "Retornando para LIVE" else "Retornando para STANDBY"
                )
            }
        }
    }

    fun selectTab(tab: AppTab) {
        _uiState.update { it.copy(currentTab = tab, selectedSlotOverlayIndex = null) }
    }

    fun setChannelMode(mode: AppChannelMode) {
        _uiState.update {
            it.copy(
                channelMode = mode,
                statusMessage = if (mode == AppChannelMode.BETA_LAB) {
                    "Canal BETA LAB ativado (cenas preservadas)"
                } else {
                    "Canal RELEASE ativado"
                }
            )
        }
        savePrefString("channel_mode", mode.name)
    }

    fun toggleChannelMode() {
        val next = if (_uiState.value.channelMode == AppChannelMode.RELEASE) {
            AppChannelMode.BETA_LAB
        } else {
            AppChannelMode.RELEASE
        }
        setChannelMode(next)
    }

    fun setDebugBetaPass(enabled: Boolean) {
        if (!isDebugBuild) return
        _uiState.update { it.copy(hasBetaPass = enabled) }
        savePrefBoolean("debug_beta_pass", enabled)
    }

    fun setLanguage(lang: AppLanguage) {
        _uiState.update { it.copy(language = lang) }
        savePrefString("app_language", lang.name)
    }

    fun setKeepLiveInBackground(keep: Boolean) {
        _uiState.update { it.copy(keepLiveInBackground = keep) }
        savePrefBoolean("keep_live_bg", keep)
        if (!keep) {
            CordexAudioService.stop(getApplication())
        } else if (_uiState.value.engineRunning) {
            CordexAudioService.start(getApplication())
        }
    }

    fun setRouteChangePolicy(policy: RouteChangePolicy) {
        _uiState.update { it.copy(routeChangePolicy = policy) }
        savePrefString("route_policy", policy.name)
    }

    fun setSafeStartInStandby(safe: Boolean) {
        _uiState.update { it.copy(safeStartInStandby = safe) }
        savePrefBoolean("safe_start_standby", safe)
    }

    fun setInputRoute(mode: InputRouteMode) {
        android.util.Log.i("CordexBtnTest", "CLICK_INPUT_BUTTON: ${mode.name}")
        _uiState.update {
            it.copy(inputRoute = mode, audioInputSourceMode = AudioInputSourceMode.MIC)
        }
        savePrefString("input_route", mode.name)
        savePrefString("audio_input_source", AudioInputSourceMode.MIC.name)
        if (NativeRigBridge.isNativeAvailable()) {
            NativeRigBridge.setTestRiffEnabled(false)
        }
        resolveAndApplyAudioDevices()
    }

    fun setAudioInputSourceMode(mode: AudioInputSourceMode) {
        _uiState.update { it.copy(audioInputSourceMode = mode) }
        savePrefString("audio_input_source", mode.name)
        if (NativeRigBridge.isNativeAvailable()) {
            NativeRigBridge.setTestRiffEnabled(mode == AudioInputSourceMode.TEST_RIFF)
        }
        resolveAndApplyAudioDevices()
    }

    fun setOutputRoute(mode: OutputRouteMode) {
        android.util.Log.i("CordexBtnTest", "CLICK_OUTPUT_BUTTON: ${mode.name}")
        _uiState.update { it.copy(outputRoute = mode) }
        savePrefString("output_route", mode.name)
        resolveAndApplyAudioDevices()
    }

    fun resolveAndApplyAudioDevices() {
        val am = getApplication<Application>().getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        val inputs = am.getDevices(AudioManager.GET_DEVICES_INPUTS)
        val outputs = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)

        val routeState = _uiState.value
        val inMode = routeState.inputRoute
        val outMode = routeState.outputRoute
        val sourceMode = routeState.audioInputSourceMode

        fun findInput(types: Set<Int>): AudioDeviceInfo? = inputs.firstOrNull { it.type in types }
        fun findOutput(types: Set<Int>): AudioDeviceInfo? = outputs.firstOrNull { it.type in types }

        val usbInTypes = setOf(AudioDeviceInfo.TYPE_USB_DEVICE, AudioDeviceInfo.TYPE_USB_HEADSET)
        val p2InTypes = setOf(AudioDeviceInfo.TYPE_WIRED_HEADSET)
        val micInTypes = setOf(AudioDeviceInfo.TYPE_BUILTIN_MIC)
        val btInTypes = buildSet {
            add(AudioDeviceInfo.TYPE_BLUETOOTH_SCO)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(AudioDeviceInfo.TYPE_BLE_HEADSET)
            }
        }

        val usbOutTypes = setOf(AudioDeviceInfo.TYPE_USB_DEVICE, AudioDeviceInfo.TYPE_USB_HEADSET)
        val p2OutTypes = setOf(AudioDeviceInfo.TYPE_WIRED_HEADSET, AudioDeviceInfo.TYPE_WIRED_HEADPHONES)
        val spkOutTypes = setOf(AudioDeviceInfo.TYPE_BUILTIN_SPEAKER)
        val btOutTypes = buildSet {
            add(AudioDeviceInfo.TYPE_BLUETOOTH_A2DP)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(AudioDeviceInfo.TYPE_BLE_HEADSET)
                add(AudioDeviceInfo.TYPE_BLE_SPEAKER)
            }
        }

        // Resolucao de Entrada:
        // AUTO: prioriza USB -> P2 -> MIC (16), NUNCA seleciona Bluetooth automaticamente
        val resolvedInputTarget: RouteTarget = when (inMode) {
            InputRouteMode.AUTO -> {
                val dev = findInput(usbInTypes) ?: findInput(p2InTypes) ?: findInput(micInTypes)
                if (dev != null) {
                    val label = when {
                        dev.type in usbInTypes -> "USB Audio • 48kHz"
                        dev.type in p2InTypes -> "Entrada P2 • 48kHz"
                        else -> "Mic Interno • 48kHz"
                    }
                    RouteTarget(deviceId = dev.id, isAvailable = true, displayName = label)
                } else {
                    RouteTarget(deviceId = -1, isAvailable = false, displayName = "AUTO • Indisponível")
                }
            }
            InputRouteMode.USB -> {
                val dev = findInput(usbInTypes)
                if (dev != null) {
                    RouteTarget(deviceId = dev.id, isAvailable = true, displayName = "USB Audio • 48kHz")
                } else {
                    RouteTarget(deviceId = -1, isAvailable = false, displayName = "USB • Indisponível")
                }
            }
            InputRouteMode.P2 -> {
                val dev = findInput(p2InTypes)
                if (dev != null) {
                    RouteTarget(deviceId = dev.id, isAvailable = true, displayName = "Entrada P2 • 48kHz")
                } else {
                    RouteTarget(deviceId = -1, isAvailable = false, displayName = "P2 • Indisponível")
                }
            }
            InputRouteMode.MIC -> {
                val dev = findInput(micInTypes)
                if (dev != null) {
                    RouteTarget(deviceId = dev.id, isAvailable = true, displayName = "Mic Interno • 48kHz")
                } else {
                    RouteTarget(deviceId = -1, isAvailable = false, displayName = "MIC • Indisponível")
                }
            }
            InputRouteMode.BL -> {
                val dev = findInput(btInTypes)
                if (dev != null) {
                    val name = dev.productName.toString().ifEmpty { "Bluetooth SCO" }
                    RouteTarget(deviceId = dev.id, isAvailable = true, displayName = "$name • SCO", isHighLatencyBt = true)
                } else {
                    RouteTarget(deviceId = -1, isAvailable = false, displayName = "BL • Indisponível", isHighLatencyBt = true)
                }
            }
        }
        val inTarget = if (sourceMode == AudioInputSourceMode.TEST_RIFF) {
            RouteTarget(deviceId = -1, isAvailable = true, displayName = "DI Guitar Test Riff")
        } else {
            resolvedInputTarget
        }

        // Resolucao de Saida:
        // AUTO: prioriza USB -> FONE P2 -> FALANTE (3), NUNCA seleciona Bluetooth automaticamente
        val outTarget: RouteTarget = when (outMode) {
            OutputRouteMode.AUTO -> {
                val dev = findOutput(usbOutTypes) ?: findOutput(p2OutTypes) ?: findOutput(spkOutTypes)
                if (dev != null) {
                    val label = when {
                        dev.type in usbOutTypes -> "USB Audio Out"
                        dev.type in p2OutTypes -> "Fone P2 • Direto"
                        else -> "Alto-falante"
                    }
                    RouteTarget(deviceId = dev.id, isAvailable = true, displayName = label)
                } else {
                    RouteTarget(deviceId = -1, isAvailable = false, displayName = "AUTO • Indisponível")
                }
            }
            OutputRouteMode.USB -> {
                val dev = findOutput(usbOutTypes)
                if (dev != null) {
                    RouteTarget(deviceId = dev.id, isAvailable = true, displayName = "USB Audio Out")
                } else {
                    RouteTarget(deviceId = -1, isAvailable = false, displayName = "USB • Indisponível")
                }
            }
            OutputRouteMode.P2 -> {
                val dev = findOutput(p2OutTypes)
                if (dev != null) {
                    RouteTarget(deviceId = dev.id, isAvailable = true, displayName = "Fone P2 • Direto")
                } else {
                    RouteTarget(deviceId = -1, isAvailable = false, displayName = "FONE P2 • Indisponível")
                }
            }
            OutputRouteMode.SPEAKER -> {
                val dev = findOutput(spkOutTypes)
                if (dev != null) {
                    RouteTarget(deviceId = dev.id, isAvailable = true, displayName = "Alto-falante")
                } else {
                    RouteTarget(deviceId = -1, isAvailable = false, displayName = "FALANTE • Indisponível")
                }
            }
            OutputRouteMode.BL -> {
                val dev = findOutput(btOutTypes)
                if (dev != null) {
                    val name = dev.productName.toString().ifEmpty { "Bluetooth A2DP" }
                    RouteTarget(deviceId = dev.id, isAvailable = true, displayName = "$name • LATÊNCIA ALTA", isHighLatencyBt = true)
                } else {
                    RouteTarget(deviceId = -1, isAvailable = false, displayName = "BL • Indisponível", isHighLatencyBt = true)
                }
            }
        }

        // Isolamento de Bluetooth:
        // Apenas liga SCO e MODE_IN_COMMUNICATION quando ENTRADA = BL e disponivel.
        // Se apenas SAIDA = BL (ex: MIC + BL ou USB + BL), mantem SCO desligado e MODE_NORMAL
        // para que o Android nao ligue o mic do fone BT nem misture os microfones.
        if (sourceMode == AudioInputSourceMode.MIC && inMode == InputRouteMode.BL && inTarget.isAvailable) {
            am.mode = AudioManager.MODE_IN_COMMUNICATION
            try {
                am.startBluetoothSco()
                am.isBluetoothScoOn = true
            } catch (_: Exception) {}
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val commDev = inputs.firstOrNull { it.id == inTarget.deviceId }
                if (commDev != null) {
                    am.setCommunicationDevice(commDev)
                }
            }
            viewModelScope.launch(Dispatchers.IO) {
                // Estabilização da Transição SCO: aguarda o handshake do hardware Bluetooth
                // e zera qualquer xRun espúrio ocorrido na troca de perfil
                delay(800)
                if (NativeRigBridge.isNativeAvailable()) {
                    NativeRigBridge.resetXRuns()
                }
            }
        } else {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                am.clearCommunicationDevice()
            }
            try {
                am.stopBluetoothSco()
                am.isBluetoothScoOn = false
            } catch (_: Exception) {}
            am.mode = AudioManager.MODE_NORMAL
        }

        _uiState.update {
            it.copy(
                activeInputDeviceLabel = inTarget.displayName,
                activeOutputDeviceLabel = outTarget.displayName,
                activeInputRouteTarget = inTarget,
                activeOutputRouteTarget = outTarget
            )
        }

        val inId = if (inTarget.isAvailable) inTarget.deviceId else -1
        val outId = if (outTarget.isAvailable) outTarget.deviceId else -1

        android.util.Log.i(
            "CordexAudioRoute",
            "ACTIVE_STREAM | inReq=$inId/${inTarget.isAvailable} inActual=$inId | outReq=$outId/${outTarget.isAvailable} outActual=$outId | mode=${am.mode} sco=${am.isBluetoothScoOn} xRuns=${telemetry.value.xRunCount}"
        )
        android.util.Log.i(
            "CordexMatrixAudit",
            "MATRIX_PAIR: IN=${inMode.name} (reqInId=$inId, avail=${inTarget.isAvailable}) | OUT=${outMode.name} (reqOutId=$outId, avail=${outTarget.isAvailable}) | engineRunning=${_uiState.value.engineRunning} | xRuns=${telemetry.value.xRunCount}"
        )

        if (NativeRigBridge.isNativeAvailable()) {
            NativeRigBridge.setAudioRouteTargets(
                inTarget.deviceId,
                sourceMode == AudioInputSourceMode.MIC && inTarget.isAvailable,
                outTarget.deviceId,
                outTarget.isAvailable
            )
        }
    }

    fun toggleDspChainNode(kind: DspEffectKind) {
        val current = _uiState.value.chainNodes.toMutableList()
        val existingIdx = current.indexOfFirst { it.dspKind == kind }
        if (existingIdx >= 0) {
            current.removeAt(existingIdx)
        } else {
            current.add(ChainNode(id = "dsp_${kind.name}", dspKind = kind, dspEnabled = true))
        }
        _uiState.update {
            it.copy(
                chainNodes = current,
                activeScene = it.activeScene.copy(chainNodes = current)
            )
        }
        syncNativeChainAndDsp()
    }

    fun toggleDspNodeBypass(kind: DspEffectKind) {
        val updated = _uiState.value.chainNodes.map { node ->
            if (node.dspKind == kind) node.copy(dspEnabled = !node.dspEnabled) else node
        }
        _uiState.update {
            it.copy(
                chainNodes = updated,
                activeScene = it.activeScene.copy(chainNodes = updated)
            )
        }
        syncNativeChainAndDsp()
    }

    fun updateChorusParams(slotIndex: Int, transform: (ChorusParams) -> ChorusParams) {
        val slots = _uiState.value.activeScene.slots.toMutableList()
        if (slotIndex !in slots.indices) return
        val current = slots[slotIndex]
        val next = transform(current.dspParams.chorus)
        val clamped = next.copy(
            rateHz = next.rateHz.coerceIn(0.2f, 5.0f),
            depth = next.depth.coerceIn(0.0f, 1.0f),
            tone = next.tone.coerceIn(0.0f, 1.0f),
            mix = next.mix.coerceIn(0.0f, 1.0f)
        )
        val updatedSlot = current.copy(dspParams = current.dspParams.copy(chorus = clamped))
        slots[slotIndex] = updatedSlot
        _uiState.update { state ->
            state.copy(
                activeScene = state.activeScene.copy(
                    slots = slots,
                    dspEffects = state.activeScene.dspEffects.copy(chorus = clamped),
                    isDirty = true
                )
            )
        }
        syncSlotDspToNative(updatedSlot)
        persistActiveSceneIfSaved()
    }

    fun updateDelayParams(slotIndex: Int, transform: (DelayParams) -> DelayParams) {
        val slots = _uiState.value.activeScene.slots.toMutableList()
        if (slotIndex !in slots.indices) return
        val current = slots[slotIndex]
        val next = transform(current.dspParams.delay)
        val clamped = next.copy(
            timeMs = next.timeMs.coerceIn(20.0f, 1200.0f),
            feedback = next.feedback.coerceIn(0.0f, 0.90f),
            tone = next.tone.coerceIn(0.0f, 1.0f),
            mix = next.mix.coerceIn(0.0f, 1.0f)
        )
        val updatedSlot = current.copy(dspParams = current.dspParams.copy(delay = clamped))
        slots[slotIndex] = updatedSlot
        _uiState.update { state ->
            state.copy(
                activeScene = state.activeScene.copy(
                    slots = slots,
                    dspEffects = state.activeScene.dspEffects.copy(delay = clamped),
                    isDirty = true
                )
            )
        }
        syncSlotDspToNative(updatedSlot)
        persistActiveSceneIfSaved()
    }

    fun updateReverbParams(slotIndex: Int, transform: (ReverbParams) -> ReverbParams) {
        val slots = _uiState.value.activeScene.slots.toMutableList()
        if (slotIndex !in slots.indices) return
        val current = slots[slotIndex]
        val next = transform(current.dspParams.reverb)
        val clamped = next.copy(
            decaySec = next.decaySec.coerceIn(0.5f, 6.0f),
            tone = next.tone.coerceIn(0.0f, 1.0f),
            mix = next.mix.coerceIn(0.0f, 1.0f)
        )
        val updatedSlot = current.copy(dspParams = current.dspParams.copy(reverb = clamped))
        slots[slotIndex] = updatedSlot
        _uiState.update { state ->
            state.copy(
                activeScene = state.activeScene.copy(
                    slots = slots,
                    dspEffects = state.activeScene.dspEffects.copy(reverb = clamped),
                    isDirty = true
                )
            )
        }
        syncSlotDspToNative(updatedSlot)
        persistActiveSceneIfSaved()
    }

    fun updateCompressorParams(slotIndex: Int, transform: (CompressorParams) -> CompressorParams) {
        val slots = _uiState.value.activeScene.slots.toMutableList()
        if (slotIndex !in slots.indices) return
        val current = slots[slotIndex]
        val next = transform(current.dspParams.compressor)
        val clamped = next.copy(
            thresholdDb = next.thresholdDb.coerceIn(-40.0f, 0.0f),
            ratio = next.ratio.coerceIn(1.0f, 12.0f),
            attackMs = next.attackMs.coerceIn(0.5f, 30.0f),
            releaseMs = next.releaseMs.coerceIn(40.0f, 300.0f),
            makeupDb = next.makeupDb.coerceIn(0.0f, 18.0f),
            kneeDb = next.kneeDb.coerceIn(0.0f, 12.0f),
            mix = next.mix.coerceIn(0.0f, 1.0f)
        )
        val updatedSlot = current.copy(
            dspParams = current.dspParams.copy(
                compressor = clamped,
                compressorProfile = CompressorProfile.CUSTOM
            )
        )
        slots[slotIndex] = updatedSlot
        _uiState.update { state ->
            state.copy(
                activeScene = state.activeScene.copy(
                    slots = slots,
                    dspEffects = state.activeScene.dspEffects.copy(
                        compressor = clamped,
                        compressorProfile = CompressorProfile.CUSTOM
                    ),
                    isDirty = true
                )
            )
        }
        syncSlotDspToNative(updatedSlot)
        persistActiveSceneIfSaved()
    }

    fun setCompressorProfile(slotIndex: Int, profile: CompressorProfile) {
        if (profile == CompressorProfile.CUSTOM) return
        val slots = _uiState.value.activeScene.slots.toMutableList()
        if (slotIndex !in slots.indices) return
        val current = slots[slotIndex]
        val updatedSlot = current.copy(
            dspParams = current.dspParams.copy(
                compressor = profile.preset,
                compressorProfile = profile
            )
        )
        slots[slotIndex] = updatedSlot
        _uiState.update { state ->
            state.copy(
                activeScene = state.activeScene.copy(
                    slots = slots,
                    dspEffects = state.activeScene.dspEffects.copy(
                        compressor = profile.preset,
                        compressorProfile = profile
                    ),
                    isDirty = true
                )
            )
        }
        syncSlotDspToNative(updatedSlot)
        persistActiveSceneIfSaved()
    }

    fun updateWhammyParams(slotIndex: Int, transform: (WhammyParams) -> WhammyParams) {
        val slots = _uiState.value.activeScene.slots.toMutableList()
        if (slotIndex !in slots.indices) return
        val current = slots[slotIndex]
        val next = transform(current.dspParams.whammy)
        val clamped = next.copy(
            semitones = next.semitones.coerceIn(-24.0f, 24.0f),
            pedal = next.pedal.coerceIn(0.0f, 1.0f),
            dryMix = next.dryMix.coerceIn(0.0f, 1.0f)
        )
        val updatedSlot = current.copy(dspParams = current.dspParams.copy(whammy = clamped))
        slots[slotIndex] = updatedSlot
        _uiState.update { state ->
            state.copy(
                activeScene = state.activeScene.copy(
                    slots = slots,
                    dspEffects = state.activeScene.dspEffects.copy(whammy = clamped),
                    isDirty = true
                )
            )
        }
        syncSlotDspToNative(updatedSlot)
        persistActiveSceneIfSaved()
    }

    fun setWhammyMode(slotIndex: Int, mode: WhammyMode) {
        updateWhammyParams(slotIndex) { current ->
            current.copy(mode = mode, semitones = mode.semitones)
        }
    }

    fun updateOctaverParams(slotIndex: Int, transform: (OctaverParams) -> OctaverParams) {
        val slots = _uiState.value.activeScene.slots.toMutableList()
        if (slotIndex !in slots.indices) return
        val current = slots[slotIndex]
        val next = transform(current.dspParams.octaver)
        val clamped = next.copy(
            sub1 = next.sub1.coerceIn(0.0f, 1.0f),
            sub2 = next.sub2.coerceIn(0.0f, 1.0f),
            octUp = next.octUp.coerceIn(0.0f, 1.0f),
            dry = next.dry.coerceIn(0.0f, 1.0f),
            tone = next.tone.coerceIn(0.0f, 1.0f)
        )
        val updatedSlot = current.copy(dspParams = current.dspParams.copy(octaver = clamped))
        slots[slotIndex] = updatedSlot
        _uiState.update { state ->
            state.copy(
                activeScene = state.activeScene.copy(
                    slots = slots,
                    dspEffects = state.activeScene.dspEffects.copy(octaver = clamped),
                    isDirty = true
                )
            )
        }
        syncSlotDspToNative(updatedSlot)
        persistActiveSceneIfSaved()
    }

    private fun persistActiveSceneIfSaved() {
        val state = _uiState.value
        val active = state.activeScene.copy(chainNodes = state.chainNodes)
        val existingIdx = state.savedScenes.indexOfFirst { it.id == active.id }
        if (existingIdx >= 0) {
            val updated = state.savedScenes.toMutableList()
            updated[existingIdx] = active
            _uiState.update { it.copy(savedScenes = updated) }
            viewModelScope.launch(Dispatchers.IO) {
                storage.saveScenes(updated)
            }
        }
    }

    fun moveChainNode(fromIdx: Int, toIdx: Int) {
        moveChainSlot(fromIdx, toIdx)
    }

    fun moveChainSlot(fromIdx: Int, toIdx: Int) {
        val slots = _uiState.value.activeScene.slots.toMutableList()
        if (fromIdx !in slots.indices || toIdx !in slots.indices || fromIdx == toIdx) return
        val tmp = slots[fromIdx]
        slots[fromIdx] = slots[toIdx].copy(slotIndex = fromIdx)
        slots[toIdx] = tmp.copy(slotIndex = toIdx)
        _uiState.update {
            it.copy(activeScene = it.activeScene.copy(slots = slots))
        }
        syncNativeChainAndDsp()
    }

    private fun syncSlotDspToNative(slot: SlotState) {
        if (!NativeRigBridge.isNativeAvailable()) return
        if (slot.slotIndex !in 0 until MAX_NATIVE_SLOTS) return
        if (slot.moduleType != SlotModuleType.DSP_EFFECT) return
        val kind = slot.dspKind ?: return
        val nativeSlot = resolveNativeNamSlot(slot.slotIndex)
        val isActive = slot.bypassState == SlotBypassState.ACTIVE
        val fx = slot.dspParams
        when (kind) {
            DspEffectKind.CHORUS -> NativeRigBridge.setSlotDspChorusParams(
                nativeSlot, isActive, fx.chorus.rateHz, fx.chorus.depth, fx.chorus.tone, fx.chorus.mix
            )
            DspEffectKind.DELAY -> NativeRigBridge.setSlotDspDelayParams(
                nativeSlot, isActive, fx.delay.timeMs, fx.delay.feedback, fx.delay.tone, fx.delay.mix
            )
            DspEffectKind.REVERB -> NativeRigBridge.setSlotDspReverbParams(
                nativeSlot, isActive, fx.reverb.decaySec, fx.reverb.tone, fx.reverb.mix
            )
            DspEffectKind.COMPRESSOR -> with(fx.compressor) {
                NativeRigBridge.setSlotDspCompressorParams(
                    nativeSlot, isActive, thresholdDb, ratio, attackMs, releaseMs, makeupDb, kneeDb, mix
                )
            }
            DspEffectKind.WHAMMY -> with(fx.whammy) {
                NativeRigBridge.setSlotDspWhammyParams(
                    nativeSlot, isActive, semitones, pedal, dryMix
                )
            }
            DspEffectKind.OCTAVER -> with(fx.octaver) {
                NativeRigBridge.setSlotDspOctaverParams(
                    nativeSlot, isActive, sub1, sub2, octUp, dry, tone
                )
            }
        }
    }

    fun syncNativeChainAndDsp() {
        if (!NativeRigBridge.isNativeAvailable()) return
        val state = _uiState.value
        val slots = state.activeScene.slots

        val activeNodeIds = mutableListOf<Int>()
        slots.forEach { slot ->
            if (slot.slotIndex in 0 until MAX_NATIVE_SLOTS) {
                val nativeSlot = resolveNativeNamSlot(slot.slotIndex)
                if (slot.moduleType == SlotModuleType.NAM_AMP && !slot.namFilePath.isNullOrBlank()) {
                    activeNodeIds.add(nativeSlot)
                } else if (slot.moduleType == SlotModuleType.DSP_EFFECT && slot.dspKind != null) {
                    activeNodeIds.add(nativeSlot)
                    NativeRigBridge.setSlotConfig(
                        nativeSlot,
                        SlotModuleType.DSP_EFFECT.nativeValue,
                        slot.bypassState.nativeValue,
                        false,
                        -55.0f
                    )
                    syncSlotDspToNative(slot)
                }
            }
        }

        NativeRigBridge.setUnifiedChainOrder(activeNodeIds.take(40).toIntArray())
    }

    private fun prefs() = getApplication<Application>()
        .getSharedPreferences("cordex_prefs", android.content.Context.MODE_PRIVATE)

    private fun savePrefBoolean(key: String, value: Boolean) {
        prefs().edit().putBoolean(key, value).apply()
    }

    private fun savePrefString(key: String, value: String) {
        prefs().edit().putString(key, value).apply()
    }

    private fun saveMasterIoPreferences(io: MasterIoState) {
        prefs().edit()
            .putFloat("mixer_input_gain_db", io.inputGainDb)
            .putFloat("mixer_output_gain_db", io.outputGainDb)
            .putBoolean("mixer_input_eq_enabled", io.inputEqEnabled)
            .putFloat("mixer_low_db", io.lowDb)
            .putFloat("mixer_mid_db", io.midDb)
            .putFloat("mixer_high_db", io.highDb)
            .putBoolean("mixer_input_gate_enabled", io.inputGateEnabled)
            .putFloat("mixer_input_gate_threshold_db", io.inputGateThresholdDb)
            .apply()
    }

    fun toggleEngineRunning() {
        val nextRunning = !_uiState.value.engineRunning
        if (NativeRigBridge.isNativeAvailable()) {
            if (nextRunning) {
                resolveAndApplyAudioDevices()
                val started = NativeRigBridge.startAudioHost(48000, 192)
                NativeRigBridge.setRunning(started)
                if (started && _uiState.value.keepLiveInBackground) {
                    CordexAudioService.start(getApplication())
                }
                _uiState.update {
                    it.copy(
                        engineRunning = started,
                        statusMessage = if (started) "DSP ativo (48 kHz)" else "Falha ao abrir Oboe"
                    )
                }
            } else {
                NativeRigBridge.setRunning(false)
                NativeRigBridge.stopAudioHost()
                CordexAudioService.stop(getApplication())
                _uiState.update { it.copy(engineRunning = false, statusMessage = "DSP pausado") }
            }
        } else {
            _uiState.update { it.copy(engineRunning = nextRunning) }
        }
    }

    fun createNewScene() {
        createNewSceneNamed("Cena ${_uiState.value.savedScenes.size + 1}")
    }

    fun createNewSceneNamed(name: String) {
        val cleanName = name.trim().ifBlank { "Nova Cena" }
        val newScene = RigScene(
            id = UUID.randomUUID().toString(),
            name = cleanName,
            masterIo = _uiState.value.masterIo,
            activeSubScene = "A",
            isDirty = false
        )
        val updatedList = _uiState.value.savedScenes.toMutableList()
        updatedList.add(0, newScene)
        storage.saveScenes(updatedList)
        _uiState.update {
            it.copy(
                activeScene = newScene,
                savedScenes = updatedList,
                chainNodes = newScene.chainNodes,
                currentTab = AppTab.CENAS,
                selectedSlotOverlayIndex = null,
                statusMessage = "Cena '$cleanName' criada"
            )
        }
        pushSceneToNative(newScene)
    }

    fun renameActiveScene(newName: String) {
        _uiState.update { state ->
            state.copy(activeScene = state.activeScene.copy(name = newName, isDirty = true))
        }
    }

    fun saveActiveScene() {
        val cur = _uiState.value.activeScene
        val curSubState = SubSceneState(
            id = cur.activeSubScene,
            routingOrder = cur.routingOrder,
            slots = cur.slots,
            chainNodes = _uiState.value.chainNodes,
            addAnchor = cur.addAnchor
        )
        val updatedSubScenes = cur.getEffectiveSubScenes().toMutableMap()
        updatedSubScenes[cur.activeSubScene] = curSubState

        val current = cur.copy(
            name = cur.name.trim().ifBlank { "Cena sem nome" },
            masterIo = _uiState.value.masterIo,
            chainNodes = _uiState.value.chainNodes,
            subScenes = updatedSubScenes,
            isDirty = false
        )
        val updatedList = _uiState.value.savedScenes.toMutableList()
        val existingIdx = updatedList.indexOfFirst { it.id == current.id }
        if (existingIdx >= 0) {
            updatedList[existingIdx] = current
        } else {
            updatedList.add(0, current)
        }
        storage.saveScenes(updatedList)
        _uiState.update {
            it.copy(
                activeScene = current,
                savedScenes = updatedList,
                statusMessage = "Cena '${current.name}' salva"
            )
        }
    }

    fun loadScene(scene: RigScene) {
        val effectiveSubs = scene.getEffectiveSubScenes()
        val activeSubId = scene.activeSubScene.ifBlank { "A" }
        val activeSub = effectiveSubs[activeSubId] ?: SubSceneState(
            id = activeSubId,
            routingOrder = scene.routingOrder,
            slots = scene.slots,
            chainNodes = scene.chainNodes,
            addAnchor = scene.addAnchor
        )
        val resolved = scene.copy(
            masterIo = _uiState.value.masterIo,
            activeSubScene = activeSubId,
            subScenes = effectiveSubs,
            routingOrder = activeSub.routingOrder,
            slots = activeSub.slots,
            chainNodes = activeSub.chainNodes,
            addAnchor = activeSub.addAnchor,
            isDirty = false
        )
        _uiState.update {
            it.copy(
                activeScene = resolved,
                chainNodes = resolved.chainNodes,
                selectedSlotOverlayIndex = null,
                statusMessage = "Cena '${resolved.name}' carregada"
            )
        }
        pushSceneToNative(resolved)
    }

    fun switchSubScene(subId: String) {
        val cur = _uiState.value.activeScene
        if (cur.activeSubScene == subId) return

        val curSubState = SubSceneState(
            id = cur.activeSubScene,
            routingOrder = cur.routingOrder,
            slots = cur.slots,
            chainNodes = _uiState.value.chainNodes,
            addAnchor = cur.addAnchor
        )
        val effectiveSubs = cur.getEffectiveSubScenes().toMutableMap()
        effectiveSubs[cur.activeSubScene] = curSubState

        val targetSub = effectiveSubs[subId] ?: curSubState.copy(id = subId)
        effectiveSubs[subId] = targetSub

        val updatedScene = cur.copy(
            activeSubScene = subId,
            subScenes = effectiveSubs,
            routingOrder = targetSub.routingOrder,
            slots = targetSub.slots,
            chainNodes = targetSub.chainNodes,
            addAnchor = targetSub.addAnchor
        )

        _uiState.update {
            it.copy(
                activeScene = updatedScene,
                chainNodes = targetSub.chainNodes,
                selectedSlotOverlayIndex = null,
                statusMessage = "Subcena $subId ativada"
            )
        }
        pushSceneToNative(updatedScene)
    }

    fun deleteCurrentScene() {
        val currentId = _uiState.value.activeScene.id
        val updated = _uiState.value.savedScenes.filterNot { it.id == currentId }
        val fallback = (updated.firstOrNull() ?: RigScene(
            id = UUID.randomUUID().toString(),
            name = "Cena 1"
        )).copy(masterIo = _uiState.value.masterIo)
        val scenesToSave = if (updated.isEmpty()) listOf(fallback) else updated
        storage.saveScenes(scenesToSave)
        _uiState.update {
            it.copy(
                savedScenes = scenesToSave,
                activeScene = fallback,
                chainNodes = fallback.chainNodes,
                statusMessage = "Cena excluída"
            )
        }
        pushSceneToNative(fallback)
    }

    fun deleteSavedScene(sceneId: String) {
        val currentState = _uiState.value
        val updated = _uiState.value.savedScenes.filterNot { it.id == sceneId }
        val fallback = (updated.firstOrNull() ?: RigScene(
            id = UUID.randomUUID().toString(),
            name = "Cena 1"
        )).copy(masterIo = currentState.masterIo)
        val scenesToSave = if (updated.isEmpty()) listOf(fallback) else updated
        val activeScene = if (currentState.activeScene.id == sceneId || updated.isEmpty()) {
            fallback.copy(masterIo = currentState.masterIo)
        } else {
            currentState.activeScene.copy(masterIo = currentState.masterIo)
        }
        storage.saveScenes(scenesToSave)
        _uiState.update {
            it.copy(
                savedScenes = scenesToSave,
                activeScene = activeScene,
                chainNodes = activeScene.chainNodes,
                statusMessage = "Cena excluída"
            )
        }
        if (activeScene.id != currentState.activeScene.id) {
            pushSceneToNative(activeScene)
        }
    }

    fun updateMasterIo(transform: (MasterIoState) -> MasterIoState) {
        val nextIo = transform(_uiState.value.masterIo)
        saveMasterIoPreferences(nextIo)
        _uiState.update { state ->
            state.copy(
                masterIo = nextIo,
                activeScene = state.activeScene.copy(masterIo = nextIo)
            )
        }
        if (NativeRigBridge.isNativeAvailable()) {
            NativeRigBridge.setMasterIo(
                nextIo.inputGainDb,
                nextIo.outputGainDb,
                nextIo.inputEqEnabled,
                nextIo.lowDb,
                nextIo.midDb,
                nextIo.highDb
            )
            NativeRigBridge.setInputGate(
                nextIo.inputGateEnabled,
                nextIo.inputGateThresholdDb
            )
        }
    }

    fun openSlotOverlay(slotIndex: Int) {
        _uiState.update { it.copy(selectedSlotOverlayIndex = slotIndex) }
    }

    fun closeSlotOverlay() {
        _uiState.update { it.copy(selectedSlotOverlayIndex = null) }
    }

    fun toggleSlotBypass(slotIndex: Int) {
        val currentSlots = _uiState.value.activeScene.slots
        if (slotIndex !in currentSlots.indices) return
        val slots = currentSlots.toMutableList()
        val slot = slots[slotIndex]
        val nextBypass = if (slot.bypassState == SlotBypassState.ACTIVE) {
            SlotBypassState.TRUE_BYPASS
        } else {
            SlotBypassState.ACTIVE
        }
        val updated = slot.copy(bypassState = nextBypass)
        slots[slotIndex] = updated
        _uiState.update { it.copy(activeScene = it.activeScene.copy(slots = slots, isDirty = true)) }

        if (NativeRigBridge.isNativeAvailable() && slotIndex < MAX_NATIVE_SLOTS) {
            val nativeSlot = resolveNativeNamSlot(slotIndex)
            NativeRigBridge.setSlotConfig(
                nativeSlot,
                updated.moduleType.nativeValue,
                updated.bypassState.nativeValue,
                updated.moduleType == SlotModuleType.NAM_AMP && updated.gateEnabled,
                updated.gateThresholdDb
            )
        }
        syncNativeChainAndDsp()
        applyAdaptivePolicy()
    }

    fun updateSlotKnob(slotIndex: Int, knob: KnobIndex, valueDb: Float) {
        val currentSlots = _uiState.value.activeScene.slots
        if (slotIndex !in currentSlots.indices) return
        val clamped = valueDb.coerceIn(-24.0f, 24.0f)
        val slots = currentSlots.toMutableList()
        slots[slotIndex] = slots[slotIndex].withKnob(knob, clamped)
        _uiState.update { it.copy(activeScene = it.activeScene.copy(slots = slots, isDirty = true)) }

        if (NativeRigBridge.isNativeAvailable() && slots[slotIndex].moduleType == SlotModuleType.NAM_AMP && slotIndex < MAX_NATIVE_SLOTS) {
            val nativeSlot = resolveNativeNamSlot(slotIndex)
            NativeRigBridge.setSlotKnob(nativeSlot, knob.index, clamped)
        }
    }

    fun toggleSlotEq(slotIndex: Int) {
        val currentSlots = _uiState.value.activeScene.slots
        if (slotIndex !in currentSlots.indices) return
        val slots = currentSlots.toMutableList()
        val updated = slots[slotIndex].copy(eqEnabled = !slots[slotIndex].eqEnabled)
        slots[slotIndex] = updated
        _uiState.update { it.copy(activeScene = it.activeScene.copy(slots = slots, isDirty = true)) }

        if (NativeRigBridge.isNativeAvailable() && updated.moduleType == SlotModuleType.NAM_AMP && slotIndex < MAX_NATIVE_SLOTS) {
            NativeRigBridge.setSlotEqEnabled(resolveNativeNamSlot(slotIndex), updated.eqEnabled)
        }
    }

    fun updateSlotGate(slotIndex: Int, enabled: Boolean, thresholdDb: Float) {
        val currentSlots = _uiState.value.activeScene.slots
        if (slotIndex !in currentSlots.indices) return
        val clamped = thresholdDb.coerceIn(-80.0f, -15.0f)
        val slots = currentSlots.toMutableList()
        val updated = slots[slotIndex].copy(gateEnabled = enabled, gateThresholdDb = clamped)
        slots[slotIndex] = updated
        _uiState.update { it.copy(activeScene = it.activeScene.copy(slots = slots, isDirty = true)) }

        if (NativeRigBridge.isNativeAvailable() && updated.moduleType == SlotModuleType.NAM_AMP && slotIndex < MAX_NATIVE_SLOTS) {
            val nativeSlot = resolveNativeNamSlot(slotIndex)
            NativeRigBridge.setSlotConfig(
                nativeSlot,
                updated.moduleType.nativeValue,
                updated.bypassState.nativeValue,
                updated.gateEnabled,
                updated.gateThresholdDb
            )
        }
        applyAdaptivePolicy()
    }

    fun removeChainModule(activeIdx: Int) {
        val currentSlots = _uiState.value.activeScene.slots
        val activeSlots = currentSlots.filter { it.moduleType != SlotModuleType.NONE }.toMutableList()
        if (activeIdx !in activeSlots.indices) return

        activeSlots.removeAt(activeIdx)
        val newSlots = activeSlots.mapIndexed { i, slot ->
            slot.copy(slotIndex = i, title = "Slot ${i + 1}")
        }
        val newOrder = newSlots.indices.toList()
        val updatedScene = _uiState.value.activeScene.copy(
            slots = newSlots,
            routingOrder = newOrder,
            isDirty = true
        )

        _uiState.update {
            it.copy(
                activeScene = updatedScene,
                statusMessage = "Módulo removido da cadeia"
            )
        }
        pushSceneToNative(updatedScene)
    }

    fun moveChainModule(fromIdx: Int, toIdx: Int) {
        val currentSlots = _uiState.value.activeScene.slots
        val activeSlots = currentSlots.filter { it.moduleType != SlotModuleType.NONE }.toMutableList()
        if (fromIdx !in activeSlots.indices || toIdx !in activeSlots.indices || fromIdx == toIdx) return

        val item = activeSlots.removeAt(fromIdx)
        activeSlots.add(toIdx, item)

        val newSlots = activeSlots.mapIndexed { i, slot ->
            slot.copy(slotIndex = i, title = "Slot ${i + 1}")
        }
        val newOrder = newSlots.indices.toList()
        val updatedScene = _uiState.value.activeScene.copy(
            slots = newSlots,
            routingOrder = newOrder,
            isDirty = true
        )

        _uiState.update {
            it.copy(activeScene = updatedScene)
        }
        pushSceneToNative(updatedScene)
    }

    fun moveSlotToStagePosition(
        slotIndex: Int,
        targetCoord: StageCellCoord,
        capacities: StageLaneCapacities
    ) {
        val current = _uiState.value.activeScene
        val moved = moveSlotToStagePositionInLayout(
            slots = current.slots,
            routingOrder = current.routingOrder,
            fromSlotIndex = slotIndex,
            targetCoord = targetCoord,
            capacities = capacities,
            currentAddAnchor = current.addAnchor
        )
        if (moved.slots == current.slots &&
            moved.routingOrder == current.routingOrder &&
            moved.addAnchor == current.addAnchor
        ) return

        val updatedScene = current.copy(
            slots = moved.slots,
            routingOrder = moved.routingOrder,
            addAnchor = moved.addAnchor,
            isDirty = true
        )
        _uiState.update { it.copy(activeScene = updatedScene) }
        pushSceneToNative(updatedScene)
    }

    fun moveAddButtonToStagePosition(targetCoord: StageCellCoord, capacities: StageLaneCapacities) {
        val current = _uiState.value.activeScene
        val order = current.routingOrder.ifEmpty { current.slots.indices.toList() }
        val orderedOccupied = order.mapNotNull(current.slots::getOrNull).filter { it.isOccupied }
        val layout = buildStageLanes(orderedOccupied, capacities, current.addAnchor)
        val validCoords = layout.lanes.flatten().map { it.coord }
        if (targetCoord !in validCoords || targetCoord in layout.resolvedPositions.values) return
        if (current.addAnchor == targetCoord || layout.addCoord == targetCoord) return

        _uiState.update {
            it.copy(activeScene = it.activeScene.copy(addAnchor = targetCoord, isDirty = true))
        }
    }

    fun swapRoutingPositions(posA: Int, posB: Int) {
        val order = _uiState.value.activeScene.routingOrder.toMutableList()
        if (posA !in order.indices || posB !in order.indices || posA == posB) return
        val tmp = order[posA]
        order[posA] = order[posB]
        order[posB] = tmp
        _uiState.update { it.copy(activeScene = it.activeScene.copy(routingOrder = order)) }

        if (NativeRigBridge.isNativeAvailable()) {
            NativeRigBridge.setSlotOrder(order.take(MAX_NATIVE_SLOTS)
                .map { it.coerceIn(0, MAX_NATIVE_SLOTS - 1) }.toIntArray())
        }
    }

    fun selectCategory(category: NamCategory) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun importNamFromSaf(
        uri: Uri,
        targetCategory: NamCategory = NamCategory.IMPORTADOS,
        gearType: GearType = GearType.UNKNOWN,
        bypassPrompt: Boolean = false,
        distortionOverride: GearType? = null
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val resolvedCat = if (targetCategory.isAssignable) targetCategory else NamCategory.IMPORTADOS
            if (!bypassPrompt && gearType == GearType.UNKNOWN) {
                val check = storage.inspectUriNeedsDistortionChoice(uri, resolvedCat, gearType)
                if (check.needsChoice) {
                    _uiState.update {
                        it.copy(
                            pendingDistortionImport = PendingDistortionImport(
                                uriString = uri.toString(),
                                isFolder = false,
                                targetCategory = resolvedCat,
                                baseGearType = gearType,
                                targetSlotIndex = null,
                                fileLabel = check.sampleName
                            )
                        )
                    }
                    return@launch
                }
            }
            val imported = storage.importFromDocumentUri(uri, resolvedCat, gearType, distortionOverride)
            if (imported.isNotEmpty()) {
                val updated = imported + _uiState.value.acervoItems
                storage.saveAcervo(updated)
                val finalCat = imported.first().category
                _uiState.update {
                    it.copy(
                        acervoItems = updated,
                        selectedCategory = if (finalCat.isAssignable) finalCat else resolvedCat,
                        statusMessage = "Importados ${imported.size} modelo(s) em ${finalCat.label}"
                    )
                }
            } else {
                _uiState.update { it.copy(statusMessage = "Nenhum .nam encontrado no arquivo selecionado") }
            }
        }
    }

    fun importFolderFromSaf(
        treeUri: Uri,
        targetCategory: NamCategory = NamCategory.IMPORTADOS,
        gearType: GearType = GearType.UNKNOWN,
        bypassPrompt: Boolean = false,
        distortionOverride: GearType? = null
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val resolvedCat = if (targetCategory.isAssignable) targetCategory else NamCategory.IMPORTADOS
            if (!bypassPrompt && gearType == GearType.UNKNOWN) {
                val check = storage.inspectTreeNeedsDistortionChoice(treeUri, resolvedCat, gearType)
                if (check.needsChoice) {
                    _uiState.update {
                        it.copy(
                            pendingDistortionImport = PendingDistortionImport(
                                uriString = treeUri.toString(),
                                isFolder = true,
                                targetCategory = resolvedCat,
                                baseGearType = gearType,
                                targetSlotIndex = null,
                                fileLabel = check.sampleName
                            )
                        )
                    }
                    return@launch
                }
            }
            val imported = storage.importFromTreeUri(treeUri, resolvedCat, gearType, distortionOverride)
            if (imported.isNotEmpty()) {
                val updated = imported + _uiState.value.acervoItems
                storage.saveAcervo(updated)
                val finalCat = imported.first().category
                _uiState.update {
                    it.copy(
                        acervoItems = updated,
                        selectedCategory = if (finalCat.isAssignable) finalCat else resolvedCat,
                        statusMessage = "Pasta importada: ${imported.size} .nam em ${finalCat.label}"
                    )
                }
            } else {
                _uiState.update { it.copy(statusMessage = "Nenhum .nam encontrado na pasta selecionada") }
            }
        }
    }

    fun resolvePendingDistortionImport(chosenType: GearType) {
        val pending = _uiState.value.pendingDistortionImport ?: return
        _uiState.update { it.copy(pendingDistortionImport = null) }
        val uri = Uri.parse(pending.uriString)
        val slotIdx = pending.targetSlotIndex
        if (slotIdx != null) {
            viewModelScope.launch(Dispatchers.IO) {
                val imported = storage.importFromDocumentUri(
                    uri,
                    pending.targetCategory,
                    GearType.UNKNOWN,
                    chosenType
                )
                if (imported.isNotEmpty()) {
                    val updated = imported + _uiState.value.acervoItems
                    storage.saveAcervo(updated)
                    _uiState.update { it.copy(acervoItems = updated) }
                    assignNamToSlot(imported.first(), slotIdx)
                } else {
                    _uiState.update { it.copy(statusMessage = "Não foi possível importar o arquivo .nam/.zip") }
                }
            }
        } else if (pending.isFolder) {
            importFolderFromSaf(
                uri,
                pending.targetCategory,
                pending.baseGearType,
                bypassPrompt = true,
                distortionOverride = chosenType
            )
        } else {
            importNamFromSaf(
                uri,
                pending.targetCategory,
                pending.baseGearType,
                bypassPrompt = true,
                distortionOverride = chosenType
            )
        }
    }

    fun dismissPendingDistortionImport() {
        _uiState.update { it.copy(pendingDistortionImport = null) }
    }

    fun deleteAcervoItem(asset: NamAssetItem) {
        viewModelScope.launch(Dispatchers.IO) {
            val updated = _uiState.value.acervoItems.filterNot { it.id == asset.id }
            storage.saveAcervo(updated)
            runCatching { java.io.File(asset.filePath).delete() }
            _uiState.update {
                it.copy(
                    acervoItems = updated,
                    statusMessage = "Removido do acervo: ${asset.name}"
                )
            }
        }
    }

    fun deleteAcervoGroup(variants: List<NamAssetItem>) {
        if (variants.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val ids = variants.map { it.id }.toSet()
            val updated = _uiState.value.acervoItems.filterNot { it.id in ids }
            storage.saveAcervo(updated)
            variants.forEach { runCatching { java.io.File(it.filePath).delete() } }
            _uiState.update {
                it.copy(
                    acervoItems = updated,
                    statusMessage = "Grupo removido (${variants.size} modelos)"
                )
            }
        }
    }

    fun toggleAcervoFavorite(itemId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val updated = _uiState.value.acervoItems.map { item ->
                if (item.id == itemId) item.copy(isFavorite = !item.isFavorite) else item
            }
            storage.saveAcervo(updated)
            _uiState.update { it.copy(acervoItems = updated) }
        }
    }

    fun importAndAssignNamToSlot(uri: Uri, slotIndex: Int) {
        if (slotIndex < 0) return
        viewModelScope.launch(Dispatchers.IO) {
            val check = storage.inspectUriNeedsDistortionChoice(uri, NamCategory.IMPORTADOS, GearType.UNKNOWN)
            if (check.needsChoice) {
                _uiState.update {
                    it.copy(
                        pendingDistortionImport = PendingDistortionImport(
                            uriString = uri.toString(),
                            isFolder = false,
                            targetCategory = NamCategory.PEDAIS,
                            baseGearType = GearType.UNKNOWN,
                            targetSlotIndex = slotIndex,
                            fileLabel = check.sampleName
                        )
                    )
                }
                return@launch
            }
            val imported = storage.importFromDocumentUri(uri, NamCategory.IMPORTADOS)
            if (imported.isNotEmpty()) {
                val updated = imported + _uiState.value.acervoItems
                storage.saveAcervo(updated)
                _uiState.update { it.copy(acervoItems = updated) }
                val ordered = com.tone3000.nam.data.NamGrouping.resolveSiblingVariants(
                    updated, imported.first().filePath, imported.first().groupId
                )
                assignNamToSlot(ordered.firstOrNull() ?: imported.first(), slotIndex)
            } else {
                _uiState.update { it.copy(statusMessage = "Não foi possível importar o arquivo .nam/.zip") }
            }
        }
    }

    fun assignNamToSlot(asset: NamAssetItem, slotIndex: Int) {
        if (slotIndex < 0) return
        val nativeSlot = resolveNativeNamSlot(slotIndex)
        viewModelScope.launch(Dispatchers.IO) {
            val loaded = if (NativeRigBridge.isNativeAvailable() && slotIndex < MAX_NATIVE_SLOTS) {
                NativeRigBridge.loadSlotNamFromFile(nativeSlot, asset.filePath, 48000.0)
            } else {
                true
            }
            if (loaded) {
                val slots = _uiState.value.activeScene.slots.toMutableList()
                while (slots.size <= slotIndex) {
                    slots.add(SlotState(slotIndex = slots.size, moduleType = SlotModuleType.NONE))
                }
                val cat = CenasCategory.fromAsset(asset)
                val updated = slots[slotIndex].copy(
                    slotIndex = slotIndex,
                    moduleType = SlotModuleType.NAM_AMP,
                    bypassState = SlotBypassState.ACTIVE,
                    eqEnabled = cat.controls.hasToneStack,
                    gateEnabled = false,
                    namModelName = asset.name,
                    namFilePath = asset.filePath,
                    namModelWeightBadge = asset.modelWeightBadge,
                    dspKind = null,
                    namGroupId = asset.groupId,
                    namGroupTitle = asset.groupTitle,
                    namVariantLabel = asset.variantLabel,
                    cabSpeakerLayout = asset.cabSpeakerLayout,
                    dspParams = DspEffectsState()
                )
                slots[slotIndex] = updated
                if (NativeRigBridge.isNativeAvailable() && slotIndex < MAX_NATIVE_SLOTS) {
                    NativeRigBridge.setSlotConfig(
                        nativeSlot,
                        updated.moduleType.nativeValue,
                        updated.bypassState.nativeValue,
                        updated.gateEnabled && cat.controls.hasNoiseGate,
                        updated.gateThresholdDb
                    )
                    NativeRigBridge.setSlotEqEnabled(nativeSlot, updated.eqEnabled)
                }
                _uiState.update {
                    it.copy(
                        activeScene = it.activeScene.copy(
                            slots = slots,
                            routingOrder = slots.indices.toList(),
                            isDirty = true
                        ),
                        statusMessage = "${asset.name} carregado no Slot ${slotIndex + 1}"
                    )
                }
                syncNativeChainAndDsp()
                applyAdaptivePolicy()
            } else {
                _uiState.update {
                    it.copy(statusMessage = "Erro ao carregar ${asset.name} no Slot ${slotIndex + 1}")
                }
            }
        }
    }

    fun assignDspToSlot(kind: DspEffectKind, slotIndex: Int) {
        if (slotIndex < 0) return
        val slots = _uiState.value.activeScene.slots.toMutableList()
        while (slots.size <= slotIndex) {
            slots.add(SlotState(slotIndex = slots.size, moduleType = SlotModuleType.NONE))
        }
        slots[slotIndex] = SlotState(
            slotIndex = slotIndex,
            title = kind.label,
            moduleType = SlotModuleType.DSP_EFFECT,
            bypassState = SlotBypassState.ACTIVE,
            dspKind = kind,
            cabSpeakerLayout = null,
            dspParams = DspEffectsState()
        )
        _uiState.update {
            it.copy(
                activeScene = it.activeScene.copy(
                    slots = slots,
                    routingOrder = slots.indices.toList(),
                    isDirty = true
                ),
                statusMessage = "${kind.label} inserido no Slot ${slotIndex + 1}"
            )
        }
        syncNativeChainAndDsp()
    }

    fun importNamForSlot(uri: Uri, slotIndex: Int) {
        if (slotIndex < 0) return
        viewModelScope.launch(Dispatchers.IO) {
            val check = storage.inspectUriNeedsDistortionChoice(uri, NamCategory.CABECOTES, GearType.UNKNOWN)
            if (check.needsChoice) {
                _uiState.update {
                    it.copy(
                        pendingDistortionImport = PendingDistortionImport(
                            uriString = uri.toString(),
                            isFolder = false,
                            targetCategory = NamCategory.PEDAIS,
                            baseGearType = GearType.UNKNOWN,
                            targetSlotIndex = slotIndex,
                            fileLabel = check.sampleName
                        )
                    )
                }
                return@launch
            }
            val imported = storage.importFromDocumentUri(uri, NamCategory.CABECOTES)
            if (imported.isNotEmpty()) {
                val updated = imported + _uiState.value.acervoItems
                storage.saveAcervo(updated)
                _uiState.update { it.copy(acervoItems = updated) }
                assignNamToSlot(imported.first(), slotIndex)
            }
        }
    }

    fun clearSlot(slotIndex: Int) {
        val currentSlots = _uiState.value.activeScene.slots
        if (slotIndex !in currentSlots.indices) return
        val mutable = currentSlots.toMutableList()
        mutable.removeAt(slotIndex)
        val newSlots = mutable.mapIndexed { idx, s -> s.copy(slotIndex = idx, title = "Slot ${idx + 1}") }
        val updatedScene = _uiState.value.activeScene.copy(
            slots = newSlots,
            routingOrder = newSlots.indices.toList(),
            isDirty = true
        )
        _uiState.update {
            it.copy(
                activeScene = updatedScene,
                selectedSlotOverlayIndex = null,
                statusMessage = "Módulo removido da cadeia"
            )
        }
        pushSceneToNative(updatedScene)
    }

    fun applySceneTemplate(templateSlots: List<SlotState>, templateLabel: String) {
        if (templateSlots.isEmpty()) return
        val normalized = templateSlots.mapIndexed { idx, slot ->
            slot.copy(slotIndex = idx)
        }
        val updatedScene = _uiState.value.activeScene.copy(
            slots = normalized,
            routingOrder = normalized.indices.toList(),
            isDirty = true
        )
        _uiState.update {
            it.copy(
                activeScene = updatedScene,
                selectedSlotOverlayIndex = null,
                statusMessage = "Template $templateLabel aplicado"
            )
        }
        pushSceneToNative(updatedScene)
    }

    /**
     * Lock-free hot-swap of a variant within the slot's Emulated Panel.
     * Preserves all 5 knobs, Noise Gate and ACTIVE / TRUE BYPASS state untouched.
     */
    fun hotSwapSlotVariant(slotIndex: Int, variant: NamAssetItem) {
        val currentSlots = _uiState.value.activeScene.slots
        if (slotIndex !in currentSlots.indices) return
        val nativeSlot = resolveNativeNamSlot(slotIndex)
        viewModelScope.launch(Dispatchers.IO) {
            val loaded = if (NativeRigBridge.isNativeAvailable() && slotIndex < MAX_NATIVE_SLOTS) {
                NativeRigBridge.loadSlotNamFromFile(nativeSlot, variant.filePath, 48000.0)
            } else {
                true
            }
            if (loaded) {
                val slots = _uiState.value.activeScene.slots.toMutableList()
                val current = slots[slotIndex]
                slots[slotIndex] = current.copy(
                    namModelName = variant.name,
                    namFilePath = variant.filePath,
                    namModelWeightBadge = variant.modelWeightBadge,
                    dspKind = null,
                    namGroupId = variant.groupId,
                    namGroupTitle = variant.groupTitle,
                    namVariantLabel = variant.variantLabel,
                    cabSpeakerLayout = variant.cabSpeakerLayout
                )
                _uiState.update {
                    it.copy(activeScene = it.activeScene.copy(slots = slots, isDirty = true))
                }
            }
        }
    }

    private fun pushSceneToNative(scene: RigScene) {
        if (!NativeRigBridge.isNativeAvailable()) return
        val io = _uiState.value.masterIo
        NativeRigBridge.setMasterIo(
            io.inputGainDb, io.outputGainDb,
            io.inputEqEnabled, io.lowDb, io.midDb, io.highDb
        )
        NativeRigBridge.setInputGate(io.inputGateEnabled, io.inputGateThresholdDb)
        val orderArray = (if (scene.routingOrder.isNotEmpty()) scene.routingOrder else (0 until MAX_NATIVE_SLOTS).toList())
            .take(MAX_NATIVE_SLOTS)
            .map { it.coerceIn(0, MAX_NATIVE_SLOTS - 1) }
            .toIntArray()
        NativeRigBridge.setSlotOrder(orderArray)

        for (nativeSlot in 0 until MAX_NATIVE_SLOTS) {
            val slot = scene.slots.getOrNull(nativeSlot)
            if (slot == null) {
                NativeRigBridge.setSlotConfig(
                    nativeSlot,
                    SlotModuleType.NONE.nativeValue,
                    SlotBypassState.TRUE_BYPASS.nativeValue,
                    false,
                    -55.0f
                )
                NativeRigBridge.setSlotEqEnabled(nativeSlot, false)
                NativeRigBridge.clearSlotNamModel(nativeSlot)
            } else {
                val cat = CenasCategory.fromSlot(slot, _uiState.value.acervoItems)
                val allowGate = cat.controls.hasNoiseGate && slot.gateEnabled
                val allowEq = cat.controls.hasToneStack && slot.eqEnabled
                NativeRigBridge.setSlotConfig(
                    nativeSlot,
                    slot.moduleType.nativeValue,
                    slot.bypassState.nativeValue,
                    allowGate,
                    slot.gateThresholdDb
                )
                NativeRigBridge.setSlotEqEnabled(nativeSlot, allowEq)
                KnobIndex.entries.forEach { knob ->
                    NativeRigBridge.setSlotKnob(nativeSlot, knob.index, slot.knobValue(knob))
                }
                val path = slot.namFilePath
                if (!path.isNullOrBlank()) {
                    val desiredSize = if (_uiState.value.ecoModeEnabled ||
                        (_uiState.value.autoEcoProtection && scene.slots.count {
                            it.bypassState == SlotBypassState.ACTIVE && !it.namFilePath.isNullOrBlank()
                        } >= 2)
                    ) 0.5f else slot.slimmableSize
                    viewModelScope.launch(Dispatchers.IO) {
                        NativeRigBridge.setSlotSlimmableSize(nativeSlot, desiredSize)
                        NativeRigBridge.loadSlotNamFromFile(nativeSlot, path, 48000.0)
                    }
                } else {
                    NativeRigBridge.clearSlotNamModel(nativeSlot)
                }
            }
        }
        applyAdaptivePolicy()
        syncNativeChainAndDsp()
    }

    override fun onCleared() {
        super.onCleared()
        runCatching { audioManager?.unregisterAudioDeviceCallback(audioDeviceCallback) }
        CordexAudioService.stop(getApplication())
        if (NativeRigBridge.isNativeAvailable()) {
            NativeRigBridge.setRunning(false)
            NativeRigBridge.stopAudioHost()
        }
    }
}
