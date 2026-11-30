package com.tone3000.nam.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tone3000.nam.model.RigUiState
import com.tone3000.nam.ui.components.AmpKnob
import com.tone3000.nam.ui.theme.LocalCordexPalette

@Composable
fun LiveScreen(
    uiState: RigUiState,
    onSwitchSubScene: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val cordex = LocalCordexPalette.current
    val currentSub = uiState.activeScene.activeSubScene.ifBlank { "A" }

    // Estado do Backing Track Player
    var isPlaying by remember { mutableStateOf(false) }
    var trackName by remember { mutableStateOf("Nenhuma faixa carregada") }
    var trackProgress by remember { mutableFloatStateOf(0.35f) }
    var trackLoop by remember { mutableStateOf(true) }
    var appVolumeDb by remember { mutableFloatStateOf(0.0f) }
    var trackVolumeDb by remember { mutableFloatStateOf(-3.0f) }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        uri?.let {
            val fileName = it.lastPathSegment?.substringAfterLast('/') ?: "backing_track.mp3"
            trackName = fileName
            isPlaying = true
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(cordex.chassisBg)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // ============================================================================
        // 1. HEADER DO MODO LIVE / PERFORMANCE
        // ============================================================================
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(cordex.cardBg)
                .border(1.dp, cordex.cardBorder, RoundedCornerShape(8.dp))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF8B5CF6)) // Roxo Oficial CORDEX
                )
                Text(
                    text = "LIVE PERFORMANCE",
                    color = cordex.textPrimary,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = "CENA: ${uiState.activeScene.name}",
                color = Color(0xFF8B5CF6),
                fontSize = 12.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // ============================================================================
        // 2. TRI-SWITCH DE PERFORMANCE (INTRO / BASE-MIX / SOLO)
        // ============================================================================
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val subConfigs = listOf(
                Triple("A", "INTRO", Color(0xFF10B981)),   // Verde Limpo / Intro
                Triple("B", "BASE / MIX", Color(0xFF3B82F6)), // Azul Ritmo / Base
                Triple("C", "SOLO", Color(0xFFEF4444))     // Vermelho Solo / Lead
            )

            subConfigs.forEach { (subId, roleLabel, themeColor) ->
                val isSelected = currentSub == subId
                val animatedBorder by animateColorAsState(if (isSelected) themeColor else cordex.cardBorder)
                val animatedBg by animateColorAsState(
                    if (isSelected) themeColor.copy(alpha = 0.22f) else cordex.cardBg
                )

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = animatedBg,
                    border = androidx.compose.foundation.BorderStroke(if (isSelected) 2.dp else 1.dp, animatedBorder),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable { onSwitchSubScene(subId) }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(8.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Badge da SubCena
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "[$subId]",
                                color = if (isSelected) themeColor else cordex.textSecondary,
                                fontSize = 11.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            )
                            if (isSelected) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(themeColor)
                                )
                            }
                        }

                        // Nome do papel de palco (INTRO / BASE / SOLO)
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = roleLabel,
                                color = if (isSelected) Color.White else cordex.textPrimary,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                fontFamily = FontFamily.Monospace,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (isSelected) "● ATIVO" else "STANDBY",
                                color = if (isSelected) themeColor else cordex.textSecondary.copy(alpha = 0.5f),
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        // Rodapé decorativo
                        Text(
                            text = when (subId) {
                                "A" -> "Clean / Dedilhado"
                                "B" -> "Ritmo / Crunch"
                                else -> "Lead / Boost +3dB"
                            },
                            color = cordex.textSecondary,
                            fontSize = 9.sp,
                            fontFamily = FontFamily.Monospace,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // ============================================================================
        // 3. BACKING TRACK PLAYER (WAV / MP3) + MIXER
        // ============================================================================
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(cordex.cardBg)
                .border(1.dp, cordex.cardBorder, RoundedCornerShape(8.dp))
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Linha de Transporte
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    IconButton(
                        onClick = { isPlaying = !isPlaying },
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(if (isPlaying) Color(0xFF10B981) else cordex.chassisBg)
                            .border(1.dp, cordex.cardBorder, CircleShape)
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = "Play/Pause",
                            tint = if (isPlaying) Color.White else cordex.textPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(
                        onClick = { isPlaying = false; trackProgress = 0f },
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(cordex.chassisBg)
                            .border(1.dp, cordex.cardBorder, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Stop,
                            contentDescription = "Stop",
                            tint = cordex.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    IconButton(
                        onClick = { trackLoop = !trackLoop },
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(if (trackLoop) Color(0xFF8B5CF6).copy(alpha = 0.25f) else cordex.chassisBg)
                            .border(1.dp, if (trackLoop) Color(0xFF8B5CF6) else cordex.cardBorder, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Repeat,
                            contentDescription = "Loop",
                            tint = if (trackLoop) Color(0xFF8B5CF6) else cordex.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // Botão Carregar Faixa
                OutlinedButton(
                    onClick = { filePicker.launch(arrayOf("audio/*")) },
                    shape = RoundedCornerShape(6.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.MusicNote,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Carregar Áudio",
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }

            // Barra de Progresso e Título da Faixa
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = trackName,
                        color = cordex.textPrimary,
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = if (isPlaying) "01:24 / 03:45" else "--:-- / --:--",
                        color = cordex.textSecondary,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace
                    )
                }
                LinearProgressIndicator(
                    progress = { trackProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = Color(0xFF8B5CF6),
                    trackColor = cordex.chassisBg
                )
            }

            // ========================================================================
            // 4. MIXER DUPLO: GUITARRA (CORDEX) vs BACKING TRACK
            // ========================================================================
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AmpKnob(
                    label = "GUITARRA",
                    valueText = String.format("%+.1f dB", appVolumeDb),
                    value = appVolumeDb,
                    valueRange = -24.0f..12.0f,
                    onValueChange = { appVolumeDb = it },
                    knobSize = 36.dp,
                    accentColor = Color(0xFF10B981)
                )

                AmpKnob(
                    label = "TRACK",
                    valueText = String.format("%+.1f dB", trackVolumeDb),
                    value = trackVolumeDb,
                    valueRange = -36.0f..12.0f,
                    onValueChange = { trackVolumeDb = it },
                    knobSize = 36.dp,
                    accentColor = Color(0xFF8B5CF6)
                )
            }
        }
    }
}
