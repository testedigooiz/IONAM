import React, { useEffect, useRef, useState } from 'react';
import { Mic, Volume2, X } from 'lucide-react';
import { detectPitchYin, TunerDetection } from '../audio/webAudioRigEngine';

interface TunerSheetProps {
  isOpen: boolean;
  isEn: boolean;
  monitorClean: boolean;
  onToggleMonitorClean: (enabled: boolean) => void;
  onClose: () => void;
}

const TRANSPOSITIONS = [
  { label: 'Std', semitones: 0 },
  { label: 'Eb', semitones: -1 },
  { label: 'D', semitones: -2 },
  { label: 'Db', semitones: -3 },
  { label: 'C', semitones: -4 },
];

const CALIBRATIONS = [432, 440, 442];
const NOTE_NAMES = ['C', 'Db', 'D', 'Eb', 'E', 'F', 'Gb', 'G', 'Ab', 'A', 'Bb', 'B'];

export const TunerSheet: React.FC<TunerSheetProps> = ({
  isOpen,
  isEn,
  monitorClean,
  onToggleMonitorClean,
  onClose,
}) => {
  const [a4Ref, setA4Ref] = useState(440);
  const [transpose, setTranspose] = useState(0);
  const [micActive, setMicActive] = useState(false);
  const [micError, setMicError] = useState<string | null>(null);
  const [detection, setDetection] = useState<TunerDetection>({
    frequencyHz: null,
    noteName: '--',
    octave: null,
    cents: 0,
    rmsDb: -96,
  });

  const ctxRef = useRef<AudioContext | null>(null);
  const streamRef = useRef<MediaStream | null>(null);
  const timerRef = useRef<number | null>(null);
  const frequencyHistoryRef = useRef<number[]>([]);
  const smoothedFrequencyRef = useRef(0);
  const a4RefVal = useRef(a4Ref);
  const transposeRef = useRef(transpose);

  a4RefVal.current = a4Ref;
  transposeRef.current = transpose;

  useEffect(() => {
    if (!isOpen) return;
    let cancelled = false;

    const startMic = async () => {
      try {
        setMicError(null);
        const stream = await navigator.mediaDevices.getUserMedia({
          audio: {
            echoCancellation: false,
            noiseSuppression: false,
            autoGainControl: false,
          },
        });
        if (cancelled) {
          stream.getTracks().forEach((t) => t.stop());
          return;
        }
        streamRef.current = stream;
        const AudioCtx = window.AudioContext || (window as unknown as { webkitAudioContext: typeof AudioContext }).webkitAudioContext;
        const ctx = new AudioCtx({ latencyHint: 'interactive' });
        ctxRef.current = ctx;
        await ctx.resume();
        const source = ctx.createMediaStreamSource(stream);
        const filter = ctx.createBiquadFilter();
        filter.type = 'lowpass';
        filter.frequency.value = Math.min(5000, ctx.sampleRate * 0.2);
        const analyser = ctx.createAnalyser();
        analyser.fftSize = 4096;
        source.connect(filter);
        filter.connect(analyser);
        setMicActive(true);

        const buffer = new Float32Array(analyser.fftSize);
        const decimatedBuffer = new Float32Array(buffer.length / 2);
        const loop = () => {
          if (cancelled) return;
          analyser.getFloatTimeDomainData(buffer);
          for (let i = 0; i < decimatedBuffer.length; i++) {
            decimatedBuffer[i] = (buffer[i * 2] + buffer[i * 2 + 1]) * 0.5;
          }
          const result = detectPitchYin(
            decimatedBuffer,
            ctx.sampleRate / 2,
            a4RefVal.current,
            transposeRef.current
          );
          if (result.frequencyHz === null || result.octave === null) {
            frequencyHistoryRef.current = [];
            smoothedFrequencyRef.current = 0;
            setDetection(result);
          } else {
            const history = frequencyHistoryRef.current;
            history.push(result.frequencyHz);
            if (history.length > 5) history.shift();
            const sorted = [...history].sort((a, b) => a - b);
            const medianHz = sorted[Math.floor(sorted.length / 2)];
            const previousHz = smoothedFrequencyRef.current;
            const smoothedHz =
              previousHz <= 0 || Math.abs(medianHz - previousHz) / previousHz > 0.08
                ? medianHz
                : previousHz + (medianHz - previousHz) * 0.3;
            smoothedFrequencyRef.current = smoothedHz;
            const noteMidi = (result.octave + 1) * 12 + NOTE_NAMES.indexOf(result.noteName);
            const midiExact = 69 + 12 * Math.log2(smoothedHz / a4RefVal.current) - transposeRef.current;
            setDetection({
              ...result,
              frequencyHz: smoothedHz,
              cents: Math.round((midiExact - noteMidi) * 100),
            });
          }
        };
        timerRef.current = window.setInterval(loop, 33);
        loop();
      } catch {
        setMicActive(false);
        setMicError(
          isEn
            ? 'Microphone permission required for live pitch detection.'
            : 'Permissão de microfone necessária para leitura ao vivo.'
        );
      }
    };

    void startMic();

    return () => {
      cancelled = true;
      if (timerRef.current !== null) {
        window.clearInterval(timerRef.current);
        timerRef.current = null;
      }
      frequencyHistoryRef.current = [];
      smoothedFrequencyRef.current = 0;
      if (streamRef.current) {
        streamRef.current.getTracks().forEach((t) => t.stop());
        streamRef.current = null;
      }
      if (ctxRef.current) {
        void ctxRef.current.close();
        ctxRef.current = null;
      }
      setMicActive(false);
    };
  }, [isOpen, isEn]);

  if (!isOpen) return null;

  const isInTune = detection.frequencyHz !== null && Math.abs(detection.cents) <= 5;
  const clampedCents = Math.max(-50, Math.min(50, detection.cents));
  const needlePct = 50 + clampedCents; // 0..100%

  return (
    <div
      className="fixed top-[38px] [@media(max-height:500px)]:top-[32px] inset-x-0 bottom-0 z-50 flex items-center justify-center bg-[#06080B]/70 backdrop-blur-[2px] p-3 [@media(max-height:500px)]:p-2"
      onClick={onClose}
    >
      <div
        onClick={(e) => e.stopPropagation()}
        className="w-full max-w-md [@media(max-height:500px)]:max-w-2xl max-h-[94vh] rounded-xl border shadow-2xl overflow-hidden flex flex-col bg-[#1A2028] border-[#5A6B7E] text-slate-100"
      >
        {/* Header */}
        <div className="flex items-center justify-between px-4 py-3 [@media(max-height:500px)]:py-1.5 border-b bg-[#12171D] border-slate-700 shrink-0">
          <div className="flex items-center gap-2">
            <Mic className={`w-4 h-4 ${micActive ? 'text-emerald-400' : 'text-slate-400'}`} />
            <span className="font-mono-tech text-xs font-bold tracking-wider uppercase">
              {isEn ? 'CHROMATIC DI TUNER • YIN' : 'AFINADOR CROMÁTICO DI • YIN'}
            </span>
          </div>
          <button
            type="button"
            onClick={onClose}
            aria-label={isEn ? 'Close tuner' : 'Fechar afinador'}
            className="p-1 rounded hover:bg-[#283242] cursor-pointer"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        <div className="p-4 [@media(max-height:500px)]:p-2.5 flex flex-col [@media(max-height:500px)]:grid [@media(max-height:500px)]:grid-cols-[1.05fr_0.95fr] gap-4 [@media(max-height:500px)]:gap-2.5 overflow-y-auto min-h-0">
          {/* Left: OLED Pitch Readout */}
          <div className="rounded-xl border p-4 [@media(max-height:500px)]:p-3 flex flex-col items-center justify-center bg-[#10151B] border-slate-700">
            <div className="flex items-baseline gap-1">
              <span
                className={`font-mono-tech text-5xl [@media(max-height:500px)]:text-4xl font-bold tnum ${
                  detection.frequencyHz === null
                    ? 'text-slate-600'
                    : isInTune
                      ? 'text-[#22FF9E]'
                      : 'text-slate-100'
                }`}
              >
                {detection.noteName}
              </span>
              {detection.octave !== null && (
                <span className="font-mono-tech text-xl font-bold text-slate-400">{detection.octave}</span>
              )}
            </div>

            <div className="mt-1 font-mono-tech text-xs text-slate-400 tnum">
              {detection.frequencyHz
                ? `${detection.frequencyHz.toFixed(1)} Hz  •  ${detection.cents >= 0 ? `+${detection.cents}` : detection.cents} cents`
                : isEn
                  ? 'Play a single string...'
                  : 'Toque uma corda...'}
            </div>

            {/* Needle Bar */}
            <div className="w-full mt-4 [@media(max-height:500px)]:mt-2.5 relative h-5 bg-[#1B222C] rounded-full border border-slate-700 overflow-hidden">
              <div className="absolute left-1/2 top-0 bottom-0 w-0.5 -translate-x-1/2 bg-[#22FF9E]" />
              <div
                className={`absolute top-1 bottom-1 w-2.5 -translate-x-1/2 rounded-full transition-all duration-75 ${
                  detection.frequencyHz === null
                    ? 'bg-slate-600'
                    : isInTune
                      ? 'bg-[#22FF9E] shadow-[0_0_8px_#22FF9E]'
                      : 'bg-white'
                }`}
                style={{ left: `${needlePct}%` }}
              />
            </div>

            <div className="w-full flex justify-between text-[9px] font-mono-tech text-slate-500 mt-1">
              <span>-50c</span>
              <span className={isInTune ? 'text-[#22FF9E] font-bold' : ''}>IN TUNE</span>
              <span>+50c</span>
            </div>

            {micError && (
              <div className="w-full mt-2 text-[10px] px-2.5 py-1.5 rounded bg-[#1E293B] border border-[#64748B] text-slate-200 text-center">
                {micError}
              </div>
            )}
          </div>

          {/* Right: Tuner Controls */}
          <div className="flex flex-col justify-between gap-3 [@media(max-height:500px)]:gap-2">
            {/* Clean DI Monitor Toggle */}
            <button
              type="button"
              onClick={() => onToggleMonitorClean(!monitorClean)}
              className={`w-full py-2 [@media(max-height:500px)]:py-1.5 px-3 rounded-lg border flex items-center justify-between text-xs font-bold cursor-pointer transition-all ${
                monitorClean
                  ? 'bg-white text-[#0E1318] border-white hover:bg-slate-200'
                  : 'bg-[#252D36] border-slate-700 text-slate-300 hover:bg-[#283242] hover:border-white hover:text-white'
              }`}
            >
              <span className="flex items-center gap-2">
                <Volume2 className="w-4 h-4" />
                {isEn ? 'Clean Monitor (DI)' : 'Monitor Limpo (DI)'}
              </span>
              <span className="font-mono-tech text-[11px]">{monitorClean ? 'ON' : 'OFF'}</span>
            </button>

            {/* Drop Tuning / Transposition */}
            <div className="flex flex-col gap-1">
              <span className="text-[10px] font-mono-tech uppercase font-bold text-[#94A3B8]">
                {isEn ? 'TUNING / TRANSPOSITION' : 'AFINAÇÃO / TRANSPOSIÇÃO'}
              </span>
              <div className="grid grid-cols-5 gap-1.5">
                {TRANSPOSITIONS.map((t) => {
                  const active = transpose === t.semitones;
                  return (
                    <button
                      key={t.label}
                      type="button"
                      onClick={() => setTranspose(t.semitones)}
                      className={`py-1.5 [@media(max-height:500px)]:py-1 rounded text-xs font-mono-tech font-bold cursor-pointer transition-all ${
                        active
                          ? 'bg-white text-[#0E1318]'
                          : 'bg-[#252D36] border border-slate-700 text-slate-300 hover:bg-[#283242] hover:border-white hover:text-white'
                      }`}
                    >
                      {t.label}
                    </button>
                  );
                })}
              </div>
            </div>

            {/* A4 Reference */}
            <div className="flex flex-col gap-1">
              <span className="text-[10px] font-mono-tech uppercase font-bold text-[#94A3B8]">
                {isEn ? 'REFERENCE A4' : 'CALIBRAÇÃO A4'}
              </span>
              <div className="grid grid-cols-3 gap-1.5">
                {CALIBRATIONS.map((hz) => {
                  const active = a4Ref === hz;
                  return (
                    <button
                      key={hz}
                      type="button"
                      onClick={() => setA4Ref(hz)}
                      className={`py-1.5 [@media(max-height:500px)]:py-1 rounded text-xs font-mono-tech font-bold cursor-pointer transition-all ${
                        active
                          ? 'bg-white text-[#0E1318]'
                          : 'bg-[#252D36] border border-slate-700 text-slate-300 hover:bg-[#283242] hover:border-white hover:text-white'
                      }`}
                    >
                      {hz} Hz
                    </button>
                  );
                })}
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
};
