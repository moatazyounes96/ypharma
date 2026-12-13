package com.younes.ypharma.data

import com.younes.ypharma.ui.screens2.NotifCategory
import com.younes.ypharma.ui.screens2.classifyNotification
import org.json.JSONArray
import org.json.JSONObject

/**
 * The update notification that belongs to the build now installed, and its removal.
 *
 * His words: the notification for a release should be gone once he installs that release, instead
 * of sitting in the list for good. The narrow reading of that is the only safe one:
 *
 *  - Only rows the screen's own classifier calls an update are candidates, so a Talk row, a dose
 *    reminder or a verification row is never touched however its text reads.
 *  - The version is the row's own, taken from its title and body and matched exactly against the
 *    installed version name. A phone that went from 1.0.262 straight to 1.0.265 never installed
 *    1.0.264, so 264's notification is not its to clear.
 *  - A row that names no version, or more than one (the old bodies carried two versions in one
 *    string), is left alone. Guessing there would delete a notification for a release this phone
 *    may never have run.
 */
internal data class NotifUpdateRow(
    val id: String,
    val targetKind: String,
    val title: String,
    val body: String,
    val unread: Boolean,
)

/** A release version as the notification text spells it: 1.0.264. */
private val VERSION_IN_TEXT = Regex("""\d+\.\d+\.\d+""")

/** The single version a row names, or null when it names none or several. */
internal fun versionNamedBy(row: NotifUpdateRow): String? =
    VERSION_IN_TEXT.findAll(row.title + "\n" + row.body).map { it.value }.toSet().singleOrNull()

/** Ids of the rows that are update notifications for exactly the installed build. */
internal fun installedVersionUpdateIds(
    rows: List<NotifUpdateRow>,
    installedVersionName: String,
): List<String> {
    val installed = installedVersionName.trim().trimStart('v', 'V')
    if (installed.isEmpty()) return emptyList()
    return rows
        .filter { row ->
            classifyNotification(row.targetKind, row.title) == NotifCategory.UPDATE &&
                versionNamedBy(row) == installed
        }
        .map { it.id }
}

/** Reads the rows out of a my_notifications body. */
internal fun notifUpdateRows(body: JSONObject): List<NotifUpdateRow> {
    val items: JSONArray = body.optJSONArray("items") ?: return emptyList()
    return (0 until items.length()).mapNotNull { i ->
        val o = items.optJSONObject(i) ?: return@mapNotNull null
        val id = o.optString("id").takeIf { it.isNotBlank() } ?: return@mapNotNull null
        NotifUpdateRow(
            id = id,
            targetKind = if (o.isNull("target_kind")) "" else o.optString("target_kind"),
            title = o.optString("title"),
            body = o.optString("body"),
            unread = o.isNull("read_at"),
        )
    }
}

/** What a clear did, so a badge read from the same body can be corrected by it. */
internal data class NotifUpdateCleared(val deleted: Int, val deletedUnread: Int)

/**
 * Deletes the installed build's own update notifications, reading the rows from the my_notifications
 * body the caller already has so the inbox is not fetched twice at start-up.
 *
 * Best-effort by design: a delete that fails leaves its row in place for the next start rather than
 * retrying in a loop, and a missing body clears nothing.
 */
internal suspend fun clearInstalledVersionUpdates(
    body: JSONObject?,
    installedVersionName: String,
): NotifUpdateCleared {
    if (body == null) return NotifUpdateCleared(0, 0)
    val rows = notifUpdateRows(body)
    val ids = installedVersionUpdateIds(rows, installedVersionName)
    if (ids.isEmpty()) return NotifUpdateCleared(0, 0)
    val unreadIds = rows.filter { it.id in ids && it.unread }.map { it.id }.toSet()
    var deleted = 0
    var deletedUnread = 0
    for (id in ids) {
        val r = try {
            CommunityApi.notifDelete(id)
        } catch (_: Throwable) {
            null
        }
        if (r != null && r.ok && r.data?.optBoolean("deleted") == true) {
            deleted++
            if (id in unreadIds) deletedUnread++
        }
    }
    return NotifUpdateCleared(deleted, deletedUnread)
}
