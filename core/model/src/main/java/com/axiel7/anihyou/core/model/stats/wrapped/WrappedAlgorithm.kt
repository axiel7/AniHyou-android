package com.axiel7.anihyou.core.model.stats.wrapped

import com.axiel7.anihyou.core.network.type.ScoreFormat

object WrappedAlgorithm {

    fun build(
        period: WrappedPeriod,
        allEntries: List<WrappedEntry>,
        scoreFormat: ScoreFormat = ScoreFormat.POINT_10,
        thresholds: WrappedThresholds = WrappedThresholds(),
    ): WrappedResult {
        val entries = allEntries.filter { period.contains(it.watchDate) }
        val builder = WrappedResultBuilder(period)

        (defaultWrappedCalculators + formatDependantCalculators(scoreFormat))
            .forEach { it.calculate(entries, builder) }
        val partial = builder.build()

        val badges = defaultWrappedBadges(thresholds).mapNotNull { def ->
            val measure = def.measure(partial, entries, scoreFormat)
            val tierDef = def.tiers.lastOrNull { measure.count >= it.threshold } ?: return@mapNotNull null
            WrappedBadge(
                id = def.id,
                title = def.title,
                description = def.description.format(measure.count),
                tier = tierDef.tier,
                metric = measure.count,
                feature = measure.pool.sortedByDescending { it.score }.take(3).randomOrNull(),
            )
        } + defaultWrappedTitles(thresholds).mapNotNull { def ->
            val withAverage = entries.filter { it.weightedScore != null }
            if (withAverage.size < def.minSample) return@mapNotNull null
            val pool = withAverage.filter { it.weightedScore!! in def.range }
            val percent = pool.size * 100 / withAverage.size
            if (percent < def.minPercent) return@mapNotNull null
            WrappedBadge(
                id = def.id,
                title = def.title,
                description = def.description(percent, def.range),
                tier = null,
                metric = percent,
                feature = pool.sortedByDescending { it.weightedScore }.take(3).randomOrNull(),
            )
        }
        return partial.copy(badges = badges)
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