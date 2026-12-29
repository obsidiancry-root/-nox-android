/*
 * Nox — modified fork of Element X Android.
 * SPDX-License-Identifier: AGPL-3.0-only.
 */

package io.element.android.features.noxsocial.impl.api

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

// Mirrors apps/001-messenger/server/nox-social/app/serializers.py and schemas.py.

@Serializable
data class NoxAuthor(
    val mxid: String? = null,
    @SerialName("display_name") val displayName: String? = null,
    val verified: Boolean = false,
    @SerialName("avatar_url") val avatarUrl: String? = null,
) {
    val label: String get() = displayName?.takeIf { it.isNotBlank() } ?: mxid ?: "?"
}

@Serializable
data class NoxPost(
    val id: Long,
    val author: NoxAuthor,
    val kind: String,
    val caption: String = "",
    @SerialName("media_url") val mediaUrl: String,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("like_count") val likeCount: Int = 0,
    @SerialName("comment_count") val commentCount: Int = 0,
    @SerialName("liked_by_me") val likedByMe: Boolean = false,
) {
    val isVideo: Boolean get() = kind == "video"
}

@Serializable
data class NoxPage(
    val items: List<NoxPost> = emptyList(),
    @SerialName("next_cursor") val nextCursor: String? = null,
)

@Serializable
data class NoxStory(
    val id: Long,
    val kind: String,
    @SerialName("media_url") val mediaUrl: String,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("expires_at") val expiresAt: String? = null,
    val seen: Boolean = false,
)

@Serializable
data class NoxStoryGroup(
    val author: NoxAuthor,
    val stories: List<NoxStory> = emptyList(),
    @SerialName("all_seen") val allSeen: Boolean = false,
)

@Serializable
data class NoxStoryGroups(val items: List<NoxStoryGroup> = emptyList())

@Serializable
data class NoxProfile(
    val mxid: String? = null,
    @SerialName("display_name") val displayName: String? = null,
    val verified: Boolean = false,
    @SerialName("avatar_url") val avatarUrl: String? = null,
    val bio: String? = null,
    val followers: Int = 0,
    val following: Int = 0,
    val posts: Int = 0,
    @SerialName("is_following") val isFollowing: Boolean = false,
    @SerialName("last_seen") val lastSeen: String? = null,
    val banned: Boolean = false,
    val role: String? = null,
    @SerialName("ghost_mode") val ghostMode: Boolean? = null,
)

@Serializable
data class NoxComment(
    val id: Long,
    @SerialName("post_id") val postId: Long,
    val author: NoxAuthor,
    val body: String,
    @SerialName("created_at") val createdAt: String? = null,
)

@Serializable
data class NoxComments(
    val items: List<NoxComment> = emptyList(),
    @SerialName("next_cursor") val nextCursor: String? = null,
)

@Serializable
data class NoxUploadRequest(
    val purpose: String,
    val kind: String,
    @SerialName("content_type") val contentType: String,
    @SerialName("size_bytes") val sizeBytes: Long,
)

@Serializable
data class NoxUploadUrl(
    @SerialName("media_key") val mediaKey: String,
    @SerialName("upload_url") val uploadUrl: String,
    val method: String = "PUT",
    val headers: Map<String, String> = emptyMap(),
    @SerialName("expires_in") val expiresIn: Int? = null,
)

@Serializable
data class NoxPostCreate(
    val kind: String,
    @SerialName("media_key") val mediaKey: String,
    val caption: String = "",
)

@Serializable
data class NoxStoryCreate(
    val kind: String,
    @SerialName("media_key") val mediaKey: String,
)

@Serializable
data class NoxCommentCreate(val body: String)

@Serializable
data class NoxReportCreate(
    @SerialName("target_type") val targetType: String,
    @SerialName("target_id") val targetId: String,
    val reason: String,
)

@Serializable
data class NoxAnnouncement(
    val id: Long,
    val title: String,
    val body: String,
    @SerialName("created_at") val createdAt: String? = null,
)

@Serializable
data class NoxAnnouncements(val items: List<NoxAnnouncement> = emptyList())

// ---------------------------------------------------------------- admin

@Serializable
data class NoxAdminUser(
    val mxid: String,
    @SerialName("display_name") val displayName: String? = null,
    val role: String = "member",
    val verified: Boolean = false,
    val banned: Boolean = false,
    @SerialName("ban_reason") val banReason: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
)

@Serializable
data class NoxAdminUsers(val total: Int = 0, val items: List<NoxAdminUser> = emptyList())

@Serializable
data class NoxReport(
    val id: Long,
    val reporter: String,
    @SerialName("target_type") val targetType: String,
    @SerialName("target_id") val targetId: String,
    val reason: String,
    val status: String,
    @SerialName("resolved_by") val resolvedBy: String? = null,
    @SerialName("resolution_note") val resolutionNote: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
)

@Serializable
data class NoxReports(val items: List<NoxReport> = emptyList())

@Serializable
data class NoxResolveReport(val action: String, val note: String = "")

@Serializable
data class NoxBanRequest(val reason: String = "")

@Serializable
data class NoxAnnouncementCreate(val title: String, val body: String)

@Serializable
data class NoxGhostRequest(val enabled: Boolean)

@Serializable
data class NoxGhostState(@SerialName("ghost_mode") val ghostMode: Boolean)

@Serializable
data class NoxInviteCreate(
    @SerialName("uses_allowed") val usesAllowed: Int = 1,
    @SerialName("expiry_days") val expiryDays: Int = 7,
)

/** Registration tokens come straight from the homeserver admin API, so they are kept as raw JSON objects. */
@Serializable
data class NoxInvites(val items: List<JsonObject> = emptyList())
