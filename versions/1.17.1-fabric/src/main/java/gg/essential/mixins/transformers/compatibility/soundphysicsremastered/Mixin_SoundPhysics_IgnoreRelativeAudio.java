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
package gg.essential.mixins.transformers.compatibility.soundphysicsremastered;

import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.ref.LocalDoubleRef;
import org.lwjgl.openal.AL10;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// In versions that were not fixed by our bug report, SoundPhysics does not check for relative sounds,
// since it was written before support for relative sounds was added to Minecraft.
// It only checks for sounds with all-zero coordinates, to bypass processing for menu sounds etc.
// https://github.com/henkelmax/sound-physics-remastered/blob/8c243f07d003296b6002b187afab3d1aeaf329b4/common/src/main/java/com/sonicether/soundphysics/SoundPhysics.java#L244
// For simplicity then, we zero-out those coordinates, letting their existing check handle the fallback.
// This also keeps it mod version agnostic.

// Fixed by the mod in >=1.21.11 and 1.21.1: https://github.com/henkelmax/sound-physics-remastered/issues/347
//#if MC < 1.21.11 && MC != 1.21.1
@Pseudo
@Mixin(targets = "com.sonicether.soundphysics.SoundPhysics", remap = false)
public class Mixin_SoundPhysics_IgnoreRelativeAudio {

    @Inject(method = "evaluateEnvironment", at = @At("HEAD"))
    private static void essential$zeroIfRelative(
            CallbackInfoReturnable<?> cir,
            @Local(ordinal = 0, argsOnly = true) int sourceID,
            @Local(ordinal = 0, argsOnly = true) LocalDoubleRef x,
            @Local(ordinal = 1, argsOnly = true) LocalDoubleRef y,
            @Local(ordinal = 2, argsOnly = true) LocalDoubleRef z
    ) {
        if (AL10.alGetSourcei(sourceID, AL10.AL_SOURCE_RELATIVE) == AL10.AL_TRUE) {
            x.set(0D);
            y.set(0D);
            z.set(0D);
        }
    }

}
//#else
//$$ @Mixin(gg.essential.mixins.DummyTarget.class)
//$$ public class Mixin_SoundPhysics_IgnoreRelativeAudio {}
//#endif
