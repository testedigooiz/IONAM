import React from 'react';
import { AlertTriangle, Edit3, Save, Trash2 } from 'lucide-react';
import {
  LATENCY_WARNING_THRESHOLD_MS,
  RigScene,
  TARGET_PRESET_LATENCY_MS,
  TelemetrySnapshot,
} from '../../model/rigModels';
import { CordexStrings } from '../../i18n/cordexStrings';

interface SceneTopBarProps {
  strings: CordexStrings;
  activeScene: RigScene;
  canDeleteScene: boolean;
  activeModuleCount: number;
  engineRunning: boolean;
  telemetry: TelemetrySnapshot;
  ecoModeEnabled: boolean;
  onToggleEcoMode: (enabled: boolean) => void;
  onOpenRename: () => void;
  onDeleteScene: (sceneId: string) => void;
  onSaveScene: () => void;
}

export const SceneTopBar: React.FC<SceneTopBarProps> = ({
  strings,
  activeScene,
  canDeleteScene,
  activeModuleCount,
  engineRunning,
  telemetry,
  ecoModeEnabled,
  onToggleEcoMode,
  onOpenRename,
  onDeleteScene,
  onSaveScene,
}) => {
  const isHighLatency = engineRunning && telemetry.latencyMs >= LATENCY_WARNING_THRESHOLD_MS;
  const isAbovePresetTarget = engineRunning && telemetry.latencyMs > TARGET_PRESET_LATENCY_MS;

  return (
    <div className="h-[46px] [@media(max-height:500px)]:h-[36px] px-4 [@media(max-height:500px)]:px-2.5 border-b flex items-center justify-between gap-2 sm:gap-4 shrink-0 bg-[#10141A] border-[#242C38]">
      {/* Left: Active Scene Label & Actions */}
      <div className="flex items-center gap-1.5 sm:gap-2 min-w-0 flex-1">
        <div className="flex items-center gap-2 min-w-0">
          <span className="text-xs font-bold text-slate-100 truncate max-w-[190px] [@media(max-width:640px)]:max-w-[125px]">
            {activeScene.name}
          </span>
          <span className="font-mono-tech text-[10px] font-semibold text-slate-400 shrink-0">
            SUB {activeScene.activeSubScene}
          </span>
        </div>

        <button
          type="button"
          onClick={onOpenRename}
          aria-label={strings.isEn ? 'Rename scene' : 'Renomear cena'}
          className="h-8 w-8 [@media(max-height:500px)]:h-7 [@media(max-height:500px)]:w-7 rounded-lg border flex items-center justify-center cursor-pointer bg-[#161B23] border-[#2A3342] text-slate-300 hover:text-white hover:bg-[#283242] hover:border-white transition-all shrink-0"
          title={strings.isEn ? 'Rename scene' : 'Renomear cena'}
        >
          <Edit3 className="w-3.5 h-3.5" />
        </button>

        {canDeleteScene && (
          <button
            type="button"
            onClick={() => onDeleteScene(activeScene.id)}
            aria-label={strings.isEn ? 'Delete scene' : 'Excluir cena'}
            className="h-8 w-8 [@media(max-height:500px)]:h-7 [@media(max-height:500px)]:w-7 rounded-lg border flex items-center justify-center cursor-pointer bg-[#161B23] border-[#2A3342] text-slate-300 hover:text-white hover:bg-[#B91C1C] hover:border-[#EF4444] transition-colors shrink-0"
            title={strings.isEn ? 'Delete scene' : 'Excluir cena'}
          >
            <Trash2 className="w-3.5 h-3.5" />
          </button>
        )}
      </div>

      {/* Center: Clean Signal Metadata & Latency */}
      <div className="hidden md:flex items-center gap-2 text-[11px] font-mono-tech text-slate-400 tnum whitespace-nowrap shrink-0">
        <span>
          {activeModuleCount} {strings.isEn ? 'blocks' : 'blocos'}
        </span>
        <span aria-hidden="true">·</span>
        <span>{strings.isEn ? 'Target ≤ 20 ms' : 'Meta ≤ 20 ms'}</span>
        <span aria-hidden="true">·</span>
        <span
          className={
            !engineRunning
              ? 'text-slate-400'
              : isHighLatency
                ? 'text-rose-400 font-bold'
                : isAbovePresetTarget
                  ? 'text-slate-200 font-semibold'
                  : 'text-emerald-400 font-semibold'
          }
        >
          {engineRunning ? `${telemetry.latencyMs.toFixed(1)} ms${isHighLatency ? ' ⚠' : ''}` : 'Standby'}
        </span>
        {(engineRunning || ecoModeEnabled) && (
          <button
            type="button"
            onClick={() => onToggleEcoMode(!ecoModeEnabled)}
            title={
              ecoModeEnabled
                ? strings.isEn
                  ? 'Eco Mode active (click to disable)'
                  : 'Modo Eco ativo (clique para desativar)'
                : strings.isEn
                  ? 'Enable Eco Mode to reduce DSP latency'
                  : 'Ativar Modo Eco para reduzir carga e latência DSP'
            }
            className={`ml-1 h-6 px-2 rounded text-[10px] font-bold flex items-center gap-1 cursor-pointer border transition-colors ${
              ecoModeEnabled
                ? 'bg-white border-white text-[#0B0D10] hover:bg-slate-200'
                : 'bg-[#181E27] border-[#2E3847] text-slate-300 hover:bg-[#242C38] hover:border-white hover:text-white'
            }`}
          >
            {isHighLatency && !ecoModeEnabled && (
              <AlertTriangle className="w-3 h-3 text-rose-400 shrink-0" />
            )}
            {ecoModeEnabled ? 'ECO ON' : 'ECO'}
          </button>
        )}
      </div>

      {/* Right: Primary Save CTA */}
      <div className="flex items-center gap-2 shrink-0">
        <button
          type="button"
          onClick={onSaveScene}
          className={`h-8 [@media(max-height:500px)]:h-7 px-3 sm:px-4 rounded-lg text-xs font-bold flex items-center gap-1.5 cursor-pointer transition-all whitespace-nowrap shrink-0 ${
            activeScene.isDirty
              ? 'bg-white text-[#0B0D10] hover:bg-slate-200'
              : 'bg-[#181E27] border border-[#2E3847] text-slate-200 hover:bg-[#283242] hover:border-white hover:text-white'
          }`}
        >
          <Save className="w-3.5 h-3.5" />
          {strings.isEn ? 'Save' : 'Salvar'}
        </button>
      </div>
    </div>
  );
};
