package com.tone3000.nam.ui.screens

import android.content.res.Configuration
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tone3000.nam.data.NamGrouping
import com.tone3000.nam.model.AppLanguage
import com.tone3000.nam.model.MAX_CHAIN_SLOTS
import com.tone3000.nam.model.NamAssetGroup
import com.tone3000.nam.model.NamAssetItem
import com.tone3000.nam.model.NamCategory
import com.tone3000.nam.model.RigUiState
import com.tone3000.nam.ui.components.RackBlockIcon
import com.tone3000.nam.ui.components.RackBlockKind
import com.tone3000.nam.ui.components.RackFaceplateContainer
import com.tone3000.nam.ui.components.VariantPickerDialog
import com.tone3000.nam.ui.components.tactileMechanicalPress
import com.tone3000.nam.ui.i18n.resolveCordexStrings
import com.tone3000.nam.ui.theme.LocalCordexPalette
import com.tone3000.nam.ui.theme.LocalStudioRackPalette
import java.util.Locale

private enum class PendingImportKind { DOCUMENT, FOLDER }

@Composable
fun AcervoScreen(
    uiState: RigUiState,
    onSelectCategory: (NamCategory) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onImportNamUri: (Uri, NamCategory) -> Unit,
    onImportFolderUri: (Uri, NamCategory) -> Unit,
    onDeleteAcervoGroup: (List<NamAssetItem>) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onAssignNamToSlot: (NamAssetItem, Int) -> Unit
) {
    val cordex = LocalCordexPalette.current
    val palette = LocalStudioRackPalette.current
    val strings = resolveCordexStrings(uiState.language)
    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val isEn = uiState.language == AppLanguage.EN_US ||
        (uiState.language == AppLanguage.SYSTEM && !Locale.getDefault().language.equals("pt", ignoreCase = true))

    var pendingImportUri by remember { mutableStateOf<Uri?>(null) }
    var pendingImportKind by remember { mutableStateOf(PendingImportKind.DOCUMENT) }
    var chosenImportCategory by remember { mutableStateOf(NamCategory.CABECOTES) }
    var exploringGroupId by remember { mutableStateOf<String?>(null) }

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

    // Filter controls composable reusable in portrait (top) and landscape (left subcolumn)
    val filterControlsContent: @Composable () -> Unit = {
        RackFaceplateContainer(useOliveOrAmpPlate = false) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.neuralLibrary.uppercase(),
                    color = cordex.textPrimary,
                    fontSize = 13.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false
                )
                Text(
                    text = "${allGroups.size} packs • ${uiState.acervoItems.size} .nam",
                    color = cordex.textSecondary,
                    fontSize = 10.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold,
                    style = TextStyle(fontFeatureSettings = "tnum"),
                    maxLines = 1,
                    softWrap = false
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(7.dp),
                    color = cordex.cardBg,
                    border = BorderStroke(1.dp, cordex.cardBorder),
                    modifier = Modifier
                        .weight(1f)
                        .tactileMechanicalPress { openTreeLauncher.launch(null) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.FolderOpen,
                            contentDescription = null,
                            tint = cordex.accent,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = strings.folderLabel,
                            color = cordex.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(7.dp),
                    color = cordex.cardBg,
                    border = BorderStroke(1.dp, cordex.cardBorder),
                    modifier = Modifier
                        .weight(1f)
                        .tactileMechanicalPress { openDocLauncher.launch(arrayOf("*/*")) }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.FileOpen,
                            contentDescription = null,
                            tint = cordex.textPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = strings.importLabel,
                            color = cordex.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            // High-Contrast Search Bar
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = onSearchQueryChange,
                singleLine = true,
                textStyle = TextStyle(
                    color = cordex.textPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                ),
                leadingIcon = {
                    Icon(
                        Icons.Default.Search,
                        contentDescription = null,
                        tint = cordex.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                },
                placeholder = {
                    Text(
                        if (isEn) "Search equipment, variant or badge..." else "Buscar equipamento, variante...",
                        color = cordex.textSecondary,
                        fontSize = 11.sp,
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
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Typology Filter Bar: 2 linhas de 3 no landscape da coluna esquerda, ou 1 linha no portrait
            if (isLandscape) {
                val filters = NamCategory.acervoVisibleEntries
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        filters.take(3).forEach { category ->
                            val selected = category == uiState.selectedCategory
                            val badgeColor = categoryAccentColor(category, cordex.isDark)
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (selected) badgeColor else cordex.cardBg,
                                border = BorderStroke(1.dp, if (selected) badgeColor else cordex.cardBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .tactileMechanicalPress { onSelectCategory(category) }
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(vertical = 6.dp, horizontal = 2.dp)
                                ) {
                                    Text(
                                        text = category.displayLabel(isEn),
                                        color = if (selected) Color(0xFF141A22) else cordex.textPrimary,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        filters.drop(3).take(3).forEach { category ->
                            val selected = category == uiState.selectedCategory
                            val badgeColor = categoryAccentColor(category, cordex.isDark)
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (selected) badgeColor else cordex.cardBg,
                                border = BorderStroke(1.dp, if (selected) badgeColor else cordex.cardBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .tactileMechanicalPress { onSelectCategory(category) }
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(vertical = 6.dp, horizontal = 2.dp)
                                ) {
                                    Text(
                                        text = category.displayLabel(isEn),
                                        color = if (selected) Color(0xFF141A22) else cordex.textPrimary,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    NamCategory.acervoVisibleEntries.forEach { category ->
                        val selected = category == uiState.selectedCategory
                        val badgeColor = categoryAccentColor(category, cordex.isDark)
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (selected) badgeColor else cordex.cardBg,
                            border = BorderStroke(1.dp, if (selected) badgeColor else cordex.cardBorder),
                            modifier = Modifier
                                .weight(1f)
                                .tactileMechanicalPress { onSelectCategory(category) }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 6.dp, horizontal = 2.dp)
                            ) {
                                Text(
                                    text = category.displayLabel(isEn),
                                    color = if (selected) Color(0xFF141A22) else cordex.textPrimary,
                                    fontSize = 9.5.sp,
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

    val galleryContent: @Composable (Modifier) -> Unit = { listModifier ->
        if (filteredGroups.isEmpty()) {
            RackFaceplateContainer(useOliveOrAmpPlate = false, modifier = listModifier) {
                Text(
                    text = if (isEn) {
                        "No equipment in '${uiState.selectedCategory.displayLabel(isEn)}'. Import .nam or .zip packs via SAF."
                    } else {
                        "Nenhum equipamento em '${uiState.selectedCategory.displayLabel(isEn)}'. Importe arquivos .nam ou packs .zip via SAF."
                    },
                    color = cordex.textSecondary,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(8.dp)
                )
            }
        } else {
            LazyColumn(
                modifier = listModifier,
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filteredGroups, key = { it.groupId }) { group ->
                    val preferred = group.variants.firstOrNull { it.isFavorite } ?: group.variants.first()
                    TypologyGroupCard(
                        group = group,
                        isEn = isEn,
                        onExploreVariants = { exploringGroupId = group.groupId },
                        onAssignToSlot = { slotIdx -> onAssignNamToSlot(preferred, slotIdx) },
                        onDeleteGroup = { onDeleteAcervoGroup(group.variants) }
                    )
                }
            }
        }
    }

    if (isLandscape) {
        // Landscape Mode: 2 Colunas lado a lado — Esquerda: Painel de Controle ACERVO NEURAL | Direita: Lista de Equipamentos/Itens
        Row(
            modifier = Modifier
                .fillMaxSize()
                .background(cordex.chassisBg)
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Coluna Esquerda: ACERVO NEURAL (Ações Diretório/Importar, Busca, Filtros de Tipologia)
            Column(
                modifier = Modifier
                    .weight(0.42f)
                    .fillMaxHeight()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                filterControlsContent()
            }

            // Coluna Direita: Lista de Itens do Acervo
            galleryContent(
                Modifier
                    .weight(0.58f)
                    .fillMaxHeight()
            )
        }
    } else {
        // Portrait Mode: Top filters, LazyColumn with weight(1f) below
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(cordex.chassisBg)
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            filterControlsContent()
            galleryContent(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
            )
        }
    }

    // Explore all variants in a pack with search, auto-tags, and favorites
    exploringGroupId?.let { gid ->
        val activeGroup = allGroups.firstOrNull { it.groupId == gid }
        if (activeGroup != null) {
            VariantPickerDialog(
                title = activeGroup.title,
                variants = activeGroup.variants,
                onToggleFavorite = onToggleFavorite,
                onAssignToSlot = onAssignNamToSlot,
                onDismiss = { exploringGroupId = null }
            )
        } else {
            exploringGroupId = null
        }
    }

    // Category picker dialog on SAF import
    pendingImportUri?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingImportUri = null },
            containerColor = cordex.cardBg,
            title = {
                Text(
                    text = if (pendingImportKind == PendingImportKind.FOLDER) {
                        if (isEn) "Folder Typology (.nam / .zip)" else "Tipologia da Pasta (.nam / .zip)"
                    } else {
                        if (isEn) "Model Typology (.nam / .zip)" else "Tipologia do Modelo (.nam / .zip)"
                    },
                    color = cordex.textPrimary,
                    maxLines = 1,
                    softWrap = false
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isEn) "Select category in library:" else "Selecione a tipologia na galeria:",
                        color = cordex.textSecondary,
                        fontSize = 12.sp
                    )
                    NamCategory.assignableEntries.forEach { cat ->
                        val selected = chosenImportCategory == cat
                        val accent = categoryAccentColor(cat, cordex.isDark)
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (selected) accent else cordex.selectedBg,
                            border = BorderStroke(1.dp, if (selected) accent else cordex.cardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { chosenImportCategory = cat }
                        ) {
                            Text(
                                text = cat.displayLabel(isEn),
                                color = if (selected) Color(0xFF081018) else cordex.textPrimary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (pendingImportKind == PendingImportKind.FOLDER) {
                        onImportFolderUri(uri, chosenImportCategory)
                    } else {
                        onImportNamUri(uri, chosenImportCategory)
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
private fun TypologyGroupCard(
    group: NamAssetGroup,
    isEn: Boolean,
    onExploreVariants: () -> Unit,
    onAssignToSlot: (Int) -> Unit,
    onDeleteGroup: () -> Unit
) {
    val cordex = LocalCordexPalette.current
    val accent = categoryAccentColor(group.category, cordex.isDark)
    val first = group.variants.firstOrNull { it.isFavorite } ?: group.variants.first()
    val favCount = group.variants.count { it.isFavorite }
    val blockKind = when (group.category) {
        NamCategory.PEDAIS -> RackBlockKind.PEDAL
        NamCategory.CABECOTES -> RackBlockKind.HEAD
        NamCategory.GABINETES -> RackBlockKind.CAB
        NamCategory.AMPS_COMPLETOS -> RackBlockKind.RIG
        else -> RackBlockKind.PEDAL
    }

    Surface(
        shape = RoundedCornerShape(10.dp),
        color = cordex.cardBg,
        border = BorderStroke(1.5.dp, cordex.cardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RackBlockIcon(
                            kind = blockKind,
                            color = accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = accent.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, accent)
                        ) {
                            Text(
                                text = group.category.shortBadge,
                                color = accent,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.6.sp,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }

                        // Model Weight Badge (A2 • FULL, A2 • LITE, A1 • FULL, A1 • LITE, SLIM)
                        val isOptimized = first.modelWeightBadge.contains("A2") || first.modelWeightBadge.contains("LITE") || first.modelWeightBadge.contains("SLIM")
                        val badgeCol = if (isOptimized) Color(0xFF10B981) else Color(0xFF38BDF8)
                        Surface(
                            shape = RoundedCornerShape(4.dp),
                            color = badgeCol.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, badgeCol)
                        ) {
                            Text(
                                text = first.modelWeightBadge,
                                color = badgeCol,
                                fontSize = 9.sp,
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                style = TextStyle(fontFeatureSettings = "tnum"),
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }

                        if (group.variants.size >= 2) {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = cordex.selectedBg,
                                border = BorderStroke(1.dp, cordex.accent),
                                modifier = Modifier.tactileMechanicalPress { onExploreVariants() }
                            ) {
                                Text(
                                    text = if (favCount > 0) {
                                        "${group.variants.size} VAR • $favCount ★ ▾"
                                    } else {
                                        "${group.variants.size} VAR ▾"
                                    },
                                    color = cordex.accent,
                                    fontSize = 9.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    style = TextStyle(fontFeatureSettings = "tnum"),
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = group.title,
                        color = cordex.textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${first.architecture} • ${first.variantLabel}",
                        color = cordex.textSecondary,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onDeleteGroup,
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "Excluir",
                        tint = cordex.textSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))

            // Direct assignment buttons to 8 slots (2 rows x 4 buttons)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    for (slotIdx in 0..3) {
                        Surface(
                            shape = RoundedCornerShape(5.dp),
                            color = cordex.selectedBg,
                            border = BorderStroke(1.dp, cordex.cardBorder),
                            modifier = Modifier
                                .weight(1f)
                                .tactileMechanicalPress { onAssignToSlot(slotIdx) }
                        ) {
                            Text(
                                text = "Slot ${slotIdx + 1}",
                                color = cordex.textPrimary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(vertical = 5.dp, horizontal = 4.dp)
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    for (slotIdx in 4..7) {
                        Surface(
                            shape = RoundedCornerShape(5.dp),
                            color = cordex.selectedBg,
                            border = BorderStroke(1.dp, cordex.cardBorder),
                            modifier = Modifier
                                .weight(1f)
                                .tactileMechanicalPress { onAssignToSlot(slotIdx) }
                        ) {
                            Text(
                                text = "Slot ${slotIdx + 1}",
                                color = cordex.textPrimary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(vertical = 5.dp, horizontal = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun categoryAccentColor(category: NamCategory, isDark: Boolean): Color = when (category) {
    NamCategory.TODOS -> if (isDark) Color(0xFF14F1D9) else Color(0xFF0F766E)
    NamCategory.PEDAIS -> if (isDark) Color(0xFFF59E0B) else Color(0xFFD97706)
    NamCategory.CABECOTES -> if (isDark) Color(0xFFF43F5E) else Color(0xFFE11D48)
    NamCategory.GABINETES -> if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)
    NamCategory.IR -> if (isDark) Color(0xFFA855F7) else Color(0xFF7E22CE)
    NamCategory.AMPS_COMPLETOS -> if (isDark) Color(0xFF10B981) else Color(0xFF059669)
    NamCategory.DSP -> if (isDark) Color(0xFF14F1D9) else Color(0xFF0F766E)
    NamCategory.IMPORTADOS -> if (isDark) Color(0xFF38BDF8) else Color(0xFF0284C7)
}
