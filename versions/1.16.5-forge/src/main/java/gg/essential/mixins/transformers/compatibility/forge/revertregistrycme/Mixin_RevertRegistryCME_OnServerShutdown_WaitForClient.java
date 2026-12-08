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

import gg.essential.Essential;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import static gg.essential.mixins.impl.forge.revertregistrycme.ReadyForRegistryRevertKt.readyForRegistryRevert;

/** see package-info.java */
@Mixin(MinecraftServer.class)
public abstract class Mixin_RevertRegistryCME_OnServerShutdown_WaitForClient {
    @Inject(
        method = "func_240802_v_",
        //#if FABRIC
        //$$ at = @At("TAIL") // we no-op on Fabric, we just want the preprocessor to be able to map the `method`
        //#elseif NEOFORGE
        //$$ at = @At(value = "INVOKE", target = "Lnet/neoforged/neoforge/server/ServerLifecycleHooks;handleServerStopped(Lnet/minecraft/server/MinecraftServer;)V")
        //#elseif MC >= 1.18
        //$$ at = @At(value = "INVOKE", target = "Lnet/minecraftforge/server/ServerLifecycleHooks;handleServerStopped(Lnet/minecraft/server/MinecraftServer;)V")
        //#else
        at = @At(value = "INVOKE", target = "Lnet/minecraftforge/fml/server/ServerLifecycleHooks;handleServerStopped(Lnet/minecraft/server/MinecraftServer;)V")
        //#endif
    )
    private void blockUntilAnyResourceReloadIsDone(CallbackInfo ci) throws InterruptedException {
        // NeoForge only until https://github.com/neoforged/NeoForge/pull/1934 (controlled by mixin plugin)
        //#if FORGE || NEOFORGE && MC <= 1.21.4
        long startTime = System.currentTimeMillis();
        while (readyForRegistryRevert.get().get() != (Object) this) {
            if (System.currentTimeMillis() - startTime > 60_000) {
                Essential.logger.error("Client has failed to mark itself as ready for registry revert within 60 seconds, continuing with revert");
                break;
            }

            Thread.sleep(10);
        }
        //#endif
    }
}
