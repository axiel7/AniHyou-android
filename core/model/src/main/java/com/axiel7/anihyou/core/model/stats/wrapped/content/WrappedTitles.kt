package com.axiel7.anihyou.core.model.stats.wrapped.content

import com.axiel7.anihyou.core.model.stats.wrapped.BadgeMeasure
import com.axiel7.anihyou.core.model.stats.wrapped.WrappedEntry
import com.axiel7.anihyou.core.model.stats.wrapped.WrappedMediaClass
import com.axiel7.anihyou.core.model.stats.wrapped.WrappedTitleDef

//TODO: localize
val defaultWrappedTitles = defaultWrappedTitles(WrappedThresholds())

fun defaultWrappedTitles(thresholds: WrappedThresholds) = listOf(
    WrappedTitleDef(
        id = "trash_enjoyer",
        title = "Trash Enjoyer",
        description = { measure ->
            "%d%% of your consumed titles with nonzero community scores are rated %d or lower".format(
                measure.count,
                thresholds.trashEnjoyer.maxScore,
            )
        },
        measure = { entries, _ ->
            communityScoreMeasure(
                entries = entries,
                range = thresholds.trashEnjoyer.minScore..thresholds.trashEnjoyer.maxScore,
                minSample = thresholds.trashEnjoyer.minSample,
                minPercent = thresholds.trashEnjoyer.minPercent,
            )
        },
        feature = { pool ->
            pool.sortedWith(
                compareBy<WrappedEntry> { it.weightedScore ?: Int.MAX_VALUE }
                    .thenBy { it.title ?: "" }
                    .thenBy { it.mediaId }
            ).firstOrNull()
        },
    ),
    WrappedTitleDef(
        id = "michelin",
        title = "Michelin Inspector",
        description = { measure ->
            "%d%% of your consumed titles with nonzero community scores are rated %d or higher".format(
                measure.count,
                thresholds.michelin.minScore,
            )
        },
        measure = { entries, _ ->
            communityScoreMeasure(
                entries = entries,
                range = thresholds.michelin.minScore..thresholds.michelin.maxScore,
                minSample = thresholds.michelin.minSample,
                minPercent = thresholds.michelin.minPercent,
            )
        },
        feature = { pool ->
            pool.sortedWith(
                compareByDescending<WrappedEntry> { it.weightedScore ?: Int.MIN_VALUE }
                    .thenBy { it.title ?: "" }
                    .thenBy { it.mediaId }
            ).firstOrNull()
        },
    ),
    WrappedTitleDef(
        id = "leading_ladies",
        title = "Leading Ladies",
        description = { measure ->
            "%d%% of your classifiable protagonist-tagged anime are female-led".format(measure.count)
        },
        measure = { entries, _ ->
            val tagged = taggedAnime(entries, thresholds.tags.minRank)
            val female = tagged.filter {
                it.hasTag("Female Protagonist", thresholds.tags.minRank) &&
                        !it.hasTag("Male Protagonist", thresholds.tags.minRank)
            }
            val male = tagged.filter {
                it.hasTag("Male Protagonist", thresholds.tags.minRank) &&
                        !it.hasTag("Female Protagonist", thresholds.tags.minRank)
            }
            val classifiable = female + male
            val percent = if (classifiable.isEmpty()) 0 else female.size * 100 / classifiable.size
            BadgeMeasure(
                count = percent,
                pool = female,
                enabled = classifiable.size >= thresholds.tags.protagonistMinSample &&
                        female.size > male.size &&
                        percent >= thresholds.tags.protagonistMinPercent,
            )
        },
    ),
    WrappedTitleDef(
        id = "ensemble_era",
        title = "Ensemble Era",
        description = { measure ->
            "%d%% of your tagged anime have ensemble or multiple protagonists".format(measure.count)
        },
        measure = { entries, _ ->
            tagTitleMeasure(
                entries = entries,
                minRank = thresholds.tags.minRank,
                minSample = thresholds.tags.tagTitleMinSample,
                minPercent = thresholds.tags.ensembleMinPercent,
                tagNames = setOf("Ensemble Cast", "Multiple Protagonists"),
            )
        },
    ),
    WrappedTitleDef(
        id = "anti_hero_era",
        title = "Anti-Hero Era",
        description = { measure ->
            "%d%% of your tagged anime have an anti-hero protagonist".format(measure.count)
        },
        measure = { entries, _ ->
            tagTitleMeasure(
                entries = entries,
                minRank = thresholds.tags.minRank,
                minSample = thresholds.tags.tagTitleMinSample,
                minPercent = thresholds.tags.antiHeroMinPercent,
                tagNames = setOf("Anti-Hero Protagonist"),
            )
        },
    ),
)

private fun communityScoreMeasure(
    entries: List<WrappedEntry>,
    range: IntRange,
    minSample: Int,
    minPercent: Int,
): BadgeMeasure {
    val communityScored = entries.filter { it.hasConsumed && (it.weightedScore ?: 0) > 0 }
    val pool = communityScored.filter { it.weightedScore!! in range }
    val percent = if (communityScored.isEmpty()) 0 else pool.size * 100 / communityScored.size
    return BadgeMeasure(
        count = percent,
        pool = pool,
        enabled = communityScored.isNotEmpty() &&
                communityScored.size >= minSample &&
                percent >= minPercent,
    )
}

private fun taggedAnime(entries: List<WrappedEntry>, minRank: Int): List<WrappedEntry> =
    entries.filter {
        WrappedMediaClass.ANIME.matches(it) &&
                it.hasConsumed &&
                it.tags.any { tag -> tag.rank >= minRank }
    }

private fun WrappedEntry.hasTag(name: String, minRank: Int): Boolean =
    tags.any { it.name.equals(name, ignoreCase = true) && it.rank >= minRank }

private fun tagTitleMeasure(
    entries: List<WrappedEntry>,
    minRank: Int,
    minSample: Int,
    minPercent: Int,
    tagNames: Set<String>,
): BadgeMeasure {
    val tagged = taggedAnime(entries, minRank)
    val pool = tagged.filter { entry ->
        tagNames.any { entry.hasTag(it, minRank) }
    }
    val percent = if (tagged.isEmpty()) 0 else pool.size * 100 / tagged.size
    return BadgeMeasure(
        count = percent,
        pool = pool,
        enabled = tagged.isNotEmpty() && tagged.size >= minSample && percent >= minPercent,
    )
}
