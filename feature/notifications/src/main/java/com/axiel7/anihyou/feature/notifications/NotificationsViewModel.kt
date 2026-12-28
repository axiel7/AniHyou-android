package com.axiel7.anihyou.feature.notifications

import androidx.lifecycle.viewModelScope
import com.axiel7.anihyou.core.base.DataResult
import com.axiel7.anihyou.core.base.PagedResult
import com.axiel7.anihyou.core.base.extensions.indexOfFirstOrNull
import com.axiel7.anihyou.core.common.viewmodel.PagedUiStateViewModel
import com.axiel7.anihyou.core.domain.repository.NotificationRepository
import com.axiel7.anihyou.core.domain.repository.UserRepository
import com.axiel7.anihyou.core.model.notification.GenericNotification
import com.axiel7.anihyou.core.model.notification.NotificationTypeGroup
import com.axiel7.anihyou.core.ui.common.navigation.Route
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.koin.core.annotation.InjectedParam

@OptIn(ExperimentalCoroutinesApi::class)
class NotificationsViewModel(
    @InjectedParam arguments: Route.Notifications,
    notificationRepository: NotificationRepository,
    private val userRepository: UserRepository,
) : PagedUiStateViewModel<NotificationsUiState>(), NotificationsEvent {

    override val initialState = NotificationsUiState()

    private var resetCount = true

    override fun setType(value: NotificationTypeGroup) {
        mutableUiState.update {
            it.copy(type = value, page = 1, hasNextPage = true)
        }
    }

    override fun onRead(notification: GenericNotification) {
        mutableUiState.value.run {
            notifications.indexOfFirstOrNull { it.id == notification.id }?.let { index ->
                notifications[index] = notifications[index].copy(isUnread = false)
            }
        }
    }

    override fun acceptFollowRequest(notification: GenericNotification) {
        // check if response is not already sent
        if (notification.id in mutableUiState.value.respondingFollowingRequests) return

        viewModelScope.launch {
            mutableUiState.update {
                it.copy(respondingFollowingRequests = it.respondingFollowingRequests + notification.id)
            }

            userRepository.approveFollowRequest(notification.contentId).let { result ->
                if (result is DataResult.Success) {
                    mutableUiState.value.notifications
                        .indexOfFirstOrNull { it.id == notification.id }
                        ?.let { index ->
                            mutableUiState.value.notifications[index] =
                                mutableUiState.value.notifications[index]
                                    .copy(isFollowRequestPending = false)
                        }
                } else {
                    mutableUiState.update { result.toUiState() }
                }
            }

            mutableUiState.update {
                it.copy(respondingFollowingRequests = it.respondingFollowingRequests - notification.id)
            }
        }
    }

    override fun declineFollowRequest(notification: GenericNotification) {
        // check if response is not already sent
        if (notification.id in mutableUiState.value.respondingFollowingRequests) return

        viewModelScope.launch {
            mutableUiState.update {
                it.copy(respondingFollowingRequests = it.respondingFollowingRequests + notification.id)
            }

            userRepository.declineFollowRequest(notification.contentId).let { result ->
                if (result is DataResult.Success) {
                    mutableUiState.value.notifications
                        .indexOfFirstOrNull { it.id == notification.id }
                        ?.let { index ->
                            mutableUiState.value.notifications[index] =
                                mutableUiState.value.notifications[index]
                                    .copy(isFollowRequestPending = false)
                        }
                } else {
                    mutableUiState.update { result.toUiState() }
                }
            }
            mutableUiState.update {
                it.copy(respondingFollowingRequests = it.respondingFollowingRequests - notification.id)
            }
        }
    }

    override fun refresh() {
        mutableUiState.update { it.copy(page = 1, hasNextPage = true, fetchFromNetwork = true) }
    }

    init {
        mutableUiState
            .filter { it.hasNextPage }
            .distinctUntilChanged { old, new ->
                old.page == new.page
                        && old.type == new.type
                        && !new.fetchFromNetwork
            }
            .flatMapLatest { uiState ->
                val initialUnreadCount = if (arguments.unreadCount == null) {
                    userRepository.getUnreadNotificationCount().first() ?: 0
                } else arguments.unreadCount ?: 0

                notificationRepository.getNotificationsPage(
                    type = uiState.type,
                    resetCount = resetCount,
                    initialUnreadCount = initialUnreadCount,
                    fetchFromNetwork = uiState.fetchFromNetwork,
                    page = uiState.page
                ).also {
                    resetCount = false // only reset on first call
                }
            }
            .onEach { result ->
                mutableUiState.update {
                    if (result is PagedResult.Success) {
                        if (it.page == 1) it.notifications.clear()
                        it.notifications.addAll(result.list)
                        it.copy(
                            hasNextPage = result.hasNextPage,
                            isLoading = false,
                            fetchFromNetwork = false,
                        )
                    } else {
                        result.toUiState(loadingWhen = it.page == 1)
                    }
                }
            }
            .launchIn(viewModelScope)
    }
}