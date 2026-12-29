/*
 * Nox — modified fork of Element X Android.
 * SPDX-License-Identifier: AGPL-3.0-only.
 */

package io.element.android.features.noxsocial.impl.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil3.ImageLoader
import coil3.compose.AsyncImage
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import io.element.android.compound.theme.ElementTheme
import io.element.android.compound.theme.NoxPalette
import io.element.android.features.noxsocial.impl.R
import io.element.android.features.noxsocial.impl.api.NoxAuthor
import io.element.android.features.noxsocial.impl.api.NoxPost
import io.element.android.features.noxsocial.impl.api.NoxSocialClient

/** Simple load state used by every Nox screen. */
sealed interface NoxLoad<out T> {
    data object Loading : NoxLoad<Nothing>
    data class Ready<T>(val data: T) : NoxLoad<T>
    data class Failed(val message: String) : NoxLoad<Nothing>
}

/** A Coil image loader with a plain OkHttp client: presigned media URLs must not carry the Matrix token. */
@Composable
fun rememberNoxImageLoader(client: NoxSocialClient): ImageLoader {
    val context = LocalContext.current
    return remember(client) {
        ImageLoader.Builder(context)
            .components { add(OkHttpNetworkFetcherFactory(callFactory = { client.mediaHttpClient })) }
            .build()
    }
}

@Composable
fun NoxLoading(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = NoxPalette.VioletTint)
    }
}

@Composable
fun NoxMessage(text: String, modifier: Modifier = Modifier, onRetry: (() -> Unit)? = null) {
    Column(
        modifier = modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = text,
            style = ElementTheme.typography.fontBodyLgRegular,
            color = ElementTheme.colors.textSecondary,
            textAlign = TextAlign.Center,
        )
        if (onRetry != null) {
            Spacer(Modifier.size(16.dp))
            OutlinedButton(onClick = onRetry) { Text(stringResource(R.string.nox_retry)) }
        }
    }
}

@Composable
fun NoxAvatar(author: NoxAuthor, imageLoader: ImageLoader, size: Int = 36, ring: Boolean = false) {
    val ringModifier = if (ring) {
        Modifier.background(NoxPalette.BruisedViolet, CircleShape).padding(2.dp)
    } else {
        Modifier
    }
    Box(ringModifier) {
        Box(
            modifier = Modifier
                .size(size.dp)
                .clip(CircleShape)
                .background(NoxPalette.Surface4),
            contentAlignment = Alignment.Center,
        ) {
            if (author.avatarUrl != null) {
                AsyncImage(
                    model = author.avatarUrl,
                    imageLoader = imageLoader,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Text(
                    text = author.label.trimStart('@').take(1).uppercase(),
                    color = NoxPalette.Bone,
                    style = ElementTheme.typography.fontBodyLgMedium,
                )
            }
        }
    }
}

@Composable
fun NoxAuthorRow(author: NoxAuthor, imageLoader: ImageLoader, modifier: Modifier = Modifier, trailing: @Composable () -> Unit = {}) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        NoxAvatar(author, imageLoader)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(author.label, style = ElementTheme.typography.fontBodyMdMedium, color = ElementTheme.colors.textPrimary)
                if (author.verified) {
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.Filled.Verified, contentDescription = null, tint = NoxPalette.Amber, modifier = Modifier.size(14.dp))
                }
            }
            if (author.displayName != null && author.mxid != null) {
                Text(author.mxid, style = ElementTheme.typography.fontBodySmRegular, color = ElementTheme.colors.textSecondary)
            }
        }
        trailing()
    }
}

/** Square media tile: image, or a dark tile with a play mark for videos (no thumbnails on the server yet). */
@Composable
fun NoxMediaTile(post: NoxPost, imageLoader: ImageLoader, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .aspectRatio(1f)
            .background(NoxPalette.Surface2)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (post.isVideo) {
            Icon(Icons.Filled.PlayArrow, contentDescription = stringResource(R.string.nox_video), tint = NoxPalette.Bone, modifier = Modifier.size(36.dp))
        } else {
            AsyncImage(
                model = post.mediaUrl,
                imageLoader = imageLoader,
                contentDescription = post.caption.ifBlank { null },
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/** A post as shown in the feed. */
@Composable
fun NoxPostCard(
    post: NoxPost,
    imageLoader: ImageLoader,
    onToggleLike: () -> Unit,
    onOpenComments: () -> Unit,
    onOpenMedia: () -> Unit,
    onReport: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        NoxAuthorRow(post.author, imageLoader, Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
            IconButton(onClick = onReport) {
                Icon(Icons.Filled.Flag, contentDescription = stringResource(R.string.nox_report), tint = ElementTheme.colors.iconTertiary)
            }
        }
        if (post.isVideo) {
            NoxMediaTile(post, imageLoader, Modifier.fillMaxWidth(), onClick = onOpenMedia)
        } else {
            AsyncImage(
                model = post.mediaUrl,
                imageLoader = imageLoader,
                contentDescription = post.caption.ifBlank { null },
                contentScale = ContentScale.FillWidth,
                modifier = Modifier.fillMaxWidth().background(NoxPalette.Surface1).clickable(onClick = onOpenMedia),
            )
        }
        Row(Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onToggleLike) {
                Icon(
                    if (post.likedByMe) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription = null,
                    tint = if (post.likedByMe) NoxPalette.Blood else ElementTheme.colors.iconPrimary,
                )
            }
            Text(stringResource(R.string.nox_likes, post.likeCount), color = ElementTheme.colors.textSecondary, style = ElementTheme.typography.fontBodySmRegular)
            Spacer(Modifier.width(12.dp))
            IconButton(onClick = onOpenComments) {
                Icon(Icons.Filled.ChatBubbleOutline, contentDescription = null, tint = ElementTheme.colors.iconPrimary)
            }
            Text(stringResource(R.string.nox_comments, post.commentCount), color = ElementTheme.colors.textSecondary, style = ElementTheme.typography.fontBodySmRegular)
        }
        if (post.caption.isNotBlank()) {
            Text(
                text = post.caption,
                modifier = Modifier.padding(horizontal = 16.dp),
                style = MaterialTheme.typography.bodyMedium,
                color = ElementTheme.colors.textPrimary,
            )
        }
    }
}

fun Throwable.noxMessage(): String = message ?: javaClass.simpleName
