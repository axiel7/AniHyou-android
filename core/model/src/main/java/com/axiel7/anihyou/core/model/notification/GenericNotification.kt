package com.axiel7.anihyou.core.model.notification

import android.content.res.Resources
import com.axiel7.anihyou.core.network.NotificationsQuery
import com.axiel7.anihyou.core.network.type.NotificationType
import com.axiel7.anihyou.core.resources.R

data class GenericNotification(
    val id: Int,
    val text: String,
    val imageUrl: String?,
    val largeImageUrl: String? = null,
    val contentId: Int,
    val secondaryContentId: Int? = null,
    val type: NotificationType?,
    val createdAt: Int?,
    val isUnread: Boolean = false,
    val isAdultMedia: Boolean = false,
    val isFollowRequestPending: Boolean = false,
    val note: String? = null, // note for the following request
) {
    val isMedia
        get() = when (type) {
            NotificationType.AIRING,
            NotificationType.RELATED_MEDIA_ADDITION,
            NotificationType.MEDIA_DATA_CHANGE,
            NotificationType.MEDIA_MERGE,
            NotificationType.MEDIA_DELETION -> true

            else -> false
        }

    fun mediaTitle(): String? = if (type == NotificationType.AIRING) {
        "of(.+)aired".toRegex().find(text)?.run {
            return groupValues.getOrNull(1)?.trim()
        }
    } else null

    fun numEpisode(): Int? = if (type == NotificationType.AIRING) {
        "Episode (\\d+)".toRegex().find(text)?.run {
            return groupValues.getOrNull(1)?.toIntOrNull()
        }
    } else null

    companion object {
        fun List<NotificationsQuery.Notification>.toGenericNotifications(): List<GenericNotification> {
            val tempList = mutableListOf<GenericNotification>()
            this.forEach { aniListNotification ->
                aniListNotification.onAiringNotification?.let { noti ->
                    val episodeString = noti.contexts?.get(0).orEmpty()
                    val ofString = noti.contexts?.get(1).orEmpty()
                    val airedString = noti.contexts?.get(2).orEmpty()
                    val text =
                        "$episodeString${noti.episode}$ofString${noti.media?.title?.userPreferred}$airedString"
                    tempList.add(
                        GenericNotification(
                            id = noti.id,
                            text = text,
                            imageUrl = noti.media?.coverImage?.medium,
                            largeImageUrl = noti.media?.coverImage?.large,
                            contentId = noti.animeId,
                            type = noti.type,
                            createdAt = noti.createdAt,
                            isAdultMedia = noti.media?.isAdult == true,
                        )
                    )
                }
                aniListNotification.onFollowingNotification?.let { noti ->
                    tempList.add(
                        GenericNotification(
                            id = noti.id,
                            text = "${noti.user?.name}${noti.context}",
                            imageUrl = noti.user?.avatar?.medium,
                            contentId = noti.userId,
                            type = noti.type,
                            createdAt = noti.createdAt,
                        )
                    )
                }
                aniListNotification.onFollowRequestNotification?.let { noti ->
                    tempList.add(
                        GenericNotification(
                            id = noti.id,
                            text = "${noti.user?.name}${noti.context}",
                            imageUrl = noti.user?.avatar?.medium,
                            contentId = noti.userId,
                            type = noti.type,
                            createdAt = noti.createdAt,
                            isFollowRequestPending = noti.pending == true,
                            note = noti.note,
                        )
                    )
                }
                aniListNotification.onFollowRequestAcceptedNotification?.let { noti ->
                    tempList.add(
                        GenericNotification(
                            id = noti.id,
                            text = "${noti.user?.name}${noti.context}",
                            imageUrl = noti.user?.avatar?.medium,
                            contentId = noti.userId,
                            type = noti.type,
                            createdAt = noti.createdAt,
                        )
                    )
                }
                aniListNotification.onActivityMessageNotification?.let { noti ->
                    tempList.add(
                        GenericNotification(
                            id = noti.id,
                            text = "${noti.user?.name}${noti.context}",
                            imageUrl = noti.user?.avatar?.medium,
                            contentId = noti.activityId,
                            secondaryContentId = noti.userId,
                            type = noti.type,
                            createdAt = noti.createdAt,
                        )
                    )
                }
                aniListNotification.onActivityMentionNotification?.let { noti ->
                    tempList.add(
                        GenericNotification(
                            id = noti.id,
                            text = "${noti.user?.name}${noti.context}",
                            imageUrl = noti.user?.avatar?.medium,
                            contentId = noti.activityId,
                            secondaryContentId = noti.userId,
                            type = noti.type,
                            createdAt = noti.createdAt,
                        )
                    )
                }
                aniListNotification.onActivityReplyNotification?.let { noti ->
                    tempList.add(
                        GenericNotification(
                            id = noti.id,
                            text = "${noti.user?.name}${noti.context}",
                            imageUrl = noti.user?.avatar?.medium,
                            contentId = noti.activityId,
                            secondaryContentId = noti.userId,
                            type = noti.type,
                            createdAt = noti.createdAt,
                        )
                    )
                }
                aniListNotification.onActivityReplySubscribedNotification?.let { noti ->
                    tempList.add(
                        GenericNotification(
                            id = noti.id,
                            text = "${noti.user?.name}${noti.context}",
                            imageUrl = noti.user?.avatar?.medium,
                            contentId = noti.activityId,
                            secondaryContentId = noti.userId,
                            type = noti.type,
                            createdAt = noti.createdAt,
                        )
                    )
                }
                aniListNotification.onActivityLikeNotification?.let { noti ->
                    tempList.add(
                        GenericNotification(
                            id = noti.id,
                            text = "${noti.user?.name}${noti.context}",
                            imageUrl = noti.user?.avatar?.medium,
                            contentId = noti.activityId,
                            secondaryContentId = noti.userId,
                            type = noti.type,
                            createdAt = noti.createdAt,
                        )
                    )
                }
                aniListNotification.onActivityReplyLikeNotification?.let { noti ->
                    tempList.add(
                        GenericNotification(
                            id = noti.id,
                            text = "${noti.user?.name}${noti.context}",
                            imageUrl = noti.user?.avatar?.medium,
                            contentId = noti.activityId,
                            secondaryContentId = noti.userId,
                            type = noti.type,
                            createdAt = noti.createdAt,
                        )
                    )
                }
                aniListNotification.onThreadCommentMentionNotification?.let { noti ->
                    tempList.add(
                        GenericNotification(
                            id = noti.id,
                            text = "${noti.user?.name}${noti.context}${noti.thread?.title}",
                            imageUrl = noti.user?.avatar?.medium,
                            contentId = noti.thread?.id ?: noti.commentId,
                            secondaryContentId = noti.userId,
                            type = noti.type,
                            createdAt = noti.createdAt,
                        )
                    )
                }
                aniListNotification.onThreadCommentReplyNotification?.let { noti ->
                    tempList.add(
                        GenericNotification(
                            id = noti.id,
                            text = "${noti.user?.name}${noti.context}${noti.thread?.title}",
                            imageUrl = noti.user?.avatar?.medium,
                            contentId = noti.thread?.id ?: noti.commentId,
                            secondaryContentId = noti.userId,
                            type = noti.type,
                            createdAt = noti.createdAt,
                        )
                    )
                }
                aniListNotification.onThreadCommentSubscribedNotification?.let { noti ->
                    tempList.add(
                        GenericNotification(
                            id = noti.id,
                            text = "${noti.user?.name}${noti.context}${noti.thread?.title}",
                            imageUrl = noti.user?.avatar?.medium,
                            contentId = noti.thread?.id ?: noti.commentId,
                            secondaryContentId = noti.userId,
                            type = noti.type,
                            createdAt = noti.createdAt,
                        )
                    )
                }
                aniListNotification.onThreadCommentLikeNotification?.let { noti ->
                    tempList.add(
                        GenericNotification(
                            id = noti.id,
                            text = "${noti.user?.name}${noti.context}${noti.thread?.title}",
                            imageUrl = noti.user?.avatar?.medium,
                            contentId = noti.thread?.id ?: noti.commentId,
                            secondaryContentId = noti.userId,
                            type = noti.type,
                            createdAt = noti.createdAt,
                        )
                    )
                }
                aniListNotification.onThreadLikeNotification?.let { noti ->
                    tempList.add(
                        GenericNotification(
                            id = noti.id,
                            text = "${noti.user?.name}${noti.context}",
                            imageUrl = noti.user?.avatar?.medium,
                            contentId = noti.threadId,
                            secondaryContentId = noti.userId,
                            type = noti.type,
                            createdAt = noti.createdAt,
                        )
                    )
                }
                aniListNotification.onRelatedMediaAdditionNotification?.let { noti ->
                    tempList.add(
                        GenericNotification(
                            id = noti.id,
                            text = "${noti.media?.title?.userPreferred}${noti.context}",
                            imageUrl = noti.media?.coverImage?.medium,
                            largeImageUrl = noti.media?.coverImage?.large,
                            contentId = noti.mediaId,
                            type = noti.type,
                            createdAt = noti.createdAt,
                            isAdultMedia = noti.media?.isAdult == true,
                        )
                    )
                }
                aniListNotification.onMediaDataChangeNotification?.let { noti ->
                    tempList.add(
                        GenericNotification(
                            id = noti.id,
                            text = "${noti.media?.title?.userPreferred}${noti.context}\n${noti.reason}",
                            imageUrl = noti.media?.coverImage?.medium,
                            largeImageUrl = noti.media?.coverImage?.large,
                            contentId = noti.mediaId,
                            type = noti.type,
                            createdAt = noti.createdAt,
                            isAdultMedia = noti.media?.isAdult == true,
                        )
                    )
                }
                aniListNotification.onMediaMergeNotification?.let { noti ->
                    tempList.add(
                        GenericNotification(
                            id = noti.id,
                            text = "${noti.media?.title?.userPreferred}${noti.context}",
                            imageUrl = noti.media?.coverImage?.medium,
                            largeImageUrl = noti.media?.coverImage?.large,
                            contentId = noti.mediaId,
                            type = noti.type,
                            createdAt = noti.createdAt,
                            isAdultMedia = noti.media?.isAdult == true,
                        )
                    )
                }
                aniListNotification.onMediaDeletionNotification?.let { noti ->
                    tempList.add(
                        GenericNotification(
                            id = noti.id,
                            text = "${noti.deletedMediaTitle}${noti.context}",
                            imageUrl = null,
                            contentId = 0,
                            type = noti.type,
                            createdAt = noti.createdAt,
                        )
                    )
                }
                aniListNotification.onMediaSubmissionUpdateNotification?.let { noti ->
                    tempList.add(
                        GenericNotification(
                            id = noti.id,
                            text = noti.contexts?.joinToString(" ").orEmpty(),
                            imageUrl = noti.media?.coverImage?.medium,
                            largeImageUrl = noti.media?.coverImage?.large,
                            contentId = noti.media?.id ?: 0,
                            type = noti.type,
                            createdAt = noti.createdAt,
                        )
                    )
                }
                aniListNotification.onStaffSubmissionUpdateNotification?.let { noti ->
                    tempList.add(
                        GenericNotification(
                            id = noti.id,
                            text = noti.contexts?.joinToString(" ").orEmpty(),
                            imageUrl = noti.staff?.image?.medium,
                            largeImageUrl = noti.staff?.image?.large,
                            contentId = noti.staff?.id ?: 0,
                            type = noti.type,
                            createdAt = noti.createdAt,
                        )
                    )
                }
                aniListNotification.onCharacterSubmissionUpdateNotification?.let { noti ->
                    tempList.add(
                        GenericNotification(
                            id = noti.id,
                            text = noti.contexts?.joinToString(" ").orEmpty(),
                            imageUrl = noti.character?.image?.medium,
                            largeImageUrl = noti.character?.image?.large,
                            contentId = noti.character?.id ?: 0,
                            type = noti.type,
                            createdAt = noti.createdAt,
                        )
                    )
                }
            }
            return tempList
        }

        private val activityLikedRegex = "(.+) liked your activity\\.".toRegex()
        private val activityReplyLikedRegex = "(.+) liked your activity reply\\.".toRegex()
        private val activityReplyRegex = "(.+) replied to your activity\\.".toRegex()
        private val activityMessageRegex = "(.+) sent you a message\\.".toRegex()
        private val activityMentionRegex = "(.+) mentioned you in their activity\\.".toRegex()
        private val followingRegex = "(.+) started following you\\.".toRegex()
        private val followingRequestRegex = "(.+) requested to follow you\\.".toRegex()
        private val followingRequestAcceptRegex = "(.+) accepted your follow request\\.".toRegex()
        private val mediaAddedRegex = "(.+) was recently added to the site\\.".toRegex()
        private val mediaChangedRegex = "(.+) received site data changes".toRegex()
        private val mediaDeletedRegex = "(.+) was deleted from the site".toRegex()
        private val forumMentionRegex = "(.+) mentioned you, in the forum thread (.+)".toRegex()

        fun GenericNotification.localizedText(
            resources: Resources,
            startNotification: Boolean = true,
            airingNotification: Boolean = true,
            endNotification: Boolean = false,
            episodeCount: Int? = null,
        ): String? = when (type) {
            NotificationType.AIRING -> {
                val episode = numEpisode() ?: 0
                val title = mediaTitle().orEmpty()
                if (episode == 1 && startNotification) {
                    resources.getString(
                        R.string.notification_start_episode_aired,
                        title
                    )
                } else if (episodeCount != null && episode == episodeCount && endNotification) {
                    resources.getString(
                        R.string.notification_end_episode_aired,
                        title,
                    )
                } else if (airingNotification) {
                    resources.getQuantityString(
                        R.plurals.notification_episode_aired,
                        episode,
                        episode,
                        title,
                    )
                } else {
                    null
                }
            }

            NotificationType.ACTIVITY_LIKE -> {
                activityLikedRegex.find(text)?.let {
                    resources.getString(R.string.notification_activity_liked, it.groupValues[1])
                } ?: text
            }

            NotificationType.ACTIVITY_REPLY_LIKE -> {
                activityReplyLikedRegex.find(text)?.let {
                    resources.getString(
                        R.string.notification_activity_reply_liked,
                        it.groupValues[1]
                    )
                } ?: text
            }

            NotificationType.ACTIVITY_REPLY, NotificationType.ACTIVITY_REPLY_SUBSCRIBED -> {
                activityReplyRegex.find(text)?.let {
                    resources.getString(R.string.notification_activity_reply, it.groupValues[1])
                } ?: text
            }

            NotificationType.ACTIVITY_MESSAGE -> {
                activityMessageRegex.find(text)?.let {
                    resources.getString(R.string.notification_activity_message, it.groupValues[1])
                } ?: text
            }

            NotificationType.ACTIVITY_MENTION -> {
                activityMentionRegex.find(text)?.let {
                    resources.getString(R.string.notification_activity_mention, it.groupValues[1])
                } ?: text
            }

            NotificationType.FOLLOWING -> {
                followingRegex.find(text)?.let {
                    resources.getString(R.string.notification_following, it.groupValues[1])
                } ?: text
            }

            NotificationType.FOLLOW_REQUEST -> {
                followingRequestRegex.find(text)?.let {
                    resources.getString(R.string.notification_following_request, it.groupValues[1] )
                } ?: text
            }

            NotificationType.FOLLOW_REQUEST_ACCEPTED -> {
                followingRequestAcceptRegex.find(text)?.let {
                    resources.getString(R.string.notification_following_request_accept, it.groupValues[1] )
                } ?: text
            }

            NotificationType.RELATED_MEDIA_ADDITION -> {
                mediaAddedRegex.find(text)?.let {
                    resources.getString(R.string.notification_media_added, it.groupValues[1])
                } ?: text
            }

            NotificationType.MEDIA_DATA_CHANGE, NotificationType.MEDIA_MERGE -> {
                mediaChangedRegex.find(text)?.let {
                    resources.getString(R.string.notification_media_changed, it.groupValues[1])
                } ?: text
            }

            NotificationType.MEDIA_DELETION -> {
                mediaDeletedRegex.find(text)?.let {
                    resources.getString(R.string.notification_media_deleted, it.groupValues[1])
                } ?: text
            }

            NotificationType.THREAD_COMMENT_MENTION -> {
                forumMentionRegex.find(text)?.let {
                    resources.getString(
                        R.string.notification_forum_mention,
                        it.groupValues[1],
                        it.groupValues[2]
                    )
                } ?: text
            }

            else -> text
        }
    }
}
