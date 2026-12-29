package com.younes.pharmadex.data

import com.younes.pharmadex.ui.screens2.DATA_UPDATE_KINDS
import com.younes.pharmadex.ui.screens2.NotifCategory
import com.younes.pharmadex.ui.screens2.classifyNotification
import org.json.JSONArray
import org.json.JSONObject

/**
 * The update notification that belongs to a release the phone has already reached, and its removal.
 *
 * His words, twice: the notification for a release should be gone once he installs that release, and
 * "لما نكون علي اخر اصدار اخفي اشعار تحديث جديد" - on the latest version, do not show a new-update
 * notice at all. That is why the test is "at or below the installed build" rather than "equal to it":
 * a phone that jumped from 1.0.262 to 1.0.265 is past 1.0.264 too, and the row for 264 would
 * otherwise still be offering him a version he is ahead of.
 *
 * The narrow reading of that is the only safe one:
 *
 *  - Only rows the server itself calls an update are candidates, so a Talk row, a dose reminder or a
 *    verification row is never touched however its text reads.
 *  - The version is the row's own. When the server sends `version_code` it is authoritative and the
 *    text is not consulted. When it does not (an older RPC, or a row written before the column was
 *    filled) the release is read from the row's title and body and compared numerically.
 *  - A row that names no version, or more than one (the old bodies carried two versions in one
 *    string), is left alone. Guessing there would hide a notification for a release this phone may
 *    never have run.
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

/** The kinds the server uses for an update notification. */
private val UPDATE_KINDS = setOf("updates", "update", "app_update")

/** A release version as the notification text spells it: 1.0.264. */
private val VERSION_IN_TEXT = Regex("""\d+\.\d+\.\d+""")

/**
 * The data version a row written by this app carries in its own message id: "data_update_<version>".
 *
 * This is what the phone has always written (CatalogueAutoUpdate.notifyUpdate), and it is the only
 * place that version appears: the row's text is "التفاعلات والجرعات · 240.4 ميجابايت · افتح التطبيق
 * للتنزيل", which names a size and no version at all. The text test below therefore answered "names
 * no version, leave it alone" for every data row this app ever wrote, so the rows were never cleared
 * and each new version added another one on top (his screenshot, 29 Dec 2026: seven update rows and
 * a card still offering an update for a pack the phone already held).
 */
private val DATA_UPDATE_ID = Regex("""data_update_(\d+)""")

internal fun dataUpdateVersionFromId(id: String): Long? =
    DATA_UPDATE_ID.find(id)?.groupValues?.getOrNull(1)?.toLongOrNull()

/** The single version a row names, or null when it names none or several. */
internal fun versionNamedBy(row: NotifUpdateRow): String? =
    VERSION_IN_TEXT.findAll(row.title + "\n" + row.body).map { it.value }.toSet().singleOrNull()

/**
 * Whether the row is an update notification at all.
 *
 * A kind the server did state decides on its own. A verification, Talk or reminder row is never an
 * update however its title reads, because "تحديث جديد" is also how a system notice can be titled:
 * the icon classifier would call that an update, and hiding on that would remove a verification
 * notice. Only a row with no kind at all falls back to the title, through the same classifier the
 * screen uses, and those rows carry no version, so the version rule still decides.
 */
private fun isUpdateRow(kind: String, title: String): Boolean {
    val stated = kind.trim().lowercase()
    if (stated.isNotEmpty()) return stated in UPDATE_KINDS
    return classifyNotification("", title) == NotifCategory.UPDATE
}

/** A dotted version as numbers, or null when it is not one. */
private fun versionParts(v: String): List<Int>? {
    val parts = v.trim().removePrefix("v").removePrefix("V").split('.')
    if (parts.isEmpty() || parts.any { it.toIntOrNull() == null }) return null
    return parts.map { it.toIntOrNull() ?: return null }
}

