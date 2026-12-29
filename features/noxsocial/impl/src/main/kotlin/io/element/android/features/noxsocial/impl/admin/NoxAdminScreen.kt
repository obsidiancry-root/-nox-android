/*
 * Nox — modified fork of Element X Android.
 * SPDX-License-Identifier: AGPL-3.0-only.
 */

package io.element.android.features.noxsocial.impl.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.element.android.compound.theme.ElementTheme
import io.element.android.compound.theme.NoxPalette
import io.element.android.features.noxsocial.impl.R
import io.element.android.features.noxsocial.impl.api.NoxAdminUser
import io.element.android.features.noxsocial.impl.api.NoxAnnouncementCreate
import io.element.android.features.noxsocial.impl.api.NoxBanRequest
import io.element.android.features.noxsocial.impl.api.NoxGhostRequest
import io.element.android.features.noxsocial.impl.api.NoxInviteCreate
import io.element.android.features.noxsocial.impl.api.NoxReport
import io.element.android.features.noxsocial.impl.api.NoxResolveReport
import io.element.android.features.noxsocial.impl.api.NoxSocialClient
import io.element.android.features.noxsocial.impl.ui.NoxLoad
import io.element.android.features.noxsocial.impl.ui.NoxLoading
import io.element.android.features.noxsocial.impl.ui.NoxMessage
import io.element.android.features.noxsocial.impl.ui.noxMessage
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonPrimitive

/**
 * Hidden admin panel, backed by nox-social /api/admin/ endpoints. The server enforces admin rights (404 otherwise)
 * and writes every action to its audit log. It manages the SOCIAL layer only: it cannot read anyone's
 * private messages and does no tracking.
 */
@Composable
fun NoxAdminScreen(client: NoxSocialClient, modifier: Modifier = Modifier) {
    var tab by remember { mutableStateOf(0) }
    val titles = listOf(
        R.string.nox_admin_stats,
        R.string.nox_admin_reports,
        R.string.nox_admin_users,
        R.string.nox_admin_announce,
        R.string.nox_admin_ghost,
        R.string.nox_admin_invites,
    )
    Column(modifier.fillMaxSize().padding(top = 72.dp)) {
        Text(
            stringResource(R.string.nox_admin),
            style = ElementTheme.typography.fontHeadingMdBold,
            color = NoxPalette.Amber,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
        Text(
            stringResource(R.string.nox_admin_audit_note),
            style = ElementTheme.typography.fontBodyXsRegular,
            color = ElementTheme.colors.textSecondary,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )
        ScrollableTabRow(selectedTabIndex = tab, edgePadding = 8.dp) {
            titles.forEachIndexed { i, res ->
                Tab(selected = tab == i, onClick = { tab = i }, text = { Text(stringResource(res)) })
            }
        }
        Column(Modifier.fillMaxSize().padding(16.dp)) {
            when (tab) {
                0 -> StatsTab(client)
                1 -> ReportsTab(client)
                2 -> UsersTab(client)
                3 -> AnnounceTab(client)
                4 -> GhostTab(client)
                else -> InvitesTab(client)
            }
        }
    }
}

@Composable
private fun StatsTab(client: NoxSocialClient) {
    var load by remember { mutableStateOf<NoxLoad<JsonObject>>(NoxLoad.Loading) }
    LaunchedEffect(Unit) {
        load = runCatching {
            val r = client.api().adminStats()
            r.body() ?: error("HTTP ${r.code()}")
        }.fold({ NoxLoad.Ready(it) }, { NoxLoad.Failed(it.noxMessage()) })
    }
    when (val l = load) {
        NoxLoad.Loading -> NoxLoading()
        is NoxLoad.Failed -> NoxMessage(l.message)
        is NoxLoad.Ready -> LazyColumn {
            items(l.data.entries.toList(), key = { it.key }) { (k, v) ->
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                    Text(k, color = ElementTheme.colors.textSecondary, modifier = Modifier.weight(1f))
                    Text(v.toString().trim('"'), color = ElementTheme.colors.textPrimary)
                }
                HorizontalDivider(color = ElementTheme.colors.separatorSecondary)
            }
        }
    }
}

