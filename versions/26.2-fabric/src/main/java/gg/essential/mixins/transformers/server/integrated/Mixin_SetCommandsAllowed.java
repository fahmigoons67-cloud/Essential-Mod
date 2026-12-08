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
package gg.essential.mixins.transformers.server.integrated;

import gg.essential.mixins.ext.server.integrated.IntegratedServerExt;
import gg.essential.sps.McIntegratedServerManager;
import net.minecraft.client.server.IntegratedServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(IntegratedServer.class)
public class Mixin_SetCommandsAllowed {
    @Inject(method = "setWorldAllowCommands", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/storage/WorldData;setAllowCommands(Z)V"), cancellable = true)
    public void onSetCommandsAllowed(boolean allowCommands, CallbackInfo ci) {
        McIntegratedServerManager manager = ((IntegratedServerExt) this).getEssential$manager();
        if (manager.isCheatsControlledByState()) {
            manager.updateServerCheats(allowCommands);
            ci.cancel();
        }
    }
}
