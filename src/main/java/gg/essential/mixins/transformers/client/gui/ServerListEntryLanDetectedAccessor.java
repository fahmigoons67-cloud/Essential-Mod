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
package gg.essential.mixins.transformers.client.gui;

import net.minecraft.client.gui.ServerListEntryLanDetected;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(ServerListEntryLanDetected.class)
public interface ServerListEntryLanDetectedAccessor {

    // Is made private in 1.21.9
    //#if MC >= 1.21.9
    //$$ @org.spongepowered.asm.mixin.gen.Accessor
    //$$ net.minecraft.client.network.LanServerInfo getServer();
    //#endif

}
