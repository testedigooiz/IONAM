package com.tone3000.nam.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.tone3000.nam.data.NamGrouping
import com.tone3000.nam.model.NamAssetItem
import com.tone3000.nam.ui.screens.cenas.drawHardwareSurfaceStripes
import com.tone3000.nam.ui.screens.cenas.resolveAssetHardwareColors
import com.tone3000.nam.ui.theme.LocalCordexPalette

private const val VARIANT_PAGE_SIZE = 9 // 3 cols x 3 rows

@Composable
fun VariantPickerDialog(
    title: String,
    variants: List<NamAssetItem>,
    selectedFilePath: String? = null,
    slotCount: Int = 0,
    onToggleFavorite: (String) -> Unit,
    onSelectVariant: ((NamAssetItem) -> Unit)? = null,
    onAssignToSlot: ((NamAssetItem, Int) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val cordex = LocalCordexPalette.current
    var query by remember { mutableStateOf("") }
    var onlyFavorites by remember { mutableStateOf(false) }
    var activeTag by remember { mutableStateOf<String?>(null) }
    var page by remember { mutableIntStateOf(0) }

    val tags = remember(variants) { NamGrouping.extractFilterTags(variants, maxTags = 5) }
    val favCount = remember(variants) { variants.count { it.isFavorite } }

    val filtered = remember(variants, query, onlyFavorites, activeTag) {
        val q = query.trim()
        variants.filter { item ->
            val matchFav = !onlyFavorites || item.isFavorite
            val matchTag = activeTag == null ||
                item.variantLabel.contains(activeTag!!, ignoreCase = true) ||
                item.name.contains(activeTag!!, ignoreCase = true)
            val matchQuery = q.isBlank() ||
                item.variantLabel.contains(q, ignoreCase = true) ||
                item.name.contains(q, ignoreCase = true)
            matchFav && matchTag && matchQuery
        }
    }

    val totalPages = ((filtered.size + VARIANT_PAGE_SIZE - 1) / VARIANT_PAGE_SIZE).coerceAtLeast(1)
    val safePage = page.coerceIn(0, totalPages - 1)
    val pageItems = filtered.drop(safePage * VARIANT_PAGE_SIZE).take(VARIANT_PAGE_SIZE)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(0.92f),
            shape = RoundedCornerShape(12.dp),
            color = cordex.cardBg,
            border = BorderStroke(1.5.dp, cordex.cardBorder)
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(modifier = Modifier.weight(0.38f)) {
                        Text(
                            text = title,
                            color = cordex.textPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${filtered.size} de ${variants.size} capturas • $favCount ★",
                            color = cordex.textSecondary,
                            fontSize = 9.5.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }

                    OutlinedTextField(
                        value = query,
                        onValueChange = {
                            query = it
                            page = 0
                        },
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = cordex.textSecondary, modifier = Modifier.size(14.dp)) },
                        placeholder = { Text("Filtrar variação...", fontSize = 10.sp, color = cordex.textSecondary) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = cordex.selectedBg,
                            unfocusedContainerColor = cordex.cardBg,
                            focusedBorderColor = cordex.accent,
                            unfocusedBorderColor = cordex.cardBorder,
                            focusedTextColor = cordex.textPrimary,
                            unfocusedTextColor = cordex.textPrimary,
                            cursorColor = cordex.accent
                        ),
                        modifier = Modifier
                            .weight(0.55f)
                            .height(42.dp)
                    )

                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Fechar",
                            tint = cordex.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                // Single non-scrolling Row of tags
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    FilterChipPill(
                        label = "★ ($favCount)",
                        selected = onlyFavorites,
                        accent = Color(0xFFFFB300),
                        onClick = {
                            onlyFavorites = !onlyFavorites
                            page = 0
                        }
                    )
                    tags.forEach { tag ->
                        FilterChipPill(
                            label = tag,
                            selected = activeTag == tag,
                            accent = cordex.accent,
                            onClick = {
                                activeTag = if (activeTag == tag) null else tag
                                page = 0
                            }
                        )
                    }
                }

                // Fixed 3x3 Variant Matrix (zero LazyColumn / zero vertical scroll)
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    pageItems.chunked(3).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rowItems.forEach { item ->
                                val isCurrent = selectedFilePath != null && item.filePath == selectedFilePath
                                val hw = resolveAssetHardwareColors(item)
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .then(
                                            if (onSelectVariant != null) {
                                                Modifier.clickable {
                                                    onSelectVariant(item)
                                                    onDismiss()
                                                }
                                            } else {
                                                Modifier
                                            }
                                        ),
                                    shape = RoundedCornerShape(8.dp),
                                    color = hw.faceplate,
                                    border = BorderStroke(
                                        if (isCurrent) 2.dp else 1.5.dp,
                                        if (isCurrent) Color.White else hw.accentBorder
                                    )
                                ) {
                                    Column {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .drawBehind { drawHardwareSurfaceStripes(hw.gearType) }
                                                .padding(horizontal = 8.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = item.variantLabel,
                                                color = hw.ink,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(4.dp),
                                                color = Color(0xFF0B0E14),
                                                border = BorderStroke(
                                                    1.dp,
                                                    if (item.isFavorite) Color(0xFFFFB300) else Color(0xFF2B3544)
                                                ),
                                                modifier = Modifier.size(22.dp)
                                            ) {
                                                IconButton(
                                                    onClick = { onToggleFavorite(item.id) },
                                                    modifier = Modifier.size(22.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = if (item.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                                                        contentDescription = "Favoritar",
                                                        tint = if (item.isFavorite) Color(0xFFFFB300) else Color(0xFFCBD5E1),
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(Color(0xFF0B0E14))
                                                .padding(horizontal = 7.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = item.modelWeightBadge,
                                                color = Color(0xFFCBD5E1),
                                                fontSize = 8.5.sp,
                                                fontFamily = FontFamily.Monospace,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1
                                            )
                                            if (onAssignToSlot != null) {
                                                val quickSlots = ((0 until slotCount.coerceAtMost(2)).toList() + slotCount).distinct()
                                                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                                    quickSlots.forEach { slotIdx ->
                                                        val isNew = slotIdx == slotCount
                                                        Surface(
                                                            shape = RoundedCornerShape(4.dp),
                                                            color = if (isNew) hw.accentBorder else Color(0xFF181E27),
                                                            border = BorderStroke(
                                                                1.dp,
                                                                if (isNew) hw.accentBorder else Color(0xFF2C3545)
                                                            ),
                                                            modifier = Modifier.clickable {
                                                                onAssignToSlot(item, slotIdx)
                                                                onDismiss()
                                                            }
                                                        ) {
                                                            Text(
                                                                text = if (isNew) "+#${slotIdx + 1}" else "#${slotIdx + 1}",
                                                                color = if (isNew) Color(0xFF0B0D10) else Color.White,
                                                                fontSize = 8.5.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            repeat(3 - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                // Paginação condicional APENAS quando filtered.size > 9
                if (filtered.size > VARIANT_PAGE_SIZE) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = cordex.chassisBg,
                            border = BorderStroke(1.dp, cordex.cardBorder),
                            modifier = Modifier.clickable(enabled = safePage > 0) {
                                page = (safePage - 1).coerceAtLeast(0)
                            }
                        ) {
                            Text(
                                text = "◀",
                                color = if (safePage > 0) cordex.textPrimary else Color(0xFF475569),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = "PÁGINA ${safePage + 1} / $totalPages",
                            color = cordex.textSecondary,
                            fontSize = 9.5.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = cordex.chassisBg,
                            border = BorderStroke(1.dp, cordex.cardBorder),
                            modifier = Modifier.clickable(enabled = safePage < totalPages - 1) {
                                page = (safePage + 1).coerceAtMost(totalPages - 1)
                            }
                        ) {
                            Text(
                                text = "▶",
                                color = if (safePage < totalPages - 1) cordex.textPrimary else Color(0xFF475569),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterChipPill(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    val cordex = LocalCordexPalette.current
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = if (selected) accent else cordex.chassisBg,
        border = BorderStroke(1.dp, if (selected) accent else cordex.cardBorder),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            color = if (selected) Color(0xFF0E1318) else cordex.textSecondary,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
        )
    }
}
