package com.tone3000.nam.ui.screens.cenas

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tone3000.nam.data.NamGrouping
import com.tone3000.nam.dsp.DspModuleRegistry
import com.tone3000.nam.model.DspEffectKind
import com.tone3000.nam.model.GearType
import com.tone3000.nam.model.NamAssetItem
import com.tone3000.nam.model.NamCategory
import java.util.Locale

private const val PICKER_PAGE_SIZE = 6

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddModuleBottomSheet(
    tokens: CenasPaletteTokens,
    activeCount: Int,
    isEn: Boolean,
    acervoItems: List<NamAssetItem>,
    onDismiss: () -> Unit,
    onRequestImport: () -> Unit,
    onAssignDsp: (DspEffectKind) -> Unit,
    onAssignNam: (NamAssetItem) -> Unit
) {
    var step by remember { mutableIntStateOf(1) }
    var selectedCategory by remember { mutableStateOf<CenasCategory?>(null) }
    var filterQuery by remember { mutableStateOf("") }
    var page by remember { mutableIntStateOf(0) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = tokens.containerBg,
        shape = RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp),
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(tokens.headerBorder)
            )

            if (step == 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "SLOT #${activeCount + 1} • ESCOLHER CATEGORIA",
                        color = tokens.textPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        softWrap = false
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .height(28.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(tokens.elevatedBg)
                                .border(1.dp, tokens.subSceneActiveBorder, RoundedCornerShape(4.dp))
                                .clickable { onRequestImport() }
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "+ Importar",
                                color = tokens.subSceneActiveText,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }

                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .clickable { onDismiss() },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "✕",
                                color = tokens.textSecondary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                val categories = listOf(
                    CenasCategory.PEDAL,
                    CenasCategory.AMP,
                    CenasCategory.HEAD,
                    CenasCategory.CAB_IR,
                    CenasCategory.DIGITAL_CHAOS,
                    CenasCategory.DSP
                )

                val columns = 3
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    for (rowIndex in categories.indices step columns) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            for (colIndex in 0 until columns) {
                                val catIndex = rowIndex + colIndex
                                if (catIndex < categories.size) {
                                    val cat = categories[catIndex]
                                    val style = cat.style
                                    val catGearType = when (cat) {
                                        CenasCategory.AMP -> GearType.AMP_COMBO
                                        CenasCategory.HEAD -> GearType.AMP_HEAD
                                        CenasCategory.CAB_IR -> GearType.CABINET
                                        CenasCategory.PEDAL -> GearType.OVERDRIVE
                                        CenasCategory.DIGITAL_CHAOS -> GearType.UNKNOWN
                                        CenasCategory.DSP -> GearType.REVERB
                                    }
                                    val countLabel = when (cat) {
                                        CenasCategory.PEDAL -> "${acervoItems.count { it.category == NamCategory.PEDAIS }} PACKS"
                                        CenasCategory.AMP -> "${acervoItems.count { it.category == NamCategory.AMPS_COMPLETOS }} PACKS"
                                        CenasCategory.HEAD -> "${acervoItems.count { it.category == NamCategory.CABECOTES }} PACKS"
                                        CenasCategory.CAB_IR -> "${acervoItems.count { it.category == NamCategory.GABINETES || it.category == NamCategory.IR }} IRs"
                                        CenasCategory.DIGITAL_CHAOS -> if (isEn) "FUTURE" else "FUTURO"
                                        CenasCategory.DSP -> "${DspModuleRegistry.all.size} FX"
                                    }

                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(if (cat.descriptionPt == null) 74.dp else 92.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(style.fillColor)
                                            .drawBehind { drawHardwareSurfaceStripes(catGearType) }
                                            .border(1.5.dp, style.accentColor, RoundedCornerShape(10.dp))
                                            .clickable {
                                                selectedCategory = cat
                                                filterQuery = ""
                                                page = 0
                                                step = 2
                                            }
                                            .padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(26.dp)
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(Color(0xFF0B0E14)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                CategoryVectorIcon(
                                                    category = cat,
                                                    tint = style.accentColor,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(Color(0xFF0B0E14))
                                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = countLabel,
                                                    color = Color.White,
                                                    fontSize = 9.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    fontFamily = FontFamily.Monospace,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                        Text(
                                            text = if (isEn) cat.displayNameEn else cat.displayNamePt,
                                            color = style.textColor,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                        cat.descriptionPt?.let {
                                            Text(
                                                text = if (isEn) cat.descriptionEn.orEmpty() else it,
                                                color = style.textColor.copy(alpha = 0.88f),
                                                fontSize = 9.sp,
                                                maxLines = 2,
                                                lineHeight = 11.sp,
                                                softWrap = true
                                            )
                                        }
                                    }
                                } else {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            } else {
                val currentCat = selectedCategory ?: CenasCategory.HEAD
                val currentStyle = currentCat.style

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp)
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(tokens.elevatedBg)
                            .border(1.dp, tokens.border, RoundedCornerShape(4.dp))
                            .clickable { step = 1 }
                            .padding(horizontal = 8.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "← Voltar",
                            color = tokens.textPrimary,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    Text(
                        text = (if (isEn) currentCat.displayNameEn else currentCat.displayNamePt).uppercase(Locale.ROOT),
                        color = currentStyle.accentColor,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        softWrap = false
                    )

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(28.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(tokens.rootBg)
                            .border(1.dp, tokens.border, RoundedCornerShape(4.dp))
                            .padding(horizontal = 8.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (filterQuery.isEmpty()) {
                            Text(
                                text = "Filtrar...",
                                color = tokens.textMuted,
                                fontSize = 10.5.sp,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                        BasicTextField(
                            value = filterQuery,
                            onValueChange = {
                                filterQuery = it
                                page = 0
                            },
                            textStyle = TextStyle(
                                color = tokens.textPrimary,
                                fontSize = 10.5.sp,
                                fontFamily = FontFamily.Monospace
                            ),
                            cursorBrush = SolidColor(tokens.subSceneActiveBorder),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                // Zero-scroll 3x2 grid with conditional pagination only above 6 items
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (currentCat == CenasCategory.DIGITAL_CHAOS) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(110.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(currentStyle.fillColor)
                                .border(1.5.dp, currentStyle.accentColor, RoundedCornerShape(10.dp))
                                .padding(14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = if (isEn) "COMING SOON" else "EM BREVE",
                                    color = currentStyle.accentColor,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace
                                )
                                Text(
                                    text = if (isEn) {
                                        currentCat.descriptionEn.orEmpty()
                                    } else {
                                        currentCat.descriptionPt.orEmpty()
                                    },
                                    color = currentStyle.textColor,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    } else if (currentCat == CenasCategory.DSP) {
                        val dspModules = DspModuleRegistry.all.filter {
                            filterQuery.isBlank() ||
                                it.titlePt.contains(filterQuery, ignoreCase = true) ||
                                it.shortBadge.contains(filterQuery, ignoreCase = true)
                        }
                        val totalPages = ((dspModules.size + PICKER_PAGE_SIZE - 1) / PICKER_PAGE_SIZE).coerceAtLeast(1)
                        val safePage = page.coerceIn(0, totalPages - 1)
                        val visible = dspModules.drop(safePage * PICKER_PAGE_SIZE).take(PICKER_PAGE_SIZE)

                        visible.chunked(3).forEach { rowMods ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                rowMods.forEach { module ->
                                    PickerGridCard(
                                        faceplate = module.faceplate,
                                        ink = module.textColor,
                                        accentBorder = module.accent,
                                        gearType = GearType.UNKNOWN,
                                        title = module.titlePt,
                                        subtitle = module.descPt,
                                        badge = "FX",
                                        onClick = { onAssignDsp(module.kind) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                repeat(3 - rowMods.size) { Spacer(modifier = Modifier.weight(1f)) }
                            }
                        }

                        if (dspModules.size > PICKER_PAGE_SIZE) {
                            PickerPaginationBar(
                                tokens = tokens,
                                page = safePage,
                                totalPages = totalPages,
                                onPrev = { page = (safePage - 1).coerceAtLeast(0) },
                                onNext = { page = (safePage + 1).coerceAtMost(totalPages - 1) }
                            )
                        }
                    } else {
                        val rawItems = acervoItems.filter { item ->
                            when (currentCat) {
                                CenasCategory.PEDAL -> item.category == NamCategory.PEDAIS
                                CenasCategory.AMP -> item.category == NamCategory.AMPS_COMPLETOS
                                CenasCategory.HEAD -> item.category == NamCategory.CABECOTES
                                CenasCategory.CAB_IR -> item.category == NamCategory.GABINETES || item.category == NamCategory.IR
                                CenasCategory.DIGITAL_CHAOS -> false
                                else -> true
                            }
                        }
                        val groups = NamGrouping.buildGroups(rawItems).filter { group ->
                            filterQuery.isBlank() || group.title.contains(filterQuery, ignoreCase = true)
                        }

                        if (groups.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(110.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Nenhum modelo encontrado nesta categoria.",
                                    color = tokens.textMuted,
                                    fontSize = 11.5.sp,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        } else {
                            val totalPages = ((groups.size + PICKER_PAGE_SIZE - 1) / PICKER_PAGE_SIZE).coerceAtLeast(1)
                            val safePage = page.coerceIn(0, totalPages - 1)
                            val visible = groups.drop(safePage * PICKER_PAGE_SIZE).take(PICKER_PAGE_SIZE)

                            visible.chunked(3).forEach { rowGroups ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    rowGroups.forEach { group ->
                                        val firstItem = group.variants.firstOrNull()
                                        val hw = if (firstItem != null) {
                                            resolveAssetHardwareColors(firstItem, currentCat)
                                        } else {
                                            ResolvedHardwareColors(
                                                gearType = GearType.AMP_HEAD,
                                                faceplate = currentStyle.fillColor,
                                                ink = currentStyle.textColor,
                                                accentBorder = currentStyle.accentColor
                                            )
                                        }
                                        val badge = when {
                                            currentCat == CenasCategory.CAB_IR -> "IR"
                                            firstItem?.modelWeightBadge?.contains("SLIM", ignoreCase = true) == true -> "SLIM"
                                            firstItem?.modelWeightBadge?.contains("LITE", ignoreCase = true) == true -> "LITE"
                                            else -> "FULL"
                                        }
                                        PickerGridCard(
                                            faceplate = hw.faceplate,
                                            ink = hw.ink,
                                            accentBorder = hw.accentBorder,
                                            gearType = hw.gearType,
                                            title = group.title,
                                            subtitle = "${group.variants.size} var",
                                            badge = badge,
                                            onClick = { firstItem?.let(onAssignNam) },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    repeat(3 - rowGroups.size) { Spacer(modifier = Modifier.weight(1f)) }
                                }
                            }

                            if (groups.size > PICKER_PAGE_SIZE) {
                                PickerPaginationBar(
                                    tokens = tokens,
                                    page = safePage,
                                    totalPages = totalPages,
                                    onPrev = { page = (safePage - 1).coerceAtLeast(0) },
                                    onNext = { page = (safePage + 1).coerceAtMost(totalPages - 1) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PickerPaginationBar(
    tokens: CenasPaletteTokens,
    page: Int,
    totalPages: Int,
    onPrev: () -> Unit,
    onNext: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(24.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(4.dp))
                .background(tokens.elevatedBg)
                .border(1.dp, tokens.border, RoundedCornerShape(4.dp))
                .clickable(enabled = page > 0) { onPrev() }
                .padding(horizontal = 10.dp, vertical = 2.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "◀",
                color = if (page > 0) tokens.textPrimary else tokens.textMuted,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Text(
            text = "${page + 1} / $totalPages",
            color = tokens.textSecondary,
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.Bold
        )
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(4.dp))
                .background(tokens.elevatedBg)
                .border(1.dp, tokens.border, RoundedCornerShape(4.dp))
                .clickable(enabled = page < totalPages - 1) { onNext() }
                .padding(horizontal = 10.dp, vertical = 2.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "▶",
                color = if (page < totalPages - 1) tokens.textPrimary else tokens.textMuted,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun PickerGridCard(
    faceplate: Color,
    ink: Color,
    accentBorder: Color,
    gearType: GearType,
    title: String,
    subtitle: String,
    badge: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .height(64.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(faceplate)
            .drawBehind { drawHardwareSurfaceStripes(gearType) }
            .border(1.5.dp, accentBorder, RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF0B0E14))
                    .padding(horizontal = 5.dp, vertical = 1.dp)
            ) {
                Text(
                    text = badge,
                    color = accentBorder,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF0B0E14))
                    .padding(horizontal = 5.dp, vertical = 1.dp)
            ) {
                Text(
                    text = "+ Usar",
                    color = Color.White,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        Text(
            text = title,
            color = ink,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = subtitle,
            color = ink,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun SceneManagementDialogs(
    tokens: CenasPaletteTokens,
    activeSceneName: String,
    showNewSceneDialog: Boolean,
    newSceneNameInput: String,
    onNewSceneNameChange: (String) -> Unit,
    onConfirmNewScene: () -> Unit,
    onDismissNewScene: () -> Unit,
    showRenameDialog: Boolean,
    renameSceneInput: String,
    onRenameSceneChange: (String) -> Unit,
    onConfirmRenameScene: () -> Unit,
    onDismissRenameScene: () -> Unit,
    showDeleteDialog: Boolean,
    onConfirmDeleteScene: () -> Unit,
    onDismissDeleteScene: () -> Unit
) {
    if (showNewSceneDialog) {
        AlertDialog(
            onDismissRequest = onDismissNewScene,
            containerColor = tokens.containerBg,
            title = {
                Text(text = "Nova Cena", color = tokens.textPrimary, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(text = "Digite o nome da nova cena:", color = tokens.textSecondary, fontSize = 13.sp)
                    BasicTextField(
                        value = newSceneNameInput,
                        onValueChange = onNewSceneNameChange,
                        textStyle = TextStyle(color = tokens.textPrimary, fontSize = 14.sp),
                        cursorBrush = SolidColor(tokens.subSceneActiveBorder),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                            .background(tokens.rootBg)
                            .border(1.dp, tokens.border, RoundedCornerShape(4.dp))
                            .padding(8.dp)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = onConfirmNewScene) {
                    Text(text = "Criar", color = tokens.subSceneActiveText, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissNewScene) {
                    Text(text = "Cancelar", color = tokens.textSecondary)
                }
            }
        )
    }

    if (showRenameDialog) {
        AlertDialog(
            onDismissRequest = onDismissRenameScene,
            containerColor = tokens.containerBg,
            title = {
                Text(text = "Renomear Cena", color = tokens.textPrimary, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    BasicTextField(
                        value = renameSceneInput,
                        onValueChange = onRenameSceneChange,
                        textStyle = TextStyle(color = tokens.textPrimary, fontSize = 14.sp),
                        cursorBrush = SolidColor(tokens.subSceneActiveBorder),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                            .background(tokens.rootBg)
                            .border(1.dp, tokens.border, RoundedCornerShape(4.dp))
                            .padding(8.dp)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = onConfirmRenameScene) {
                    Text(text = "Salvar", color = tokens.subSceneActiveText, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissRenameScene) {
                    Text(text = "Cancelar", color = tokens.textSecondary)
                }
            }
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = onDismissDeleteScene,
            containerColor = tokens.containerBg,
            title = {
                Text(text = "Excluir Cena", color = Color(0xFFEF4444), fontWeight = FontWeight.Bold)
            },
            text = {
                Text(
                    text = "Deseja excluir a cena '$activeSceneName'?",
                    color = tokens.textPrimary,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                TextButton(onClick = onConfirmDeleteScene) {
                    Text(text = "Excluir", color = Color(0xFFEF4444), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissDeleteScene) {
                    Text(text = "Cancelar", color = tokens.textSecondary)
                }
            }
        )
    }
}
