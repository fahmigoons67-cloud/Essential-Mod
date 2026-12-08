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
package gg.essential.cosmetics.skinmask

import com.google.common.cache.Cache
import com.google.common.cache.CacheBuilder
import gg.essential.universal.UImage
import gg.essential.util.executor
import gg.essential.util.identifier
import gg.essential.util.image.bitmap.UImageBitmap
import gg.essential.util.image.bitmap.toUImage
import net.minecraft.client.Minecraft
import net.minecraft.client.resources.DefaultPlayerSkin
import net.minecraft.client.resources.IResourceManager
import net.minecraft.util.ResourceLocation
import java.util.concurrent.TimeUnit

//#if MC >= 26.4
//$$ import gg.essential.model.util.Color
//$$ import gg.essential.universal.UGraphics
//$$ import gg.essential.universal.UMatrixStack
//$$ import gg.essential.universal.render.SharedIndexBuffers
//$$ import gg.essential.universal.render.UGpuBuffer
//$$ import gg.essential.universal.render.UGpuFormat
//$$ import gg.essential.universal.render.UGpuSampler
//$$ import gg.essential.universal.render.UGpuTexture
//$$ import gg.essential.universal.render.URenderPassDescriptor
//$$ import gg.essential.universal.render.URenderPipeline
//$$ import gg.essential.universal.shader.BlendState
//$$ import gg.essential.universal.vertex.UBufferBuilder
//$$ import gg.essential.util.NEAREST
//$$ import net.minecraft.client.renderer.texture.ExternalTextureProvider
//$$ import net.minecraft.client.renderer.texture.TextureHandle
//$$ import net.minecraft.client.renderer.texture.TextureResources
//#else
import net.minecraft.client.renderer.texture.AbstractTexture
//#endif

//#if MC >= 1.21.4
//#if MC < 26.4
//$$ import net.minecraft.client.texture.NativeImageBackedTexture
//#endif
//#else
import gg.essential.mixins.ext.client.renderer.ext
import gg.essential.mixins.ext.client.renderer.image
import gg.essential.mixins.ext.client.renderer.PlayerSkinTextureExt
import net.minecraft.client.renderer.ThreadDownloadImageData
//#endif

class MaskedSkinProvider {
    private var generatedSkin: ResourceLocation? = null
    private var generatedConfig: SkinMask? = null
    private var generatedId: ResourceLocation? = null

