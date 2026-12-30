package com.axiel7.anihyou.core.model.stats.wrapped.content

import com.axiel7.anihyou.core.model.stats.wrapped.WrappedEntry
import com.axiel7.anihyou.core.model.stats.wrapped.WrappedTitleDef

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
