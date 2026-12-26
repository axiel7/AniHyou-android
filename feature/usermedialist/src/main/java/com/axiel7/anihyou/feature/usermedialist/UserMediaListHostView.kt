package com.axiel7.anihyou.feature.usermedialist

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.axiel7.anihyou.core.common.utils.DateUtils
import com.axiel7.anihyou.core.model.ListStyle
import com.axiel7.anihyou.core.model.NovelTab
import com.axiel7.anihyou.core.model.media.CountryOfOrigin
import com.axiel7.anihyou.core.model.media.MediaFormatLocalizable
import com.axiel7.anihyou.core.model.media.icon
import com.axiel7.anihyou.core.model.media.localized
import com.axiel7.anihyou.core.network.type.MediaStatus
import com.axiel7.anihyou.core.network.type.MediaType
import com.axiel7.anihyou.core.resources.R
import com.axiel7.anihyou.core.ui.common.LocalNavActionManager
import com.axiel7.anihyou.core.ui.common.navigation.Route
import com.axiel7.anihyou.core.ui.common.rememberSnackbarManager
import com.axiel7.anihyou.core.ui.composables.chip.FilterChipWithMenu
import com.axiel7.anihyou.core.ui.composables.chip.MediaSearchDurationVolumesChip
import com.axiel7.anihyou.core.ui.composables.chip.MediaSearchEpisodesChaptersChip
import com.axiel7.anihyou.core.ui.composables.common.ErrorDialogHandler
import com.axiel7.anihyou.core.ui.composables.common.ErrorTextButton
import com.axiel7.anihyou.core.ui.composables.common.TriFilterChip
import com.axiel7.anihyou.core.ui.composables.common.singleClick
import com.axiel7.anihyou.core.ui.composables.list.rememberIsScrollingUp
import com.axiel7.anihyou.core.ui.theme.AniHyouTheme
import com.axiel7.anihyou.feature.editmedia.EditMediaSheet
import com.axiel7.anihyou.feature.editmedia.composables.SetScoreDialog
import com.axiel7.anihyou.feature.genrestags.composables.SearchGenresTagsChips
import com.axiel7.anihyou.feature.usermedialist.composables.ListSelectSheet
import com.axiel7.anihyou.feature.usermedialist.composables.NotesDialog
import com.axiel7.anihyou.feature.usermedialist.search.TopSearchBar
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinActivityViewModel
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun UserMediaListHostView(
    arguments: Route.UserMediaList,
    defaultNovelTab: NovelTab,
    isCompactScreen: Boolean,
    modifier: Modifier = Modifier,
) {
    val key = "${arguments.mediaType}${arguments.userId}"
    val viewModel: UserMediaListViewModel = if (arguments.userId == 0)
        koinActivityViewModel(key = key) { parametersOf(arguments) }
    else koinViewModel(key = key) { parametersOf(arguments) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    UserMediaListHostContent(
        uiState = uiState,
        defaultNovelTab = defaultNovelTab,
        event = viewModel,
        isCompactScreen = isCompactScreen,
        modifier = modifier,
    )
}

@Composable
private fun UserMediaListHostContent(
    uiState: UserMediaListUiState,
    defaultNovelTab: NovelTab,
    event: UserMediaListEvent?,
    isCompactScreen: Boolean,
    modifier: Modifier = Modifier,
) {
    val navActionManager = LocalNavActionManager.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val snackbarManager = rememberSnackbarManager(scope)
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior()

    val isGrid = uiState.listStyle == ListStyle.GRID || !isCompactScreen
    val listState = rememberLazyListState()
    val gridState = rememberLazyGridState()
    val isScrollingUp by if (isGrid) gridState.rememberIsScrollingUp()
    else listState.rememberIsScrollingUp()

    val bottomBarPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    var showListsSheet by rememberSaveable { mutableStateOf(false) }
    var showEditSheet by rememberSaveable { mutableStateOf(false) }
    var isSearchFocused by rememberSaveable { mutableStateOf(false) }

    val textFieldState = rememberTextFieldState()

    LaunchedEffect(textFieldState) {
        snapshotFlow { textFieldState.text.toString() }
            .collectLatest { query ->
                event?.setQuery(query)
            }
    }

    if (uiState.openNotesDialog) {
        NotesDialog(
            note = uiState.selectedItem?.basicMediaListEntry?.notes.orEmpty(),
            translatorApp = uiState.translatorApp,
            onDismiss = { event?.toggleNotesDialog(false) }
        )
    }

    if (uiState.openSetScoreDialog) {
        SetScoreDialog(
            onDismiss = { event?.toggleScoreDialog(false) },
            onConfirm = { event?.setScore(it) },
            increments = uiState.scoreStep,
        )
    }

    if (showListsSheet) {
        ListSelectSheet(
            uiState = uiState,
            scope = scope,
            bottomPadding = bottomBarPadding,
            onListChanged = { event?.onChangeList(it) },
            onDismiss = { showListsSheet = false }
        )
    }

    if (showEditSheet && uiState.isMyList && uiState.selectedItem?.media != null) {
        EditMediaSheet(
            mediaDetails = uiState.selectedItem.media!!.basicMediaDetails,
            listEntry = uiState.selectedItem.basicMediaListEntry,
            bottomPadding = bottomBarPadding,
            scope = scope,
            onEntryUpdated = {
                event?.onUpdateListEntry(it)
            },
            onDismissed = { showEditSheet = false }
        )
    }

    ErrorDialogHandler(uiState, onDismiss = { event?.onErrorDisplayed() })

    SideEffect(uiState.errorId) {
        uiState.errorId?.let(snackbarManager::showMessage)
    }

    SideEffect(uiState.randomEntryId) {
        uiState.randomEntryId?.let { id ->
            event?.onRandomEntryOpened()
            navActionManager.toMediaDetails(id)
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopSearchBar(
                uiState = uiState,
                event = event,
                textFieldState = textFieldState,
                isSearchFocused = isSearchFocused,
                onFocusChange = { isSearchFocused = it },
                scrollBehavior = scrollBehavior
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                uiState = uiState,
                isScrollingUp = isScrollingUp,
                showListsSheet = { showListsSheet = true },
                scrollToTop = {
                    scope.launch {
                        if (isGrid) gridState.animateScrollToItem(0)
                        else listState.animateScrollToItem(0)
                    }
                }
            )
        },
        snackbarHost = snackbarManager::SnackbarHost,
        contentWindowInsets = if (!uiState.isMyList) WindowInsets.systemBars
        else WindowInsets.systemBars.only(WindowInsetsSides.Horizontal)
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(
                    start = padding.calculateStartPadding(LocalLayoutDirection.current),
                    top = padding.calculateTopPadding(),
                    end = padding.calculateEndPadding(LocalLayoutDirection.current),
                    bottom = if (!uiState.isMyList) 0.dp
                    else padding.calculateBottomPadding()
                )
        ) {
            val isScrolled by remember(isGrid) {
                derivedStateOf {
                    if (isGrid) {
                        gridState.firstVisibleItemIndex > 1 || gridState.firstVisibleItemScrollOffset > 1
                    } else {
                        listState.firstVisibleItemIndex > 1 || listState.firstVisibleItemScrollOffset > 1
                    }
                }
            }

            val headerColor by animateColorAsState(
                targetValue = if (isScrolled) MaterialTheme.colorScheme.surfaceContainer
                else MaterialTheme.colorScheme.surface,
                label = "headerColor"
            )

            val headerElevation by animateDpAsState(
                targetValue = if (isScrolled) 4.dp else 0.dp,
                label = "headerElevation"
            )
            UserMediaListView(
                uiState = uiState,
                event = event,
                isCompactScreen = isCompactScreen,
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(scrollBehavior.nestedScrollConnection),
                contentPadding = if (!uiState.isMyList)
                    PaddingValues(bottom = 58.dp + padding.calculateBottomPadding())
                else PaddingValues(bottom = 58.dp),
                defaultNovelTab = defaultNovelTab,
                navActionManager = navActionManager,
                onShowEditSheet = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    event?.selectItem(it)
                    showEditSheet = true
                },
                lazyListState = listState,
                lazyGridState = gridState,
                stickyHeaderContent = {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = headerColor,
                        shadowElevation = headerElevation
                    ) {
                        FilterBlock(
                            uiState = uiState,
                            isSearchFocused = isSearchFocused,
                            event = event
                        )
                    }
                }
            )
        }//: Column
    }//: Scaffold
}

