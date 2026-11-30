package com.tone3000.nam.data

import com.tone3000.nam.model.NamAssetGroup
import com.tone3000.nam.model.NamAssetItem
import java.util.Locale

/**
 * Universal generic grouping for .nam packs without hardcoding specific amp/pedal names:
 * - Layer A: Explicit origin groupId / groupTitle from .zip or directory/subdirectory.
 * - Layer B: Common prefix before last '-', '_' or '#' (>= 4 chars, 2+ loose files in same category).
 * - Natural Sort: Compares embedded integer/decimal numbers by numeric value (e.g. 2 < 2.5 < 10, #02 < #10).
 */
object NamGrouping {

    private val TOKEN_REGEX = Regex("(\\d+(?:\\.\\d+)?)|(\\D+)")
    private val LAST_SEP_REGEX = Regex("^(.*?)\\s*[-_#]\\s*([^\\-_#]+)$")

    fun naturalCompare(a: String, b: String): Int {
        val tokensA = TOKEN_REGEX.findAll(a).map { it.value }.toList()
        val tokensB = TOKEN_REGEX.findAll(b).map { it.value }.toList()
        val limit = minOf(tokensA.size, tokensB.size)

        for (i in 0 until limit) {
            val ta = tokensA[i]
            val tb = tokensB[i]
            val numA = ta.toDoubleOrNull()
            val numB = tb.toDoubleOrNull()
            val cmp = if (numA != null && numB != null) {
                numA.compareTo(numB)
            } else {
                ta.lowercase(Locale.ROOT).compareTo(tb.lowercase(Locale.ROOT))
            }
            if (cmp != 0) return cmp
        }
        return tokensA.size.compareTo(tokensB.size)
    }

    fun deriveShortVariantLabel(fullName: String, groupTitle: String): String {
        val cleanName = fullName.removeSuffix(".nam").trim()
        val cleanGroup = groupTitle.trim()
        if (cleanGroup.isNotEmpty() && cleanName.startsWith(cleanGroup, ignoreCase = true)) {
            val remainder = cleanName.substring(cleanGroup.length)
                .trimStart(' ', '-', '_', '#', '.', ':')
                .trim()
            if (remainder.isNotEmpty()) return remainder
        }
        return cleanName
    }

