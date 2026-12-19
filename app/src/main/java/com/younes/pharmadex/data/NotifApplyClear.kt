package com.younes.pharmadex.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The clear that runs the moment a pack lands on the phone.
 *
 * The start-up clear in MainActivity reads the inbox once per launch, so a notification for a pack
 * that was installed while the app was open kept sitting in the list until the next launch. He
 * reported exactly that after installing the interactions pack: the notification for the pack he had
 * just applied was still there, still offering it (main, 19 Dec 2026).
 *
 * So the same two rules run again right after a part reaches [PartStage.Done]: the rows on the server
 * that name a build this phone now holds, and the local inbox rows recorded from the push that
 * announced it. The version is the one the part was stored at, read back from the phone rather than
 * taken from the download, so a row is only removed when the copy really is there.
 */
internal suspend fun clearPackNotificationsAfterApply(
    ctx: Context,
    installedVersion: Long,
): NotifUpdateCleared {
    if (installedVersion <= 0L) return NotifUpdateCleared(0, 0)

    var localDeleted = 0
    var localUnread = 0
    for (e in LocalPushInbox.list(ctx)) {
        if (isSupersededDataUpdate(e.kind, e.title, e.body, installedVersion)) {
            LocalPushInbox.delete(ctx, e.id)
            localDeleted++
            if (e.unread) localUnread++
        }
    }

    var serverDeleted = 0
    var serverUnread = 0
    val body = try {
        val r = CommunityApi.myNotifications()
        if (r.ok) r.data else null
    } catch (_: Throwable) {
        null
    }
    if (body != null) {
        val c = clearInstalledDataUpdates(body, installedVersion)
        serverDeleted = c.deleted
        serverUnread = c.deletedUnread
    }

    val total = NotifUpdateCleared(localDeleted + serverDeleted, localUnread + serverUnread)
    if (total.deletedUnread > 0) {
        withContext(Dispatchers.Main) {
            val badge = com.younes.pharmadex.ui.components.NotifBadge
            badge.count = ((badge.count ?: 0) - total.deletedUnread).coerceAtLeast(0)
        }
    }
    return total
}
