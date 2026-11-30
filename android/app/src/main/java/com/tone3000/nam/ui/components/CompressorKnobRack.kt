package com.tone3000.nam.ui.components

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tone3000.nam.model.CompressorParams
import com.tone3000.nam.model.CompressorProfile
import com.tone3000.nam.ui.theme.LightMaterials
import com.tone3000.nam.ui.theme.skeuoSwitch
import java.util.Locale

// Light-mode-only content for the inspector. The dark branch never composes this.
// No sliders here: every parameter uses the same AmpKnob as PRE/BASS/MID/TREB/MSTR.
private data class CompKnobSpec(
    val label: String,
    val value: Float,
    val range: ClosedFloatingPointRange<Float>,
    val valueText: String,
    val apply: (CompressorParams, Float) -> CompressorParams
)

@Composable
fun CompressorKnobRack(
    params: CompressorParams,
    profile: CompressorProfile,
    accentColor: Color,
    knobSize: Dp,
    columns: Int,
    gateOn: Boolean,
    onToggleGate: () -> Unit,
    onProfileSelected: (CompressorProfile) -> Unit,
    onParamChange: ((CompressorParams) -> CompressorParams) -> Unit,
    modifier: Modifier = Modifier
) {
    val specs = listOf(
        CompKnobSpec(
            "THR", params.thresholdDb, -40.0f..0.0f,
            String.format(Locale.US, "%.0f dB", params.thresholdDb)
        ) { p, v -> p.copy(thresholdDb = v) },
        CompKnobSpec(
            "RATIO", params.ratio, 1.0f..12.0f,
            String.format(Locale.US, "%.1f:1", params.ratio)
        ) { p, v -> p.copy(ratio = v) },
        CompKnobSpec(
            "ATK", params.attackMs, 0.5f..30.0f,
            String.format(Locale.US, "%.1f ms", params.attackMs)
        ) { p, v -> p.copy(attackMs = v) },
        CompKnobSpec(
            "REL", params.releaseMs, 40.0f..300.0f,
            String.format(Locale.US, "%.0f ms", params.releaseMs)
        ) { p, v -> p.copy(releaseMs = v) },
        CompKnobSpec(
            "MAKE", params.makeupDb, 0.0f..18.0f,
            String.format(Locale.US, "+%.1f dB", params.makeupDb)
        ) { p, v -> p.copy(makeupDb = v) },
        CompKnobSpec(
            "MIX", params.mix, 0.0f..1.0f,
            String.format(Locale.US, "%.0f%%", params.mix * 100f)
        ) { p, v -> p.copy(mix = v) }
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CompressorProfile.entries
                .filter { it != CompressorProfile.CUSTOM }
                .forEach { item ->
                    val active = profile == item
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(24.dp)
                            .skeuoSwitch(active, RoundedCornerShape(4.dp))
                            .clickable { onProfileSelected(item) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = item.label,
                            color = if (active) LightMaterials.Ivory else LightMaterials.Graphite,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            Box(
                modifier = Modifier
                    .width(42.dp)
                    .height(24.dp)
                    .skeuoSwitch(gateOn, RoundedCornerShape(4.dp))
                    .clickable { onToggleGate() },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "GATE",
                    color = if (gateOn) LightMaterials.Ivory else LightMaterials.Graphite,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        specs.chunked(columns).forEach { rowSpecs ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                rowSpecs.forEach { spec ->
                    AmpKnobLight(
                        label = spec.label,
                        valueText = spec.valueText,
                        value = spec.value,
                        valueRange = spec.range,
                        onValueChange = { v -> onParamChange { p -> spec.apply(p, v) } },
                        knobSize = knobSize,
                        accentColor = accentColor
                    )
                }
            }
        }

        if (profile == CompressorProfile.CUSTOM) {
            Text(
                text = "CUSTOM",
                color = LightMaterials.Graphite,
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(start = 2.dp)
            )
        }
    }
}
