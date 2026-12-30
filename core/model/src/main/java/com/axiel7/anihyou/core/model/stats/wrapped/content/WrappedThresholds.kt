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

data class WrappedCommunityAlignmentThreshold(
    val minSample: Int = 5,
    val agreementTolerancePoints: Double = 10.0,
    val strongCorrelation: Double = 0.7,
    val moderateCorrelation: Double = 0.4,
    val weakCorrelation: Double = 0.2,
    val opposedCorrelation: Double = -0.4,
)

data class WrappedScoreDistributionThreshold(
    val minSample: Int = 5,
    val highScoreMinPercent: Double = 80.0,
    val generousMeanPercent: Double = 70.0,
    val harshMeanPercent: Double = 50.0,
)

data class WrappedGenreInsightThreshold(
    val minRatedSample: Int = 3,
)

data class WrappedHiddenGemThreshold(
    val minScorePercent: Double = 80.0,
    val maxPopularity: Int = 10_000,
)

data class WrappedGuiltyPleasureThreshold(
    val minScorePercent: Double = 80.0,
    val minDifference: Double = 30.0,
    val maxPopularity: Int = 25_000,
)

data class WrappedDropoutInsightThreshold(
    val minSample: Int = 3,
    val minDropped: Int = 2,
)

data class WrappedTagThresholds(
    val minRank: Int = 50,
    val protagonistMinSample: Int = 5,
    val protagonistMinPercent: Int = 60,
    val tagTitleMinSample: Int = 5,
    val ensembleMinPercent: Int = 40,
    val antiHeroMinPercent: Int = 40,
    val tagPlotTwistMinRatedSample: Int = 3,
)

data class WrappedInsightThresholds(
    val communityAlignment: WrappedCommunityAlignmentThreshold = WrappedCommunityAlignmentThreshold(),
    val scoreDistribution: WrappedScoreDistributionThreshold = WrappedScoreDistributionThreshold(),
    val genre: WrappedGenreInsightThreshold = WrappedGenreInsightThreshold(),
    val hiddenGem: WrappedHiddenGemThreshold = WrappedHiddenGemThreshold(),
    val guiltyPleasure: WrappedGuiltyPleasureThreshold = WrappedGuiltyPleasureThreshold(),
    val dropout: WrappedDropoutInsightThreshold = WrappedDropoutInsightThreshold(),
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
    val tags: WrappedTagThresholds = WrappedTagThresholds(),
    val insights: WrappedInsightThresholds = WrappedInsightThresholds(),
)
