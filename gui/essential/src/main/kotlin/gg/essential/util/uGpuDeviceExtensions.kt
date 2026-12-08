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
package gg.essential.util

import gg.essential.universal.render.UGpuDevice
import gg.essential.universal.render.UGpuTexture

fun UGpuDevice.copyTextureToTexture(source: UGpuTexture, destination: UGpuTexture) {
    require(source.width == destination.width && source.height == destination.height) { "Source size (${source.width}x${source.height}) does not match destination size (${destination.width}x${destination.height})" }

    copyTextureToTexture(
        source, 0, 0, 0, 0,
        destination, 0, 0, 0, 0,
        source.width, source.height,
    )
}
