package com.axiel7.anihyou.core.model.stats.wrapped.content

import com.axiel7.anihyou.core.model.maxValue
import com.axiel7.anihyou.core.model.media.CountryOfOrigin
import com.axiel7.anihyou.core.model.stats.wrapped.BadgeMeasure
import com.axiel7.anihyou.core.model.stats.wrapped.EntryRecency
import com.axiel7.anihyou.core.model.stats.wrapped.WrappedBadgeDef
import com.axiel7.anihyou.core.model.stats.wrapped.WrappedEntry
import com.axiel7.anihyou.core.model.stats.wrapped.badgeTiers
import com.axiel7.anihyou.core.model.stats.wrapped.distanceFromScoreStep
import com.axiel7.anihyou.core.model.stats.wrapped.entryRecency
import com.axiel7.anihyou.core.model.stats.wrapped.hasFineTunedScore
import com.axiel7.anihyou.core.network.type.MediaListStatus
import com.axiel7.anihyou.core.network.type.MediaType
import com.axiel7.anihyou.core.network.type.ScoreFormat
import java.time.LocalDate
import kotlin.math.abs

private const val RECENCY_MIN_SAMPLE = 5

private fun recencyPool(entries: List<WrappedEntry>, want: EntryRecency): BadgeMeasure {
    val recencies = entries.map { entryRecency(it) }
    val known = recencies.count { it != EntryRecency.UNKNOWN }
    if (known < RECENCY_MIN_SAMPLE) return BadgeMeasure(0)

    val pool = entries.filterIndexed { index, _ -> recencies[index] == want }
    return BadgeMeasure(pool.size * 100 / known, pool)
}

//TODO: localize
val defaultWrappedBadges = defaultWrappedBadges(WrappedThresholds())

