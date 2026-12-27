package com.axiel7.anihyou.feature.notifications

import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.snapshots.SnapshotStateList
import com.axiel7.anihyou.core.base.state.PagedUiState
import com.axiel7.anihyou.core.model.notification.GenericNotification
import com.axiel7.anihyou.core.model.notification.NotificationTypeGroup

@Stable
data class NotificationsUiState(
    val notifications: SnapshotStateList<GenericNotification> = mutableStateListOf(),
    val respondingFollowingRequests: Set<Int> = emptySet(), // ids of all responding follow requests
    val type: NotificationTypeGroup = NotificationTypeGroup.ALL,
    val fetchFromNetwork: Boolean = true,
    override val page: Int = 1,
    override val hasNextPage: Boolean = true,
    override val error: String? = null,
    override val isLoading: Boolean = true,
) : PagedUiState() {
    override fun setError(value: String?) = copy(error = value)
    override fun setLoading(value: Boolean) = copy(isLoading = value)
    override fun setPage(value: Int) = copy(page = value)
    override fun setHasNextPage(value: Boolean) = copy(hasNextPage = value)
}
