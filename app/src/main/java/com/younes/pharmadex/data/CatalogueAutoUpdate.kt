package com.younes.pharmadex.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The quiet check at app start, and the offer it produces.
 *
 * The owner's rule, 16 Dec 2026: the app checks on its own, and downloads only after the user says
 * yes - "لا خليه ينزل بعد موافقه المستخدم". So this object never downloads anything. It asks the
 * three version files whether a newer copy exists, keeps the answer in [offer] for a bar to draw,
 * and remembers what was installed and when so the updates screen can say it.
 *
 * The bytes move on the existing [com.younes.pharmadex.ui.screens2.DbRun] path, started by the tap on
 * that bar. That path verifies the sha256 and the publisher's signature before it touches the file
 * on the phone, and leaves the current copy alone when either fails.
 *
 * Nothing here shows a dialog and nothing here runs on the main thread: a failed check is a line on
 * the updates screen, not an interruption.
 */
object CatalogueAutoUpdate {

    /** One file with a newer copy waiting, and the version file that says so. */
    class Pending(val part: DeviceDb.Part, val meta: DeviceDb.Meta)

    /** What a bar draws: the files waiting, their sizes, and the newest version among them. */
    class Offer(val pending: List<Pending>) {
        val bytes: Long = pending.sumOf { it.meta.bytes }
        val newest: Long = pending.maxOfOrNull { it.meta.version } ?: 0L
    }

    /** The offer to draw, or null. Snapshot state: written off the main thread, read by a screen. */
    var offer by mutableStateOf<Offer?>(null)
        private set

    private const val PREFS = "catalogue_auto_update"
    private const val K_LAST_CHECK = "last_check_at"
    private const val K_DECLINED = "declined_version"
    private const val K_OK_PART = "last_ok_part"
    private const val K_OK_VERSION = "last_ok_version"
    private const val K_OK_AT = "last_ok_at"
    private const val K_FAIL_AT = "last_fail_at"
    private const val K_NOTIFIED = "notified_version"

    /** One check an hour at most: three small requests, on a phone that may launch often. */
    const val MIN_CHECK_INTERVAL_MS = 60L * 60L * 1000L

    /** The last file this app installed on its own, with the day it landed. */
    class LastUpdate(val part: DeviceDb.Part, val version: Long, val atMillis: Long)

    fun lastUpdate(ctx: Context): LastUpdate? {
        val p = ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val version = p.getLong(K_OK_VERSION, 0L)
        val at = p.getLong(K_OK_AT, 0L)
        if (version <= 0L || at <= 0L) return null
        val part = DeviceDb.Part.values().firstOrNull { it.key == p.getString(K_OK_PART, null) }
            ?: DeviceDb.Part.Changing
        return LastUpdate(part, version, at)
    }

    /** When the last automatic check failed, or 0. The card compares it with [lastUpdate]. */
    fun lastFailureAt(ctx: Context): Long =
        ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong(K_FAIL_AT, 0L)

    /** The user said later: keep this offer away until a version newer than it appears. */
    fun decline(ctx: Context) {
        val p = ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val newest = offer?.newest ?: return
        p.edit().putLong(K_DECLINED, newest).apply()
        offer = null
    }

    /** The offer is being taken: clear it so the bar gives way to the transfer bar. */
    fun clearOffer() {
        offer = null
    }

    /** One file finished and is on the phone. Called from the download path, on its own thread. */
    fun recordInstalled(
        ctx: Context,
        part: DeviceDb.Part,
        version: Long,
        atMillis: Long = System.currentTimeMillis(),
    ) {
        val p = ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        p.edit()
            .putString(K_OK_PART, part.key)
            .putLong(K_OK_VERSION, version)
            .putLong(K_OK_AT, atMillis)
            .apply()
        // The offer was computed before this file landed, so it is stale the moment the file is
        // installed: the banner offered 1.6 MB for a changing file the phone already held (his
        // screenshot, 16 Dec). Drop the part that just installed, and any part whose offered
        // version is not strictly newer than what is on the phone now. Versions are numeric dates
        // and are compared as numbers, never as strings.
        offer = offer?.let { o ->
            val left = o.pending.filter {
                it.part != part && it.meta.version > DeviceDb.storedVersion(ctx, it.part)
            }
            if (left.isEmpty()) null else Offer(left)
        }
    }

