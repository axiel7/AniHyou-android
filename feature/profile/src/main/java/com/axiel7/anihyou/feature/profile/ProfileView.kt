package com.axiel7.anihyou.feature.profile

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.axiel7.anihyou.core.base.MAX_REQUEST_NOTE_TEXT
import com.axiel7.anihyou.core.model.user.hexColor
import com.axiel7.anihyou.core.network.type.UserPrivacy
import com.axiel7.anihyou.core.resources.ColorUtils.colorFromHex
import com.axiel7.anihyou.core.resources.R
import com.axiel7.anihyou.core.ui.common.LocalNavActionManager
import com.axiel7.anihyou.core.ui.common.navigation.NavActionManager
import com.axiel7.anihyou.core.ui.common.navigation.Route
import com.axiel7.anihyou.core.ui.composables.ConnectedButtonGroup
import com.axiel7.anihyou.core.ui.composables.TopBannerView
import com.axiel7.anihyou.core.ui.composables.common.BackIconButton
import com.axiel7.anihyou.core.ui.composables.common.ErrorDialogHandler
import com.axiel7.anihyou.core.ui.composables.common.ShareIconButton
import com.axiel7.anihyou.core.ui.composables.common.singleClick
import com.axiel7.anihyou.core.ui.composables.defaultPlaceholder
import com.axiel7.anihyou.core.ui.composables.person.PERSON_IMAGE_SIZE_SMALL
import com.axiel7.anihyou.core.ui.composables.person.PersonImage
import com.axiel7.anihyou.core.ui.theme.AniHyouTheme
import com.axiel7.anihyou.feature.profile.about.UserAboutView
import com.axiel7.anihyou.feature.profile.activity.UserActivityView
import com.axiel7.anihyou.feature.profile.favorites.UserFavoritesView
import com.axiel7.anihyou.feature.profile.social.UserSocialView
import com.axiel7.anihyou.feature.profile.stats.UserStatsView
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinActivityViewModel
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun ProfileView(
    arguments: Route.UserDetails,
    modifier: Modifier = Modifier,
) {
    val viewModel: ProfileViewModel = if (arguments.id == null && arguments.userName == null)
        koinActivityViewModel { parametersOf(arguments) }
    else koinViewModel { parametersOf(arguments) }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    ProfileContent(
        uiState = uiState,
        event = viewModel,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ProfileContent(
    uiState: ProfileUiState,
    event: ProfileEvent?,
    modifier: Modifier = Modifier,
) {
    val navActionManager = LocalNavActionManager.current
    var selectedTabIndex by rememberSaveable { mutableIntStateOf(0) }
    val topAppBarScrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(
        rememberTopAppBarState()
    )
    val statusBarPadding = WindowInsets.statusBars.asPaddingValues()

    ErrorDialogHandler(uiState, onDismiss = { event?.onErrorDisplayed() })

    Scaffold(
        modifier = modifier,
        topBar = {
            TopBannerView(
                imageUrl = uiState.userInfo?.bannerImage,
                modifier = Modifier.clickable {
                    uiState.userInfo?.bannerImage?.let(navActionManager::toFullscreenImage)
                },
                fallbackColor = colorFromHex(uiState.userInfo?.hexColor()),
                height = statusBarPadding.calculateTopPadding() + 100.dp
            )
            Column {
                TopAppBar(
                    title = {},
                    navigationIcon = {
                        if (!uiState.isMyProfile) {
                            BackIconButton(
                                onClick = navActionManager::goBack,
                                onLongClick = navActionManager::popToTopRoute,
                            )
                        }
                    },
                    actions = {
                        ShareIconButton(url = uiState.userInfo?.siteUrl.orEmpty())
                    },
                    windowInsets = WindowInsets.statusBars.only(WindowInsetsSides.Top),
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        scrolledContainerColor = Color.Transparent,
                    ),
                )
                TopAppBar(
                    title = {
                        MainProfileInfo(
                            uiState = uiState,
                            event = event,
                            navActionManager = navActionManager,
                        )
                    },
                    modifier = Modifier.padding(bottom = 8.dp),
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        scrolledContainerColor = Color.Transparent,
                    ),
                    scrollBehavior = topAppBarScrollBehavior
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(top = padding.calculateTopPadding())
                .fillMaxSize()
        ) {
            val userInfo = uiState.userInfo
            val pullRefreshState = rememberPullToRefreshState()
            if (userInfo != null) {
                if (!uiState.isMyProfile
                    && userInfo.privacy == UserPrivacy.FOLLOWER_REQUESTS
                    && userInfo.isFollowing != true
                ) {
                    PullToRefreshBox(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.Center,
                        isRefreshing = uiState.isLoading,
                        onRefresh = { event?.onRefresh() },
                        state = pullRefreshState,
                        indicator = {
                            PullToRefreshDefaults.LoadingIndicator(
                                state = pullRefreshState,
                                isRefreshing = uiState.isLoading,
                                modifier = Modifier.align(Alignment.TopCenter),
                            )
                        }
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = stringResource(
                                    if (userInfo.isFollowRequested == true) {
                                        R.string.profile_follow_request_pending_info
                                    } else {
                                        R.string.profile_follow_request_privacy_info
                                    }
                                ),
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.titleLarge
                            )
                        }
                    }
                } else {
                    ConnectedButtonGroup(
                        items = ProfileInfoType.tabRows,
                        modifier = Modifier.padding(
                            start = 8.dp,
                            end = 8.dp,
                            bottom = 8.dp
                        ),
                        selectedIndex = selectedTabIndex,
                        onItemSelection = { selectedTabIndex = it }
                    )
                    AnimatedContent(
                        targetState = ProfileInfoType.tabRows[selectedTabIndex].value
                    ) { tab ->
                        when (tab) {
                            ProfileInfoType.ABOUT ->
                                UserAboutView(
                                    aboutHtml = uiState.userInfo.about,
                                    modifier = Modifier.nestedScroll(topAppBarScrollBehavior.nestedScrollConnection),
                                    isLoading = uiState.isLoading,
                                    onRefresh = { event?.onRefresh() },
                                    navigateToUserMediaList = if (!uiState.isMyProfile) {
                                        { mediaType ->
                                            navActionManager.toUserMediaList(
                                                mediaType,
                                                uiState.userInfo.id,
                                                uiState.userInfo.mediaListOptions!!.commonMediaListOptions.scoreFormat!!
                                            )
                                        }
                                    } else null,
                                )

                            ProfileInfoType.ACTIVITY -> {
                                LaunchedEffect(uiState.page) {
                                    if (uiState.page == 0) event?.onLoadMore()
                                }
                                UserActivityView(
                                    activities = uiState.activities,
                                    uiState = uiState,
                                    event = event,
                                    modifier = Modifier.nestedScroll(topAppBarScrollBehavior.nestedScrollConnection),
                                )
                            }

                            ProfileInfoType.STATS ->
                                UserStatsView(
                                    userId = uiState.userInfo.id,
                                    nestedScrollConnection = topAppBarScrollBehavior.nestedScrollConnection,
                                )

                            ProfileInfoType.FAVORITES ->
                                UserFavoritesView(
                                    userId = uiState.userInfo.id,
                                    isMyProfile = uiState.isMyProfile,
                                    modifier = Modifier.nestedScroll(topAppBarScrollBehavior.nestedScrollConnection),
                                )

                            ProfileInfoType.SOCIAL ->
                                UserSocialView(
                                    userId = uiState.userInfo.id,
                                    modifier = Modifier.nestedScroll(topAppBarScrollBehavior.nestedScrollConnection),
                                )
                        }
                    }
                }
            }
        }//: Column
    }//: Scaffold
}

