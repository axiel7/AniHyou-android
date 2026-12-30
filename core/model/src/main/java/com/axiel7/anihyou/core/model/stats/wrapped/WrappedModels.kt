package com.axiel7.anihyou.core.model.stats.wrapped

import com.axiel7.anihyou.core.model.media.AnimeSeason
import com.axiel7.anihyou.core.model.media.CountryOfOrigin
import com.axiel7.anihyou.core.network.type.MediaFormat
import com.axiel7.anihyou.core.network.type.MediaListStatus
import com.axiel7.anihyou.core.network.type.MediaType
import com.axiel7.anihyou.core.network.type.MediaSeason
import com.axiel7.anihyou.core.network.type.MediaStatus
import com.axiel7.anihyou.core.network.type.ScoreFormat
import com.axiel7.anihyou.core.model.media.endMonth
import com.axiel7.anihyou.core.model.media.startMonth
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import kotlin.math.abs

sealed interface WrappedPeriod {
    val startDate: LocalDate
    val endDate: LocalDate

    data class Season(val animeSeason: AnimeSeason) : WrappedPeriod {
        override val startDate: LocalDate
            get() {
                val month = animeSeason.season.startMonth()
                val year = if (animeSeason.season == MediaSeason.WINTER)
                    animeSeason.year - 1
                else animeSeason.year
                return LocalDate.of(year, month, 1)
            }

        override val endDate: LocalDate
            get() {
                val month = animeSeason.season.endMonth()
                // WINTER ends in February of the labeled year;
                // UNKNOWN__ resolves to JANUARY of the labeled year.
                return YearMonth.of(animeSeason.year, month).atEndOfMonth()
            }

        fun label() = "${animeSeason.season.name.lowercase().replaceFirstChar { it.uppercase() }} ${animeSeason.year}"
    }

    data class Year(val year: Int) : WrappedPeriod {
        override val startDate: LocalDate get() = LocalDate.of(year, 1, 1)
        override val endDate: LocalDate get() = LocalDate.of(year, 12, 31)

        fun label() = year.toString()
    }
}

fun WrappedPeriod.contains(date: LocalDate?) =
    date != null && !date.isBefore(startDate) && !date.isAfter(endDate)

data class WrappedStudio(val id: Int, val name: String, val isAnimationStudio: Boolean)

data class WrappedEntry(
    val mediaId: Int,
    val title: String?,
    val coverUrl: String?,
    val coverColor: String?,
    val type: MediaType,
    val format: MediaFormat?,
    val listStatus: MediaListStatus,
    val genres: List<String>,
    val studios: List<WrappedStudio>,
    val countryOfOrigin: CountryOfOrigin?,
    val episodes: Int?,
    val chapters: Int?,
    val volumes: Int?,
    val durationPerEpisode: Int?,   // minutes
    val progress: Int?,
    val progressVolumes: Int?,
    val repeat: Int,
    val score: Double,
    val scoreFormat: ScoreFormat?,
    val weightedScore: Int?,
    val popularity: Int?,
    val mediaStatus: MediaStatus?,
    val mediaStartDate: LocalDate?,
    val mediaEndDate: LocalDate?,
    val startedAt: LocalDate?,
    val completedAt: LocalDate?,
    val updatedAtEpoch: Long,        // seconds
) {
    val consumedUnits: Int
        get() = ((progress ?: 0).takeIf { it > 0 } ?: (progressVolumes ?: 0)) * (repeat + 1)

    val hasConsumed: Boolean
        get() = consumedUnits > 0

    val episodeLength: Int
        get() = if (type == MediaType.ANIME) (episodes ?: progress ?: 0) else 0

    val minutesWatched: Long
        get() = if (type == MediaType.ANIME)
            consumedUnits * (durationPerEpisode ?: 0).toLong()
        else 0L

    val watchDate: LocalDate?
        get() {
            completedAt?.let { return it }
            startedAt?.let { return it }
            if (updatedAtEpoch == 0L) return null
            val instant: Instant = Instant.ofEpochSecond(updatedAtEpoch)
            return instant.atZone(ZoneOffset.UTC).toLocalDate()
        }
}

data class WrappedTopItem(
    val name: String,
    val count: Int,
    val averageScore: Double? = null,
)

data class WrappedStudioStat(
    val studio: WrappedStudio,
    val entriesCount: Int,
    val userAverageScore: Double,
)

data class HottestTakesStat(
    val media: WrappedEntry,
    val difference: Double,
)

//TODO: localized label
enum class HotTakeTier(val label: String) {
    LUKEWARM("barely a take"),
    MILD("a mildly annoying take"),
    SPICY("a spicy take"),
    HOT("a hot take"),
    WASABI("a WASABI LEVEL take")
}
val HottestTakesStat.tier: HotTakeTier get() = hotTakeTier(difference)

