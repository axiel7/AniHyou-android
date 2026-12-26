package com.axiel7.anihyou.feature.settings.customlists

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.snapshots.SnapshotStateList
import com.axiel7.anihyou.core.network.type.MediaType
import com.axiel7.anihyou.core.base.state.UiState
import com.axiel7.anihyou.core.model.user.CustomList

@Immutable
data class CustomListsUiState(
    val animeLists: SnapshotStateList<CustomList> = mutableStateListOf(),
    val mangaLists: SnapshotStateList<CustomList> = mutableStateListOf(),
    val isReordering: Boolean = false,
    override val isLoading: Boolean = false,
    override val error: String? = null,
): UiState() {
    override fun setLoading(value: Boolean) = copy(isLoading = value)
    override fun setError(value: String?) = copy(error = value)

    fun customLists(type: MediaType) = when (type) {
        MediaType.ANIME -> animeLists
        MediaType.MANGA -> mangaLists
        else -> null
    }
}