    /** A check or a download failed. The file on the phone is unchanged; the card says so. */
    fun recordFailure(ctx: Context, atMillis: Long = System.currentTimeMillis()) {
        ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putLong(K_FAIL_AT, atMillis).apply()
    }

    /**
     * Ask each file whether a newer copy exists. Never downloads.
     *
     * Called once after the first screen is up. [skipWhile] is the caller's way of saying a transfer
     * is already running, in which case this check waits for the next launch rather than competing.
     */
    /**
     * Puts one row in the app's own inbox for an update that is available.
     *
     * The kind is "data_update", which NotifClassifier already routes to the Updates tab and which
     * NotifUpdateClear already answers against the database version on the phone - so the row needs
     * no new handling anywhere else. The message id carries the version, so one version is one row
     * however many times the check runs, on any day: a second check must not add a second row.
     */
    internal fun recordUpdateOffer(
        ctx: Context,
        version: Long,
        sizeText: String,
        arabic: Boolean,
        /** What the update actually contains, named from the files that are waiting. */
        what: String = "",
    ): Boolean {
        // One offer at a time. He reported seven stacked «تحديث بيانات جديد» rows on 1 Jan 2027: each
        // version wrote its own row, and the older ones were only removed when a pack landed, so a
        // phone that did not install kept every offer it had ever been given. The older rows go before
        // the new one is written, so the list can only ever show the update that is actually available.
        clearOlderUpdateOffers(ctx, version)
        return com.younes.pharmadex.data.LocalPushInbox.record(
            ctx = ctx,
            messageId = "data_update_$version",
            title = if (arabic) "تحديث بيانات جديد" else "New data update",
            // What is being updated, then how big it is: the row names the content instead of
            // guessing at it from a fixed sentence.
            body = (what.takeIf { it.isNotBlank() }
                ?: (if (arabic) "التفاعلات والجرعات" else "Interactions and doses")) +
                " · " + sizeText +
                (if (arabic) " · افتح التطبيق للتنزيل" else " · open the app to download"),
            kind = "data_update",
        )
    }

    /**
     * Drops the offer rows a newer offer supersedes, and every offer row when [keepFromVersion] is
     * null - which is what happens the moment a check finds nothing left to download.
     */
    private fun clearOlderUpdateOffers(ctx: Context, keepFromVersion: Long?) {
        for (e in com.younes.pharmadex.data.LocalPushInbox.list(ctx)) {
            if (e.kind !in com.younes.pharmadex.ui.screens2.DATA_UPDATE_KINDS) continue
            val v = dataUpdateVersionOf(e.id)
            val drop = if (keepFromVersion == null) true else (v != null && v < keepFromVersion)
            if (drop) com.younes.pharmadex.data.LocalPushInbox.delete(ctx, e.id)
        }
    }

    /** The version an offer row was written for, read back out of its id. */
    private fun dataUpdateVersionOf(id: String): Long? {
        val mark = "data_update_"
        val i = id.lastIndexOf(mark)
        if (i < 0) return null
        return id.substring(i + mark.length).takeWhile { it.isDigit() }.toLongOrNull()
    }

    /**
     * The same check, without the hourly throttle.
     *
     * The settings card draws the banner from this offer, and on a phone whose last automatic check
     * was minutes ago the offer was never rebuilt - so the card under the banner said the packs were
     * current while the published ones were newer (his report, 23 Dec 2026). Opening the section
     * asks now; the hourly rule still governs the background check.
     */
    suspend fun checkNow(ctx: Context, now: Long = System.currentTimeMillis()) =
        runCheck(ctx, skipWhile = { false }, now = now, force = true)

    suspend fun checkAtStart(
        ctx: Context,
        skipWhile: () -> Boolean = { false },
        now: Long = System.currentTimeMillis(),
    ) = runCheck(ctx, skipWhile, now, force = false)

