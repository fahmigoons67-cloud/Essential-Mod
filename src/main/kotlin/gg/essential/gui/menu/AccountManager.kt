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
package gg.essential.gui.menu

import gg.essential.Essential
import gg.essential.gui.EssentialPalette
import gg.essential.gui.account.factory.InitialSessionFactory
import gg.essential.gui.account.factory.ManagedSessionFactory
import gg.essential.gui.common.onSetValueAndNow
import gg.essential.gui.elementa.state.v2.ListState
import gg.essential.gui.elementa.state.v2.ReferenceHolderImpl
import gg.essential.gui.elementa.state.v2.await
import gg.essential.gui.elementa.state.v2.awaitValue
import gg.essential.gui.elementa.state.v2.collections.TrackedList
import gg.essential.gui.elementa.state.v2.collections.effectOnChange
import gg.essential.gui.elementa.state.v2.mutableStateOf
import gg.essential.gui.elementa.state.v2.toListState
import gg.essential.gui.modals.RemoveAccountConfirmationModal
import gg.essential.gui.notification.Notifications
import gg.essential.gui.notification.error
import gg.essential.gui.notification.iconAndMarkdownBody
import gg.essential.handlers.account.WebAccountManager
import gg.essential.network.connectionmanager.ConnectionManagerStatus
import gg.essential.universal.UMinecraft
import gg.essential.util.GuiUtil
import gg.essential.util.USession
import gg.essential.util.UuidNameLookup
import gg.essential.util.colored
import gg.essential.util.raceOf
import gg.essential.util.setSession
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.lang.ref.WeakReference
import java.util.*
import kotlin.time.Duration.Companion.seconds

class AccountManager {

    private val referenceHolder = ReferenceHolderImpl()
    private val allAccountsMutable = mutableStateOf<List<AccountInfo>>(listOf())
    val allAccounts: ListState<AccountInfo> = allAccountsMutable.toListState()

    init {
        USession.active.onSetValueAndNow(referenceHolder) {
            refreshAccounts()
        }
        WebAccountManager.mostRecentAccountManager = WeakReference(this)
        // Add accounts to UuidNameLookup
        allAccounts.effectOnChange(referenceHolder) {
            if (it is TrackedList.Add) UuidNameLookup.populate(it.element.value.name, it.element.value.uuid)
        }
    }

    private fun refreshAccounts() {
        val sessionFactories = Essential.getInstance().sessionFactories
        val accounts = sessionFactories
            .flatMap { factory ->
                factory.sessions.values.map { AccountInfo(it.uuid, it.username, factory is ManagedSessionFactory) }
            }
            .distinctBy { it.uuid }
        allAccountsMutable.set(accounts.toList())
    }

    /**
     * Logs in with the specified account's [uuid].
     * This will refresh the session and re-establish the connection.
     */
    fun login(uuid: UUID) {
        val isSwitching = mutableStateOf(true)
        val modalManager = GuiUtil.pushModal { AccountSwitchingModal(it, isSwitching) }
        modalManager.coroutineScope.launch {
            val session = try {
                refreshSession(uuid)
            } catch (e: Exception) {
                isSwitching.set(false)
                Essential.logger.error("Account Error: $e")
                Notifications.error("Account Error", "Something went wrong\nduring login.")
                return@launch
            }
            val username = session.username

            refreshAccounts()

            val connectionStatus = Essential.getInstance().connectionManager.connectionStatus
            // Stop switching if there is a connection error, cosmetics have finished loading or after a 10-second delay
            raceOf(
                { connectionStatus.await { it != null && it != ConnectionManagerStatus.Success } },
                {
                    connectionStatus.awaitValue(ConnectionManagerStatus.Success)
                    Essential.getInstance().connectionManager.cosmeticsManager.cosmeticsLoaded.awaitValue(true)
                },
                { delay(10.seconds) }
            )
            isSwitching.set(false)
            Notifications.push("", "", 1f) {
                iconAndMarkdownBody(
                    EssentialPalette.SMILEY_8X.create(),
                    "Logged in as ${username.colored(EssentialPalette.TEXT_HIGHLIGHT)}"
                )
            }
        }
    }

    /** Display a modal prompting the user to confirm if they want to remove the account which [uuid] belongs to */
    fun promptRemove(uuid: UUID, name: String) {
        GuiUtil.launchModalFlow {
            val response = awaitModal { RemoveAccountConfirmationModal(modalManager, name, it) }
            if (response) {
                removeAccount(uuid)
            }
        }
    }

    /** Removes the account which [uuid] belongs to from the [AccountManager] */
    suspend fun removeAccount(uuid: UUID) {
        Essential.getInstance().sessionFactories.filterIsInstance<ManagedSessionFactory>().forEach { it.remove(uuid) }
        refreshAccounts()
    }

    companion object {
        /** Refresh the current session with the option to [force] refresh. */
        suspend fun refreshCurrentSession(force: Boolean = false): USession =
            refreshSession(USession.activeNow().uuid, force)

        /**
         * Refresh a specific session belonging to [uuid] with the option to [force] refresh.
         *
         * Returns the refreshed session.
         * Throws if a valid session could not be found or an error occurred while refreshing the session.
         */
        suspend fun refreshSession(uuid: UUID, force: Boolean = false): USession {
            // Check if UUID is in the managed session factory first
            val factory =
                Essential.getInstance().sessionFactories.find { uuid in it.sessions } as? ManagedSessionFactory
            val session = if (factory != null) {
                // If so, then refresh the session
                factory.refresh(factory.sessions[uuid]!!, force)
            } else {
                // Otherwise, check if it's in the initial session, which we can simply activate
                val initialSession =
                    Essential.getInstance().sessionFactories.find { uuid in it.sessions } as? InitialSessionFactory
                        ?: throw UnknownAccountException()
                initialSession.sessions[uuid]!!
            }
            UMinecraft.getMinecraft().setSession(session)
            return session
        }
    }

    class UnknownAccountException : Exception("Unknown account")

    data class AccountInfo(val uuid: UUID, val name: String, val isManagedByEssential: Boolean)
}
