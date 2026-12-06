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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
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
    isEn: Boolean,
    tunerActive: Boolean,
    monitorCleanSignal: Boolean,
    onSetTunerState: (active: Boolean, monitorCleanSignal: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current

    var referenceA4 by remember { mutableFloatStateOf(440.0f) }
    var transposeSemitones by remember { mutableIntStateOf(0) } // 0 = Std, -1 = Eb, -2 = D, -3 = Db, -4 = C
    var reading by remember { mutableStateOf(TunerReading()) }
    val currentReferenceA4 = rememberUpdatedState(referenceA4)
    val currentTransposeSemitones = rememberUpdatedState(transposeSemitones)

    val hasMicPermission = remember(context) {
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
    }

    LaunchedEffect(Unit) {
        if (!tunerActive) onSetTunerState(true, monitorCleanSignal)
    }

    // Capture starts when the tuner opens and remains limited to the active tuner session.
    LaunchedEffect(tunerActive, hasMicPermission) {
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
            val yinSamples = FloatArray(analysisSize / 2)
            val yinBuf = FloatArray(yinSamples.size / 2)
            val freqWindow = ArrayDeque<Float>(5)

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

                    for (i in yinSamples.indices) {
                        yinSamples[i] = (cleanBuf[i * 2] + cleanBuf[i * 2 + 1]) * 0.5f
                    }

                    // Keep the 85 ms window while halving detector work.
                    val rawHz = estimatePitchYin(yinSamples, yinSamples.size, sampleRate / 2, yinBuf)
                    if (rawHz !in 55.0f..1100.0f) {
                        continue
                    }

                    if (freqWindow.size >= 5) freqWindow.removeFirst()
                    freqWindow.addLast(rawHz)
                    val sortedFreqs = freqWindow.sorted()
                    val medianHz = sortedFreqs[sortedFreqs.size / 2]

                    val a4ReferenceHz = currentReferenceA4.value
                    val transposition = currentTransposeSemitones.value
                    val midiFloat = 69.0 + 12.0 * log2((medianHz / a4ReferenceHz).toDouble()) - transposition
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
                        val rawMidi = 69.0 + 12.0 * log2((medianHz / a4ReferenceHz).toDouble()) - transposition
                        val rawCentsNow = ((rawMidi - activeMidi) * 100.0).toFloat()
                        val alpha = if (abs(rawCentsNow - smoothedCents) > 6.0f) 0.40f else 0.18f
                        smoothedHz = smoothedHz * (1.0f - alpha) + medianHz * alpha
                    }

                    val smoothedMidiFloat = 69.0 + 12.0 * log2((smoothedHz / a4ReferenceHz).toDouble()) - transposition
                    val targetCents = ((smoothedMidiFloat - activeMidi) * 100.0).toFloat().coerceIn(-50.0f, 50.0f)
                    val centsAlpha = if (abs(targetCents - smoothedCents) > 6.0f) 0.45f else 0.20f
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

    val inTune = tunerActive && reading.hasSignal && abs(reading.cents) <= 5.0f
    val animatedCents by animateFloatAsState(
        targetValue = if (tunerActive && reading.hasSignal) reading.cents else 0.0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "tunerNeedle"
    )
    val noteColor = when {
        !tunerActive || !reading.hasSignal -> Color(0xFF64748B)
        inTune -> Color(0xFF22FF9E)
        else -> Color(0xFFF8FAFC)
    }
    val octave = reading.noteName.takeLastWhile { it.isDigit() }
    val note = reading.noteName.dropLast(octave.length).ifBlank { "--" }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.82f)
                .widthIn(max = 672.dp),
            shape = RoundedCornerShape(12.dp),
            color = Color(0xFF1A2028),
            border = BorderStroke(1.dp, Color(0xFF5A6B7E))
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF12171D))
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TunerIcon(
                            color = if (tunerActive) Color(0xFF34D399) else Color(0xFF94A3B8),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (isEn) "CHROMATIC DI TUNER • YIN" else "AFINADOR CROMÁTICO DI • YIN",
                            color = Color(0xFFE2E8F0),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = if (isEn) "Close tuner" else "Fechar afinador",
                            tint = Color(0xFFCBD5E1),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp)
                        .height(150.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .weight(1.05f)
                            .fillMaxHeight(),
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFF10151B),
                        border = BorderStroke(1.dp, Color(0xFF334155))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.Bottom) {
                                Text(
                                    text = note,
                                    color = noteColor,
                                    fontSize = 42.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                                if (octave.isNotEmpty()) {
                                    Text(
                                        text = octave,
                                        color = Color(0xFF94A3B8),
                                        fontSize = 19.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Monospace,
                                        modifier = Modifier.padding(bottom = 4.dp)
                                    )
                                }
                            }
                            Text(
                                text = if (reading.hasSignal) {
                                    String.format(
                                        Locale.US,
                                        "%.1f Hz  •  %+.1f cents",
                                        reading.frequencyHz,
                                        reading.cents
                                    )
                                } else if (!hasMicPermission) {
                                    if (isEn) "Microphone permission required" else "Permissão de microfone necessária"
                                } else {
                                    if (isEn) "Play a single string..." else "Toque uma corda..."
                                },
                                color = Color(0xFF94A3B8),
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 1
                            )
                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(20.dp)
                                    .background(Color(0xFF1B222C), RoundedCornerShape(100.dp))
                            ) {
                                val midX = size.width / 2f
                                val midY = size.height / 2f
                                drawLine(
                                    color = Color(0xFF475569),
                                    start = Offset(0f, midY),
                                    end = Offset(size.width, midY),
                                    strokeWidth = 1.dp.toPx()
                                )
                                drawLine(
                                    color = Color(0xFF22FF9E),
                                    start = Offset(midX, 0f),
                                    end = Offset(midX, size.height),
                                    strokeWidth = 2.dp.toPx()
                                )
                                val needleX = midX + (animatedCents / 50f).coerceIn(-1f, 1f) *
                                    (size.width * 0.44f)
                                drawCircle(
                                    color = noteColor,
                                    radius = 5.dp.toPx(),
                                    center = Offset(needleX, midY)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("-50c", color = Color(0xFF64748B), fontSize = 8.sp)
                                Text(
                                    if (isEn) "IN TUNE" else "AFINADO",
                                    color = if (inTune) Color(0xFF22FF9E) else Color(0xFF64748B),
                                    fontSize = 8.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text("+50c", color = Color(0xFF64748B), fontSize = 8.sp)
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .weight(0.95f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(30.dp)
                                .clickable {
                                    onSetTunerState(tunerActive, !monitorCleanSignal)
                                },
                            shape = RoundedCornerShape(8.dp),
                            color = if (monitorCleanSignal) Color.White else Color(0xFF252D36),
                            border = BorderStroke(
                                1.dp,
                                if (monitorCleanSignal) Color.White else Color(0xFF475569)
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    if (isEn) "Clean Monitor (DI)" else "Monitor Limpo (DI)",
                                    color = if (monitorCleanSignal) Color(0xFF0E1318) else Color(0xFFE2E8F0),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    if (monitorCleanSignal) "ON" else "OFF",
                                    color = if (monitorCleanSignal) Color(0xFF0E1318) else Color(0xFF94A3B8),
                                    fontSize = 9.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                if (isEn) "TUNING / TRANSPOSITION" else "AFINAÇÃO / TRANSPOSIÇÃO",
                                color = Color(0xFF94A3B8),
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                listOf(0 to "Std", -1 to "Eb", -2 to "D", -3 to "Db", -4 to "C")
                                    .forEach { (semitones, label) ->
                                        val selected = transposeSemitones == semitones
                                        Surface(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(28.dp)
                                                .clickable { transposeSemitones = semitones },
                                            shape = RoundedCornerShape(5.dp),
                                            color = if (selected) Color.White else Color(0xFF252D36),
                                            border = BorderStroke(
                                                1.dp,
                                                if (selected) Color.White else Color(0xFF475569)
                                            )
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    label,
                                                    color = if (selected) Color(0xFF0E1318) else Color(0xFFCBD5E1),
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                if (isEn) "REFERENCE A4" else "CALIBRAÇÃO A4",
                                color = Color(0xFF94A3B8),
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                listOf(432f, 440f, 442f).forEach { ref ->
                                    val selected = abs(referenceA4 - ref) < 0.1f
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(28.dp)
                                            .clickable { referenceA4 = ref },
                                        shape = RoundedCornerShape(5.dp),
                                        color = if (selected) Color.White else Color(0xFF252D36),
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) Color.White else Color(0xFF475569)
                                        )
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                "${ref.toInt()} Hz",
                                                color = if (selected) Color(0xFF0E1318) else Color(0xFFCBD5E1),
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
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
 * - Uses the most recent quarter-window for treble lags (above 171 Hz) so fast treble decay
 *   doesn't inflate d(tau).
 * - Uses the full half-window for bass lags down to E2.
 * - Parabolic interpolation gives sub-cent precision across the entire fretboard (55..1100 Hz).
 */
private fun estimatePitchYin(
    samples: FloatArray,
    length: Int,
    sampleRate: Int,
    yinBuf: FloatArray
): Float {
    val halfLen = (length / 2).coerceAtMost(yinBuf.size)
    val minTau = (sampleRate / 1100).coerceAtLeast(2)
    val maxTau = (sampleRate / 55).coerceAtMost(halfLen - 2)
    if (maxTau <= minTau) return 0.0f

    // 1. Difference function d(tau) on most recent samples (skipping initial HPF settle samples)
    val trebleWindow = (length / 4).coerceAtLeast(128)
    val trebleMaxTau = (sampleRate / 171).coerceAtLeast(2)
    val trebleStart = (length - trebleWindow - trebleMaxTau).coerceAtLeast(128)
    val bassStart = (length - halfLen - maxTau).coerceAtLeast(256)
    val bassWindow = (length - maxTau - bassStart).coerceIn(512, halfLen)

    yinBuf[0] = 1.0f
    var runningSum = 0.0
    for (tau in 1..maxTau) {
        val win = if (tau < trebleMaxTau) trebleWindow else bassWindow
        val start = if (tau < trebleMaxTau) trebleStart else bassStart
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
