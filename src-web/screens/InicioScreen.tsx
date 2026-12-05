import React, { useState } from 'react';
import { Info, Mic, Power, Radio, Shield, X } from 'lucide-react';
import {
  AudioInputSourceMode,
  InputRouteMode,
  MasterIoState,
  OutputRouteMode,
  RigScene,
  TelemetrySnapshot,
} from '../model/rigModels';
import { CordexStrings } from '../i18n/cordexStrings';
import { AmpKnob } from '../components/RotaryKnob';
import { HardwareMeterBar } from '../components/HardwareMeterBar';
import { VintageJewelLed } from '../components/HardwareIcons';
import { useCompactViewportHeight } from '../hooks/useCompactViewportHeight';

interface InicioScreenProps {
  strings: CordexStrings;
  engineRunning: boolean;
  audioInputSourceMode: AudioInputSourceMode;
  activeInputLabel: string;
  activeOutputLabel: string;
  inputRoute: InputRouteMode;
  outputRoute: OutputRouteMode;
  activeScene: RigScene;
  telemetry: TelemetrySnapshot;
  onToggleEngine: () => void;
  onChangeInputSourceMode: (mode: AudioInputSourceMode) => void;
  onChangeInputRoute: (mode: InputRouteMode) => void;
  onChangeOutputRoute: (mode: OutputRouteMode) => void;
  onUpdateMasterIo: (patch: Partial<MasterIoState>) => void;
}