    fun provide(skin: ResourceLocation, config: SkinMask): ResourceLocation? {
        // If we're given our own masked skin (e.g. because the caller got it from a render state which already had the
        // mask applied), it's already masked. Resetting below would make the next call regenerate the masked skin
        // and free the current one, which may still be in use by an already extracted render state.
        if (skin == generatedId) {
            DynamicTextureManager.keepAlive(this)
            return generatedId
        }

        // Only need to change their skin if any of our cosmetics have a mask
        // and only if they have a custom skin (Steve/Alex do not have an outer layer)
        if (config.parts.isEmpty() || !skin.resourcePath.startsWith("skins/")) {
            generatedSkin = null
            generatedConfig = null
            return null
        }

        val textureManager = Minecraft.getMinecraft().textureManager

        // Check if we are already done
        if (skin == generatedSkin && config == generatedConfig && generatedId != null) {
            generatedConfig = config // keep the specific object so the next `==` can take the fast path
            DynamicTextureManager.keepAlive(this)
            return generatedId // if so, we're good to go
        }

        // Need to generate a masked skin

        // Fetch the original skin
        val skinTexture = textureManager.getTexture(skin)
            ?: return null // if it isn't registered yet, then we cannot yet apply the mask

        //#if MC >= 26.4
        //$$ val maskImage = UImage.ofSize(64, 64, true)
        //$$ config.applyTo(UImageBitmap(maskImage), maskedColor = Color.WHITE)
        //$$ val maskTexture = TextureResources.from2dImage({ "Skin mask" }, maskImage.nativeImage)
        //$$ maskImage.nativeImage.close()
        //$$
        //$$ val device = UGraphics.getDevice()
        //$$ val maskedTexture = device.createTexture(
        //$$     "$skin (masked)",
        //$$     UGpuTexture.Usage.RENDER_ATTACHMENT + UGpuTexture.Usage.TEXTURE_BINDING,
        //$$     UGpuFormat.DEFAULT_RGBA,
        //$$     skinTexture.textureView().getWidth(0),
        //$$     skinTexture.textureView().getHeight(0),
        //$$ )
        //$$ val maskedTextureView = device.createTextureView(maskedTexture)
        //$$
        //$$ val vertexBuffer = UBufferBuilder.create(UGraphics.DrawMode.QUADS, UGraphics.CommonVertexFormats.POSITION_TEXTURE).apply {
        //$$     pos(UMatrixStack.UNIT, -1.0, -1.0, 0.0).tex(0.0, 0.0).endVertex()
        //$$     pos(UMatrixStack.UNIT, -1.0,  1.0, 0.0).tex(0.0, 1.0).endVertex()
        //$$     pos(UMatrixStack.UNIT,  1.0,  1.0, 0.0).tex(1.0, 1.0).endVertex()
        //$$     pos(UMatrixStack.UNIT,  1.0, -1.0, 0.0).tex(1.0, 0.0).endVertex()
        //$$ }.build()!!.use { device.createBuffer(UGpuBuffer.Usage.VERTEX, it.toByteBuffer()) }
        //$$
        //$$ val descriptor = URenderPassDescriptor { "Mask skin" }
        //$$     .withColorAttachment(maskedTextureView, URenderPassDescriptor.ClearColor(0f, 0f, 0f, 0f))
        //$$ device.createRenderPass(descriptor).use { renderPass ->
        //$$     val (indexBuffer, indexType) = SharedIndexBuffers.quads(4)
        //$$     renderPass.indexBuffer(indexBuffer, indexType)
        //$$     renderPass.vertexBuffer(0, vertexBuffer.slice())
        //$$
        //$$     renderPass.pipeline(COPY_PIPELINE)
        //$$     renderPass.texture("Sampler0", UGraphics.getPlatformAdapter().textureView(skinTexture.textureView()), UGpuSampler.NEAREST)
        //$$     renderPass.drawIndexed(6)
        //$$
        //$$     renderPass.pipeline(APPLY_MASK_PIPELINE)
        //$$     renderPass.texture("Sampler0", UGraphics.getPlatformAdapter().textureView(maskTexture.textureView), UGpuSampler.NEAREST)
        //$$     renderPass.drawIndexed(6)
        //$$ }
        //$$
        //$$ vertexBuffer.close()
        //$$ maskTexture.close()
        //$$
        //$$ val maskedSkinTexture = TextureResources(
        //$$     UGraphics.getPlatformAdapter().texture(maskedTexture),
        //$$     UGraphics.getPlatformAdapter().textureView(maskedTextureView),
        //$$     skinTexture.sampler(),
        //$$ )
        //#else
        //#if MC >= 1.21.4
        //$$ val skinNativeImage = (skinTexture as? NativeImageBackedTexture)?.image ?: return null
        //$$ val skinImage = UImage(skinNativeImage)
        //#else
        // This should always be the case at least for vanilla. If it isn't, there's nothing we can do.
        if (skinTexture !is PlayerSkinTextureExt) return null
        // In most cases, the skin is only applied to the player once the texture has been fully downloaded.
        // If however the texture is currently downloading and it is requested a second time (e.g. when there are
        // player entities with the same skin), is however possible for the texture to be registered before it is
        // done downloading.
        val skinImage = skinTexture.image ?: return null
        //#endif

        // All good, compute the masked skin, register it with MC, and store it for later
        val maskedSkinBitmap = config.apply(UImageBitmap(skinImage))
        val maskedSkinTexture =
            //#if MC >= 1.21.4
            //$$ NativeImageBackedTexture(
                //#if MC >= 1.21.5
                //$$ { "$skin (masked)" },
                //#endif
            //$$     maskedSkinBitmap.toUImage().nativeImage
            //$$ )
        //#else
            MaskedSkinTexture(maskedSkinBitmap.toUImage())
        //#endif
        //#endif

        val maskedSkinId = DynamicTextureManager.generateUniqueId(skin.toString().replace(':', '/'))
        DynamicTextureManager.register(this, maskedSkinId, maskedSkinTexture)

        generatedSkin = skin
        generatedConfig = config
        generatedId = maskedSkinId
        return maskedSkinId
    }

