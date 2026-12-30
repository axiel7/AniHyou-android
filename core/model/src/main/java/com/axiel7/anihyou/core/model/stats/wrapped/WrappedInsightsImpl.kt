package com.axiel7.anihyou.core.model.stats.wrapped

data class WrappedInsight(
    val id: String,
    val title: String,
    val description: String,
    val feature: WrappedEntry? = null,
)

fun interface WrappedInsightDef {
    fun build(result: WrappedResult, entries: List<WrappedEntry>): WrappedInsight?
}
