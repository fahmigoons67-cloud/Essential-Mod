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
package gg.essential.gui.multiplayer

import gg.essential.elementa.components.image.extractMcScale
import gg.essential.elementa.font.DefaultFonts.VANILLA_FONT_RENDERER
import gg.essential.elementa.font.extractMcScale
import gg.essential.elementa.renderer.fillMcScale
import gg.essential.gui.EssentialPalette
import gg.essential.gui.elementa.state.v2.MutableState
import gg.essential.mixins.ext.client.gui.essential
import gg.essential.mixins.ext.client.gui.ext
import gg.essential.universal.UGraphics
import gg.essential.universal.UMatrixStack
import gg.essential.util.McElementaExtractor
import gg.essential.util.UDrawContext
import net.minecraft.client.gui.GuiMultiplayer

//#if MC>=12000
//$$ import net.minecraft.client.gui.DrawContext
//#endif

//#if MC>=11700
//#if MC<11900
//$$ import net.minecraft.text.LiteralText
//#endif
//$$ import net.minecraft.text.Text
//#endif

//#if MC>=11600
//$$ import com.mojang.blaze3d.matrix.MatrixStack
//$$ import net.minecraft.client.gui.screen.ServerSelectionList
//#else
import net.minecraft.client.gui.GuiListExtended
//#endif

/**
 * A divider entry the server selection list.
 *
 * Dividers are added to the server selection list with [SelectionListWithDividers]. Because dividers
 * have a smaller height ([DIVIDER_ENTRY_HEIGHT]) than server entries, the positioning of entries
 * must be adjusted.
 * @see gg.essential.mixins.transformers.client.gui.Mixin_SelectionListDividers_GuiList
 * @see gg.essential.mixins.transformers.client.gui.Mixin_SelectionListDividers_GuiListExtended
 * @see gg.essential.mixins.transformers.client.gui.Mixin_SelectionListDividers_ServerSelectionList
 */