export const InicioScreen: React.FC<InicioScreenProps> = ({
  strings,
  engineRunning,
  audioInputSourceMode,
  activeInputLabel,
  activeOutputLabel,
  inputRoute,
  outputRoute,
  activeScene,
  telemetry,
  onToggleEngine,
  onChangeInputSourceMode,
  onChangeInputRoute,
  onChangeOutputRoute,
  onUpdateMasterIo,
}) => {
  const [showEngineInfo, setShowEngineInfo] = useState(false);
  const isCompactHeight = useCompactViewportHeight();
  const knobSize = isCompactHeight ? 38 : 62;

  const cardClass = 'bg-[#252D36] border border-[#4B5B73] text-slate-100';
  const oledClass = 'bg-[#12171D] border border-slate-700 text-slate-100';

  const inputModes: InputRouteMode[] = [
    InputRouteMode.AUTO,
    InputRouteMode.USB,
    InputRouteMode.P2,
    InputRouteMode.MIC,
    InputRouteMode.BL,
  ];
  const outputModes: OutputRouteMode[] = [
    OutputRouteMode.AUTO,
    OutputRouteMode.USB,
    OutputRouteMode.P2,
    OutputRouteMode.SPEAKER,
    OutputRouteMode.BL,
  ];

  return (
    <div className="h-full w-full overflow-hidden p-2.5 [@media(max-height:500px)]:p-1.5">
      <div className="w-full h-full flex flex-col gap-2.5 [@media(max-height:500px)]:gap-1.5 min-h-0">
        {/* TOP ROW (50% / 50% side by side): Standby Mode (Left) + Audio I/O Routing (Right) */}
        <div className="flex-1 min-h-0 grid grid-cols-2 gap-2.5 [@media(max-height:500px)]:gap-1.5">
          {/* Top Left: Standby / Engine Power */}
          <div
            className={`h-full min-h-0 rounded-xl p-3 [@media(max-height:500px)]:p-2 flex flex-col justify-between gap-2 [@media(max-height:500px)]:gap-1 overflow-hidden ${cardClass}`}
          >
            <div className="flex items-center justify-between gap-2">
              <div className="flex items-center gap-2 min-w-0">
                <VintageJewelLed active={engineRunning} activeColor="#22FF9E" size={isCompactHeight ? 9 : 11} />
                <div className="min-w-0">
                  <div className="font-mono-tech text-[9px] [@media(max-height:500px)]:text-[8px] font-bold tracking-wider uppercase text-[#94A3B8] truncate">
                    DSP • 48kHz
                  </div>
                  <div className="text-xs [@media(max-height:500px)]:text-[10.5px] font-bold truncate">
                    {engineRunning
                      ? strings.isEn
                        ? 'AUDIO LIVE'
                        : 'ÁUDIO ATIVO'
                      : strings.isEn
                        ? 'STANDBY MODE'
                        : 'MODO STANDBY'}
                  </div>
                </div>
              </div>

              <div className="flex items-center gap-1 shrink-0">
                <button
                  type="button"
                  onClick={() => setShowEngineInfo(true)}
                  aria-label="Engine Info"
                  className="p-1.5 [@media(max-height:500px)]:p-1 rounded-lg border cursor-pointer bg-[#1B222A] border-slate-600 text-slate-300 hover:bg-[#283242] hover:border-white hover:text-white transition-all"
                  title="Engine Info"
                >
                  <Info className="w-3.5 h-3.5 [@media(max-height:500px)]:w-3 [@media(max-height:500px)]:h-3" />
                </button>
                <button
                  type="button"
                  onClick={onToggleEngine}
                  className={`px-2.5 [@media(max-height:500px)]:px-2 py-1.5 [@media(max-height:500px)]:py-0.5 rounded-lg font-mono-tech text-[10.5px] [@media(max-height:500px)]:text-[9.5px] font-bold flex items-center gap-1 cursor-pointer transition-all whitespace-nowrap shrink-0 ${
                    engineRunning
                      ? 'bg-emerald-500 text-[#0B120E] hover:bg-emerald-400'
                      : 'bg-[#323E4B] text-slate-100 border border-[#94A3B8] hover:bg-[#3B4859] hover:border-white hover:text-white'
                  }`}
                >
                  <Power className="w-3.5 h-3.5 [@media(max-height:500px)]:w-3 [@media(max-height:500px)]:h-3" />
                  {engineRunning ? 'LIVE' : 'STANDBY'}
                </button>
              </div>
            </div>

            {/* Signal Source */}
            <div className="grid grid-cols-2 gap-1.5">
              <button
                type="button"
                onClick={() => onChangeInputSourceMode('test-riff')}
                className={`px-2 py-1.5 [@media(max-height:500px)]:py-0.5 rounded-lg text-[10px] [@media(max-height:500px)]:text-[9px] font-bold flex items-center justify-center gap-1.5 cursor-pointer border transition-all truncate ${
                  audioInputSourceMode === 'test-riff'
                    ? 'bg-white text-[#0E1318] border-white'
                    : 'bg-[#1A2028] border-slate-700 text-slate-300 hover:bg-[#283242] hover:border-white hover:text-white'
                }`}
              >
                <Radio className="w-3 h-3 shrink-0" />
                <span className="truncate">{strings.isEn ? 'DI Test Riff' : 'Riff DI'}</span>
              </button>
              <button
                type="button"
                onClick={() => onChangeInputSourceMode('mic')}
                className={`px-2 py-1.5 [@media(max-height:500px)]:py-0.5 rounded-lg text-[10px] [@media(max-height:500px)]:text-[9px] font-bold flex items-center justify-center gap-1.5 cursor-pointer border transition-all truncate ${
                  audioInputSourceMode === 'mic'
                    ? 'bg-white text-[#0E1318] border-white'
                    : 'bg-[#1A2028] border-slate-700 text-slate-300 hover:bg-[#283242] hover:border-white hover:text-white'
                }`}
              >
                <Mic className="w-3 h-3 shrink-0" />
                <span className="truncate">Interface / Mic</span>
              </button>
            </div>

            {/* Live Meters */}
            <div className="grid grid-cols-2 gap-2.5">
              <HardwareMeterBar dbfs={telemetry.guitarInDbfs} label="IN" compact />
              <HardwareMeterBar dbfs={telemetry.masterOutDbfs} label="OUT" compact />
            </div>
          </div>

          {/* Top Right: Audio I/O Routing */}
          <div
            className={`h-full min-h-0 rounded-xl p-3 [@media(max-height:500px)]:p-2 flex flex-col justify-between gap-2 [@media(max-height:500px)]:gap-1 overflow-hidden ${cardClass}`}
          >
            <div className="font-mono-tech text-[9.5px] [@media(max-height:500px)]:text-[8.5px] font-bold tracking-widest uppercase text-[#94A3B8]">
              {strings.isEn ? 'AUDIO I/O ROUTING' : 'ROTEAMENTO ÁUDIO I/O'}
            </div>

            <div className="flex-1 flex flex-col justify-evenly gap-2 [@media(max-height:500px)]:gap-1 min-h-0">
              <div className="flex flex-col gap-1.5 [@media(max-height:500px)]:gap-0.5">
                <div
                  className={`rounded px-2.5 py-1.5 [@media(max-height:500px)]:py-0.5 flex items-center justify-between text-[10px] [@media(max-height:500px)]:text-[9px] ${oledClass}`}
                >
                  <span className="font-mono-tech text-[9px] font-bold text-white">IN</span>
                  <span className="font-mono-tech truncate max-w-[78%]">{activeInputLabel}</span>
                </div>
                <div className="grid grid-cols-5 gap-1">
                  {inputModes.map((mode) => (
                    <button
                      key={mode}
                      type="button"
                      onClick={() => onChangeInputRoute(mode)}
                      className={`py-1.5 [@media(max-height:500px)]:py-0.5 rounded text-[9px] [@media(max-height:500px)]:text-[8px] font-mono-tech font-bold cursor-pointer truncate border transition-all ${
                        inputRoute === mode
                          ? 'bg-white text-[#0E1318] border-white'
                          : 'bg-[#1A2028] border-slate-700 text-slate-300 hover:bg-[#283242] hover:border-white hover:text-white'
                      }`}
                    >
                      {mode}
                    </button>
                  ))}
                </div>
              </div>

              <div className="flex flex-col gap-1.5 [@media(max-height:500px)]:gap-0.5">
                <div
                  className={`rounded px-2.5 py-1.5 [@media(max-height:500px)]:py-0.5 flex items-center justify-between text-[10px] [@media(max-height:500px)]:text-[9px] ${oledClass}`}
                >
                  <span className="font-mono-tech text-[9px] font-bold text-slate-200">OUT</span>
                  <span className="font-mono-tech truncate max-w-[78%]">{activeOutputLabel}</span>
                </div>
                <div className="grid grid-cols-5 gap-1">
                  {outputModes.map((mode) => (
                    <button
                      key={mode}
                      type="button"
                      onClick={() => onChangeOutputRoute(mode)}
                      className={`py-1.5 [@media(max-height:500px)]:py-0.5 rounded text-[9px] [@media(max-height:500px)]:text-[8px] font-mono-tech font-bold cursor-pointer truncate border transition-all ${
                        outputRoute === mode
                          ? 'bg-white text-[#0E1318] border-white'
                          : 'bg-[#1A2028] border-slate-700 text-slate-300 hover:bg-[#283242] hover:border-white hover:text-white'
                      }`}
                    >
                      {mode}
                    </button>
                  ))}
                </div>
              </div>
            </div>
          </div>
        </div>

        {/* BOTTOM ROW (100% Width): Full-Width Horizontal Master I/O & Input Tone Stack */}
        <div
          className={`shrink-0 rounded-xl p-2.5 sm:px-4 [@media(max-height:500px)]:p-1.5 flex flex-col gap-2 [@media(max-height:500px)]:gap-1 overflow-hidden ${cardClass}`}
        >
          <div className="flex items-center justify-between gap-2 shrink-0">
            <div className="min-w-0 flex items-center gap-1.5">
              <span className="font-mono-tech text-[9.5px] [@media(max-height:500px)]:text-[8px] font-bold tracking-wider uppercase text-[#94A3B8] shrink-0">
                MASTER I/O
              </span>
              <span className="text-[11px] [@media(max-height:500px)]:text-[9px] font-bold text-slate-100 truncate">
                · {activeScene.name}
              </span>
            </div>

            <div className="flex items-center gap-1.5 shrink-0">
              <button
                type="button"
                onClick={() => onUpdateMasterIo({ inputGateEnabled: !activeScene.masterIo.inputGateEnabled })}
                className={`px-2.5 [@media(max-height:500px)]:px-1.5 py-0.5 rounded font-mono-tech text-[9.5px] [@media(max-height:500px)]:text-[8px] font-bold cursor-pointer border transition-all whitespace-nowrap shrink-0 ${
                  activeScene.masterIo.inputGateEnabled
                    ? 'bg-white text-[#0E1318] border-white hover:bg-slate-200'
                    : 'bg-[#1A2028] border-slate-700 text-slate-400 hover:bg-[#283242] hover:border-white hover:text-white'
                }`}
              >
                GATE {activeScene.masterIo.inputGateEnabled ? 'ON' : 'OFF'}
              </button>
              <button
                type="button"
                onClick={() => onUpdateMasterIo({ inputEqEnabled: !activeScene.masterIo.inputEqEnabled })}
                className={`px-2.5 [@media(max-height:500px)]:px-1.5 py-0.5 rounded font-mono-tech text-[9.5px] [@media(max-height:500px)]:text-[8px] font-bold cursor-pointer border transition-all whitespace-nowrap shrink-0 ${
                  activeScene.masterIo.inputEqEnabled
                    ? 'bg-white text-[#0E1318] border-white hover:bg-slate-200'
                    : 'bg-[#1A2028] border-slate-700 text-slate-400 hover:bg-[#283242] hover:border-white hover:text-white'
                }`}
              >
                EQ {activeScene.masterIo.inputEqEnabled ? 'ON' : 'OFF'}
              </button>
            </div>
          </div>

          <div className="grid grid-cols-6 gap-2 [@media(max-height:500px)]:gap-1 items-center justify-items-center">
            <AmpKnob
              label="IN GAIN"
              value={activeScene.masterIo.inputGainDb}
              min={-24}
              max={24}
              step={0.5}
              unit="dB"
              size={knobSize}
              onChange={(v) => onUpdateMasterIo({ inputGainDb: v })}
            />
            <AmpKnob
              label={strings.isEn ? 'LOW' : 'GRAVE'}
              value={activeScene.masterIo.lowDb}
              min={-12}
              max={12}
              step={0.5}
              unit="dB"
              size={knobSize}
              accentColor="#FFFFFF"
              dimmed={!activeScene.masterIo.inputEqEnabled}
              onChange={(v) => onUpdateMasterIo({ lowDb: v })}
            />
            <AmpKnob
              label={strings.isEn ? 'MID' : 'MÉDIO'}
              value={activeScene.masterIo.midDb}
              min={-12}
              max={12}
              step={0.5}
              unit="dB"
              size={knobSize}
              accentColor="#FFFFFF"
              dimmed={!activeScene.masterIo.inputEqEnabled}
              onChange={(v) => onUpdateMasterIo({ midDb: v })}
            />
            <AmpKnob
              label={strings.isEn ? 'HIGH' : 'AGUDO'}
              value={activeScene.masterIo.highDb}
              min={-12}
              max={12}
              step={0.5}
              unit="dB"
              size={knobSize}
              accentColor="#FFFFFF"
              dimmed={!activeScene.masterIo.inputEqEnabled}
              onChange={(v) => onUpdateMasterIo({ highDb: v })}
            />
            <AmpKnob
              label="OUT GAIN"
              value={activeScene.masterIo.outputGainDb}
              min={-24}
              max={24}
              step={0.5}
              unit="dB"
              size={knobSize}
              accentColor="#E2E8F0"
              onChange={(v) => onUpdateMasterIo({ outputGainDb: v })}
            />
            {activeScene.masterIo.inputGateEnabled ? (
              <AmpKnob
                label="GATE THR"
                value={activeScene.masterIo.inputGateThresholdDb}
                min={-80}
                max={-20}
                step={1}
                unit="dB"
                decimals={0}
                size={knobSize}
                accentColor="#FFFFFF"
                onChange={(v) => onUpdateMasterIo({ inputGateThresholdDb: v })}
              />
            ) : (
              <button
                type="button"
                onClick={() => onUpdateMasterIo({ inputGateEnabled: true })}
                className={`${
                  isCompactHeight ? 'w-[50px] h-[48px]' : 'w-[68px] h-[68px]'
                } rounded-lg border border-dashed border-slate-600 bg-[#1A2028] flex flex-col items-center justify-center gap-0.5 cursor-pointer hover:bg-[#283242] hover:border-white transition-all`}
                title={strings.isEn ? 'Enable Input Noise Gate' : 'Ativar Noise Gate na entrada'}
              >
                <Shield className="w-3.5 h-3.5 [@media(max-height:500px)]:w-3 [@media(max-height:500px)]:h-3 text-slate-400" />
                <span className="font-mono-tech text-[8.5px] font-bold text-slate-300 leading-none">GATE</span>
                <span className="font-mono-tech text-[7.5px] text-slate-500 leading-none">OFF</span>
              </button>
            )}
          </div>
        </div>
      </div>

      {/* Audio Engine Technical Modal */}
      {showEngineInfo && (
        <div
          onClick={() => setShowEngineInfo(false)}
          className="fixed top-[38px] [@media(max-height:500px)]:top-[32px] inset-x-0 bottom-0 z-50 flex items-center justify-center bg-[#06080B]/70 backdrop-blur-[2px] p-4"
        >
          <div
            onClick={(e) => e.stopPropagation()}
            className="w-full max-w-md rounded-xl border p-4 shadow-2xl bg-[#1A2028] border-[#5A6B7E] text-slate-100"
          >
            <div className="flex items-center justify-between mb-3">
              <span className="font-mono-tech text-xs font-bold uppercase tracking-wider">
                CORDEX AUDIO ENGINE INFO
              </span>
              <button
                type="button"
                onClick={() => setShowEngineInfo(false)}
                aria-label={strings.closeLabel}
                className="p-1 rounded hover:bg-[#2E394B] cursor-pointer"
              >
                <X className="w-4 h-4" />
              </button>
            </div>
            <div className="space-y-2 text-xs font-mono-tech">
              <div>• Host Runtime: Web Audio API (48,000 Hz, Low-Latency Interactive)</div>
              <div>• Chain Capacity: Free-Order Dynamic Chain (NAM/IR + DSP FX • Target ≤ 20ms • Alert ≥ 30ms)</div>
              <div>• Input Conditioning: Noise Gate (OFF default) + 3-Band Input Tone Stack</div>
              <div>• Slot Controls: Pedais (IN/OUT) • Cabeçote/Amp (IN + EQ + Gate + OUT) • Cab/IR (OUT)</div>
              <div>• Pitch Detector: Dual-Window YIN (55–1100 Hz)</div>
              <div>• Latency: {telemetry.latencyMs.toFixed(1)} ms | DSP Load: {telemetry.dspLoadPercent.toFixed(1)}%</div>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
