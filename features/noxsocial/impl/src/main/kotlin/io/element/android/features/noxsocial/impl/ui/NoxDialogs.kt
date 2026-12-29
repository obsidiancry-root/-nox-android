/*
 * Nox — modified fork of Element X Android.
 * SPDX-License-Identifier: AGPL-3.0-only.
 */

package io.element.android.features.noxsocial.impl.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.ImageLoader
import coil3.compose.AsyncImage
import io.element.android.compound.theme.ElementTheme
import io.element.android.compound.theme.NoxPalette
import io.element.android.features.noxsocial.impl.R
import io.element.android.features.noxsocial.impl.api.NoxComment
import io.element.android.features.noxsocial.impl.api.NoxCommentCreate
import io.element.android.features.noxsocial.impl.api.NoxPost
import io.element.android.features.noxsocial.impl.api.NoxReportCreate
import io.element.android.features.noxsocial.impl.api.NoxSocialClient
import io.element.android.features.noxsocial.impl.api.NoxStoryGroup
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Full-screen black dialog used for media, stories and sub-screens. */
@Composable
fun NoxFullScreen(onDismiss: () -> Unit, content: @Composable () -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(Modifier.fillMaxSize().background(ElementTheme.colors.bgCanvasDefault)) {
            content()
            IconButton(onClick = onDismiss, modifier = Modifier.align(Alignment.TopEnd).padding(top = 24.dp, end = 8.dp)) {
                Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.nox_close), tint = NoxPalette.Bone)
            }
        }
    }
}

@Composable
fun NoxMediaViewer(post: NoxPost, imageLoader: ImageLoader, onDismiss: () -> Unit) {
    NoxFullScreen(onDismiss) {
        if (post.isVideo) {
            NoxVideoPlayer(url = post.mediaUrl, playing = true, showControls = true, modifier = Modifier.fillMaxSize())
        } else {
            AsyncImage(
                model = post.mediaUrl,
                imageLoader = imageLoader,
                contentDescription = post.caption.ifBlank { null },
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/** Shows each story of a group for a few seconds (videos play), and tells the server it was viewed. */
@Composable
fun NoxStoryViewer(group: NoxStoryGroup, client: NoxSocialClient, imageLoader: ImageLoader, onDismiss: () -> Unit) {
    var index by remember { mutableStateOf(0) }
    val story = group.stories.getOrNull(index)
    LaunchedEffect(story?.id) {
        if (story == null) {
            onDismiss()
            return@LaunchedEffect
        }
        runCatching { client.api().viewStory(story.id) }
        delay(if (story.kind == "video") 15_000 else 5_000)
        index++
    }
    if (story == null) return
    NoxFullScreen(onDismiss) {
        Box(Modifier.fillMaxSize().background(Color.Black)) {
            if (story.kind == "video") {
                NoxVideoPlayer(url = story.mediaUrl, playing = true, modifier = Modifier.fillMaxSize())
            } else {
                AsyncImage(
                    model = story.mediaUrl,
                    imageLoader = imageLoader,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Text(
                text = "${group.author.label}  ·  ${index + 1}/${group.stories.size}",
                color = NoxPalette.Bone,
                style = ElementTheme.typography.fontBodyMdMedium,
                modifier = Modifier.align(Alignment.TopStart).padding(top = 36.dp, start = 16.dp),
            )
            Row(Modifier.align(Alignment.BottomCenter).padding(24.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedButton(onClick = { if (index > 0) index-- }) { Text("‹") }
                OutlinedButton(onClick = { index++ }) { Text("›") }
            }
        }
    }
}

@Composable
fun NoxCommentsSheet(post: NoxPost, client: NoxSocialClient, imageLoader: ImageLoader, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    var load by remember { mutableStateOf<NoxLoad<List<NoxComment>>>(NoxLoad.Loading) }
    var text by remember { mutableStateOf("") }
    var reloadKey by remember { mutableStateOf(0) }
    LaunchedEffect(post.id, reloadKey) {
        load = runCatching { client.api().comments(post.id).items }
            .fold({ NoxLoad.Ready(it) }, { NoxLoad.Failed(it.noxMessage()) })
    }
    NoxFullScreen(onDismiss) {
        Column(Modifier.fillMaxSize().padding(top = 72.dp)) {
            when (val l = load) {
                NoxLoad.Loading -> NoxLoading(Modifier.weight(1f))
                is NoxLoad.Failed -> NoxMessage(stringResource(R.string.nox_error_loading), Modifier.weight(1f)) { reloadKey++ }
                is NoxLoad.Ready -> LazyColumn(Modifier.weight(1f)) {
                    items(l.data, key = { it.id }) { c ->
                        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                            NoxAuthorRow(c.author, imageLoader)
                            Text(c.body, color = ElementTheme.colors.textPrimary, modifier = Modifier.padding(start = 46.dp, top = 2.dp))
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.take(2000) },
                    placeholder = { Text(stringResource(R.string.nox_add_comment)) },
                    modifier = Modifier.weight(1f),
                )
                IconButton(
                    enabled = text.isNotBlank(),
                    onClick = {
                        val body = text.trim()
                        scope.launch {
                            runCatching { client.api().addComment(post.id, NoxCommentCreate(body)) }
                                .onSuccess {
                                    text = ""
                                    reloadKey++
                                }
                        }
                    },
                ) { Icon(Icons.AutoMirrored.Filled.Send, contentDescription = stringResource(R.string.nox_send), tint = NoxPalette.VioletTint) }
            }
        }
    }
}

@Composable
fun NoxReportDialog(targetType: String, targetId: String, client: NoxSocialClient, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    var reason by remember { mutableStateOf("") }
    var sent by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(if (sent) R.string.nox_reported else R.string.nox_report)) },
        text = {
            if (!sent) {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it.take(1000) },
                    label = { Text(stringResource(R.string.nox_report_reason)) },
                )
            }
        },
        confirmButton = {
            if (sent) {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.nox_done)) }
            } else {
                TextButton(
                    enabled = reason.isNotBlank(),
                    onClick = {
                        scope.launch {
                            runCatching { client.api().report(NoxReportCreate(targetType, targetId, reason.trim())) }
                                .onSuccess { sent = true }
                        }
                    },
                ) { Text(stringResource(R.string.nox_send)) }
            }
        },
        dismissButton = { if (!sent) TextButton(onClick = onDismiss) { Text(stringResource(R.string.nox_cancel)) } },
    )
}