class DividerServerListEntry(
    private val owner: GuiMultiplayer,
    val title: String,
    private val adIndicator: Boolean = false,
    private val expanded: MutableState<Boolean>? = null, // null if no expand/collapse functionality
)
    //#if MC>=11600
    //$$ : ServerSelectionList.Entry()
    //#else
    : GuiListExtended.IGuiListEntry
    //#endif
{
    //#if MC>=12109
    //$$ override fun setHeight(height: Int) {
    //$$     super.setHeight(DIVIDER_ENTRY_HEIGHT)
    //$$ }
    //#else
    //$$ // Custom height is handled by Mixin_SelectionListDividers_GuiList(Extended) mixins
    //$$ // see also [ENTRY_HEIGHT_DIFFERENCE]
    //#endif

    private var expandPos: Pair<Int, Int> = 0 to 0

    override fun drawEntry(
        //#if MC>=12000
        //$$ drawContext: DrawContext,
        //#elseif MC>=11600
        //$$ mcMatrixStack: MatrixStack,
        //#endif
        //#if MC<12109
        slotIndex: Int,
        //#if MC>=11600
        //$$ y: Int,
        //$$ x: Int,
        //#else
        x: Int,
        y: Int,
        //#endif
        entryWidth: Int,
        entryHeight: Int,
        //#endif
        //#if MC < 26.4
        mouseX: Int,
        mouseY: Int,
        //#endif
        isSelected: Boolean,
        //#if MC >= 1.12 && MC < 26.4
        partialTicks: Float
        //#endif
    ) {
        //#if MC >= 26.4
        //$$ val mouseX = drawContext.mouseX()
        //$$ val mouseY = drawContext.mouseY()
        //#endif
        //#if MC>=12109
        //$$ val x = this.x
        //$$ val y = this.contentY
        //$$ val entryWidth = this.width
        //#endif

        val extractor = McElementaExtractor(UDrawContext(
            //#if MC >= 1.20
            //$$ drawContext,
            //$$ UMatrixStack(drawContext.matrices)
            //#elseif MC >= 1.16
            //$$ UMatrixStack(mcMatrixStack)
            //#else
            UMatrixStack()
            //#endif
        ))

        val textY = y + 4
        VANILLA_FONT_RENDERER.extractMcScale(
            extractor,
            title,
            EssentialPalette.TEXT_DISABLED,
            x.toFloat(),
            textY.toFloat(),
            1f,
            shadowColor = EssentialPalette.COMPONENT_BACKGROUND,
        )

        val titleWidth = UGraphics.getStringWidth(title)
        val adTextWidth = UGraphics.getStringWidth(AD_TEXT)
        val expandIconWidth = if (expanded == null) 0 else 15

        if (adIndicator) {
            val adTextX = x + entryWidth - adTextWidth - 5 - expandIconWidth

            VANILLA_FONT_RENDERER.extractMcScale(
                extractor,
                AD_TEXT,
                EssentialPalette.TEXT_DISABLED,
                adTextX.toFloat(), textY.toFloat(),
                1f,
                shadowColor = EssentialPalette.COMPONENT_BACKGROUND,
            )

            if (mouseX >= adTextX && mouseX <= adTextX + adTextWidth && mouseY >= textY && mouseY <= textY + 8) {
                owner.ext.essential.showTooltipString(
                    adTextX,
                    textY,
                    adTextWidth,
                    8,
                    "This placement has been paid for"
                )
            }
        }

        if (expanded != null) {
            val expandX = x + entryWidth - expandIconWidth - 1
            val expandY = textY + 1

            val icon = if (expanded.getUntracked()) DOWN_ICON else UP_ICON
            icon.extractMcScale(extractor, expandX + 1.0f , expandY + 1.0f, 7.0f, 4.0f, EssentialPalette.COMPONENT_BACKGROUND)
            icon.extractMcScale(extractor, expandX.toFloat() , expandY.toFloat(), 7.0f, 4.0f, EssentialPalette.TEXT_DISABLED)

            expandPos = expandX - 2 to expandY - 3
        }

        val rightPadding = expandIconWidth + if (adIndicator) adTextWidth + 6 + 5 else 5

        extractor.fillMcScale(
           (x + titleWidth + 6).toFloat(),
           (textY + 4).toFloat(),
           (x + entryWidth - rightPadding).toFloat(),
            (textY + 5).toFloat(),
            EssentialPalette.COMPONENT_BACKGROUND,
        )
        extractor.fillMcScale(
            (x + titleWidth + 5).toFloat(),
            (textY + 3).toFloat(),
            (x + entryWidth - rightPadding - 1).toFloat(),
            (textY + 4).toFloat(),
            EssentialPalette.TEXT_DISABLED,
        )

        extractor.close()
    }

    //#if MC>=11900
    //$$ override fun getNarration(): Text = Text.empty()
    //#elseif MC>=11700
    //$$ override fun getNarration(): Text = LiteralText.EMPTY
    //#endif

    //#if MC>=11600
    //$$ // Prevent selecting the divider entries
    //#if MC>=12109
    //$$ override fun mouseClicked(click: net.minecraft.client.gui.Click, doubled: Boolean): Boolean
    //$$     = mouseClickedExpandIcon(click.x.toInt(), click.y.toInt())
    //#else
    //$$ override fun mouseClicked(mouseX: Double, mouseY: Double, button: Int): Boolean
    //$$     = mouseClickedExpandIcon(mouseX.toInt(), mouseY.toInt())
    //#endif
    //#else
    //#if MC>=11200
    override fun func_192633_a(i: Int, j: Int, k: Int, f: Float) {}
    //#else
    //$$ override fun setSelected(i: Int, j: Int, k: Int) {}
    //#endif

    override fun mousePressed(
        slotIndex: Int,
        mouseX: Int,
        mouseY: Int,
        mouseEvent: Int,
        relativeX: Int,
        relativeY: Int
    ): Boolean = mouseClickedExpandIcon(mouseX, mouseY)

    override fun mouseReleased(slotIndex: Int, x: Int, y: Int, mouseEvent: Int, relativeX: Int, relativeY: Int) {}
    //#endif

    private fun mouseClickedExpandIcon(mouseX: Int, mouseY: Int): Boolean {
        if (expanded != null && mouseX >= expandPos.first && mouseX <= expandPos.first + 11 && mouseY >= expandPos.second && mouseY <= expandPos.second + 10) {
            expanded.set { !it }
            return true
        }
        return false
    }

    //#if MC>=12109
    //$$ override fun connect() {}
    //$$ // this appears to be an "equals"-kind of function, used to keep selection on the same entry on refresh
    //#if MC >= 26.2
    //$$ override
    //#else
    //$$ @Suppress("unused") // method, which is required, is package private, so we can't actually `override` it
    //#endif
    //$$ fun isOfSameType(entry: MultiplayerServerListWidget.Entry) = false
    //#endif

    companion object {
        const val SERVER_ENTRY_HEIGHT = 36
        const val DIVIDER_ENTRY_HEIGHT = 20
        const val ENTRY_HEIGHT_DIFFERENCE = SERVER_ENTRY_HEIGHT - DIVIDER_ENTRY_HEIGHT

        const val AD_TEXT = "[Ad]"

        private val UP_ICON = EssentialPalette.ARROW_UP_7X4.create()
        private val DOWN_ICON = EssentialPalette.ARROW_DOWN_7X4.create()
    }
}