@Composable
private fun MainProfileInfo(
    uiState: ProfileUiState,
    event: ProfileEvent?,
    navActionManager: NavActionManager,
    modifier: Modifier = Modifier,
) {
    val scope = rememberCoroutineScope()
    var showNotesEditor by remember { mutableStateOf(false) }
    Row(modifier = modifier) {
        PersonImage(
            url = uiState.userInfo?.avatar?.large,
            modifier = Modifier
                .padding(start = 8.dp, end = 16.dp)
                .size(PERSON_IMAGE_SIZE_SMALL.dp)
                .clickable(onClick = singleClick {
                    uiState.userInfo?.avatar?.large?.let(navActionManager::toFullscreenImage)
                }),
            showShadow = true
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp)
                .align(Alignment.Bottom),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp)
            ) {
                Text(
                    text = uiState.userInfo?.name ?: "Loading",
                    modifier = Modifier.defaultPlaceholder(visible = uiState.isLoading),
                    autoSize = TextAutoSize.StepBased(maxFontSize = 22.sp),
                    fontSize = 22.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
                uiState.userInfo?.donatorTier?.let { donatorTier ->
                    if (donatorTier > 1) {
                        Text(
                            text = uiState.userInfo.donatorBadge
                                ?: stringResource(R.string.donator),
                            color = MaterialTheme.colorScheme.primary,
                            fontSize = 14.sp
                        )
                    }
                }
                if (uiState.userInfo?.isFollower == true) {
                    Text(
                        text = stringResource(R.string.follows_you),
                        color = MaterialTheme.colorScheme.outline,
                        fontSize = 14.sp
                    )
                }
            }//:Column

            if (uiState.isMyProfile) {
                FilledTonalIconButton(
                    onClick = navActionManager::toSettings,
                    modifier = Modifier.padding(horizontal = 16.dp),
                    shapes = IconButtonDefaults.shapes(),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.settings_24),
                        contentDescription = stringResource(R.string.settings),
                    )
                }
            } else {
                uiState.userInfo?.let { userInfo ->
                    if (userInfo.isFollowing == true) {
                        OutlinedButton(
                            onClick = { scope.launch { event?.toggleFollow() } },
                            modifier = Modifier.padding(horizontal = 16.dp),
                        ) {
                            Text(text = stringResource(R.string.following))
                        }
                    } else if (userInfo.privacy == UserPrivacy.FOLLOWER_REQUESTS) {
                        if (userInfo.isFollowRequested == true) {
                            OutlinedButton(
                                onClick = { event?.cancelRequest() },
                                modifier = Modifier.padding(horizontal = 16.dp),
                            ) {
                                Text(text = stringResource(R.string.cancel_follow_request))
                            }
                        } else {
                            Button(
                                onClick = { showNotesEditor = true },
                                modifier = Modifier.padding(horizontal = 16.dp),
                            ) {
                                Text(text = stringResource(R.string.follow_request))
                            }
                        }
                    } else {
                        Button(
                            onClick = { scope.launch { event?.toggleFollow() } },
                            modifier = Modifier.padding(horizontal = 16.dp),
                        ) {
                            Text(text = stringResource(R.string.follow))
                        }
                    }
                }
            }
        }//: Row
    }
    if (showNotesEditor) {
        val note = uiState.note
        AlertDialog(
            onDismissRequest = {
                showNotesEditor = false
                event?.clearNote()
            },
            title = { Text(text = stringResource(R.string.notes)) },
            text = {
                OutlinedTextField(
                    value = note.orEmpty(),
                    onValueChange = { newText ->
                        if (newText.length <= MAX_REQUEST_NOTE_TEXT) {
                            event?.onNoteEdited(newText)
                        }
                    },
                    placeholder = {
                        Text(text = stringResource(R.string.notes))
                    },
                    singleLine = false,
                    supportingText = {
                        Text(text = "${MAX_REQUEST_NOTE_TEXT - (note?.length ?: 0)}")
                    },
                )
            },
            confirmButton = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = {
                            event?.toggleFollow(uiState.note)
                            event?.clearNote()
                            showNotesEditor = false
                        },
                        shapes = ButtonDefaults.shapes(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Text(text = stringResource(R.string.send))
                    }

                    OutlinedButton(
                        onClick = {
                            showNotesEditor = false
                            event?.clearNote()
                        },
                        shapes = ButtonDefaults.shapes(),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(text = stringResource(R.string.cancel))
                    }
                }
            }
        )
    }
}

@Preview
@Composable
private fun ProfileViewPreview() {
    AniHyouTheme {
        Surface {
            ProfileContent(
                uiState = ProfileUiState(isMyProfile = false),
                event = null,
            )
        }
    }
}