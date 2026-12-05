import React from 'react';
import { Sparkles } from 'lucide-react';
import { NamAssetItem, RigScene } from '../../model/rigModels';
import { CordexStrings } from '../../i18n/cordexStrings';
import { VintageJewelLed } from '../../components/HardwareIcons';
import { summarizeSubScene } from './cenasChainLogic';

interface SubSceneFootbarProps {
  strings: CordexStrings;
  activeScene: RigScene;
  acervoItems: NamAssetItem[];
  presetsOpen: boolean;
  onSelectSubScene: (sub: 'A' | 'B' | 'C') => void;
  onTogglePresets: () => void;
}

export const SubSceneFootbar: React.FC<SubSceneFootbarProps> = ({
  strings,
  activeScene,
  acervoItems,
  presetsOpen,
  onSelectSubScene,
  onTogglePresets,
}) => {
  const subs: Array<'A' | 'B' | 'C'> = ['A', 'B', 'C'];

  return (
    <div
      className="shrink-0 px-4 py-2 [@media(max-height:500px)]:px-2 [@media(max-height:500px)]:py-1 border-t bg-[#0E1116] border-[#222936] flex items-center gap-2"
      role="tablist"
      aria-label={strings.isEn ? 'Scene A B C footswitches' : 'Cenas A B C'}
    >
      {/* Pure A / B / C Footswitches */}
      <div className="flex-1 min-w-0 grid grid-cols-3 gap-1.5 sm:gap-2.5">
        {subs.map((subId) => {
          const isActive = activeScene.activeSubScene === subId;
          const summary = summarizeSubScene(activeScene.subScenes[subId], acervoItems);

          return (
            <button
              key={subId}
              type="button"
              role="tab"
              aria-selected={isActive}
              aria-label={`Cena ${subId}`}
              onClick={() => onSelectSubScene(subId)}
              className={`min-w-0 overflow-hidden h-[46px] [@media(max-height:500px)]:h-[38px] px-2 sm:px-4 rounded-xl border flex items-center justify-between gap-1.5 sm:gap-3 text-left cursor-pointer transition-all ${
                isActive
                  ? 'cordex-subscene-active-pulse text-[#032217]'
                  : 'bg-[#141820] border-[#252D3B] text-slate-300 hover:bg-[#242C38] hover:border-white hover:text-white'
              }`}
            >
              <div className="flex items-center gap-1.5 sm:gap-3 min-w-0">
                <div
                  className={`w-5 h-5 sm:w-7 sm:h-7 rounded-full border flex items-center justify-center shrink-0 ${
                    isActive
                      ? 'bg-[#042116] border-[#042116]'
                      : 'bg-[#0E1116] border-slate-700'
                  }`}
                >
                  <VintageJewelLed active={isActive} activeColor="#22FF9E" size={9} />
                </div>
                <div className="min-w-0">
                  <div className="font-mono-tech text-xs font-extrabold tracking-wider leading-tight">
                    {subId}
                  </div>
                  <div
                    className={`text-[10px] font-semibold truncate leading-tight ${
                      isActive ? 'text-[#052E1E]' : 'text-slate-400'
                    }`}
                  >
                    {summary.totalCount === 0
                      ? strings.isEn
                        ? 'Empty'
                        : 'Vazia'
                      : `${summary.activeCount}/${summary.totalCount}`}
                  </div>
                </div>
              </div>

              <span
                className={`hidden sm:inline font-mono-tech text-[10px] font-extrabold uppercase shrink-0 ${
                  isActive ? 'text-[#032217]' : 'text-slate-500'
                }`}
              >
                {isActive ? (strings.isEn ? 'ON' : 'ATIVA') : 'STANDBY'}
              </span>
            </button>
          );
        })}
      </div>

      {/* Recommended Presets Slot next to C */}
      <button
        type="button"
        onClick={onTogglePresets}
        aria-label={strings.isEn ? 'Recommended presets' : 'Presets recomendados'}
        className={`h-[46px] [@media(max-height:500px)]:h-[38px] px-2.5 sm:px-4 rounded-xl border flex items-center gap-1.5 sm:gap-2 cursor-pointer transition-all shrink-0 ${
          presetsOpen
            ? 'bg-white border-white text-[#0E1318]'
            : 'bg-[#141820] border-[#252D3B] text-slate-300 hover:bg-[#242C38] hover:border-white hover:text-white'
        }`}
      >
        <Sparkles className={`w-3.5 h-3.5 sm:w-4 sm:h-4 shrink-0 ${presetsOpen ? 'text-[#0E1318]' : 'text-white'}`} />
        <div className="text-left leading-tight">
          <div className="font-mono-tech text-[10px] sm:text-[11px] font-bold">
            PRESETS
          </div>
          <div
            className={`hidden sm:block text-[10px] ${
              presetsOpen ? 'text-[#334155]' : 'text-slate-400'
            }`}
          >
            {strings.isEn ? 'Recommended' : 'Recomendados'}
          </div>
        </div>
      </button>
    </div>
  );
};
