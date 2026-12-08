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
package gg.essential.gui.multiplayer.disconnect

import gg.essential.Essential
import gg.essential.config.EssentialConfig
import gg.essential.elementa.font.DefaultFonts
import gg.essential.elementa.font.extractMcScale
import gg.essential.elementa.utils.getStringSplitToWidth
import gg.essential.gui.account.factory.ManagedSessionFactory
import gg.essential.gui.menu.AccountManager
import gg.essential.gui.modals.AddAccountModal
import gg.essential.universal.UMinecraft
import gg.essential.universal.UScreen
import gg.essential.util.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import net.minecraft.client.gui.GuiButton
import net.minecraft.client.gui.GuiDisconnected
import net.minecraft.client.gui.GuiScreen
import net.minecraft.client.gui.GuiMainMenu

//#if MC>=11602
//$$ import gg.essential.util.textLiteral
//#if MC>=11701
//$$ import net.minecraft.client.network.ServerAddress
//#endif
//#endif

import java.awt.Color

class InvalidSessionRefreshGui(
    private val screen: GuiDisconnected,
    private val parentScreen: GuiScreen,
    private val serverDataInfo: ServerDataInfo,
) {

    private var errorMessage: String = ""

    private lateinit var returnButton: GuiButton
    private lateinit var refreshSessionButton: GuiButton
    private lateinit var alwaysRefreshButton: GuiButton
    private lateinit var addAccountButton: GuiButton

    private var isAccountManaged = Essential.getInstance().sessionFactories.filterIsInstance<ManagedSessionFactory>()
        .any { UUIDUtil.getClientUUID() in it.sessions }

    private var refreshJob: Job? = null

    init {
        if (EssentialConfig.autoRefreshSession && !ServerConnectionUtil.hasRefreshed) {
            startRefreshAndRejoin()
        }
    }

    /** Called when the screen is closed. */
    fun onClosed() {
        // Note: Both the success and the failure path of [refreshAndRejoin] (re-)open a screen, and therefore end up
        //       cancelling their own job. That's fine as long as they don't suspend after doing so.
        refreshJob?.cancel()
        refreshJob = null
    }

    private fun makeButton(id: Int, x: Int, y: Int, width: Int, height: Int, text: String): GuiButton {
        //#if MC<=11202
        return GuiButton(id, x, y, width, height, text)
        //#elseif MC>=11903
        //$$ return ButtonWidget.builder(textLiteral(text)) { onButtonClicked(it) }.dimensions(x, y, width, height).build()
        //#else
        //$$ return Button(x, y, width, height, textLiteral(text)) { onButtonClicked(it) }
        //#endif
    }

    fun setupButtons(
        buttons: List<GuiButton>,
        addButton: (GuiButton) -> GuiButton,
    ) {

        returnButton = buttons[0]
        val margin = 8

        refreshSessionButton = makeButton(
            100,
            returnButton.x,
            returnButton.y + returnButton.height + margin,
            returnButton.width,
            returnButton.height,
            "Refresh session and rejoin",
        )
        refreshSessionButton.enabled = refreshJob?.isActive != true

        val alwaysRefreshWidth = refreshSessionButton.width / 4
        alwaysRefreshButton = makeButton(
            101,
            refreshSessionButton.x + refreshSessionButton.width - alwaysRefreshWidth,
            refreshSessionButton.y + refreshSessionButton.height + margin,
            alwaysRefreshWidth,
            refreshSessionButton.height,
            if (EssentialConfig.autoRefreshSession) "Yes" else "No",
        )

        addAccountButton = makeButton(
            102,
            returnButton.x,
            returnButton.y + returnButton.height + margin,
            returnButton.width,
            returnButton.height,
            "Add Account",
        )

        if (isAccountManaged) {
            addButton(refreshSessionButton)
            addButton(alwaysRefreshButton)
        } else {
            addButton(addAccountButton)
            errorMessage =
                "If you add your Minecraft account to the account switcher in the main menu, you can refresh your session without restarting."
        }
    }

    fun draw(drawContext: UDrawContext) {
        if (!::refreshSessionButton.isInitialized) return

        val extractor = McElementaExtractor(drawContext)

        if (errorMessage.isNotEmpty()) {
            //#if MC>=12000
            //$$ var y = 80f
            //#else
            var y = 65f
            //#endif

            getStringSplitToWidth(errorMessage, screen.width - 50f, 1.0f).reversed().forEach {
                DefaultFonts.VANILLA_FONT_RENDERER.extractMcScale(
                    extractor,
                    it,
                    Color.WHITE,
                    (screen.width / 2) - (DefaultFonts.VANILLA_FONT_RENDERER.getStringWidth(it, 10.0f) / 2),
                    returnButton.y - y,
                    1f,
                )
                y += UMinecraft.getFontRenderer().FONT_HEIGHT + 1
            }
        }

        if (isAccountManaged) {
            DefaultFonts.VANILLA_FONT_RENDERER.extractMcScale(
                extractor,
                "Always refresh session:",
                Color.WHITE,
                refreshSessionButton.x.toFloat(),
                alwaysRefreshButton.y + 6f,
                1f,
            )
        }

        extractor.close()
    }

    fun onButtonClicked(button: GuiButton) {
        if (!button.enabled) return

        when (button) {
            refreshSessionButton -> {
                refreshSessionButton.enabled = false
                startRefreshAndRejoin()
            }
            alwaysRefreshButton -> {
                val autoRefresh = !EssentialConfig.autoRefreshSession
                EssentialConfig.autoRefreshSession = autoRefresh
                //#if MC<=11202
                alwaysRefreshButton.displayString = if (autoRefresh) "Yes" else "No"
                //#else
                //$$ alwaysRefreshButton.message = if (autoRefresh) textLiteral("Yes") else textLiteral("No")
                //#endif
            }
            addAccountButton -> {
                UScreen.displayScreen(GuiMainMenu())
                GuiUtil.pushModal { AddAccountModal(it) }
            }
        }
    }

    private fun startRefreshAndRejoin() {
        refreshJob?.cancel()
        // Note: Not using `Game.immediate`, so this is deferred until after the screen has been constructed and opened,
        //       and until after `Screen.mouseClick` has returned.
        refreshJob = CoroutineScope(Dispatchers.Game).launch { refreshAndRejoin() }
    }

    private suspend fun refreshAndRejoin() {
        try {
            AccountManager.refreshCurrentSession(true)
        } catch (e: CancellationException) {
            throw e
        } catch (error: Exception) {
            // If we're here, the session token could not be refreshed and the account probably needs to be re-added.
            Essential.logger.warn("Session token no longer valid: {}", error)
            ServerConnectionUtil.hasRefreshed = true
            isAccountManaged = false
            GuiUtil.openScreen { screen } // re-init the screen so it shows the "Add Account" button instead
            return
        }

        // The session was successfully refreshed - let's connect to the server again!
        ServerConnectionUtil.hasRefreshed = true
        if (serverDataInfo.serverData != null) {
            MinecraftUtils.connectToServer(serverDataInfo.serverData, parentScreen)
        } else {
            val hostAndPort = "${serverDataInfo.ip}:${serverDataInfo.port}"
            MinecraftUtils.connectToServer(hostAndPort, hostAndPort, previousScreen = parentScreen)
        }
    }
}
