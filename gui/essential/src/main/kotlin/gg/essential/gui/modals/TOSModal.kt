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

import gg.essential.data.OnboardingData
import gg.essential.gui.EssentialPalette
import gg.essential.gui.common.OutlineButtonStyle
import gg.essential.gui.common.modal.EssentialModal2
import gg.essential.gui.common.textStyle
import gg.essential.gui.elementa.state.v2.State
import gg.essential.gui.elementa.state.v2.await
import gg.essential.gui.elementa.state.v2.combinators.letState
import gg.essential.gui.elementa.state.v2.mutableStateOf
import gg.essential.gui.layoutdsl.Alignment
import gg.essential.gui.layoutdsl.Arrangement
import gg.essential.gui.layoutdsl.LayoutScope
import gg.essential.gui.layoutdsl.Modifier
import gg.essential.gui.layoutdsl.color
import gg.essential.gui.layoutdsl.column
import gg.essential.gui.layoutdsl.fillWidth
import gg.essential.gui.layoutdsl.shadow
import gg.essential.gui.layoutdsl.tag
import gg.essential.gui.layoutdsl.text
import gg.essential.gui.layoutdsl.width
import gg.essential.gui.layoutdsl.wrappedText
import gg.essential.gui.overlay.ModalFlow
import gg.essential.gui.overlay.ModalManager
import gg.essential.network.connectionmanager.ConnectionManagerStatus
import gg.essential.util.ESSENTIAL_PRIVACY_POLICY_URI
import gg.essential.util.ESSENTIAL_TERMS_OF_USE_URI
import gg.essential.util.GuiEssentialPlatform.Companion.platform

class TOSModal(
    modalManager: ModalManager,
    private val requiresAuth: Boolean = false,
    private val continuation: ModalFlow.ModalContinuation<Boolean>
) : EssentialModal2(modalManager, true) {

    private val ageCheckbox = mutableStateOf(false)
    private val termsAndPrivacyCheckbox = mutableStateOf(false)
    private val isConnecting = mutableStateOf(false)

    override fun LayoutScope.layoutContent(modifier: Modifier) {
        // The spacing is larger than the design's 14px, as text is shorter than its line height in the design.
        layoutContentImpl(modifier.width(270f), Arrangement.spacedBy(15f))
    }

    override fun LayoutScope.layoutTitle() {
        onboardingTitle("Welcome to Essential")
    }

    override fun LayoutScope.layoutBody() {
        column(Modifier.fillWidth(), Arrangement.spacedBy(16f)) {
            onboardingDescription(
                """
                    We care about your privacy and safety.
                    Please read the terms carefully and
                    confirm your age.
                """.trimIndent()
            )

            column(Arrangement.spacedBy(6f), Alignment.Start) {
                val labelStyle = Modifier.color(EssentialPalette.TEXT).shadow(EssentialPalette.BLACK)

                labelledCheckbox(ageCheckbox) {
                    text("I'm 13+ with parental consent, or 18+", labelStyle)
                }

                labelledCheckbox(termsAndPrivacyCheckbox) {
                    wrappedText("I accept {tos} & {privacy}", textModifier = labelStyle) {
                        "tos" { externalLink("Terms of Use", ESSENTIAL_TERMS_OF_USE_URI) }
                        "privacy" { externalLink("Privacy Policy", ESSENTIAL_PRIVACY_POLICY_URI) }
                    }
                }
            }
        }
    }

    override fun LayoutScope.layoutButtons() {
        column(Modifier.fillWidth(), Arrangement.spacedBy(4f)) {
            agreeButton()
            cancelButton()
        }
    }

    private fun LayoutScope.agreeButton() {
        outlineButton(
            Modifier.fillWidth().shadow().tag(PrimaryAction),
            style = { OutlineButtonStyle.BLUE },
            disabled = { isConnecting() || !ageCheckbox() || !termsAndPrivacyCheckbox() },
            action = {
                if (requiresAuth && !platform.cmConnection.isOpen) {
                    isConnecting.set(true)
                }
                replaceWith(continuation.resume(true))
            },
        ) { style ->
            text({ if (isConnecting()) "Connecting..." else "Agree & Continue" }, Modifier.textStyle(style))
        }
    }

    private fun LayoutScope.cancelButton() {
        outlineButton(
            Modifier.fillWidth().shadow(),
            disabled = isConnecting,
            action = { replaceWith(continuation.resume(false)) },
        ) { style ->
            text("Cancel", Modifier.textStyle(style))
        }
    }
}

suspend fun ModalFlow.tosModal(connectionStatus: State<ConnectionManagerStatus?>): Boolean {
    val acceptedTos = awaitModal { continuation ->
        TOSModal(
            modalManager,
            requiresAuth = true,
            continuation = continuation,
        )
    }
    if (acceptedTos) {
        OnboardingData.setAcceptedTos()

        if (!platform.cmConnection.isOpen) {
            val status = connectionStatus
                .letState { status ->
                    if (status == ConnectionManagerStatus.TOSNotAccepted) return@letState null
                    if (status != ConnectionManagerStatus.Success) return@letState status
                    if (!platform.suspensionManager.isLoaded()) return@letState null
                    if (!platform.rulesManager.isLoaded()) return@letState null
                    ConnectionManagerStatus.Success
                }.await { it != null }

            when {
                status == ConnectionManagerStatus.Outdated -> updateRequiredModal()
                status != ConnectionManagerStatus.Success -> connectionManagerErrorModal(connectionStatus)
            }
        }
    }
    return acceptedTos
}
