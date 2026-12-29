/*
 * Nox — modified fork of Element X Android.
 * SPDX-License-Identifier: AGPL-3.0-only.
 */

package io.element.android.features.noxsocial.impl.api

import kotlinx.serialization.json.JsonObject
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/** nox-social REST API (FastAPI). Every call carries `Authorization: Bearer <Matrix access token>`. */
interface NoxSocialApi {
    // ---- me / profiles
    @GET("api/me")
    suspend fun me(): NoxProfile

    @PATCH("api/me")
    suspend fun updateMe(@Body body: JsonObject): NoxProfile

    @GET("api/profiles/{mxid}")
    suspend fun profile(@Path("mxid") mxid: String): NoxProfile

    @GET("api/profiles/{mxid}/posts")
    suspend fun profilePosts(@Path("mxid") mxid: String, @Query("cursor") cursor: String? = null): NoxPage

    @POST("api/follow/{mxid}")
    suspend fun follow(@Path("mxid") mxid: String): ResponseBody

    @DELETE("api/follow/{mxid}")
    suspend fun unfollow(@Path("mxid") mxid: String): ResponseBody

    // ---- feed / reels / explore
    @GET("api/feed")
    suspend fun feed(@Query("cursor") cursor: String? = null, @Query("limit") limit: Int = 20): NoxPage

    @GET("api/reels")
    suspend fun reels(@Query("cursor") cursor: String? = null, @Query("limit") limit: Int = 10): NoxPage

    @GET("api/explore")
    suspend fun explore(@Query("cursor") cursor: String? = null, @Query("limit") limit: Int = 30): NoxPage

    // ---- posts
    @POST("api/media/upload-url")
    suspend fun uploadUrl(@Body body: NoxUploadRequest): NoxUploadUrl

    @POST("api/posts")
    suspend fun createPost(@Body body: NoxPostCreate): NoxPost

    @DELETE("api/posts/{id}")
    suspend fun deletePost(@Path("id") id: Long): ResponseBody

    @POST("api/posts/{id}/like")
    suspend fun like(@Path("id") id: Long): ResponseBody

    @DELETE("api/posts/{id}/like")
    suspend fun unlike(@Path("id") id: Long): ResponseBody

    @GET("api/posts/{id}/comments")
    suspend fun comments(@Path("id") id: Long): NoxComments

    @POST("api/posts/{id}/comments")
    suspend fun addComment(@Path("id") id: Long, @Body body: NoxCommentCreate): NoxComment

    // ---- stories
    @GET("api/stories")
    suspend fun stories(): NoxStoryGroups

    @POST("api/stories")
    suspend fun createStory(@Body body: NoxStoryCreate): NoxStory

    @POST("api/stories/{id}/view")
    suspend fun viewStory(@Path("id") id: Long): ResponseBody

    // ---- reports / announcements
    @POST("api/reports")
    suspend fun report(@Body body: NoxReportCreate): ResponseBody

    @GET("api/announcements")
    suspend fun announcements(): NoxAnnouncements

    // ---- admin (hidden; 404 for non-admins)
    @GET("api/admin/stats")
    suspend fun adminStats(): Response<JsonObject>

    @GET("api/admin/reports")
    suspend fun adminReports(@Query("status") status: String = "open"): NoxReports

    @POST("api/admin/reports/{id}/resolve")
    suspend fun adminResolveReport(@Path("id") id: Long, @Body body: NoxResolveReport): ResponseBody

    @GET("api/admin/users")
    suspend fun adminUsers(@Query("q") q: String = ""): NoxAdminUsers

    @POST("api/admin/users/{mxid}/ban")
    suspend fun adminBan(@Path("mxid") mxid: String, @Body body: NoxBanRequest): ResponseBody

    @POST("api/admin/users/{mxid}/unban")
    suspend fun adminUnban(@Path("mxid") mxid: String): ResponseBody

    @POST("api/admin/announcements")
    suspend fun adminAnnounce(@Body body: NoxAnnouncementCreate): ResponseBody

    @DELETE("api/admin/announcements/{id}")
    suspend fun adminRetractAnnouncement(@Path("id") id: Long): ResponseBody

    @POST("api/admin/ghost")
    suspend fun adminGhost(@Body body: NoxGhostRequest): NoxGhostState

    @GET("api/admin/invites")
    suspend fun adminInvites(): NoxInvites

    @POST("api/admin/invites")
    suspend fun adminCreateInvite(@Body body: NoxInviteCreate): JsonObject

    @DELETE("api/admin/invites/{token}")
    suspend fun adminRevokeInvite(@Path("token") token: String): ResponseBody
}
