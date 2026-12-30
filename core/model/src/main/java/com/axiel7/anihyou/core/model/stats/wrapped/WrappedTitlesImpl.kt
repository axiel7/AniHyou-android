package com.axiel7.anihyou.core.model.stats.wrapped

data class WrappedTitleDef(
    val id: String,
    val title: String,
    val description: (percent: Int, range: IntRange) -> String,
    val range: IntRange,
    val minSample: Int,
    val minPercent: Int,
    val feature: (pool: List<WrappedEntry>) -> WrappedEntry? = { pool ->
        pool.sortedByDescending { it.weightedScore }.take(3).randomOrNull()
    },
)
