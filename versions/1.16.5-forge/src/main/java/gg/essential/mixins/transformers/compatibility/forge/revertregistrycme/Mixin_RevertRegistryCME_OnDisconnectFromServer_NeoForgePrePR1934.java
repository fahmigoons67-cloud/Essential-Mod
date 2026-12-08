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

//#if NEOFORGE && MC <= 1.21.4
//$$ import gg.essential.mixins.ext.client.MinecraftExt;
//$$ import net.minecraft.client.Minecraft;
//$$ import net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl;
//$$ import org.spongepowered.asm.mixin.Mixin;
//$$ import org.spongepowered.asm.mixin.injection.At;
//$$ import org.spongepowered.asm.mixin.injection.Inject;
//$$ import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//$$
//$$ /** see package-info.java */
//$$ @Mixin(ClientCommonPacketListenerImpl.class)
//$$ public abstract class Mixin_RevertRegistryCME_OnDisconnectFromServer_NeoForgePrePR1934 {
//$$     @Inject(
//$$         method = "onDisconnect",
//$$         at = @At(value = "INVOKE", target = "Lnet/neoforged/neoforge/registries/RegistryManager;revertToFrozen()V")
//$$     )
//$$     private void blockUntilResourceReloadDoneBeforeRevertingRegistries(CallbackInfo ci) {
//$$         MinecraftExt minecraftExt = (MinecraftExt) Minecraft.getInstance();
//$$         minecraftExt.essential$renderFramesUntilResourceReloadDone();
//$$     }
//$$ }
//#else
@org.spongepowered.asm.mixin.Mixin(gg.essential.mixins.DummyTarget.class)
public abstract class Mixin_RevertRegistryCME_OnDisconnectFromServer_NeoForgePrePR1934 {}
//#endif
