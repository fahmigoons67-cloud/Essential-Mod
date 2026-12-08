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

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import java.time.Instant

object InstantAsSecondsAndNanosSerializer : KSerializer<Instant> {
    @Serializable
    private class Inner(val seconds: Long, val nanos: Int)
    private val inner = Inner.serializer()
    override val descriptor = inner.descriptor

    override fun serialize(encoder: Encoder, value: Instant) =
        encoder.encodeSerializableValue(inner, Inner(value.epochSecond, value.nano))

    override fun deserialize(decoder: Decoder): Instant =
        decoder.decodeSerializableValue(inner).let { Instant.ofEpochSecond(it.seconds, it.nanos.toLong()) }
}
