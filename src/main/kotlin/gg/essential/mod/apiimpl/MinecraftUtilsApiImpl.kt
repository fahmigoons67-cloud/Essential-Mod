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
package gg.essential.mod.apiimpl

import gg.essential.api.utils.MinecraftUtils
import gg.essential.event.client.ClientTickEvent
import gg.essential.universal.ChatColor
import gg.essential.universal.UChat
import gg.essential.universal.UMinecraft
import gg.essential.universal.wrappers.UPlayer
import me.kbrewster.eventbus.Subscribe
import net.minecraft.client.resources.I18n
import net.minecraft.util.ResourceLocation
import org.apache.commons.io.IOUtils
import java.awt.image.BufferedImage
import java.io.IOException
import java.util.Locale
import java.util.Queue
import java.util.concurrent.ConcurrentLinkedQueue
import javax.imageio.ImageIO

//#if FABRIC
//$$ import net.fabricmc.loader.api.FabricLoader;
//#elseif MC >= 1.14
//#else
import net.minecraft.launchwrapper.Launch
//#endif

object MinecraftUtilsApiImpl : MinecraftUtils {
    private const val MESSAGE_PREFIX: String = "[Essential] "
    private val messages: Queue<Any> = ConcurrentLinkedQueue()
    private val mc = UMinecraft.getMinecraft()

    //#if MC<12105
    @Deprecated("Use `UChat.chat` instead.")
    override fun sendMessage(message: gg.essential.universal.wrappers.message.UTextComponent) {
        messages.add(message)
    }
    //#endif

    @Deprecated("Prefixes the message with `[Essential]` and so should not be used outside of Essential. Use `UChat.chat` instead. For use from Essential, use the internal MinecraftUtils class.")
    override fun sendChatMessageAndFormat(message: String) {
        sendMessage(I18n.format(message))
    }

    @Deprecated("Prefixes the message with `[Essential]` and so should not be used outside of Essential. Use `UChat.chat` instead. For use from Essential, use the internal MinecraftUtils class.")
    override fun sendChatMessageAndFormat(message: String, vararg parameters: Any) {
        sendMessage(I18n.format(message, *parameters))
    }

    @Deprecated("Prefixes the message with `[Essential]` and so should not be used outside of Essential. Use `UChat.chat` instead. For use from Essential, use the internal MinecraftUtils class.")
    override fun sendMessage(message: String) {
        sendMessage("${ChatColor.GREEN}$MESSAGE_PREFIX", message)
    }

    override fun sendMessage(prefix: String, message: String) {
        messages.add(prefix + ChatColor.RESET + I18n.format(message))
    }

    override fun isHypixel(): Boolean {
        if (!UPlayer.hasPlayer() || UMinecraft.getWorld() == null || mc.isSingleplayer) {
            return false
        }

        //#if MC>=12002
        //$$ val serverBrand = UMinecraft.getNetHandler()?.brand ?: return false
        //#else
        val serverBrand = UPlayer.getPlayer()?.serverBrand ?: return false
        //#endif
        return serverBrand.lowercase(Locale.ENGLISH).contains("hypixel")
    }

    override fun getResourceImage(location: ResourceLocation): BufferedImage? {
        //#if MC>=11900
        //$$ val stream = mc.resourceManager.open(location)
        //#else
        val stream = mc.resourceManager.getResource(location).inputStream
        //#endif
        // Used instead of TextureUtil since 1.14+ doesn't have the method anymore
        return try {
            val bufferedimage: BufferedImage

            try {
                bufferedimage = ImageIO.read(stream)
            } finally {
                IOUtils.closeQuietly(stream)
            }

            return bufferedimage
        } catch (e: IOException) {
            e.printStackTrace()
            null
        }
    }

    override fun isDevelopment(): Boolean {
        //#if FABRIC
        //$$ return FabricLoader.getInstance().isDevelopmentEnvironment
        //#else
        //#if MC>=11400
        //$$ val target = System.getenv("target") ?: ""
        //$$ return target.equals("fmluserdevclient", ignoreCase = true)
        //#else
        return Launch.blackboard["fml.deobfuscatedEnvironment"] == true
        //#endif
        //#endif
    }

    @Subscribe
    fun tick(event: ClientTickEvent?) {
        if (!UPlayer.hasPlayer()) return
        var message: Any?
        while (messages.poll().also { message = it } != null) {
            UChat.chat(message ?: continue)
        }
    }
}
