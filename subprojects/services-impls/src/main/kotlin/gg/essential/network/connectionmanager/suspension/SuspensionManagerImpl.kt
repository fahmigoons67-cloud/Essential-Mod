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

import gg.essential.connectionmanager.common.packet.social.ServerSocialSuspensionStatePacket
import gg.essential.gui.elementa.state.v2.MutableState
import gg.essential.gui.elementa.state.v2.State
import gg.essential.gui.elementa.state.v2.combinators.letState
import gg.essential.gui.elementa.state.v2.mutableStateOf
import gg.essential.gui.elementa.state.v2.stateUsingSystemTime
import gg.essential.network.CMConnection
import gg.essential.network.connectionmanager.NetworkedManager
import gg.essential.network.connectionmanager.social.Suspension
import gg.essential.network.registerPacketHandler

open class SuspensionManagerImpl(
    protected val connectionManager: CMConnection,
    private val acknowledgedPermanentSuspension: MutableState<Boolean>,
) : SuspensionManager, NetworkedManager {

    private var suspension = mutableStateOf<SuspensionStatus?>(null)
    override val activeSuspension: State<Suspension?> = stateUsingSystemTime { now -> suspension()?.value?.takeIf { it.isActive(now) } }
    override val isLoaded: State<Boolean> = suspension.letState { it != null }

    init {
        connectionManager.registerPacketHandler<ServerSocialSuspensionStatePacket> { packet ->
            if (packet.isSuspended) {
                suspension.set(SuspensionStatus(Suspension(packet.reason, packet.expiresAt, packet.isRecentlyStarted)))
            } else {
                suspension.set(SuspensionStatus(null))
            }
            acknowledgedPermanentSuspension.set(false)
        }
    }

    fun setPermanentlySuspended(reason: String) {
        suspension.set(SuspensionStatus(Suspension(reason, null, !acknowledgedPermanentSuspension.getUntracked())))
    }

    fun markSeen() {
        suspension.set { it?.copy(unseen = false) }
    }

    @Override
    override fun resetState() {
        suspension.set(null)
    }

    private data class SuspensionStatus(val value: Suspension?) {

        fun copy(unseen: Boolean) = SuspensionStatus(value?.copy(unseen = unseen))
    }
}
