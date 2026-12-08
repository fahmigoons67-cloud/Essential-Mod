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

import gg.essential.model.util.Color
import gg.essential.universal.UGraphics
import gg.essential.util.image.GpuTexture
import org.lwjgl.opengl.GL11
import org.lwjgl.opengl.GL30

//#if MC >= 26.2
//$$ import com.mojang.blaze3d.systems.RenderSystem
//$$ import org.joml.Vector4f
//#endif

//#if MC >= 26.4
//$$ import com.mojang.renderpearl.backend.opengl.FrameBufferAttachment as GlTexture
//#elseif MC >= 1.21.5
//$$ import net.minecraft.client.texture.GlTexture
//#endif

//#if MC>=12105
//$$ import com.mojang.blaze3d.opengl.GlStateManager
//#else
import net.minecraft.client.renderer.GlStateManager
//#endif

//#if MC>=11700
//$$ import org.lwjgl.opengl.GL30.glBindFramebuffer
//$$ import org.lwjgl.opengl.GL30.glFramebufferTexture2D
//$$ import org.lwjgl.opengl.GL30.glGenFramebuffers
//#elseif MC>=11400
//$$ import com.mojang.blaze3d.platform.GlStateManager.bindFramebuffer as glBindFramebuffer
//$$ import com.mojang.blaze3d.platform.GlStateManager.framebufferTexture2D as glFramebufferTexture2D
//$$ import com.mojang.blaze3d.platform.GlStateManager.genFramebuffers as glGenFramebuffers
//#else
import net.minecraft.client.renderer.OpenGlHelper.glBindFramebuffer
import net.minecraft.client.renderer.OpenGlHelper.glFramebufferTexture2D
import net.minecraft.client.renderer.OpenGlHelper.glGenFramebuffers
//#endif

abstract class GpuTextureImpl(private val format: GpuTexture.Format) : GpuTexture {
    override val glId: Int
        //#if MC >= 1.21.5
        //$$ get() = (UGraphics.getPlatformAdapter().texture(uc) as GlTexture).glId
        //#else
        get() = UGraphics.getPlatformAdapter().texture(uc)
        //#endif

    //#if MC >= 26.2
    //$$ val b3d: com.mojang.blaze3d.textures.GpuTexture
    //$$     get() = UGraphics.getPlatformAdapter().texture(uc)
    //#endif

    override fun copyFrom(sources: Iterable<GpuTexture.CopyOp>) {
        //#if MC >= 26.2
        //$$ // B3D's copyTextureToTexture is broken on OpenGL, it passes the wrong arguments to the lower layer
        //$$ if (b3d is GlTexture) {
        //$$     return copyFromOpenGl(sources)
        //$$ }
        //$$ for ((src, srcX, srcY, destX, destY, width, height) in sources) {
        //$$     src as GpuTextureImpl
        //$$     RenderSystem.getDevice().createCommandEncoder()
        //$$         .copyTextureToTexture(src.b3d, this.b3d, 0, destX, destY, srcX, srcY, width, height)
        //$$ }
        //#else
        return copyFromOpenGl(sources)
        //#endif
    }

