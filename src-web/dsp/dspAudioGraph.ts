import { DspEffectKind, DspEffectsState } from '../model/rigModels';
import { isPitchWorkletReady } from './pitchShifterWorklet';

export interface DspGraphBuildContext {
  ctx: AudioContext;
  dsp: DspEffectsState;
  inAnalyser: AnalyserNode;
  outAnalyser: AnalyserNode;
  output: GainNode;
  cleanups: Array<() => void>;
  dbToGain: (db: number) => number;
}

export type DspParamsUpdater = (nextDsp: DspEffectsState) => void;
type DspGraphBuilder = (buildCtx: DspGraphBuildContext) => DspParamsUpdater;

export function createSyntheticImpulse(
  ctx: AudioContext,
  durationSec: number,
  decayRate: number,
  lowpassHz: number
): AudioBuffer {
  const length = Math.max(256, Math.floor(ctx.sampleRate * durationSec));
  const impulse = ctx.createBuffer(2, length, ctx.sampleRate);
  for (let ch = 0; ch < 2; ch++) {
    const data = impulse.getChannelData(ch);
    let lp = 0;
    const alpha = Math.min(0.95, Math.max(0.05, (2 * Math.PI * lowpassHz) / ctx.sampleRate));
    for (let i = 0; i < length; i++) {
      const t = i / length;
      const white = Math.random() * 2 - 1;
      lp = lp + alpha * (white - lp);
      data[i] = lp * Math.pow(1 - t, decayRate);
    }
  }
  return impulse;
}

function buildCompressorNodes({
  ctx,
  dsp,
  inAnalyser,
  outAnalyser,
  output,
  dbToGain,
}: DspGraphBuildContext): DspParamsUpdater {
  const comp = ctx.createDynamicsCompressor();
  comp.threshold.value = dsp.compressor.thresholdDb;
  comp.ratio.value = dsp.compressor.ratio;
  comp.attack.value = dsp.compressor.attackMs / 1000;
  comp.release.value = dsp.compressor.releaseMs / 1000;
  comp.knee.value = dsp.compressor.kneeDb;

  const makeup = ctx.createGain();
  makeup.gain.value = dbToGain(dsp.compressor.makeupDb);

  const wet = ctx.createGain();
  wet.gain.value = dsp.compressor.mix;
  const dry = ctx.createGain();
  dry.gain.value = 1 - dsp.compressor.mix;

  inAnalyser.connect(dry);
  dry.connect(outAnalyser);

  inAnalyser.connect(comp);
  comp.connect(makeup);
  makeup.connect(wet);
  wet.connect(outAnalyser);
  outAnalyser.connect(output);

  return (nextDsp) => {
    const now = ctx.currentTime;
    const c = nextDsp.compressor;
    comp.threshold.setTargetAtTime(c.thresholdDb, now, 0.015);
    comp.ratio.setTargetAtTime(c.ratio, now, 0.015);
    comp.attack.setTargetAtTime(c.attackMs / 1000, now, 0.015);
    comp.release.setTargetAtTime(c.releaseMs / 1000, now, 0.015);
    comp.knee.setTargetAtTime(c.kneeDb, now, 0.015);
    makeup.gain.setTargetAtTime(dbToGain(c.makeupDb), now, 0.015);
    wet.gain.setTargetAtTime(c.mix, now, 0.015);
    dry.gain.setTargetAtTime(1 - c.mix, now, 0.015);
  };
}

