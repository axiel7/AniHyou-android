package com.axiel7.anihyou.core.model.stats.wrapped

import com.axiel7.anihyou.core.model.maxValue
import com.axiel7.anihyou.core.network.type.MediaFormat
import com.axiel7.anihyou.core.network.type.MediaType
import com.axiel7.anihyou.core.network.type.ScoreFormat
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.roundToInt

data class WrappedInsight(
    val id: String,
    val title: String,
    val description: String,
    val payload: WrappedInsightPayload,
    val feature: WrappedEntry? = null,
)

sealed interface WrappedInsightPayload

enum class WrappedMediaClass(val title: String) {
    ANIME("Anime"),
    MANGA("Manga"),
    NOVEL("Novel");

    fun matches(entry: WrappedEntry): Boolean = when (this) {
        ANIME -> entry.type == MediaType.ANIME
        MANGA -> entry.type == MediaType.MANGA && entry.format != MediaFormat.NOVEL
        NOVEL -> entry.type == MediaType.MANGA && entry.format == MediaFormat.NOVEL
    }
}

enum class WrappedRaterLabel { GENEROUS, BALANCED, HARSH }

enum class WrappedAlignmentClassification {
    SAME_DIRECTION,
    SOMEWHAT_ALIGNED,
    LOOSELY_ALIGNED,
    OPPOSED,
    MIXED,
}

enum class WrappedInsightDimension { GENRE, FORMAT, STUDIO, TAG }

enum class WrappedComfortUnit { EPISODES, MOVIES }

enum class WrappedMediaLengthUnit { EPISODES, CHAPTERS, VOLUMES }

data class WrappedStudioLoyaltyPayload(
    val studio: WrappedStudio,
    val studioEntries: Int,
    val consumedEntries: Int,
    val percent: Int,
) : WrappedInsightPayload

data class WrappedStudioSoulmatePayload(
    val mostWatchedStudio: WrappedStudio,
    val mostWatchedEntries: Int,
    val highestRated: WrappedStudioStat,
    val scoreFormat: ScoreFormat,
) : WrappedInsightPayload

data class WrappedFormatPayload(
    val name: String,
    val count: Int,
    val percent: Int,
)

data class WrappedFormatRebelPayload(
    val mediaClass: WrappedMediaClass,
    val formats: List<WrappedFormatPayload>,
) : WrappedInsightPayload

data class WrappedCommunityAlignmentPayload(
    val sampleSize: Int,
    val correlation: Double,
    val classification: WrappedAlignmentClassification,
    val agreementCount: Int,
    val agreementPercent: Int,
    val agreementTolerancePoints: Double,
    val mediaClasses: Set<WrappedMediaClass>,
) : WrappedInsightPayload

data class WrappedScoreDistributionPayload(
    val sampleSize: Int,
    val highScoreCount: Int,
    val highScorePercent: Int,
    val highScoreMinPercent: Double,
    val meanPercent: Double,
    val raterLabel: WrappedRaterLabel,
    val scoreFormat: ScoreFormat,
    val mediaClasses: Set<WrappedMediaClass>,
) : WrappedInsightPayload

data class WrappedGenrePayload(
    val name: String,
    val entriesCount: Int,
)

data class WrappedRatedGenrePayload(
    val name: String,
    val entriesCount: Int,
    val sampleSize: Int,
    val averagePercent: Double,
)

data class WrappedGenrePlotTwistPayload(
    val mostWatched: WrappedGenrePayload,
    val highestRated: WrappedRatedGenrePayload?,
    val mediaClasses: Set<WrappedMediaClass>,
) : WrappedInsightPayload

data class WrappedTagStatPayload(
    val tagId: Int,
    val name: String,
    val entriesCount: Int,
)

data class WrappedRatedTagStatPayload(
    val tagId: Int,
    val name: String,
    val entriesCount: Int,
    val sampleSize: Int,
    val averagePercent: Double,
)

data class WrappedTagPlotTwistPayload(
    val mostWatched: WrappedTagStatPayload,
    val highestRated: WrappedRatedTagStatPayload?,
    val mediaClasses: Set<WrappedMediaClass>,
    val minRank: Int,
) : WrappedInsightPayload

data class WrappedHiddenGemPayload(
    val scorePercent: Double,
    val popularity: Int,
) : WrappedInsightPayload

data class WrappedGuiltyPleasurePayload(
    val userScorePercent: Double,
    val communityScorePercent: Double,
    val differencePoints: Double,
    val popularity: Int,
) : WrappedInsightPayload

data class WrappedTimePayload(
    val id: String,
    val name: String,
    val minutes: Long,
)

data class WrappedTimeWellSpentPayload(
    val studio: WrappedTimePayload?,
    val genre: WrappedTimePayload?,
    val format: WrappedTimePayload?,
    val tag: WrappedTimePayload?,
) : WrappedInsightPayload

data class WrappedMediaLength(
    val value: Int,
    val unit: WrappedMediaLengthUnit,
)

data class WrappedBacklogNemesisPayload(
    val mediaClass: WrappedMediaClass,
    val createdAt: LocalDate?,
    val releaseDate: LocalDate?,
    val length: WrappedMediaLength?,
) : WrappedInsightPayload