fun defaultWrappedBadges(thresholds: WrappedThresholds) = listOf(
    WrappedBadgeDef(
        id = "truck_kun",
        title = "Truck-kun's Best Friend",
        description = "Watched %d isekai",
        tiers = badgeTiers(thresholds.truckKun),
        measure = { _, e, _ ->
            val pool = e.filter { it.hasConsumed && "Isekai" in it.genres }
            BadgeMeasure(pool.size, pool)
        }
    ),
    WrappedBadgeDef(
        id = "completionist",
        title = "Completionist",
        description = "Completed %d titles",
        tiers = badgeTiers(thresholds.completionist),
        measure = { _, e, _ ->
            val pool = e.filter {
                it.listStatus == MediaListStatus.COMPLETED && it.hasConsumed
            }
            BadgeMeasure(pool.size, pool)
        }
    ),
    WrappedBadgeDef(
        id = "couch_potato",
        title = "Certified Couch Potato",
        description = "%d days of anime watched",
        tiers = badgeTiers(thresholds.couchPotato),
        measure = { r, e, _ ->
            val pool = e.filter { it.type == MediaType.ANIME && it.hasConsumed }
                .sortedWith(
                    compareByDescending<WrappedEntry> { it.minutesWatched }
                        .thenBy { it.title ?: "" }
                        .thenBy { it.mediaId }
                )
            BadgeMeasure((r.totals.minutesWatched / 1440).toInt(), pool)
        },
        feature = { pool -> pool.firstOrNull() },
    ),
    WrappedBadgeDef(
        id = "marathoner",
        title = "Marathon Runner",
        description = "Longest completed series: %d episodes",
        tiers = badgeTiers(thresholds.marathoner),
        measure = { r, _, _ ->
            BadgeMeasure(
                count = r.longestCompleted.firstOrNull()?.episodeLength ?: 0,
                pool = r.longestCompleted,
            )
        },
        feature = { pool -> pool.firstOrNull() },
    ),
    WrappedBadgeDef(
        id = "rewatcher",
        title = "Once Is Never Enough",
        description = "%d episodes rewatched",
        tiers = badgeTiers(thresholds.rewatcher),
        measure = { _, e, _ ->
            val pool = e.filter {
                it.type == MediaType.ANIME && it.hasConsumed && it.repeat > 0
            }.sortedWith(
                compareByDescending<WrappedEntry> { it.repeat * (it.progress ?: 0) }
                    .thenBy { it.title ?: "" }
                    .thenBy { it.mediaId }
            )
            BadgeMeasure(
                count = pool.sumOf { it.repeat * (it.progress ?: 0) },
                pool = pool,
            )
        },
        feature = { pool -> pool.firstOrNull() },
    ),
    WrappedBadgeDef(
        id = "critic",
        title = "The Critic",
        description = "Scored %d titles",
        tiers = badgeTiers(thresholds.critic),
        measure = { _, e, _ ->
            val pool = e.filter { it.score > 0 }
            BadgeMeasure(pool.size, pool)
        }
    ),
    WrappedBadgeDef(
        id = "connoisseur",
        title = "Connoisseur",
        description = "Average score: %d%% of your scale",
        tiers = badgeTiers(thresholds.connoisseur),
        measure = { r, e, scoreFormat ->
            if (scoreFormat == ScoreFormat.UNKNOWN__) {
                BadgeMeasure(count = 0, enabled = false)
            } else {
                val pool = e.filter { it.score > 0 }
                    .sortedWith(
                        compareBy<WrappedEntry> { abs(it.score - r.totals.meanScore) }
                            .thenBy { it.title ?: "" }
                            .thenBy { it.mediaId }
                    )
                BadgeMeasure(
                    count = ((r.totals.meanScore / scoreFormat.maxValue()) * 100).toInt(),
                    pool = pool,
                )
            }
        },
        feature = { pool -> pool.firstOrNull() },
    ),
    WrappedBadgeDef(
        id = "heartbreaker",
        title = "Heartbreaker",
        description = "Dropped %d titles",
        tiers = badgeTiers(thresholds.heartbreaker),
        measure = { _, e, _ ->
            val pool = e.filter { it.listStatus == MediaListStatus.DROPPED }
            BadgeMeasure(pool.size, pool)
        }
    ),
    WrappedBadgeDef(
        id = "manhwa_addict",
        title = "Manhwa Addict",
        description = "Read %d Korean titles",
        tiers = badgeTiers(thresholds.manhwaAddict),
        measure = { _, e, _ ->
            val pool = e.filter {
                it.type == MediaType.MANGA &&
                        it.hasConsumed &&
                        it.countryOfOrigin == CountryOfOrigin.SOUTH_KOREA
            }
            BadgeMeasure(pool.size, pool)
        }
    ),
    WrappedBadgeDef(
        id = "fine_tuner",
        title = "The Fine Tuner",
        description = "Gave %d oddly precise scores",
        tiers = badgeTiers(thresholds.fineTuner),
        measure = { _, e, scoreFormat ->
            val pool = e.filter { it.hasFineTunedScore(scoreFormat) }
                .sortedWith(
                    compareByDescending<WrappedEntry> { it.distanceFromScoreStep(scoreFormat) }
                        .thenBy { it.title ?: "" }
                        .thenBy { it.mediaId }
                )
            BadgeMeasure(pool.size, pool)
        },
        feature = { pool -> pool.firstOrNull() },
    ),
    WrappedBadgeDef(
        id = "backlog_watcher",
        title = "Backlog Watcher",
        description = "%d%% of your year was anime that finished airing long ago",
        tiers = badgeTiers(thresholds.backlogWatcher),
        measure = { _, e, _ ->
            val measure = recencyPool(e, EntryRecency.BACKLOG)
            val pool = measure.pool.sortedWith(
                compareBy<WrappedEntry> { it.mediaEndDate ?: it.mediaStartDate ?: LocalDate.MAX }
                    .thenBy { it.title ?: "" }
                    .thenBy { it.mediaId }
            )
            measure.copy(pool = pool)
        },
        feature = { pool -> pool.firstOrNull() },
    ),
    WrappedBadgeDef(
        id = "keeping_up_with_the_times",
        title = "Keeping Up With The Times",
        description = "%d%% of your year was watched while airing or shortly after",
        tiers = badgeTiers(thresholds.keepingUpWithTheTimes),
        measure = { _, e, _ ->
            val measure = recencyPool(e, EntryRecency.CURRENT)
            val pool = measure.pool.sortedWith(
                compareByDescending<WrappedEntry> { it.watchDate ?: LocalDate.MIN }
                    .thenBy { it.title ?: "" }
                    .thenBy { it.mediaId }
            )
            measure.copy(pool = pool)
        },
        feature = { pool -> pool.firstOrNull() },
    ),
)