fun hotTakeTier(delta: Double): HotTakeTier = when {
    abs(delta) >= 75 -> HotTakeTier.WASABI
    abs(delta) >= 65 -> HotTakeTier.HOT
    abs(delta) >= 50 -> HotTakeTier.SPICY
    abs(delta) >= 30 -> HotTakeTier.MILD
    else -> HotTakeTier.LUKEWARM
}

enum class ObscurityBucket(val label: String) {
    MAINSTREAM("Mainstream"),
    NICHE("Niche"),
    OBSCURE("Obscure"),
    YOU_WATCHED_WHAT("You watched WHAT?")
}

data class WrappedObscurityBucketStat(
    val bucket: ObscurityBucket,
    val entries: List<WrappedEntry>,
    val percent: Double,
) {
    val count: Int
        get() = entries.size
}

data class WrappedObscurityStat(
    val sampleSize: Int = 0,
    val underCount: Int = 0,
    val underPercent: Double = 0.0,
    val buckets: List<WrappedObscurityBucketStat> = emptyList(),
)

private const val RECENCY_MIN_SAMPLE = 5

enum class EntryRecency { CURRENT, BACKLOG, UNKNOWN }

fun entryRecency(entry: WrappedEntry): EntryRecency {
    if (entry.type != MediaType.ANIME) return EntryRecency.UNKNOWN

    val watchDates = listOfNotNull(entry.startedAt, entry.completedAt).distinct()
    val mediaStart = entry.mediaStartDate ?: return EntryRecency.UNKNOWN
    if (watchDates.isEmpty()) return EntryRecency.UNKNOWN

    if (entry.mediaStatus == MediaStatus.RELEASING) {
        return if (watchDates.any { !it.isBefore(mediaStart) }) {
            EntryRecency.CURRENT
        } else {
            EntryRecency.UNKNOWN
        }
    }

    val mediaEnd = entry.mediaEndDate
        ?: mediaStart.takeIf { entry.format == MediaFormat.MOVIE }
        ?: return EntryRecency.UNKNOWN
    if (mediaEnd.isBefore(mediaStart)) return EntryRecency.UNKNOWN

    val currentEnd = mediaEnd.plusWeeks(2)
    return when {
        watchDates.any { !it.isBefore(mediaStart) && !it.isAfter(currentEnd) } ->
            EntryRecency.CURRENT
        watchDates.all { it.isAfter(currentEnd) } -> EntryRecency.BACKLOG
        else -> EntryRecency.UNKNOWN
    }
}

fun recencyPool(e: List<WrappedEntry>, want: EntryRecency): BadgeMeasure {
    val recencies = e.map { entryRecency(it) }
    val known = recencies.count { it != EntryRecency.UNKNOWN }
    if (known < RECENCY_MIN_SAMPLE) return BadgeMeasure(0)

    val pool = e.filterIndexed { i, _ -> recencies[i] == want }
    return BadgeMeasure(pool.size * 100 / known, pool)
}

data class WrappedTotals(
    val entriesCount: Int = 0,
    val completedCount: Int = 0,
    val droppedCount: Int = 0,
    val planningCount: Int = 0,
    val inProgressCount: Int = 0,
    val episodesWatched: Long = 0,
    val chaptersRead: Long = 0,
    val volumesRead: Long = 0,
    val minutesWatched: Long = 0,
    val rewatchedUnits: Int = 0,
    val scoredCount: Int = 0,
    val meanScore: Double = 0.0,
)

enum class WrappedBadgeTier { BRONZE, SILVER, GOLD, PLATINUM, DIAMOND }

data class WrappedBadge(
    val id: String,
    val title: String,
    val description: String,
    val tier: WrappedBadgeTier?,
    val metric: Int,
    val feature: WrappedEntry?,
)

data class WrappedResult(
    val period: WrappedPeriod,
    val periodLabel: String,
    val totals: WrappedTotals,
    val topGenres: List<WrappedTopItem> = emptyList(),
    val topStudios: List<WrappedStudioStat> = emptyList(),
    val topScoredStudios: List<WrappedStudioStat> = emptyList(),
    val topFormats: List<WrappedTopItem> = emptyList(),
    val topCountries: List<WrappedTopItem> = emptyList(),
    val topRated: List<WrappedEntry> = emptyList(),
    val hottestTakesOverrated: List<HottestTakesStat> = emptyList(),
    val hottestTakesUnderrated: List<HottestTakesStat> = emptyList(),
    val mostRewatched: List<WrappedEntry> = emptyList(),
    val longestCompleted: List<WrappedEntry> = emptyList(),
    val recencySampleSize: Int = 0,
    val backlogFraction: Double = 0.0,
    val currentFraction: Double = 0.0,
    val obscurity: WrappedObscurityStat = WrappedObscurityStat(),
    val badges: List<WrappedBadge> = emptyList(),
)