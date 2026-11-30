package com.tone3000.nam.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.tone3000.nam.data.NamGrouping
import com.tone3000.nam.model.MAX_CHAIN_SLOTS
import com.tone3000.nam.model.NamAssetItem
import com.tone3000.nam.ui.theme.LocalCordexPalette

@Composable
fun VariantPickerDialog(
    title: String,
    variants: List<NamAssetItem>,
    selectedFilePath: String? = null,
    onToggleFavorite: (String) -> Unit,
    onSelectVariant: ((NamAssetItem) -> Unit)? = null,
    onAssignToSlot: ((NamAssetItem, Int) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val cordex = LocalCordexPalette.current
    var query by remember { mutableStateOf("") }
    var onlyFavorites by remember { mutableStateOf(false) }
    var activeTag by remember { mutableStateOf<String?>(null) }

    val tags = remember(variants) { NamGrouping.extractFilterTags(variants, maxTags = 8) }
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

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 620.dp),
            shape = RoundedCornerShape(14.dp),
            color = cordex.cardBg,
            border = BorderStroke(1.5.dp, cordex.cardBorder)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            color = cordex.textPrimary,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${filtered.size} de ${variants.size} capturas • $favCount ★",
                            color = cordex.textSecondary,
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Fechar",
                            tint = cordex.textSecondary
                        )
                    }
                }

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = cordex.textSecondary) },
                    placeholder = { Text("Filtrar por ganho, canal, mic...", fontSize = 12.sp, color = cordex.textSecondary) },
                    colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = cordex.selectedBg,
                        unfocusedContainerColor = cordex.cardBg,
                        focusedBorderColor = cordex.accent,
                        unfocusedBorderColor = cordex.cardBorder,
                        focusedTextColor = cordex.textPrimary,
                        unfocusedTextColor = cordex.textPrimary,
                        cursorColor = cordex.accent
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                // Chips: Favoritas + auto-extracted tags
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item {
                        FilterChipPill(
                            label = "★ Favoritas ($favCount)",
                            selected = onlyFavorites,
                            accent = Color(0xFFFFB300),
                            onClick = { onlyFavorites = !onlyFavorites }
                        )
                    }
                    items(tags) { tag ->
                        FilterChipPill(
                            label = tag,
                            selected = activeTag == tag,
                            accent = cordex.accent,
                            onClick = { activeTag = if (activeTag == tag) null else tag }
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(bottom = 4.dp)
                ) {
                    items(filtered, key = { it.id }) { item ->
                        val isCurrent = selectedFilePath != null && item.filePath == selectedFilePath
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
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
                            color = if (isCurrent) cordex.selectedBg else cordex.cardBg,
                            border = BorderStroke(
                                if (isCurrent) 1.5.dp else 1.dp,
                                if (isCurrent) cordex.accent else cordex.cardBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = { onToggleFavorite(item.id) },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(
                                        imageVector = if (item.isFavorite) Icons.Default.Star else Icons.Default.StarBorder,
                                        contentDescription = "Favoritar",
                                        tint = if (item.isFavorite) Color(0xFFFFB300) else cordex.textSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(4.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.variantLabel,
                                        color = if (isCurrent) cordex.accent else cordex.textPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${item.architecture} • ${item.modelWeightBadge}",
                                        color = cordex.textSecondary,
                                        fontSize = 10.sp,
                                        fontFamily = FontFamily.Monospace,
                                        style = TextStyle(fontFeatureSettings = "tnum")
                                    )
                                }
                                if (onAssignToSlot != null) {
                                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                            for (slotIdx in 0..3) {
                                                Surface(
                                                    shape = RoundedCornerShape(5.dp),
                                                    color = cordex.selectedBg,
                                                    border = BorderStroke(1.dp, cordex.cardBorder),
                                                    modifier = Modifier.clickable {
                                                        onAssignToSlot(item, slotIdx)
                                                        onDismiss()
                                                    }
                                                ) {
                                                    Text(
                                                        text = "#${slotIdx + 1}",
                                                        color = cordex.textPrimary,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 3.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                            for (slotIdx in 4..7) {
                                                Surface(
                                                    shape = RoundedCornerShape(5.dp),
                                                    color = cordex.selectedBg,
                                                    border = BorderStroke(1.dp, cordex.cardBorder),
                                                    modifier = Modifier.clickable {
                                                        onAssignToSlot(item, slotIdx)
                                                        onDismiss()
                                                    }
                                                ) {
                                                    Text(
                                                        text = "#${slotIdx + 1}",
                                                        color = cordex.textPrimary,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 3.dp)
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

                Spacer(modifier = Modifier.height(2.dp))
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
        shape = RoundedCornerShape(8.dp),
        color = if (selected) accent.copy(alpha = 0.20f) else cordex.cardBg,
        border = BorderStroke(1.dp, if (selected) accent else cordex.cardBorder),
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            color = if (selected) accent else cordex.textSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
        )
    }
}
