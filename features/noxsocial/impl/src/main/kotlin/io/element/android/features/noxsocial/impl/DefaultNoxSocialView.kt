/*
 * Nox — modified fork of Element X Android.
 * SPDX-License-Identifier: AGPL-3.0-only.
 */

package io.element.android.features.noxsocial.impl

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import io.element.android.features.noxsocial.api.NoxSocialTab
import io.element.android.features.noxsocial.api.NoxSocialView
import io.element.android.features.noxsocial.impl.api.NoxSocialClient
import io.element.android.features.noxsocial.impl.ui.NoxExploreScreen
import io.element.android.features.noxsocial.impl.ui.NoxFeedScreen
import io.element.android.features.noxsocial.impl.ui.NoxProfileScreen
import io.element.android.features.noxsocial.impl.ui.NoxReelsScreen
import io.element.android.features.noxsocial.impl.ui.rememberNoxImageLoader
import io.element.android.libraries.di.SessionScope

@ContributesBinding(SessionScope::class)
@Inject
class DefaultNoxSocialView(
    private val client: NoxSocialClient,
) : NoxSocialView {
    @Composable
    override fun Render(tab: NoxSocialTab, contentPadding: PaddingValues, modifier: Modifier) {
        val imageLoader = rememberNoxImageLoader(client)
        when (tab) {
            NoxSocialTab.Feed -> NoxFeedScreen(client, imageLoader, contentPadding, modifier)
            NoxSocialTab.Reels -> NoxReelsScreen(client, imageLoader, modifier)
            NoxSocialTab.Explore -> NoxExploreScreen(client, imageLoader, contentPadding, modifier)
            NoxSocialTab.Profile -> NoxProfileScreen(client, imageLoader, contentPadding, modifier)
        }
    }
}