data class WrappedDropoutDetectivePayload(
    val dimension: WrappedInsightDimension,
    val id: String,
    val name: String,
    val dropped: Int,
    val resolvedCount: Int,
    val rate: Double,
    val mediaClasses: Set<WrappedMediaClass>,
) : WrappedInsightPayload

data class WrappedComfortWatchPayload(
    val unit: WrappedComfortUnit,
    val dimension: WrappedInsightDimension,
    val id: String,
    val name: String,
    val units: Int,
) : WrappedInsightPayload

data class WrappedInsightContext(
    val result: WrappedResult,
    val entries: List<WrappedEntry>,
    val allEntries: List<WrappedEntry>,
    val scoreFormat: ScoreFormat,
)

data class WrappedInsightContent(
    val description: String,
    val payload: WrappedInsightPayload,
    val feature: WrappedEntry? = null,
)

data class WrappedInsightDef(
    val id: String,
    val title: String,
    val build: (context: WrappedInsightContext) -> WrappedInsightContent?,
)

internal data class ScoredEntry(
    val entry: WrappedEntry,
    val percent: Double,
)

internal data class NamedEntries(
    val name: String,
    val entries: List<WrappedEntry>,
    val id: String = name,
)

private data class StudioEntry(
    val id: Int,
    val name: String,
    val entry: WrappedEntry,
)

internal fun mediaClasses(entries: List<WrappedEntry>): Set<WrappedMediaClass> =
    WrappedMediaClass.entries.filter { mediaClass ->
        entries.any { mediaClass.matches(it) }
    }.toSet()

internal fun mediaScope(entries: List<WrappedEntry>): String {
    val classes = mediaClasses(entries)
    return if (classes.isEmpty()) {
        "Unknown media"
    } else {
        classes.joinToString(" + ") { it.title }
    }
}

internal fun WrappedEntry.scorePercent(scoreFormat: ScoreFormat): Double? {
    if (!hasConsumed || score <= 0.0 || scoreFormat == ScoreFormat.UNKNOWN__) return null
    return score / scoreFormat.maxValue() * 100.0
}

internal fun Double.compact(): String {
    val rounded = roundToInt()
    return if (abs(this - rounded) < 0.0001) rounded.toString() else toString()
}

internal fun groupByName(
    entries: List<WrappedEntry>,
    selector: (WrappedEntry) -> List<String>,
): List<NamedEntries> = entries
    .flatMap { entry -> selector(entry).distinct().map { name -> name to entry } }
    .groupBy({ it.first }, { it.second })
    .map { (name, groupedEntries) -> NamedEntries(name, groupedEntries) }

internal fun groupStudiosById(entries: List<WrappedEntry>): List<NamedEntries> = entries
    .flatMap { entry ->
        entry.studios.filter { it.isAnimationStudio }.distinctBy { it.id }.map { studio ->
            StudioEntry(studio.id, studio.name, entry)
        }
    }
    .groupBy({ it.id }, { it.name to it.entry })
    .map { (id, values) ->
        NamedEntries(
            name = values.first().first,
            entries = values.map { it.second },
            id = id.toString(),
        )
    }

internal fun groupTagsById(
    entries: List<WrappedEntry>,
    minRank: Int,
): List<NamedEntries> = entries
    .flatMap { entry ->
        entry.tags.filter { it.rank >= minRank }.distinctBy { it.id }.map { tag ->
            tag to entry
        }
    }
    .groupBy({ it.first.id }, { it.first.name to it.second })
    .map { (id, values) ->
        NamedEntries(
            name = values.first().first,
            entries = values.map { it.second },
            id = id.toString(),
        )
    }

internal fun List<WrappedEntry>.featuredEntry(): WrappedEntry? = sortedWith(
    compareByDescending<WrappedEntry> { it.score }
        .thenBy { it.title ?: "" }
        .thenBy { it.mediaId }
).firstOrNull()

internal fun List<ScoredEntry>.featuredScoredEntry(): WrappedEntry? = sortedWith(
    compareByDescending<ScoredEntry> { it.percent }
        .thenBy { it.entry.title ?: "" }
        .thenBy { it.entry.mediaId }
).firstOrNull()?.entry

internal fun formatLabel(name: String): String = when (name) {
    "TV" -> "TV"
    "TV_SHORT" -> "TV Short"
    "MOVIE" -> "Movie"
    "ONA" -> "ONA"
    "OVA" -> "OVA"
    "ONE_SHOT" -> "One-shot"
    "UNKNOWN__" -> "Unknown"
    else -> name.lowercase().replace('_', ' ').replaceFirstChar { it.uppercase() }
}

internal fun Long.formatDuration(): String = when {
    this < 60 -> "$this min"
    this < 1440 -> "%.1f hours".format(this / 60.0)
    else -> "%.1f days".format(this / 1440.0)
}

internal fun String.payloadDimension(): WrappedInsightDimension = when (lowercase()) {
    "genre" -> WrappedInsightDimension.GENRE
    "format" -> WrappedInsightDimension.FORMAT
    "studio" -> WrappedInsightDimension.STUDIO
    "tag" -> WrappedInsightDimension.TAG
    else -> error("Unknown insight dimension: $this")
}
