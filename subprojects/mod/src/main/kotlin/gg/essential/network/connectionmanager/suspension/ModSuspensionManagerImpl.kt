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
package gg.essential.network.connectionmanager.suspension

import gg.essential.config.EssentialConfig
import gg.essential.elementa.state.v2.ReferenceHolder
import gg.essential.gui.elementa.state.v2.State
import gg.essential.gui.elementa.state.v2.effect
import gg.essential.network.CMConnection
import gg.essential.network.connectionmanager.social.Suspension

abstract class ModSuspensionManagerImpl(
    cmConnection: CMConnection,
) : SuspensionManagerImpl(
    cmConnection,
    EssentialConfig.acknowledgedPermanentSuspension,
) {
    fun hookUp(referenceHolder: ReferenceHolder, canShowModal: State<Boolean>) {
        effect(referenceHolder) {
            activeSuspension()?.let { suspension ->
                if (suspension.unseen && canShowModal.getUntracked()) {
                    showSuspension(suspension)
                }
            }
        }
    }

    protected abstract fun showSuspension(suspension: Suspension)
}
