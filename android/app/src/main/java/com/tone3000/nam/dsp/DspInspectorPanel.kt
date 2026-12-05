package com.tone3000.nam.dsp

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tone3000.nam.model.CompressorProfile
import com.tone3000.nam.model.DspEffectKind
import com.tone3000.nam.model.DspEffectsState
import com.tone3000.nam.model.WhammyMode
import com.tone3000.nam.ui.components.AmpKnob

@Composable
fun DspInspectorPanel(
    dspKind: DspEffectKind,
    dspEffects: DspEffectsState,
    callbacks: DspCallbacks,
    modifier: Modifier = Modifier
) {
    val spec = DspModuleRegistry.of(dspKind)
    val knobSize: Dp = 38.dp
    val effectiveAccent = spec.accent

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (dspKind == DspEffectKind.COMPRESSOR) {
            CompressorProfileStrip(
                profile = dspEffects.compressorProfile,
                accentColor = effectiveAccent,
                onSelectProfile = callbacks.onSelectCompressorProfile
            )
        }

        if (dspKind == DspEffectKind.WHAMMY) {
            WhammyModeStrip(
                selectedMode = dspEffects.whammy.mode,
                onSelectMode = callbacks.onSelectWhammyMode
            )
        }

        val columns = when (dspKind) {
            DspEffectKind.COMPRESSOR -> 6
            DspEffectKind.OCTAVER -> 5
            else -> spec.params.size.coerceIn(2, 4)
        }

        spec.params.chunked(columns).forEach { rowSpecs ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                rowSpecs.forEach { param ->
                    val currentValue = param.read(dspEffects)
                    val formatted = param.formatValue(currentValue)
                    AmpKnob(
                        label = param.label,
                        valueText = formatted,
                        value = currentValue,
                        valueRange = param.range,
                        defaultValue = param.defaultValue,
                        onValueChange = { next -> param.write(callbacks, next) },
                        knobSize = knobSize,
                        accentColor = effectiveAccent
                    )
                }
            }
        }
    }
}

@Composable
private fun WhammyModeStrip(
    selectedMode: WhammyMode,
    onSelectMode: (WhammyMode) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        WhammyMode.entries.forEach { mode ->
            val active = selectedMode == mode
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(22.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(if (active) Color.White else Color(0xFF181C23))
                    .border(
                        width = 1.dp,
                        color = if (active) Color.White else Color(0xFF232832),
                        shape = RoundedCornerShape(4.dp)
                    )
                    .clickable { onSelectMode(mode) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = mode.label,
                    color = if (active) Color(0xFF0E1318) else Color(0xFFCBD5E1),
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Suppress("UNUSED_PARAMETER")
@Composable
private fun CompressorProfileStrip(
    profile: CompressorProfile,
    accentColor: Color,
    onSelectProfile: (CompressorProfile) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CompressorProfile.entries
            .filter { it != CompressorProfile.CUSTOM }
            .forEach { item ->
                val active = profile == item
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(22.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (active) Color.White else Color(0xFF181C23))
                        .border(
                            width = 1.dp,
                            color = if (active) Color.White else Color(0xFF232832),
                            shape = RoundedCornerShape(4.dp)
                        )
                        .clickable { onSelectProfile(item) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = item.label,
                        color = if (active) Color(0xFF0E1318) else Color(0xFF9CA3AF),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

        if (profile == CompressorProfile.CUSTOM) {
            Text(
                text = "CUSTOM",
                color = Color(0xFF9CA3AF),
                fontSize = 8.5.sp,
                fontFamily = FontFamily.Monospace,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    }
}
