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

import gg.essential.connectionmanager.common.packet.telemetry.ClientTelemetryPacket
import gg.essential.connectionmanager.common.packet.telemetry.ServerRecognizedTelemetryPacket
import gg.essential.gui.elementa.state.v2.MutableState
import gg.essential.gui.elementa.state.v2.mutableStateOf
import gg.essential.network.CMConnection
import gg.essential.network.connectionmanager.NetworkedManager
import gg.essential.network.connectionmanager.queue.SequentialPacketQueue
import gg.essential.network.registerPacketHandler

open class TelemetryManagerImpl(
    private val cmConnection: CMConnection,
    private val collectOptionalTelemetry: MutableState<Boolean>,
) : TelemetryManager, NetworkedManager {
    private val telemetryQueue: SequentialPacketQueue = SequentialPacketQueue.Builder(cmConnection)
        .onTimeoutSkip()
        .create()
    private val packetList = mutableListOf<ClientTelemetryPacket>()
    private var recognizedTelemetryKeys: List<String>? = null

    protected val wantToShowOptInModal = mutableStateOf(false)

    init {
        cmConnection.registerOnConnected {
            recognizedTelemetryKeys = null // The ServerRecognizedTelemetryPacket will be sent by the server after connection to set this
        }

        cmConnection.registerPacketHandler { packet: ServerRecognizedTelemetryPacket ->
            setRecognizedTelemetryKeys(packet.recognizedTelemetry)
            val acceptedTelemetryCategories = packet.acceptedTelemetryCategories
            if (acceptedTelemetryCategories != null) {
                if (acceptedTelemetryCategories.isEmpty()) {
                    // Empty categories list means either a new user or user just upgraded to telemetry opt-in, so we force them to select an option.
                    wantToShowOptInModal.set(true)
                } else {
                    collectOptionalTelemetry.set(acceptedTelemetryCategories.contains("OPTIONAL"))
                }
            }
        }
    }

    private fun setRecognizedTelemetryKeys(keys: List<String>) {
        recognizedTelemetryKeys = keys

        // Send all pending packets now that they can be filtered by recognizedTelemetryKeys
        if (packetList.isNotEmpty()) {
            // New list to iterate, as enqueue() may result in packetList.add(), if the connection was somehow lost
            val pendingPackets = packetList.toList()
            packetList.clear()
            pendingPackets.forEach { enqueue(it) }
        }
    }

    // Adds the packet to a SequentialPacketQueue if the user is connected, authenticated, and recognizedTelemetryKeys is set and matching
    // Otherwise, adds the packet to a list to be processed when the recognizedTelemetryKeys are received after connection
    override fun enqueue(packet: ClientTelemetryPacket) {
        val recognizedTelemetryKeys = recognizedTelemetryKeys
        if (cmConnection.isOpen && recognizedTelemetryKeys != null) {
            // Only enqueue the packet if it has a server recognized telemetry key
            if (recognizedTelemetryKeys.contains(packet.key)) {
                telemetryQueue.enqueue(packet)
            }
        } else {
            packetList.add(packet)
        }
    }
}