@Composable
private fun ReportsTab(client: NoxSocialClient) {
    val scope = rememberCoroutineScope()
    var reloadKey by remember { mutableStateOf(0) }
    var load by remember { mutableStateOf<NoxLoad<List<NoxReport>>>(NoxLoad.Loading) }
    LaunchedEffect(reloadKey) {
        load = runCatching { client.api().adminReports("open").items }.fold({ NoxLoad.Ready(it) }, { NoxLoad.Failed(it.noxMessage()) })
    }
    when (val l = load) {
        NoxLoad.Loading -> NoxLoading()
        is NoxLoad.Failed -> NoxMessage(l.message) { reloadKey++ }
        is NoxLoad.Ready -> if (l.data.isEmpty()) {
            NoxMessage(stringResource(R.string.nox_admin_no_reports))
        } else {
            LazyColumn {
                items(l.data, key = { it.id }) { r ->
                    Column(Modifier.padding(vertical = 8.dp)) {
                        Text("#${r.id} · ${r.targetType} ${r.targetId}", color = NoxPalette.Amber)
                        Text(r.reason, color = ElementTheme.colors.textPrimary)
                        Text(r.reporter, color = ElementTheme.colors.textSecondary, style = ElementTheme.typography.fontBodyXsRegular)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = {
                                scope.launch { runCatching { client.api().adminResolveReport(r.id, NoxResolveReport("resolve")) }; reloadKey++ }
                            }) { Text(stringResource(R.string.nox_admin_resolve)) }
                            TextButton(onClick = {
                                scope.launch { runCatching { client.api().adminResolveReport(r.id, NoxResolveReport("dismiss")) }; reloadKey++ }
                            }) { Text(stringResource(R.string.nox_admin_dismiss)) }
                        }
                        HorizontalDivider(color = ElementTheme.colors.separatorSecondary)
                    }
                }
            }
        }
    }
}

@Composable
private fun UsersTab(client: NoxSocialClient) {
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var reloadKey by remember { mutableStateOf(0) }
    var load by remember { mutableStateOf<NoxLoad<List<NoxAdminUser>>>(NoxLoad.Loading) }
    var error by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(reloadKey) {
        load = runCatching { client.api().adminUsers(query.trim()).items }.fold({ NoxLoad.Ready(it) }, { NoxLoad.Failed(it.noxMessage()) })
    }
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it.take(100) },
                label = { Text(stringResource(R.string.nox_admin_search)) },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = { reloadKey++ }) { Text("↵") }
        }
        error?.let { Text(it, color = NoxPalette.Blood) }
        when (val l = load) {
            NoxLoad.Loading -> NoxLoading()
            is NoxLoad.Failed -> NoxMessage(l.message) { reloadKey++ }
            is NoxLoad.Ready -> LazyColumn {
                items(l.data, key = { it.mxid }) { u ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(u.displayName ?: u.mxid, color = ElementTheme.colors.textPrimary)
                            Text("${u.mxid} · ${u.role}" + if (u.banned) " · banned" else "", color = ElementTheme.colors.textSecondary, style = ElementTheme.typography.fontBodyXsRegular)
                        }
                        OutlinedButton(onClick = {
                            scope.launch {
                                runCatching {
                                    if (u.banned) client.api().adminUnban(u.mxid) else client.api().adminBan(u.mxid, NoxBanRequest())
                                }.onFailure { error = it.noxMessage() }
                                reloadKey++
                            }
                        }) { Text(stringResource(if (u.banned) R.string.nox_admin_unban else R.string.nox_admin_ban)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnnounceTab(client: NoxSocialClient) {
    val scope = rememberCoroutineScope()
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var status by remember { mutableStateOf<String?>(null) }
    val publishedText = stringResource(R.string.nox_admin_published)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(value = title, onValueChange = { title = it.take(200) }, label = { Text(stringResource(R.string.nox_admin_title)) }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(value = body, onValueChange = { body = it.take(5000) }, label = { Text(stringResource(R.string.nox_admin_body)) }, minLines = 4, modifier = Modifier.fillMaxWidth())
        Button(
            enabled = title.isNotBlank() && body.isNotBlank(),
            onClick = {
                scope.launch {
                    status = runCatching { client.api().adminAnnounce(NoxAnnouncementCreate(title.trim(), body.trim())) }
                        .fold({ title = ""; body = ""; publishedText }, { it.noxMessage() })
                }
            },
        ) { Text(stringResource(R.string.nox_admin_publish)) }
        status?.let { Text(it, color = NoxPalette.Amber) }
    }
}

@Composable
private fun GhostTab(client: NoxSocialClient) {
    val scope = rememberCoroutineScope()
    var enabled by remember { mutableStateOf<Boolean?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        enabled = runCatching { client.api().me().ghostMode ?: false }.getOrNull()
    }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.nox_admin_ghost), color = ElementTheme.colors.textPrimary, modifier = Modifier.weight(1f))
            Switch(
                checked = enabled == true,
                enabled = enabled != null,
                onCheckedChange = { wanted ->
                    scope.launch {
                        runCatching { client.api().adminGhost(NoxGhostRequest(wanted)).ghostMode }
                            .onSuccess { enabled = it }
                            .onFailure { error = it.noxMessage() }
                    }
                },
            )
        }
        Text(stringResource(R.string.nox_admin_ghost_help), color = ElementTheme.colors.textSecondary, style = ElementTheme.typography.fontBodySmRegular)
        error?.let { Text(it, color = NoxPalette.Blood) }
    }
}

