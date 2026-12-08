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
package gg.essential.network.connectionmanager.notices

import gg.essential.elementa.state.v2.ReferenceHolder
import gg.essential.gui.elementa.state.v2.collections.effectOnChange
import gg.essential.gui.elementa.state.v2.filter
import gg.essential.gui.elementa.state.v2.mapEach
import gg.essential.gui.elementa.state.v2.mapList
import gg.essential.gui.elementa.state.v2.memo
import gg.essential.gui.notification.showFriendRequestNotification
import gg.essential.network.connectionmanager.relationship.RelationshipManager
import gg.essential.notices.NoticeType
import gg.essential.util.UuidNameLookup
import java.util.*

class FriendRequestToastNoticeListener(
    private val noticesManager: NoticesManager,
    private val relationshipManager: RelationshipManager,
    private val socialMenuNewFriendRequestNoticeManager: SocialMenuNewFriendRequestNoticeManager,
) {
    private val notices = noticesManager.activeNotices.filter { it.type == NoticeType.FRIEND_REQUEST_TOAST }
        .mapEach { notice ->
            val uuid = UUID.fromString(notice.metadata["uuid"] as String)
            val name = UuidNameLookup.nameState(uuid, null)
            memo { ResolvedNotice(notice.id, uuid, name() ?: return@memo null) }
        }
        .mapList { list -> list.mapNotNull { it() } }

    private class ResolvedNotice(val id: String, val uuid: UUID, val name: String)

    fun hookUp(refHolder: ReferenceHolder) {
        notices.effectOnChange(refHolder, add = { (_, notice) ->
            showFriendRequestNotification(notice.uuid, notice.name, accept = {
                relationshipManager.acceptFriend(notice.uuid)
                socialMenuNewFriendRequestNoticeManager.clearUnseenFriendRequests(notice.uuid)
            }, reject = {
                relationshipManager.denyFriend(notice.uuid)
                socialMenuNewFriendRequestNoticeManager.clearUnseenFriendRequests(notice.uuid)
            })
            noticesManager.dismissNotice(notice.id)
        }, remove = {})
    }
}