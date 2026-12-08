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

import gg.essential.gui.elementa.state.v2.ListState
import gg.essential.notices.model.Notice

interface NoticesManager {
    val allNotices: ListState<Notice>

    val expiredNotices: ListState<Notice>
    val activeNotices: ListState<Notice>
    val upcomingNotices: ListState<Notice>

    // TODO should be `suspend`
    fun dismissNotice(noticeId: String)

    /**
     * Queues the notice to be dismissed until the queue is flushed using [.flushDismissNotices]
     * @param noticeId the notice id to queue for dismissal
     */
    fun queueDismissNotice(noticeId: String)
    // TODO should be `suspend`
    fun flushDismissNotices()
}
