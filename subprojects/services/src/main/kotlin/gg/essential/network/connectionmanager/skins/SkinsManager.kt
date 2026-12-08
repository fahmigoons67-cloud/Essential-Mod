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
package gg.essential.network.connectionmanager.skins

import gg.essential.cosmetics.SkinId
import gg.essential.gui.elementa.state.v2.ListState
import gg.essential.gui.elementa.state.v2.State
import gg.essential.gui.elementa.state.v2.combinators.letState
import gg.essential.gui.elementa.state.v2.memo
import gg.essential.mod.Model
import gg.essential.mod.Skin
import java.util.concurrent.CompletableFuture

interface SkinsManager {
    val loaded: State<Boolean>
    val skins: State<Map<SkinId, SkinItem>>
    val skinsOrdered: ListState<SkinItem>
    val skinsOrderedByLastUsed: ListState<SkinItem>

    fun getSkin(id: SkinId) = skins.letState { it[id] }.memo()

    fun getNextIncrementalSkinName(): String {
        val skinNames = skins.get().map { it.value.name }.toSet()
        return (skinNames.size + 1 .. Int.MAX_VALUE).firstNotNullOf { i ->
            "Skin #$i".takeUnless { it in skinNames }
        }
    }

    // TODO: suspend instead of completable future
    fun addSkin(name: String, skin: Skin, favorite: Boolean = false, mojangSync: Boolean = false): CompletableFuture<SkinItem>
    fun deleteSkin(skinId: SkinId)
    fun setFavoriteState(skinId: SkinId, favorite: Boolean)
    fun renameSkin(skinId: SkinId, name: String)
    fun updateLastUsedAtState(skinId: SkinId)
    fun setSkinModel(skinId: SkinId, model: Model)
}