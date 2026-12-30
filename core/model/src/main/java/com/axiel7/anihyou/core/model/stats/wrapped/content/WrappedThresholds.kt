package com.axiel7.anihyou.core.model.stats.wrapped.content

import com.axiel7.anihyou.core.model.stats.wrapped.WrappedBadgeTier

data class WrappedThreshold(
    val bronze: Int,
    val silver: Int,
    val gold: Int,
    val platinum: Int,
    val diamond: Int,
) {
    operator fun get(tier: WrappedBadgeTier): Int = when (tier) {
        WrappedBadgeTier.BRONZE -> bronze
        WrappedBadgeTier.SILVER -> silver
        WrappedBadgeTier.GOLD -> gold
        WrappedBadgeTier.PLATINUM -> platinum
        WrappedBadgeTier.DIAMOND -> diamond
    }
}

data class WrappedTitleThreshold(
    val minScore: Int,
    val maxScore: Int,
    val minSample: Int,
    val minPercent: Int,
)

data class WrappedObscurityThreshold(
    val mainstreamMin: Int,
    val nicheMin: Int,
    val obscureMin: Int,
    val underMax: Int,
)

data class WrappedThresholds(
    val truckKun: WrappedThreshold = WrappedThreshold(3, 10, 25, 50, 100),
    val completionist: WrappedThreshold = WrappedThreshold(5, 15, 30, 60, 120),
    val couchPotato: WrappedThreshold = WrappedThreshold(1, 3, 7, 15, 30),
    val marathoner: WrappedThreshold = WrappedThreshold(12, 24, 50, 100, 200),
    val rewatcher: WrappedThreshold = WrappedThreshold(1, 12, 50, 150, 400),
    val critic: WrappedThreshold = WrappedThreshold(5, 15, 40, 80, 150),
    val connoisseur: WrappedThreshold = WrappedThreshold(70, 75, 80, 85, 90),
    val heartbreaker: WrappedThreshold = WrappedThreshold(1, 3, 6, 12, 25),
    val manhwaAddict: WrappedThreshold = WrappedThreshold(1, 5, 15, 30, 60),
    val fineTuner: WrappedThreshold = WrappedThreshold(1, 3, 6, 12, 25),
    val backlogWatcher: WrappedThreshold = WrappedThreshold(50, 60, 75, 85, 95),
    val keepingUpWithTheTimes: WrappedThreshold = WrappedThreshold(50, 60, 75, 85, 95),
    val trashEnjoyer: WrappedTitleThreshold = WrappedTitleThreshold(0, 60, 5, 70),
    val michelin: WrappedTitleThreshold = WrappedTitleThreshold(90, 100, 5, 70),
    val obscurity: WrappedObscurityThreshold = WrappedObscurityThreshold(100_000, 25_000, 10_000, 10_000),
)
