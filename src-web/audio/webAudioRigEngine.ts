import {
  AudioInputSourceMode,
  cloneDspEffects,
  cloneSlotState,
  DspEffectKind,
  DspEffectsState,
  MasterIoState,
  resolveSlotDspParams,
  SILENCE_DBFS,
  SlotBypassState,
  SlotModuleType,
  SlotState,
  TelemetrySnapshot,
} from '../model/rigModels';
import { getCachedIrBuffer } from '../data/rigStorage';
import { buildDspEffectNodes } from '../dsp/dspAudioGraph';
import { ensurePitchShifterWorklet } from '../dsp/pitchShifterWorklet';

function dbToGain(db: number): number {
  return Math.pow(10, db / 20);
}

function createNoiseGateNode(ctx: AudioContext, getThresholdDb: () => number): ScriptProcessorNode {
  const proc = ctx.createScriptProcessor(256, 1, 1);
  let env = 0;
  let gateGain = 1;
  const attackCoeff = Math.exp(-1 / (0.002 * ctx.sampleRate));
  const releaseCoeff = Math.exp(-1 / (0.06 * ctx.sampleRate));
  proc.onaudioprocess = (ev) => {
    const inp = ev.inputBuffer.getChannelData(0);
    const out = ev.outputBuffer.getChannelData(0);
    const threshLin = dbToGain(getThresholdDb());
    for (let i = 0; i < inp.length; i++) {
      const absIn = Math.abs(inp[i]);
      const envCoeff = absIn > env ? attackCoeff : releaseCoeff;
      env = envCoeff * env + (1 - envCoeff) * absIn;
      const target = env >= threshLin ? 1 : 0;
      const smooth = target > gateGain ? attackCoeff : releaseCoeff;
      gateGain = smooth * gateGain + (1 - smooth) * target;
      out[i] = inp[i] * gateGain;
    }
  };
  return proc;
}

function makeDistortionCurve(amount: number, asymmetry = 0.08): Float32Array<ArrayBuffer> {
  const samples = 2048;
  const buffer = new ArrayBuffer(samples * 4);
  const curve = new Float32Array(buffer);
  const k = Math.max(0.5, amount);
  for (let i = 0; i < samples; i++) {
    const x = (i * 2) / samples - 1;
    const shifted = x + asymmetry * x * x;
    curve[i] = Math.tanh(shifted * k) / Math.tanh(k);
  }
  return curve;
}


function createCabImpulse(ctx: AudioContext): AudioBuffer {
  const length = Math.floor(ctx.sampleRate * 0.045);
  const buf = ctx.createBuffer(1, length, ctx.sampleRate);
  const data = buf.getChannelData(0);
  let lp = 0;
  let hp = 0;
  let prev = 0;
  for (let i = 0; i < length; i++) {
    const n = i === 0 ? 1.0 : (Math.random() * 2 - 1) * Math.exp(-i / (ctx.sampleRate * 0.005));
    // bandpass character 100Hz - 4.8kHz
    hp = 0.96 * (hp + n - prev);
    prev = n;
    lp = lp + 0.35 * (hp - lp);
    data[i] = lp;
  }
  return buf;
}

function computeRmsDbfs(analyser: AnalyserNode, tempBuf: Float32Array<ArrayBuffer>): number {
  analyser.getFloatTimeDomainData(tempBuf);
  let sumSq = 0;
  for (let i = 0; i < tempBuf.length; i++) {
    const s = tempBuf[i];
    sumSq += s * s;
  }
  const rms = Math.sqrt(sumSq / tempBuf.length);
  if (rms <= 1e-6) return SILENCE_DBFS;
  const db = 20 * Math.log10(rms);
  return Math.max(SILENCE_DBFS, Math.min(0, db));
}

export interface WebAudioWaveformSnapshot {
  input: Float32Array<ArrayBuffer>;
  output: Float32Array<ArrayBuffer>;
}

const SCOPE_SAMPLE_COUNT = 128;

interface SlotNodePack {
  input: GainNode;
  output: GainNode;
  inAnalyser: AnalyserNode;
  outAnalyser: AnalyserNode;
  cleanup: () => void;
  updateParams: (slot: SlotState, dsp: DspEffectsState) => void;
}

export class WebAudioRigEngine {
  private ctx: AudioContext | null = null;
  private running = false;
  private ecoMode = false;
  private inputSourceMode: AudioInputSourceMode = 'test-riff';
  private tunerCleanMonitor = false;

  private micStream: MediaStream | null = null;
  private sourceNode: AudioNode | null = null;
  private riffTimer: number | null = null;

