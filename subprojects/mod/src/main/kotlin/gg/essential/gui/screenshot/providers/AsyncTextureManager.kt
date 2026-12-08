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
package gg.essential.gui.screenshot.providers

import gg.essential.gui.screenshot.ScreenshotId
import gg.essential.gui.screenshot.downsampling.PixelBuffer
import gg.essential.universal.render.UGpuTexture

interface AsyncTextureManager : AutoCloseable {
    /**
     * Queues the given [content] to be uploaded to GPU memory.
     */
    fun upload(id: ScreenshotId, content: PixelBuffer)

    /**
     * Returns the list of ids that had their textures uploaded since the last call to [getFinished]
     */
    fun getFinished(): List<Pair<ScreenshotId, UGpuTexture>>
}
