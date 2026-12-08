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
package gg.essential.network.connectionmanager.telemetry

import gg.essential.config.EssentialConfig.collectOptionalTelemetryWithSource
import gg.essential.elementa.state.v2.ReferenceHolder
import gg.essential.gui.elementa.state.v2.State
import gg.essential.gui.elementa.state.v2.collections.trackedListOf
import gg.essential.gui.elementa.state.v2.combinators.bimapState
import gg.essential.gui.elementa.state.v2.combinators.letState
import gg.essential.gui.elementa.state.v2.memo
import gg.essential.gui.modals.analyticsModal
import gg.essential.gui.overlay.launchModalFlowForEach
import gg.essential.network.CMConnection

class ModTelemetryManagerImpl(
    cmConnection: CMConnection
) : TelemetryManagerImpl(
    cmConnection,
    collectOptionalTelemetryWithSource.bimapState({ it.first }, { it to false }),
) {
    fun hookUp(referenceHolder: ReferenceHolder, canShowModal: State<Boolean>) {
        val showOptInModal = memo { wantToShowOptInModal() && canShowModal() }
            .letState { if (it) trackedListOf(Unit) else trackedListOf()  }
        launchModalFlowForEach(referenceHolder, showOptInModal) { _ ->
            analyticsModal()
            wantToShowOptInModal.set(false)
        }
    }
}
