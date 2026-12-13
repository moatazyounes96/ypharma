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
 *  - Only rows the server itself calls an update are candidates, so a Talk row, a dose reminder or a
 *    verification row is never touched however its text reads.
 *  - The version is the row's own. When the server sends `version_code` it is authoritative and the
 *    text is not consulted. When it does not (an older RPC, or a row written before the column was
 *    filled) the release is read from the row's title and body and matched exactly. A phone that
 *    went from 1.0.262 straight to 1.0.265 never installed 1.0.264, so 264's notification is not
 *    its to clear.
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
    /** The release the row was written for, when the server sends it. */
    val versionCode: Int? = null,
)

/** A release version as the notification text spells it: 1.0.264. */
private val VERSION_IN_TEXT = Regex("""\d+\.\d+\.\d+""")

/** The single version a row names, or null when it names none or several. */
internal fun versionNamedBy(row: NotifUpdateRow): String? =
    VERSION_IN_TEXT.findAll(row.title + "\n" + row.body).map { it.value }.toSet().singleOrNull()

/** The kinds the server uses for an update notification. */
private val UPDATE_KINDS = setOf("updates", "update", "app_update")

/**
 * Whether the row is an update notification at all.
 *
 * A kind the server did state decides on its own. A verification, Talk or reminder row is never an
 * update however its title reads, because "تحديث جديد" is also how a system notice can be titled:
 * the icon classifier would call that an update, and deleting on that would remove a verification
 * notice. Only a row with no kind at all falls back to the title, through the same classifier the
 * screen uses, and those rows carry no version, so the version rule still decides.
 */
private fun isUpdateRow(row: NotifUpdateRow): Boolean {
    val kind = row.targetKind.trim().lowercase()
    if (kind.isNotEmpty()) return kind in UPDATE_KINDS
    return classifyNotification("", row.title) == NotifCategory.UPDATE
}

/**
 * True when the row is the update notification for exactly the build that is installed.
 *
 * The column wins whenever it is present: it exists so the app never has to read a version out of
 * prose, and a row that carries it is not second-guessed by its own text. An installed code of 0
 * means the package manager could not answer, and then a row with a column is left alone rather
 * than compared against a number that is not a version.
 */
private fun rowNamesInstalledBuild(
    row: NotifUpdateRow,
    installedVersionName: String,
    installedVersionCode: Int,
): Boolean {
    val code = row.versionCode
    if (code != null) return installedVersionCode > 0 && code == installedVersionCode
    if (installedVersionName.isEmpty()) return false
    return versionNamedBy(row) == installedVersionName
}

/** Ids of the rows that are update notifications for exactly the installed build. */
internal fun installedVersionUpdateIds(
    rows: List<NotifUpdateRow>,
    installedVersionName: String,
    installedVersionCode: Int = 0,
): List<String> {
    val installed = installedVersionName.trim().trimStart('v', 'V')
    return rows
        .filter { row ->
            isUpdateRow(row) && rowNamesInstalledBuild(row, installed, installedVersionCode)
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
            // Absent on an RPC that predates the column, null on a row written before it was filled.
            versionCode = if (o.isNull("version_code")) null else o.optInt("version_code", 0).takeIf { it > 0 },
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
    installedVersionCode: Int,
): NotifUpdateCleared {
    if (body == null) return NotifUpdateCleared(0, 0)
    val rows = notifUpdateRows(body)
    val ids = installedVersionUpdateIds(rows, installedVersionName, installedVersionCode)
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
