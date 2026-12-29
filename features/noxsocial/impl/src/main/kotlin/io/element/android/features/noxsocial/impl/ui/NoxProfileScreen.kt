/*
 * Nox — modified fork of Element X Android.
 * SPDX-License-Identifier: AGPL-3.0-only.
 */

package io.element.android.features.noxsocial.impl.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil3.ImageLoader
import io.element.android.compound.theme.ElementTheme
import io.element.android.compound.theme.NoxPalette
import io.element.android.features.noxsocial.impl.R
import io.element.android.features.noxsocial.impl.admin.NoxAdminScreen
import io.element.android.features.noxsocial.impl.api.NoxAuthor
import io.element.android.features.noxsocial.impl.api.NoxPost
import io.element.android.features.noxsocial.impl.api.NoxProfile
import io.element.android.features.noxsocial.impl.api.NoxSocialClient

/**
 * Profile tab: my profile header and my posts grid.
 * Hidden admin entry: long-press the "☾ Nox" mark. It opens only when GET /api/admin/stats returns 200.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun NoxProfileScreen(client: NoxSocialClient, imageLoader: ImageLoader, contentPadding: PaddingValues, modifier: Modifier = Modifier) {
    var reloadKey by remember { mutableStateOf(0) }
    var profile by remember { mutableStateOf<NoxLoad<Pair<NoxProfile, List<NoxPost>>>>(NoxLoad.Loading) }
    var isAdmin by remember { mutableStateOf(false) }
    var showAdmin by remember { mutableStateOf(false) }
    var open by remember { mutableStateOf<NoxPost?>(null) }
    LaunchedEffect(reloadKey) {
        profile = NoxLoad.Loading
        profile = runCatching {
            val api = client.api()
            val me = api.me()
            me to api.profilePosts(me.mxid ?: client.myUserId).items
        }.fold({ NoxLoad.Ready(it) }, { NoxLoad.Failed(it.noxMessage()) })
        isAdmin = client.isAdmin()
    }
    when (val p = profile) {
        NoxLoad.Loading -> NoxLoading(modifier)
        is NoxLoad.Failed -> NoxMessage(stringResource(R.string.nox_error_loading) + "\n" + p.message, modifier) { reloadKey++ }
        is NoxLoad.Ready -> {
            val (me, posts) = p.data
            NoxPostGrid(
                posts = posts,
                imageLoader = imageLoader,
                contentPadding = contentPadding,
                modifier = modifier,
                header = {
                    Column(Modifier.fillMaxWidth().padding(16.dp)) {
                        Text(
                            text = "☾ " + stringResource(R.string.nox_logo),
                            color = NoxPalette.Bone,
                            style = ElementTheme.typography.fontHeadingMdBold,
                            modifier = Modifier.combinedClickable(
                                onClick = {},
                                onLongClick = { if (isAdmin) showAdmin = true },
                            ),
                        )
                        Spacer(Modifier.height(16.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            NoxAvatar(NoxAuthor(me.mxid, me.displayName, me.verified, me.avatarUrl), imageLoader, size = 72, ring = true)
                            Spacer(Modifier.width(20.dp))
                            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.SpaceEvenly) {
                                Counter(me.posts, stringResource(R.string.nox_posts))
                                Counter(me.followers, stringResource(R.string.nox_followers))
                                Counter(me.following, stringResource(R.string.nox_following))
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(me.displayName ?: me.mxid.orEmpty(), color = ElementTheme.colors.textPrimary, style = ElementTheme.typography.fontBodyLgMedium)
                        if (me.displayName != null) Text(me.mxid.orEmpty(), color = ElementTheme.colors.textSecondary, style = ElementTheme.typography.fontBodySmRegular)
                        me.bio?.takeIf { it.isNotBlank() }?.let { Text(it, color = ElementTheme.colors.textPrimary, modifier = Modifier.padding(top = 6.dp)) }
                    }
                },
                onClick = { open = it },
            )
        }
    }
    open?.let { post -> NoxMediaViewer(post, imageLoader) { open = null } }
    if (showAdmin) {
        NoxFullScreen(onDismiss = { showAdmin = false }) {
            NoxAdminScreen(client)
        }
    }
}

@Composable
private fun Counter(value: Int, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("$value", color = ElementTheme.colors.textPrimary, style = ElementTheme.typography.fontBodyLgMedium)
        Text(label, color = ElementTheme.colors.textSecondary, style = ElementTheme.typography.fontBodyXsRegular)
    }
}
