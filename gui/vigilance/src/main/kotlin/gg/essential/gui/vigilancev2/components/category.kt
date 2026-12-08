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
package gg.essential.gui.vigilancev2.components

import gg.essential.gui.elementa.state.v2.*
import gg.essential.gui.elementa.state.v2.combinators.map
import gg.essential.gui.layoutdsl.*
import gg.essential.gui.vigilancev2.Category

fun LayoutScope.settingsCategory(category: State<Category>) {
    settingsCategory(memo { listOf(category()) }.toListState(), stateOf(""))
}

fun LayoutScope.settingsCategory(
    categories: ListState<Category>,
    search: State<String>
) {
    val subcategories = categories.flatMap { it.subcategories }
    val sectionsEmpty = subcategories.mapEach { it.settingsFilteredBy(search).map(List<*>::isEmpty) }

    column(
        Modifier.fillWidth(padding = 10f).childBasedHeight(10f).alignVertical(Alignment.Start),
        Arrangement.spacedBy(10f, FloatPosition.CENTER)
    ) {
        if_({ sectionsEmpty().all { isEmpty -> isEmpty() } && search().isNotEmpty() }) {
            text("No matching settings found :(")
        } `else` {
            forEach(subcategories) {
                subcategory(it, search)
            }
        }
    }
}
