package com.axiel7.anihyou.core.model.stats.wrapped

import com.axiel7.anihyou.core.model.stats.wrapped.content.WrappedThreshold
import com.axiel7.anihyou.core.network.type.ScoreFormat

enum class WrappedBadgeTier { BRONZE, SILVER, GOLD, PLATINUM, DIAMOND }

data class WrappedBadge(
    val id: String,
    val title: String,
    val description: String,
    val tier: WrappedBadgeTier?,
    val metric: Int,
    val feature: WrappedEntry?,
)

data class BadgeMeasure(
    val count: Int,
    val pool: List<WrappedEntry> = emptyList(),
    val enabled: Boolean = true,
)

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
    val feature: (pool: List<WrappedEntry>) -> WrappedEntry? = { pool ->
        pool.sortedByDescending { it.score }.take(3).randomOrNull()
    },
)

internal fun badgeTiers(thresholds: WrappedThreshold) = WrappedBadgeTier.entries.map { tier ->
    WrappedBadgeTierDef(tier, thresholds[tier])
}