  private inputGainNode: GainNode | null = null;
  private inputGateNode: ScriptProcessorNode | null = null;
  private masterLowFilter: BiquadFilterNode | null = null;
  private masterMidFilter: BiquadFilterNode | null = null;
  private masterHighFilter: BiquadFilterNode | null = null;
  private outputGainNode: GainNode | null = null;
  private cleanMonitorGain: GainNode | null = null;

  private guitarInAnalyser: AnalyserNode | null = null;
  private inputPostAnalyser: AnalyserNode | null = null;
  private masterOutAnalyser: AnalyserNode | null = null;
  private tempBuf: Float32Array<ArrayBuffer> = new Float32Array(new ArrayBuffer(512 * 4));
  private scopeInputBuf = new Float32Array(new ArrayBuffer(512 * 4));
  private scopeOutputBuf = new Float32Array(new ArrayBuffer(512 * 4));

  private slotPacks: SlotNodePack[] = [];
  private decodedIrCache = new Map<string, AudioBuffer>();

  private currentMasterIo: MasterIoState | null = null;
  private currentSlots: SlotState[] = [];
  private currentRoutingOrder: number[] = [];
  private currentDsp: DspEffectsState | null = null;

  private xRunCount = 0;
  private lastStartTs = 0;

  async start(sourceMode: AudioInputSourceMode): Promise<{ ok: boolean; error?: string; label?: string }> {
    this.inputSourceMode = sourceMode;
    try {
      if (!this.ctx) {
        const AudioCtx = window.AudioContext || (window as unknown as { webkitAudioContext: typeof AudioContext }).webkitAudioContext;
        this.ctx = new AudioCtx({ latencyHint: 'interactive', sampleRate: 48000 });
      }
      if (this.ctx.state === 'suspended') {
        await this.ctx.resume();
      }

      this.teardownGraph();
      const ctx = this.ctx;
      await ensurePitchShifterWorklet(ctx);

      this.inputGainNode = ctx.createGain();
      this.masterLowFilter = ctx.createBiquadFilter();
      this.masterLowFilter.type = 'lowshelf';
      this.masterLowFilter.frequency.value = 110;

      this.masterMidFilter = ctx.createBiquadFilter();
      this.masterMidFilter.type = 'peaking';
      this.masterMidFilter.frequency.value = 800;
      this.masterMidFilter.Q.value = 0.9;

      this.masterHighFilter = ctx.createBiquadFilter();
      this.masterHighFilter.type = 'highshelf';
      this.masterHighFilter.frequency.value = 3400;

      this.outputGainNode = ctx.createGain();
      this.cleanMonitorGain = ctx.createGain();
      this.cleanMonitorGain.gain.value = this.tunerCleanMonitor ? 0.85 : 0.0;

      this.guitarInAnalyser = ctx.createAnalyser();
      this.guitarInAnalyser.fftSize = 512;
      this.inputPostAnalyser = ctx.createAnalyser();
      this.inputPostAnalyser.fftSize = 512;
      this.masterOutAnalyser = ctx.createAnalyser();
      this.masterOutAnalyser.fftSize = 512;

      let label = 'DI Guitar Test Riff';
      if (sourceMode === 'mic') {
        try {
          this.micStream = await navigator.mediaDevices.getUserMedia({
            audio: {
              echoCancellation: false,
              noiseSuppression: false,
              autoGainControl: false,
            },
          });
          this.sourceNode = ctx.createMediaStreamSource(this.micStream);
          const track = this.micStream.getAudioTracks()[0];
          label = track?.label || 'Audio Interface / Mic';
        } catch (err) {
          // Fallback cleanly to test-riff if permission denied
          this.inputSourceMode = 'test-riff';
          this.sourceNode = this.createTestRiffSource(ctx);
          label = 'DI Test Riff (Mic indisponível)';
          this.running = true;
          this.rebuildGraph();
          return {
            ok: true,
            label,
            error: err instanceof Error ? err.message : 'Microfone não autorizado; usando DI Test Riff.',
          };
        }
      } else {
        this.sourceNode = this.createTestRiffSource(ctx);
      }

      this.running = true;
      this.lastStartTs = performance.now();
      this.rebuildGraph();
      return { ok: true, label };
    } catch (err) {
      return {
        ok: false,
        error: err instanceof Error ? err.message : 'Falha ao iniciar Web Audio API',
      };
    }
  }

  stop(): void {
    this.running = false;
    this.teardownGraph();
    if (this.micStream) {
      this.micStream.getTracks().forEach((t) => t.stop());
      this.micStream = null;
    }
    if (this.ctx && this.ctx.state === 'running') {
      void this.ctx.suspend();
    }
  }

