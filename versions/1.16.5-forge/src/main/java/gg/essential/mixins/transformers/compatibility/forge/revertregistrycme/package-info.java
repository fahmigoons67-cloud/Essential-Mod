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
/**
 * Forge modifies the global game Registries depending on the mods present on the server.
 * On disconnect, it then reverts them to their "frozen" state (as captured after initial boot).
 * However, it does not do this in a thread-safe way, so CMEs are common if a resource pack is being unloaded at the
 * same time.
 *
 * Where Forge restores the registries depends on whether you're hosting.
 * If you are, it restores them from the server thread in a `finally` at the end of server shutdown.
 * If you are not, it restores them on the client thread on disconnect.
 *
 * The mixins in this package fix these CMEs (or at least the most common ones) by ensuring that any active async
 * resource reload is completed before, and that no resource reload can be started while, they're being modified.
 * A common primitive they use to achieve this is {@link MinecraftExt#essential$renderFramesUntilResourceReloadDone()},
 * which locks the current thread into a renderFrame loop until any active resource reload is done.
 *
 * For the non-hosting case, {@link Mixin_RevertRegistryCME_OnDisconnectFromServer} simply blocks the client thread
 * until the resource reload is done right before Forge reverts the registries.
 *
 * For the hosting case, {@link Mixin_RevertRegistryCME_OnServerShutdown_WaitForClient} blocks the server thread until
 * the client thread marks itself as ready (i.e. promises not to start another reload until the server thread is
 * stopped).
 * {@link Mixin_RevertRegistryCME_OnServerShutdown_SignalClientReady} blocks the client until any active reload is done,
 * and then sets that marker right before the vanilla loop that waits for the server to end. This way we can be sure
 * that no reload is in progress while the server thread reverts the registries.
 *
 * On NeoForge, the non-hosting case was moved into the packet listener somewhere around 1.20.x, and then back again
 * during 1.21.4 where <a href="https://github.com/neoforged/NeoForge/pull/1934">the two code paths were unified</a>
 * into a single one in {@code Minecraft.disconnect} again.
 * Unfortunately (for us) this change was also backported to 1.21.1, so we need mixins for both cases on both versions.
 * Hence why {@link Mixin_RevertRegistryCME_OnDisconnectFromServer_NeoForgePrePR1934} exists.
 * Our mixin plugin controls which files to apply depending on the detected NeoForge version.
 */
package gg.essential.mixins.transformers.compatibility.forge.revertregistrycme;

