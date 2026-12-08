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

import gg.essential.config.EssentialConfig
import gg.essential.gui.common.OutlineButtonStyle
import gg.essential.gui.common.modal.EssentialModal2
import gg.essential.gui.common.textStyle
import gg.essential.gui.layoutdsl.Arrangement
import gg.essential.gui.layoutdsl.LayoutScope
import gg.essential.gui.layoutdsl.Modifier
import gg.essential.gui.layoutdsl.column
import gg.essential.gui.layoutdsl.fillWidth
import gg.essential.gui.layoutdsl.shadow
import gg.essential.gui.layoutdsl.text
import gg.essential.gui.layoutdsl.width
import gg.essential.gui.overlay.ModalFlow
import gg.essential.gui.overlay.ModalManager
import gg.essential.util.ESSENTIAL_ANALYTICS_AND_DATA_SHARING_URI

class AnalyticsModal(
    modalManager: ModalManager,
    private val continuation: ModalFlow.ModalContinuation<Boolean>
) : EssentialModal2(modalManager, true) {

    override fun LayoutScope.layoutContent(modifier: Modifier) {
        // The spacing is larger than the design's 14px, as text is shorter than its line height in the design.
        layoutContentImpl(modifier.width(272f), Arrangement.spacedBy(15f))
    }

    override fun LayoutScope.layoutTitle() {
        onboardingTitle("Analytics & Improvements")
    }

    override fun LayoutScope.layoutBody() {
        column(Modifier.fillWidth(), Arrangement.spacedBy(16f)) {
            onboardingDescription("Help us improve Essential's features\nby sharing usage data.")
            externalLink("Learn more about analytics", ESSENTIAL_ANALYTICS_AND_DATA_SHARING_URI, showArrow = true)
        }
    }

    override fun LayoutScope.layoutButtons() {
        column(Modifier.fillWidth(), Arrangement.spacedBy(4f)) {
            primaryButton("Share with Essential", Modifier.fillWidth()) {
                replaceWith(continuation.resume(true))
            }

            outlineButton(Modifier.fillWidth().shadow(), style = OutlineButtonStyle.GRAY, action = {
                replaceWith(continuation.resume(false))
            }) { style ->
                text("Don't Share", Modifier.textStyle(style))
            }
        }
    }

}

suspend fun ModalFlow.analyticsModal(): Boolean {
    val acceptedAnalytics = awaitModal { AnalyticsModal(modalManager, it) }
    EssentialConfig.collectOptionalTelemetryWithSource.set { acceptedAnalytics to true }
    return acceptedAnalytics
}