  isRunning(): boolean {
    return this.running;
  }

  getWaveformSnapshot(): WebAudioWaveformSnapshot {
    const input = new Float32Array(new ArrayBuffer(SCOPE_SAMPLE_COUNT * 4));
    const output = new Float32Array(new ArrayBuffer(SCOPE_SAMPLE_COUNT * 4));
    if (!this.running || !this.guitarInAnalyser || !this.masterOutAnalyser) {
      return { input, output };
    }

    this.guitarInAnalyser.getFloatTimeDomainData(this.scopeInputBuf);
    this.masterOutAnalyser.getFloatTimeDomainData(this.scopeOutputBuf);
    const stride = this.scopeInputBuf.length / SCOPE_SAMPLE_COUNT;
    for (let i = 0; i < SCOPE_SAMPLE_COUNT; i++) {
      const sampleIndex = Math.floor(i * stride);
      input[i] = this.scopeInputBuf[sampleIndex];
      output[i] = this.scopeOutputBuf[sampleIndex];
    }
    return { input, output };
  }

  setEcoMode(enabled: boolean): void {
    this.ecoMode = enabled;
  }

  setTunerCleanMonitor(enabled: boolean): void {
    this.tunerCleanMonitor = enabled;
    if (this.cleanMonitorGain && this.ctx) {
      this.cleanMonitorGain.gain.setTargetAtTime(enabled ? 0.85 : 0.0, this.ctx.currentTime, 0.02);
    }
    if (this.outputGainNode && this.ctx && this.currentMasterIo) {
      const targetGain = enabled ? 0.0 : dbToGain(this.currentMasterIo.outputGainDb);
      this.outputGainNode.gain.setTargetAtTime(targetGain, this.ctx.currentTime, 0.02);
    }
  }

  syncScene(
    masterIo: MasterIoState,
    slots: SlotState[],
    routingOrder: number[],
    dsp: DspEffectsState
  ): void {
    const gateStructureChanged =
      (this.currentMasterIo?.inputGateEnabled ?? false) !== masterIo.inputGateEnabled;
    const structureChanged =
      gateStructureChanged ||
      slots.length !== this.currentSlots.length ||
      routingOrder.join(',') !== this.currentRoutingOrder.join(',') ||
      slots.some((s, i) => {
        const prev = this.currentSlots[i];
        if (!prev) return true;
        return (
          s.moduleType !== prev.moduleType ||
          s.bypassState !== prev.bypassState ||
          s.dspKind !== prev.dspKind ||
          s.namFilePath !== prev.namFilePath ||
          s.eqEnabled !== prev.eqEnabled ||
          s.gateEnabled !== prev.gateEnabled
        );
      });

    this.currentMasterIo = { ...masterIo };
    this.currentSlots = slots.map(cloneSlotState);
    this.currentRoutingOrder = [...routingOrder];
    this.currentDsp = cloneDspEffects(dsp);

    if (!this.running || !this.ctx) return;

    if (structureChanged) {
      this.rebuildGraph();
    } else {
      this.updateLiveParams();
    }
  }

