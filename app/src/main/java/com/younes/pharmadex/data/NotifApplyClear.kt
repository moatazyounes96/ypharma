package com.younes.pharmadex.data

import android.content.Context
import com.younes.pharmadex.ui.screens2.DATA_UPDATE_KINDS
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

    val local = clearLocalDataUpdates(ctx, installedVersion)
    val localDeleted = local.deleted
    val localUnread = local.deletedUnread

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

/**
 * The local half of the same rule, on its own: rows this app wrote for a data version the phone now
 * holds. Called at start-up as well, because a pack can land through a path that never reaches the
 * bar's completion callback, and a row that is only cleared on one path is a row that stays.
 */
internal fun clearLocalDataUpdates(ctx: Context, installedVersion: Long): NotifUpdateCleared {
    if (installedVersion <= 0L) return NotifUpdateCleared(0, 0)
    var deleted = 0
    var unread = 0
    for (e in LocalPushInbox.list(ctx)) {
        // The row this app writes carries its version in its message id, and its text carries only a
        // size, so the id is asked first. The text test stays for rows that came from elsewhere.
        val fromId = dataUpdateVersionFromId(e.id)
        val superseded = if (fromId != null) {
            e.kind in DATA_UPDATE_KINDS && fromId <= installedVersion
        } else {
            isSupersededDataUpdate(e.kind, e.title, e.body, installedVersion)
        }
        if (superseded) {
            LocalPushInbox.delete(ctx, e.id)
            deleted++
            if (e.unread) unread++
        }
    }
    return NotifUpdateCleared(deleted, unread)
}
