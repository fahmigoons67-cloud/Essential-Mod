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
package gg.essential.util.image.bitmap

import gg.essential.model.util.Color
import java.nio.ByteBuffer

class ByteBufferRgbaBitmap(
    override val width: Int,
    override val height: Int,
    private val byteBuffer: ByteBuffer,
) : MutableBitmap {
    override fun get(x: Int, y: Int): Color {
        val index = (y * width + x) * 4
        return Color(
            r = byteBuffer.get(index).toUByte(),
            g = byteBuffer.get(index + 1).toUByte(),
            b = byteBuffer.get(index + 2).toUByte(),
            a = byteBuffer.get(index + 3).toUByte()
        )
    }

    override fun set(x: Int, y: Int, color: Color) {
        val index = (y * width + x) * 4
        byteBuffer.put(index,     color.r.toByte())
        byteBuffer.put(index + 1, color.g.toByte())
        byteBuffer.put(index + 2, color.b.toByte())
        byteBuffer.put(index + 3, color.a.toByte())
    }

    override fun mutableCopy(): MutableBitmap {
        val copy = Bitmap.ofSize(width, height)
        copy.set(0, 0, width, height, this)
        return copy
    }
}