    private suspend fun runCheck(
        ctx: Context,
        skipWhile: () -> Boolean,
        now: Long,
        force: Boolean,
    ) = withContext(Dispatchers.IO) {
        val app = ctx.applicationContext
        // A phone with no catalogue is in the first-run flow, which owns its own download.
        if (!DeviceDb.isCoreDatabaseReady(app)) return@withContext
        // A pack can carry data fixes as migrations: the search pack brings the statements, the
        // medicines pack takes them. They are applied before anything reads the catalogue, and the
        // call is idempotent - an applied migration is recorded on the phone and skipped.
        runCatching { PackMigrations.runOnce(app) }
        val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (skipWhile()) return@withContext
        if (!force && now - prefs.getLong(K_LAST_CHECK, 0L) < MIN_CHECK_INTERVAL_MS) return@withContext
        prefs.edit().putLong(K_LAST_CHECK, now).apply()

        val pending = ArrayList<Pending>()
        var failed = false
        for (part in DeviceDb.LIVE_PARTS) {
            when (val r = DeviceDb.check(app, part)) {
                is DeviceDb.Check.Newer -> pending.add(Pending(part, r.meta))
                DeviceDb.Check.UpToDate -> Unit
                DeviceDb.Check.Failed -> if (!part.optional) failed = true
            }
        }
        if (failed) recordFailure(app, now)
        // The photos are one logical pack that grows a few at a time: once the sealed images pack is
        // on the phone, this pulls only the photos whose sha changed or that are new (his rule,
        // 23 Dec 2026: an update must never re-download what the phone already has).
        runCatching {
            if (DeviceDb.hasDatabase(app, DeviceDb.Part.Images)) {
                val sync = ImagesSync.sync(app)
                PdTrace.note("images.sync", "auto: total=${sync.total} held=${sync.held} new=${sync.downloaded}")
            }
        }
        val declined = prefs.getLong(K_DECLINED, 0L)
        // Two filters, both numeric: never offer what the phone already has or anything older, and
        // never re-offer a version the user declined.
        // A part the phone does not hold at all is not an update: DeviceDb.check answers Newer for
        // every file that is absent, so the retired static/changing files and the optional logos
        // came back as a 29.9 MB "update" on a phone that was fully current (main, 20 Dec 2026).
        val fresh = pending.filter {
            it.meta.version > declined && it.meta.version > DeviceDb.storedVersion(app, it.part) &&
                DeviceDb.hasDatabase(app, it.part)
        }
        val next = if (fresh.isEmpty()) null else Offer(fresh)
        offer = next
        // The moment the check finds nothing left to download, the notice has served its purpose and
        // goes - it used to wait for a pack to land, so a phone that had already been updated kept a
        // row saying otherwise (his report, 1 Jan 2027).
        if (next == null) clearOlderUpdateOffers(app, null)
        // One notification per version, and none for a version the user already put off. The
        // notification says the update exists; it never starts a download.
        if (next != null && next.newest > prefs.getLong(K_NOTIFIED, 0L)) {
            val arabic = com.younes.pharmadex.AppSettings.language == com.younes.pharmadex.AppLanguage.ARABIC
            // Decimal megabytes: the same unit as the page the notification opens (21 Dec 2026).
            val sizeText = String.format(java.util.Locale.US, "%.1f", next.bytes / 1_000_000.0) +
                (if (arabic) " ميجابايت" else " MB")
            // The Notifications screen cannot see system notifications, so the same offer is also
            // written into the app's own inbox - the row the Updates tab counts. It is written
            // BEFORE the notification, so the two can never disagree about what was offered, and it
            // is written only here, where an update is known to be available: a failed or partial
            // check never reaches this line, because it needs `next` to exist.
            val what = next.pending
                .map { if (arabic) it.part.labelAr else it.part.labelEn }
                .filter { it.isNotBlank() }
                .distinct()
                .joinToString(if (arabic) " و" else " and ")
            recordUpdateOffer(app, next.newest, sizeText, arabic, what)
            com.younes.pharmadex.reminders.notification.NotificationHelper.showDataUpdateNotification(
                app, next.newest, sizeText, arabic,
                // The part the tap should focus: the newest of the files waiting. The notification
                // then opens that card on the Updates page instead of a page that has to be asked.
                partKey = next.pending.maxByOrNull { it.meta.version }?.part?.key,
            )
            prefs.edit().putLong(K_NOTIFIED, next.newest).apply()
        }
        // A pack that landed during this check may carry migrations of its own; apply them now so a
        // fix is not left waiting for the next start.
        runCatching { PackMigrations.runOnce(app) }
    }
}