  getTelemetry(): TelemetrySnapshot {
    const slotCount = this.currentSlots.length;
    if (!this.running || !this.ctx || !this.guitarInAnalyser || !this.inputPostAnalyser || !this.masterOutAnalyser) {
      return {
        guitarInDbfs: SILENCE_DBFS,
        inputPostDbfs: SILENCE_DBFS,
        masterOutDbfs: SILENCE_DBFS,
        stageInDbfs: Array(slotCount).fill(SILENCE_DBFS),
        stageOutDbfs: Array(slotCount).fill(SILENCE_DBFS),
        latencyMs: 0,
        dspLoadPercent: 0,
        xRunCount: this.xRunCount,
      };
    }

    const guitarInDbfs = computeRmsDbfs(this.guitarInAnalyser, this.tempBuf);
    const inputPostDbfs = computeRmsDbfs(this.inputPostAnalyser, this.tempBuf);
    const masterOutDbfs = computeRmsDbfs(this.masterOutAnalyser, this.tempBuf);
    const stageInDbfs = Array(slotCount).fill(SILENCE_DBFS);
    const stageOutDbfs = Array(slotCount).fill(SILENCE_DBFS);

    for (let i = 0; i < slotCount; i++) {
      const pack = this.slotPacks[i];
      if (pack) {
        stageInDbfs[i] = computeRmsDbfs(pack.inAnalyser, this.tempBuf);
        stageOutDbfs[i] = computeRmsDbfs(pack.outAnalyser, this.tempBuf);
      }
    }

    const activeSlots = this.currentSlots.filter(
      (s) =>
        s.moduleType !== SlotModuleType.NONE &&
        s.bypassState === SlotBypassState.ACTIVE &&
        (s.namFilePath || s.dspKind)
    );

    let chainLatencyMs = 0;
    for (const s of activeSlots) {
      if (s.moduleType === SlotModuleType.NAM_AMP) {
        const isFull = s.namModelWeightBadge === 'FULL';
        chainLatencyMs += this.ecoMode ? 1.35 : isFull ? 3.0 : 2.55;
      } else if (s.moduleType === SlotModuleType.DSP_EFFECT) {
        if (s.dspKind === DspEffectKind.WHAMMY) {
          chainLatencyMs += this.ecoMode ? 4.2 : 5.5;
        } else if (s.dspKind === DspEffectKind.OCTAVER) {
          chainLatencyMs += this.ecoMode ? 3.5 : 4.5;
        } else {
          chainLatencyMs += this.ecoMode ? 0.55 : 0.85;
        }
      }
    }

    const hwLatencyMs = ((this.ctx.baseLatency ?? 0.005) + (this.ctx.outputLatency ?? 0.006)) * 1000;
    const baseRoundTripMs = Math.max(10.2, hwLatencyMs);
    const totalLatencyMs = baseRoundTripMs + chainLatencyMs;
    const dspLoad = Math.min(96, (this.ecoMode ? 6.5 : 10.5) + activeSlots.length * (this.ecoMode ? 5.2 : 8.4));

    return {
      guitarInDbfs,
      inputPostDbfs,
      masterOutDbfs,
      stageInDbfs,
      stageOutDbfs,
      latencyMs: Number(totalLatencyMs.toFixed(1)),
      dspLoadPercent: Number(dspLoad.toFixed(1)),
      xRunCount: this.xRunCount,
    };
  }

  private createTestRiffSource(ctx: AudioContext): AudioNode {
    const out = ctx.createGain();
    out.gain.value = 0.28;

    // E2, G2, A2, B2, D3, E3 palm-muted + open rock guitar riff loop
    const notesHz = [82.41, 82.41, 98.0, 110.0, 82.41, 146.83, 123.47, 110.0];
    let step = 0;

    const triggerNote = () => {
      if (!this.running || !this.ctx) return;
      const now = ctx.currentTime;
      const freq = notesHz[step % notesHz.length];
      step++;

      const osc1 = ctx.createOscillator();
      const osc2 = ctx.createOscillator();
      osc1.type = 'sawtooth';
      osc2.type = 'triangle';
      osc1.frequency.setValueAtTime(freq, now);
      osc2.frequency.setValueAtTime(freq * 1.498, now); // power chord 5th

      const bodyFilter = ctx.createBiquadFilter();
      bodyFilter.type = 'lowpass';
      bodyFilter.frequency.setValueAtTime(2600, now);
      bodyFilter.frequency.exponentialRampToValueAtTime(620, now + 0.24);

      const env = ctx.createGain();
      env.gain.setValueAtTime(0.0001, now);
      env.gain.linearRampToValueAtTime(0.85, now + 0.008);
      env.gain.exponentialRampToValueAtTime(0.001, now + 0.34);

      osc1.connect(bodyFilter);
      osc2.connect(bodyFilter);
      bodyFilter.connect(env);
      env.connect(out);

      osc1.start(now);
      osc2.start(now);
      osc1.stop(now + 0.36);
      osc2.stop(now + 0.36);
    };

    triggerNote();
    this.riffTimer = window.setInterval(triggerNote, 380);
    return out;
  }

  private teardownGraph(): void {
    if (this.riffTimer !== null) {
      window.clearInterval(this.riffTimer);
      this.riffTimer = null;
    }
    this.slotPacks.forEach((p) => p.cleanup());
    this.slotPacks = [];
    try {
      this.inputGateNode?.disconnect();
    } catch {
      // ignore
    }
    this.inputGateNode = null;
    try {
      this.sourceNode?.disconnect();
    } catch {
      // ignore
    }
    this.sourceNode = null;
  }