/** True when [rowVersion] is the same release as [installed] or older than it. */
internal fun versionAtOrBelow(rowVersion: String, installed: String): Boolean {
    val a = versionParts(rowVersion) ?: return false
    val b = versionParts(installed) ?: return false
    for (i in 0 until maxOf(a.size, b.size)) {
        val x = a.getOrElse(i) { 0 }
        val y = b.getOrElse(i) { 0 }
        if (x != y) return x < y
    }
    return true
}

/**
 * True when this row is an update notification for a release the installed build has already
 * reached, so it must not be offered.
 *
 * The column wins whenever it is present: it exists so the app never has to read a version out of
 * prose, and a row that carries it is not second-guessed by its own text. An installed code of 0
 * means the package manager could not answer, and then a row with a column is left alone rather
 * than compared against a number that is not a version.
 */
internal fun isSupersededUpdate(
    kind: String,
    title: String,
    body: String,
    versionCode: Int?,
    installedVersionName: String,
    installedVersionCode: Int,
): Boolean {
    if (!isUpdateRow(kind, title)) return false
    if (versionCode != null) return installedVersionCode > 0 && versionCode <= installedVersionCode
    val rowVersion = versionNamedBy(NotifUpdateRow("", kind, title, body, unread = true))
        ?: return false
    val installed = installedVersionName.trim().removePrefix("v").removePrefix("V")
    if (installed.isEmpty()) return false
    return versionAtOrBelow(rowVersion, installed)
}

/** Ids of the rows that are update notifications for a release the installed build has reached. */
internal fun supersededUpdateIds(
    rows: List<NotifUpdateRow>,
    installedVersionName: String,
    installedVersionCode: Int = 0,
): List<String> = rows
    .filter { row ->
        isSupersededUpdate(
            row.targetKind, row.title, row.body, row.versionCode,
            installedVersionName, installedVersionCode,
        )
    }
    .map { it.id }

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
    val ids = supersededUpdateIds(rows, installedVersionName, installedVersionCode)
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


/** A database build id as a notification spells it: 2026121401. */
private val DATA_VERSION_IN_TEXT = Regex("""\b20\d{8}\b""")

/**
 * True when this row announces a catalogue database the phone has already reached.
 *
 * The app-version rule above cannot answer this: a data row carries a build id (2026121401), not a
 * dotted version name, and comparing it to the APK's version code would either never clear it or
 * clear it on the wrong day. The phone's stored database version is the only thing that decides.
 *
 * A phone with no database yet (version 0) keeps the row: it is the notification that will send it
 * to the download, and hiding it there would remove the only pointer.
 */
internal fun isSupersededDataUpdate(
    kind: String,
    title: String,
    body: String,
    installedDataVersion: Long,
): Boolean {
    if (kind.trim().lowercase() !in DATA_UPDATE_KINDS) return false
    if (installedDataVersion <= 0L) return false
    val named = DATA_VERSION_IN_TEXT.findAll(title + "\n" + body).map { it.value }.toSet().singleOrNull()
        ?: return false
    return named.toLong() <= installedDataVersion
}

/** Ids of the database notifications the phone's copy has already reached. */
internal fun supersededDataUpdateIds(rows: List<NotifUpdateRow>, installedDataVersion: Long): List<String> =
    rows.filter { isSupersededDataUpdate(it.targetKind, it.title, it.body, installedDataVersion) }.map { it.id }

/**
 * Deletes the database notifications the phone's copy has already reached, from the same body the
 * app-version clear reads. Best-effort for the same reason: a failed delete waits for the next start.
 */
internal suspend fun clearInstalledDataUpdates(body: JSONObject?, installedDataVersion: Long): NotifUpdateCleared {
    if (body == null || installedDataVersion <= 0L) return NotifUpdateCleared(0, 0)
    val rows = notifUpdateRows(body)
    val ids = supersededDataUpdateIds(rows, installedDataVersion)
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
