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
package gg.essential.mixins.transformers.compatibility.forge.revertregistrycme;

import gg.essential.mixins.ext.client.MinecraftExt;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** see package-info.java */
@Mixin(Minecraft.class)
public abstract class Mixin_RevertRegistryCME_OnDisconnectFromServer {
    //#if MC >= 1.21.11
    //$$ private static final String DISCONNECT = "disconnect(Lnet/minecraft/client/gui/screen/Screen;ZZ)V";
    //#elseif MC >= 1.20.5
    //$$ private static final String DISCONNECT = "disconnect(Lnet/minecraft/client/gui/screen/Screen;Z)V";
    //#else
    private static final String DISCONNECT = "unloadWorld(Lnet/minecraft/client/gui/screen/Screen;)V";
    //#endif

    @Inject(
        method = DISCONNECT,
        //#if FABRIC
        //$$ at = @At("TAIL") // we no-op on Fabric, we just want the preprocessor to be able to map the `method`
        //#elseif NEOFORGE
        //$$ at = @At(value = "INVOKE", target = "Lnet/neoforged/neoforge/registries/RegistryManager;revertToFrozen()V")
        //#elseif MC >= 1.18
        //$$ at = @At(value = "INVOKE", target = "Lnet/minecraftforge/client/ForgeHooksClient;handleClientLevelClosing(Lnet/minecraft/client/multiplayer/ClientLevel;)V")
        //#else
        at = @At(value = "INVOKE", target = "Lnet/minecraftforge/fml/client/ClientHooks;handleClientWorldClosing(Lnet/minecraft/client/world/ClientWorld;)V")
        //#endif
    )
    private void blockUntilResourceReloadDoneBeforeRevertingRegistries(CallbackInfo ci) {
        //#if FORGELIKE
        MinecraftExt minecraftExt =
            //#if NEOFORGE
            //$$ (MinecraftExt) Minecraft.getInstance();
            //#else
            (MinecraftExt) this;
            //#endif
        minecraftExt.essential$renderFramesUntilResourceReloadDone();
        //#endif
    }
}
