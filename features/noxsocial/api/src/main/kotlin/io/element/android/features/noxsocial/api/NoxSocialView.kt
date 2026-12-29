/*
 * Nox — modified fork of Element X Android.
 * SPDX-License-Identifier: AGPL-3.0-only.
 */

package io.element.android.features.noxsocial.api

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** The Nox social tabs shown next to "Chats" in the home bottom bar. */
enum class NoxSocialTab { Feed, Reels, Explore, Profile }

/**
 * Renders one Nox social tab (feed/stories, reels, explore, own profile).
 * Data comes from the nox-social REST API (/api/...) on the same server as the Matrix homeserver,
 * authenticated with the current Matrix access token.
 */
fun interface NoxSocialView {
    @Composable
    fun Render(
        tab: NoxSocialTab,
        contentPadding: PaddingValues,
        modifier: Modifier,
    )
}
