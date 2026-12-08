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

import gg.essential.mixins.ext.server.integrated.WorldInfoExt;
import net.minecraft.world.storage.WorldInfo;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

import java.time.Instant;

//#if MC >= 1.16
//$$ import com.mojang.datafixers.DataFixer;
//$$ import com.mojang.serialization.Dynamic;
//$$ import com.mojang.serialization.Lifecycle;
//$$ import net.minecraft.nbt.CompoundNBT;
//$$ import net.minecraft.nbt.INBT;
//$$ import net.minecraft.world.WorldSettings;
//$$ import net.minecraft.world.gen.settings.DimensionGeneratorSettings;
//$$ import net.minecraft.world.storage.ServerWorldInfo;
//$$ import net.minecraft.world.storage.VersionData;
//$$ import org.spongepowered.asm.mixin.injection.At;
//$$ import org.spongepowered.asm.mixin.injection.Inject;
//$$ import org.spongepowered.asm.mixin.Unique;
//$$ import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//$$
//$$ @Mixin(ServerWorldInfo.class)
//#else
@Mixin(WorldInfo.class)
//#endif
public abstract class Mixin_WorldInfo implements WorldInfoExt {

    @Override
    public @NotNull Instant getEssential$lastPlayed() {
        //#if MC >= 1.17
        //$$ throw new UnsupportedOperationException("WorldInfo no longer has last played value.");
        //#elseif MC >= 1.16
        //$$ return essential$lastPlayed;
        //#else
        return Instant.ofEpochMilli(this.getLastTimePlayed());
        //#endif
    }

    //#if MC >= 1.16 && MC < 1.17
    //$$ @Unique
    //$$ private Instant essential$lastPlayed;
    //$$
    //$$ @Override
    //$$ public void setEssential$lastPlayed(@NotNull Instant lastPlayed) {
    //$$     this.essential$lastPlayed = lastPlayed;
    //$$ }
    //$$
    //$$ @Inject(method = "decodeWorldInfo", at = @At("RETURN"))
    //$$ private static void essential$decodeWorldInfoReturn(Dynamic<INBT> dynamic, DataFixer dataFixer, int version, CompoundNBT playerNBT, WorldSettings worldSettings, VersionData versionData, DimensionGeneratorSettings generatorSettings, Lifecycle lifecycle, CallbackInfoReturnable<ServerWorldInfo> cir) {
    //$$     ((WorldInfoExt) cir.getReturnValue()).setEssential$lastPlayed(Instant.ofEpochMilli(dynamic.get("LastPlayed").asLong(0L)));
    //$$ }
    //#elseif MC < 1.16
    @Shadow
    public abstract long getLastTimePlayed();
    //#endif
}
