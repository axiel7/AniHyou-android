package com.axiel7.anihyou.core.model.stats.wrapped

import com.axiel7.anihyou.core.model.stats.wrapped.content.WrappedThresholds
import com.axiel7.anihyou.core.model.stats.wrapped.content.defaultWrappedBadges
import com.axiel7.anihyou.core.model.stats.wrapped.content.defaultWrappedInsights
import com.axiel7.anihyou.core.model.stats.wrapped.content.defaultWrappedTitles
import com.axiel7.anihyou.core.network.type.ScoreFormat

object WrappedAlgorithm {

    fun build(
        period: WrappedPeriod,
        allEntries: List<WrappedEntry>,
        scoreFormat: ScoreFormat? = null,
        thresholds: WrappedThresholds = WrappedThresholds(),
    ): WrappedResult {
        val entries = allEntries
            .filter { period.contains(it.watchDate) }
            .distinctBy { it.mediaId }
        val format = scoreFormat
            ?: entries.firstNotNullOfOrNull { it.scoreFormat }
            ?: ScoreFormat.POINT_10
        val builder = WrappedResultBuilder(period)

        (defaultWrappedCalculators(thresholds) + formatDependantCalculators(format))
            .forEach { it.calculate(entries, builder) }
        val partial = builder.build()

        val badges = defaultWrappedBadges(thresholds).mapNotNull { def ->
            val measure = def.measure(partial, entries, format)
            if (!measure.enabled) return@mapNotNull null
            val tierDef = def.tiers.lastOrNull { measure.count >= it.threshold } ?: return@mapNotNull null
            WrappedBadge(
                id = def.id,
                title = def.title,
                description = def.description.format(measure.count),
                tier = tierDef.tier,
                metric = measure.count,
                feature = def.feature(measure.pool),
            )
        } + defaultWrappedTitles(thresholds).mapNotNull { def ->
            val measure = def.measure(entries, format)
            if (!measure.enabled) return@mapNotNull null
            WrappedBadge(
                id = def.id,
                title = def.title,
                description = def.description(measure),
                tier = null,
                metric = measure.count,
                feature = def.feature(measure.pool),
            )
        }
        val insightContext = WrappedInsightContext(partial, entries, allEntries, format)
        val insights = defaultWrappedInsights(thresholds).mapNotNull { def ->
            val content = def.build(insightContext) ?: return@mapNotNull null
            WrappedInsight(
                id = def.id,
                title = def.title,
                description = content.description,
                payload = content.payload,
                feature = content.feature,
            )
        }
        return partial.copy(badges = badges, insights = insights)
    }

    fun periodLabel(period: WrappedPeriod) = when (period) {
        is WrappedPeriod.Season -> period.label()
        is WrappedPeriod.Year -> period.label()
    }
}

fun interface WrappedCalculator {
    fun calculate(entries: List<WrappedEntry>, builder: WrappedResultBuilder)
}

class WrappedResultBuilder internal constructor(val period: WrappedPeriod) {
    var totals = WrappedTotals()
        internal set
    var topGenres: List<WrappedTopItem> = emptyList()
        internal set
    var topStudios: List<WrappedStudioStat> = emptyList()
        internal set
    var topScoredStudios: List<WrappedStudioStat> = emptyList()
        internal set
    var topFormats: List<WrappedTopItem> = emptyList()
        internal set
    var topCountries: List<WrappedTopItem> = emptyList()
        internal set
    var topRated: List<WrappedEntry> = emptyList()
        internal set
    var mostRewatched: List<WrappedEntry> = emptyList()
        internal set
    var longestCompleted: List<WrappedEntry> = emptyList()
        internal set
    var hottestTakesOverrated: List<HottestTakesStat> = emptyList()
        internal set

    var hottestTakesUnderrated: List<HottestTakesStat> = emptyList()
        internal set

    var recencySampleSize: Int = 0
    var backlogFraction: Double = 0.0
    var currentFraction: Double = 0.0

    var obscurity = WrappedObscurityStat()
        internal set

    fun build() = WrappedResult(
        period = period,
        periodLabel = WrappedAlgorithm.periodLabel(period),
        totals = totals,
        topGenres = topGenres,
        topStudios = topStudios,
        topScoredStudios = topScoredStudios,
        topFormats = topFormats,
        topCountries = topCountries,
        topRated = topRated,
        hottestTakesOverrated = hottestTakesOverrated,
        hottestTakesUnderrated = hottestTakesUnderrated,
        mostRewatched = mostRewatched,
        longestCompleted = longestCompleted,
        recencySampleSize = recencySampleSize,
        backlogFraction = backlogFraction,
        currentFraction = currentFraction,
        obscurity = obscurity,
    )
}