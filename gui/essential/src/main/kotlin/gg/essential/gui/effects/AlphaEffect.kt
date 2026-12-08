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
package gg.essential.gui.effects

import gg.essential.elementa.effects.Effect
import gg.essential.elementa.renderer.ElementaExtractor
import gg.essential.elementa.renderer.PostProcessingRenderer
import gg.essential.gui.elementa.state.v2.State
import gg.essential.gui.elementa.state.v2.toV2
import gg.essential.universal.UGraphics
import gg.essential.universal.UMatrixStack
import gg.essential.universal.render.SharedIndexBuffers
import gg.essential.universal.render.UGpuBuffer
import gg.essential.universal.render.UGpuSampler
import gg.essential.universal.render.UGpuTextureView
import gg.essential.universal.render.URenderPassDescriptor
import gg.essential.universal.render.URenderPipeline
import gg.essential.universal.shader.BlendState
import gg.essential.universal.vertex.UBufferBuilder
import gg.essential.util.NEAREST

class AlphaEffect(private val alphaState: State<Float>) : Effect() {
    constructor(alphaState: gg.essential.elementa.state.State<Float>) : this(alphaState.toV2())

    override fun extractBefore(extractor: ElementaExtractor) {
        extractor.pushPostProcessing(Factory, alphaState.getUntracked())
    }

    override fun extractAfter(extractor: ElementaExtractor) {
        extractor.popPostProcessing(Factory)
    }

    private object Factory : PostProcessingRenderer.Factory<Float> {
        override fun create(): PostProcessingRenderer<Float> = Renderer()
    }
    private class Renderer : PostProcessingRenderer<Float> {
        override fun render(
            destination: UGpuTextureView,
            source: UGpuTextureView,
            instances: List<PostProcessingRenderer.Instance<Float>>
        ) {
            val device = UGraphics.getDevice()

            val (indexBuffer, indexType) = SharedIndexBuffers.quads(instances.size * 4)
            UBufferBuilder.create(UGraphics.DrawMode.QUADS, UGraphics.CommonVertexFormats.POSITION_TEXTURE_COLOR).apply {
                for (state in instances) {
                    val x1 = state.dstX.toDouble()
                    val y1 = state.dstY.toDouble()
                    val x2 = x1 + state.width
                    val y2 = y1 + state.height
                    val u1 = state.srcX.toDouble() / source.texture.width
                    val v1 = 1 - state.srcY.toDouble() / source.texture.height
                    val u2 = u1 + state.width.toDouble() / source.texture.width
                    val v2 = v1 - state.height.toDouble() / source.texture.height
                    val alpha = (state.args * 255).toInt()
                    pos(UMatrixStack.UNIT, x1, y2, 0.0).tex(u1, v2).color(alpha, alpha, alpha, alpha).endVertex()
                    pos(UMatrixStack.UNIT, x2, y2, 0.0).tex(u2, v2).color(alpha, alpha, alpha, alpha).endVertex()
                    pos(UMatrixStack.UNIT, x2, y1, 0.0).tex(u2, v1).color(alpha, alpha, alpha, alpha).endVertex()
                    pos(UMatrixStack.UNIT, x1, y1, 0.0).tex(u1, v1).color(alpha, alpha, alpha, alpha).endVertex()
                }
            }.build()!!.use { device.createBuffer(UGpuBuffer.Usage.VERTEX, it.toByteBuffer()) }.use { vertexBuffer ->
                device.createRenderPass(
                    URenderPassDescriptor { "AlphaEffect" }
                        .withColorAttachment(destination)
                ).use { renderPass ->
                    val w = destination.texture.width
                    val h = destination.texture.height
                    renderPass.projectionMatrix(floatArrayOf(
                        2f/w, 0f,    0f,   0f,
                        0f,   -2f/h, 0f,   0f,
                        0f,   0f,    1f,   0f,
                        -1f,  1f,    0f,   1f,
                    ))
                    renderPass.pipeline(RENDERER_PIPELINE)
                    renderPass.indexBuffer(indexBuffer, indexType)
                    renderPass.vertexBuffer(0, vertexBuffer.slice())
                    renderPass.texture("Sampler0", source, UGpuSampler.NEAREST)
                    renderPass.drawIndexed(instances.size * 6)
                }
            }
        }

        override fun close() {}
    }

    companion object {
        private val RENDERER_PIPELINE: URenderPipeline = URenderPipeline.builderWithDefaultShader(
            "elementa:alpha_effect",
            UGraphics.DrawMode.QUADS,
            UGraphics.CommonVertexFormats.POSITION_TEXTURE_COLOR,
        ).apply {
            blendState = BlendState.PREMULTIPLIED_ALPHA
        }.build()
    }
}
