package com.axiel7.anihyou.feature.profile.stats.wrapped

import androidx.lifecycle.viewModelScope
import com.axiel7.anihyou.core.base.PagedResult
import com.axiel7.anihyou.core.common.viewmodel.UiStateViewModel
import com.axiel7.anihyou.core.domain.repository.DefaultPreferencesRepository
import com.axiel7.anihyou.core.domain.repository.MediaListRepository
import com.axiel7.anihyou.core.model.media.AnimeSeason
import com.axiel7.anihyou.core.model.stats.wrapped.WrappedAlgorithm
import com.axiel7.anihyou.core.model.stats.wrapped.WrappedEntry
import com.axiel7.anihyou.core.model.stats.wrapped.WrappedPeriod
import com.axiel7.anihyou.core.model.stats.wrapped.WrappedResult
import com.axiel7.anihyou.core.network.type.MediaSeason
import com.axiel7.anihyou.core.network.type.MediaType
import com.axiel7.anihyou.core.network.type.ScoreFormat
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.annotation.InjectedParam

class WrappedViewModel(
    @InjectedParam userId: Int,
    @InjectedParam year: Int,
    // null = yearly wrapped; a MediaSeason name = seasonal wrapped
    @InjectedParam season: String?,
    private val mediaListRepository: MediaListRepository,
    private val defaultPreferencesRepository: DefaultPreferencesRepository,
) : UiStateViewModel<WrappedUiState>() {

    override val initialState = WrappedUiState()

    val period: WrappedPeriod = season
        ?.let { s -> MediaSeason.entries.firstOrNull { it.name == s } }
        ?.let { WrappedPeriod.Season(AnimeSeason(year, it)) }
        ?: WrappedPeriod.Year(year)

    init {
        viewModelScope.launch {
            val scoreFormat = defaultPreferencesRepository.scoreFormat.first() ?: ScoreFormat.POINT_10
            val entries = mutableListOf<WrappedEntry>()
            entries += fetchAllChunks(userId, MediaType.ANIME)
            if (period is WrappedPeriod.Year) {
                entries += fetchAllChunks(userId, MediaType.MANGA)
            }
            val result = WrappedAlgorithm.build(period, entries, scoreFormat = scoreFormat)
            mutableUiState.update {
                it.copy(result = result, isLoading = false)
            }
        }
    }

    private suspend fun fetchAllChunks(
        userId: Int,
        mediaType: MediaType,
    ): List<WrappedEntry> {
        val all = mutableListOf<WrappedEntry>()
        var chunk = 1
        while (true) {
            val result = mediaListRepository
                .getWrappedMediaList(
                    userId = userId,
                    mediaType = mediaType,
                    fetchFromNetwork = true,
                    chunk = chunk,
                    perChunk = 500,
                )
                .first()
            when (result) {
                is PagedResult.Success -> {
                    all += result.list
                    if (!result.hasNextPage) break
                    chunk++
                }
                is PagedResult.Error -> {
                    mutableUiState.update { it.copy(error = result.message) }
                    break
                }
                PagedResult.Loading -> break
            }
        }
        return all
    }
}