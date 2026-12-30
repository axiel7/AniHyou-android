package com.axiel7.anihyou.core.model.stats.wrapped

data class WrappedTitleDef(
    val id: String,
    val title: String,
    val description: (percent: Int, range: IntRange) -> String,
    val range: IntRange,
    val minSample: Int,
    val minPercent: Int,
    val feature: (pool: List<WrappedEntry>) -> WrappedEntry? = { pool ->
        pool.sortedByDescending { it.weightedScore }.take(3).randomOrNull()
    },
)

//TODO: localize
val defaultWrappedTitles = defaultWrappedTitles(WrappedThresholds())

fun defaultWrappedTitles(thresholds: WrappedThresholds) = listOf(
    WrappedTitleDef(
        id = "trash_enjoyer",
        title = "Trash Enjoyer",
        description = { percent, range ->
            "%d%% of your consumed titles with nonzero community scores are rated %d or lower".format(percent, range.last)
        },
        range = thresholds.trashEnjoyer.minScore..thresholds.trashEnjoyer.maxScore,
        minSample = thresholds.trashEnjoyer.minSample,
        minPercent = thresholds.trashEnjoyer.minPercent,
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
        description = { percent, range ->
            "%d%% of your consumed titles with nonzero community scores are rated %d or higher".format(percent, range.first)
        },
        range = thresholds.michelin.minScore..thresholds.michelin.maxScore,
        minSample = thresholds.michelin.minSample,
        minPercent = thresholds.michelin.minPercent,
        feature = { pool ->
            pool.sortedWith(
                compareByDescending<WrappedEntry> { it.weightedScore ?: Int.MIN_VALUE }
                    .thenBy { it.title ?: "" }
                    .thenBy { it.mediaId }
            ).firstOrNull()
        },
    ),
)