function buildChorusNodes({
  ctx,
  dsp,
  inAnalyser,
  outAnalyser,
  output,
  cleanups,
}: DspGraphBuildContext): DspParamsUpdater {
  const dry = ctx.createGain();
  dry.gain.value = 1 - dsp.chorus.mix * 0.5;
  const wet = ctx.createGain();
  wet.gain.value = dsp.chorus.mix;

  const delay = ctx.createDelay(0.1);
  delay.delayTime.value = 0.014;

  const lfo = ctx.createOscillator();
  lfo.type = 'sine';
  lfo.frequency.value = dsp.chorus.rateHz;

  const lfoGain = ctx.createGain();
  lfoGain.gain.value = 0.005 * dsp.chorus.depth;

  const tone = ctx.createBiquadFilter();
  tone.type = 'lowpass';
  tone.frequency.value = 900 + dsp.chorus.tone * 5500;

  lfo.connect(lfoGain);
  lfoGain.connect(delay.delayTime);
  lfo.start();
  cleanups.push(() => {
    try {
      lfo.stop();
    } catch {
      // ignore
    }
  });

  inAnalyser.connect(dry);
  dry.connect(outAnalyser);

  inAnalyser.connect(delay);
  delay.connect(tone);
  tone.connect(wet);
  wet.connect(outAnalyser);
  outAnalyser.connect(output);

  return (nextDsp) => {
    const now = ctx.currentTime;
    const c = nextDsp.chorus;
    dry.gain.setTargetAtTime(1 - c.mix * 0.5, now, 0.015);
    wet.gain.setTargetAtTime(c.mix, now, 0.015);
    lfo.frequency.setTargetAtTime(c.rateHz, now, 0.015);
    lfoGain.gain.setTargetAtTime(0.005 * c.depth, now, 0.015);
    tone.frequency.setTargetAtTime(900 + c.tone * 5500, now, 0.015);
  };
}

function buildDelayNodes({
  ctx,
  dsp,
  inAnalyser,
  outAnalyser,
  output,
}: DspGraphBuildContext): DspParamsUpdater {
  const dry = ctx.createGain();
  dry.gain.value = 1;
  const wet = ctx.createGain();
  wet.gain.value = dsp.delay.mix;

  const delay = ctx.createDelay(2.0);
  delay.delayTime.value = Math.min(1.5, Math.max(0.04, dsp.delay.timeMs / 1000));

  const feedback = ctx.createGain();
  feedback.gain.value = Math.min(0.85, Math.max(0, dsp.delay.feedback));

  const tone = ctx.createBiquadFilter();
  tone.type = 'lowpass';
  tone.frequency.value = 800 + dsp.delay.tone * 5800;

  inAnalyser.connect(dry);
  dry.connect(outAnalyser);

  inAnalyser.connect(delay);
  delay.connect(tone);
  tone.connect(feedback);
  feedback.connect(delay);
  tone.connect(wet);
  wet.connect(outAnalyser);
  outAnalyser.connect(output);

  return (nextDsp) => {
    const now = ctx.currentTime;
    const d = nextDsp.delay;
    wet.gain.setTargetAtTime(d.mix, now, 0.015);
    delay.delayTime.setTargetAtTime(Math.min(1.5, Math.max(0.04, d.timeMs / 1000)), now, 0.02);
    feedback.gain.setTargetAtTime(Math.min(0.85, Math.max(0, d.feedback)), now, 0.015);
    tone.frequency.setTargetAtTime(800 + d.tone * 5800, now, 0.015);
  };
}

function buildReverbNodes({
  ctx,
  dsp,
  inAnalyser,
  outAnalyser,
  output,
}: DspGraphBuildContext): DspParamsUpdater {
  const dry = ctx.createGain();
  dry.gain.value = 1 - dsp.reverb.mix * 0.35;
  const wet = ctx.createGain();
  wet.gain.value = dsp.reverb.mix;

  let lastDecay = dsp.reverb.decaySec;
  let lastTone = dsp.reverb.tone;
  const conv = ctx.createConvolver();
  conv.buffer = createSyntheticImpulse(
    ctx,
    Math.min(4.0, Math.max(0.4, lastDecay)),
    2.6,
    1400 + lastTone * 5500
  );

  inAnalyser.connect(dry);
  dry.connect(outAnalyser);

  inAnalyser.connect(conv);
  conv.connect(wet);
  wet.connect(outAnalyser);
  outAnalyser.connect(output);

  return (nextDsp) => {
    const now = ctx.currentTime;
    const r = nextDsp.reverb;
    dry.gain.setTargetAtTime(1 - r.mix * 0.35, now, 0.015);
    wet.gain.setTargetAtTime(r.mix, now, 0.015);
    if (Math.abs(r.decaySec - lastDecay) > 0.01 || Math.abs(r.tone - lastTone) > 0.01) {
      lastDecay = r.decaySec;
      lastTone = r.tone;
      conv.buffer = createSyntheticImpulse(
        ctx,
        Math.min(4.0, Math.max(0.4, r.decaySec)),
        2.6,
        1400 + r.tone * 5500
      );
    }
  };
}

