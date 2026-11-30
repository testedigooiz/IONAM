package com.tone3000.nam.data

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.OpenableColumns
import com.tone3000.nam.model.ChainNode
import com.tone3000.nam.model.ChorusParams
import com.tone3000.nam.model.GearType
import com.tone3000.nam.model.CompressorParams
import com.tone3000.nam.model.CompressorProfile
import com.tone3000.nam.model.DelayParams
import com.tone3000.nam.model.DspEffectKind
import com.tone3000.nam.model.DspEffectsState
import com.tone3000.nam.model.MAX_CHAIN_SLOTS
import com.tone3000.nam.model.MasterIoState
import com.tone3000.nam.model.NamAssetItem
import com.tone3000.nam.model.NamCategory
import com.tone3000.nam.model.ReverbParams
import com.tone3000.nam.model.RigScene
import com.tone3000.nam.model.SlotBypassState
import com.tone3000.nam.model.SlotModuleType
import com.tone3000.nam.model.SlotState
import com.tone3000.nam.model.SubSceneState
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
                    gearType = GearType.fromName(obj.optString("gearType", "").takeIf { it.isNotBlank() && it != "null" })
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
        gearType: GearType = GearType.UNKNOWN
    ): List<NamAssetItem> {
        val displayName = resolveDisplayName(uri) ?: "imported_${System.currentTimeMillis()}.nam"
        val resolvedCat = if (targetCategory.isAssignable) targetCategory else NamCategory.IMPORTADOS

        return if (displayName.endsWith(".zip", ignoreCase = true)) {
            importZipStream(uri, displayName, resolvedCat, gearType)
        } else {
            val single = importSingleNamStream(uri, displayName, resolvedCat, null, null, gearType)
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
        gearType: GearType = GearType.UNKNOWN
    ): List<NamAssetItem> {
        val resolvedCat = if (targetCategory.isAssignable) targetCategory else NamCategory.IMPORTADOS
        val rootDocId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull()
            ?: return emptyList()
        val rootFolderName = rootDocId.substringAfterLast('/').substringAfterLast(':').ifBlank { "Pasta" }
        val imported = mutableListOf<NamAssetItem>()
        traverseTreeDocument(treeUri, rootDocId, rootFolderName, resolvedCat, imported, gearType)
        return imported
    }

    private fun traverseTreeDocument(
        treeUri: Uri,
        parentDocId: String,
        folderTitle: String,
        category: NamCategory,
        out: MutableList<NamAssetItem>,
        gearType: GearType = GearType.UNKNOWN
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
                    traverseTreeDocument(treeUri, docId, name, category, out)
                } else if (name.endsWith(".zip", ignoreCase = true)) {
                    out.addAll(importZipStream(childUri, name, category))
                } else if (name.endsWith(".nam", ignoreCase = true)) {
                    val safeFolder = sanitizeSegment(folderTitle)
                    val groupId = "dir:${category.name}:$safeFolder"
                    importSingleNamStream(childUri, name, category, groupId, folderTitle)?.let {
                        out.add(it)
                    }
                }
            }
        }
    }

    private fun importZipStream(
        uri: Uri,
        zipDisplayName: String,
        category: NamCategory,
        gearType: GearType = GearType.UNKNOWN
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
                            results.add(
                                NamAssetItem(
                                    name = cleanTitle,
                                    category = category,
                                    filePath = destFile.absolutePath,
                                    architecture = profile.architecture,
                                    modelWeightBadge = profile.weightBadge,
                                    groupId = groupId,
                                    groupTitle = zipTitle,
                                    variantLabel = NamGrouping.deriveShortVariantLabel(cleanTitle, zipTitle),
                                    gearType = gearType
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
        gearType: GearType = GearType.UNKNOWN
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
            NamAssetItem(
                name = cleanName,
                category = category,
                filePath = destFile.absolutePath,
                architecture = profile.architecture,
                modelWeightBadge = profile.weightBadge,
                groupId = groupId,
                groupTitle = groupTitle,
                variantLabel = variant,
                gearType = gearType
            )
        }.getOrNull()
    }

    data class NamModelProfile(
        val architecture: String,
        val weightBadge: String
    )

    fun detectModelProfileFromFile(file: File): NamModelProfile {
        return runCatching {
            val headText = file.inputStream().use { stream ->
                val buf = ByteArray(16384)
                val read = stream.read(buf)
                if (read > 0) String(buf, 0, read, Charsets.UTF_8) else ""
            }
            val arch = Regex("\"architecture\"\\s*:\\s*\"([^\"]+)\"")
                .find(headText)?.groupValues?.getOrNull(1) ?: "WaveNet"

            if (arch.equals("SlimmableContainer", ignoreCase = true)) {
                return NamModelProfile(arch, "SLIM")
            }

            val isA2 = arch.contains("A2", ignoreCase = true) ||
                headText.contains("\"WaveNetA2\"", ignoreCase = true) ||
                file.name.contains("A2", ignoreCase = true) ||
                file.parentFile?.name?.contains("A2", ignoreCase = true) == true
            val archPrefix = if (isA2) "A2" else "A1"

            val channelsMatch = Regex("\"channels\"\\s*:\\s*(\\d+)").find(headText)
            val channels = channelsMatch?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 16
            val weightSuffix = if (channels >= 14) "FULL" else "LITE"

            NamModelProfile(arch, "$archPrefix • $weightSuffix")
        }.getOrDefault(NamModelProfile("WaveNet", "A1 • FULL"))
    }

    private fun sanitizeSegment(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9._ -]"), "_").trim().ifBlank { "item" }

    private fun resolveDisplayName(uri: Uri): String? {
        return context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }
    }

    private fun serializeScene(scene: RigScene): JSONObject = JSONObject().apply {
        put("id", scene.id)
        put("name", scene.name)
        put("masterIo", JSONObject().apply {
            put("inputGainDb", scene.masterIo.inputGainDb.toDouble())
            put("outputGainDb", scene.masterIo.outputGainDb.toDouble())
            put("inputEqEnabled", scene.masterIo.inputEqEnabled)
            put("lowDb", scene.masterIo.lowDb.toDouble())
            put("midDb", scene.masterIo.midDb.toDouble())
            put("highDb", scene.masterIo.highDb.toDouble())
        })
        put("routingOrder", JSONArray(scene.routingOrder))
        put("slots", JSONArray().apply {
            scene.slots.forEach { slot ->
                put(JSONObject().apply {
                    put("slotIndex", slot.slotIndex)
                    put("title", slot.title)
                    put("moduleType", slot.moduleType.name)
                    put("bypassState", slot.bypassState.name)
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
                })
            }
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
        put("dspEffects", JSONObject().apply {
            put("chorus", JSONObject().apply {
                put("rateHz", scene.dspEffects.chorus.rateHz.toDouble())
                put("depth", scene.dspEffects.chorus.depth.toDouble())
                put("tone", scene.dspEffects.chorus.tone.toDouble())
                put("mix", scene.dspEffects.chorus.mix.toDouble())
            })
            put("delay", JSONObject().apply {
                put("timeMs", scene.dspEffects.delay.timeMs.toDouble())
                put("feedback", scene.dspEffects.delay.feedback.toDouble())
                put("tone", scene.dspEffects.delay.tone.toDouble())
                put("mix", scene.dspEffects.delay.mix.toDouble())
            })
            put("reverb", JSONObject().apply {
                put("decaySec", scene.dspEffects.reverb.decaySec.toDouble())
                put("tone", scene.dspEffects.reverb.tone.toDouble())
                put("mix", scene.dspEffects.reverb.mix.toDouble())
            })
            put("compressor", JSONObject().apply {
                put("thresholdDb", scene.dspEffects.compressor.thresholdDb.toDouble())
                put("ratio", scene.dspEffects.compressor.ratio.toDouble())
                put("attackMs", scene.dspEffects.compressor.attackMs.toDouble())
                put("releaseMs", scene.dspEffects.compressor.releaseMs.toDouble())
                put("makeupDb", scene.dspEffects.compressor.makeupDb.toDouble())
                put("kneeDb", scene.dspEffects.compressor.kneeDb.toDouble())
                put("mix", scene.dspEffects.compressor.mix.toDouble())
                put("profile", scene.dspEffects.compressorProfile.name)
            })
        })
        put("activeSubScene", scene.activeSubScene)
        val subScenesObj = JSONObject()
        scene.getEffectiveSubScenes().forEach { (k, sub) ->
            val subObj = JSONObject().apply {
                put("id", sub.id)
                val sArr = JSONArray()
                sub.slots.forEach { s ->
                    sArr.put(JSONObject().apply {
                        put("slotIndex", s.slotIndex)
                        put("title", s.title)
                        put("moduleType", s.moduleType.name)
                        put("bypassState", s.bypassState.name)
                        put("preGainDb", s.preGainDb.toDouble())
                        put("bassDb", s.bassDb.toDouble())
                        put("midDb", s.midDb.toDouble())
                        put("trebleDb", s.trebleDb.toDouble())
                        put("masterLevelDb", s.masterLevelDb.toDouble())
                        put("gateEnabled", s.gateEnabled)
                        put("gateThresholdDb", s.gateThresholdDb.toDouble())
                        put("namModelName", s.namModelName ?: JSONObject.NULL)
                        put("namFilePath", s.namFilePath ?: JSONObject.NULL)
                        put("namModelWeightBadge", s.namModelWeightBadge ?: JSONObject.NULL)
                        put("dspKind", s.dspKind?.name ?: JSONObject.NULL)
                        put("namGroupId", s.namGroupId ?: JSONObject.NULL)
                        put("namGroupTitle", s.namGroupTitle ?: JSONObject.NULL)
                        put("namVariantLabel", s.namVariantLabel ?: JSONObject.NULL)
                        put("slimmableSize", s.slimmableSize.toDouble())
                    })
                }
                put("slots", sArr)
                val oArr = JSONArray()
                sub.routingOrder.forEach { oArr.put(it) }
                put("routingOrder", oArr)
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
                highDb = io.optDouble("highDb", 0.0).toFloat()
            )
        } else MasterIoState()

        val orderArr = obj.optJSONArray("routingOrder")
        val order = if (orderArr != null && orderArr.length() == MAX_CHAIN_SLOTS) {
            List(MAX_CHAIN_SLOTS) { orderArr.optInt(it, it) }
        } else (0 until MAX_CHAIN_SLOTS).toList()

        val slotsArr = obj.optJSONArray("slots")
        val slots = List(MAX_CHAIN_SLOTS) { idx ->
            if (slotsArr != null && idx < slotsArr.length()) {
                val s = slotsArr.getJSONObject(idx)
                val dspName = s.optString("dspKind").takeIf { it.isNotBlank() && it != "null" }
                val dspKind = dspName?.let { name -> DspEffectKind.entries.firstOrNull { it.name == name } }
                SlotState(
                    slotIndex = s.optInt("slotIndex", idx),
                    title = s.optString("title", "Slot ${idx + 1}"),
                    moduleType = SlotModuleType.entries.firstOrNull {
                        it.name == s.optString("moduleType")
                    } ?: if (dspKind != null) SlotModuleType.DSP_EFFECT else SlotModuleType.NONE,
                    bypassState = SlotBypassState.entries.firstOrNull {
                        it.name == s.optString("bypassState")
                    } ?: SlotBypassState.TRUE_BYPASS,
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
                    slimmableSize = s.optDouble("slimmableSize", 1.0).toFloat()
                )
            } else SlotState(slotIndex = idx, moduleType = SlotModuleType.NONE)
        }

        val chainArr = obj.optJSONArray("chainNodes")
        val parsedChain = if (chainArr != null && chainArr.length() >= MAX_CHAIN_SLOTS) {
            List(chainArr.length()) { idx ->
                val c = chainArr.getJSONObject(idx)
                val slotIdx = if (c.isNull("namSlotIndex")) null else c.optInt("namSlotIndex", -1).takeIf { it in 0 until MAX_CHAIN_SLOTS }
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

        val fxObj = obj.optJSONObject("dspEffects")
        val dspEffects = if (fxObj != null) {
            val ch = fxObj.optJSONObject("chorus")
            val dl = fxObj.optJSONObject("delay")
            val rv = fxObj.optJSONObject("reverb")
            val cp = fxObj.optJSONObject("compressor")
            // A saved scene from before profiles existed has custom values;
            // treat it as CUSTOM instead of silently forcing MEDIUM values.
            val hasStoredProfile = cp?.has("profile") == true &&
                !cp.isNull("profile")
            val storedProfileName = if (hasStoredProfile) cp?.optString("profile", "") ?: "" else ""
            val resolvedProfile = when {
                cp == null -> CompressorProfile.MEDIUM
                !hasStoredProfile -> CompressorProfile.CUSTOM
                else -> CompressorProfile.entries.firstOrNull { it.name == storedProfileName }
                    ?: CompressorProfile.MEDIUM
            }
            val storedCompressor = if (cp != null) CompressorParams(
                thresholdDb = cp.optDouble("thresholdDb", -18.0).toFloat().coerceIn(-40f, 0f),
                ratio = cp.optDouble("ratio", 4.0).toFloat().coerceIn(1f, 12f),
                attackMs = cp.optDouble("attackMs", 3.0).toFloat().coerceIn(0.5f, 30f),
                releaseMs = cp.optDouble("releaseMs", 120.0).toFloat().coerceIn(40f, 300f),
                makeupDb = cp.optDouble("makeupDb", 4.0).toFloat().coerceIn(0f, 18f),
                kneeDb = cp.optDouble("kneeDb", 6.0).toFloat().coerceIn(0f, 12f),
                mix = cp.optDouble("mix", 1.0).toFloat().coerceIn(0f, 1f)
            ) else CompressorParams()
            // A named profile always wins: the chip and the knobs must agree.
            val effectiveCompressor = if (resolvedProfile != CompressorProfile.CUSTOM) {
                resolvedProfile.preset
            } else {
                storedCompressor
            }
            DspEffectsState(
                chorus = if (ch != null) ChorusParams(
                    rateHz = ch.optDouble("rateHz", 0.8).toFloat().coerceIn(0.2f, 5.0f),
                    depth = ch.optDouble("depth", 0.35).toFloat().coerceIn(0f, 1f),
                    tone = ch.optDouble("tone", 0.60).toFloat().coerceIn(0f, 1f),
                    mix = ch.optDouble("mix", 0.30).toFloat().coerceIn(0f, 1f)
                ) else ChorusParams(),
                delay = if (dl != null) DelayParams(
                    timeMs = dl.optDouble("timeMs", 360.0).toFloat().coerceIn(20f, 1200f),
                    feedback = dl.optDouble("feedback", 0.35).toFloat().coerceIn(0f, 0.90f),
                    tone = dl.optDouble("tone", 0.50).toFloat().coerceIn(0f, 1f),
                    mix = dl.optDouble("mix", 0.25).toFloat().coerceIn(0f, 1f)
                ) else DelayParams(),
                reverb = if (rv != null) ReverbParams(
                    decaySec = rv.optDouble("decaySec", 1.6).toFloat().coerceIn(0.5f, 6.0f),
                    tone = rv.optDouble("tone", 0.55).toFloat().coerceIn(0f, 1f),
                    mix = rv.optDouble("mix", 0.20).toFloat().coerceIn(0f, 1f)
                ) else ReverbParams(),
                compressor = effectiveCompressor,
                compressorProfile = resolvedProfile
            )
        } else DspEffectsState()

        val activeSubScene = obj.optString("activeSubScene", "A")
        val subScenesMap = mutableMapOf<String, SubSceneState>()
        val subScenesObj = obj.optJSONObject("subScenes")
        if (subScenesObj != null) {
            listOf("A", "B", "C").forEach { subId ->
                val sObj = subScenesObj.optJSONObject(subId)
                if (sObj != null) {
                    val sArr = sObj.optJSONArray("slots")
                    val subSlots = List(MAX_CHAIN_SLOTS) { idx ->
                        if (sArr != null && idx < sArr.length()) {
                            val s = sArr.getJSONObject(idx)
                            val dspName = s.optString("dspKind").takeIf { it.isNotBlank() && it != "null" }
                            val dspKind = dspName?.let { name -> DspEffectKind.entries.firstOrNull { it.name == name } }
                            SlotState(
                                slotIndex = s.optInt("slotIndex", idx),
                                title = s.optString("title", "Slot ${idx + 1}"),
                                moduleType = SlotModuleType.entries.firstOrNull { it.name == s.optString("moduleType") }
                                    ?: if (dspKind != null) SlotModuleType.DSP_EFFECT else SlotModuleType.NONE,
                                bypassState = SlotBypassState.entries.firstOrNull { it.name == s.optString("bypassState") }
                                    ?: SlotBypassState.TRUE_BYPASS,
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
                                slimmableSize = s.optDouble("slimmableSize", 1.0).toFloat()
                            )
                        } else SlotState(slotIndex = idx, moduleType = SlotModuleType.NONE)
                    }
                    val oArr = sObj.optJSONArray("routingOrder")
                    val subOrder = if (oArr != null && oArr.length() == MAX_CHAIN_SLOTS) {
                        List(MAX_CHAIN_SLOTS) { oArr.optInt(it, it) }
                    } else order
                    subScenesMap[subId] = SubSceneState(
                        id = subId,
                        routingOrder = subOrder,
                        slots = subSlots,
                        chainNodes = parsedChain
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
            subScenes = subScenesMap
        )
    }
}