@Composable
private fun FilterBlock(
    uiState: UserMediaListUiState,
    isSearchFocused: Boolean,
    event: UserMediaListEvent?
) {
    val fastSize = spring<IntSize>(stiffness = Spring.StiffnessMedium)
    val fastAlpha = tween<Float>(100)
    val isPreview = LocalInspectionMode.current
    Column(
        modifier = Modifier.animateContentSize(animationSpec = fastSize)
    ) {
        val chipEnter = fadeIn(fastAlpha) + expandHorizontally(fastSize)
        val chipEnterV = fadeIn(fastAlpha) + expandVertically(fastSize)

        val chipExit = fadeOut(fastAlpha) + shrinkHorizontally(fastSize)
        val chipExitV = fadeOut(fastAlpha) + shrinkVertically(fastSize)

        val rowEnter = fadeIn(fastAlpha) + expandVertically(fastSize)
        val rowExit = fadeOut(fastAlpha) + shrinkVertically(fastSize)

        val scrollState = rememberScrollState()

        AnimatedVisibility(
            visible = isSearchFocused || uiState.filterCount > 0,
            enter = rowEnter,
            exit = rowExit
        ) {
            Row(
                modifier = Modifier
                    .horizontalScroll(scrollState)
                    .padding(horizontal = 16.dp)
                    .padding(top = 8.dp)
                    .animateContentSize(animationSpec = fastSize),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AnimatedVisibility(
                    visible = isSearchFocused || uiState.mediaFormat != null,
                    enter = if (uiState.filterCount > 0) chipEnter else chipEnterV,
                    exit = if (uiState.filterCount > 0) chipExit else chipExitV
                ) {
                    FilterChipWithMenu(
                        title = stringResource(R.string.format),
                        values = if (uiState.mediaType == MediaType.ANIME) MediaFormatLocalizable.animeEntries
                        else MediaFormatLocalizable.mangaEntries,
                        selectedValue = uiState.mediaFormat,
                        onValueSelected = { event?.setMediaFormat(it) },
                        valueString = { it.localized() },
                    )
                }

                AnimatedVisibility(
                    visible = isSearchFocused || uiState.mediaStatus != null,
                    enter = if (uiState.filterCount > 0) chipEnter else chipEnterV,
                    exit = if (uiState.filterCount > 0) chipExit else chipExitV
                ) {
                    FilterChipWithMenu(
                        title = stringResource(R.string.media_status),
                        values = MediaStatus.knownEntries.toImmutableList(),
                        selectedValue = uiState.mediaStatus,
                        onValueSelected = { event?.setMediaStatus(it) },
                        valueString = { it.localized() },
                    )
                }

                AnimatedVisibility(
                    visible = isSearchFocused || uiState.country != null,
                    enter = if (uiState.filterCount > 0) chipEnter else chipEnterV,
                    exit = if (uiState.filterCount > 0) chipExit else chipExitV
                ) {
                    FilterChipWithMenu(
                        title = stringResource(R.string.country),
                        values = CountryOfOrigin.entries.toImmutableList(),
                        selectedValue = uiState.country,
                        onValueSelected = { event?.setCountry(it) },
                        valueString = { it.localized() },
                    )
                }

                AnimatedVisibility(
                    visible = isSearchFocused || uiState.year != null,
                    enter = if (uiState.filterCount > 0) chipEnter else chipEnterV,
                    exit = if (uiState.filterCount > 0) chipExit else chipExitV
                ) {
                    FilterChipWithMenu(
                        title = stringResource(R.string.year),
                        values = DateUtils.seasonYears,
                        selectedValue = uiState.year,
                        onValueSelected = { event?.setYear(it) },
                        valueString = { it.toString() },
                    )
                }

                AnimatedVisibility(
                    visible = isSearchFocused || uiState.episodesChaptersRange != null,
                    enter = if (uiState.filterCount > 0) chipEnter else chipEnterV,
                    exit = if (uiState.filterCount > 0) chipExit else chipExitV
                ) {
                    MediaSearchEpisodesChaptersChip(
                        mediaType = uiState.mediaType,
                        episodesChaptersRange = uiState.episodesChaptersRange,
                        setEpisodesChapters = { event?.setEpisodesChapters(it) },
                    )
                }

                AnimatedVisibility(
                    visible = isSearchFocused || uiState.durationVolumesRange != null,
                    enter = if (uiState.filterCount > 0) chipEnter else chipEnterV,
                    exit = if (uiState.filterCount > 0) chipExit else chipExitV
                ) {
                    MediaSearchDurationVolumesChip(
                        mediaType = uiState.mediaType,
                        durationVolumesRange = uiState.durationVolumesRange,
                        setDurationVolumes = { event?.setDurationVolumes(it) },
                    )
                }

                AnimatedVisibility(
                    visible = isSearchFocused,
                    enter = if (uiState.filterCount > 0) chipEnter else chipEnterV,
                    exit = if (uiState.filterCount > 0) chipExit else chipExitV,
                ) {
                    TriFilterChip(
                        text = stringResource(R.string.is_adult),
                        value = uiState.showAdult,
                        onValueChanged = { event?.setShowAdult(it) },
                        reversed = true,
                    )
                }
            }
        }

        Row(
            modifier = Modifier.padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AnimatedVisibility(
                visible = isSearchFocused,
                enter = if (uiState.filterCount > 0) chipEnter else chipEnterV,
                exit = if (uiState.filterCount > 0) chipExit else chipExitV
            ) {
                FilterChip(
                    selected = false,
                    onClick = singleClick { event?.getRandomEntry() },
                    label = { Text(text = stringResource(R.string.random)) },
                    leadingIcon = {
                        Icon(
                            painter = painterResource(R.drawable.shuffle_20),
                            contentDescription = stringResource(R.string.random),
                            modifier = Modifier.size(FilterChipDefaults.IconSize),
                        )
                    },
                    enabled = !uiState.isLoadingRandom,
                )
            }

            val hasGenreTags = remember(uiState.genresAndTagsForSearch) {
                uiState.genresAndTagsForSearch.totalSize > 0
            }
            AnimatedVisibility(
                visible = !isPreview && (isSearchFocused || hasGenreTags),
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                SearchGenresTagsChips(
                    externalGenresAndTagsForSearch = uiState.genresAndTagsForSearch,
                    clearedFilters = uiState.clearedFilters,
                    onGenreTagStateChanged = { event?.onGenreTagStateChanged(it) },
                )
            }
        }

        AnimatedVisibility(
            visible = uiState.filterCount > 0 || (isSearchFocused && uiState.showAdult != null),
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically()
        ) {
            ErrorTextButton(
                text = stringResource(R.string.clear),
                onClick = { event?.clearFilters() },
                modifier = Modifier.padding(start = 16.dp),
            )
        }


        if (isSearchFocused || uiState.filterCount > 0) {
            HorizontalDivider()
        }
    }
}

