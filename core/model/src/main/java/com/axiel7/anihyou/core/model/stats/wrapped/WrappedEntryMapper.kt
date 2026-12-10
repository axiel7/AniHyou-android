package com.axiel7.anihyou.core.model.stats.wrapped

import com.axiel7.anihyou.core.model.media.CountryOfOrigin
import com.axiel7.anihyou.core.network.api.model.CountryOfOriginDto
import com.axiel7.anihyou.core.network.fragment.FuzzyDate
import com.axiel7.anihyou.core.network.fragment.WrappedMediaListEntry
import com.axiel7.anihyou.core.network.type.MediaType
import java.time.LocalDate

fun WrappedMediaListEntry.toWrappedEntry(): WrappedEntry? {
    val media = media ?: return null
    val basic = basicMediaListEntry
    val status = basic.status ?: return null
    val mediaType = media.basicMediaDetails.type ?: return null
    if (mediaType != MediaType.ANIME && mediaType != MediaType.MANGA) return null
    return WrappedEntry(
        mediaId = mediaId,
        title = media.basicMediaDetails.title?.userPreferred,
        coverUrl = media.coverImage?.large,
        coverColor = media.coverImage?.color,
        type = mediaType,
        format = media.basicMediaDetails.format,
        listStatus = status,
        genres = media.genres.orEmpty().filterNotNull(),
        studios = media.studios?.nodes.orEmpty().filterNotNull().map {
            WrappedStudio(
                id = it.id,
                name = it.name,
                isAnimationStudio = it.isAnimationStudio
            )
        },
        countryOfOrigin = when (media.countryOfOrigin) {
            CountryOfOriginDto.JAPAN -> CountryOfOrigin.JAPAN
            CountryOfOriginDto.SOUTH_KOREA -> CountryOfOrigin.SOUTH_KOREA
            CountryOfOriginDto.CHINA -> CountryOfOrigin.CHINA
            CountryOfOriginDto.TAIWAN -> CountryOfOrigin.TAIWAN
            null -> null
        },
        episodes = media.basicMediaDetails.episodes,
        chapters = media.basicMediaDetails.chapters,
        volumes = media.basicMediaDetails.volumes,
        durationPerEpisode = media.basicMediaDetails.duration,
        progress = basic.progress,
        progressVolumes = basic.progressVolumes,
        repeat = basic.repeat ?: 0,
        score = basic.score ?: 0.0,
        weightedScore = media.weightedScore,
        startedAt = basic.startedAt?.fuzzyDate?.toDate(),
        completedAt = basic.completedAt?.fuzzyDate?.toDate(),
        updatedAtEpoch = basic.updatedAt?.toLong() ?: 0L,
    )
}

private fun FuzzyDate.toDate(): LocalDate? {
    val y = year ?: return null
    val m = month ?: return null
    val d = day ?: return null
    val date: LocalDate = LocalDate.of(y, m, d)
    return date
}