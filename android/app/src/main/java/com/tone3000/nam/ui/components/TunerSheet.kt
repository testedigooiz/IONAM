package com.tone3000.nam.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import com.tone3000.nam.ui.theme.LocalCordexPalette
import com.tone3000.nam.ui.theme.LocalStudioRackPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.log2
import kotlin.math.roundToInt
import kotlin.math.sqrt

private data class TunerReading(
    val hasSignal: Boolean = false,
    val noteName: String = "--",
    val frequencyHz: Float = 0.0f,
    val cents: Float = 0.0f
)

// Explicit flat notation support (Db, Eb, Gb, Ab, Bb) per OS #08
private val NOTE_NAMES_FLAT = arrayOf("C", "Db", "D", "Eb", "E", "F", "Gb", "G", "Ab", "A", "Bb", "B")

@Composable
fun TunerSheet(
    tunerActive: Boolean,
    monitorCleanSignal: Boolean,
    onSetTunerState: (active: Boolean, monitorCleanSignal: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val cordex = LocalCordexPalette.current
    val palette = LocalStudioRackPalette.current
    val context = LocalContext.current

    var referenceA4 by remember { mutableFloatStateOf(440.0f) }
    var transposeSemitones by remember { mutableIntStateOf(0) } // 0 = Std, -1 = Eb, -2 = D, -3 = Db, -4 = C
    var reading by remember { mutableStateOf(TunerReading()) }

    val hasMicPermission = remember(context) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
    }

    // Only captures audio when tunerActive == true (explicit user activation); zero fake signal on silence.
    LaunchedEffect(tunerActive, hasMicPermission, referenceA4, transposeSemitones) {
        if (!tunerActive || !hasMicPermission) {
            reading = TunerReading()
            return@LaunchedEffect
        }
        withContext(Dispatchers.IO) {
            val sampleRate = 48000
            val minBuf = AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)

            val recorder = runCatching {
                AudioRecord(
                    MediaRecorder.AudioSource.UNPROCESSED,
                    sampleRate,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    minBuf
                )
            }.getOrNull()

            if (recorder == null || recorder.state != AudioRecord.STATE_INITIALIZED) {
                recorder?.release()
                reading = TunerReading()
                return@withContext
            }

            val analysisSize = 4096 // 85.3 ms @ 48 kHz -> ~7 full cycles of E2, ~28 cycles of E4
            val hopSize = 1024      // ~21.3 ms hop
            val pcm = ShortArray(hopSize)
            val ringBuf = FloatArray(analysisSize)
            val cleanBuf = FloatArray(analysisSize)
            val yinBuf = FloatArray(analysisSize / 2)
            val freqWindow = ArrayDeque<Float>(7)

            var lockedMidi: Int? = null
            var candidateMidi: Int? = null
            var consecutiveFrames = 0
            var smoothedHz = 0.0f
            var smoothedCents = 0.0f
            var lastUiEmitNs = 0L
            var silentFrames = 0
            var prevRms = 0.0f

            val attackThresholdDbfs = -54.0f
            val holdThresholdDbfs = -60.0f

            // 2nd-order Butterworth high-pass @ 70 Hz (kills 50/60 Hz mains hum that masks G3/B3/E4)
            // + gentle 1-pole low-pass @ 2200 Hz (cleans pick clicks without dulling treble strings)
            val hpBiquad = run {
                val w0 = 2.0 * kotlin.math.PI * 70.0 / sampleRate.toDouble()
                val cosW0 = kotlin.math.cos(w0)
                val sinW0 = kotlin.math.sin(w0)
                val alpha = sinW0 / (2.0 * 0.70710678)
                val a0 = 1.0 + alpha
                doubleArrayOf(
                    ((1.0 + cosW0) * 0.5) / a0,
                    (-(1.0 + cosW0)) / a0,
                    ((1.0 + cosW0) * 0.5) / a0,
                    (-2.0 * cosW0) / a0,
                    (1.0 - alpha) / a0
                )
            }
            val lpAlpha = (2.0 * kotlin.math.PI * 2200.0 / sampleRate.toDouble()).let { x -> (x / (x + 1.0)).toFloat() }

            try {
                recorder.startRecording()
                while (isActive) {
                    val count = recorder.read(pcm, 0, hopSize)
                    if (count <= 0) {
                        continue
                    }

                    // Shift ring buffer and append new hop samples
                    if (count < analysisSize) {
                        System.arraycopy(ringBuf, count, ringBuf, 0, analysisSize - count)
                    }
                    val writeOffset = (analysisSize - count).coerceAtLeast(0)
                    for (i in 0 until count.coerceAtMost(analysisSize)) {
                        ringBuf[writeOffset + i] = pcm[i] / 32768.0f
                    }

                    // Compute DC offset & RMS dBFS on raw clean buffer
                    var mean = 0.0
                    for (i in 0 until analysisSize) mean += ringBuf[i]
                    mean /= analysisSize.toDouble()

                    var sumSq = 0.0
                    for (i in 0 until analysisSize) {
                        val v = (ringBuf[i] - mean).toFloat()
                        cleanBuf[i] = v
                        sumSq += (v * v)
                    }
                    val rms = sqrt(sumSq / analysisSize.toDouble()).toFloat()
                    val rmsDbfs = if (rms > 1e-6f) (20.0f * log10(rms)) else -96.0f

                    // Sensitive gate (-54 dBFS attack, -60 dBFS hold while locked)
                    val activeGate = if (lockedMidi != null) holdThresholdDbfs else attackThresholdDbfs
                    if (rmsDbfs < activeGate) {
                        prevRms = rms
                        silentFrames++
                        if (silentFrames >= 5) { // ~105ms grace before clearing to avoid flicker
                            freqWindow.clear()
                            lockedMidi = null
                            candidateMidi = null
                            consecutiveFrames = 0
                            smoothedHz = 0.0f
                            smoothedCents = 0.0f
                            if (reading.hasSignal) {
                                reading = TunerReading()
                            }
                        }
                        continue
                    }
                    silentFrames = 0

                    // Pick-attack transient blanker: skip 1 hop (~21ms) on sudden pluck spike (> 2.3x RMS)
                    // so initial sharp string-stretch transient never perturbs the needle.
                    val isPluckTransient = prevRms > 1e-4f && rms > prevRms * 2.3f
                    prevRms = rms
                    if (isPluckTransient) {
                        continue
                    }

                    // Apply 70 Hz 2nd-order high-pass (kills 50/60Hz hum) + 2200 Hz low-pass on analysis copy only
                    var z1 = 0.0
                    var z2 = 0.0
                    val b0 = hpBiquad[0]; val b1 = hpBiquad[1]; val b2 = hpBiquad[2]
                    val a1 = hpBiquad[3]; val a2 = hpBiquad[4]
                    for (i in 0 until analysisSize) {
                        val x = cleanBuf[i].toDouble()
                        val y = b0 * x + z1
                        z1 = b1 * x - a1 * y + z2
                        z2 = b2 * x - a2 * y
                        cleanBuf[i] = y.toFloat()
                    }
                    var lpState = cleanBuf[0]
                    for (i in 1 until analysisSize) {
                        lpState += lpAlpha * (cleanBuf[i] - lpState)
                        cleanBuf[i] = lpState
                    }

                    // Dual-window YIN pitch detector (short window for treble G3/B3/E4, full window for bass E2/A2/D3)
                    val rawHz = estimatePitchYin(cleanBuf, analysisSize, sampleRate, yinBuf)
                    if (rawHz !in 55.0f..1100.0f) {
                        continue
                    }

                    // 7-sample median filter eliminates single-frame jitter & harmonic spikes
                    if (freqWindow.size >= 7) freqWindow.removeFirst()
                    freqWindow.addLast(rawHz)
                    val sortedFreqs = freqWindow.sorted()
                    val medianHz = sortedFreqs[sortedFreqs.size / 2]

                    val midiFloat = 69.0 + 12.0 * log2((medianHz / referenceA4).toDouble()) - transposeSemitones
                    val nearestMidi = midiFloat.roundToInt()

                    // Note lock with ±65 cent hysteresis + 3 consecutive frames to switch note
                    val currentLocked = lockedMidi
                    val withinHysteresis = currentLocked != null && abs((midiFloat - currentLocked) * 100.0) <= 65.0
                    val activeMidi = if (withinHysteresis) {
                        candidateMidi = currentLocked
                        consecutiveFrames = 3
                        currentLocked!!
                    } else {
                        if (candidateMidi == nearestMidi) {
                            consecutiveFrames++
                        } else {
                            candidateMidi = nearestMidi
                            consecutiveFrames = 1
                        }
                        if (consecutiveFrames >= 3) {
                            lockedMidi = nearestMidi
                            smoothedHz = medianHz
                            smoothedCents = ((midiFloat - nearestMidi) * 100.0).toFloat().coerceIn(-50.0f, 50.0f)
                            nearestMidi
                        } else {
                            currentLocked ?: continue
                        }
                    }

                    // Adaptive EMA damping: responsive when turning pegs (>6 cents delta), rock-solid near tune!
                    if (smoothedHz <= 0.0f || abs(medianHz - smoothedHz) / smoothedHz > 0.08f) {
                        smoothedHz = medianHz
                    } else {
                        val rawMidi = 69.0 + 12.0 * log2((medianHz / referenceA4).toDouble()) - transposeSemitones
                        val rawCentsNow = ((rawMidi - activeMidi) * 100.0).toFloat()
                        val alpha = if (abs(rawCentsNow - smoothedCents) > 6.0f) 0.28f else 0.10f
                        smoothedHz = smoothedHz * (1.0f - alpha) + medianHz * alpha
                    }

                    val smoothedMidiFloat = 69.0 + 12.0 * log2((smoothedHz / referenceA4).toDouble()) - transposeSemitones
                    val targetCents = ((smoothedMidiFloat - activeMidi) * 100.0).toFloat().coerceIn(-50.0f, 50.0f)
                    val centsAlpha = if (abs(targetCents - smoothedCents) > 6.0f) 0.30f else 0.12f
                    smoothedCents = smoothedCents * (1.0f - centsAlpha) + targetCents * centsAlpha
                    val displayCents = if (abs(smoothedCents) < 0.4f) 0.0f else smoothedCents

                    // Throttle UI text updates to ~16 Hz (every 60 ms); needle interpolates smoothly at 60 fps
                    val nowNs = System.nanoTime()
                    if (nowNs - lastUiEmitNs >= 60_000_000L || !reading.hasSignal) {
                        lastUiEmitNs = nowNs
                        val noteIdx = ((activeMidi % 12) + 12) % 12
                        val octave = (activeMidi / 12) - 1
                        reading = TunerReading(
                            hasSignal = true,
                            noteName = "${NOTE_NAMES_FLAT[noteIdx]}$octave",
                            frequencyHz = smoothedHz,
                            cents = displayCents
                        )
                    }
                }
            } finally {
                runCatching { recorder.stop() }
                recorder.release()
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            reading = TunerReading()
            onSetTunerState(false, false)
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        RackFaceplateContainer(
            useOliveOrAmpPlate = false,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TunerIcon(color = palette.pedalColor, modifier = Modifier.size(22.dp))
                        Column {
                            Text(
                                text = "AFINADOR CROMÁTICO (DI)",
                                color = cordex.textPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (tunerActive) {
                                    "NAM/EQ/GATE DESLIGADOS • SINAL LIMPO"
                                } else {
                                    "STANDBY • TOQUE PARA CAPTAR"
                                },
                                color = if (tunerActive) palette.accentLedActive else cordex.textSecondary,
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Fechar", tint = cordex.textPrimary)
                    }
                }

                // Explicit Activate / Pause Tuner Capture Button
                Button(
                    onClick = { onSetTunerState(!tunerActive, monitorCleanSignal) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (tunerActive) palette.accentLedBypass else palette.accentLedActive
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                ) {
                    Icon(
                        imageVector = if (tunerActive) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = Color(0xFF0A1216)
                    )
                    Spacer(modifier = Modifier.padding(horizontal = 3.dp))
                    Text(
                        text = if (tunerActive) "PAUSAR AFINADOR" else "ATIVAR AFINADOR",
                        color = Color(0xFF0A1216),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 12.sp
                    )
                }

                // Clean DI Monitor vs Silent Tuning Switch
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (monitorCleanSignal) "Monitor Limpo (DI)" else "Afinação Silenciosa",
                            color = palette.inkPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (monitorCleanSignal) "Saída passa sinal direto sem NAM" else "Saída mutada (0.0f / -96 dBFS)",
                            color = palette.inkSecondary,
                            fontSize = 11.sp
                        )
                    }
                    Switch(
                        checked = monitorCleanSignal,
                        onCheckedChange = { clean -> onSetTunerState(tunerActive, clean) }
                    )
                }

                // Detected Note + Direction Indicator + Hz + Cents (smooth 60 fps needle)
                val inTune = tunerActive && reading.hasSignal && abs(reading.cents) <= 2.0f
                val animatedCents by animateFloatAsState(
                    targetValue = if (tunerActive && reading.hasSignal) reading.cents else 0.0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow
                    ),
                    label = "tunerNeedle"
                )
                val noteColor = when {
                    !tunerActive || !reading.hasSignal -> palette.inkSecondary
                    inTune -> palette.accentLedActive
                    else -> palette.accentLedBypass
                }
                val tuningCue = when {
                    !tunerActive -> "STANDBY"
                    !reading.hasSignal -> "TOQUE UMA CORDA"
                    inTune -> "● AFINADO"
                    reading.cents < -2.0f -> "▲ APERTAR (BAIXO)"
                    else -> "▼ AFROUXAR (ALTO)"
                }

                // Recessed OLED Tuner Display (#12171D + #475569 border)
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = cordex.oledBg,
                    border = BorderStroke(1.dp, cordex.oledInsetBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (tunerActive) reading.noteName else "--",
                            color = if (!tunerActive || !reading.hasSignal) Color(0xFF94A3B8) else noteColor,
                            fontSize = 48.sp,
                            fontWeight = FontWeight.ExtraBold,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = tuningCue,
                            color = if (!tunerActive || !reading.hasSignal) Color(0xFF94A3B8) else noteColor,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                        Text(
                            text = if (tunerActive && reading.hasSignal) {
                                String.format(Locale.US, "%.2f Hz  •  %+.1f cents", reading.frequencyHz, reading.cents)
                            } else if (!tunerActive) {
                                "Captura pausada (STANDBY)"
                            } else {
                                "Sem sinal de entrada (0.0 Hz)"
                            },
                            color = Color(0xFFD8E1EB),
                            fontSize = 12.sp,
                            fontFamily = FontFamily.Monospace,
                            style = TextStyle(fontFeatureSettings = "tnum")
                        )
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(34.dp)
                                .background(Color(0xFF1A222C), RoundedCornerShape(6.dp))
                        ) {
                            val midX = size.width / 2f
                            val midY = size.height / 2f
                            for (step in -5..5) {
                                val x = midX + (step / 5f) * (size.width * 0.44f)
                                val tickH = if (step == 0) size.height * 0.72f else size.height * 0.35f
                                drawLine(
                                    color = if (step == 0) Color(0xFF22FF9E) else Color(0xFF5A6B7E),
                                    start = Offset(x, midY - tickH / 2f),
                                    end = Offset(x, midY + tickH / 2f),
                                    strokeWidth = if (step == 0) 3.dp.toPx() else 1.5.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            }
                            if (tunerActive && reading.hasSignal) {
                                val needleX = midX + (animatedCents / 50f) * (size.width * 0.44f)
                                drawLine(
                                    color = noteColor,
                                    start = Offset(needleX, 4.dp.toPx()),
                                    end = Offset(needleX, size.height - 4.dp.toPx()),
                                    strokeWidth = 4.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                    }
                }

                // Semitone / Flat Transposition Selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val options = listOf(0 to "Std", -1 to "Eb", -2 to "D", -3 to "Db", -4 to "C")
                    options.forEach { (semi, label) ->
                        val selected = transposeSemitones == semi
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (selected) palette.knobTrackFill else palette.rackPanel,
                            border = BorderStroke(1.dp, if (selected) palette.knobTrackFill else palette.rackBorder),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { transposeSemitones = semi }
                        ) {
                            Text(
                                text = label,
                                color = if (selected) Color(0xFF081018) else palette.inkPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
                            )
                        }
                    }
                }

                // A4 Reference Calibration
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Referência A4", color = palette.inkSecondary, fontSize = 12.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(432f, 440f, 442f).forEach { ref ->
                            val selected = abs(referenceA4 - ref) < 0.1f
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (selected) palette.accentLedActive else palette.rackPanel,
                                border = BorderStroke(1.dp, palette.rackBorder),
                                modifier = Modifier.clickable { referenceA4 = ref }
                            ) {
                                Text(
                                    text = "${ref.toInt()} Hz",
                                    color = if (selected) Color(0xFF081018) else palette.inkPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Dual-window YIN pitch estimator (de Cheveigné & Kawahara 2002) using CMNDF:
 * - Uses the most recent 1024-sample window for treble lags (tau < 280, > 171 Hz: G3/B3/E4+)
 *   so fast treble string decay doesn't inflate d(tau).
 * - Uses full 2048-sample window for bass lags (tau >= 280, <= 171 Hz: E2/A2/D3).
 * - Parabolic interpolation gives sub-cent precision across the entire fretboard (55..1100 Hz).
 */
private fun estimatePitchYin(
    samples: FloatArray,
    length: Int,
    sampleRate: Int,
    yinBuf: FloatArray
): Float {
    val halfLen = (length / 2).coerceAtMost(yinBuf.size)
    val minTau = (sampleRate / 1100).coerceAtLeast(24) // ~43 @ 48 kHz
    val maxTau = (sampleRate / 55).coerceAtMost(halfLen - 2) // ~872 @ 48 kHz
    if (maxTau <= minTau) return 0.0f

    // 1. Difference function d(tau) on most recent samples (skipping initial HPF settle samples)
    val trebleStart = (length - 1024 - 280).coerceAtLeast(256)
    val bassStart = (length - halfLen - maxTau).coerceAtLeast(256)
    val bassWindow = (length - maxTau - bassStart).coerceIn(512, halfLen)

    yinBuf[0] = 1.0f
    var runningSum = 0.0
    for (tau in 1..maxTau) {
        val win = if (tau < 280) 1024 else bassWindow
        val start = if (tau < 280) trebleStart else bassStart
        var diffSum = 0.0
        for (j in 0 until win) {
            val delta = samples[start + j] - samples[start + j + tau]
            diffSum += delta * delta
        }
        // Normalize per-sample energy so treble (win=1024) and bass (win=bassWindow) share one scale
        val normDiff = diffSum / win.toDouble()
        runningSum += normDiff
        yinBuf[tau] = if (runningSum > 1e-12) {
            (normDiff * tau / runningSum).toFloat()
        } else {
            1.0f
        }
    }

    // 2. Absolute threshold search: first local minimum below 0.15 (accurate for both wound & plain strings)
    val threshold = 0.15f
    var tauEstimate = -1
    var tau = minTau
    while (tau <= maxTau) {
        if (yinBuf[tau] < threshold) {
            while (tau + 1 <= maxTau && yinBuf[tau + 1] < yinBuf[tau]) {
                tau++
            }
            tauEstimate = tau
            break
        }
        tau++
    }

    // Fallback to global minimum up to 0.28 for decaying plain treble strings (G3, B3, E4)
    if (tauEstimate < 0) {
        var minVal = 0.28f
        for (t in minTau..maxTau) {
            if (yinBuf[t] < minVal) {
                minVal = yinBuf[t]
                tauEstimate = t
            }
        }
    }
    if (tauEstimate <= minTau || tauEstimate >= maxTau) return 0.0f

    // 3. Parabolic interpolation around tauEstimate for sub-cent precision
    val s0 = yinBuf[tauEstimate - 1].toDouble()
    val s1 = yinBuf[tauEstimate].toDouble()
    val s2 = yinBuf[tauEstimate + 1].toDouble()
    val denom = 2.0 * (2.0 * s1 - s2 - s0)
    val betterTau = if (abs(denom) > 1e-12) {
        tauEstimate.toDouble() + ((s2 - s0) / denom).coerceIn(-0.5, 0.5)
    } else {
        tauEstimate.toDouble()
    }
    return if (betterTau > 0.0) (sampleRate.toDouble() / betterTau).toFloat() else 0.0f
}
