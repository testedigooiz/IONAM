import assert from 'node:assert/strict';
import test from 'node:test';
import { detectPitchYin } from './webAudioRigEngine';

function makeTone(frequencyHz: number, dcOffset = 0, includeHarmonics = false): Float32Array {
  const sampleRate = 24000;
  const samples = new Float32Array(2048);
  for (let i = 0; i < samples.length; i++) {
    const phase = (2 * Math.PI * frequencyHz * i) / sampleRate;
    samples[i] =
      dcOffset +
      0.3 * Math.sin(phase) +
      (includeHarmonics ? 0.55 * Math.sin(phase * 2) + 0.2 * Math.sin(phase * 3) : 0);
  }
  return samples;
}

test('YIN detects bass and treble fundamentals after downsampling', () => {
  for (const frequency of [82.41, 440, 1050]) {
    const result = detectPitchYin(makeTone(frequency), 24000, 440, 0);
    assert.ok(result.frequencyHz !== null, `expected a pitch for ${frequency} Hz`);
    assert.ok(Math.abs(result.frequencyHz - frequency) < 1, `${frequency} Hz detected as ${result.frequencyHz}`);
  }
});

test('YIN rejects DC-only input and keeps the fundamental with strong harmonics', () => {
  const dcOnly = detectPitchYin(new Float32Array(2048).fill(0.1), 24000, 440, 0);
  assert.equal(dcOnly.frequencyHz, null);

  const result = detectPitchYin(makeTone(82.41, 0.1, true), 24000, 440, 0);
  assert.ok(result.frequencyHz !== null);
  assert.ok(Math.abs(result.frequencyHz - 82.41) < 1, `fundamental detected as ${result.frequencyHz}`);
});