    private fun copyFromOpenGl(sources: Iterable<GpuTexture.CopyOp>) {
        val prevScissor = GL11.glGetBoolean(GL11.GL_SCISSOR_TEST)
        if (prevScissor) GL11.glDisable(GL11.GL_SCISSOR_TEST)

        val prevDrawFrameBufferBinding = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING)
        val prevReadFrameBufferBinding = GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING)

        val attachment = if (format.isColor) GL30.GL_COLOR_ATTACHMENT0 else GL30.GL_DEPTH_ATTACHMENT
        val bufferBit = if (format.isColor) GL11.GL_COLOR_BUFFER_BIT else GL11.GL_DEPTH_BUFFER_BIT

        glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, if (format.isColor) colorWriteFrameBuffer else depthWriteFrameBuffer)
        glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, if (format.isColor) colorReadFrameBuffer else depthReadFrameBuffer)
        glFramebufferTexture2D(GL30.GL_DRAW_FRAMEBUFFER, attachment, GL11.GL_TEXTURE_2D, this.glId, 0)

        for ((src, srcX, srcY, destX, destY, width, height) in sources) {
            glFramebufferTexture2D(GL30.GL_READ_FRAMEBUFFER, attachment, GL11.GL_TEXTURE_2D, src.glId, 0)
            GL30.glBlitFramebuffer(
                srcX, srcY, srcX + width, srcY + height,
                destX, destY, destX + width, destY + height,
                bufferBit, GL11.GL_NEAREST
            )
        }

        glFramebufferTexture2D(GL30.GL_DRAW_FRAMEBUFFER, attachment, GL11.GL_TEXTURE_2D, 0, 0)
        glFramebufferTexture2D(GL30.GL_READ_FRAMEBUFFER, attachment, GL11.GL_TEXTURE_2D, 0, 0)
        glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, prevDrawFrameBufferBinding)
        glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, prevReadFrameBufferBinding)

        if (prevScissor) GL11.glEnable(GL11.GL_SCISSOR_TEST)
    }

    override fun clearColor(color: Color) {
        //#if MC >= 26.2
        //$$ RenderSystem.getDevice().createCommandEncoder()
        //$$     .clearColorTexture(b3d, Vector4f(color.r.toFloat(), color.g.toFloat(), color.b.toFloat(), color.a.toFloat()).div(255f))
        //#else
        val prevDrawFrameBufferBinding = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING)
        glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, colorWriteFrameBuffer)
        glFramebufferTexture2D(GL30.GL_DRAW_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, glId, 0)

        //#if MC >= 26.1
        //$$ GlStateManager._colorMask(com.mojang.blaze3d.pipeline.ColorTargetState.WRITE_ALL)
        //#elseif MC>=12105
        //$$ GlStateManager._colorMask(true, true, true, true)
        //#else
        GlStateManager.colorMask(true, true, true, true)
        //#endif
        UGraphics.clearColor(color.r.toFloat() / 255, color.g.toFloat() / 255, color.b.toFloat() / 255, color.a.toFloat() / 255)
        glClear(GL11.GL_COLOR_BUFFER_BIT)

        glFramebufferTexture2D(GL30.GL_DRAW_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, 0, 0)
        glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, prevDrawFrameBufferBinding)
        //#endif
    }

    override fun clearDepth(depth: Float) {
        //#if MC >= 26.2
        //$$ RenderSystem.getDevice().createCommandEncoder()
        //$$     .clearDepthTexture(b3d, depth.toDouble())
        //#else
        val prevDrawFrameBufferBinding = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING)
        glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, depthWriteFrameBuffer)
        glFramebufferTexture2D(GL30.GL_DRAW_FRAMEBUFFER, GL30.GL_DEPTH_ATTACHMENT, GL11.GL_TEXTURE_2D, glId, 0)

        //#if MC>=12105
        //$$ GlStateManager._depthMask(true)
        //#else
        GlStateManager.depthMask(true)
        //#endif
        UGraphics.clearDepth(depth.toDouble())
        glClear(GL11.GL_DEPTH_BUFFER_BIT)

        glFramebufferTexture2D(GL30.GL_DRAW_FRAMEBUFFER, GL30.GL_DEPTH_ATTACHMENT, GL11.GL_TEXTURE_2D, 0, 0)
        glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, prevDrawFrameBufferBinding)
        //#endif
    }

    //#if MC < 26.2
    private fun glClear(bits: Int) {
        val previousScissorState = GL11.glGetBoolean(GL11.GL_SCISSOR_TEST)
        GL11.glDisable(GL11.GL_SCISSOR_TEST)

        GL11.glClear(bits)

        if (previousScissorState) {
            GL11.glEnable(GL11.GL_SCISSOR_TEST)
        }
    }
    //#endif

    companion object {
        private val colorReadFrameBuffer by lazy { glGenFramebuffers() }
        private val colorWriteFrameBuffer by lazy { glGenFramebuffers() }
        private val depthReadFrameBuffer by lazy { genDepthOnlyFrameBuffer() }
        private val depthWriteFrameBuffer by lazy { genDepthOnlyFrameBuffer() }
        private fun genDepthOnlyFrameBuffer() = glGenFramebuffers().also { id ->
            val prevDrawFrameBufferBinding = GL11.glGetInteger(GL30.GL_DRAW_FRAMEBUFFER_BINDING)
            val prevReadFrameBufferBinding = GL11.glGetInteger(GL30.GL_READ_FRAMEBUFFER_BINDING)
            glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, id)
            glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, id)
            // Prior to GL 4.1, read and draw buffers (both!) must be explicitly set to NONE if the framebuffer does not
            // have a color attachment, otherwise it will not be considered complete and operations on it may error.
            GL11.glDrawBuffer(GL11.GL_NONE)
            GL11.glReadBuffer(GL11.GL_NONE)
            glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, prevDrawFrameBufferBinding)
            glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, prevReadFrameBufferBinding)
        }
    }
}
