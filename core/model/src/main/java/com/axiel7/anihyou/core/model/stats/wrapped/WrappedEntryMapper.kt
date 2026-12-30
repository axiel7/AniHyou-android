package com.axiel7.anihyou.core.model.stats.wrapped

import com.axiel7.anihyou.core.model.media.CountryOfOrigin
import com.axiel7.anihyou.core.network.api.model.CountryOfOriginDto
import com.axiel7.anihyou.core.network.api.model.toLocalDate
import com.axiel7.anihyou.core.network.fragment.WrappedMediaListEntry
import com.axiel7.anihyou.core.network.type.MediaType
import com.axiel7.anihyou.core.network.type.ScoreFormat

fun WrappedMediaListEntry.toWrappedEntry(scoreFormat: ScoreFormat? = null): WrappedEntry? {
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
        tags = media.tags.orEmpty().filterNotNull().map {
            WrappedTag(
                id = it.id,
                name = it.name,
                rank = it.rank ?: 0,
            )
        },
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
        scoreFormat = scoreFormat,
        weightedScore = media.weightedScore,
        popularity = media.popularity,
        mediaStatus = media.status,
        mediaStartDate = media.startDate?.fuzzyDate?.toLocalDate(),
        mediaEndDate = media.endDate?.fuzzyDate?.toLocalDate(),
        startedAt = basic.startedAt?.fuzzyDate?.toLocalDate(),
        completedAt = basic.completedAt?.fuzzyDate?.toLocalDate(),
        updatedAtEpoch = basic.updatedAt?.toLong() ?: 0L,
        createdAtEpoch = basic.createdAt?.toLong() ?: 0L,
    )
}