package com.axiel7.anihyou.core.model.stats.wrapped.content

import com.axiel7.anihyou.core.model.stats.wrapped.WrappedEntry
import com.axiel7.anihyou.core.model.stats.wrapped.WrappedInsight
import com.axiel7.anihyou.core.model.stats.wrapped.WrappedInsightDef
import com.axiel7.anihyou.core.model.stats.wrapped.WrappedResult

val defaultWrappedInsights = listOf(
    WrappedInsightDef { result, entries -> studioLoyaltyInsight(result, entries) },
)

private fun studioLoyaltyInsight(
    result: WrappedResult,
    entries: List<WrappedEntry>,
): WrappedInsight? {
    val topStudio = result.topStudios.firstOrNull() ?: return null
    val consumed = entries.filter { it.hasConsumed }
    if (consumed.isEmpty()) return null

    val pool = consumed.filter { entry ->
        entry.studios.any { studio ->
            studio.id == topStudio.studio.id && studio.isAnimationStudio
        }
    }
    val feature = pool.sortedWith(
        compareByDescending<WrappedEntry> { it.score }
            .thenBy { it.title ?: "" }
            .thenBy { it.mediaId }
    ).firstOrNull()
    val percent = topStudio.entriesCount * 100 / consumed.size

    return WrappedInsight(
        id = "studio_loyalty",
        title = "Studio Loyalty",
        description = "%d%% of your consumed titles featured %s".format(
            percent,
            topStudio.studio.name,
        ),
        feature = feature,
    )
}
