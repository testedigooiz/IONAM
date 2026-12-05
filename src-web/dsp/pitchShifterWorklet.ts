const WORKLET_CODE = `
const RING_SIZE = 8192;
const RING_MASK = RING_SIZE - 1;

function createHann(len) {
  const w = new Float32Array(len);
  for (let i = 0; i < len; i++) {
    w[i] = 0.5 * (1 - Math.cos((2 * Math.PI * i) / (len - 1)));
  }
  return w;
}

// High-precision WSOLA Pitch Shifter (coarse-to-fine phase-aligned overlap-add)
class CordexWhammyProcessor extends AudioWorkletProcessor {
  static get parameterDescriptors() {
    return [
      { name: 'semitones', defaultValue: 12, minValue: -24, maxValue: 24, automationRate: 'k-rate' },
      { name: 'pedal', defaultValue: 1.0, minValue: 0, maxValue: 1, automationRate: 'k-rate' },
      { name: 'dryMix', defaultValue: 0.0, minValue: 0, maxValue: 1, automationRate: 'k-rate' },
    ];
  }

  constructor() {
    super();
    this.ring = new Float32Array(RING_SIZE);
    this.writeIdx = 0;
    this.grainSize = 1024;
    this.halfGrain = 512;
    this.hann = createHann(this.grainSize);
    this.phase0 = 0;
    this.phase1 = this.halfGrain;
    this.readPos0 = 0;
    this.readPos1 = 0;
    this.smoothedRatio = 1.0;
    this.lastOut = 0;
  }

  readFrac(pos) {
    const p = ((pos % RING_SIZE) + RING_SIZE) % RING_SIZE;
    const i0 = Math.floor(p) & RING_MASK;
    const i1 = (i0 + 1) & RING_MASK;
    const f = p - Math.floor(p);
    return this.ring[i0] * (1 - f) + this.ring[i1] * f;
  }

  evalCorrelation(cand) {
    const matchLen = 64;
    let corr = 0;
    let norm = 1e-6;
    const candFloor = Math.floor(cand);
    for (let j = 0; j < matchLen; j += 2) {
      const refS = this.ring[(this.writeIdx - matchLen + j) & RING_MASK];
      const candS = this.ring[(candFloor + j) & RING_MASK];
      corr += refS * candS;
      norm += candS * candS;
    }
    return corr / Math.sqrt(norm);
  }

  findAlignedStart(nominalPos) {
    let bestLag = 0;
    let bestScore = -1e9;
    for (let lag = -128; lag <= 128; lag += 4) {
      const score = this.evalCorrelation(nominalPos + lag);
      if (score > bestScore) {
        bestScore = score;
        bestLag = lag;
      }
    }
    let bestPos = nominalPos + bestLag;
    for (let fine = -3; fine <= 3; fine++) {
      if (fine === 0) continue;
      const cand = nominalPos + bestLag + fine;
      const score = this.evalCorrelation(cand);
      if (score > bestScore) {
        bestScore = score;
        bestPos = cand;
      }
    }
    return bestPos;
  }

  process(inputs, outputs, parameters) {
    const inp = inputs[0] && inputs[0][0];
    const out = outputs[0] && outputs[0][0];
    if (!out) return true;
    if (!inp) {
      out.fill(0);
      return true;
    }

    const semi = parameters.semitones[0];
    const pedal = parameters.pedal[0];
    const dryMix = parameters.dryMix[0];
    const targetRatio = Math.pow(2, (semi * pedal) / 12);

    const len = out.length;
    for (let i = 0; i < len; i++) {
      const x = inp[i];
      this.ring[this.writeIdx] = x;
      this.smoothedRatio = this.smoothedRatio * 0.996 + targetRatio * 0.004;

      const headroom = this.smoothedRatio > 1.0
        ? (this.smoothedRatio - 1.0) * this.grainSize + 256
        : 512;

      if (this.phase0 === 0) {
        this.readPos0 = this.findAlignedStart(this.writeIdx - headroom);
      }
      if (this.phase1 === 0) {
        this.readPos1 = this.findAlignedStart(this.writeIdx - headroom);
      }

      const w0 = this.hann[this.phase0];
      const w1 = this.hann[this.phase1];
      const s0 = this.readFrac(this.readPos0);
      const s1 = this.readFrac(this.readPos1);
      const wet = (s0 * w0 + s1 * w1) / (w0 + w1 + 1e-6);

      this.readPos0 += this.smoothedRatio;
      this.readPos1 += this.smoothedRatio;
      this.phase0 = (this.phase0 + 1) % this.grainSize;
      this.phase1 = (this.phase1 + 1) % this.grainSize;
      this.writeIdx = (this.writeIdx + 1) & RING_MASK;

      const mixed = wet * (1 - dryMix * 0.5) + x * dryMix;
      this.lastOut = this.lastOut * 0.15 + mixed * 0.85;
      out[i] = this.smoothedRatio > 2.2 ? this.lastOut : mixed;
    }
    return true;
  }
}

// High-precision YIN Pitch-Tracked Sub-Octaver (-1/-2 OCT) + phase-aligned WSOLA (+1 OCT)
class CordexOctaverProcessor extends AudioWorkletProcessor {
  static get parameterDescriptors() {
    return [
      { name: 'sub1', defaultValue: 0.55, minValue: 0, maxValue: 1, automationRate: 'k-rate' },
      { name: 'sub2', defaultValue: 0.25, minValue: 0, maxValue: 1, automationRate: 'k-rate' },
      { name: 'octUp', defaultValue: 0.0, minValue: 0, maxValue: 1, automationRate: 'k-rate' },
      { name: 'dry', defaultValue: 0.85, minValue: 0, maxValue: 1, automationRate: 'k-rate' },
      { name: 'tone', defaultValue: 0.6, minValue: 0, maxValue: 1, automationRate: 'k-rate' },
    ];
  }

  constructor() {
    super();
    this.ring = new Float32Array(RING_SIZE);
    this.writeIdx = 0;
    this.yinWin = 2048;
    this.halfWin = 1024;
    this.yinBuf = new Float32Array(this.yinWin);
    this.yinCmnd = new Float32Array(this.halfWin + 1);
    this.trackedFreq = 110;
    this.env = 0;
    this.sub1Phase = 0;
    this.sub2Phase = 0;
    this.lpf = 0;

    // +1 OCT WSOLA state
    this.grainSize = 1024;
    this.halfGrain = 512;
    this.hann = createHann(this.grainSize);
    this.upPhase0 = 0;
    this.upPhase1 = this.halfGrain;
    this.upRead0 = 0;
    this.upRead1 = 0;
  }

  evalCorrelation(cand) {
    const matchLen = 64;
    let corr = 0;
    let norm = 1e-6;
    const candFloor = Math.floor(cand);
    for (let j = 0; j < matchLen; j += 2) {
      const refS = this.ring[(this.writeIdx - matchLen + j) & RING_MASK];
      const candS = this.ring[(candFloor + j) & RING_MASK];
      corr += refS * candS;
      norm += candS * candS;
    }
    return corr / Math.sqrt(norm);
  }

  findAlignedStart(nominalPos) {
    let bestLag = 0;
    let bestScore = -1e9;
    for (let lag = -96; lag <= 96; lag += 4) {
      const score = this.evalCorrelation(nominalPos + lag);
      if (score > bestScore) {
        bestScore = score;
        bestLag = lag;
      }
    }
    return nominalPos + bestLag;
  }

  estimateYinPeriod() {
    for (let i = 0; i < this.yinWin; i++) {
      this.yinBuf[i] = this.ring[(this.writeIdx - this.yinWin + i) & RING_MASK];
    }
    const minTau = Math.max(4, Math.floor(sampleRate / 880));
    const maxTau = Math.min(this.halfWin - 1, Math.floor(sampleRate / 55));
    let runningSum = 0;
    this.yinCmnd[0] = 1;
    let tauEst = -1;

    for (let tau = 1; tau <= maxTau; tau++) {
      let diff = 0;
      for (let j = 0; j < this.halfWin; j++) {
        const d = this.yinBuf[j] - this.yinBuf[j + tau];
        diff += d * d;
      }
      runningSum += diff;
      const val = runningSum > 0 ? (diff * tau) / runningSum : 1;
      this.yinCmnd[tau] = val;
      if (tau >= minTau && tauEst === -1 && val < 0.16) {
        if (tau > minTau && this.yinCmnd[tau] > this.yinCmnd[tau - 1]) {
          tauEst = tau - 1;
        }
      }
    }
    if (tauEst === -1) {
      let minVal = 1;
      for (let tau = minTau; tau < maxTau; tau++) {
        if (this.yinCmnd[tau] < minVal) {
          minVal = this.yinCmnd[tau];
          tauEst = tau;
        }
      }
      if (minVal > 0.30) return;
    }
    if (tauEst > 1 && tauEst < maxTau) {
      const s0 = this.yinCmnd[tauEst - 1];
      const s1 = this.yinCmnd[tauEst];
      const s2 = this.yinCmnd[tauEst + 1];
      const denom = 2 * (2 * s1 - s2 - s0);
      const better = Math.abs(denom) > 1e-6 ? tauEst + (s2 - s0) / denom : tauEst;
      const f = sampleRate / Math.max(4, better);
      if (f >= 50 && f <= 950) {
        const ratio = this.trackedFreq > 1 ? f / this.trackedFreq : 1;
        const alpha = (ratio > 1.06 || ratio < 0.94) ? 0.65 : 0.35;
        this.trackedFreq = this.trackedFreq * (1 - alpha) + f * alpha;
      }
    }
  }

  readFrac(pos) {
    const p = ((pos % RING_SIZE) + RING_SIZE) % RING_SIZE;
    const i0 = Math.floor(p) & RING_MASK;
    const i1 = (i0 + 1) & RING_MASK;
    const f = p - Math.floor(p);
    return this.ring[i0] * (1 - f) + this.ring[i1] * f;
  }

  process(inputs, outputs, parameters) {
    const inp = inputs[0] && inputs[0][0];
    const out = outputs[0] && outputs[0][0];
    if (!out) return true;
    if (!inp) {
      out.fill(0);
      return true;
    }

    const sub1Amt = parameters.sub1[0];
    const sub2Amt = parameters.sub2[0];
    const octUpAmt = parameters.octUp[0];
    const dryAmt = parameters.dry[0];
    const toneNorm = parameters.tone[0];

    const cutoffHz = 700 + toneNorm * 6500;
    const alpha = Math.min(0.92, Math.max(0.05, (2 * Math.PI * cutoffHz) / sampleRate));

    if (this.env > 0.005) {
      this.estimateYinPeriod();
    }

    const inc1 = (this.trackedFreq * 0.5) / sampleRate;
    const inc2 = (this.trackedFreq * 0.25) / sampleRate;
    const len = out.length;

    for (let i = 0; i < len; i++) {
      const x = inp[i];
      this.ring[this.writeIdx] = x;

      const absX = Math.abs(x);
      this.env = absX > this.env ? this.env * 0.96 + absX * 0.04 : this.env * 0.9988;

      this.sub1Phase += inc1;
      if (this.sub1Phase >= 1) this.sub1Phase -= 1;
      this.sub2Phase += inc2;
      if (this.sub2Phase >= 1) this.sub2Phase -= 1;

      const s1Wave = Math.sin(2 * Math.PI * this.sub1Phase) * 0.85 + Math.sin(6 * Math.PI * this.sub1Phase) * 0.15;
      const s2Wave = Math.sin(2 * Math.PI * this.sub2Phase) * 0.9 + Math.sin(4 * Math.PI * this.sub2Phase) * 0.1;

      const subEnv = Math.min(0.45, this.env * 1.9);
      const subSignal = (s1Wave * sub1Amt + s2Wave * sub2Amt) * subEnv;

      let upSignal = 0;
      if (octUpAmt > 0.01) {
        if (this.upPhase0 === 0) this.upRead0 = this.findAlignedStart(this.writeIdx - 1280);
        if (this.upPhase1 === 0) this.upRead1 = this.findAlignedStart(this.writeIdx - 1280);
        const w0 = this.hann[this.upPhase0];
        const w1 = this.hann[this.upPhase1];
        upSignal = (this.readFrac(this.upRead0) * w0 + this.readFrac(this.upRead1) * w1) / (w0 + w1 + 1e-6);
        this.upRead0 += 2.0;
        this.upRead1 += 2.0;
      } else {
        this.upRead0 = this.writeIdx - 1280;
        this.upRead1 = this.writeIdx - 1280;
      }
      this.upPhase0 = (this.upPhase0 + 1) % this.grainSize;
      this.upPhase1 = (this.upPhase1 + 1) % this.grainSize;

      const wetRaw = subSignal + upSignal * octUpAmt * 0.75;
      this.lpf = this.lpf + alpha * (wetRaw - this.lpf);

      this.writeIdx = (this.writeIdx + 1) & RING_MASK;
      out[i] = x * dryAmt + this.lpf;
    }
    return true;
  }
}

registerProcessor('cordex-whammy-processor', CordexWhammyProcessor);
registerProcessor('cordex-octaver-processor', CordexOctaverProcessor);
`;

const readyContexts = new WeakSet<AudioContext>();
const pendingLoads = new WeakMap<AudioContext, Promise<boolean>>();

export function isPitchWorkletReady(ctx: AudioContext): boolean {
  return readyContexts.has(ctx);
}

export async function ensurePitchShifterWorklet(ctx: AudioContext): Promise<boolean> {
  if (readyContexts.has(ctx)) return true;
  if (typeof AudioWorkletNode === 'undefined' || !ctx.audioWorklet) return false;

  const existing = pendingLoads.get(ctx);
  if (existing) return existing;

  const promise = (async () => {
    let url: string | null = null;
    try {
      const blob = new Blob([WORKLET_CODE], { type: 'application/javascript' });
      url = URL.createObjectURL(blob);
      await ctx.audioWorklet.addModule(url);
      readyContexts.add(ctx);
      return true;
    } catch {
      return false;
    } finally {
      if (url) URL.revokeObjectURL(url);
    }
  })();

  pendingLoads.set(ctx, promise);
  return promise;
}
