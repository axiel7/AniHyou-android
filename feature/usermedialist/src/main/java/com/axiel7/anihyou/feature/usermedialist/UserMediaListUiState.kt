package com.axiel7.anihyou.feature.usermedialist

import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.graphics.Color
import com.axiel7.anihyou.core.base.state.UiState
import com.axiel7.anihyou.core.model.ItemsPerRow
import com.axiel7.anihyou.core.model.ListStyle
import com.axiel7.anihyou.core.model.TranslatorApp
import com.axiel7.anihyou.core.model.genre.GenresAndTagsForSearch
import com.axiel7.anihyou.core.model.media.CountryOfOrigin
import com.axiel7.anihyou.core.model.media.MediaFormatLocalizable
import com.axiel7.anihyou.core.network.fragment.CommonMediaListEntry
import com.axiel7.anihyou.core.network.type.MediaListSort
import com.axiel7.anihyou.core.network.type.MediaListStatus
import com.axiel7.anihyou.core.network.type.MediaStatus
import com.axiel7.anihyou.core.network.type.MediaType
import com.axiel7.anihyou.core.network.type.ScoreFormat

@Stable
data class UserMediaListUiState(
    val mediaType: MediaType,
    val lists: MutableMap<String, List<CommonMediaListEntry>> = mutableMapOf(),
    val orderedListNames: List<String> = emptyList(),
    val selectedListName: String? = null,
    val entries: SnapshotStateList<CommonMediaListEntry> = mutableStateListOf(),
    val mangaEntries: SnapshotStateList<CommonMediaListEntry> = mutableStateListOf(),
    val novelEntries: SnapshotStateList<CommonMediaListEntry> = mutableStateListOf(),
    val status: MediaListStatus? = null,
    val isMyList: Boolean = true,
    val showLowPriority: Boolean = false,
    val lowPriorityColor: Color? = null,
    val mediumPriorityColor: Color? = null,
    val highPriorityColor: Color? = null,
    val userId: Int? = null,
    val selectedItem: CommonMediaListEntry? = null,
    val sort: MediaListSort = MediaListSort.UPDATED_TIME_DESC,
    val listStyle: ListStyle = ListStyle.STANDARD,
    val scoreFormat: ScoreFormat = ScoreFormat.POINT_10,
    val itemsPerRow: ItemsPerRow = ItemsPerRow.DEFAULT,
    val isSearchActive: Boolean = false,
    val mediaFormat: MediaFormatLocalizable? = null,
    val mediaStatus: MediaStatus? = null,
    val country: CountryOfOrigin? = null,
    val year: Int? = null,
    val genresAndTagsForSearch: GenresAndTagsForSearch = GenresAndTagsForSearch(),
    val episodesChaptersRange: IntRange? = null,
    val durationVolumesRange: IntRange? = null,
    val showAdult: Boolean? = null,
    val query: String = "",
    val isFuzzySearchEnabled: Boolean = false,
    val isSearchSortModified: Boolean = false,
    val filteredEntriesCache: List<Pair<CommonMediaListEntry, Int>> = emptyList(),
    val separateNovelsAndManga: Boolean = false,
    val fetchFromNetwork: Boolean = false,
    val sortMenuExpanded: Boolean = false,
    val openNotesDialog: Boolean = false,
    val openSetScoreDialog: Boolean = false,
    val clearedFilters: Boolean = false,
    val translatorApp: TranslatorApp = TranslatorApp.DEFAULT,
    val scoreStep: Double = 1.0,
    val randomEntryId: Int? = null,
    val isLoadingRandom: Boolean = false,
    val isLoadingPlusOne: Boolean = false,
    val errorId: Int? = null,
    override val error: String? = null,
    override val isLoading: Boolean = true,
) : UiState() {
    override fun setError(value: String?) = copy(error = value)
    override fun setLoading(value: Boolean) = copy(isLoading = value)

    // we don't count `showAdult` here bc we want to treat it as a "hidden" filter
    val filterCount = listOfNotNull(
        mediaFormat,
        mediaStatus,
        country,
        year,
        episodesChaptersRange,
        durationVolumesRange,
    ).size + genresAndTagsForSearch.totalSize
}
