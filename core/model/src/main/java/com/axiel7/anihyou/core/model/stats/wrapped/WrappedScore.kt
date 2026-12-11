package com.axiel7.anihyou.core.model.stats.wrapped

import com.axiel7.anihyou.core.network.type.ScoreFormat

fun ScoreFormat.maxRawScore(): Double = when (this) {
    ScoreFormat.POINT_100 -> 100.0
    ScoreFormat.POINT_10, ScoreFormat.POINT_10_DECIMAL -> 10.0
    ScoreFormat.POINT_5 -> 5.0
    ScoreFormat.POINT_3 -> 3.0
    else -> 10.0
}

/**
 * Converts a score to percent.
 * @param score The score to convert
 * @return Percent of the score. POINT_3 returns -1 because of being too inaccurate for this format
 */
fun ScoreFormat.convertToPercent(score: Double): Double = when (this) {
    ScoreFormat.POINT_100,
    ScoreFormat.POINT_10,
    ScoreFormat.POINT_10_DECIMAL,
    ScoreFormat.POINT_5 -> (score / this.maxRawScore()) * 100.0
    ScoreFormat.POINT_3 -> -1.0
    else -> -1.0
}

fun WrappedEntry.hasFineTunedScore(): Boolean {
    if (score <= 0.0) return false
    val fraction = score - score.toInt()
    return fraction != 0.0 && fraction != 0.5
}