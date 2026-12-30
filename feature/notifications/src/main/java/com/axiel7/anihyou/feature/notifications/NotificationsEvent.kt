package com.axiel7.anihyou.feature.notifications

import androidx.compose.runtime.Immutable
import com.axiel7.anihyou.core.base.event.PagedEvent
import com.axiel7.anihyou.core.base.event.UiEvent
import com.axiel7.anihyou.core.model.notification.GenericNotification
import com.axiel7.anihyou.core.model.notification.NotificationTypeGroup

@Immutable
interface NotificationsEvent : UiEvent, PagedEvent {
    fun setType(value: NotificationTypeGroup)
    fun onRead(notification: GenericNotification)
    fun acceptFollowRequest(notification: GenericNotification)
    fun declineFollowRequest(notification: GenericNotification)
    fun refresh()
}