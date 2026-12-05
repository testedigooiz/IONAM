import React from 'react';
import { X } from 'lucide-react';
import { APP_CHANNEL_LABELS, AppChannelMode } from '../model/rigModels';
import { FeatureGateEvaluator, FeatureStage } from '../feature/featureRegistry';

interface BetaLabModalProps {
  channelMode: AppChannelMode;
  hasBetaPass: boolean;
  isDebugBuild: boolean;
  isEn: boolean;
  onSetChannelMode: (mode: AppChannelMode) => void;
  onSetDebugBetaPass: (enabled: boolean) => void;
  onClose: () => void;
}

export const BetaLabModal: React.FC<BetaLabModalProps> = ({
  channelMode,
  hasBetaPass,
  isDebugBuild,
  isEn,
  onSetChannelMode,
  onSetDebugBetaPass,
  onClose,
}) => {
  const visibleFeatures = FeatureGateEvaluator.visibleFeatures(channelMode, isDebugBuild);
  const isBetaLab = channelMode === AppChannelMode.BETA_LAB;

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-[#07090D] p-3 [@media(max-height:500px)]:p-2">
      <div className="w-full max-w-3xl max-h-[94vh] rounded-xl border border-[#5A6B7E] bg-[#1A2028] text-slate-100 shadow-2xl overflow-hidden flex flex-col">
        {/* Header */}
        <div className="flex items-center justify-between px-4 py-2.5 [@media(max-height:500px)]:py-1.5 border-b border-slate-700 bg-[#12171D] shrink-0">
          <div className="flex items-center gap-2 min-w-0">
            <span className="font-mono-tech text-xs font-bold tracking-wider uppercase truncate">
              {isEn ? 'DEVELOPMENT CHANNEL • BETA LAB' : 'CANAL DE VERSÃO • BETA LAB'}
            </span>
            <span
              className={`px-2 py-0.5 rounded font-mono-tech text-[9px] font-bold shrink-0 border ${
                isBetaLab
                  ? 'bg-[#0369A1] border-[#38BDF8] text-white'
                  : 'bg-[#283242] border-white text-white'
              }`}
            >
              {APP_CHANNEL_LABELS[channelMode]}
            </span>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label={isEn ? 'Close Beta Lab' : 'Fechar Beta Lab'}
            className="p-1 rounded hover:bg-slate-800 text-slate-300 cursor-pointer"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        {/* Body: 2-Column Landscape Split */}
        <div className="p-3.5 [@media(max-height:500px)]:p-2.5 grid grid-cols-[0.85fr_1.15fr] gap-3 [@media(max-height:500px)]:gap-2 overflow-y-auto min-h-0">
          {/* Left column: Switcher + Beta Pass */}
          <div className="flex flex-col gap-2.5 justify-between">
            <div className="grid grid-cols-1 gap-2">
              {([AppChannelMode.RELEASE, AppChannelMode.BETA_LAB] as const).map((mode) => {
                const selected = channelMode === mode;
                const isBeta = mode === AppChannelMode.BETA_LAB;
                return (
                  <button
                    key={mode}
                    type="button"
                    onClick={() => onSetChannelMode(mode)}
                    className={`p-2.5 rounded-lg border text-left cursor-pointer transition-all ${
                      selected
                        ? isBeta
                          ? 'bg-[#0C4A6E] border-[#38BDF8]'
                          : 'bg-[#283242] border-white'
                        : 'bg-[#12171D] border-slate-700 hover:bg-[#1E2633] hover:border-white'
                    }`}
                  >
                    <div
                      className={`font-mono-tech text-[11px] font-bold ${
                        selected ? 'text-white' : 'text-slate-100'
                      }`}
                    >
                      {APP_CHANNEL_LABELS[mode]}
                    </div>
                    <div className="text-[10px] text-slate-400 truncate">
                      {mode === AppChannelMode.RELEASE
                        ? isEn
                          ? 'Built & validated'
                          : 'Buildado e estável'
                        : isEn
                          ? 'Early access modules'
                          : 'Em desenvolvimento'}
                    </div>
                  </button>
                );
              })}
            </div>

            <div
              className={`rounded-lg border p-2.5 flex items-center justify-between gap-2 bg-[#12171D] ${
                hasBetaPass ? 'border-sky-400' : 'border-slate-700'
              }`}
            >
              <div className="min-w-0 flex-1">
                <div
                  className={`font-mono-tech text-[10px] font-bold ${
                    hasBetaPass ? 'text-sky-300' : 'text-slate-100'
                  }`}
                >
                  {hasBetaPass ? 'BETA PASS • ATIVO' : 'BETA PASS • EARLY ACCESS'}
                </div>
                <div className="text-[9.5px] text-slate-400 mt-0.5 leading-snug">
                  {isEn
                    ? 'Paid in BETA, free once promoted to RELEASE.'
                    : 'Pago na fase BETA; gratuito ao chegar na RELEASE.'}
                </div>
              </div>

              {isDebugBuild ? (
                <label className="flex flex-col items-end gap-1 cursor-pointer shrink-0">
                  <span className="font-mono-tech text-[8px] font-bold text-sky-400">DEBUG SIM</span>
                  <input
                    type="checkbox"
                    checked={hasBetaPass}
                    onChange={(e) => onSetDebugBetaPass(e.target.checked)}
                    className="accent-sky-400 w-4 h-4 cursor-pointer"
                  />
                </label>
              ) : (
                <span
                  className={`px-2 py-1 rounded font-mono-tech text-[9px] font-bold bg-[#252D36] shrink-0 ${
                    hasBetaPass ? 'text-emerald-400' : 'text-slate-400'
                  }`}
                >
                  {hasBetaPass ? 'UNLOCKED' : 'PLAY BILLING'}
                </span>
              )}
            </div>
          </div>

          {/* Right column: Feature registry list */}
          <div className="flex flex-col gap-1.5">
            {visibleFeatures.map((feature) => {
              const unlocked = FeatureGateEvaluator.isUnlocked(
                feature,
                channelMode,
                hasBetaPass,
                isDebugBuild
              );
              const stageBadge =
                feature.stage === FeatureStage.STABLE
                  ? 'STABLE'
                  : feature.stage === FeatureStage.BETA
                    ? feature.monetizedInBeta
                      ? 'BETA • PASS'
                      : 'BETA'
                    : 'DEV';
              const stageColor =
                feature.stage === FeatureStage.STABLE
                  ? 'text-emerald-400'
                  : feature.stage === FeatureStage.BETA
                    ? 'text-sky-300'
                    : 'text-slate-300';

              return (
                <div
                  key={feature.id}
                  className="rounded-lg border border-[#334155] bg-[#12171D] px-2.5 py-1.5 flex items-center justify-between gap-2"
                >
                  <div className="min-w-0 flex-1">
                    <div className="flex items-center gap-1.5">
                      <span className={`font-mono-tech text-[8.5px] font-bold shrink-0 ${stageColor}`}>
                        {stageBadge}
                      </span>
                      <span className="text-[10.5px] font-semibold text-slate-100 truncate">
                        {isEn ? feature.titleEn : feature.titlePt}
                      </span>
                    </div>
                    <div className="text-[9.5px] text-slate-400 truncate">
                      {isEn ? feature.descriptionEn : feature.descriptionPt}
                    </div>
                  </div>
                  <span
                    className={`font-mono-tech text-[8.5px] font-bold shrink-0 ${
                      unlocked ? 'text-[#22FF9E]' : 'text-slate-400'
                    }`}
                  >
                    {unlocked ? 'ATIVO' : 'LOCKED'}
                  </span>
                </div>
              );
            })}
          </div>
        </div>

        {/* Footer */}
        <div className="px-4 py-2 border-t border-slate-800 bg-[#12171D] flex justify-end">
          <button
            type="button"
            onClick={onClose}
            className="px-3 py-1 rounded font-mono-tech text-xs font-bold text-white bg-[#1D2430] hover:bg-[#283242] cursor-pointer transition-colors"
          >
            {isEn ? 'CLOSE' : 'FECHAR'}
          </button>
        </div>
      </div>
    </div>
  );
};
