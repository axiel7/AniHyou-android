package com.axiel7.anihyou.core.model.stats.wrapped

import com.axiel7.anihyou.core.model.maxValue
import com.axiel7.anihyou.core.network.type.ScoreFormat
import kotlin.math.abs
import kotlin.math.roundToInt

internal val percentConvertibleFormats = setOf(
    ScoreFormat.POINT_100,
    ScoreFormat.POINT_10,
    ScoreFormat.POINT_10_DECIMAL,
    ScoreFormat.POINT_5
)

/**
 * Converts a score on this format's scale to a percent (0-100).
 * @param score The score to convert
 * @throws IllegalArgumentException if this format has no percent mapping (POINT_3, UNKNOWN__)
 */
fun ScoreFormat.convertToPercent(score: Double): Double {
    require(this in percentConvertibleFormats) { "convertToPercent: unsupported score format $this" }
    return score / maxValue() * 100.0
}

private fun ScoreFormat.step(): Double? = when (this) {
    ScoreFormat.POINT_100,
    ScoreFormat.POINT_10,
    ScoreFormat.POINT_3 -> 1.0
    ScoreFormat.POINT_10_DECIMAL -> 0.1
    ScoreFormat.POINT_5 -> 0.5
    ScoreFormat.UNKNOWN__ -> null
}

internal fun WrappedEntry.distanceFromScoreStep(scoreFormat: ScoreFormat): Double {
    if (score <= 0.0) return 0.0
    val step = scoreFormat.step() ?: return 0.0
    val scaled = score / step
    return abs(scaled - scaled.roundToInt())
}

fun WrappedEntry.hasFineTunedScore(scoreFormat: ScoreFormat): Boolean =
    distanceFromScoreStep(scoreFormat) > 0.0001