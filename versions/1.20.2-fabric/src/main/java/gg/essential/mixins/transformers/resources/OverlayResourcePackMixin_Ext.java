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
package gg.essential.mixins.transformers.resources;

import gg.essential.mixins.ext.client.resource.ResourcePackWithPath;
import net.minecraft.resource.OverlayResourcePack;
import net.minecraft.resource.ResourcePack;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

import java.nio.file.Path;

//#if MC >= 26.3
//$$ import net.minecraft.server.packs.PackMetadataResources;
//#endif

@Mixin(OverlayResourcePack.class)
public abstract class OverlayResourcePackMixin_Ext implements ResourcePackWithPath {

    @Shadow
    @Final
    //#if MC >= 26.3
    //$$ private PackMetadataResources primaryPackMetadataResources;
    //#else
    private ResourcePack base;
    //#endif

    @Override
    public @Nullable Path getEssential$path() {
        //#if MC >= 26.3
        //$$ PackMetadataResources basePack = this.primaryPackMetadataResources;
        //#else
        ResourcePack basePack = this.base;
        //#endif
        if (basePack instanceof ResourcePackWithPath resourcePackWithPath) {
            return resourcePackWithPath.getEssential$path();
        }
        return null;
    }

}
