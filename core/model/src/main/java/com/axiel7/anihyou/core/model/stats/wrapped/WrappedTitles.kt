package com.axiel7.anihyou.core.model.stats.wrapped

data class WrappedTitleDef(
    val id: String,
    val title: String,
    val description: String,
    val range: IntRange,
    val minSample: Int = 5,
    val minPercent: Int = 70,
)

//TODO: localize
val defaultWrappedTitles = listOf(
    WrappedTitleDef(
        id = "trash_enjoyer",
        title = "Trash Enjoyer",
        description = "%d%% of what you watched scores 60 or lower",
        range = 0..60,
    ),
    WrappedTitleDef(
        id = "michelin",
        title = "Michelin Inspector",
        description = "%d%% of what you watched scores 90 or higher",
        range = 90..100,
    ),
)