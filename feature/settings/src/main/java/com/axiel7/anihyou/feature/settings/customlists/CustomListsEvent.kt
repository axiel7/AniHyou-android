package com.axiel7.anihyou.feature.settings.customlists

import androidx.compose.runtime.Immutable
import com.axiel7.anihyou.core.base.event.UiEvent
import com.axiel7.anihyou.core.model.user.CustomList
import com.axiel7.anihyou.core.network.type.MediaType

@Immutable
interface CustomListsEvent : UiEvent {
    fun onListAdded(list: String, mediaType: MediaType)
    fun onListRemoved(list: CustomList, mediaType: MediaType)
    fun onListEdited(prev: CustomList, new: String, mediaType: MediaType)
    fun onToggleReorder()
    fun onMove(mediaType: MediaType, from: Int, to: Int)
    fun updateCustomLists()
}