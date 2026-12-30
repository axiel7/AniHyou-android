package com.axiel7.anihyou.core.model.stats.wrapped

import com.axiel7.anihyou.core.network.type.ScoreFormat

data class WrappedTitleDef(
    val id: String,
    val title: String,
    val description: (measure: BadgeMeasure) -> String,
    val measure: (entries: List<WrappedEntry>, scoreFormat: ScoreFormat) -> BadgeMeasure,
    val feature: (pool: List<WrappedEntry>) -> WrappedEntry? = { pool ->
        pool.sortedByDescending { it.weightedScore }.take(3).randomOrNull()
    },
)
