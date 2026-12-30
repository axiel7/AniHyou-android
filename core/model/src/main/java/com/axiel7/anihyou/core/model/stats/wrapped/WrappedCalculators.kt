package com.axiel7.anihyou.core.model.stats.wrapped

import com.axiel7.anihyou.core.model.maxValue
import com.axiel7.anihyou.core.network.type.MediaListStatus
import com.axiel7.anihyou.core.network.type.MediaType
import com.axiel7.anihyou.core.network.type.ScoreFormat
import kotlin.math.abs
import kotlin.math.max

private const val DEFAULT_TOP = 5
private const val STUDIO_MIN_ENTRIES = 2
private const val STUDIO_SCORE_MIN_ENTRIES = 1

val defaultWrappedCalculators = listOf(
    TotalsCalculator(),
    TopGenresCalculator(),
    TopStudiosCalculator(),
    TopScoredStudiosCalculator(),
    TopFormatsCalculator(),
    TopCountriesCalculator(),
    TopRatedCalculator(),
    MostRewatchedCalculator(),
    LongestCompletedCalculator(),
    RecencyCalculator(),
    ObscurityCalculator(),
)

fun formatDependantCalculators(scoreFormat: ScoreFormat): List<WrappedCalculator> =
    listOf(HottestTakesCalculator(scoreFormat))

class TotalsCalculator : WrappedCalculator {
    override fun calculate(entries: List<WrappedEntry>, builder: WrappedResultBuilder) {
        val scored = entries.filter { it.score > 0 }
        builder.totals = WrappedTotals(
            entriesCount = entries.size,
            completedCount = entries.count { it.listStatus == MediaListStatus.COMPLETED },
            droppedCount = entries.count { it.listStatus == MediaListStatus.DROPPED },
            planningCount = entries.count { it.listStatus == MediaListStatus.PLANNING },
            inProgressCount = entries.count {
                it.listStatus == MediaListStatus.CURRENT || it.listStatus == MediaListStatus.REPEATING
            },
            episodesWatched = entries.filter { it.type == MediaType.ANIME }
                .sumOf { it.consumedUnits.toLong() },
            chaptersRead = entries.filter { it.type == MediaType.MANGA }
                .sumOf { (it.progress ?: 0).toLong() * (it.repeat + 1) },
            volumesRead = entries.filter { it.type == MediaType.MANGA }
                .sumOf { (it.progressVolumes ?: 0).toLong() * (it.repeat + 1) },
            minutesWatched = entries.sumOf { it.minutesWatched },
            rewatchedUnits = entries.sumOf {
                it.repeat * ((it.progress ?: 0).takeIf { p -> p > 0 } ?: (it.progressVolumes ?: 0))
            },
            scoredCount = scored.size,
            meanScore = if (scored.isEmpty()) 0.0
            else scored.sumOf { it.score } / scored.size,
        )
    }
}

class TopGenresCalculator : WrappedCalculator {
    override fun calculate(entries: List<WrappedEntry>, builder: WrappedResultBuilder) {
        builder.topGenres = entries
            .flatMap { it.genres }
            .groupingBy { it }
            .eachCount()
            .map { [name, count] -> WrappedTopItem(name, count) }
            .sortedWith(compareByDescending<WrappedTopItem> { it.count }.thenBy { it.name })
            .take(DEFAULT_TOP)
    }
}

class TopStudiosCalculator : WrappedCalculator {
    override fun calculate(entries: List<WrappedEntry>, builder: WrappedResultBuilder) {
        builder.topStudios = entries
            .flatMap { entry -> entry.studios.filter { it.isAnimationStudio }.map { it to entry } }
            .groupBy({ it.first }, { it.second })
            .filterValues { it.size >= STUDIO_MIN_ENTRIES }
            .map { [studio, list] -> WrappedStudioStat(studio, list.size, 0.0) }
            .sortedByDescending { it.entriesCount }
            .take(DEFAULT_TOP)
    }
}

class TopScoredStudiosCalculator : WrappedCalculator {
    override fun calculate(entries: List<WrappedEntry>, builder: WrappedResultBuilder) {
        builder.topScoredStudios = entries
            .flatMap { entry -> entry.studios.filter { it.isAnimationStudio }.map { it to entry } }
            .groupBy({ it.first }, { it.second })
            .filterValues { it.size >= STUDIO_SCORE_MIN_ENTRIES }
            .mapNotNull { [studio, list] ->
                val scored = list.filter { it.score > 0 }
                if (scored.isEmpty()) null
                else WrappedStudioStat(
                    studio = studio,
                    entriesCount = list.size,
                    userAverageScore = scored.sumOf { it.score } / scored.size
                )
            }
            .sortedWith(
                compareByDescending<WrappedStudioStat> { it.userAverageScore }
                    .thenByDescending { it.entriesCount }
            )
            .take(DEFAULT_TOP)
    }
}

class TopFormatsCalculator : WrappedCalculator {
    override fun calculate(entries: List<WrappedEntry>, builder: WrappedResultBuilder) {
        builder.topFormats = entries
            .mapNotNull { it.format?.name }
            .groupingBy { it }
            .eachCount()
            .map { [name, count] -> WrappedTopItem(name, count) }
            .sortedByDescending { it.count }
            .take(DEFAULT_TOP)
    }
}

