/*
 * Nox — modified fork of Element X Android.
 * SPDX-License-Identifier: AGPL-3.0-only.
 */

package io.element.android.features.noxsocial.impl.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.ImageLoader
import io.element.android.compound.theme.ElementTheme
import io.element.android.compound.theme.NoxPalette
import io.element.android.features.noxsocial.impl.R
import io.element.android.features.noxsocial.impl.api.NoxPost
import io.element.android.features.noxsocial.impl.api.NoxSocialClient
import kotlinx.coroutines.launch

/** Reels tab: vertical pager of video posts; only the visible page plays. */
@Composable
fun NoxReelsScreen(client: NoxSocialClient, imageLoader: ImageLoader, modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    var reloadKey by remember { mutableStateOf(0) }
    var load by remember { mutableStateOf<NoxLoad<List<NoxPost>>>(NoxLoad.Loading) }
    var cursor by remember { mutableStateOf<String?>(null) }
    var openComments by remember { mutableStateOf<NoxPost?>(null) }
    LaunchedEffect(reloadKey) {
        load = NoxLoad.Loading
        runCatching { client.api().reels() }
            .onSuccess {
                cursor = it.nextCursor
                load = NoxLoad.Ready(it.items)
            }
            .onFailure { load = NoxLoad.Failed(it.noxMessage()) }
    }
    when (val l = load) {
        NoxLoad.Loading -> NoxLoading(modifier)
        is NoxLoad.Failed -> NoxMessage(stringResource(R.string.nox_error_loading) + "\n" + l.message, modifier) { reloadKey++ }
        is NoxLoad.Ready -> if (l.data.isEmpty()) {
            NoxMessage(stringResource(R.string.nox_reels_empty), modifier) { reloadKey++ }
        } else {
            val reels = l.data
            val pager = rememberPagerState(pageCount = { reels.size })
            LaunchedEffect(pager.currentPage, cursor) {
                val next = cursor
                if (next != null && pager.currentPage >= reels.size - 2) {
                    runCatching { client.api().reels(cursor = next) }.onSuccess {
                        cursor = it.nextCursor
                        load = NoxLoad.Ready(reels + it.items)
                    }
                }
            }
            VerticalPager(state = pager, modifier = modifier.fillMaxSize().background(Color.Black), key = { reels[it].id }) { page ->
                val reel = reels[page]
                Box(Modifier.fillMaxSize()) {
                    NoxVideoPlayer(url = reel.mediaUrl, playing = pager.currentPage == page, modifier = Modifier.fillMaxSize())
                    Column(Modifier.align(Alignment.BottomStart).padding(start = 16.dp, end = 72.dp, bottom = 96.dp)) {
                        NoxAuthorRow(reel.author, imageLoader)
                        if (reel.caption.isNotBlank()) Text(reel.caption, color = NoxPalette.Bone, modifier = Modifier.padding(top = 6.dp))
                    }
                    Column(
                        Modifier.align(Alignment.BottomEnd).padding(end = 8.dp, bottom = 96.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        IconButton(onClick = {
                            val updated = reel.copy(likedByMe = !reel.likedByMe, likeCount = reel.likeCount + if (reel.likedByMe) -1 else 1)
                            load = NoxLoad.Ready(reels.map { if (it.id == reel.id) updated else it })
                            scope.launch { runCatching { if (reel.likedByMe) client.api().unlike(reel.id) else client.api().like(reel.id) } }
                        }) {
                            Icon(
                                if (reel.likedByMe) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                contentDescription = null,
                                tint = if (reel.likedByMe) NoxPalette.Blood else NoxPalette.Bone,
                            )
                        }
                        Text("${reel.likeCount}", color = NoxPalette.Bone, style = ElementTheme.typography.fontBodyXsRegular)
                        IconButton(onClick = { openComments = reel }) {
                            Icon(Icons.Filled.ChatBubbleOutline, contentDescription = null, tint = NoxPalette.Bone)
                        }
                        Text("${reel.commentCount}", color = NoxPalette.Bone, style = ElementTheme.typography.fontBodyXsRegular)
                    }
                }
            }
        }
    }
    openComments?.let { p -> NoxCommentsSheet(p, client, imageLoader) { openComments = null } }
}

/** Explore tab: popular recent posts in a 3-column grid. */
@Composable
fun NoxExploreScreen(client: NoxSocialClient, imageLoader: ImageLoader, contentPadding: PaddingValues, modifier: Modifier = Modifier) {
    var reloadKey by remember { mutableStateOf(0) }
    var load by remember { mutableStateOf<NoxLoad<List<NoxPost>>>(NoxLoad.Loading) }
    var open by remember { mutableStateOf<NoxPost?>(null) }
    LaunchedEffect(reloadKey) {
        load = NoxLoad.Loading
        load = runCatching { client.api().explore().items }.fold({ NoxLoad.Ready(it) }, { NoxLoad.Failed(it.noxMessage()) })
    }
    when (val l = load) {
        NoxLoad.Loading -> NoxLoading(modifier)
        is NoxLoad.Failed -> NoxMessage(stringResource(R.string.nox_error_loading) + "\n" + l.message, modifier) { reloadKey++ }
        is NoxLoad.Ready -> if (l.data.isEmpty()) {
            NoxMessage(stringResource(R.string.nox_explore_empty), modifier) { reloadKey++ }
        } else {
            NoxPostGrid(l.data, imageLoader, contentPadding, modifier) { open = it }
        }
    }
    open?.let { p -> NoxMediaViewer(p, imageLoader) { open = null } }
}

@Composable
fun NoxPostGrid(
    posts: List<NoxPost>,
    imageLoader: ImageLoader,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    header: (@Composable () -> Unit)? = null,
    onClick: (NoxPost) -> Unit,
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = modifier.fillMaxSize(),
    ) {
        if (header != null) {
            item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) { header() }
        }
        items(posts, key = { it.id }) { post ->
            NoxMediaTile(post, imageLoader) { onClick(post) }
        }
    }
}
