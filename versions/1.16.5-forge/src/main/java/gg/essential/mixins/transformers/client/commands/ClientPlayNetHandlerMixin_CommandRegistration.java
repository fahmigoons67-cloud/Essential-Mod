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
package gg.essential.mixins.transformers.client.commands;

import com.mojang.brigadier.CommandDispatcher;
import gg.essential.commands.brigadier.EssentialBrigadierIntegration;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

//#if MC >= 26.4
//$$ import net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl;
//$$ import net.minecraft.commands.SuggestionBox;
//$$ import net.minecraft.commands.suggestions.SuggestionContext;
//#else
import net.minecraft.client.multiplayer.ClientSuggestionProvider;
import net.minecraft.client.network.play.ClientPlayNetHandler;
//#endif

//#if MC >= 26.4
//$$ @Mixin(ClientCommonPacketListenerImpl.class)
//#else
@Mixin(ClientPlayNetHandler.class)
//#endif
public abstract class ClientPlayNetHandlerMixin_CommandRegistration {
    @Shadow
    //#if MC >= 26.4
    //$$ protected SuggestionBox commandSuggestions;
    //#else
    private CommandDispatcher<ClientSuggestionProvider> commandDispatcher;
    //#endif

    @Inject(method = {"<init>", "handleCommandList"}, at = @At("RETURN"))
    private void addEssentialCommands(CallbackInfo info) {
        // Add the commands to the vanilla dispatcher for completion.
        // It's done here because both the server and the client commands have
        // to be in the same dispatcher and completion results.
        EssentialBrigadierIntegration.INSTANCE.addCommands(
            //#if MC >= 26.4
            //$$ ((CommandBoxAccessor<SuggestionContext>) commandSuggestions).getDispatcher()
            //#else
            this.commandDispatcher
            //#endif
        );
    }
}
