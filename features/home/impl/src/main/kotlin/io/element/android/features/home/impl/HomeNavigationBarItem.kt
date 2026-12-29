/*
 * Copyright (c) 2025 Element Creations Ltd.
 * Copyright 2025 New Vector Ltd.
 * Modified for Nox (2026): added the Feed, Reels, Explore and Profile tabs; Spaces hidden from the bar.
 *
 * SPDX-License-Identifier: AGPL-3.0-only OR LicenseRef-Element-Commercial.
 * Please see LICENSE files in the repository root for full details.
 */

package io.element.android.features.home.impl

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.DynamicFeed
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.SlowMotionVideo
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.DynamicFeed
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.SlowMotionVideo
import androidx.compose.runtime.Composable
import io.element.android.compound.tokens.generated.CompoundIcons
import io.element.android.features.noxsocial.api.NoxSocialTab

enum class HomeNavigationBarItem(
    @StringRes
    val labelRes: Int,
    /** Nox: the social tab rendered by the noxsocial feature, or null for the upstream tabs. */
    val noxTab: NoxSocialTab? = null,
    /** Nox: Spaces stays reachable through the space filters, but is not shown in the bottom bar (6 items do not fit). */
    val isInBottomBar: Boolean = true,
) {
    Chats(
        labelRes = R.string.screen_home_tab_chats
    ),
    Feed(
        labelRes = R.string.nox_tab_feed,
        noxTab = NoxSocialTab.Feed,
    ),
    Reels(
        labelRes = R.string.nox_tab_reels,
        noxTab = NoxSocialTab.Reels,
    ),
    Explore(
        labelRes = R.string.nox_tab_explore,
        noxTab = NoxSocialTab.Explore,
    ),
    Profile(
        labelRes = R.string.nox_tab_profile,
        noxTab = NoxSocialTab.Profile,
    ),
    Spaces(
        labelRes = R.string.screen_home_tab_spaces,
        isInBottomBar = false,
    );

    @Composable
    fun icon(
        isSelected: Boolean,
    ) = when (this) {
        Chats -> if (isSelected) CompoundIcons.ChatSolid() else CompoundIcons.Chat()
        Feed -> if (isSelected) Icons.Filled.DynamicFeed else Icons.Outlined.DynamicFeed
        Reels -> if (isSelected) Icons.Filled.SlowMotionVideo else Icons.Outlined.SlowMotionVideo
        Explore -> if (isSelected) Icons.Filled.Explore else Icons.Outlined.Explore
        Profile -> if (isSelected) Icons.Filled.AccountCircle else Icons.Outlined.AccountCircle
        Spaces -> if (isSelected) CompoundIcons.SpaceSolid() else CompoundIcons.Space()
    }

    companion object {
        fun from(index: Int): HomeNavigationBarItem {
            return entries.getOrElse(index) { Chats }
        }
    }
}