@Composable
private fun FloatingActionButton(
    uiState: UserMediaListUiState,
    isScrollingUp: Boolean,
    showListsSheet: () -> Unit,
    scrollToTop: () -> Unit,
) {
    ExtendedFloatingActionButton(
        onClick = {
            if (isScrollingUp) scrollToTop()
            else showListsSheet()
        },
        expanded = !isScrollingUp,
        text = {
            Text(
                text = uiState.status?.localized(uiState.mediaType)
                    ?: uiState.selectedListName ?: stringResource(R.string.all)
            )
        },
        icon = {
            if (isScrollingUp) {
                Icon(
                    painter = painterResource(R.drawable.arrow_upward_24),
                    contentDescription = null,
                )
            } else if (uiState.selectedListName == null || uiState.status != null) {
                Icon(
                    painter = painterResource(
                        id = uiState.status?.icon() ?: R.drawable.list_alt_24
                    ),
                    contentDescription = stringResource(R.string.list_status),
                    modifier = Modifier.padding(end = 8.dp)
                )
            }
        }
    )
}

@Preview
@Composable
private fun UserMediaListViewPreview() {
    AniHyouTheme {
        Surface {
            UserMediaListHostContent(
                uiState = UserMediaListUiState(
                    mediaType = MediaType.ANIME
                ),
                event = null,
                isCompactScreen = true,
                defaultNovelTab = NovelTab.MANGA,
            )
        }
    }
}