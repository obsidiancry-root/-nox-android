/*
 * Nox — modified fork of Element X Android.
 * Copyright 2026 Nox contributors.
 *
 * SPDX-License-Identifier: AGPL-3.0-only.
 */

package io.element.android.compound.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import io.element.android.compound.R
import io.element.android.compound.tokens.generated.SemanticColors

/**
 * The Nox gothic palette. Dark only, no neon.
 *
 * Base colours (as decided by the owner):
 * - charcoal  #121014  canvas
 * - near-black surfaces
 * - bruised violet #5B3A6B  accent (backgrounds); a lighter tint is used for accent TEXT/ICONS so it stays readable
 * - decay green #4F5D3A   secondary / success
 * - bone #E8E0D0          text
 * - amber #E0A040         highlights (links, focus ring, warnings)
 */
object NoxPalette {
    val Charcoal = Color(0xFF121014)
    val NearBlack = Color(0xFF0B0A0C)
    val Surface1 = Color(0xFF17141A)
    val Surface2 = Color(0xFF1D1921)
    val Surface3 = Color(0xFF252029)
    val Surface4 = Color(0xFF2E2833)
    val BruisedViolet = Color(0xFF5B3A6B)
    val BruisedVioletHover = Color(0xFF684379)
    val BruisedVioletPressed = Color(0xFF4A2F57)
    val BruisedVioletSubtle = Color(0xFF241A2A)
    val VioletTint = Color(0xFFB38FC6) // readable accent text/icons on charcoal
    val DecayGreen = Color(0xFF4F5D3A)
    val DecayGreenHover = Color(0xFF5B6B43)
    val DecayGreenPressed = Color(0xFF424E31)
    val DecayGreenSubtle = Color(0xFF1E2318)
    val DecayGreenTint = Color(0xFF9DB07A)
    val Bone = Color(0xFFE8E0D0)
    val BoneDim = Color(0xFFB0A797)
    val BoneMuted = Color(0xFF7F776B)
    val BoneFaint = Color(0xFF5A544C)
    val Amber = Color(0xFFE0A040)
    val AmberSubtle = Color(0xFF2E2212)
    val Blood = Color(0xFFB04A45)
}

/** Vazirmatn (SIL OFL 1.1) — Persian + Latin; bundled in res/font. */
val NoxFontFamily: FontFamily = FontFamily(
    Font(R.font.vazirmatn_regular, FontWeight.W400),
    Font(R.font.vazirmatn_medium, FontWeight.W500),
    Font(R.font.vazirmatn_semibold, FontWeight.W600),
    Font(R.font.vazirmatn_bold, FontWeight.W700),
)

/** Applies the Nox palette on top of the Compound dark semantic colours. */
fun SemanticColors.toNox(): SemanticColors = with(NoxPalette) {
    copy(
        // accent (bruised violet)
        bgAccentRest = BruisedViolet,
        bgAccentHovered = BruisedVioletHover,
        bgAccentPressed = BruisedVioletPressed,
        bgAccentSelected = BruisedViolet.copy(alpha = 0.35f),
        bgAccentSubtle = BruisedVioletSubtle,
        // primary action buttons: bone on charcoal
        bgActionPrimaryRest = Bone,
        bgActionPrimaryHovered = BoneDim,
        bgActionPrimaryPressed = BoneDim,
        bgActionPrimaryDisabled = Surface4,
        bgActionSecondaryRest = Charcoal,
        bgActionSecondaryHovered = Surface2,
        bgActionSecondaryPressed = Surface3,
        bgActionTertiaryRest = Charcoal,
        bgActionTertiaryHovered = Surface3,
        bgActionTertiarySelected = Surface4,
        // badges
        bgBadgeAccent = BruisedVioletSubtle,
        bgBadgeDefault = Surface3,
        bgBadgePrimary = BruisedViolet,
        bgBadgeSecondary = Surface3,
        // canvas / surfaces
        bgCanvasDefault = Charcoal,
        bgCanvasDefaultLevel1 = NearBlack,
        bgCanvasDisabled = Surface2,
        bgSubtlePrimary = Surface4,
        bgSubtleSecondary = Surface2,
        bgSubtleSecondaryLevel0 = Surface1,
        bgSubtleTertiary = Surface3,
        // success = decay green
        bgSuccessRest = DecayGreen,
        bgSuccessHovered = DecayGreenHover,
        bgSuccessPressed = DecayGreenPressed,
        bgSuccessSubtle = DecayGreenSubtle,
        // borders
        borderAccentPrimary = BruisedViolet,
        borderAccentSubtle = BruisedVioletSubtle,
        borderDisabled = Surface4,
        borderFocused = Amber,
        borderInteractivePrimary = BoneMuted,
        borderInteractiveSecondary = BoneFaint,
        borderInteractiveHovered = BoneDim,
        borderSuccessPrimary = DecayGreen,
        borderSuccessSubtle = DecayGreenSubtle,
        // gradients
        gradientActionStop1 = VioletTint,
        gradientActionStop2 = BruisedVioletHover,
        gradientActionStop3 = BruisedViolet,
        gradientActionStop4 = BruisedVioletPressed,
        gradientSubtleStop1 = BruisedVioletSubtle,
        gradientSubtleStop2 = Surface2,
        gradientSubtleStop3 = Surface1,
        gradientSubtleStop4 = Charcoal,
        gradientSubtleStop5 = Charcoal,
        gradientSubtleStop6 = Charcoal,
        // icons
        iconPrimary = Bone,
        iconSecondary = BoneDim,
        iconTertiary = BoneMuted,
        iconQuaternary = BoneFaint,
        iconDisabled = BoneFaint,
        iconAccentPrimary = VioletTint,
        iconAccentTertiary = DecayGreenTint,
        iconOnSolidPrimary = Charcoal,
        iconSuccessPrimary = DecayGreenTint,
        iconWarningPrimary = Amber,
        // separators
        separatorPrimary = Surface4,
        separatorSecondary = Surface3,
        // text
        textPrimary = Bone,
        textSecondary = BoneDim,
        textDisabled = BoneFaint,
        textActionPrimary = Bone,
        textActionAccent = VioletTint,
        textActionSuccess = DecayGreenTint,
        textBadgeAccent = VioletTint,
        textLinkExternal = Amber,
        textOnSolidPrimary = Charcoal,
        textSuccessPrimary = DecayGreenTint,
        textWarningPrimary = Amber,
    )
}
