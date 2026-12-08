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
import gg.essential.universal.UGraphics
import gg.essential.universal.render.UGpuBuffer
import gg.essential.universal.render.UGpuFence
import gg.essential.universal.render.UGpuFormat
import gg.essential.universal.render.UGpuTexture
import gg.essential.util.Game
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.Continuation
import kotlin.coroutines.resume

class PboBasedAsyncTextureManagerImpl : AsyncTextureManager {
    private val coroutineScope = CoroutineScope(Dispatchers.Game)
    private val fences = ArrayDeque<Pair<UGpuFence, Continuation<Unit>>>()
    private var pending = mutableListOf<Pair<ScreenshotId, PixelBuffer>>()
    private var done = mutableListOf<Pair<ScreenshotId, UGpuTexture>>()

    override fun upload(id: ScreenshotId, content: PixelBuffer) {
        content.retain()
        pending.add(Pair(id, content))
    }

    private suspend fun awaitFence(fence: UGpuFence) {
        suspendCancellableCoroutine { continuation ->
            fences.add(Pair(fence, continuation))
        }
    }

    private suspend fun processBatch(batch: List<Pair<ScreenshotId, PixelBuffer>>) {
        val combinedSize = batch.sumOf { it.second.prepareDirectBuffer().remaining().toLong() }
        bytesUploaded += combinedSize

        val device = UGraphics.getDevice()
        val gpuBuffer = device.createBuffer(UGpuBuffer.Usage.MAP_WRITE + UGpuBuffer.Usage.COPY_SRC, combinedSize)
        buffersCreated++

        val mappedGpuBuffer = device.mapBuffer(gpuBuffer.slice(), read = false, write = true)
        withContext(Dispatchers.Default) {
            mappedGpuBuffer.data.mark()
            batch.forEach { mappedGpuBuffer.data.put(it.second.prepareDirectBuffer()) }
            mappedGpuBuffer.data.reset()
        }
        mappedGpuBuffer.close()

        awaitFence(device.createFence())

        var offset = 0L
        val textures = batch.map { (id, content) ->
            val gpuTexture = device.createTexture(
                id.toString(),
                UGpuTexture.Usage.COPY_DST + UGpuTexture.Usage.TEXTURE_BINDING,
                UGpuFormat.DEFAULT_RGBA,
                content.getWidth(),
                content.getHeight(),
                1,
            )
            texturesCreated++
            val size = content.prepareDirectBuffer().remaining().toLong()
            device.copyBufferToTexture(
                gpuBuffer.slice(offset, size), 0, 0, content.getWidth(), content.getHeight(),
                gpuTexture, 0, 0, content.getWidth(), content.getHeight(),
                0, 0,
            )
            offset += size

            id to gpuTexture
        }
        gpuBuffer.close()
        batch.forEach { it.second.release() }

        awaitFence(device.createFence())

        done.addAll(textures)
    }

    override fun getFinished(): List<Pair<ScreenshotId, UGpuTexture>> {
        while (true) {
            val (fence, continuation) = fences.firstOrNull() ?: break
            if (!fence.awaitCompletion(0)) {
                break
            }
            continuation.resume(Unit)
            fence.close()
            fences.removeFirst()
        }

        if (pending.isNotEmpty()) {
            val batch = pending
            pending = mutableListOf()
            coroutineScope.launch { processBatch(batch) }
        }

        return if (done.isEmpty()) {
            emptyList()
        } else {
            done.also { done = mutableListOf() }
        }
    }

    override fun close() {
        coroutineScope.cancel()
        pending.forEach { it.second.release() }
        pending.clear()
        fences.forEach { it.first.close() }
        fences.clear()
        done.forEach { it.second.close() }
        done.clear()
    }

    companion object {
        var bytesUploaded = 0L
        var buffersCreated = 0L
        var texturesCreated = 0L
    }
}
