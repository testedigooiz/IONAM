import React, { useEffect, useRef, useState } from 'react';
import { Play, Square, X } from 'lucide-react';
import { metronomeEngine } from '../audio/webAudioRigEngine';

interface MetronomeSheetProps {
  isOpen: boolean;
  isEn: boolean;
  onClose: () => void;
}

const SIGNATURES = [
  { label: '4/4', beats: 4 },
  { label: '3/4', beats: 3 },
  { label: '6/8', beats: 6 },
];

export const MetronomeSheet: React.FC<MetronomeSheetProps> = ({ isOpen, isEn, onClose }) => {
  const [bpm, setBpm] = useState(120);
  const [beatsPerBar, setBeatsPerBar] = useState(4);
  const [running, setRunning] = useState(false);
  const [currentBeat, setCurrentBeat] = useState(-1);
  const tapTimesRef = useRef<number[]>([]);

  useEffect(() => {
    if (!isOpen && running) {
      metronomeEngine.stop();
      setRunning(false);
      setCurrentBeat(-1);
    }
  }, [isOpen, running]);

  useEffect(() => {
    if (running) {
      metronomeEngine.updateParams(bpm, beatsPerBar);
    }
  }, [bpm, beatsPerBar, running]);

  const toggleRun = () => {
    if (running) {
      metronomeEngine.stop();
      setRunning(false);
      setCurrentBeat(-1);
    } else {
      setRunning(true);
      metronomeEngine.start(bpm, beatsPerBar, (b) => setCurrentBeat(b));
    }
  };

  const adjustBpm = (delta: number) => {
    setBpm((prev) => Math.max(40, Math.min(240, prev + delta)));
  };

  const handleTapTempo = () => {
    const now = performance.now();
    const history = tapTimesRef.current;
    if (history.length > 0 && now - history[history.length - 1] > 2000) {
      tapTimesRef.current = [now];
      return;
    }
    if (history.length > 0 && now - history[history.length - 1] < 200) {
      return; // debounce < 200ms
    }
    const next = [...history, now].slice(-6);
    tapTimesRef.current = next;

    if (next.length >= 2) {
      const intervals: number[] = [];
      for (let i = 1; i < next.length; i++) {
        intervals.push(next[i] - next[i - 1]);
      }
      const sorted = [...intervals].sort((a, b) => a - b);
      const median = sorted[Math.floor(sorted.length / 2)];
      const filtered = intervals.filter((iv) => Math.abs(iv - median) / median <= 0.35);
      const avg = (filtered.length > 0 ? filtered : intervals).reduce((a, b) => a + b, 0) /
        (filtered.length > 0 ? filtered.length : intervals.length);
      const nextBpm = Math.round(60000 / avg);
      setBpm(Math.max(40, Math.min(240, nextBpm)));
    }
  };

  if (!isOpen) return null;

  return (
    <div
      className="fixed top-[38px] [@media(max-height:500px)]:top-[32px] inset-x-0 bottom-0 z-50 flex items-center justify-center bg-[#06080B]/70 backdrop-blur-[2px] p-3 [@media(max-height:500px)]:p-2"
      onClick={() => {
        metronomeEngine.stop();
        setRunning(false);
        onClose();
      }}
    >
      <div
        onClick={(e) => e.stopPropagation()}
        className="w-full max-w-md [@media(max-height:500px)]:max-w-2xl max-h-[94vh] rounded-xl border shadow-2xl overflow-hidden flex flex-col bg-[#1A2028] border-[#5A6B7E] text-slate-100"
      >
        <div className="flex items-center justify-between px-4 py-3 [@media(max-height:500px)]:py-1.5 border-b bg-[#12171D] border-slate-700 shrink-0">
          <span className="font-mono-tech text-xs font-bold tracking-wider uppercase">
            {isEn ? 'STUDIO METRONOME' : 'METRÔNOMO DE ESTÚDIO'}
          </span>
          <button
            type="button"
            aria-label={isEn ? 'Close metronome' : 'Fechar metrônomo'}
            onClick={() => {
              metronomeEngine.stop();
              setRunning(false);
              onClose();
            }}
            className="p-1 rounded hover:bg-[#283242] cursor-pointer"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        <div className="p-4 [@media(max-height:500px)]:p-2.5 flex flex-col [@media(max-height:500px)]:grid [@media(max-height:500px)]:grid-cols-2 gap-4 [@media(max-height:500px)]:gap-2.5 overflow-y-auto min-h-0">
          {/* Left: Beat LEDs + BPM Display & +/- Controls */}
          <div className="flex flex-col gap-3 [@media(max-height:500px)]:gap-2 justify-center">
            <div className="flex items-center justify-center gap-3 py-1">
              {Array.from({ length: beatsPerBar }, (_, idx) => {
                const lit = running && currentBeat === idx;
                const isAccent = idx === 0;
                return (
                  <div
                    key={idx}
                    className="rounded-full transition-all duration-75"
                    style={{
                      width: isAccent ? 18 : 14,
                      height: isAccent ? 18 : 14,
                      backgroundColor: lit
                        ? isAccent
                          ? '#FFFFFF'
                          : '#94A3B8'
                        : '#252D36',
                      boxShadow: lit ? `0 0 12px ${isAccent ? '#FFFFFF' : '#94A3B8'}` : undefined,
                    }}
                  />
                );
              })}
            </div>

            <div className="rounded-xl border p-4 [@media(max-height:500px)]:p-2.5 flex flex-col items-center gap-3 [@media(max-height:500px)]:gap-2 bg-[#12171D] border-slate-700">
              <div className="flex items-baseline gap-2">
                <span className="font-mono-tech text-5xl [@media(max-height:500px)]:text-4xl font-bold tnum">{bpm}</span>
                <span className="font-mono-tech text-xs font-bold text-[#94A3B8]">BPM</span>
              </div>

              <input
                type="range"
                min={40}
                max={240}
                value={bpm}
                onChange={(e) => setBpm(Number(e.target.value))}
                className="w-full accent-white cursor-pointer"
              />

              <div className="grid grid-cols-4 gap-2 w-full">
                {[-5, -1, 1, 5].map((delta) => (
                  <button
                    key={delta}
                    type="button"
                    onClick={() => adjustBpm(delta)}
                    className="py-1.5 [@media(max-height:500px)]:py-1 rounded font-mono-tech text-xs font-bold cursor-pointer transition-all bg-[#252D36] border border-slate-700 text-slate-200 hover:bg-[#283242] hover:border-white hover:text-white"
                  >
                    {delta > 0 ? `+${delta}` : delta}
                  </button>
                ))}
              </div>
            </div>
          </div>

          {/* Right: Time Signature + Tap Tempo + Start/Stop */}
          <div className="flex flex-col justify-between gap-3 [@media(max-height:500px)]:gap-2">
            <div className="flex flex-col gap-1.5">
              <span className="text-[10px] font-mono-tech uppercase font-bold text-[#94A3B8]">
                {isEn ? 'TIME SIGNATURE' : 'COMPASSO'}
              </span>
              <div className="grid grid-cols-3 gap-2">
                {SIGNATURES.map((sig) => {
                  const active = beatsPerBar === sig.beats;
                  return (
                    <button
                      key={sig.label}
                      type="button"
                      onClick={() => setBeatsPerBar(sig.beats)}
                      className={`py-2 [@media(max-height:500px)]:py-1.5 rounded-lg font-mono-tech text-xs font-bold cursor-pointer transition-all ${
                        active
                          ? 'bg-white text-[#0E1318]'
                          : 'bg-[#252D36] border border-slate-700 text-slate-300 hover:bg-[#283242] hover:border-white hover:text-white'
                      }`}
                    >
                      {sig.label}
                    </button>
                  );
                })}
              </div>
            </div>

            <div className="grid grid-cols-2 gap-2">
              <button
                type="button"
                onClick={handleTapTempo}
                className="py-3 [@media(max-height:500px)]:py-2.5 rounded-lg font-mono-tech text-xs font-bold uppercase cursor-pointer transition-all border bg-[#252D36] border-slate-600 text-slate-100 hover:bg-[#283242] hover:border-white active:bg-[#3B485C]"
              >
                TAP TEMPO
              </button>
              <button
                type="button"
                onClick={toggleRun}
                className={`py-3 [@media(max-height:500px)]:py-2.5 rounded-lg font-mono-tech text-xs font-bold uppercase flex items-center justify-center gap-2 cursor-pointer transition-colors ${
                  running ? 'bg-[#B91C1C] text-white hover:bg-[#DC2626]' : 'bg-white text-[#0E1318] hover:bg-slate-200'
                }`}
              >
                {running ? <Square className="w-4 h-4 fill-current" /> : <Play className="w-4 h-4 fill-current" />}
                {running ? 'STOP' : 'START'}
              </button>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
};