    private fun textureExpired(id: ResourceLocation) {
        if (id == generatedId) {
            generatedId = null
        }
    }

    private object DynamicTextureManager {
        private val loaded: Cache<MaskedSkinProvider, ResourceLocation> =
            CacheBuilder.newBuilder()
                .expireAfterAccess(1, TimeUnit.MINUTES)
                .removalListener<MaskedSkinProvider, ResourceLocation> { notification ->
                    Minecraft.getMinecraft().executor.execute {
                        val id = notification.value!!
                        notification.key!!.textureExpired(id)
                        Minecraft.getMinecraft().textureManager.deleteTexture(id)
                    }
                }
                .build()

        private var nextUniqueId = 0

        fun generateUniqueId(name: String): ResourceLocation {
            val id = nextUniqueId++
            return identifier("essential", "masked_skins/$name/$id")
        }

        fun register(
            provider: MaskedSkinProvider,
            id: ResourceLocation,
            //#if MC >= 26.4
            //$$ texture: TextureResources,
            //#else
            texture: AbstractTexture,
            //#endif
        ) {
            Minecraft.getMinecraft().textureManager
                //#if MC >= 26.4
                //$$ .registerProvider(id, object : ExternalTextureProvider(texture) {
                //$$     override fun releaseTexture(textureHandle: TextureHandle) {
                //$$         texture.close()
                //$$         provider.textureExpired(id)
                //$$     }
                //$$ })
                //#else
                .loadTexture(id, texture)
                //#endif
            loaded.put(provider, id)
        }

        fun keepAlive(provider: MaskedSkinProvider) {
            loaded.getIfPresent(provider)
        }
    }

    //#if MC < 1.21.4
    // Intentionally using a class which extends the vanilla skin texture class for better compatibility.
    private class MaskedSkinTexture(image: UImage) : ThreadDownloadImageData(
        null,
        "essential-masked-image",
        DefaultPlayerSkin.getDefaultSkinLegacy(),
        //#if MC >= 1.16
        //$$ false,
        //#endif
        null,
    ) {
        init {
            ext.image = image
        }

        override fun loadTexture(resourceManager: IResourceManager) {}
        //#if MC<11400
        override fun loadTextureFromServer() {}
        //#endif
    }
    //#endif

    //#if MC >= 26.4
    //$$ companion object {
    //$$     private val COPY_PIPELINE = URenderPipeline.builderWithDefaultShader(
    //$$         "essential:mask_skin/copy",
    //$$         UGraphics.DrawMode.QUADS,
    //$$         UGraphics.CommonVertexFormats.POSITION_TEXTURE,
    //$$     ).build()
    //$$
    //$$     private val APPLY_MASK_PIPELINE = URenderPipeline.builderWithDefaultShader(
    //$$         "essential:mask_skin/apply_mask",
    //$$         UGraphics.DrawMode.QUADS,
    //$$         UGraphics.CommonVertexFormats.POSITION_TEXTURE,
    //$$     ).apply {
    //$$         blendState = BlendState(BlendState.Equation.ADD, BlendState.Param.ZERO, BlendState.Param.ONE_MINUS_SRC_ALPHA)
    //$$     }.build()
    //$$ }
    //#endif
}