  private updateLiveParams(): void {
    if (!this.ctx || !this.currentMasterIo) return;
    const now = this.ctx.currentTime;
    const m = this.currentMasterIo;
    this.inputGainNode?.gain.setTargetAtTime(dbToGain(m.inputGainDb), now, 0.015);
    if (this.masterLowFilter && this.masterMidFilter && this.masterHighFilter) {
      this.masterLowFilter.gain.setTargetAtTime(m.inputEqEnabled ? m.lowDb : 0, now, 0.015);
      this.masterMidFilter.gain.setTargetAtTime(m.inputEqEnabled ? m.midDb : 0, now, 0.015);
      this.masterHighFilter.gain.setTargetAtTime(m.inputEqEnabled ? m.highDb : 0, now, 0.015);
    }
    const outG = this.tunerCleanMonitor ? 0 : dbToGain(m.outputGainDb);
    this.outputGainNode?.gain.setTargetAtTime(outG, now, 0.015);
    if (this.slotPacks.length === this.currentSlots.length) {
      for (let i = 0; i < this.currentSlots.length; i++) {
        const slot = this.currentSlots[i];
        const pack = this.slotPacks[i];
        if (slot && pack) {
          pack.updateParams(slot, resolveSlotDspParams(slot, this.currentDsp ?? undefined));
        }
      }
    } else {
      this.rebuildSlotChainOnly();
    }
  }

  private rebuildGraph(): void {
    if (!this.ctx || !this.sourceNode || !this.inputGainNode || !this.masterLowFilter || !this.masterMidFilter || !this.masterHighFilter || !this.inputPostAnalyser || !this.outputGainNode || !this.guitarInAnalyser || !this.masterOutAnalyser || !this.cleanMonitorGain) {
      return;
    }
    try {
      this.sourceNode.disconnect();
      this.inputGainNode.disconnect();
      this.inputGateNode?.disconnect();
      this.masterLowFilter.disconnect();
      this.masterMidFilter.disconnect();
      this.masterHighFilter.disconnect();
      this.inputPostAnalyser.disconnect();
      this.outputGainNode.disconnect();
      this.cleanMonitorGain.disconnect();
    } catch {
      // ignore
    }
    this.inputGateNode = null;

    this.sourceNode.connect(this.guitarInAnalyser);
    this.guitarInAnalyser.connect(this.inputGainNode);
    this.guitarInAnalyser.connect(this.cleanMonitorGain);
    this.cleanMonitorGain.connect(this.ctx.destination);

    if (this.currentMasterIo?.inputGateEnabled) {
      this.inputGateNode = createNoiseGateNode(
        this.ctx,
        () => this.currentMasterIo?.inputGateThresholdDb ?? -55
      );
      this.inputGainNode.connect(this.inputGateNode);
      this.inputGateNode.connect(this.masterLowFilter);
    } else {
      this.inputGainNode.connect(this.masterLowFilter);
    }
    this.masterLowFilter.connect(this.masterMidFilter);
    this.masterMidFilter.connect(this.masterHighFilter);
    this.masterHighFilter.connect(this.inputPostAnalyser);

    this.outputGainNode.connect(this.masterOutAnalyser);
    this.masterOutAnalyser.connect(this.ctx.destination);

    if (this.currentMasterIo) {
      const now = this.ctx.currentTime;
      this.inputGainNode.gain.setValueAtTime(dbToGain(this.currentMasterIo.inputGainDb), now);
      this.masterLowFilter.gain.setValueAtTime(this.currentMasterIo.inputEqEnabled ? this.currentMasterIo.lowDb : 0, now);
      this.masterMidFilter.gain.setValueAtTime(this.currentMasterIo.inputEqEnabled ? this.currentMasterIo.midDb : 0, now);
      this.masterHighFilter.gain.setValueAtTime(this.currentMasterIo.inputEqEnabled ? this.currentMasterIo.highDb : 0, now);
      this.outputGainNode.gain.setValueAtTime(
        this.tunerCleanMonitor ? 0 : dbToGain(this.currentMasterIo.outputGainDb),
        now
      );
    }

    this.rebuildSlotChainOnly();
  }

  private rebuildSlotChainOnly(): void {
    if (!this.ctx || !this.inputPostAnalyser || !this.outputGainNode) return;
    const ctx = this.ctx;
    try {
      this.inputPostAnalyser.disconnect();
    } catch {
      // ignore
    }
    this.slotPacks.forEach((p) => p.cleanup());
    this.slotPacks = this.currentSlots.map((slot) => this.buildSlotNodePack(ctx, slot));

    let cursor: AudioNode = this.inputPostAnalyser;
    for (const idx of this.currentRoutingOrder) {
      const pack = this.slotPacks[idx];
      if (pack) {
        cursor.connect(pack.input);
        cursor = pack.output;
      }
    }
    cursor.connect(this.outputGainNode);
  }

