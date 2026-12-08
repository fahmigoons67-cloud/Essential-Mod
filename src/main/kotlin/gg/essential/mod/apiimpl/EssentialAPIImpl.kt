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

import gg.essential.Essential
import gg.essential.api.DI
import gg.essential.api.EssentialAPI
import gg.essential.api.commands.CommandRegistry
import gg.essential.api.config.EssentialConfig
import gg.essential.api.data.OnboardingData
import gg.essential.api.gui.EssentialComponentFactory
import gg.essential.api.gui.Notifications
import gg.essential.api.utils.GuiUtil
import gg.essential.api.utils.MinecraftUtils
import gg.essential.api.utils.ShutdownHookUtil
import gg.essential.api.utils.TrustedHostsUtil
import gg.essential.api.utils.mojang.MojangAPI
import gg.essential.commands.EssentialCommandRegistry
import gg.essential.config.EssentialConfigApiImpl
import gg.essential.elementa.components.image.FileImageCache
import gg.essential.elementa.components.image.ImageCache
import java.io.File
import java.util.concurrent.TimeUnit

object EssentialAPIImpl : EssentialAPI {
    private val imageCache by lazy {
        FileImageCache(File(Essential.getInstance().baseDir, "image-cache"), 1, TimeUnit.HOURS, true)
    }

    override fun commandRegistry(): CommandRegistry = EssentialCommandRegistry
    override fun di(): DI = DIApiImpl
    override fun notifications(): Notifications = gg.essential.gui.notification.Notifications
    override fun config(): EssentialConfig = EssentialConfigApiImpl
    override fun guiUtil(): GuiUtil = gg.essential.util.GuiUtil
    override fun minecraftUtil(): MinecraftUtils = MinecraftUtilsApiImpl
    override fun shutdownHookUtil(): ShutdownHookUtil = gg.essential.handlers.ShutdownHook.INSTANCE
    override fun imageCache(): ImageCache = imageCache
    override fun trustedHostsUtil(): TrustedHostsUtil = gg.essential.util.TrustedHostsUtil
    override fun componentFactory(): EssentialComponentFactory = EssentialComponentFactoryApiImpl
    override fun mojangAPI(): MojangAPI = MojangAPIApiImpl
    override fun onboardingData(): OnboardingData = gg.essential.data.OnboardingData
}