/**
 * Create a post or a story: pick an image/video with the system photo picker, add a caption (posts),
 * then upload through a presigned URL and create the item.
 */
@Composable
fun NoxCreateDialog(purpose: String, client: NoxSocialClient, onDismiss: () -> Unit, onCreated: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var uri by remember { mutableStateOf<Uri?>(null) }
    var caption by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { picked ->
        if (picked != null) uri = picked
    }
    val title = stringResource(if (purpose == "story") R.string.nox_new_story else R.string.nox_new_post)
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(title) },
        text = {
            Column {
                OutlinedButton(
                    enabled = !busy,
                    onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)) },
                ) { Text(stringResource(R.string.nox_pick_media)) }
                val picked = uri
                if (picked != null) {
                    Spacer(Modifier.height(8.dp))
                    val mime = context.contentResolver.getType(picked).orEmpty()
                    if (mime.startsWith("image/")) {
                        AsyncImage(model = picked, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(120.dp))
                    } else {
                        Text(mime, color = ElementTheme.colors.textSecondary)
                    }
                }
                if (purpose == "post") {
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = caption,
                        onValueChange = { caption = it.take(2200) },
                        label = { Text(stringResource(R.string.nox_caption)) },
                        enabled = !busy,
                    )
                }
                if (busy) Text(stringResource(R.string.nox_uploading), color = NoxPalette.Amber, modifier = Modifier.padding(top = 8.dp))
                error?.let { Text(stringResource(R.string.nox_upload_failed, it), color = NoxPalette.Blood, modifier = Modifier.padding(top = 8.dp)) }
            }
        },
        confirmButton = {
            Button(
                enabled = uri != null && !busy,
                onClick = {
                    val picked = uri ?: return@Button
                    busy = true
                    error = null
                    scope.launch {
                        runCatching { client.uploadAndCreate(context.contentResolver, picked, purpose, caption.trim()) }
                            .onSuccess {
                                busy = false
                                onCreated()
                            }
                            .onFailure {
                                busy = false
                                error = it.noxMessage()
                            }
                    }
                },
            ) { Text(stringResource(R.string.nox_share)) }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = onDismiss) { Text(stringResource(R.string.nox_cancel)) } },
    )
}
