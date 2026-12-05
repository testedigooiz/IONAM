import { NamAssetGroup, NamAssetItem, NamCategory } from '../model/rigModels';

const TOKEN_REGEX = /(\d+(?:\.\d+)?)|(\D+)/g;
const LAST_SEP_REGEX = /^(.*?)\s*[-_#]\s*([^\-_#]+)$/;

export function naturalCompare(a: string, b: string): number {
  const tokensA = a.match(TOKEN_REGEX) ?? [];
  const tokensB = b.match(TOKEN_REGEX) ?? [];
  const limit = Math.min(tokensA.length, tokensB.length);

  for (let i = 0; i < limit; i++) {
    const ta = tokensA[i];
    const tb = tokensB[i];
    const numA = Number(ta);
    const numB = Number(tb);
    const isNumA = ta.trim() !== '' && !Number.isNaN(numA) && /^\d+(\.\d+)?$/.test(ta);
    const isNumB = tb.trim() !== '' && !Number.isNaN(numB) && /^\d+(\.\d+)?$/.test(tb);

    let cmp = 0;
    if (isNumA && isNumB) {
      cmp = numA - numB;
    } else {
      cmp = ta.toLowerCase().localeCompare(tb.toLowerCase());
    }
    if (cmp !== 0) return cmp;
  }
  return tokensA.length - tokensB.length;
}

export function deriveShortVariantLabel(fullName: string, groupTitle: string): string {
  const cleanName = fullName.replace(/\.nam$/i, '').trim();
  const cleanGroup = groupTitle.trim();
  if (cleanGroup.length > 0 && cleanName.toLowerCase().startsWith(cleanGroup.toLowerCase())) {
    const remainder = cleanName
      .slice(cleanGroup.length)
      .replace(/^[\s\-_#.:]+/, '')
      .trim();
    if (remainder.length > 0) return remainder;
  }
  return cleanName;
}

export function buildGroups(items: NamAssetItem[]): NamAssetGroup[] {
  if (items.length === 0) return [];

  const result: NamAssetGroup[] = [];
  const explicitGrouped = new Map<string, NamAssetItem[]>();
  const looseItems: NamAssetItem[] = [];

  for (const item of items) {
    if (item.groupId && item.groupId.trim().length > 0) {
      const list = explicitGrouped.get(item.groupId) ?? [];
      list.push(item);
      explicitGrouped.set(item.groupId, list);
    } else {
      looseItems.push(item);
    }
  }

  for (const [groupId, members] of explicitGrouped.entries()) {
    const title = members.find((m) => m.groupTitle && m.groupTitle.trim().length > 0)?.groupTitle ?? members[0].name;
    const sortedVariants = members
      .map((m) => {
        const label =
          m.variantLabel && m.variantLabel.trim().length > 0 && m.variantLabel !== m.name
            ? m.variantLabel
            : deriveShortVariantLabel(m.name, title);
        return { ...m, groupId, groupTitle: title, variantLabel: label };
      })
      .sort((a, b) => naturalCompare(a.variantLabel, b.variantLabel));

    result.push({
      groupId,
      title,
      category: sortedVariants[0].category,
      variants: sortedVariants,
    });
  }

  const looseByCategory = new Map<NamCategory, NamAssetItem[]>();
  for (const item of looseItems) {
    const arr = looseByCategory.get(item.category) ?? [];
    arr.push(item);
    looseByCategory.set(item.category, arr);
  }

  for (const [category, catItems] of looseByCategory.entries()) {
    const prefixBuckets = new Map<string, Array<{ item: NamAssetItem; prefix: string; suffix: string }>>();
    const ungrouped: NamAssetItem[] = [];

    for (const item of catItems) {
      const clean = item.name.replace(/\.nam$/i, '').trim();
      const match = clean.match(LAST_SEP_REGEX);
      if (match) {
        const prefix = match[1].trim();
        const suffix = match[2].trim();
        if (prefix.length >= 4 && suffix.length > 0) {
          const key = prefix.toLowerCase();
          const bucket = prefixBuckets.get(key) ?? [];
          bucket.push({ item, prefix, suffix });
          prefixBuckets.set(key, bucket);
        } else {
          ungrouped.push(item);
        }
      } else {
        ungrouped.push(item);
      }
    }

    for (const [prefixKey, bucket] of prefixBuckets.entries()) {
      if (bucket.length >= 2) {
        const groupId = `auto:${category}:${prefixKey}`;
        const title = bucket[0].prefix;
        const sortedVariants = bucket
          .map(({ item, suffix }) => ({
            ...item,
            groupId,
            groupTitle: title,
            variantLabel: suffix,
          }))
          .sort((a, b) => naturalCompare(a.variantLabel, b.variantLabel));

        result.push({
          groupId,
          title,
          category,
          variants: sortedVariants,
        });
      } else {
        ungrouped.push(bucket[0].item);
      }
    }

    for (const single of ungrouped) {
      result.push({
        groupId: `single:${single.id}`,
        title: single.name,
        category: single.category,
        variants: [{ ...single, variantLabel: single.name }],
      });
    }
  }

  return result.sort((a, b) => naturalCompare(a.title, b.title));
}

export function resolveSiblingVariants(
  allItems: NamAssetItem[],
  currentFilePath: string | null,
  currentGroupId: string | null
): NamAssetItem[] {
  if (allItems.length === 0) return [];
  const groups = buildGroups(allItems);
  const matched = groups.find(
    (g) =>
      (currentGroupId && g.groupId === currentGroupId) ||
      (currentFilePath && g.variants.some((v) => v.filePath === currentFilePath))
  );
  return matched?.variants ?? [];
}

export function extractFilterTags(variants: NamAssetItem[], maxTags = 8): string[] {
  if (variants.length < 4) return [];
  const stopWords = new Set([
    'nam',
    'the',
    'and',
    'with',
    'for',
    'from',
    'amp',
    'cab',
    'pedal',
    'pack',
    'full',
    'capture',
    'captures',
    'tone',
    'level',
    'vol',
    'gain',
  ]);
  const tokenCounts = new Map<string, number>();
  const displayForm = new Map<string, string>();

  for (const v of variants) {
    const seen = new Set<string>();
    const tokens = v.variantLabel.split(/[^a-zA-Z0-9]+/).filter((t) => t.length >= 2);
    for (const raw of tokens) {
      if (/^\d+$/.test(raw)) continue;
      const key = raw.toLowerCase();
      if (stopWords.has(key)) continue;
      if (!seen.has(key)) {
        seen.add(key);
        tokenCounts.set(key, (tokenCounts.get(key) ?? 0) + 1);
        if (!displayForm.has(key)) {
          displayForm.set(key, raw.charAt(0).toUpperCase() + raw.slice(1));
        }
      }
    }
  }

  const maxAllowed = Math.max(2, Math.floor(variants.length * 0.9));
  return Array.from(tokenCounts.entries())
    .filter(([, count]) => count >= 2 && count <= maxAllowed)
    .sort((a, b) => b[1] - a[1])
    .slice(0, maxTags)
    .map(([key]) => displayForm.get(key)!)
    .filter(Boolean);
}
