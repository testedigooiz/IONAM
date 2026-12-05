package com.tone3000.nam.data

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import com.tone3000.nam.model.CabSpeakerLayout
import com.tone3000.nam.model.ChainNode
import com.tone3000.nam.model.ChorusParams
import com.tone3000.nam.model.GearType
import com.tone3000.nam.model.CompressorParams
import com.tone3000.nam.model.CompressorProfile
import com.tone3000.nam.model.DelayParams
import com.tone3000.nam.model.DspEffectKind
import com.tone3000.nam.model.DspEffectsState
import com.tone3000.nam.model.MasterIoState
import com.tone3000.nam.model.NamAssetItem
import com.tone3000.nam.model.NamCategory
import com.tone3000.nam.model.OctaverParams
import com.tone3000.nam.model.ReverbParams
import com.tone3000.nam.model.RigScene
import com.tone3000.nam.model.SlotBypassState
import com.tone3000.nam.model.SlotModuleType
import com.tone3000.nam.model.SlotState
import com.tone3000.nam.model.StageCellCoord
import com.tone3000.nam.model.SubSceneState
import com.tone3000.nam.model.WhammyMode
import com.tone3000.nam.model.WhammyParams
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.InputStream
import java.util.UUID
import java.util.zip.ZipInputStream

class RigStorage(private val context: Context) {

    private val scenesFile: File get() = File(context.filesDir, "tone3000_scenes.json")
    private val acervoFile: File get() = File(context.filesDir, "tone3000_acervo.json")
    private val namDir: File get() = File(context.filesDir, "nam_models").apply { mkdirs() }

    fun loadScenes(): List<RigScene> {
        if (!scenesFile.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(scenesFile.readText())
            List(arr.length()) { i -> parseScene(arr.getJSONObject(i)) }
        }.getOrDefault(emptyList())
    }

    fun saveScenes(scenes: List<RigScene>) {
        val arr = JSONArray()
        scenes.forEach { arr.put(serializeScene(it)) }
        scenesFile.writeText(arr.toString(2))
    }

    fun loadAcervo(): List<NamAssetItem> {
        if (!acervoFile.exists()) return emptyList()
        return runCatching {
            val arr = JSONArray(acervoFile.readText())
            List(arr.length()) { i ->
                val obj = arr.getJSONObject(i)
                val name = obj.optString("name", "Model.nam")
                val filePath = obj.optString("filePath", "")
                val badge = obj.optString("modelWeightBadge").takeIf { it.isNotBlank() && it != "null" }
                    ?: if (filePath.isNotBlank() && File(filePath).exists()) {
                        detectModelProfileFromFile(File(filePath)).weightBadge
                    } else "A1 • FULL"
                NamAssetItem(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    name = name,
                    category = NamCategory.fromPersisted(obj.optString("category")),
                    filePath = filePath,
                    architecture = obj.optString("architecture", "WaveNet"),
                    modelWeightBadge = badge,
                    groupId = obj.optString("groupId").takeIf { it.isNotBlank() && it != "null" },
                    groupTitle = obj.optString("groupTitle").takeIf { it.isNotBlank() && it != "null" },
                    variantLabel = obj.optString("variantLabel").takeIf { it.isNotBlank() && it != "null" } ?: name,
                    isFavorite = obj.optBoolean("isFavorite", false),
                    gearType = GearType.fromName(obj.optString("gearType", "").takeIf { it.isNotBlank() && it != "null" }),
                    cabSpeakerLayout = CabSpeakerLayout.fromName(obj.optString("cabSpeakerLayout", "").takeIf { it.isNotBlank() && it != "null" })
                )
            }.filter { it.filePath.isNotBlank() && File(it.filePath).exists() }
        }.getOrDefault(emptyList())
    }