  private buildSlotNodePack(ctx: AudioContext, slot: SlotState | undefined): SlotNodePack {
    const input = ctx.createGain();
    const output = ctx.createGain();
    const inAnalyser = ctx.createAnalyser();
    inAnalyser.fftSize = 512;
    const outAnalyser = ctx.createAnalyser();
    outAnalyser.fftSize = 512;

    const cleanups: Array<() => void> = [];
    const cleanup = () => {
      cleanups.forEach((fn) => fn());
      try {
        input.disconnect();
        inAnalyser.disconnect();
        outAnalyser.disconnect();
        output.disconnect();
      } catch {
        // ignore
      }
    };

    input.connect(inAnalyser);

    const isBypassed =
      !slot ||
      slot.moduleType === SlotModuleType.NONE ||
      slot.bypassState === SlotBypassState.TRUE_BYPASS ||
      (!slot.namFilePath && !slot.dspKind);

    if (isBypassed) {
      inAnalyser.connect(outAnalyser);
      outAnalyser.connect(output);
      return { input, output, inAnalyser, outAnalyser, cleanup, updateParams: () => {} };
    }

    if (slot.moduleType === SlotModuleType.NAM_AMP) {
      const lower = `${slot.title} ${slot.namModelName ?? ''} ${slot.namFilePath ?? ''}`.toLowerCase();
      const isIrOrCab = lower.includes('ir') || lower.includes('cab') || lower.includes('4x12') || lower.endsWith('.wav');
      const isPedal = lower.includes('pedal') || lower.includes('ts9') || lower.includes('drive') || lower.includes('fuzz');

      const masterLvl = ctx.createGain();
      masterLvl.gain.value = dbToGain(slot.masterLevelDb);

      if (isIrOrCab) {
        const convolver = ctx.createConvolver();
        const cached = slot.namFilePath ? this.decodedIrCache.get(slot.namFilePath) : undefined;
        if (cached) {
          convolver.buffer = cached;
        } else {
          convolver.buffer = createCabImpulse(ctx);
          if (slot.namFilePath) {
            const rawBuf = getCachedIrBuffer(slot.namFilePath);
            if (rawBuf) {
              void ctx.decodeAudioData(rawBuf.slice(0)).then((decoded) => {
                if (slot.namFilePath) this.decodedIrCache.set(slot.namFilePath, decoded);
                convolver.buffer = decoded;
              }).catch(() => {});
            }
          }
        }
        inAnalyser.connect(convolver);
        convolver.connect(masterLvl);
        masterLvl.connect(outAnalyser);
        outAnalyser.connect(output);
        return {
          input,
          output,
          inAnalyser,
          outAnalyser,
          cleanup,
          updateParams: (nextSlot) => {
            masterLvl.gain.setTargetAtTime(dbToGain(nextSlot.masterLevelDb), ctx.currentTime, 0.015);
          },
        };
      }

      const slotRef = { current: slot };
      let cursor: AudioNode = inAnalyser;
      if (!isPedal && slot.gateEnabled) {
        const slotGate = createNoiseGateNode(ctx, () => slotRef.current.gateThresholdDb);
        cleanups.push(() => {
          try {
            slotGate.disconnect();
          } catch {
            // ignore
          }
        });
        cursor.connect(slotGate);
        cursor = slotGate;
      }

      const computeCurve = (preGainDb: number) => {
        if (lower.includes('5150') || lower.includes('djent') || lower.includes('high') || lower.includes('fuzz')) {
          return makeDistortionCurve(8.5 * dbToGain(preGainDb * 0.4), 0.14);
        }
        if (lower.includes('plexi') || lower.includes('ts9') || lower.includes('drive')) {
          return makeDistortionCurve(4.2 * dbToGain(preGainDb * 0.35), 0.09);
        }
        return makeDistortionCurve(1.8 * dbToGain(preGainDb * 0.25), 0.04);
      };

      let lastPreGainDb = slot.preGainDb;
      const preGain = ctx.createGain();
      preGain.gain.value = dbToGain(slot.preGainDb);
      const shaper = ctx.createWaveShaper();
      shaper.curve = computeCurve(slot.preGainDb);
      shaper.oversample = this.ecoMode ? 'none' : '2x';

      cursor.connect(preGain);
      preGain.connect(shaper);

      let bass: BiquadFilterNode | null = null;
      let mid: BiquadFilterNode | null = null;
      let treble: BiquadFilterNode | null = null;

      if (!isPedal && slot.eqEnabled) {
        bass = ctx.createBiquadFilter();
        bass.type = 'lowshelf';
        bass.frequency.value = 120;
        bass.gain.value = slot.bassDb;

        mid = ctx.createBiquadFilter();
        mid.type = 'peaking';
        mid.frequency.value = 750;
        mid.Q.value = 0.85;
        mid.gain.value = slot.midDb;

        treble = ctx.createBiquadFilter();
        treble.type = 'highshelf';
        treble.frequency.value = 3100;
        treble.gain.value = slot.trebleDb;

        shaper.connect(bass);
        bass.connect(mid);
        mid.connect(treble);
        treble.connect(masterLvl);
      } else {
        shaper.connect(masterLvl);
      }

      masterLvl.connect(outAnalyser);
      outAnalyser.connect(output);
      return {
        input,
        output,
        inAnalyser,
        outAnalyser,
        cleanup,
        updateParams: (nextSlot) => {
          slotRef.current = nextSlot;
          const now = ctx.currentTime;
          preGain.gain.setTargetAtTime(dbToGain(nextSlot.preGainDb), now, 0.015);
          if (Math.abs(nextSlot.preGainDb - lastPreGainDb) > 0.01) {
            lastPreGainDb = nextSlot.preGainDb;
            shaper.curve = computeCurve(nextSlot.preGainDb);
          }
          bass?.gain.setTargetAtTime(nextSlot.bassDb, now, 0.015);
          mid?.gain.setTargetAtTime(nextSlot.midDb, now, 0.015);
          treble?.gain.setTargetAtTime(nextSlot.trebleDb, now, 0.015);
          masterLvl.gain.setTargetAtTime(dbToGain(nextSlot.masterLevelDb), now, 0.015);
        },
      };
    }

    // DSP_EFFECT (delegated to isolated DSP module with per-slot params)
    const dsp = resolveSlotDspParams(slot, this.currentDsp ?? undefined);
    const dspUpdater = buildDspEffectNodes(slot.dspKind, {
      ctx,
      dsp,
      inAnalyser,
      outAnalyser,
      output,
      cleanups,
      dbToGain,
    });
    if (dspUpdater) {
      return {
        input,
        output,
        inAnalyser,
        outAnalyser,
        cleanup,
        updateParams: (_nextSlot, nextDsp) => dspUpdater(nextDsp),
      };
    }

    inAnalyser.connect(outAnalyser);
    outAnalyser.connect(output);
    return { input, output, inAnalyser, outAnalyser, cleanup, updateParams: () => {} };
  }
}

