/*
 * Nox — modified fork of Element X Android.
 * SPDX-License-Identifier: AGPL-3.0-only.
 */

package io.element.android.features.noxsocial.impl.api

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import io.element.android.libraries.di.SessionScope
import io.element.android.libraries.matrix.api.MatrixClient
import io.element.android.libraries.sessionstorage.api.SessionStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody
import okio.BufferedSink
import okio.source
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Builds the nox-social Retrofit client for the current Matrix session.
 *
 * How the access token is obtained: Element X does not expose the access token through [MatrixClient]
 * (the Rust SDK keeps it internally). The app persists the session (user id, homeserver url, access token,
 * refresh token) in [SessionStore] and the SDK writes refreshed tokens back there. So we read
 * `SessionStore.getSession(sessionId).accessToken` on every request; this always gives the latest token.
 *
 * The base url is the session's homeserver url: Caddy serves both `/_matrix` (Tuwunel) and `/api` (nox-social)
 * from the same host.
 */
@SingleIn(SessionScope::class)
@Inject
class NoxSocialClient(
    private val matrixClient: MatrixClient,
    private val sessionStore: SessionStore,
) {
    private val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        coerceInputValues = true
    }
    private val mutex = Mutex()
    private var cached: NoxSocialApi? = null

    val myUserId: String get() = matrixClient.sessionId.value

    private suspend fun session() = sessionStore.getSession(matrixClient.sessionId.value)
        ?: throw IOException("No Matrix session")

    /** Plain client (no auth header) — used for presigned media PUT/GET. */
    val mediaHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(5, TimeUnit.MINUTES)
            .writeTimeout(5, TimeUnit.MINUTES)
            .build()
    }

    suspend fun api(): NoxSocialApi = mutex.withLock {
        cached ?: run {
            val baseUrl = session().homeserverUrl.trimEnd('/') + "/"
            val http = OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .addInterceptor { chain ->
                    // Read the latest token for every request (it may have been refreshed by the SDK).
                    val token = runBlocking { session().accessToken }
                    chain.proceed(
                        chain.request().newBuilder()
                            .header("Authorization", "Bearer $token")
                            .build()
                    )
                }
                .build()
            Retrofit.Builder()
                .baseUrl(baseUrl)
                .client(http)
                .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
                .build()
                .create(NoxSocialApi::class.java)
                .also { cached = it }
        }
    }

    /** True only when GET /api/admin/stats answers 200 for this user (the server returns 404 to non-admins). */
    suspend fun isAdmin(): Boolean = runCatching { api().adminStats().isSuccessful }.getOrDefault(false)

    /**
     * Full create flow: ask nox-social for a presigned URL, PUT the file there, then create the post or story.
     *
     * @param purpose "post" or "story".
     */
    suspend fun uploadAndCreate(
        contentResolver: ContentResolver,
        uri: Uri,
        purpose: String,
        caption: String,
    ) = withContext(Dispatchers.IO) {
        val contentType = contentResolver.getType(uri) ?: throw IOException("Unknown file type")
        val kind = when {
            contentType.startsWith("image/") -> "image"
            contentType.startsWith("video/") -> "video"
            else -> throw IOException("Only images and videos are supported")
        }
        val size = contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { c ->
            if (c.moveToFirst() && !c.isNull(0)) c.getLong(0) else null
        } ?: throw IOException("Unknown file size")
        val api = api()
        val target = api.uploadUrl(NoxUploadRequest(purpose = purpose, kind = kind, contentType = contentType, sizeBytes = size))
        val body = object : RequestBody() {
            override fun contentType(): MediaType = contentType.toMediaType()
            override fun contentLength(): Long = size
            override fun writeTo(sink: BufferedSink) {
                contentResolver.openInputStream(uri)?.source()?.use { sink.writeAll(it) }
                    ?: throw IOException("Cannot read file")
            }
        }
        val request = Request.Builder()
            .url(target.uploadUrl)
            .method(target.method.ifBlank { "PUT" }, body)
            .apply { target.headers.forEach { (k, v) -> header(k, v) } }
            .build()
        mediaHttpClient.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("Upload failed: HTTP ${response.code}")
        }
        when (purpose) {
            "story" -> api.createStory(NoxStoryCreate(kind = kind, mediaKey = target.mediaKey))
            else -> api.createPost(NoxPostCreate(kind = kind, mediaKey = target.mediaKey, caption = caption))
        }
    }
}
