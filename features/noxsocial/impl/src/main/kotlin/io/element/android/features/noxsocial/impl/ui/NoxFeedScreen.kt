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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.ImageLoader
import io.element.android.compound.theme.ElementTheme
import io.element.android.compound.theme.NoxPalette
import io.element.android.features.noxsocial.impl.R
import io.element.android.features.noxsocial.impl.api.NoxAnnouncement
import io.element.android.features.noxsocial.impl.api.NoxAuthor
import io.element.android.features.noxsocial.impl.api.NoxPost
import io.element.android.features.noxsocial.impl.api.NoxSocialClient
import io.element.android.features.noxsocial.impl.api.NoxStoryGroup
import kotlinx.coroutines.launch

/** Feed tab: announcements, a stories row, then posts from people I follow (and my own). */
@Composable
fun NoxFeedScreen(client: NoxSocialClient, imageLoader: ImageLoader, contentPadding: PaddingValues, modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    var reloadKey by remember { mutableStateOf(0) }
    var stories by remember { mutableStateOf<List<NoxStoryGroup>>(emptyList()) }
    var announcements by remember { mutableStateOf<List<NoxAnnouncement>>(emptyList()) }
    var posts by remember { mutableStateOf<NoxLoad<List<NoxPost>>>(NoxLoad.Loading) }
    var cursor by remember { mutableStateOf<String?>(null) }
    var loadingMore by remember { mutableStateOf(false) }
    var openStory by remember { mutableStateOf<NoxStoryGroup?>(null) }
    var openMedia by remember { mutableStateOf<NoxPost?>(null) }
    var openComments by remember { mutableStateOf<NoxPost?>(null) }
    var reportPost by remember { mutableStateOf<NoxPost?>(null) }
    var create by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(reloadKey) {
        posts = NoxLoad.Loading
        runCatching {
            val api = client.api()
            stories = runCatching { api.stories().items }.getOrDefault(emptyList())
            announcements = runCatching { api.announcements().items }.getOrDefault(emptyList())
            api.feed()
        }.onSuccess { page ->
            cursor = page.nextCursor
            posts = NoxLoad.Ready(page.items)
        }.onFailure { posts = NoxLoad.Failed(it.noxMessage()) }
    }

    fun replace(updated: NoxPost) {
        val current = posts
        if (current is NoxLoad.Ready) posts = NoxLoad.Ready(current.data.map { if (it.id == updated.id) updated else it })
    }

    fun toggleLike(post: NoxPost) {
        val optimistic = post.copy(likedByMe = !post.likedByMe, likeCount = post.likeCount + if (post.likedByMe) -1 else 1)
        replace(optimistic)
        scope.launch {
            runCatching { if (post.likedByMe) client.api().unlike(post.id) else client.api().like(post.id) }
                .onFailure { replace(post) }
        }
    }

    val listState = rememberLazyListState()
    val nearEnd by remember {
        derivedStateOf {
            val last = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            last >= listState.layoutInfo.totalItemsCount - 3
        }
    }
    LaunchedEffect(nearEnd, cursor) {
        val next = cursor
        val current = posts
        if (nearEnd && next != null && !loadingMore && current is NoxLoad.Ready) {
            loadingMore = true
            runCatching { client.api().feed(cursor = next) }.onSuccess { page ->
                cursor = page.nextCursor
                posts = NoxLoad.Ready(current.data + page.items)
            }
            loadingMore = false
        }
    }

    Box(modifier.fillMaxSize()) {
        LazyColumn(state = listState, contentPadding = contentPadding, modifier = Modifier.fillMaxSize()) {
            items(announcements, key = { "a${it.id}" }) { a ->
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                        .background(NoxPalette.AmberSubtle, RoundedCornerShape(12.dp))
                        .padding(12.dp)
                ) {
                    Text(a.title, color = NoxPalette.Amber, style = ElementTheme.typography.fontBodyMdMedium)
                    Text(a.body, color = ElementTheme.colors.textPrimary, style = ElementTheme.typography.fontBodySmRegular)
                }
            }
            item(key = "stories") {
                StoriesRow(
                    myId = client.myUserId,
                    groups = stories,
                    imageLoader = imageLoader,
                    onAddStory = { create = "story" },
                    onOpen = { openStory = it },
                )
                HorizontalDivider(color = ElementTheme.colors.separatorPrimary)
            }
            when (val p = posts) {
                NoxLoad.Loading -> item { NoxLoading(Modifier.height(240.dp)) }
                is NoxLoad.Failed -> item {
                    NoxMessage(stringResource(R.string.nox_error_loading) + "\n" + p.message, Modifier.height(280.dp)) { reloadKey++ }
                }
                is NoxLoad.Ready -> {
                    if (p.data.isEmpty()) {
                        item { NoxMessage(stringResource(R.string.nox_feed_empty), Modifier.height(240.dp)) }
                    }
                    items(p.data, key = { it.id }) { post ->
                        NoxPostCard(
                            post = post,
                            imageLoader = imageLoader,
                            onToggleLike = { toggleLike(post) },
                            onOpenComments = { openComments = post },
                            onOpenMedia = { openMedia = post },
                            onReport = { reportPost = post },
                        )
                    }
                }
            }
        }
        androidx.compose.material3.FloatingActionButton(
            onClick = { create = "post" },
            containerColor = NoxPalette.BruisedViolet,
            contentColor = NoxPalette.Bone,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = contentPadding.calculateBottomPadding() + 16.dp, end = 16.dp),
        ) { Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.nox_new_post)) }
    }

    openStory?.let { g -> NoxStoryViewer(g, client, imageLoader) { openStory = null; reloadKey++ } }
    openMedia?.let { p -> NoxMediaViewer(p, imageLoader) { openMedia = null } }
    openComments?.let { p -> NoxCommentsSheet(p, client, imageLoader) { openComments = null; reloadKey++ } }
    reportPost?.let { p -> NoxReportDialog("post", p.id.toString(), client) { reportPost = null } }
    create?.let { purpose ->
        NoxCreateDialog(purpose, client, onDismiss = { create = null }, onCreated = { create = null; reloadKey++ })
    }
}

@Composable
private fun StoriesRow(
    myId: String,
    groups: List<NoxStoryGroup>,
    imageLoader: ImageLoader,
    onAddStory: () -> Unit,
    onOpen: (NoxStoryGroup) -> Unit,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "add") {
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(68.dp).clickable(onClick = onAddStory)) {
                Box(
                    Modifier.size(56.dp).background(NoxPalette.Surface3, CircleShape),
                    contentAlignment = Alignment.Center,
                ) { Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.nox_new_story), tint = NoxPalette.Amber) }
                Spacer(Modifier.height(4.dp))
                Text(stringResource(R.string.nox_your_story), style = ElementTheme.typography.fontBodyXsRegular, color = ElementTheme.colors.textSecondary, maxLines = 1)
            }
        }
        items(groups, key = { it.author.mxid ?: it.hashCode().toString() }) { g ->
            val author: NoxAuthor = g.author
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(68.dp).clickable { onOpen(g) }) {
                NoxAvatar(author, imageLoader, size = 52, ring = !g.allSeen)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (author.mxid == myId) stringResource(R.string.nox_your_story) else author.label,
                    style = ElementTheme.typography.fontBodyXsRegular,
                    color = ElementTheme.colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
