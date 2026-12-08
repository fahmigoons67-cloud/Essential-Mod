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

import gg.essential.gui.common.modal.EssentialModal2
import gg.essential.gui.layoutdsl.LayoutScope
import gg.essential.gui.overlay.ModalFlow
import gg.essential.gui.overlay.ModalManager

class ShareActivityModal(modalManager: ModalManager, private val continuation: ModalFlow.ModalContinuation<Boolean>) : EssentialModal2(modalManager) {
    override fun LayoutScope.layoutTitle() {
        title("Share your activity with friends?")
    }

    override fun LayoutScope.layoutBody() {
        description(
            "Display the server or world you\n" +
                "are playing on to your friends in\n" +
                "the social and multiplayer menu."
            )
    }

    override fun LayoutScope.layoutButtons() {
        primaryAndCancelButtons("Yes", "No",
            { replaceWith(continuation.resume(true)) },
            { replaceWith(continuation.resumeImmediately(false)) }
        )
    }
}