package com.axiel7.anihyou.core.model.stats.wrapped

import com.axiel7.anihyou.core.model.maxValue
import com.axiel7.anihyou.core.network.type.ScoreFormat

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

fun WrappedEntry.hasFineTunedScore(): Boolean {
    if (score <= 0.0) return false
    val fraction = score - score.toInt()
    return fraction != 0.0 && fraction != 0.5
}