function buildWhammyNodes({
  ctx,
  dsp,
  inAnalyser,
  outAnalyser,
  output,
  cleanups,
}: DspGraphBuildContext): DspParamsUpdater {
  if (typeof AudioWorkletNode === 'undefined' || !isPitchWorkletReady(ctx)) {
    inAnalyser.connect(outAnalyser);
    outAnalyser.connect(output);
    return () => {};
  }
  const node = new AudioWorkletNode(ctx, 'cordex-whammy-processor', {
    numberOfInputs: 1,
    numberOfOutputs: 1,
    outputChannelCount: [1],
    parameterData: {
      semitones: dsp.whammy.semitones,
      pedal: dsp.whammy.pedal,
      dryMix: dsp.whammy.dryMix,
    },
  });
  inAnalyser.connect(node);
  node.connect(outAnalyser);
  outAnalyser.connect(output);
  cleanups.push(() => {
    try {
      node.disconnect();
    } catch {
      // ignore
    }
  });

  return (nextDsp) => {
    const now = ctx.currentTime;
    const w = nextDsp.whammy;
    node.parameters.get('semitones')?.setTargetAtTime(w.semitones, now, 0.012);
    node.parameters.get('pedal')?.setTargetAtTime(w.pedal, now, 0.012);
    node.parameters.get('dryMix')?.setTargetAtTime(w.dryMix, now, 0.012);
  };
}

function buildOctaverNodes({
  ctx,
  dsp,
  inAnalyser,
  outAnalyser,
  output,
  cleanups,
}: DspGraphBuildContext): DspParamsUpdater {
  if (typeof AudioWorkletNode === 'undefined' || !isPitchWorkletReady(ctx)) {
    inAnalyser.connect(outAnalyser);
    outAnalyser.connect(output);
    return () => {};
  }
  const node = new AudioWorkletNode(ctx, 'cordex-octaver-processor', {
    numberOfInputs: 1,
    numberOfOutputs: 1,
    outputChannelCount: [1],
    parameterData: {
      sub1: dsp.octaver.sub1,
      sub2: dsp.octaver.sub2,
      octUp: dsp.octaver.octUp,
      dry: dsp.octaver.dry,
      tone: dsp.octaver.tone,
    },
  });
  inAnalyser.connect(node);
  node.connect(outAnalyser);
  outAnalyser.connect(output);
  cleanups.push(() => {
    try {
      node.disconnect();
    } catch {
      // ignore
    }
  });

  return (nextDsp) => {
    const now = ctx.currentTime;
    const o = nextDsp.octaver;
    node.parameters.get('sub1')?.setTargetAtTime(o.sub1, now, 0.012);
    node.parameters.get('sub2')?.setTargetAtTime(o.sub2, now, 0.012);
    node.parameters.get('octUp')?.setTargetAtTime(o.octUp, now, 0.012);
    node.parameters.get('dry')?.setTargetAtTime(o.dry, now, 0.012);
    node.parameters.get('tone')?.setTargetAtTime(o.tone, now, 0.012);
  };
}

const DSP_GRAPH_BUILDERS: Record<DspEffectKind, DspGraphBuilder> = {
  [DspEffectKind.COMPRESSOR]: buildCompressorNodes,
  [DspEffectKind.CHORUS]: buildChorusNodes,
  [DspEffectKind.DELAY]: buildDelayNodes,
  [DspEffectKind.REVERB]: buildReverbNodes,
  [DspEffectKind.WHAMMY]: buildWhammyNodes,
  [DspEffectKind.OCTAVER]: buildOctaverNodes,
};

export function buildDspEffectNodes(
  kind: DspEffectKind | null,
  buildCtx: DspGraphBuildContext
): DspParamsUpdater | null {
  if (!kind) return null;
  const builder = DSP_GRAPH_BUILDERS[kind];
  if (!builder) return null;
  return builder(buildCtx);
}