export const rigEngine = new WebAudioRigEngine();

// =========================================================================
// Studio Metronome Engine (40 - 240 BPM, 4/4, 3/4, 6/8)
// =========================================================================

export class MetronomeEngine {
  private ctx: AudioContext | null = null;
  private timerId: number | null = null;
  private beatIndex = 0;
  private bpm = 120;
  private beatsPerBar = 4;
  private onBeat: ((beat: number) => void) | null = null;

  start(bpm: number, beatsPerBar: number, onBeat: (beat: number) => void): void {
    this.stop();
    this.bpm = bpm;
    this.beatsPerBar = beatsPerBar;
    this.onBeat = onBeat;
    this.beatIndex = 0;

    const AudioCtx = window.AudioContext || (window as unknown as { webkitAudioContext: typeof AudioContext }).webkitAudioContext;
    if (!this.ctx) this.ctx = new AudioCtx();
    if (this.ctx.state === 'suspended') void this.ctx.resume();

    const tick = () => {
      const currentBeat = this.beatIndex % this.beatsPerBar;
      this.playClick(currentBeat === 0);
      this.onBeat?.(currentBeat);
      this.beatIndex++;
    };

    tick();
    const intervalMs = Math.round((60 / this.bpm) * 1000);
    this.timerId = window.setInterval(tick, intervalMs);
  }

  updateParams(bpm: number, beatsPerBar: number): void {
    if (this.timerId !== null && this.onBeat) {
      this.start(bpm, beatsPerBar, this.onBeat);
    } else {
      this.bpm = bpm;
      this.beatsPerBar = beatsPerBar;
    }
  }

  stop(): void {
    if (this.timerId !== null) {
      window.clearInterval(this.timerId);
      this.timerId = null;
    }
  }

  private playClick(accent: boolean): void {
    if (!this.ctx) return;
    const now = this.ctx.currentTime;
    const osc = this.ctx.createOscillator();
    const gain = this.ctx.createGain();
    osc.type = 'triangle';
    osc.frequency.setValueAtTime(accent ? 1320 : 880, now);
    gain.gain.setValueAtTime(0.001, now);
    gain.gain.linearRampToValueAtTime(accent ? 0.35 : 0.22, now + 0.003);
    gain.gain.exponentialRampToValueAtTime(0.001, now + 0.045);
    osc.connect(gain);
    gain.connect(this.ctx.destination);
    osc.start(now);
    osc.stop(now + 0.05);
  }
}

export const metronomeEngine = new MetronomeEngine();

// =========================================================================
// Dual-Window YIN Chromatic Pitch Detector (ported from TunerSheet.kt)
// =========================================================================

