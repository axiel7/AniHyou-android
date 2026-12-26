package com.axiel7.anihyou.feature.settings.customlists

import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.lifecycle.viewModelScope
import com.axiel7.anihyou.core.base.DataResult
import com.axiel7.anihyou.core.common.viewmodel.UiStateViewModel
import com.axiel7.anihyou.core.domain.repository.DefaultPreferencesRepository
import com.axiel7.anihyou.core.domain.repository.UserRepository
import com.axiel7.anihyou.core.model.user.CustomList
import com.axiel7.anihyou.core.network.type.MediaType
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.collections.filterNotNull
import kotlin.collections.orEmpty
import kotlin.run

class CustomListsViewModel(
    private val userRepository: UserRepository,
    private val defaultPreferencesRepository: DefaultPreferencesRepository,
) : UiStateViewModel<CustomListsUiState>(), CustomListsEvent {

    override val initialState = CustomListsUiState()

    private var preReorderAnimeLists: List<CustomList>? = null
    private var preReorderMangaLists: List<CustomList>? = null

    override fun onListAdded(list: String, mediaType: MediaType) {
        mutableUiState.value.run {
            if (mediaType == MediaType.ANIME) {
                animeLists.add(CustomList(list = null, localName = list, localOnly = true))
            } else if (mediaType == MediaType.MANGA) {
                mangaLists.add(CustomList(list = null, localName = list, localOnly = true))
            }
        }
    }

    private fun removeFromList(list: CustomList, type: MediaType) {
        mutableUiState.value.run {
            if (type == MediaType.ANIME) {
                animeLists.remove(list)
            } else if (type == MediaType.MANGA) {
                mangaLists.remove(list)
            }
        }
    }

    override fun onListRemoved(list: CustomList, mediaType: MediaType) {
        val remoteName = list.list
        if (list.localOnly || remoteName == null) {
            removeFromList(list, mediaType)
            return // return early because list is only locally made and not remotely saved
        }

        viewModelScope.launch {
            mutableUiState.update { it.copy(isLoading = true) }
            userRepository.deleteCustomList(
                customList = remoteName,
                mediaType = mediaType,
            ).let { result ->
                // check if request is successful and actually deleted the list
                if (result is DataResult.Success && result.data) {
                    removeFromList(list, mediaType)

                    when (mediaType) {
                        MediaType.ANIME -> {
                            defaultPreferencesRepository.saveAnimeCustomLists(
                                mutableUiState.value.animeLists.map { it.name }
                            )
                        }
                        MediaType.MANGA -> {
                            defaultPreferencesRepository.saveMangaCustomLists(
                                mutableUiState.value.mangaLists.map { it.name }
                            )
                        }
                        MediaType.UNKNOWN__ -> {}
                    }

                    mutableUiState.update { it.copy(isLoading = false) }
                } else {
                    mutableUiState.update { result.toUiState() }
                }
            }
        }
    }

    override fun onListEdited(prev: CustomList, new: String, mediaType: MediaType) {
        mutableUiState.value.run {
            if (mediaType == MediaType.ANIME) {
                val index = animeLists.indexOf(prev)
                if (index != -1) {
                    animeLists[index] = animeLists[index].copy(
                        changedLocally = true,
                        localName = new,
                    )
                }
            } else if (mediaType == MediaType.MANGA) {
                val index = mangaLists.indexOf(prev)
                if (index != -1) {
                    mangaLists[index] = mangaLists[index].copy(
                        changedLocally = true,
                        localName = new,
                    )
                }
            }
        }
    }

    override fun onToggleReorder() {
        if (uiState.value.isReordering) {
            preReorderAnimeLists?.let { saved ->
                mutableUiState.value.animeLists.apply {
                    clear()
                    addAll(saved)
                }
            }
            preReorderMangaLists?.let { saved ->
                mutableUiState.value.mangaLists.apply {
                    clear()
                    addAll(saved)
                }
            }
            preReorderAnimeLists = null
            preReorderMangaLists = null
        } else {
            preReorderAnimeLists = mutableUiState.value.animeLists.toList()
            preReorderMangaLists = mutableUiState.value.mangaLists.toList()
        }
        mutableUiState.update { it.copy(isReordering = !uiState.value.isReordering) }
    }

    override fun onMove(mediaType: MediaType, from: Int, to: Int) {
        fun SnapshotStateList<*>.updateOrder() {
            add(to, removeAt(from))
        }

        with(uiState.value) {
            when (mediaType) {
                MediaType.ANIME -> animeLists.updateOrder()
                MediaType.MANGA -> mangaLists.updateOrder()
                else -> {}
            }
        }
    }

    override fun updateCustomLists() {
        viewModelScope.launch {
            mutableUiState.update { it.copy(isLoading = true) }

            val animeList = mutableUiState.value.animeLists.map { it.name }
            val mangaList = mutableUiState.value.mangaLists.map { it.name }

            userRepository.updateCustomLists(
                animeList = animeList,
                mangaList = mangaList,
            ).let { result ->
                if (result is DataResult.Success) {
                    val savedAnime = result.data?.mediaListOptions?.animeList?.customLists?.filterNotNull().orEmpty()
                    val savedManga = result.data?.mediaListOptions?.mangaList?.customLists?.filterNotNull().orEmpty()

                    defaultPreferencesRepository.saveAnimeCustomLists(savedAnime)
                    defaultPreferencesRepository.saveMangaCustomLists(savedManga)

                    mutableUiState.value.run {
                        animeLists.apply {
                            clear()
                            addAll(savedAnime.map { CustomList(list = it) })
                        }
                        mangaLists.apply {
                            clear()
                            addAll(savedManga.map { CustomList(list = it) })
                        }
                    }
                    preReorderAnimeLists = null
                    preReorderMangaLists = null
                    mutableUiState.update { it.copy(isReordering = false) }
                } else {
                    mutableUiState.update { result.toUiState() }
                }
            }
            mutableUiState.update { it.copy(isLoading = false) }
        }
    }

    init {
        viewModelScope.launch {
            defaultPreferencesRepository.animeCustomLists
                .filterNotNull()
                .first().let { value ->
                    mutableUiState.value.animeLists.apply {
                        clear()
                        addAll(value.map { CustomList(list = it) })
                    }
                }
        }
        viewModelScope.launch {
            defaultPreferencesRepository.mangaCustomLists
                .filterNotNull()
                .first().let { value ->
                    mutableUiState.value.mangaLists.apply {
                        clear()
                        addAll(value.map { CustomList(list = it) })
                    }
                }
        }
    }
}