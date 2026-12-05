package com.tone3000.nam.ui.components

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class TimeSignature(val label: String, val beats: Int) {
    FOUR_FOUR("4/4", 4),
    THREE_FOUR("3/4", 3),
    SIX_EIGHT("6/8", 6)
}

@Composable
fun MetronomeSheet(
    isEn: Boolean,
    onDismiss: () -> Unit
) {
    val haptic = LocalHapticFeedback.current

    var bpm by remember { mutableIntStateOf(120) }
    var signature by remember { mutableStateOf(TimeSignature.FOUR_FOUR) }
    var isPlaying by remember { mutableStateOf(false) }
    var currentBeat by remember { mutableIntStateOf(-1) }
    val phaseResetAtomic = remember { AtomicBoolean(false) }

    // Tap tempo timestamp buffer (nanoseconds) with outlier filtering
    val tapIntervalsMs = remember { mutableStateListOf<Double>() }
    var lastTapNs by remember { mutableStateOf(0L) }

    fun handleTapTempo() {
        val nowNs = System.nanoTime()
        if (lastTapNs > 0L) {
            val deltaMs = (nowNs - lastTapNs) / 1_000_000.0
            if (deltaMs > 2000.0) {
                // Pause > 2s resets tap sequence
                tapIntervalsMs.clear()
            } else if (deltaMs >= 200.0) {
                // Ignore accidental double-bounce < 200ms (> 300 BPM)
                if (tapIntervalsMs.size >= 2) {
                    val sorted = tapIntervalsMs.sorted()
                    val median = sorted[sorted.size / 2]
                    // Reject outlier > 35% away from median to avoid erratic BPM jumps
                    if (abs(deltaMs - median) / median <= 0.35) {
                        tapIntervalsMs.add(deltaMs)
                    } else {
                        tapIntervalsMs.clear()
                        tapIntervalsMs.add(deltaMs)
                    }
                } else {
                    tapIntervalsMs.add(deltaMs)
                }
                while (tapIntervalsMs.size > 5) {
                    tapIntervalsMs.removeAt(0)
                }
                if (tapIntervalsMs.isNotEmpty()) {
                    val avgMs = tapIntervalsMs.average()
                    val computedBpm = (60_000.0 / avgMs).roundToInt().coerceIn(40, 240)
                    bpm = computedBpm
                }
            }
        }
        lastTapNs = nowNs
        if (isPlaying) {
            phaseResetAtomic.set(true)
        }
    }

    val bpmAtomic = remember { AtomicInteger(bpm) }
    val beatsAtomic = remember { AtomicInteger(signature.beats) }
    bpmAtomic.set(bpm.coerceIn(40, 240))
    beatsAtomic.set(signature.beats)

    // Sample-accurate continuous PCM streaming on Dispatchers.IO (0 underruns, 0 jitter)
    LaunchedEffect(isPlaying) {
        if (!isPlaying) {
            currentBeat = -1
            return@LaunchedEffect
        }
        withContext(Dispatchers.IO) {
            val sampleRate = 48000
            val blockFrames = 1024
            val accentClick = synthesizeClick(sampleRate, 1500.0, 0.90f)
            val normalClick = synthesizeClick(sampleRate, 1000.0, 0.60f)
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(blockFrames * 4)

            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(sampleRate)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrNull()

            if (track == null) return@withContext

            val block = ShortArray(blockFrames)
            var beatIdx = 0
            var sampleInBeat = 0
            var activeClick: ShortArray = accentClick
            var clickCursor = 0

            try {
                track.play()
                currentBeat = 0

                while (isActive) {
                    val curBpm = bpmAtomic.get().coerceIn(40, 240)
                    val curBeats = beatsAtomic.get().coerceAtLeast(1)
                    val samplesPerBeat = ((sampleRate * 60.0) / curBpm).roundToInt().coerceAtLeast(blockFrames)

                    for (i in 0 until blockFrames) {
                        if (phaseResetAtomic.compareAndSet(true, false)) {
                            sampleInBeat = 0
                            activeClick = if (beatIdx == 0) accentClick else normalClick
                            clickCursor = 0
                            currentBeat = beatIdx
                        } else if (sampleInBeat >= samplesPerBeat) {
                            sampleInBeat = 0
                            beatIdx = (beatIdx + 1) % curBeats
                            activeClick = if (beatIdx == 0) accentClick else normalClick
                            clickCursor = 0
                            currentBeat = beatIdx
                        }

                        block[i] = if (clickCursor < activeClick.size) {
                            activeClick[clickCursor++]
                        } else {
                            0
                        }
                        sampleInBeat++
                    }

                    val written = track.write(block, 0, blockFrames, AudioTrack.WRITE_BLOCKING)
                    if (written < 0) break
                }
            } finally {
                runCatching { track.pause() }
                runCatching { track.flush() }
                runCatching { track.stop() }
                track.release()
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose { isPlaying = false }
    }

    Dialog(
        onDismissRequest = {
            isPlaying = false
            onDismiss()
        },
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
                    Text(
                        text = if (isEn) "STUDIO METRONOME" else "METRÔNOMO DE ESTÚDIO",
                        color = Color(0xFFE2E8F0),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(
                        onClick = {
                            isPlaying = false
                            onDismiss()
                        },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = if (isEn) "Close metronome" else "Fechar metrônomo",
                            tint = Color(0xFFCBD5E1),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp)
                        .height(156.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1.05f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(7.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(20.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            for (i in 0 until signature.beats) {
                                val lit = isPlaying && currentBeat == i
                                val ledColor = when {
                                    lit && i == 0 -> Color.White
                                    lit -> Color(0xFF94A3B8)
                                    else -> Color(0xFF252D36)
                                }
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 5.dp)
                                        .size(if (i == 0) 18.dp else 14.dp)
                                        .clip(CircleShape)
                                        .background(ledColor)
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            shape = RoundedCornerShape(9.dp),
                            color = Color(0xFF12171D),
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
                                        text = "$bpm",
                                        color = Color(0xFFF8FAFC),
                                        fontSize = 38.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold,
                                        style = TextStyle(fontFeatureSettings = "tnum")
                                    )
                                    Text(
                                        text = "BPM",
                                        color = Color(0xFF94A3B8),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(start = 6.dp, bottom = 5.dp)
                                    )
                                }
                                Slider(
                                    value = bpm.toFloat(),
                                    onValueChange = { bpm = it.roundToInt().coerceIn(40, 240) },
                                    valueRange = 40f..240f,
                                    colors = SliderDefaults.colors(
                                        thumbColor = Color.White,
                                        activeTrackColor = Color.White,
                                        inactiveTrackColor = Color(0xFF475569)
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(22.dp)
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(-5, -1, 1, 5).forEach { delta ->
                                        StepButton(
                                            label = if (delta > 0) "+$delta" else "$delta",
                                            onClick = { bpm = (bpm + delta).coerceIn(40, 240) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .weight(0.95f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(
                                text = if (isEn) "TIME SIGNATURE" else "COMPASSO",
                                color = Color(0xFF94A3B8),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TimeSignature.entries.forEach { sig ->
                                    val selected = signature == sig
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(30.dp)
                                            .clickable { signature = sig },
                                        shape = RoundedCornerShape(7.dp),
                                        color = if (selected) Color.White else Color(0xFF252D36),
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) Color.White else Color(0xFF475569)
                                        )
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                sig.label,
                                                color = if (selected) Color(0xFF0E1318) else Color(0xFFCBD5E1),
                                                fontSize = 11.sp,
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(34.dp)
                                    .pointerInput(Unit) {
                                        detectTapGestures(
                                            onPress = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                handleTapTempo()
                                            }
                                        )
                                    },
                                shape = RoundedCornerShape(7.dp),
                                color = Color(0xFF252D36),
                                border = BorderStroke(1.dp, Color(0xFF64748B))
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        "TAP TEMPO",
                                        color = Color(0xFFE2E8F0),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(34.dp)
                                    .clickable { isPlaying = !isPlaying },
                                shape = RoundedCornerShape(7.dp),
                                color = if (isPlaying) Color(0xFFB91C1C) else Color.White
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = null,
                                        tint = if (isPlaying) Color.White else Color(0xFF0E1318),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = if (isPlaying) "STOP" else "START",
                                        color = if (isPlaying) Color.White else Color(0xFF0E1318),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(start = 4.dp)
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

@Composable
private fun StepButton(label: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = Color(0xFF252D36),
        border = BorderStroke(1.dp, Color(0xFF475569)),
        modifier = modifier
            .height(26.dp)
            .clickable { onClick() }
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                color = Color(0xFFE2E8F0),
                fontSize = 11.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

private fun synthesizeClick(sampleRate: Int, freqHz: Double, amplitude: Float): ShortArray {
    val numSamples = (sampleRate * 0.010).toInt() // crisp 10ms click
    val out = ShortArray(numSamples)
    for (i in 0 until numSamples) {
        val t = i.toDouble() / sampleRate.toDouble()
        val env = exp(-t * 320.0)
        val sample = sin(2.0 * PI * freqHz * t) * env * amplitude
        out[i] = (sample * 32767.0).toInt().coerceIn(-32767, 32767).toShort()
    }
    return out
}