class TopCountriesCalculator : WrappedCalculator {
    override fun calculate(entries: List<WrappedEntry>, builder: WrappedResultBuilder) {
        builder.topCountries = entries
            .mapNotNull { it.countryOfOrigin }
            .groupingBy { it }
            .eachCount()
            .map { [country, count] ->
                WrappedTopItem(country.name.lowercase().replaceFirstChar { it.uppercase() }, count)
            }
            .sortedByDescending { it.count }
            .take(DEFAULT_TOP)
    }
}

class TopRatedCalculator : WrappedCalculator {
    override fun calculate(entries: List<WrappedEntry>, builder: WrappedResultBuilder) {
        builder.topRated = entries
            .filter { it.score > 0 }
            .sortedWith(
                compareByDescending<WrappedEntry> { it.score }.thenByDescending { it.consumedUnits }
            )
            .take(DEFAULT_TOP)
    }
}

class MostRewatchedCalculator : WrappedCalculator {
    override fun calculate(entries: List<WrappedEntry>, builder: WrappedResultBuilder) {
        builder.mostRewatched = entries
            .filter { it.repeat > 0 }
            .sortedWith(
                compareByDescending<WrappedEntry> { it.repeat }.thenByDescending { it.consumedUnits }
            )
            .take(DEFAULT_TOP)
    }
}

class LongestCompletedCalculator : WrappedCalculator {
    override fun calculate(entries: List<WrappedEntry>, builder: WrappedResultBuilder) {
        builder.longestCompleted = entries
            .filter { it.listStatus == MediaListStatus.COMPLETED }
            .sortedByDescending { it.consumedUnits }
            .take(DEFAULT_TOP)
    }
}

class RecencyCalculator : WrappedCalculator {
    override fun calculate(entries: List<WrappedEntry>, builder: WrappedResultBuilder) {
        val recencies = entries.map { entryRecency(it) }
        val known = recencies.count { it != EntryRecency.UNKNOWN }

        builder.recencySampleSize = known
        builder.backlogFraction = if (known == 0) 0.0 else
            100.0 * recencies.count { it == EntryRecency.BACKLOG } / known
        builder.currentFraction = if (known == 0) 0.0 else
            100.0 * recencies.count { it == EntryRecency.CURRENT } / known
    }
}

class HottestTakesCalculator(val scoreFormat: ScoreFormat = ScoreFormat.POINT_10) :
    WrappedCalculator {
    override fun calculate(entries: List<WrappedEntry>, builder: WrappedResultBuilder) {
        if (scoreFormat !in percentConvertibleFormats) return

        val step = 100 / scoreFormat.maxValue()
        val threshold = max(15.0, step * 1.5)

        val hottestTakes = entries
            .mapNotNull { media ->
                val weighted = media.weightedScore ?: return@mapNotNull null // filter out null
                if (weighted <= 0) return@mapNotNull null // filter out invalid scores
                if (media.score <= 0.0) return@mapNotNull null // filter out unscored entries

                // filter out the non-hot takes based on the score difference
                val difference = scoreFormat.convertToPercent(media.score) - weighted
                if (abs(difference) < threshold) return@mapNotNull null

                HottestTakesStat(
                    media = media,
                    difference = difference
                )
            }

        builder.hottestTakesUnderrated = hottestTakes.filter { it.difference > 0 }
            .sortedByDescending { it.difference }.take(DEFAULT_TOP)
        builder.hottestTakesOverrated = hottestTakes.filter { it.difference < 0 }
            .sortedBy { it.difference }.take(DEFAULT_TOP)
    }
}

class ObscurityCalculator : WrappedCalculator {
    override fun calculate(entries: List<WrappedEntry>, builder: WrappedResultBuilder) {
        val known = entries.mapNotNull { entry ->
            entry.popularity?.let { popularity -> entry to popularity }
        }

        if (known.isEmpty()) {
            builder.obscurity = WrappedObscurityStat()
            return
        }

        // Mid-rank percentiles: equal popularity values receive equal percentiles.
        val popularityCounts = known.groupingBy { it.second }.eachCount()
        var lowerCount = 0

        val percentileByPopularity = popularityCounts.keys
            .sorted()
            .associateWith { popularity ->
                val equalCount = popularityCounts.getValue(popularity)
                val percentile = (lowerCount + equalCount / 2.0) / known.size
                lowerCount += equalCount
                percentile
            }

        val entriesByBucket = known.groupBy { (_, popularity) ->
            val percentile = percentileByPopularity.getValue(popularity)

            when {
                percentile >= 0.75 -> ObscurityBucket.MAINSTREAM
                percentile >= 0.50 -> ObscurityBucket.NICHE
                percentile >= 0.25 -> ObscurityBucket.OBSCURE
                else -> ObscurityBucket.YOU_WATCHED_WHAT
            }
        }

        val buckets = ObscurityBucket.entries.map { bucket ->
            val bucketEntries = entriesByBucket[bucket]
                .orEmpty()
                .map { it.first }

            WrappedObscurityBucketStat(
                bucket = bucket,
                entries = bucketEntries,
                percent = 100.0 * bucketEntries.size / known.size,
            )
        }

        val under10kCount = known.count { it.second < 10_000 }

        builder.obscurity = WrappedObscurityStat(
            sampleSize = known.size,
            under10kCount = under10kCount,
            under10kPercent = 100.0 * under10kCount / known.size,
            buckets = buckets,
        )
    }
}