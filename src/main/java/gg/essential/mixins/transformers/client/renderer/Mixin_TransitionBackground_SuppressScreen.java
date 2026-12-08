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
package gg.essential.mixins.transformers.client.renderer;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import gg.essential.gui.sps.TransitionBackground;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.EntityRenderer;
import org.spongepowered.asm.mixin.Dynamic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Group;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//#if MC >= 26.1
//$$ @Mixin(Screen.class)
//#else
@Mixin(EntityRenderer.class)
//#endif
public class Mixin_TransitionBackground_SuppressScreen {
    // Variables copied from Mixin_GuiDrawScreenEvent_Priority
    //#if NEOFORGE
    //$$ private static final String FORGE_DRAW_SCREEN = "Lnet/neoforged/neoforge/client/ClientHooks;drawScreen(Lnet/minecraft/client/gui/screens/Screen;Lnet/minecraft/client/gui/GuiGraphics;IIF)V";
    //#elseif FORGE
    //#if MC >= 1.20
    //$$ private static final String FORGE_DRAW_SCREEN = "Lnet/minecraftforge/client/ForgeHooksClient;drawScreen(Lnet/minecraft/client/gui/screens/Screen;Lnet/minecraft/client/gui/GuiGraphics;IIF)V";
    //#elseif MC >= 1.17
    //$$ private static final String FORGE_DRAW_SCREEN = "Lnet/minecraftforge/client/ForgeHooksClient;drawScreen(Lnet/minecraft/client/gui/screens/Screen;Lcom/mojang/blaze3d/vertex/PoseStack;IIF)V";
    //#elseif MC >= 1.14
    //$$ private static final String FORGE_DRAW_SCREEN = "Lnet/minecraftforge/client/ForgeHooksClient;drawScreen(Lnet/minecraft/client/gui/screen/Screen;Lcom/mojang/blaze3d/matrix/MatrixStack;IIF)V";
    //#else
    private static final String FORGE_DRAW_SCREEN = "Lnet/minecraftforge/client/ForgeHooksClient;drawScreen(Lnet/minecraft/client/gui/GuiScreen;IIF)V";
    //#endif
    //#else
    //#if MC >= 1.20
    //$$ private static final String VANILLA_DRAW_SCREEN = "Lnet/minecraft/client/gui/screen/Screen;renderWithTooltip(Lnet/minecraft/client/gui/DrawContext;IIF)V";
    //#elseif MC >= 1.19.3
    //$$ private static final String VANILLA_DRAW_SCREEN = "Lnet/minecraft/client/gui/screen/Screen;renderWithTooltip(Lnet/minecraft/client/util/math/MatrixStack;IIF)V";
    //#else
    //$$ private static final String VANILLA_DRAW_SCREEN = "Lnet/minecraft/client/gui/screen/Screen;render(Lnet/minecraft/client/util/math/MatrixStack;IIF)V";
    //#endif
    //#endif

    private static final String OPTIFINE_DRAW_SCREEN = "Lnet/optifine/reflect/Reflector;ForgeHooksClient_drawScreen:Lnet/optifine/reflect/ReflectorMethod;";
    private static final String OPTIFINE_CALL_VOID = "Lnet/optifine/reflect/Reflector;callVoid(Lnet/optifine/reflect/ReflectorMethod;[Ljava/lang/Object;)V";

    //#if MC >= 26.1
    //$$ @Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("HEAD"), cancellable = true)
    //$$ private void essential$hideScreen(CallbackInfo ci) {
    //$$     if (TransitionBackground.Companion.getHideScreen()) {
    //$$         ci.cancel();
    //$$     }
    //$$ }
    //#else
    @Group(name = "suppress_screen", min = 1)
    @WrapWithCondition(method = "updateCameraAndRender", at = @At(value = "INVOKE",
            //#if FORGELIKE
            target = FORGE_DRAW_SCREEN
            //#else
            //$$ target = VANILLA_DRAW_SCREEN
            //#endif
    ))
    private boolean essential$shouldRenderScreen(
            GuiScreen guiScreen,
            //#if MC >= 1.20
            //$$ net.minecraft.client.gui.DrawContext drawContext,
            //#elseif MC >= 1.16
            //$$ com.mojang.blaze3d.matrix.MatrixStack matrixStack,
            //#endif
            int k1, int l1, float tickLength
    ) {
        return !TransitionBackground.Companion.getHideScreen();
    }

    // OptiFine replaces the direct `drawScreen` call above with `Reflector.callVoid(ForgeHooksClient_drawScreen, ...)`,
    // so with OptiFine installed we need to wrap that call instead. Same approach as Mixin_GuiDrawScreenEvent_Priority.

    // @Slice throws if the target does not exist, and given it may very well not exist if either Optifine isn't
    // installed or Patcher optimized away its reflection, we cannot use it here. So instead we "slice" at runtime.
    @Unique
    private boolean essential$isOptiFineDrawScreenCall;

    @Dynamic("OptiFine calls ForgeHooksClient.drawScreen via reflection")
    @Inject(method = "updateCameraAndRender", at = @At(value = "FIELD", target = OPTIFINE_DRAW_SCREEN, ordinal = 0, remap = false), require = 0, expect = 0)
    private void essential$markOptiFineDrawScreenCall(CallbackInfo ci) {
        this.essential$isOptiFineDrawScreenCall = true;
    }

    @Group(name = "suppress_screen", min = 1)
    @Dynamic("OptiFine calls ForgeHooksClient.drawScreen via reflection")
    @WrapWithCondition(method = "updateCameraAndRender", at = @At(value = "INVOKE", target = OPTIFINE_CALL_VOID, ordinal = 0, remap = false))
    private boolean essential$shouldRenderScreenOptiFine(
            @Coerce Object reflectorMethod, // OptiFine's `ReflectorMethod`, which is not on our classpath
            Object[] args
    ) {
        if (!this.essential$isOptiFineDrawScreenCall) {
            return true;
        }
        this.essential$isOptiFineDrawScreenCall = false;
        return !TransitionBackground.Companion.getHideScreen();
    }
    //#endif

}
