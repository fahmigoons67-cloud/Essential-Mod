/*
 * Copyright (c) 2024 ModCore Inc. All rights reserved.
 *
 * This code is part of ModCore Inc.'s Essential Mod repository and is protected
 * under copyright registration # TX0009138511. For the full license, see:
 * https://github.com/EssentialGG/Essential/blob/main/LICENSE
 *
 * You may not use, copy, reproduce, modify, sell, license, distribute,
 * commercialize, or otherwise exploit, or create derivative works based
 * upon, this file or any other in this repository, all of which is reserved by Essential.
 */
package gg.essential.gui.modals

import gg.essential.gui.EssentialPalette
import gg.essential.gui.elementa.state.v2.MutableState
import gg.essential.gui.layoutdsl.Alignment
import gg.essential.gui.layoutdsl.Arrangement
import gg.essential.gui.layoutdsl.LayoutScope
import gg.essential.gui.layoutdsl.Modifier
import gg.essential.gui.layoutdsl.checkboxAlt
import gg.essential.gui.layoutdsl.color
import gg.essential.gui.layoutdsl.font
import gg.essential.gui.layoutdsl.hoverColor
import gg.essential.gui.layoutdsl.hoverScope
import gg.essential.gui.layoutdsl.icon
import gg.essential.gui.layoutdsl.onLeftClick
import gg.essential.gui.layoutdsl.row
import gg.essential.gui.layoutdsl.shadow
import gg.essential.gui.layoutdsl.text
import gg.essential.gui.layoutdsl.underline
import gg.essential.gui.layoutdsl.wrappedText
import gg.essential.universal.USound
import gg.essential.util.openInBrowser
import java.net.URI

internal fun LayoutScope.onboardingTitle(text: String) {
    text(
        text,
        Modifier
            .color(EssentialPalette.MODAL_TITLE_BLUE)
            .font(EssentialPalette.MINECRAFT_TEN_SIMPLE)
            .shadow(EssentialPalette.BLACK),
    )
}

internal fun LayoutScope.onboardingDescription(text: String) {
    wrappedText(
        text,
        lineSpacing = 10f,
        centered = true,
        modifier = Modifier.shadow(EssentialPalette.BLACK),
    )
}

internal fun LayoutScope.externalLink(text: String, uri: URI, showArrow: Boolean = false) {
    val modifier = Modifier
        .color(EssentialPalette.TEXT)
        .hoverColor(EssentialPalette.TEXT_HIGHLIGHT)
        .shadow(EssentialPalette.BLACK)

    val openLink = Modifier.hoverScope().onLeftClick { event ->
        event.stopPropagation()
        USound.playButtonPress()
        openInBrowser(uri)
    }

    // Not using `wrappedText`, as it would put an underline on the space between the `text` and the `arrow`, e.g:
    // ```
    // Learn more about analytics {arrow}
    // ___________________________
    //                           ^
    // ```
    //
    // When we actually want:
    // ```
    // Learn more about analytics {arrow}
    // __________________________
    //                           ^
    // ```
    row(openLink, Arrangement.spacedBy(5f)) {
        text(text, modifier.underline())

        if (showArrow) {
            icon(EssentialPalette.ARROW_UP_RIGHT_5X5, modifier)
        }
    }
}

internal fun LayoutScope.labelledCheckbox(checked: MutableState<Boolean>, label: LayoutScope.() -> Unit) {
    row(
        Modifier.onLeftClick {
            USound.playButtonPress()
            checked.set { !it }
        },
        Arrangement.spacedBy(5f),
        Alignment.Center(true),
    ) {
        checkboxAlt(checked, outline = false, modifier = Modifier.shadow(EssentialPalette.BLACK))
        label()
    }
}
