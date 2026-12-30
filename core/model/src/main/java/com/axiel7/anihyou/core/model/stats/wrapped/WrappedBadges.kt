package com.axiel7.anihyou.core.model.stats.wrapped

import com.axiel7.anihyou.core.model.maxValue
import com.axiel7.anihyou.core.model.media.CountryOfOrigin
import com.axiel7.anihyou.core.network.type.MediaListStatus
import com.axiel7.anihyou.core.network.type.ScoreFormat

data class BadgeMeasure(val count: Int, val pool: List<WrappedEntry> = emptyList())

data class WrappedBadgeTierDef(
    val tier: WrappedBadgeTier,
    val threshold: Int,
)

data class WrappedBadgeDef(
    val id: String,
    val title: String,
    val description: String,
    val tiers: List<WrappedBadgeTierDef>,
    val measure: (result: WrappedResult, entries: List<WrappedEntry>, scoreFormat: ScoreFormat) -> BadgeMeasure,
)

//TODO: localize
val defaultWrappedBadges = listOf(
    WrappedBadgeDef(
        id = "truck_kun",
        title = "Truck-kun's Best Friend",
        description = "Watched %d isekai",
        tiers = listOf(
            WrappedBadgeTierDef(WrappedBadgeTier.BRONZE, 3),
            WrappedBadgeTierDef(WrappedBadgeTier.SILVER, 10),
            WrappedBadgeTierDef(WrappedBadgeTier.GOLD, 25),
            WrappedBadgeTierDef(WrappedBadgeTier.PLATINUM, 50),
            WrappedBadgeTierDef(WrappedBadgeTier.DIAMOND, 100),
        ),
        measure = { _, e, _ ->
            val pool = e.filter { "Isekai" in it.genres }
            BadgeMeasure(pool.size, pool)
        }
    ),
    WrappedBadgeDef(
        id = "completionist",
        title = "Completionist",
        description = "Completed %d titles",
        tiers = listOf(
            WrappedBadgeTierDef(WrappedBadgeTier.BRONZE, 5),
            WrappedBadgeTierDef(WrappedBadgeTier.SILVER, 15),
            WrappedBadgeTierDef(WrappedBadgeTier.GOLD, 30),
            WrappedBadgeTierDef(WrappedBadgeTier.PLATINUM, 60),
            WrappedBadgeTierDef(WrappedBadgeTier.DIAMOND, 120),
        ),
        measure = { r, _, _ ->
            BadgeMeasure(
                count = r.totals.completedCount,
                pool = r.longestCompleted,
            )
        }
    ),
    WrappedBadgeDef(
        id = "couch_potato",
        title = "Certified Couch Potato",
        description = "%d days of anime watched",
        tiers = listOf(
            WrappedBadgeTierDef(WrappedBadgeTier.BRONZE, 1),
            WrappedBadgeTierDef(WrappedBadgeTier.SILVER, 3),
            WrappedBadgeTierDef(WrappedBadgeTier.GOLD, 7),
            WrappedBadgeTierDef(WrappedBadgeTier.PLATINUM, 15),
            WrappedBadgeTierDef(WrappedBadgeTier.DIAMOND, 30),
        ),
        measure = { r, _, _ -> BadgeMeasure((r.totals.minutesWatched / 1440).toInt()) }
    ),
    WrappedBadgeDef(
        id = "marathoner",
        title = "Marathon Runner",
        description = "Longest completed series: %d episodes",
        tiers = listOf(
            WrappedBadgeTierDef(WrappedBadgeTier.BRONZE, 12),
            WrappedBadgeTierDef(WrappedBadgeTier.SILVER, 24),
            WrappedBadgeTierDef(WrappedBadgeTier.GOLD, 50),
            WrappedBadgeTierDef(WrappedBadgeTier.PLATINUM, 100),
            WrappedBadgeTierDef(WrappedBadgeTier.DIAMOND, 200),
        ),
        measure = { _, e, _ ->
            val completed = e.filter { it.listStatus == MediaListStatus.COMPLETED }
            val longest = completed.maxOfOrNull { it.consumedUnits } ?: 0
            BadgeMeasure(longest, completed.sortedByDescending { it.consumedUnits })
        }
    ),
    WrappedBadgeDef(
        id = "rewatcher",
        title = "Once Is Never Enough",
        description = "%d episodes rewatched",
        tiers = listOf(
            WrappedBadgeTierDef(WrappedBadgeTier.BRONZE, 1),
            WrappedBadgeTierDef(WrappedBadgeTier.SILVER, 12),
            WrappedBadgeTierDef(WrappedBadgeTier.GOLD, 50),
            WrappedBadgeTierDef(WrappedBadgeTier.PLATINUM, 150),
            WrappedBadgeTierDef(WrappedBadgeTier.DIAMOND, 400),
        ),
        measure = { r, _, _ -> BadgeMeasure(r.totals.rewatchedUnits) }
    ),
    WrappedBadgeDef(
        id = "critic",
        title = "The Critic",
        description = "Scored %d titles",
        tiers = listOf(
            WrappedBadgeTierDef(WrappedBadgeTier.BRONZE, 5),
            WrappedBadgeTierDef(WrappedBadgeTier.SILVER, 15),
            WrappedBadgeTierDef(WrappedBadgeTier.GOLD, 40),
            WrappedBadgeTierDef(WrappedBadgeTier.PLATINUM, 80),
            WrappedBadgeTierDef(WrappedBadgeTier.DIAMOND, 150),
        ),
        measure = { _, e, _ ->
            val pool = e.filter { it.score > 0 }
            BadgeMeasure(pool.size, pool)
        }
    ),
    WrappedBadgeDef(
        id = "connoisseur",
        title = "Connoisseur",
        description = "Average score: %d%% of your scale",
        tiers = listOf(
            WrappedBadgeTierDef(WrappedBadgeTier.BRONZE, 70),
            WrappedBadgeTierDef(WrappedBadgeTier.SILVER, 75),
            WrappedBadgeTierDef(WrappedBadgeTier.GOLD, 80),
            WrappedBadgeTierDef(WrappedBadgeTier.PLATINUM, 85),
            WrappedBadgeTierDef(WrappedBadgeTier.DIAMOND, 90),
        ),
        measure = { r, _, scoreFormat ->
            BadgeMeasure(((r.totals.meanScore / scoreFormat.maxValue()) * 100).toInt())
        }
    ),
    WrappedBadgeDef(
        id = "heartbreaker",
        title = "Heartbreaker",
        description = "Dropped %d titles",
        tiers = listOf(
            WrappedBadgeTierDef(WrappedBadgeTier.BRONZE, 1),
            WrappedBadgeTierDef(WrappedBadgeTier.SILVER, 3),
            WrappedBadgeTierDef(WrappedBadgeTier.GOLD, 6),
            WrappedBadgeTierDef(WrappedBadgeTier.PLATINUM, 12),
            WrappedBadgeTierDef(WrappedBadgeTier.DIAMOND, 25),
        ),
        measure = { _, e, _ ->
            val pool = e.filter { it.listStatus == MediaListStatus.DROPPED }
            BadgeMeasure(pool.size, pool)
        }
    ),
    WrappedBadgeDef(
        id = "manhwa_addict",
        title = "Manhwa Addict",
        description = "Read %d Korean titles",
        tiers = listOf(
            WrappedBadgeTierDef(WrappedBadgeTier.BRONZE, 1),
            WrappedBadgeTierDef(WrappedBadgeTier.SILVER, 5),
            WrappedBadgeTierDef(WrappedBadgeTier.GOLD, 15),
            WrappedBadgeTierDef(WrappedBadgeTier.PLATINUM, 30),
            WrappedBadgeTierDef(WrappedBadgeTier.DIAMOND, 60),
        ),
        measure = { _, e, _ ->
            val pool = e.filter { it.countryOfOrigin == CountryOfOrigin.SOUTH_KOREA }
            BadgeMeasure(pool.size, pool)
        }
    ),
    WrappedBadgeDef(
        id = "fine_tuner",
        title = "The Fine Tuner",
        description = "Gave %d oddly precise scores",
        tiers = listOf(
            WrappedBadgeTierDef(WrappedBadgeTier.BRONZE, 1),
            WrappedBadgeTierDef(WrappedBadgeTier.SILVER, 3),
            WrappedBadgeTierDef(WrappedBadgeTier.GOLD, 6),
            WrappedBadgeTierDef(WrappedBadgeTier.PLATINUM, 12),
            WrappedBadgeTierDef(WrappedBadgeTier.DIAMOND, 25),
        ),
        measure = { _, e, _ ->
            val pool = e.filter { it.hasFineTunedScore() }
            BadgeMeasure(pool.size, pool)
        }
    ),
    WrappedBadgeDef(
        id = "backlog_watcher",
        title = "Backlog Watcher",
        description = "%d%% of your year was anime that finished airing long ago",
        tiers = listOf(
            WrappedBadgeTierDef(WrappedBadgeTier.BRONZE, 50),
            WrappedBadgeTierDef(WrappedBadgeTier.SILVER, 60),
            WrappedBadgeTierDef(WrappedBadgeTier.GOLD, 75),
            WrappedBadgeTierDef(WrappedBadgeTier.PLATINUM, 85),
            WrappedBadgeTierDef(WrappedBadgeTier.DIAMOND, 95),
        ),
        measure = { _, e, _ -> recencyPool(e, EntryRecency.BACKLOG) }
    ),
    WrappedBadgeDef(
        id = "keeping_up_with_the_times",
        title = "Keeping Up With The Times",
        description = "%d%% %% of your year was watched while airing or shortly after",
        tiers = listOf(
            WrappedBadgeTierDef(WrappedBadgeTier.BRONZE, 50),
            WrappedBadgeTierDef(WrappedBadgeTier.SILVER, 60),
            WrappedBadgeTierDef(WrappedBadgeTier.GOLD, 75),
            WrappedBadgeTierDef(WrappedBadgeTier.PLATINUM, 85),
            WrappedBadgeTierDef(WrappedBadgeTier.DIAMOND, 95),
        ),
        measure = { _, e, _ -> recencyPool(e, EntryRecency.CURRENT) }
    ),
)