    fun buildGroups(items: List<NamAssetItem>): List<NamAssetGroup> {
        if (items.isEmpty()) return emptyList()

        val result = mutableListOf<NamAssetGroup>()
        val explicitGrouped = mutableMapOf<String, MutableList<NamAssetItem>>()
        val looseItems = mutableListOf<NamAssetItem>()

        for (item in items) {
            if (!item.groupId.isNullOrBlank()) {
                explicitGrouped.getOrPut(item.groupId) { mutableListOf() }.add(item)
            } else {
                looseItems.add(item)
            }
        }

        // Layer A: Explicit .zip / directory groups
        for ((groupId, members) in explicitGrouped) {
            val title = members.firstNotNullOfOrNull { it.groupTitle?.takeIf { t -> t.isNotBlank() } }
                ?: members.first().name
            val sortedVariants = members.map { m ->
                val label = m.variantLabel.takeIf { it.isNotBlank() && it != m.name }
                    ?: deriveShortVariantLabel(m.name, title)
                m.copy(groupId = groupId, groupTitle = title, variantLabel = label)
            }.sortedWith { a, b -> naturalCompare(a.variantLabel, b.variantLabel) }

            result.add(
                NamAssetGroup(
                    groupId = groupId,
                    title = title,
                    category = sortedVariants.first().category,
                    variants = sortedVariants
                )
            )
        }

        // Layer B: Common prefix grouping for loose files within the same category
        val looseByCategory = looseItems.groupBy { it.category }
        for ((category, catItems) in looseByCategory) {
            val prefixBuckets = mutableMapOf<String, MutableList<Pair<NamAssetItem, Pair<String, String>>>>()
            val ungrouped = mutableListOf<NamAssetItem>()

            for (item in catItems) {
                val clean = item.name.removeSuffix(".nam").trim()
                val match = LAST_SEP_REGEX.matchEntire(clean)
                if (match != null) {
                    val prefix = match.groupValues[1].trim()
                    val suffix = match.groupValues[2].trim()
                    if (prefix.length >= 4 && suffix.isNotEmpty()) {
                        val key = prefix.lowercase(Locale.ROOT)
                        prefixBuckets.getOrPut(key) { mutableListOf() }
                            .add(item to (prefix to suffix))
                    } else {
                        ungrouped.add(item)
                    }
                } else {
                    ungrouped.add(item)
                }
            }

            for ((prefixKey, bucket) in prefixBuckets) {
                if (bucket.size >= 2) {
                    val groupId = "auto:${category.name}:$prefixKey"
                    val title = bucket.first().second.first
                    val sortedVariants = bucket.map { (item, pair) ->
                        item.copy(groupId = groupId, groupTitle = title, variantLabel = pair.second)
                    }.sortedWith { a, b -> naturalCompare(a.variantLabel, b.variantLabel) }

                    result.add(
                        NamAssetGroup(
                            groupId = groupId,
                            title = title,
                            category = category,
                            variants = sortedVariants
                        )
                    )
                } else {
                    ungrouped.add(bucket.first().first)
                }
            }

            for (single in ungrouped) {
                result.add(
                    NamAssetGroup(
                        groupId = "single:${single.id}",
                        title = single.name,
                        category = single.category,
                        variants = listOf(single.copy(variantLabel = single.name))
                    )
                )
            }
        }

        return result.sortedWith { a, b -> naturalCompare(a.title, b.title) }
    }

    fun resolveSiblingVariants(
        allItems: List<NamAssetItem>,
        currentFilePath: String?,
        currentGroupId: String?
    ): List<NamAssetItem> {
        if (allItems.isEmpty()) return emptyList()
        val groups = buildGroups(allItems)
        val matchedGroup = groups.firstOrNull { group ->
            (!currentGroupId.isNullOrBlank() && group.groupId == currentGroupId) ||
                (!currentFilePath.isNullOrBlank() && group.variants.any { it.filePath == currentFilePath })
        }
        return matchedGroup?.variants ?: emptyList()
    }

    /**
     * Extracts generic filter chips from variant labels (e.g. Clean, Crunch, Lead, Bright, Ch1, Ch2)
     * by picking non-numeric tokens that appear in >= 2 variants and < 90% of the pack.
     */
    fun extractFilterTags(variants: List<NamAssetItem>, maxTags: Int = 8): List<String> {
        if (variants.size < 4) return emptyList()
        val stopWords = setOf(
            "nam", "the", "and", "with", "for", "from", "amp", "cab", "pedal",
            "pack", "full", "capture", "captures", "tone", "level", "vol", "gain"
        )
        val tokenCounts = mutableMapOf<String, Int>()
        val displayForm = mutableMapOf<String, String>()
        val sepRegex = Regex("[^a-zA-Z0-9]+")

        for (v in variants) {
            val seenInItem = mutableSetOf<String>()
            val tokens = v.variantLabel.split(sepRegex).filter { it.length >= 2 }
            for (raw in tokens) {
                if (raw.all { it.isDigit() }) continue
                val key = raw.lowercase()
                if (key in stopWords) continue
                if (seenInItem.add(key)) {
                    tokenCounts[key] = (tokenCounts[key] ?: 0) + 1
                    if (!displayForm.containsKey(key)) {
                        displayForm[key] = raw.replaceFirstChar { it.uppercase() }
                    }
                }
            }
        }

        val maxAllowed = (variants.size * 0.90).toInt().coerceAtLeast(2)
        return tokenCounts.entries
            .filter { it.value in 2..maxAllowed }
            .sortedByDescending { it.value }
            .take(maxTags)
            .mapNotNull { displayForm[it.key] }
    }
}
