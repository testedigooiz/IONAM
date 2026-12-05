package com.tone3000.nam.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import com.tone3000.nam.data.NamGrouping
import com.tone3000.nam.model.AppLanguage
import com.tone3000.nam.model.GearType
import com.tone3000.nam.model.NamAssetGroup
import com.tone3000.nam.model.NamAssetItem
import com.tone3000.nam.model.NamCategory
import com.tone3000.nam.model.RigUiState
import com.tone3000.nam.ui.components.RackFaceplateContainer
import com.tone3000.nam.ui.components.VariantPickerDialog
import com.tone3000.nam.ui.components.tactileMechanicalPress
import com.tone3000.nam.ui.i18n.resolveCordexStrings
import com.tone3000.nam.ui.screens.cenas.CenasCategory
import com.tone3000.nam.ui.screens.cenas.CategoryVectorIcon
import com.tone3000.nam.ui.screens.cenas.drawHardwareSurfaceStripes
import com.tone3000.nam.ui.screens.cenas.resolveAssetHardwareColors
import com.tone3000.nam.ui.theme.LocalCordexPalette
import java.util.Locale

private enum class PendingImportKind { DOCUMENT, FOLDER }

@Composable
fun AcervoScreen(
    uiState: RigUiState,
    onSelectCategory: (NamCategory) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onImportNamUri: (Uri, NamCategory, GearType) -> Unit,
    onImportFolderUri: (Uri, NamCategory, GearType) -> Unit,
    onDeleteAcervoGroup: (List<NamAssetItem>) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onAssignNamToSlot: (NamAssetItem, Int) -> Unit
) {
    val cordex = LocalCordexPalette.current
    val strings = resolveCordexStrings(uiState.language)
    val isEn = uiState.language == AppLanguage.EN_US ||
        (uiState.language == AppLanguage.SYSTEM && !Locale.getDefault().language.equals("pt", ignoreCase = true))

    var pendingImportUri by remember { mutableStateOf<Uri?>(null) }
    var pendingImportKind by remember { mutableStateOf(PendingImportKind.DOCUMENT) }
    var chosenImportCategory by remember { mutableStateOf(NamCategory.CABECOTES) }
    var chosenGearType by remember { mutableStateOf(GearType.UNKNOWN) }
    var exploringGroupId by remember { mutableStateOf<String?>(null) }
    var isThreeColumn by remember { mutableStateOf(false) }

    val openDocLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            chosenImportCategory = if (uiState.selectedCategory.isAssignable) {
                uiState.selectedCategory
            } else {
                NamCategory.CABECOTES
            }
            pendingImportKind = PendingImportKind.DOCUMENT
            pendingImportUri = uri
        }
    }

    val openTreeLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            chosenImportCategory = if (uiState.selectedCategory.isAssignable) {
                uiState.selectedCategory
            } else {
                NamCategory.CABECOTES
            }
            pendingImportKind = PendingImportKind.FOLDER
            pendingImportUri = uri
        }
    }

    val allGroups = remember(uiState.acervoItems) {
        NamGrouping.buildGroups(uiState.acervoItems)
    }

    val filteredGroups = remember(allGroups, uiState.selectedCategory, uiState.searchQuery) {
        allGroups.filter { group ->
            val matchesCat = uiState.selectedCategory == NamCategory.TODOS ||
                group.category == uiState.selectedCategory
            val q = uiState.searchQuery.trim()
            val matchesQuery = q.isBlank() ||
                group.title.contains(q, ignoreCase = true) ||
                group.category.label.contains(q, ignoreCase = true) ||
                group.variants.any {
                    it.name.contains(q, ignoreCase = true) ||
                        it.variantLabel.contains(q, ignoreCase = true) ||
                        it.architecture.contains(q, ignoreCase = true) ||
                        it.modelWeightBadge.contains(q, ignoreCase = true)
                }
            matchesCat && matchesQuery
        }
    }

    val categoryGroupCounts = remember(allGroups) {
        val counts = mutableMapOf<NamCategory, Int>()
        counts[NamCategory.TODOS] = allGroups.size
        allGroups.forEach { g ->
            counts[g.category] = (counts[g.category] ?: 0) + 1
        }
        counts
    }

    // Zero-scroll landscape dashboard: compact filter header + 3x2 gallery matrix
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(cordex.chassisBg)
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        RackFaceplateContainer(useOliveOrAmpPlate = false) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = strings.neuralLibrary.uppercase(),
                        color = cordex.textPrimary,
                        fontSize = 11.5.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                    Text(
                        text = "${allGroups.size} packs • ${uiState.acervoItems.size} .nam",
                        color = cordex.textSecondary,
                        fontSize = 9.sp,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1
                    )
                }

                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = cordex.textPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    leadingIcon = {
                        Icon(
                            Icons.Default.Search,
                            contentDescription = null,
                            tint = cordex.textSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                    },
                    placeholder = {
                        Text(
                            if (isEn) "Search pack or variant..." else "Buscar pack, modelo...",
                            color = cordex.textSecondary,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = cordex.selectedBg,
                        unfocusedContainerColor = cordex.cardBg,
                        focusedBorderColor = cordex.accent,
                        unfocusedBorderColor = cordex.cardBorder,
                        focusedTextColor = cordex.textPrimary,
                        unfocusedTextColor = cordex.textPrimary,
                        cursorColor = cordex.accent
                    ),
                    shape = RoundedCornerShape(7.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                )

                // Lista / 3 Col toggle
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (!isThreeColumn) Color.White else cordex.cardBg,
                        border = BorderStroke(1.dp, if (!isThreeColumn) Color.White else cordex.cardBorder),
                        modifier = Modifier.tactileMechanicalPress { isThreeColumn = false }
                    ) {
                        Text(
                            text = if (isEn) "List" else "Lista",
                            color = if (!isThreeColumn) Color(0xFF0B0E14) else cordex.textPrimary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (isThreeColumn) Color.White else cordex.cardBg,
                        border = BorderStroke(1.dp, if (isThreeColumn) Color.White else cordex.cardBorder),
                        modifier = Modifier.tactileMechanicalPress { isThreeColumn = true }
                    ) {
                        Text(
                            text = "3 Col",
                            color = if (isThreeColumn) Color(0xFF0B0E14) else cordex.textPrimary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = cordex.cardBg,
                    border = BorderStroke(1.dp, cordex.cardBorder),
                    modifier = Modifier.tactileMechanicalPress { openTreeLauncher.launch(null) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.FolderOpen,
                            contentDescription = null,
                            tint = cordex.accent,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = strings.folderLabel,
                            color = cordex.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 10.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = cordex.cardBg,
                    border = BorderStroke(1.dp, cordex.cardBorder),
                    modifier = Modifier.tactileMechanicalPress { openDocLauncher.launch(arrayOf("*/*")) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.FileOpen,
                            contentDescription = null,
                            tint = cordex.textPrimary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = strings.importLabel,
                            color = cordex.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 10.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            // All 6 filters in 1 visible line with item counts
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                NamCategory.acervoVisibleEntries.forEach { category ->
                    val selected = category == uiState.selectedCategory
                    val badgeColor = categoryAccentColor(category)
                    val count = categoryGroupCounts[category] ?: 0
                    Surface(
                        shape = RoundedCornerShape(5.dp),
                        color = if (selected) badgeColor else cordex.cardBg,
                        border = BorderStroke(1.dp, if (selected) badgeColor else cordex.cardBorder),
                        modifier = Modifier
                            .weight(1f)
                            .tactileMechanicalPress { onSelectCategory(category) }
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(vertical = 5.dp, horizontal = 4.dp)
                        ) {
                            Text(
                                text = "${category.displayLabel(isEn)} ($count)",
                                color = if (selected) Color(0xFF141A22) else cordex.textPrimary,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Scrollable Directory: 1-column List or compact 3-column strips (all items in tab visible)
        if (filteredGroups.isEmpty()) {
            RackFaceplateContainer(
                useOliveOrAmpPlate = false,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = if (isEn) {
                            "No equipment in '${uiState.selectedCategory.displayLabel(isEn)}'. Import .nam or .zip packs via SAF."
                        } else {
                            "Nenhum equipamento em '${uiState.selectedCategory.displayLabel(isEn)}'. Importe arquivos .nam ou packs .zip via SAF."
                        },
                        color = cordex.textSecondary,
                        fontSize = 11.sp
                    )
                }
            }
        } else if (!isThreeColumn) {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                items(filteredGroups, key = { it.groupId }) { group ->
                    val preferred = group.variants.firstOrNull { it.isFavorite } ?: group.variants.first()
                    TypologyListRow(
                        group = group,
                        slotCount = uiState.activeScene.slots.size,
                        isEn = isEn,
                        onExploreVariants = { exploringGroupId = group.groupId },
                        onAssignToSlot = { slotIdx -> onAssignNamToSlot(preferred, slotIdx) },
                        onDeleteGroup = { onDeleteAcervoGroup(group.variants) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                gridItems(filteredGroups, key = { it.groupId }) { group ->
                    val preferred = group.variants.firstOrNull { it.isFavorite } ?: group.variants.first()
                    TypologyGroupCard(
                        group = group,
                        slotCount = uiState.activeScene.slots.size,
                        isEn = isEn,
                        onExploreVariants = { exploringGroupId = group.groupId },
                        onAssignToSlot = { slotIdx -> onAssignNamToSlot(preferred, slotIdx) },
                        onDeleteGroup = { onDeleteAcervoGroup(group.variants) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(88.dp)
                    )
                }
            }
        }
    }

    exploringGroupId?.let { gid ->
        val activeGroup = allGroups.firstOrNull { it.groupId == gid }
        if (activeGroup != null) {
            VariantPickerDialog(
                title = activeGroup.title,
                variants = activeGroup.variants,
                slotCount = uiState.activeScene.slots.size,
                onToggleFavorite = onToggleFavorite,
                onAssignToSlot = onAssignNamToSlot,
                onDismiss = { exploringGroupId = null }
            )
        } else {
            exploringGroupId = null
        }
    }

    // Zero-scroll 2-column SAF Import Typology & Skin dialog
    pendingImportUri?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingImportUri = null },
            properties = DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier.fillMaxWidth(0.88f),
            containerColor = cordex.cardBg,
            title = {
                Text(
                    text = if (pendingImportKind == PendingImportKind.FOLDER) {
                        if (isEn) "Folder Typology (.nam / .zip)" else "Tipologia da Pasta (.nam / .zip)"
                    } else {
                        if (isEn) "Model Typology (.nam / .zip)" else "Tipologia do Modelo (.nam / .zip)"
                    },
                    color = cordex.textPrimary,
                    fontSize = 13.sp,
                    maxLines = 1,
                    softWrap = false
                )
            },
            text = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Coluna 1: Categoria na Galeria
                    Column(
                        modifier = Modifier.weight(0.42f),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = if (isEn) "Category:" else "Tipologia na galeria:",
                            color = cordex.textSecondary,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        )
                        NamCategory.assignableEntries.chunked(2).forEach { rowCats ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                rowCats.forEach { cat ->
                                    val selected = chosenImportCategory == cat
                                    val accent = categoryAccentColor(cat)
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (selected) accent else cordex.selectedBg,
                                        border = BorderStroke(1.dp, if (selected) accent else cordex.cardBorder),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { chosenImportCategory = cat }
                                    ) {
                                        Text(
                                            text = cat.displayLabel(isEn),
                                            color = if (selected) Color(0xFF081018) else cordex.textPrimary,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                                if (rowCats.size < 2) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }

                    // Coluna 2: GearType Skin (Grade 4 colunas sem scroll)
                    Column(
                        modifier = Modifier.weight(0.58f),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = if (isEn) "Equipment skin:" else "Pele / Tipo do equipamento:",
                            color = cordex.textSecondary,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace
                        )
                        GearType.pickerEntries.chunked(4).forEach { rowGears ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                rowGears.forEach { gear ->
                                    val selected = chosenGearType == gear
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = Color(gear.faceplate),
                                        border = BorderStroke(
                                            if (selected) 2.dp else 1.dp,
                                            if (selected) Color.White else Color(gear.accentBorder)
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clickable { chosenGearType = gear }
                                    ) {
                                        Text(
                                            text = gear.label,
                                            color = Color(gear.ink),
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                                repeat(4 - rowGears.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (pendingImportKind == PendingImportKind.FOLDER) {
                        onImportFolderUri(uri, chosenImportCategory, chosenGearType)
                    } else {
                        onImportNamUri(uri, chosenImportCategory, chosenGearType)
                    }
                    pendingImportUri = null
                }) {
                    Text(
                        if (isEn) "Import" else "Importar",
                        color = cordex.accent,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingImportUri = null }) {
                    Text(
                        if (isEn) "Cancel" else "Cancelar",
                        color = cordex.textSecondary,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        )
    }
}

@Composable
private fun TypologyListRow(
    group: NamAssetGroup,
    slotCount: Int,
    isEn: Boolean,
    onExploreVariants: () -> Unit,
    onAssignToSlot: (Int) -> Unit,
    onDeleteGroup: () -> Unit,
    modifier: Modifier = Modifier
) {
    val first = group.variants.firstOrNull { it.isFavorite } ?: group.variants.first()
    val favCount = group.variants.count { it.isFavorite }
    val cenasCat = CenasCategory.fromAsset(first)
    val hw = resolveAssetHardwareColors(first, cenasCat)
    val quickSlots = ((0 until slotCount.coerceAtMost(3)).toList() + slotCount).distinct()

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = hw.faceplate,
        border = BorderStroke(1.5.dp, hw.accentBorder),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind { drawHardwareSurfaceStripes(hw.gearType) }
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(Color(0xFF0B0E14)),
                contentAlignment = Alignment.Center
            ) {
                CategoryVectorIcon(
                    category = cenasCat,
                    tint = hw.accentBorder,
                    cabSpeakerLayout = if (cenasCat == CenasCategory.CAB_IR) first.cabSpeakerLayout else null,
                    gearType = hw.gearType,
                    modifier = Modifier.size(16.dp)
                )
            }

            Surface(
                shape = RoundedCornerShape(4.dp),
                color = Color(0xFF0B0E14),
                border = BorderStroke(1.dp, hw.accentBorder)
            ) {
                Text(
                    text = group.category.shortBadge,
                    color = hw.accentBorder,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = group.title,
                    color = hw.ink,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (group.variants.size > 1) {
                        "${first.architecture} • ${first.modelWeightBadge} • ${first.variantLabel}"
                    } else {
                        "${first.architecture} • ${first.modelWeightBadge}"
                    },
                    color = hw.ink,
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (group.variants.size >= 2) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = Color(0xFF0B0E14),
                    border = BorderStroke(1.dp, hw.accentBorder),
                    modifier = Modifier.tactileMechanicalPress { onExploreVariants() }
                ) {
                    Text(
                        text = if (favCount > 0) "${group.variants.size}v $favCount★" else "${group.variants.size}v",
                        color = Color.White,
                        fontSize = 8.5.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 3.dp)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(5.dp))
                    .background(Color(0xFF0B0E14))
                    .padding(horizontal = 4.dp, vertical = 3.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                quickSlots.forEach { slotIdx ->
                    val isNew = slotIdx == slotCount
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = if (isNew) hw.accentBorder else Color(0xFF181E27),
                        border = BorderStroke(1.dp, if (isNew) hw.accentBorder else Color(0xFF2C3545)),
                        modifier = Modifier.tactileMechanicalPress { onAssignToSlot(slotIdx) }
                    ) {
                        Text(
                            text = if (isNew) (if (isEn) "+S${slotIdx + 1}" else "+Novo") else "S${slotIdx + 1}",
                            color = if (isNew) Color(0xFF0B0D10) else Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(4.dp),
                color = Color(0xFF0B0E14),
                border = BorderStroke(1.dp, Color(0xFF2B3544)),
                modifier = Modifier.size(24.dp)
            ) {
                IconButton(
                    onClick = onDeleteGroup,
                    modifier = Modifier.fillMaxSize()
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Excluir",
                        tint = Color(0xFFCBD5E1),
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TypologyGroupCard(
    group: NamAssetGroup,
    slotCount: Int,
    isEn: Boolean,
    onExploreVariants: () -> Unit,
    onAssignToSlot: (Int) -> Unit,
    onDeleteGroup: () -> Unit,
    modifier: Modifier = Modifier
) {
    val first = group.variants.firstOrNull { it.isFavorite } ?: group.variants.first()
    val favCount = group.variants.count { it.isFavorite }
    val cenasCat = CenasCategory.fromAsset(first)
    val hw = resolveAssetHardwareColors(first, cenasCat)

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = hw.faceplate,
        border = BorderStroke(1.5.dp, hw.accentBorder),
        modifier = modifier
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .drawBehind { drawHardwareSurfaceStripes(hw.gearType) }
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(Color(0xFF0B0E14)),
                    contentAlignment = Alignment.Center
                ) {
                    CategoryVectorIcon(
                        category = cenasCat,
                        tint = hw.accentBorder,
                        cabSpeakerLayout = if (cenasCat == CenasCategory.CAB_IR) first.cabSpeakerLayout else null,
                        gearType = hw.gearType,
                        modifier = Modifier.size(14.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = group.title,
                        color = hw.ink,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${group.category.shortBadge} • ${first.architecture} • ${first.modelWeightBadge}",
                        color = hw.ink,
                        fontSize = 8.5.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (group.variants.size >= 2) {
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = Color(0xFF0B0E14),
                        border = BorderStroke(1.dp, hw.accentBorder),
                        modifier = Modifier.tactileMechanicalPress { onExploreVariants() }
                    ) {
                        Text(
                            text = if (favCount > 0) "${group.variants.size}v★" else "${group.variants.size}v",
                            color = Color.White,
                            fontSize = 8.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = Color(0xFF0B0E14),
                    border = BorderStroke(1.dp, Color(0xFF2B3544)),
                    modifier = Modifier.size(20.dp)
                ) {
                    IconButton(
                        onClick = onDeleteGroup,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Excluir",
                            tint = Color(0xFFCBD5E1),
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }

            // Solid dark hardware bottom action strip
            val quickSlots = ((0 until slotCount.coerceAtMost(3)).toList() + slotCount).distinct()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0B0E14))
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                quickSlots.forEach { slotIdx ->
                    val isNew = slotIdx == slotCount
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = if (isNew) hw.accentBorder else Color(0xFF181E27),
                        border = BorderStroke(1.dp, if (isNew) hw.accentBorder else Color(0xFF2C3545)),
                        modifier = Modifier
                            .weight(1f)
                            .tactileMechanicalPress { onAssignToSlot(slotIdx) }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(vertical = 2.dp, horizontal = 2.dp)
                        ) {
                            Text(
                                text = if (isNew) (if (isEn) "+S${slotIdx + 1}" else "+Novo") else "S${slotIdx + 1}",
                                color = if (isNew) Color(0xFF0B0D10) else Color.White,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun categoryAccentColor(category: NamCategory): Color = when (category) {
    NamCategory.TODOS -> Color(0xFFF8FAFC)
    NamCategory.PEDAIS -> Color(0xFF4ADE80)
    NamCategory.CABECOTES -> Color(0xFFF2CA63)
    NamCategory.GABINETES, NamCategory.IR -> Color(0xFFC48B5C)
    NamCategory.AMPS_COMPLETOS -> Color(0xFFDCE3EA)
    NamCategory.DSP -> Color(0xFFA78BFA)
    NamCategory.IMPORTADOS -> Color(0xFFCBD5E1)
}
