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
package gg.essential.mixins.transformers.events;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.matrix.MatrixStack;
import gg.essential.Essential;
import gg.essential.event.gui.GuiDrawScreenEvent;
import gg.essential.universal.UMatrixStack;
import gg.essential.util.UDrawContext;
import net.minecraft.client.gui.ResourceLoadProgressGui;
import net.minecraft.client.gui.screen.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

//#if MC >= 26.4
//$$ import gg.essential.mixins.transformers.client.gui.GuiGraphicsExtractorAccessor;
//#endif

//#if MC>=12000
//$$ import net.minecraft.client.gui.DrawContext;
//#endif

@Mixin(ResourceLoadProgressGui.class)
public abstract class Mixin_GuiDrawScreenEvent_Priority_LoadingScreen {
    //#if MC >= 26.4
    //$$ private static final String SCREEN_RENDER = "Lnet/minecraft/client/gui/screens/Screen;extractRenderStateWithTooltipAndSubtitles(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V";
    //#elseif MC >= 1.21.6
    //$$ private static final String SCREEN_RENDER = "Lnet/minecraft/client/gui/screen/Screen;renderWithTooltip(Lnet/minecraft/client/gui/DrawContext;IIF)V";
    //#elseif MC>=12000
    //$$ private static final String SCREEN_RENDER = "Lnet/minecraft/client/gui/screen/Screen;render(Lnet/minecraft/client/gui/DrawContext;IIF)V";
    //#else
    private static final String SCREEN_RENDER = "Lnet/minecraft/client/gui/screen/Screen;render(Lcom/mojang/blaze3d/matrix/MatrixStack;IIF)V";
    //#endif

    @WrapOperation(method = "render", at = @At(value = "INVOKE", target = SCREEN_RENDER))
    private void wrapDrawScreen(
        Screen screen,
        //#if MC>=12000
        //$$ DrawContext context,
        //#else
        MatrixStack vMatrixStack,
        //#endif
        //#if MC < 26.4
        int mouseX,
        int mouseY,
        float partialTicks,
        //#endif
        Operation<Void> original
    ) {
        //#if MC >= 26.4
        //$$ GuiGraphicsExtractorAccessor acc = (GuiGraphicsExtractorAccessor) context;
        //#endif

        //#if MC>=12000
        //$$ UDrawContext drawContext = new UDrawContext(context, new UMatrixStack(context.getMatrices()));
        //#else
        UDrawContext drawContext = new UDrawContext(new UMatrixStack(vMatrixStack));
        //#endif

        GuiDrawScreenEvent.Priority preEvent = new GuiDrawScreenEvent.Priority(
            screen, drawContext,
            //#if MC >= 26.4
            //$$ acc.getMouseX(), acc.getMouseY(), context.partialTicks(),
            //#else
            mouseX, mouseY, partialTicks,
            //#endif
            false
        );
        Essential.EVENT_BUS.post(preEvent);

        if (preEvent.getMouseX() != preEvent.getOriginalMouseX()) {
            //#if MC >= 26.4
            //$$ acc.setMouseX(preEvent.getMouseX());
            //#else
            mouseX = preEvent.getMouseX();
            //#endif
        }
        if (preEvent.getMouseY() != preEvent.getOriginalMouseY()) {
            //#if MC >= 26.4
            //$$ acc.setMouseY(preEvent.getMouseY());
            //#else
            mouseY = preEvent.getMouseY();
            //#endif
        }

        original.call(
            screen,
            //#if MC>=12000
            //$$ context
            //#else
            vMatrixStack
            //#endif
            //#if MC < 26.4
            , mouseX
            , mouseY
            , partialTicks
            //#endif
        );

        GuiDrawScreenEvent.Priority postEvent = new GuiDrawScreenEvent.Priority(
            screen, drawContext,
            //#if MC >= 26.4
            //$$ acc.getMouseX(), acc.getMouseY(), context.partialTicks(),
            //#else
            mouseX, mouseY, partialTicks,
            //#endif
            true
        );
        Essential.EVENT_BUS.post(postEvent);

        //#if MC >= 26.4
        //$$ if (postEvent.getMouseX() != postEvent.getOriginalMouseX()) {
        //$$     acc.setMouseX(postEvent.getMouseX());
        //$$ }
        //$$ if (postEvent.getMouseY() != postEvent.getOriginalMouseY()) {
        //$$     acc.setMouseY(postEvent.getMouseY());
        //$$ }
        //#endif
    }
}
