package com.tone3000.nam.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.tone3000.nam.feature.AppFeature
import com.tone3000.nam.feature.FeatureGateEvaluator
import com.tone3000.nam.feature.FeatureStage
import com.tone3000.nam.model.AppChannelMode
import com.tone3000.nam.ui.theme.LocalCordexPalette

private const val BETA_FEATURES_PER_PAGE = 4

@Composable
fun BetaLabDialog(
    channelMode: AppChannelMode,
    hasBetaPass: Boolean,
    isDebugBuild: Boolean,
    isEn: Boolean,
    onSetChannelMode: (AppChannelMode) -> Unit,
    onSetDebugBetaPass: (Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val cordex = LocalCordexPalette.current
    val visibleFeatures = FeatureGateEvaluator.visibleFeatures(channelMode, isDebugBuild)
    var page by remember { mutableIntStateOf(0) }

    val totalPages = ((visibleFeatures.size + BETA_FEATURES_PER_PAGE - 1) / BETA_FEATURES_PER_PAGE).coerceAtLeast(1)
    val safePage = page.coerceIn(0, totalPages - 1)
    val pageFeatures = visibleFeatures.drop(safePage * BETA_FEATURES_PER_PAGE).take(BETA_FEATURES_PER_PAGE)

    AlertDialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier.fillMaxWidth(0.86f),
        containerColor = cordex.cardBg,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isEn) "DEVELOPMENT CHANNEL • BETA LAB" else "CANAL DE VERSÃO • BETA LAB",
                    color = cordex.textPrimary,
                    fontSize = 11.5.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            if (channelMode == AppChannelMode.BETA_LAB) Color(0xFF451A03) else Color(0xFF064E3B)
                        )
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = channelMode.label,
                        color = if (channelMode == AppChannelMode.BETA_LAB) Color(0xFFFBBF24) else Color(0xFF34D399),
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // Top Row: Channel Switcher + Beta Pass Card side-by-side
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        AppChannelMode.entries.forEach { mode ->
                            val selected = channelMode == mode
                            val accent = if (mode == AppChannelMode.BETA_LAB) Color(0xFF38BDF8) else Color(0xFF94A3B8)
                            val selectedFill = if (mode == AppChannelMode.BETA_LAB) Color(0xFF0369A1) else Color(0xFF283242)
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (selected) selectedFill else cordex.chassisBg,
                                border = BorderStroke(1.2.dp, if (selected) accent else cordex.cardBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { onSetChannelMode(mode) }
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalArrangement = Arrangement.spacedBy(1.dp)
                                ) {
                                    Text(
                                        text = mode.label,
                                        color = if (selected) Color.White else cordex.textPrimary,
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = when (mode) {
                                            AppChannelMode.RELEASE -> if (isEn) "Validated" else "Buildado"
                                            AppChannelMode.BETA_LAB -> if (isEn) "In dev" else "Em dev"
                                        },
                                        color = cordex.textSecondary,
                                        fontSize = 8.5.sp,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = cordex.chassisBg,
                        border = BorderStroke(1.dp, if (hasBetaPass) Color(0xFFF59E0B) else cordex.cardBorder),
                        modifier = Modifier.weight(1.1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                                Text(
                                    text = if (hasBetaPass) "BETA PASS • ON" else "BETA PASS",
                                    color = if (hasBetaPass) Color(0xFFFBBF24) else cordex.textPrimary,
                                    fontSize = 9.5.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (isEn) "Free when in RELEASE" else "Grátis ao chegar na RELEASE",
                                    color = cordex.textSecondary,
                                    fontSize = 8.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (isDebugBuild) {
                                Switch(
                                    checked = hasBetaPass,
                                    onCheckedChange = onSetDebugBetaPass
                                )
                            } else {
                                Text(
                                    text = if (hasBetaPass) "UNLOCKED" else "PASS",
                                    color = if (hasBetaPass) Color(0xFF34D399) else cordex.textSecondary,
                                    fontSize = 8.5.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                // Fixed 2x2 Feature Grid (zero LazyColumn)
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    pageFeatures.chunked(2).forEach { rowFeatures ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rowFeatures.forEach { feature: AppFeature ->
                                val unlocked = FeatureGateEvaluator.isUnlocked(
                                    feature = feature,
                                    channelMode = channelMode,
                                    hasBetaPass = hasBetaPass,
                                    isDebugBuild = isDebugBuild
                                )
                                val stageBadge = when (feature.stage) {
                                    FeatureStage.STABLE -> "STABLE"
                                    FeatureStage.BETA -> if (feature.monetizedInBeta) "BETA•PASS" else "BETA"
                                    FeatureStage.INTERNAL_DEV -> "DEV"
                                }
                                val stageColor = when (feature.stage) {
                                    FeatureStage.STABLE -> Color(0xFF10B981)
                                    FeatureStage.BETA -> Color(0xFFF59E0B)
                                    FeatureStage.INTERNAL_DEV -> Color(0xFF38BDF8)
                                }

                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = cordex.chassisBg,
                                    border = BorderStroke(1.dp, cordex.cardBorder),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                                            ) {
                                                Text(
                                                    text = stageBadge,
                                                    color = stageColor,
                                                    fontSize = 8.sp,
                                                    fontFamily = FontFamily.Monospace,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = if (isEn) feature.titleEn else feature.titlePt,
                                                    color = cordex.textPrimary,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Text(
                                                text = if (isEn) feature.descriptionEn else feature.descriptionPt,
                                                color = cordex.textSecondary,
                                                fontSize = 8.5.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Text(
                                            text = if (unlocked) "ON" else "LOCK",
                                            color = if (unlocked) Color(0xFF22FF9E) else Color(0xFFF59E0B),
                                            fontSize = 8.5.sp,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            if (rowFeatures.size < 2) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                if (visibleFeatures.size > BETA_FEATURES_PER_PAGE) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "◀ ANTERIOR",
                            color = if (safePage > 0) cordex.textPrimary else Color(0xFF475569),
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.clickable(enabled = safePage > 0) {
                                page = (safePage - 1).coerceAtLeast(0)
                            }
                        )
                        Text(
                            text = "${safePage + 1} / $totalPages",
                            color = cordex.textSecondary,
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace
                        )
                        Text(
                            text = "PRÓXIMA ▶",
                            color = if (safePage < totalPages - 1) cordex.textPrimary else Color(0xFF475569),
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.clickable(enabled = safePage < totalPages - 1) {
                                page = (safePage + 1).coerceAtMost(totalPages - 1)
                            }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = if (isEn) "CLOSE" else "FECHAR",
                    color = cordex.accent,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    )
}
