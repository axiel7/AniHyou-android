package com.axiel7.anihyou.core.model.stats.wrapped

import com.axiel7.anihyou.core.model.maxValue
import com.axiel7.anihyou.core.model.stats.wrapped.content.WrappedObscurityThreshold
import com.axiel7.anihyou.core.model.stats.wrapped.content.WrappedThresholds
import com.axiel7.anihyou.core.network.type.MediaListStatus
import com.axiel7.anihyou.core.network.type.MediaType
import com.axiel7.anihyou.core.network.type.ScoreFormat
import kotlin.math.abs
import kotlin.math.max

private const val DEFAULT_TOP = 5
private const val STUDIO_MIN_ENTRIES = 2
private const val STUDIO_SCORE_MIN_ENTRIES = 2

val defaultWrappedCalculators = defaultWrappedCalculators(WrappedThresholds())

fun defaultWrappedCalculators(thresholds: WrappedThresholds) = listOf(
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
    ObscurityCalculator(thresholds.obscurity),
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
            .filter { it.hasConsumed }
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
            .filter { it.hasConsumed }
            .flatMap { entry -> entry.studios.filter { it.isAnimationStudio }.map { it to entry } }
            .groupBy({ it.first }, { it.second })
            .filterValues { it.size >= STUDIO_MIN_ENTRIES }
            .map { [studio, list] -> WrappedStudioStat(studio, list.size, 0.0) }
            .sortedWith(
                compareByDescending<WrappedStudioStat> { it.entriesCount }
                    .thenBy { it.studio.name }
                    .thenBy { it.studio.id }
            )
            .take(DEFAULT_TOP)
    }
}

class TopScoredStudiosCalculator : WrappedCalculator {
    override fun calculate(entries: List<WrappedEntry>, builder: WrappedResultBuilder) {
        builder.topScoredStudios = entries
            .filter { it.hasConsumed }
            .flatMap { entry -> entry.studios.filter { it.isAnimationStudio }.map { it to entry } }
            .groupBy({ it.first }, { it.second })
            .mapNotNull { [studio, list] ->
                val scored = list.filter { it.score > 0 }
                if (scored.size < STUDIO_SCORE_MIN_ENTRIES) null
                else WrappedStudioStat(
                    studio = studio,
                    entriesCount = scored.size,
                    userAverageScore = scored.sumOf { it.score } / scored.size
                )
            }
            .sortedWith(
                compareByDescending<WrappedStudioStat> { it.userAverageScore }
                    .thenByDescending { it.entriesCount }
                    .thenBy { it.studio.name }
                    .thenBy { it.studio.id }
            )
            .take(DEFAULT_TOP)
    }
}

class TopFormatsCalculator : WrappedCalculator {
    override fun calculate(entries: List<WrappedEntry>, builder: WrappedResultBuilder) {
        builder.topFormats = entries
            .filter { it.hasConsumed }
            .mapNotNull { it.format?.name }
            .groupingBy { it }
            .eachCount()
            .map { [name, count] -> WrappedTopItem(name, count) }
            .sortedWith(compareByDescending<WrappedTopItem> { it.count }.thenBy { it.name })
            .take(DEFAULT_TOP)
    }
}

class TopCountriesCalculator : WrappedCalculator {
    override fun calculate(entries: List<WrappedEntry>, builder: WrappedResultBuilder) {
        builder.topCountries = entries
            .filter { it.hasConsumed }
            .mapNotNull { it.countryOfOrigin }
            .groupingBy { it }
            .eachCount()
            .map { [country, count] ->
                val name = country.name
                    .split('_')
                    .joinToString(" ") { part ->
                        part.lowercase().replaceFirstChar { it.uppercase() }
                    }
                WrappedTopItem(name, count)
            }
            .sortedWith(compareByDescending<WrappedTopItem> { it.count }.thenBy { it.name })
            .take(DEFAULT_TOP)
    }
}

class TopRatedCalculator : WrappedCalculator {
    override fun calculate(entries: List<WrappedEntry>, builder: WrappedResultBuilder) {
        builder.topRated = entries
            .filter { it.hasConsumed && it.score > 0 }
            .sortedWith(
                compareByDescending<WrappedEntry> { it.score }
                    .thenBy { it.title ?: "" }
                    .thenBy { it.mediaId }
            )
            .take(DEFAULT_TOP)
    }
}

class MostRewatchedCalculator : WrappedCalculator {
    override fun calculate(entries: List<WrappedEntry>, builder: WrappedResultBuilder) {
        builder.mostRewatched = entries
            .filter { it.hasConsumed && it.repeat > 0 }
            .sortedWith(
                compareByDescending<WrappedEntry> { it.repeat }
                    .thenBy { it.title ?: "" }
                    .thenBy { it.mediaId }
            )
            .take(DEFAULT_TOP)
    }
}

class LongestCompletedCalculator : WrappedCalculator {
    override fun calculate(entries: List<WrappedEntry>, builder: WrappedResultBuilder) {
        builder.longestCompleted = entries
            .filter {
                it.listStatus == MediaListStatus.COMPLETED && it.hasConsumed && it.episodeLength > 0
            }
            .sortedWith(
                compareByDescending<WrappedEntry> { it.episodeLength }
                    .thenBy { it.title ?: "" }
                    .thenBy { it.mediaId }
            )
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
                if (!media.hasConsumed) return@mapNotNull null
                val weighted = media.weightedScore ?: return@mapNotNull null // filter out null
                if (weighted <= 0) return@mapNotNull null // filter out invalid scores
                if (media.score <= 0.0) return@mapNotNull null // filter out unscored entries

                // filter out the non-hot takes based on the score difference
                val difference = scoreFormat.convertToPercent(media.score) - weighted
                if (abs(difference) < threshold) return@mapNotNull null

                HottestTakesStat(
                    media = media,
                    difference = difference,
                )
            }

        builder.hottestTakesUnderrated = hottestTakes.filter { it.difference > 0 }
            .sortedWith(
                compareByDescending<HottestTakesStat> { it.difference }
                    .thenBy { it.media.title ?: "" }
                    .thenBy { it.media.mediaId }
            )
            .take(DEFAULT_TOP)
        builder.hottestTakesOverrated = hottestTakes.filter { it.difference < 0 }
            .sortedWith(
                compareBy<HottestTakesStat> { it.difference }
                    .thenBy { it.media.title ?: "" }
                    .thenBy { it.media.mediaId }
            )
            .take(DEFAULT_TOP)
    }
}

class ObscurityCalculator(
    private val thresholds: WrappedObscurityThreshold,
) : WrappedCalculator {
    override fun calculate(entries: List<WrappedEntry>, builder: WrappedResultBuilder) {
        val known = entries
            .filter { it.hasConsumed }
            .mapNotNull { entry ->
                entry.popularity?.let { popularity -> entry to popularity }
            }

        if (known.isEmpty()) {
            builder.obscurity = WrappedObscurityStat()
            return
        }

        val entriesByBucket = known.groupBy { (_, popularity) ->
            when {
                popularity >= thresholds.mainstreamMin -> ObscurityBucket.MAINSTREAM
                popularity >= thresholds.nicheMin -> ObscurityBucket.NICHE
                popularity >= thresholds.obscureMin -> ObscurityBucket.OBSCURE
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

        val underCount = known.count { it.second < thresholds.underMax }

        builder.obscurity = WrappedObscurityStat(
            sampleSize = known.size,
            underCount = underCount,
            underPercent = 100.0 * underCount / known.size,
            buckets = buckets,
        )
    }
}