export interface TunerDetection {
  frequencyHz: number | null;
  noteName: string;
  octave: number | null;
  cents: number;
  rmsDb: number;
}

const FLAT_NOTES = ['C', 'Db', 'D', 'Eb', 'E', 'F', 'Gb', 'G', 'Ab', 'A', 'Bb', 'B'];

export function detectPitchYin(
  buffer: Float32Array,
  sampleRate: number,
  a4ReferenceHz: number,
  semitoneTranspose: number
): TunerDetection {
  const n = buffer.length;
  if (n === 0) {
    return { frequencyHz: null, noteName: '--', octave: null, cents: 0, rmsDb: -96 };
  }
  let mean = 0;
  for (let i = 0; i < n; i++) mean += buffer[i];
  mean /= n;
  let sumSq = 0;
  for (let i = 0; i < n; i++) {
    const centered = buffer[i] - mean;
    sumSq += centered * centered;
  }
  const rms = Math.sqrt(sumSq / n);
  const rmsDb = rms > 1e-6 ? 20 * Math.log10(rms) : -96;
  if (rms < 0.002) {
    return { frequencyHz: null, noteName: '--', octave: null, cents: 0, rmsDb };
  }

  const half = Math.floor(n / 2);
  const minTau = Math.max(2, Math.floor(sampleRate / 1100));
  const maxTau = Math.min(half - 2, Math.floor(sampleRate / 55));
  if (maxTau <= minTau) {
    return { frequencyHz: null, noteName: '--', octave: null, cents: 0, rmsDb };
  }

  const trebleWindow = Math.max(128, Math.floor(n / 4));
  const trebleMaxTau = Math.max(2, Math.floor(sampleRate / 171));
  const trebleStart = Math.max(128, n - trebleWindow - trebleMaxTau);
  const bassStart = Math.max(128, n - half - maxTau);
  const bassWindow = Math.max(256, Math.min(half, n - maxTau - bassStart));
  const yin = new Float32Array(maxTau + 1);
  yin[0] = 1;
  let runningSum = 0;

  for (let tau = 1; tau <= maxTau; tau++) {
    const windowSize = tau < trebleMaxTau ? trebleWindow : bassWindow;
    const start = tau < trebleMaxTau ? trebleStart : bassStart;
    let diff = 0;
    for (let j = 0; j < windowSize; j++) {
      const d = buffer[start + j] - buffer[start + j + tau];
      diff += d * d;
    }
    const normalizedDiff = diff / windowSize;
    runningSum += normalizedDiff;
    yin[tau] = runningSum > 0 ? (normalizedDiff * tau) / runningSum : 1;
  }

  let tauEstimate = -1;
  const threshold = 0.15;
  for (let tau = minTau; tau < maxTau; tau++) {
    if (yin[tau] < threshold) {
      while (tau + 1 < maxTau && yin[tau + 1] < yin[tau]) {
        tau++;
      }
      tauEstimate = tau;
      break;
    }
  }

  if (tauEstimate === -1) {
    let minimum = 0.28;
    for (let tau = minTau; tau <= maxTau; tau++) {
      if (yin[tau] < minimum) {
        minimum = yin[tau];
        tauEstimate = tau;
      }
    }
  }
  if (tauEstimate <= minTau || tauEstimate >= maxTau) {
    return { frequencyHz: null, noteName: '--', octave: null, cents: 0, rmsDb };
  }

  // Parabolic interpolation
  let betterTau = tauEstimate;
  if (tauEstimate > 1 && tauEstimate + 1 <= maxTau) {
    const s0 = yin[tauEstimate - 1];
    const s1 = yin[tauEstimate];
    const s2 = yin[tauEstimate + 1];
    const denom = 2 * (2 * s1 - s2 - s0);
    if (Math.abs(denom) > 1e-6) {
      betterTau = tauEstimate + Math.max(-0.5, Math.min(0.5, (s2 - s0) / denom));
    }
  }

  const freq = sampleRate / betterTau;
  if (freq < 55 || freq > 1100) {
    return { frequencyHz: null, noteName: '--', octave: null, cents: 0, rmsDb };
  }

  const midiExact = 69 + 12 * Math.log2(freq / a4ReferenceHz) - semitoneTranspose;
  const midiRounded = Math.round(midiExact);
  const cents = Math.round((midiExact - midiRounded) * 100);
  const noteIdx = ((midiRounded % 12) + 12) % 12;
  const octave = Math.floor(midiRounded / 12) - 1;

  return {
    frequencyHz: freq,
    noteName: FLAT_NOTES[noteIdx],
    octave,
    cents,
    rmsDb,
  };
}