@Composable
private fun InvitesTab(client: NoxSocialClient) {
    val scope = rememberCoroutineScope()
    var reloadKey by remember { mutableStateOf(0) }
    var load by remember { mutableStateOf<NoxLoad<List<JsonObject>>>(NoxLoad.Loading) }
    var created by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(reloadKey) {
        load = runCatching { client.api().adminInvites().items }.fold({ NoxLoad.Ready(it) }, { NoxLoad.Failed(it.noxMessage()) })
    }
    Column {
        Button(onClick = {
            scope.launch {
                created = runCatching { client.api().adminCreateInvite(NoxInviteCreate(usesAllowed = 1, expiryDays = 7)) }
                    .fold({ it.tokenOrNull() ?: it.toString() }, { it.noxMessage() })
                reloadKey++
            }
        }) { Text(stringResource(R.string.nox_admin_create_invite)) }
        created?.let {
            Spacer(Modifier.height(8.dp))
            // Shown once so the owner can pass it on; it is not logged in full on the server either.
            Text(it, color = NoxPalette.Amber, style = ElementTheme.typography.fontBodyLgMedium)
        }
        Spacer(Modifier.height(8.dp))
        when (val l = load) {
            NoxLoad.Loading -> NoxLoading()
            is NoxLoad.Failed -> NoxMessage(stringResource(R.string.nox_admin_invites_unavailable) + "\n" + l.message) { reloadKey++ }
            is NoxLoad.Ready -> LazyColumn {
                items(l.data) { inv ->
                    val token = inv.tokenOrNull().orEmpty()
                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(token.take(6) + "…", color = ElementTheme.colors.textPrimary)
                            Text(
                                inv.filterKeys { it != "token" }.entries.joinToString(" · ") { "${it.key}=${it.value}" },
                                color = ElementTheme.colors.textSecondary,
                                style = ElementTheme.typography.fontBodyXsRegular,
                            )
                        }
                        if (token.isNotEmpty()) {
                            TextButton(onClick = {
                                scope.launch { runCatching { client.api().adminRevokeInvite(token) }; reloadKey++ }
                            }) { Text(stringResource(R.string.nox_admin_revoke)) }
                        }
                    }
                }
            }
        }
    }
}

private fun JsonObject.tokenOrNull(): String? = (this["token"] as? JsonPrimitive)?.let { runCatching { it.jsonPrimitive.content }.getOrNull() }
