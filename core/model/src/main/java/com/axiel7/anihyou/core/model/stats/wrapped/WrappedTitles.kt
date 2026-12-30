package com.axiel7.anihyou.core.model.stats.wrapped

data class WrappedTitleDef(
    val id: String,
    val title: String,
    val description: (percent: Int, range: IntRange) -> String,
    val range: IntRange,
    val minSample: Int,
    val minPercent: Int,
)

//TODO: localize
val defaultWrappedTitles = defaultWrappedTitles(WrappedThresholds())

fun defaultWrappedTitles(thresholds: WrappedThresholds) = listOf(
    WrappedTitleDef(
        id = "trash_enjoyer",
        title = "Trash Enjoyer",
        description = { percent, range ->
            "%d%% of what you watched scores %d or lower".format(percent, range.last)
        },
        range = thresholds.trashEnjoyer.minScore..thresholds.trashEnjoyer.maxScore,
        minSample = thresholds.trashEnjoyer.minSample,
        minPercent = thresholds.trashEnjoyer.minPercent,
    ),
    WrappedTitleDef(
        id = "michelin",
        title = "Michelin Inspector",
        description = { percent, range ->
            "%d%% of what you watched scores %d or higher".format(percent, range.first)
        },
        range = thresholds.michelin.minScore..thresholds.michelin.maxScore,
        minSample = thresholds.michelin.minSample,
        minPercent = thresholds.michelin.minPercent,
    ),
)
