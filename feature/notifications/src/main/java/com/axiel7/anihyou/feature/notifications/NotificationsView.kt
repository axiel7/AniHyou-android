package com.axiel7.anihyou.feature.notifications

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.axiel7.anihyou.core.model.notification.GenericNotification
import com.axiel7.anihyou.core.model.notification.GenericNotification.Companion.localizedText
import com.axiel7.anihyou.core.model.notification.NotificationTypeGroup
import com.axiel7.anihyou.core.network.type.NotificationType
import com.axiel7.anihyou.core.resources.R
import com.axiel7.anihyou.core.ui.common.LocalBlurAdult
import com.axiel7.anihyou.core.ui.common.LocalNavActionManager
import com.axiel7.anihyou.core.ui.common.navigation.Route
import com.axiel7.anihyou.core.ui.composables.AcceptDeclineButton
import com.axiel7.anihyou.core.ui.composables.DefaultScaffoldWithMediumTopAppBar
import com.axiel7.anihyou.core.ui.composables.common.BackIconButton
import com.axiel7.anihyou.core.ui.composables.common.ErrorDialogHandler
import com.axiel7.anihyou.core.ui.composables.common.FilterSelectionChip
import com.axiel7.anihyou.core.ui.composables.list.OnBottomReached
import com.axiel7.anihyou.core.ui.composables.rememberTopBarContainerColor
import com.axiel7.anihyou.core.ui.theme.AniHyouTheme
import com.axiel7.anihyou.feature.notifications.composables.NotificationItem
import com.axiel7.anihyou.feature.notifications.composables.NotificationItemPlaceholder
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun NotificationsView(
    arguments: Route.Notifications,
) {
    val viewModel: NotificationsViewModel = koinViewModel(parameters = { parametersOf(arguments) })
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    NotificationsContent(
        uiState = uiState,
        event = viewModel,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun NotificationsContent(
    uiState: NotificationsUiState,
    event: NotificationsEvent?,
) {
    val context = LocalContext.current
    val navActionManager = LocalNavActionManager.current
    val blurAdult = LocalBlurAdult.current
    val topAppBarScrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior(
        rememberTopAppBarState()
    )
    val topAppBarColors = TopAppBarDefaults.topAppBarColors()
    val appBarContainerColor by rememberTopBarContainerColor(topAppBarColors, topAppBarScrollBehavior)

    val listState = rememberLazyListState()
    if (!uiState.isLoading) {
        listState.OnBottomReached(buffer = 3, onLoadMore = { event?.onLoadMore() })
    }
    val pullRefreshState = rememberPullToRefreshState()
    var selectedFollowRequest by remember { mutableStateOf<GenericNotification?>(null) }

    ErrorDialogHandler(uiState, onDismiss = { event?.onErrorDisplayed() })

    selectedFollowRequest?.let { notification ->
        AlertDialog(
            onDismissRequest = { selectedFollowRequest = null },
            title = {
                Text(
                    text = notification.localizedText(LocalResources.current)
                        ?: notification.text
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = notification.note?.takeIf { it.isNotBlank() } ?: "" // shouldn't be null because it was checked before
                    )
                }
            },
            confirmButton = {
                if (notification.isFollowRequestPending) {
                    AcceptDeclineButton(
                        onAccept = {
                            event?.acceptFollowRequest(notification)
                            selectedFollowRequest = null
                        },
                        onDecline = {
                            event?.declineFollowRequest(notification)
                            selectedFollowRequest = null
                        },
                        enabled = notification.id !in uiState.respondingFollowingRequests,
                    )
                }
            }
        )
    }

    LaunchedEffect(context) {
        NotificationManagerCompat.from(context).cancelAll()
    }

    DefaultScaffoldWithMediumTopAppBar(
        title = stringResource(R.string.notifications),
        navigationIcon = { BackIconButton(onClick = navActionManager::goBack) },
        scrollBehavior = topAppBarScrollBehavior,
        topAppBarColors = topAppBarColors,
    ) { padding ->
        PullToRefreshBox(
            isRefreshing = uiState.fetchFromNetwork,
            onRefresh = { event?.refresh() },
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = padding.calculateStartPadding(LocalLayoutDirection.current),
                    top = padding.calculateTopPadding(),
                    end = padding.calculateEndPadding(LocalLayoutDirection.current)
                ),
            state = pullRefreshState,
            indicator = {
                PullToRefreshDefaults.LoadingIndicator(
                    state = pullRefreshState,
                    isRefreshing = uiState.fetchFromNetwork,
                    modifier = Modifier.align(Alignment.TopCenter),
                )
            }
        ) {
            LazyColumn(
                modifier = Modifier.nestedScroll(topAppBarScrollBehavior.nestedScrollConnection),
                state = listState,
                contentPadding = PaddingValues(
                    bottom = padding.calculateBottomPadding()
                )
            ) {
                stickyHeader(
                    contentType = uiState.type
                ) {
                    Row(
                        modifier = Modifier
                            .background(appBarContainerColor)
                            .horizontalScroll(rememberScrollState())
                            .padding(start = 16.dp, end = 8.dp)
                    ) {
                        NotificationTypeGroup.entries.forEach {
                            FilterSelectionChip(
                                selected = uiState.type == it,
                                text = it.localized(),
                                onClick = { event?.setType(it) },
                                modifier = Modifier.padding(end = 8.dp)
                            )
                        }
                    }
                }
                if (uiState.isLoading) {
                    items(10) {
                        NotificationItemPlaceholder(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                }
                items(
                    items = uiState.notifications,
                    contentType = { it }
                ) { item ->
                    NotificationItem(
                        title = item.localizedText(LocalResources.current) ?: item.text,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        blurImage = blurAdult && item.isAdultMedia,
                        imageUrl = item.imageUrl,
                        timestamp = item.createdAt?.toLong(),
                        isUnread = item.isUnread,
                        isFollowRequest = item.type == NotificationType.FOLLOW_REQUEST,
                        isFollowRequestPending = item.isFollowRequestPending,
                        followRequestButtonsEnabled = item.id !in uiState.respondingFollowingRequests,
                        onAcceptFollowRequest = { event?.acceptFollowRequest(item) },
                        onDeclineFollowRequest = { event?.declineFollowRequest(item) },
                        onClick = {
                            if (item.isUnread) event?.onRead(item)
                            when (item.type) {
                                NotificationType.AIRING,
                                NotificationType.RELATED_MEDIA_ADDITION,
                                NotificationType.MEDIA_DATA_CHANGE,
                                NotificationType.MEDIA_MERGE,
                                NotificationType.MEDIA_DELETION,
                                NotificationType.MEDIA_SUBMISSION_UPDATE ->
                                    navActionManager.toMediaDetails(item.contentId)

                                NotificationType.THREAD_SUBSCRIBED,
                                NotificationType.THREAD_LIKE,
                                NotificationType.THREAD_COMMENT_MENTION,
                                NotificationType.THREAD_COMMENT_REPLY,
                                NotificationType.THREAD_COMMENT_LIKE ->
                                    navActionManager.toThreadDetails(item.contentId)

                                NotificationType.ACTIVITY_MESSAGE,
                                NotificationType.ACTIVITY_REPLY,
                                NotificationType.ACTIVITY_MENTION,
                                NotificationType.ACTIVITY_LIKE,
                                NotificationType.ACTIVITY_REPLY_LIKE,
                                NotificationType.ACTIVITY_REPLY_SUBSCRIBED ->
                                    navActionManager.toActivityDetails(item.contentId)

                                NotificationType.FOLLOW_REQUEST ->
                                    if (!item.note.isNullOrBlank()) selectedFollowRequest = item
                                    // else navActionManager.toUserDetails(item.contentId) // maybe fall back to this

                                NotificationType.FOLLOW_REQUEST_ACCEPTED,
                                NotificationType.FOLLOWING ->
                                    navActionManager.toUserDetails(item.contentId)

                                NotificationType.STAFF_SUBMISSION_UPDATE ->
                                    navActionManager.toStaffDetails(item.contentId)

                                NotificationType.CHARACTER_SUBMISSION_UPDATE ->
                                    navActionManager.toCharacterDetails(item.contentId)

                                NotificationType.UNKNOWN__, null -> {}
                            }
                        },
                        onClickImage = {
                            when (item.type) {
                                NotificationType.FOLLOW_REQUEST,
                                NotificationType.FOLLOW_REQUEST_ACCEPTED,
                                NotificationType.FOLLOWING ->
                                    navActionManager.toUserDetails(item.contentId)

                                NotificationType.ACTIVITY_MESSAGE,
                                NotificationType.ACTIVITY_MENTION,
                                NotificationType.ACTIVITY_REPLY,
                                NotificationType.ACTIVITY_LIKE,
                                NotificationType.THREAD_COMMENT_MENTION,
                                NotificationType.THREAD_COMMENT_LIKE,
                                NotificationType.THREAD_LIKE ->
                                    navActionManager.toUserDetails(
                                        item.secondaryContentId ?: item.contentId
                                    )

                                else -> {}
                            }
                        }
                    )
                }
            }//:LazyColumn
        }
    }//:Scaffold
}

@Preview
@Composable
private fun NotificationsViewPreview() {
    AniHyouTheme {
        Surface {
            NotificationsContent(
                uiState = NotificationsUiState(),
                event = null,
            )
        }
    }
}