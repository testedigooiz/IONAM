import React, { useEffect, useState } from 'react';
import type { WebAudioWaveformSnapshot } from '../audio/webAudioRigEngine';

interface SignalWaveformMonitorProps {
  engineRunning: boolean;
  isEn: boolean;
  readWaveform: () => WebAudioWaveformSnapshot;
}

function waveformPath(samples: Float32Array<ArrayBuffer>): string {
  return Array.from(samples, (sample, index) => {
    const value = Number.isFinite(sample) ? Math.max(-1, Math.min(1, sample)) : 0;
    const x = (index / Math.max(1, samples.length - 1)) * 512;
    const y = 40 - value * 30;
    return `${index === 0 ? 'M' : 'L'}${x.toFixed(1)} ${y.toFixed(1)}`;
  }).join(' ');
}

export const SignalWaveformMonitor: React.FC<SignalWaveformMonitorProps> = ({
  engineRunning,
  isEn,
  readWaveform,
}) => {
  const [waveform, setWaveform] = useState(readWaveform);

  useEffect(() => {
    if (!engineRunning) {
      setWaveform({
        input: new Float32Array(128),
        output: new Float32Array(128),
      });
      return;
    }

    const update = () => setWaveform(readWaveform());
    update();
    const timer = window.setInterval(update, 40);
    return () => window.clearInterval(timer);
  }, [engineRunning, readWaveform]);

  return (
    <div className="min-h-0 flex-1 rounded-lg border border-slate-700 bg-[#12171D] px-2 py-1.5 flex flex-col">
      <div className="flex items-center justify-between gap-2 shrink-0">
        <span className="font-mono-tech text-[8px] font-bold tracking-wider text-slate-400">
          {isEn ? 'SIGNAL WAVEFORM' : 'MONITOR DE ONDA'}
        </span>
        <span className="flex items-center gap-2 font-mono-tech text-[8px]">
          <span className="text-sky-400">IN</span>
          <span className="text-emerald-400">OUT</span>
          <span className="text-slate-500">±1.0 FS</span>
        </span>
      </div>
      <svg
        className="mt-1 min-h-0 w-full flex-1"
        viewBox="0 0 512 80"
        preserveAspectRatio="none"
        role="img"
        aria-label={isEn ? 'Input and processed output waveforms' : 'Formas de onda da entrada e da saída processada'}
      >
        <path d="M0 10H512 M0 40H512 M0 70H512" stroke="#334155" strokeWidth="1" />
        {engineRunning && (
          <>
            <path d={waveformPath(waveform.input)} fill="none" stroke="#38BDF8" strokeWidth="2" />
            <path d={waveformPath(waveform.output)} fill="none" stroke="#22FF9E" strokeWidth="2" />
          </>
        )}
      </svg>
    </div>
  );
};
