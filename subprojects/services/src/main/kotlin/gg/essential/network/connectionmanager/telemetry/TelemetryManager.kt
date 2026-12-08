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

interface TelemetryManager {
    fun enqueue(packet: ClientTelemetryPacket)

    /**
     * Called to send a piece of telemetry when the user performs a tracked action
     *
     * @param action the action the user performed.
     * @param context the action context (e.g. the emote activated)
     */
    fun clientActionPerformed(action: Actions, context: String? = null) {
        enqueue(ClientTelemetryPacket.forAction(action.name, context))
    }

    /**
     * List of tracked actions that report to infra
     */
    enum class Actions {
        EMOTE_WHEEL_ACTIVATE,
        EMOTE_ACTIVATE,
        EMOTE_WHEEL_EDIT,
        EMOTE_WARDROBE_SECTION_VIEWED,
        CART_NOT_EMPTY_WARNING,
        PERSISTENT_TOAST_CLEARED,
        PERSISTENT_TOAST_CLICKED,
    }
}
