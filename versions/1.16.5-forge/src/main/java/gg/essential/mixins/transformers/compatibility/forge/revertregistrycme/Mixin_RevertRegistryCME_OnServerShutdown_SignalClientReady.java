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

import com.llamalad7.mixinextras.sugar.Local;
import gg.essential.mixins.ext.client.MinecraftExt;
import net.minecraft.client.Minecraft;
import net.minecraft.server.integrated.IntegratedServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.ref.WeakReference;

import static gg.essential.mixins.impl.forge.revertregistrycme.ReadyForRegistryRevertKt.readyForRegistryRevert;

/** see package-info.java */
@Mixin(Minecraft.class)
public abstract class Mixin_RevertRegistryCME_OnServerShutdown_SignalClientReady implements MinecraftExt {
    //#if MC >= 1.21.11
    //$$ private static final String DISCONNECT = "disconnect(Lnet/minecraft/client/gui/screen/Screen;ZZ)V";
    //#elseif MC >= 1.20.5
    //$$ private static final String DISCONNECT = "disconnect(Lnet/minecraft/client/gui/screen/Screen;Z)V";
    //#else
    private static final String DISCONNECT = "unloadWorld(Lnet/minecraft/client/gui/screen/Screen;)V";
    //#endif

    @Inject(
        method = DISCONNECT,
        at = @At(value = "INVOKE", target = "Lnet/minecraft/server/integrated/IntegratedServer;isThreadAlive()Z")
    )
    private void blockUntilResourceReloadDoneBeforeWaitingForServerShutdown(CallbackInfo ci, @Local IntegratedServer server) {
        // NeoForge only until https://github.com/neoforged/NeoForge/pull/1934 (controlled by mixin plugin)
        //#if FORGE || NEOFORGE && MC <= 1.21.4
        essential$renderFramesUntilResourceReloadDone();
        readyForRegistryRevert.set(new WeakReference<>(server));
        //#endif
    }
}