    fun saveAcervo(items: List<NamAssetItem>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(JSONObject().apply {
                put("id", item.id)
                put("name", item.name)
                put("category", item.category.name)
                put("filePath", item.filePath)
                put("architecture", item.architecture)
                put("modelWeightBadge", item.modelWeightBadge)
                put("groupId", item.groupId ?: JSONObject.NULL)
                put("groupTitle", item.groupTitle ?: JSONObject.NULL)
                put("variantLabel", item.variantLabel)
                put("isFavorite", item.isFavorite)
                put("gearType", item.gearType.name)
                put("cabSpeakerLayout", item.cabSpeakerLayout?.name ?: JSONObject.NULL)
            })
        }
        acervoFile.writeText(arr.toString(2))
    }

    /**
     * Imports either a single .nam file or a .zip pack via Android SAF.
     * ZIP archives are extracted into filesDir/nam_models/<zip_name>/ and grouped (Layer A).
     */
    fun importFromDocumentUri(
        uri: Uri,
        targetCategory: NamCategory = NamCategory.IMPORTADOS,
        gearType: GearType = GearType.UNKNOWN,
        distortionOverride: GearType? = null
    ): List<NamAssetItem> {
        val displayName = resolveDisplayName(uri) ?: "imported_${System.currentTimeMillis()}.nam"
        val resolvedCat = if (targetCategory.isAssignable) targetCategory else NamCategory.IMPORTADOS

        return if (displayName.endsWith(".zip", ignoreCase = true)) {
            importZipStream(uri, displayName, resolvedCat, gearType, distortionOverride)
        } else {
            val single = importSingleNamStream(uri, displayName, resolvedCat, null, null, gearType, distortionOverride)
            if (single != null) listOf(single) else emptyList()
        }
    }

    /**
     * Recursively imports .nam and .zip files from a SAF directory tree (OpenDocumentTree).
     * Each directory / subdirectory forms a natural group (Layer A).
     */
    fun importFromTreeUri(
        treeUri: Uri,
        targetCategory: NamCategory = NamCategory.IMPORTADOS,
        gearType: GearType = GearType.UNKNOWN,
        distortionOverride: GearType? = null
    ): List<NamAssetItem> {
        val resolvedCat = if (targetCategory.isAssignable) targetCategory else NamCategory.IMPORTADOS
        val rootDocId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
            ?: return emptyList()
        val rootFolderName = rootDocId.substringAfterLast('/').substringAfterLast(':').ifBlank { "Pasta" }
        val imported = mutableListOf<NamAssetItem>()
        traverseTreeDocument(treeUri, rootDocId, rootFolderName, resolvedCat, imported, gearType, distortionOverride)
        return imported
    }

    private fun traverseTreeDocument(
        treeUri: Uri,
        parentDocId: String,
        folderTitle: String,
        category: NamCategory,
        out: MutableList<NamAssetItem>,
        gearType: GearType = GearType.UNKNOWN,
        distortionOverride: GearType? = null
    ) {
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE
        )
        context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
            while (cursor.moveToNext()) {
                val docId = cursor.getString(0) ?: continue
                val name = cursor.getString(1) ?: continue
                val mime = cursor.getString(2) ?: ""
                val childUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)

                if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                    traverseTreeDocument(treeUri, docId, name, category, out, gearType, distortionOverride)
                } else if (name.endsWith(".zip", ignoreCase = true)) {
                    out.addAll(importZipStream(childUri, name, category, gearType, distortionOverride))
                } else if (name.endsWith(".nam", ignoreCase = true)) {
                    val safeFolder = sanitizeSegment(folderTitle)
                    val groupId = "dir:${category.name}:$safeFolder"
                    importSingleNamStream(childUri, name, category, groupId, folderTitle, gearType, distortionOverride)?.let {
                        out.add(it)
                    }
                }
            }
        }
    }

    private fun resolveEffectiveImportedCategory(
        baseCategory: NamCategory,
        resolvedGearType: GearType,
        chosenGearType: GearType,
        usedOverride: Boolean
    ): NamCategory {
        if (resolvedGearType.kind == "pedal" &&
            (usedOverride || chosenGearType == GearType.UNKNOWN || baseCategory == NamCategory.IMPORTADOS || baseCategory == NamCategory.TODOS)
        ) {
            return NamCategory.PEDAIS
        }
        return baseCategory
    }

    private fun importZipStream(
        uri: Uri,
        zipDisplayName: String,
        category: NamCategory,
        gearType: GearType = GearType.UNKNOWN,
        distortionOverride: GearType? = null
    ): List<NamAssetItem> {
        val zipTitle = zipDisplayName.removeSuffix(".zip").trim().ifBlank { "Pack" }
        val safeZipDir = sanitizeSegment(zipTitle)
        val targetDir = File(namDir, safeZipDir).apply { mkdirs() }
        val groupId = "zip:${category.name}:$safeZipDir"
        val results = mutableListOf<NamAssetItem>()

        runCatching {
            context.contentResolver.openInputStream(uri)?.use { rawIn ->
                ZipInputStream(rawIn).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        val entryName = entry.name
                        if (!entry.isDirectory &&
                            !entryName.contains("__MACOSX/") &&
                            entryName.endsWith(".nam", ignoreCase = true)
                        ) {
                            val baseFileName = entryName.substringAfterLast('/').substringAfterLast('\\')
                            val safeFile = sanitizeSegment(baseFileName)
                            val destFile = File(targetDir, safeFile)
                            destFile.outputStream().use { fos -> zis.copyTo(fos) }

                            val cleanTitle = baseFileName.removeSuffix(".nam").trim()
                            val profile = detectModelProfileFromFile(destFile)
                            val (finalGearType, usedOverride) = resolveGearTypeForFile(
                                file = destFile,
                                combinedName = "$zipTitle $cleanTitle",
                                targetCategory = category,
                                chosenGearType = gearType,
                                distortionOverride = distortionOverride
                            )
                            val effectiveCat = resolveEffectiveImportedCategory(category, finalGearType, gearType, usedOverride)
                            results.add(
                                NamAssetItem(
                                    name = cleanTitle,
                                    category = effectiveCat,
                                    filePath = destFile.absolutePath,
                                    architecture = profile.architecture,
                                    modelWeightBadge = profile.weightBadge,
                                    groupId = groupId,
                                    groupTitle = zipTitle,
                                    variantLabel = NamGrouping.deriveShortVariantLabel(cleanTitle, zipTitle),
                                    gearType = finalGearType,
                                    cabSpeakerLayout = profile.cabSpeakerLayout
                                )
                            )
                        }
                        zis.closeEntry()
                        entry = zis.nextEntry
                    }
                }
            }
        }
        return results
    }

    private fun importSingleNamStream(
        uri: Uri,
        displayName: String,
        category: NamCategory,
        groupId: String?,
        groupTitle: String?,
        gearType: GearType = GearType.UNKNOWN,
        distortionOverride: GearType? = null
    ): NamAssetItem? {
        val safeBase = sanitizeSegment(displayName)
        val finalName = if (safeBase.endsWith(".nam", ignoreCase = true)) safeBase else "$safeBase.nam"
        val targetFolder = if (!groupTitle.isNullOrBlank()) {
            File(namDir, sanitizeSegment(groupTitle)).apply { mkdirs() }
        } else {
            namDir
        }
        val destFile = File(targetFolder, "${System.currentTimeMillis()}_$finalName")

        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { input: InputStream ->
                destFile.outputStream().use { output -> input.copyTo(output) }
            } ?: return null

            val cleanName = displayName.removeSuffix(".nam").trim()
            val variant = if (!groupTitle.isNullOrBlank()) {
                NamGrouping.deriveShortVariantLabel(cleanName, groupTitle)
            } else {
                cleanName
            }
            val profile = detectModelProfileFromFile(destFile)
            val (finalGearType, usedOverride) = resolveGearTypeForFile(
                file = destFile,
                combinedName = "${groupTitle ?: ""} $cleanName",
                targetCategory = category,
                chosenGearType = gearType,
                distortionOverride = distortionOverride
            )
            val effectiveCat = resolveEffectiveImportedCategory(category, finalGearType, gearType, usedOverride)
            NamAssetItem(
                name = cleanName,
                category = effectiveCat,
                filePath = destFile.absolutePath,
                architecture = profile.architecture,
                modelWeightBadge = profile.weightBadge,
                groupId = groupId,
                groupTitle = groupTitle,
                variantLabel = variant,
                gearType = finalGearType,
                cabSpeakerLayout = profile.cabSpeakerLayout
            )
        }.getOrNull()
    }

    data class NamModelProfile(
        val architecture: String,
        val weightBadge: String,
        val cabSpeakerLayout: CabSpeakerLayout? = null
    )

    private val cabSpeakerKeys = setOf(
        "speaker_config", "speakerconfig", "speaker_layout", "speakerlayout",
        "speakers", "speaker", "speaker_count", "speakercount",
        "speakers_count", "num_speakers", "cab", "cabinet",
        "cab_type", "cabtype", "cabinet_type", "cabinettype",
        "model", "description", "name", "title", "gear", "rig"
    )

    private fun parseSpeakerLayoutString(raw: String): CabSpeakerLayout? {
        val s = raw.trim().lowercase()
        if (s.isEmpty()) return null
        if (Regex("""\b1\s*[x×]\s*2\b""").containsMatchIn(s) ||
            Regex("""\b2\s*[x×]\s*(?:12|10|15|8)\b""").containsMatchIn(s) ||
            Regex("""\b2\s*speakers?\b""").containsMatchIn(s)
        ) {
            return CabSpeakerLayout.ONE_X_TWO
        }
        if (Regex("""\b2\s*[x×]\s*1\b""").containsMatchIn(s)) {
            return CabSpeakerLayout.TWO_X_ONE
        }
        if (Regex("""\b1\s*[x×]\s*(?:1|8|10|12|15)\b""").containsMatchIn(s) ||
            Regex("""\b1\s*speakers?\b""").containsMatchIn(s)
        ) {
            return CabSpeakerLayout.ONE_X_ONE
        }
        if (Regex("""\b(?:2\s*[x×]\s*2|4\s*[x×]\s*(?:12|10|8|15))\b""").containsMatchIn(s) ||
            Regex("""\b4\s*speakers?\b""").containsMatchIn(s)
        ) {
            return CabSpeakerLayout.TWO_X_TWO
        }
        return null
    }

    fun extractCabSpeakerLayoutFromJson(rawJson: String): CabSpeakerLayout? {
        return runCatching {
            val root = JSONObject(rawJson)

            fun visit(node: Any?, depth: Int, inMetadataContainer: Boolean): CabSpeakerLayout? {
                if (depth > 4 || node == null || node == JSONObject.NULL) return null
                if (node is JSONArray) {
                    if (node.length() > 24) return null
                    for (i in 0 until node.length()) {
                        val item = node.opt(i)
                        if (item is String) {
                            parseSpeakerLayoutString(item)?.let { return it }
                        } else if (item is JSONObject || item is JSONArray) {
                            visit(item, depth + 1, inMetadataContainer)?.let { return it }
                        }
                    }
                    return null
                }
                if (node !is JSONObject) return null

                val keys = node.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val k = key.lowercase()
                    if (k == "weights" || k == "weight" || k == "sample_rate") continue

                    val valObj = node.opt(key) ?: continue
                    if (valObj is Number && (k.contains("speaker") || k == "num_speakers")) {
                        when (valObj.toInt()) {
                            1 -> return CabSpeakerLayout.ONE_X_ONE
                            2 -> return CabSpeakerLayout.ONE_X_TWO
                            4 -> return CabSpeakerLayout.TWO_X_TWO
                        }
                    }

                    if (valObj is String && (k in cabSpeakerKeys || inMetadataContainer)) {
                        parseSpeakerLayoutString(valObj)?.let { return it }
                    }

                    if (valObj is JSONObject || valObj is JSONArray) {
                        val isMetaContainer = inMetadataContainer ||
                            k == "metadata" || k == "info" || k == "cab" || k == "cabinet"
                        visit(valObj, depth + 1, isMetaContainer)?.let { return it }
                    }
                }
                return null
            }

            visit(root, 0, false)
        }.getOrNull()
    }

    data class PedalJsonAnalysis(
        val resolvedGearType: GearType,
        val needsDistortionChoice: Boolean
    )

    data class DistortionInspectionResult(
        val needsChoice: Boolean,
        val sampleName: String = ""
    )

    private val pedalMetaKeys = setOf(
        "metadata", "info", "tags", "tag", "gear_type", "geartype",
        "gear_model", "gearmodel", "gear_make", "gearmake",
        "tone_type", "tonetype", "distortion_type", "distortiontype",
        "gain_level", "gainlevel", "gain", "pedal", "effect",
        "category", "type", "description", "notes", "model",
        "title", "name", "gear", "rig"
    )

    private fun collectJsonPedalMetadataStrings(rawJson: String): List<String> {
        val collected = mutableListOf<String>()
        runCatching {
            val root = JSONObject(rawJson)
            fun visit(node: Any?, depth: Int, inMetaContainer: Boolean) {
                if (depth > 4 || node == null || node == JSONObject.NULL) return
                if (node is JSONArray) {
                    if (node.length() > 24) return
                    for (i in 0 until node.length()) {
                        val item = node.opt(i)
                        if (item is String && inMetaContainer) {
                            collected.add(item)
                        } else if (item is JSONObject || item is JSONArray) {
                            visit(item, depth + 1, inMetaContainer)
                        }
                    }
                    return
                }
                if (node !is JSONObject) return

                val keys = node.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val k = key.lowercase()
                    if (k == "weights" || k == "weight" || k == "sample_rate" || k == "config" || k == "layers") continue
                    val valObj = node.opt(key) ?: continue
                    if (valObj is String && (k in pedalMetaKeys || inMetaContainer)) {
                        collected.add(valObj)
                    } else if (valObj is JSONObject || valObj is JSONArray) {
                        val nextMeta = inMetaContainer ||
                            k == "metadata" || k == "info" || k == "tags" || k == "tag" ||
                            k == "gear" || k == "rig" || k == "pedal" || k == "effect"
                        visit(valObj, depth + 1, nextMeta)
                    }
                }
            }
            visit(root, 0, false)
        }
        return collected
    }

    private fun classifyPedalOrGearText(
        rawText: String,
        targetCategory: NamCategory,
        allowCategoryDefaultForDistortion: Boolean
    ): Pair<GearType, Boolean> {
        val t = rawText.lowercase().trim()
        if (t.isEmpty()) return GearType.UNKNOWN to false

        if (Regex("""\b(fuzz|muff|fuzz\s*face|tone\s*bender)\b""").containsMatchIn(t) ||
            t.contains("fuzz") || t.contains("muff")
        ) {
            return GearType.FUZZ to false
        }

        if (t.contains("overdrive") ||
            t.contains("ts9") || t.contains("ts-9") ||
            t.contains("ts808") || t.contains("ts-808") ||
            t.contains("sd1") || t.contains("sd-1") ||
            t.contains("od-1") || t.contains("od1") ||
            t.contains("tubescreamer") || t.contains("tube screamer") ||
            t.contains("blues driver") || t.contains("bd-2") || t.contains("bd2") ||
            (Regex("""\bod\b""").containsMatchIn(t) && !Regex("""\bbe-?od\b""").containsMatchIn(t))
        ) {
            return GearType.OVERDRIVE to false
        }

        if (t.contains("flanger") || t.contains("bf-2") || t.contains("bf2") || t.contains("bf-3")) {
            return GearType.FLANGER to false
        }
        if (t.contains("chorus") || t.contains("ce-2") || t.contains("ce2") || t.contains("small clone")) {
            return GearType.CHORUS to false
        }
        if (t.contains("delay") || t.contains("dd-3") || t.contains("dd3") || t.contains("echo")) {
            return GearType.DELAY to false
        }
        if (t.contains("reverb") || t.contains("hall") || t.contains("plate") || t.contains("spring")) {
            return GearType.REVERB to false
        }
        if (t.contains("booster") || t.contains("boost") || t.contains("micro amp") || t.contains("klon") || t.contains("ep ")) {
            return GearType.BOOSTER to false
        }
        if (t.contains("whammy") || t.contains("pitch shift") || t.contains("pitch-shift") || t.contains("detune")) {
            return GearType.WHAMMY to false
        }
        if (t.contains("octav") || t.contains("oitav") || t.contains("pog") || t.contains("oc-2") || t.contains("oc2") || t.contains("oc-5") || t.contains("oc5")) {
            return GearType.OCTAVER to false
        }
        if (t.contains("gate")) return GearType.NOISE_GATE to false
        if (t.contains("comp")) return GearType.COMPRESSOR to false
        if (t.contains("preamp") || t.contains("pre amp") || t.contains("pre-amp")) return GearType.PRE_AMP to false

        val isNonPedalCategory = targetCategory == NamCategory.CABECOTES ||
            targetCategory == NamCategory.AMPS_COMPLETOS ||
            targetCategory == NamCategory.GABINETES ||
            targetCategory == NamCategory.IR

        val hasDistWord = Regex("""\bdist(?:ortion)?\b""").containsMatchIn(t) || t.contains("dist")
        val hasHighGainTerm = Regex("""\b(high[\s_-]*gain|hi[\s_-]*gain|modern|metal|heavy|ultra|extreme|shred)\b""").containsMatchIn(t)
        val hasRatOrHighGainPedal = Regex("""\b(pro\s*co|proco|whiteface|turbo\s*rat|dirty\s*rat|rat|hm-?2|mt-?2|metal\s*zone|heavy\s*metal|ml-?2|md-?2|be-?od|revv|riot|shredmaster)\b""").containsMatchIn(t)
        val hasClassicPedalOrTerm = Regex("""\b(ds-?1|ds-?2|distortion\+|mxr\s*dist|classic|classica|clássica|vintage|crunch|low[\s_-]*gain|mid[\s_-]*gain)\b""").containsMatchIn(t)

        if (!isNonPedalCategory || hasDistWord || hasRatOrHighGainPedal) {
            if (hasRatOrHighGainPedal || ((hasDistWord || allowCategoryDefaultForDistortion) && hasHighGainTerm)) {
                return GearType.DISTORTION_HIGH_GAIN to false
            }
            if ((hasDistWord || allowCategoryDefaultForDistortion) && hasClassicPedalOrTerm) {
                return GearType.DISTORTION to false
            }
            if (Regex("""\b(ds-?1|ds-?2|distortion\+|mxr\s*dist)\b""").containsMatchIn(t)) {
                return GearType.DISTORTION to false
            }
            if (hasDistWord) {
                return GearType.UNKNOWN to true
            }
        }

        if (t.contains("5150") || t.contains("recto") || t.contains("diezel") || t.contains("djent")) {
            return GearType.HIGH_GAIN to false
        }
        if (t.contains("combo") || t.contains("twin") || t.contains("deluxe") || t.contains("ac30") || t.contains("tweed")) {
            return GearType.AMP_COMBO to false
        }
        if (t.contains("cab") || t.contains("4x12") || t.contains("2x12") || t.contains("v30") || t.contains(".wav")) {
            return GearType.CABINET to false
        }
        if (t.contains("head") || t.contains("plexi") || t.contains("jcm") || t.contains("cabeçote")) {
            return GearType.AMP_HEAD to false
        }
        return GearType.UNKNOWN to false
    }

    fun analyzeNamPedalJsonMetadata(
        rawJson: String,
        combinedName: String,
        targetCategory: NamCategory
    ): PedalJsonAnalysis {
        val jsonText = collectJsonPedalMetadataStrings(rawJson).joinToString(" ").trim()
        if (jsonText.isNotEmpty()) {
            val (jsonType, jsonAmbiguous) = classifyPedalOrGearText(
                jsonText, targetCategory, targetCategory == NamCategory.PEDAIS
            )
            if (jsonType != GearType.UNKNOWN) {
                return PedalJsonAnalysis(jsonType, needsDistortionChoice = false)
            }
            if (jsonAmbiguous) {
                return PedalJsonAnalysis(GearType.UNKNOWN, needsDistortionChoice = true)
            }
        }

        val (nameType, nameAmbiguous) = classifyPedalOrGearText(combinedName, targetCategory, false)
        if (nameType != GearType.UNKNOWN) {
            return PedalJsonAnalysis(nameType, needsDistortionChoice = false)
        }
        if (nameAmbiguous || targetCategory == NamCategory.PEDAIS) {
            return PedalJsonAnalysis(GearType.UNKNOWN, needsDistortionChoice = true)
        }

        val fallback = com.tone3000.nam.ui.screens.cenas.inferGearTypeFromName(combinedName, targetCategory)
        return PedalJsonAnalysis(fallback, needsDistortionChoice = false)
    }

    private fun resolveGearTypeForFile(
        file: File,
        combinedName: String,
        targetCategory: NamCategory,
        chosenGearType: GearType,
        distortionOverride: GearType?
    ): Pair<GearType, Boolean> {
        if (chosenGearType != GearType.UNKNOWN) return chosenGearType to false
        val rawJson = if (file.length() in 1L..8_000_000L) {
            runCatching { file.readText(Charsets.UTF_8) }.getOrDefault("")
        } else ""
        val analysis = analyzeNamPedalJsonMetadata(rawJson, combinedName, targetCategory)
        return if (analysis.needsDistortionChoice) {
            (distortionOverride ?: GearType.DISTORTION) to true
        } else {
            analysis.resolvedGearType to false
        }
    }

    private fun readStreamTextCapped(stream: InputStream, maxBytes: Int = 2_000_000): String {
        val out = java.io.ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0
        while (total < maxBytes) {
            val read = stream.read(buf, 0, minOf(buf.size, maxBytes - total))
            if (read <= 0) break
            out.write(buf, 0, read)
            total += read
        }
        return out.toString(Charsets.UTF_8.name())
    }

    fun inspectUriNeedsDistortionChoice(
        uri: Uri,
        targetCategory: NamCategory,
        gearType: GearType
    ): DistortionInspectionResult {
        if (gearType != GearType.UNKNOWN) return DistortionInspectionResult(false)
        val displayName = resolveDisplayName(uri) ?: "imported.nam"
        val resolvedCat = if (targetCategory.isAssignable) targetCategory else NamCategory.IMPORTADOS

        if (displayName.endsWith(".zip", ignoreCase = true)) {
            val zipTitle = displayName.removeSuffix(".zip").trim()
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { rawIn ->
                    ZipInputStream(rawIn).use { zis ->
                        var entry = zis.nextEntry
                        while (entry != null) {
                            val entryName = entry.name
                            if (!entry.isDirectory && !entryName.contains("__MACOSX/") &&
                                (entryName.endsWith(".nam", ignoreCase = true) || entryName.endsWith(".json", ignoreCase = true))
                            ) {
                                val baseName = entryName.substringAfterLast('/').substringAfterLast('\\')
                                val cleanName = baseName.removeSuffix(".nam").removeSuffix(".json").trim()
                                val text = readStreamTextCapped(zis)
                                val analysis = analyzeNamPedalJsonMetadata(text, "$zipTitle $cleanName", resolvedCat)
                                if (analysis.needsDistortionChoice) {
                                    return DistortionInspectionResult(true, cleanName)
                                }
                            }
                            zis.closeEntry()
                            entry = zis.nextEntry
                        }
                    }
                }
            }
            return DistortionInspectionResult(false)
        }

        if (displayName.endsWith(".nam", ignoreCase = true) || displayName.endsWith(".json", ignoreCase = true)) {
            val cleanName = displayName.removeSuffix(".nam").removeSuffix(".json").trim()
            val text = runCatching {
                context.contentResolver.openInputStream(uri)?.use { readStreamTextCapped(it) } ?: ""
            }.getOrDefault("")
            val analysis = analyzeNamPedalJsonMetadata(text, cleanName, resolvedCat)
            if (analysis.needsDistortionChoice) {
                return DistortionInspectionResult(true, cleanName)
            }
        }
        return DistortionInspectionResult(false)
    }

    fun inspectTreeNeedsDistortionChoice(
        treeUri: Uri,
        targetCategory: NamCategory,
        gearType: GearType
    ): DistortionInspectionResult {
        if (gearType != GearType.UNKNOWN) return DistortionInspectionResult(false)
        val resolvedCat = if (targetCategory.isAssignable) targetCategory else NamCategory.IMPORTADOS
        val rootDocId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
            ?: return DistortionInspectionResult(false)
        val rootFolderName = rootDocId.substringAfterLast('/').substringAfterLast(':').ifBlank { "Pasta" }

        fun scanTree(parentDocId: String, folderTitle: String): DistortionInspectionResult? {
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
            val projection = arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE
            )
            context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                while (cursor.moveToNext()) {
                    val docId = cursor.getString(0) ?: continue
                    val name = cursor.getString(1) ?: continue
                    val mime = cursor.getString(2) ?: ""
                    val childUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                        scanTree(docId, name)?.let { return it }
                    } else if (name.endsWith(".zip", ignoreCase = true)) {
                        val res = inspectUriNeedsDistortionChoice(childUri, resolvedCat, gearType)
                        if (res.needsChoice) return res
                    } else if (name.endsWith(".nam", ignoreCase = true) || name.endsWith(".json", ignoreCase = true)) {
                        val cleanName = name.removeSuffix(".nam").removeSuffix(".json").trim()
                        val text = runCatching {
                            context.contentResolver.openInputStream(childUri)?.use { readStreamTextCapped(it) } ?: ""
                        }.getOrDefault("")
                        val analysis = analyzeNamPedalJsonMetadata(text, "$folderTitle $cleanName", resolvedCat)
                        if (analysis.needsDistortionChoice) {
                            return DistortionInspectionResult(true, cleanName)
                        }
                    }
                }
            }
            return null
        }

        return scanTree(rootDocId, rootFolderName) ?: DistortionInspectionResult(false)
    }

    fun detectModelProfileFromFile(file: File): NamModelProfile {
        return runCatching {
            val headText = file.inputStream().use { stream ->
                val buf = ByteArray(16384)
                val read = stream.read(buf)
                if (read > 0) String(buf, 0, read, Charsets.UTF_8) else ""
            }
            val arch = Regex("\"architecture\"\\s*:\\s*\"([^\"]+)\"")
                .find(headText)?.groupValues?.getOrNull(1) ?: "WaveNet"

            val cabSpeakerLayout = if (file.length() in 1L..8_000_000L) {
                extractCabSpeakerLayoutFromJson(file.readText(Charsets.UTF_8))
            } else {
                null
            }

            if (arch.equals("SlimmableContainer", ignoreCase = true)) {
                return NamModelProfile(arch, "SLIM", cabSpeakerLayout)
            }

            val isA2 = arch.contains("A2", ignoreCase = true) ||
                headText.contains("\"WaveNetA2\"", ignoreCase = true) ||
                file.name.contains("A2", ignoreCase = true) ||
                file.parentFile?.name?.contains("A2", ignoreCase = true) == true
            val archPrefix = if (isA2) "A2" else "A1"

            val channelsMatch = Regex("\"channels\"\\s*:\\s*(\\d+)").find(headText)
            val channels = channelsMatch?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 16
            val weightSuffix = if (channels >= 14) "FULL" else "LITE"

            NamModelProfile(arch, "$archPrefix • $weightSuffix", cabSpeakerLayout)
        }.getOrDefault(NamModelProfile("WaveNet", "A1 • FULL", null))
    }

    private fun sanitizeSegment(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9._ -]"), "_").trim().ifBlank { "item" }

    private fun resolveDisplayName(uri: Uri): String? {
        return context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
    }

    private fun serializeDspEffects(dsp: DspEffectsState): JSONObject = JSONObject().apply {
        put("chorus", JSONObject().apply {
            put("rateHz", dsp.chorus.rateHz.toDouble())
            put("depth", dsp.chorus.depth.toDouble())
            put("tone", dsp.chorus.tone.toDouble())
            put("mix", dsp.chorus.mix.toDouble())
        })
        put("delay", JSONObject().apply {
            put("timeMs", dsp.delay.timeMs.toDouble())
            put("feedback", dsp.delay.feedback.toDouble())
            put("tone", dsp.delay.tone.toDouble())
            put("mix", dsp.delay.mix.toDouble())
        })
        put("reverb", JSONObject().apply {
            put("decaySec", dsp.reverb.decaySec.toDouble())
            put("tone", dsp.reverb.tone.toDouble())
            put("mix", dsp.reverb.mix.toDouble())
        })
        put("compressor", JSONObject().apply {
            put("thresholdDb", dsp.compressor.thresholdDb.toDouble())
            put("ratio", dsp.compressor.ratio.toDouble())
            put("attackMs", dsp.compressor.attackMs.toDouble())
            put("releaseMs", dsp.compressor.releaseMs.toDouble())
            put("makeupDb", dsp.compressor.makeupDb.toDouble())
            put("kneeDb", dsp.compressor.kneeDb.toDouble())
            put("mix", dsp.compressor.mix.toDouble())
            put("profile", dsp.compressorProfile.name)
        })
        put("whammy", JSONObject().apply {
            put("mode", dsp.whammy.mode.key)
            put("semitones", dsp.whammy.semitones.toDouble())
            put("pedal", dsp.whammy.pedal.toDouble())
            put("dryMix", dsp.whammy.dryMix.toDouble())
        })
        put("octaver", JSONObject().apply {
            put("sub1", dsp.octaver.sub1.toDouble())
            put("sub2", dsp.octaver.sub2.toDouble())
            put("octUp", dsp.octaver.octUp.toDouble())
            put("dry", dsp.octaver.dry.toDouble())
            put("tone", dsp.octaver.tone.toDouble())
        })
    }

    private fun parseDspEffects(
        fxObj: JSONObject?,
        fallback: DspEffectsState = DspEffectsState()
    ): DspEffectsState {
        if (fxObj == null) return fallback
        val ch = fxObj.optJSONObject("chorus")
        val dl = fxObj.optJSONObject("delay")
        val rv = fxObj.optJSONObject("reverb")
        val cp = fxObj.optJSONObject("compressor")
        val wh = fxObj.optJSONObject("whammy")
        val oc = fxObj.optJSONObject("octaver")
        val hasStoredProfile = cp?.has("profile") == true && !cp.isNull("profile")
        val storedProfileName = if (hasStoredProfile) cp?.optString("profile", "") ?: "" else ""
        val resolvedProfile = when {
            cp == null -> fallback.compressorProfile
            !hasStoredProfile -> CompressorProfile.CUSTOM
            else -> CompressorProfile.entries.firstOrNull { it.name == storedProfileName }
                ?: CompressorProfile.MEDIUM
        }
        val storedCompressor = if (cp != null) CompressorParams(
            thresholdDb = cp.optDouble("thresholdDb", fallback.compressor.thresholdDb.toDouble()).toFloat().coerceIn(-40f, 0f),
            ratio = cp.optDouble("ratio", fallback.compressor.ratio.toDouble()).toFloat().coerceIn(1f, 12f),
            attackMs = cp.optDouble("attackMs", fallback.compressor.attackMs.toDouble()).toFloat().coerceIn(0.5f, 30f),
            releaseMs = cp.optDouble("releaseMs", fallback.compressor.releaseMs.toDouble()).toFloat().coerceIn(40f, 300f),
            makeupDb = cp.optDouble("makeupDb", fallback.compressor.makeupDb.toDouble()).toFloat().coerceIn(0f, 18f),
            kneeDb = cp.optDouble("kneeDb", fallback.compressor.kneeDb.toDouble()).toFloat().coerceIn(0f, 12f),
            mix = cp.optDouble("mix", fallback.compressor.mix.toDouble()).toFloat().coerceIn(0f, 1f)
        ) else fallback.compressor
        val effectiveCompressor = if (resolvedProfile != CompressorProfile.CUSTOM) {
            resolvedProfile.preset
        } else {
            storedCompressor
        }
        return DspEffectsState(
            chorus = if (ch != null) ChorusParams(
                rateHz = ch.optDouble("rateHz", fallback.chorus.rateHz.toDouble()).toFloat().coerceIn(0.1f, 5.0f),
                depth = ch.optDouble("depth", fallback.chorus.depth.toDouble()).toFloat().coerceIn(0f, 1f),
                tone = ch.optDouble("tone", fallback.chorus.tone.toDouble()).toFloat().coerceIn(0f, 1f),
                mix = ch.optDouble("mix", fallback.chorus.mix.toDouble()).toFloat().coerceIn(0f, 1f)
            ) else fallback.chorus,
            delay = if (dl != null) DelayParams(
                timeMs = dl.optDouble("timeMs", fallback.delay.timeMs.toDouble()).toFloat().coerceIn(20f, 1200f),
                feedback = dl.optDouble("feedback", fallback.delay.feedback.toDouble()).toFloat().coerceIn(0f, 0.90f),
                tone = dl.optDouble("tone", fallback.delay.tone.toDouble()).toFloat().coerceIn(0f, 1f),
                mix = dl.optDouble("mix", fallback.delay.mix.toDouble()).toFloat().coerceIn(0f, 1f)
            ) else fallback.delay,
            reverb = if (rv != null) ReverbParams(
                decaySec = rv.optDouble("decaySec", fallback.reverb.decaySec.toDouble()).toFloat().coerceIn(0.4f, 6.0f),
                tone = rv.optDouble("tone", fallback.reverb.tone.toDouble()).toFloat().coerceIn(0f, 1f),
                mix = rv.optDouble("mix", fallback.reverb.mix.toDouble()).toFloat().coerceIn(0f, 1f)
            ) else fallback.reverb,
            compressor = effectiveCompressor,
            compressorProfile = resolvedProfile,
            whammy = if (wh != null) WhammyParams(
                mode = WhammyMode.fromKey(wh.optString("mode", fallback.whammy.mode.key)),
                semitones = wh.optDouble("semitones", fallback.whammy.semitones.toDouble()).toFloat().coerceIn(-24f, 24f),
                pedal = wh.optDouble("pedal", fallback.whammy.pedal.toDouble()).toFloat().coerceIn(0f, 1f),
                dryMix = wh.optDouble("dryMix", fallback.whammy.dryMix.toDouble()).toFloat().coerceIn(0f, 1f)
            ) else fallback.whammy,
            octaver = if (oc != null) OctaverParams(
                sub1 = oc.optDouble("sub1", fallback.octaver.sub1.toDouble()).toFloat().coerceIn(0f, 1f),
                sub2 = oc.optDouble("sub2", fallback.octaver.sub2.toDouble()).toFloat().coerceIn(0f, 1f),
                octUp = oc.optDouble("octUp", fallback.octaver.octUp.toDouble()).toFloat().coerceIn(0f, 1f),
                dry = oc.optDouble("dry", fallback.octaver.dry.toDouble()).toFloat().coerceIn(0f, 1f),
                tone = oc.optDouble("tone", fallback.octaver.tone.toDouble()).toFloat().coerceIn(0f, 1f)
            ) else fallback.octaver
        )
    }

    private fun serializeSlot(slot: SlotState): JSONObject = JSONObject().apply {
        put("slotIndex", slot.slotIndex)
        put("title", slot.title)
        put("moduleType", slot.moduleType.name)
        put("bypassState", slot.bypassState.name)
        put("eqEnabled", slot.eqEnabled)
        put("preGainDb", slot.preGainDb.toDouble())
        put("bassDb", slot.bassDb.toDouble())
        put("midDb", slot.midDb.toDouble())
        put("trebleDb", slot.trebleDb.toDouble())
        put("masterLevelDb", slot.masterLevelDb.toDouble())
        put("gateEnabled", slot.gateEnabled)
        put("gateThresholdDb", slot.gateThresholdDb.toDouble())
        put("namModelName", slot.namModelName ?: JSONObject.NULL)
        put("namFilePath", slot.namFilePath ?: JSONObject.NULL)
        put("namModelWeightBadge", slot.namModelWeightBadge ?: JSONObject.NULL)
        put("dspKind", slot.dspKind?.name ?: JSONObject.NULL)
        put("namGroupId", slot.namGroupId ?: JSONObject.NULL)
        put("namGroupTitle", slot.namGroupTitle ?: JSONObject.NULL)
        put("namVariantLabel", slot.namVariantLabel ?: JSONObject.NULL)
        put("slimmableSize", slot.slimmableSize.toDouble())
        put("cabSpeakerLayout", slot.cabSpeakerLayout?.name ?: JSONObject.NULL)
        put("stagePosition", slot.stagePosition?.let { pos ->
            JSONObject().apply {
                put("lane", pos.lane)
                put("col", pos.col)
            }
        } ?: JSONObject.NULL)
        put("dspParams", serializeDspEffects(slot.dspParams))
    }

    private fun parseSlot(s: JSONObject, idx: Int, fallbackDsp: DspEffectsState): SlotState {
        val dspName = s.optString("dspKind").takeIf { it.isNotBlank() && it != "null" }
        val dspKind = dspName?.let { name -> DspEffectKind.entries.firstOrNull { it.name == name } }
        val dspParamsObj = s.optJSONObject("dspParams")
        val resolvedSlotDsp = when {
            dspParamsObj != null -> parseDspEffects(dspParamsObj, DspEffectsState())
            dspKind != null -> fallbackDsp
            else -> DspEffectsState()
        }
        return SlotState(
            slotIndex = idx,
            title = s.optString("title", "Slot ${idx + 1}"),
            moduleType = SlotModuleType.entries.firstOrNull {
                it.name == s.optString("moduleType")
            } ?: if (dspKind != null) SlotModuleType.DSP_EFFECT else SlotModuleType.NONE,
            bypassState = SlotBypassState.entries.firstOrNull {
                it.name == s.optString("bypassState")
            } ?: SlotBypassState.TRUE_BYPASS,
            eqEnabled = s.optBoolean("eqEnabled", true),
            preGainDb = s.optDouble("preGainDb", 0.0).toFloat(),
            bassDb = s.optDouble("bassDb", 0.0).toFloat(),
            midDb = s.optDouble("midDb", 0.0).toFloat(),
            trebleDb = s.optDouble("trebleDb", 0.0).toFloat(),
            masterLevelDb = s.optDouble("masterLevelDb", 0.0).toFloat(),
            gateEnabled = s.optBoolean("gateEnabled", false),
            gateThresholdDb = s.optDouble("gateThresholdDb", -55.0).toFloat(),
            namModelName = s.optString("namModelName").takeIf { it.isNotBlank() && it != "null" },
            namFilePath = s.optString("namFilePath").takeIf { it.isNotBlank() && it != "null" },
            namModelWeightBadge = s.optString("namModelWeightBadge").takeIf { it.isNotBlank() && it != "null" },
            dspKind = dspKind,
            namGroupId = s.optString("namGroupId").takeIf { it.isNotBlank() && it != "null" },
            namGroupTitle = s.optString("namGroupTitle").takeIf { it.isNotBlank() && it != "null" },
            namVariantLabel = s.optString("namVariantLabel").takeIf { it.isNotBlank() && it != "null" },
            slimmableSize = s.optDouble("slimmableSize", 1.0).toFloat(),
            cabSpeakerLayout = CabSpeakerLayout.fromName(s.optString("cabSpeakerLayout", "").takeIf { it.isNotBlank() && it != "null" }),
            stagePosition = s.optJSONObject("stagePosition")?.let { pos ->
                StageCellCoord(
                    lane = pos.optInt("lane", -1),
                    col = pos.optInt("col", -1)
                ).takeIf { it.lane in 0..2 && it.col >= 0 }
            },
            dspParams = resolvedSlotDsp
        )
    }

    private fun serializeScene(scene: RigScene): JSONObject = JSONObject().apply {
        put("id", scene.id)
        put("name", scene.name)
        put("addAnchor", serializeStageCoord(scene.addAnchor))
        put("masterIo", JSONObject().apply {
            put("inputGainDb", scene.masterIo.inputGainDb.toDouble())
            put("outputGainDb", scene.masterIo.outputGainDb.toDouble())
            put("inputEqEnabled", scene.masterIo.inputEqEnabled)
            put("lowDb", scene.masterIo.lowDb.toDouble())
            put("midDb", scene.masterIo.midDb.toDouble())
            put("highDb", scene.masterIo.highDb.toDouble())
            put("inputGateEnabled", scene.masterIo.inputGateEnabled)
            put("inputGateThresholdDb", scene.masterIo.inputGateThresholdDb.toDouble())
        })
        put("routingOrder", JSONArray(scene.routingOrder))
        put("slots", JSONArray().apply {
            scene.slots.forEach { slot -> put(serializeSlot(slot)) }
        })
        put("chainNodes", JSONArray().apply {
            scene.chainNodes.forEach { node ->
                put(JSONObject().apply {
                    put("id", node.id)
                    put("namSlotIndex", node.namSlotIndex ?: JSONObject.NULL)
                    put("dspKind", node.dspKind?.name ?: JSONObject.NULL)
                    put("dspEnabled", node.dspEnabled)
                })
            }
        })
        put("dspEffects", serializeDspEffects(scene.dspEffects))
        put("activeSubScene", scene.activeSubScene)
        val subScenesObj = JSONObject()
        scene.getEffectiveSubScenes().forEach { (k, sub) ->
            val subObj = JSONObject().apply {
                put("id", sub.id)
                val sArr = JSONArray()
                sub.slots.forEach { s -> sArr.put(serializeSlot(s)) }
                put("slots", sArr)
                val oArr = JSONArray()
                sub.routingOrder.forEach { oArr.put(it) }
                put("routingOrder", oArr)
                put("addAnchor", serializeStageCoord(sub.addAnchor))
            }
            subScenesObj.put(k, subObj)
        }
        put("subScenes", subScenesObj)
    }

    private fun parseScene(obj: JSONObject): RigScene {
        val io = obj.optJSONObject("masterIo")
        val masterIo = if (io != null) {
            MasterIoState(
                inputGainDb = io.optDouble("inputGainDb", 0.0).toFloat(),
                outputGainDb = io.optDouble("outputGainDb", 0.0).toFloat(),
                inputEqEnabled = io.optBoolean("inputEqEnabled", true),
                lowDb = io.optDouble("lowDb", 0.0).toFloat(),
                midDb = io.optDouble("midDb", 0.0).toFloat(),
                highDb = io.optDouble("highDb", 0.0).toFloat(),
                inputGateEnabled = io.optBoolean("inputGateEnabled", false),
                inputGateThresholdDb = io.optDouble("inputGateThresholdDb", -55.0).toFloat()
            )
        } else MasterIoState()

        val dspEffects = parseDspEffects(obj.optJSONObject("dspEffects"))

        val slotsArr = obj.optJSONArray("slots")
        val slots = if (slotsArr != null) {
            List(slotsArr.length()) { idx -> parseSlot(slotsArr.getJSONObject(idx), idx, dspEffects) }
        } else emptyList()

        val orderArr = obj.optJSONArray("routingOrder")
        val order = if (orderArr != null && orderArr.length() == slots.size) {
            List(slots.size) { orderArr.optInt(it, it).coerceIn(0, (slots.size - 1).coerceAtLeast(0)) }
        } else slots.indices.toList()

        val chainArr = obj.optJSONArray("chainNodes")
        val parsedChain = if (chainArr != null && chainArr.length() > 0) {
            List(chainArr.length()) { idx ->
                val c = chainArr.getJSONObject(idx)
                val slotIdx = if (c.isNull("namSlotIndex")) null else c.optInt("namSlotIndex", -1).takeIf { it >= 0 }
                val dspName = c.optString("dspKind").takeIf { it.isNotBlank() && it != "null" }
                val dspKind = dspName?.let { name -> DspEffectKind.entries.firstOrNull { it.name == name } }
                ChainNode(
                    id = c.optString("id", slotIdx?.let { "slot_$it" } ?: "dsp_${dspKind?.name ?: idx}"),
                    namSlotIndex = slotIdx,
                    dspKind = dspKind,
                    dspEnabled = c.optBoolean("dspEnabled", true)
                )
            }.filter { it.namSlotIndex != null || it.dspKind != null }
        } else {
            order.map { idx -> ChainNode(id = "slot_$idx", namSlotIndex = idx) }
        }

        val activeSubScene = obj.optString("activeSubScene", "A")
        val subScenesMap = mutableMapOf<String, SubSceneState>()
        val subScenesObj = obj.optJSONObject("subScenes")
        if (subScenesObj != null) {
            listOf("A", "B", "C").forEach { subId ->
                val sObj = subScenesObj.optJSONObject(subId)
                if (sObj != null) {
                    val sArr = sObj.optJSONArray("slots")
                    val subSlots = if (sArr != null) {
                        List(sArr.length()) { idx -> parseSlot(sArr.getJSONObject(idx), idx, dspEffects) }
                    } else emptyList()
                    val oArr = sObj.optJSONArray("routingOrder")
                    val subOrder = if (oArr != null && oArr.length() == subSlots.size) {
                        List(subSlots.size) { oArr.optInt(it, it).coerceIn(0, (subSlots.size - 1).coerceAtLeast(0)) }
                    } else subSlots.indices.toList()
                    subScenesMap[subId] = SubSceneState(
                        id = subId,
                        routingOrder = subOrder,
                        slots = subSlots,
                        chainNodes = parsedChain,
                        addAnchor = parseStageCoord(sObj, "addAnchor")
                    )
                }
            }
        }

        return RigScene(
            id = obj.optString("id", UUID.randomUUID().toString()),
            name = obj.optString("name", "Cena"),
            masterIo = masterIo,
            routingOrder = order,
            slots = slots,
            chainNodes = parsedChain,
            dspEffects = dspEffects,
            activeSubScene = activeSubScene,
            subScenes = subScenesMap,
            addAnchor = parseStageCoord(obj, "addAnchor")
        )
    }

    private fun serializeStageCoord(coord: StageCellCoord?): Any =
        coord?.let {
            JSONObject().apply {
                put("lane", it.lane)
                put("col", it.col)
            }
        } ?: JSONObject.NULL

    private fun parseStageCoord(obj: JSONObject?, key: String): StageCellCoord? =
        obj?.optJSONObject(key)?.let { coord ->
            StageCellCoord(
                lane = coord.optInt("lane", -1),
                col = coord.optInt("col", -1)
            ).takeIf { it.lane in 0..2 && it.col >= 0 }
        }
}
