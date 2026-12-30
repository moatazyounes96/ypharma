package com.younes.pharmadex.data

import android.Manifest
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.younes.pharmadex.AppUpdater
import com.younes.pharmadex.MainActivity
import com.younes.pharmadex.R
import java.util.Locale

/**
 * The app telling its own user that a newer build is published.
 *
 * Why this exists (30 Dec 2026): releases moved from a row in app_versions, where a database trigger
 * sent the push, to versions.json on the CDN, and nothing took that job over. So a published release
 * reached nobody: the app only learned about an update if he opened Updates or Settings and pressed
 * check. This is the layer that needs no server key - the app reads the same manifest it already
 * trusts and says so itself.
 *
 * What it refuses to do: speak about a version already installed, speak twice about the same version,
 * or post at all when the phone has not granted notifications. Every one of those leaves a trace line
 * so a missing notice can be explained instead of guessed at.
 */
object AppUpdateNotifier {

    private const val PREFS = "app_update_notice"
    private const val KEY_LAST_CHECK = "last_check_at"
    private const val KEY_NOTIFIED_CODE = "notified_version_code"

    /** Once every six hours is enough for a release notice and costs one manifest read. */
    private const val MIN_INTERVAL_MS = 6L * 60L * 60L * 1000L

    /** One id, so a newer notice replaces the older one instead of stacking up. */
    private const val NOTIF_ID = 7401

    /** Blocking: the manifest read and the install are both I/O. Call from a worker thread. */
    fun maybeNotify(ctx: Context, now: Long = System.currentTimeMillis()) =
        maybeNotify(ctx, now, AppUpdater.installedVersionCode(ctx), AppUpdater::check)

    /**
     * The same path with the two facts that come from outside supplied by the caller - the installed
     * version code and the manifest read - so a test can drive every refusal without a phone and
     * without a network. The public [maybeNotify] above is the only caller in the app; nothing about
     * what gets drawn, posted or written changes.
     */
    internal fun maybeNotify(
        ctx: Context,
        now: Long,
        installed: Long,
        check: (Context) -> AppUpdater.Check,
    ) {
        val app = ctx.applicationContext
        val prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val last = prefs.getLong(KEY_LAST_CHECK, 0L)
        if (now - last in 0 until MIN_INTERVAL_MS) return
        prefs.edit().putLong(KEY_LAST_CHECK, now).apply()

        val result = check(app)
        if (result !is AppUpdater.Check.Available) {
            PdTrace.note("update.notice", "check=${result.javaClass.simpleName} installed=$installed")
            return
        }
        val update = result.update
        if (update.versionCode <= installed) {
            PdTrace.note("update.notice", "published=${update.versionCode} installed=$installed: nothing to say")
            return
        }
        if (prefs.getLong(KEY_NOTIFIED_CODE, 0L) >= update.versionCode) {
            PdTrace.note("update.notice", "already told about ${update.versionCode}")
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(app, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            PdTrace.note("update.notice", "no POST_NOTIFICATIONS permission: not posted")
            return
        }
        val nm = NotificationManagerCompat.from(app)
        if (!nm.areNotificationsEnabled()) {
            PdTrace.note("update.notice", "notifications are off for the app: not posted")
            return
        }

        val arabic = Locale.getDefault().language == "ar"
        val title = if (arabic) "تحديث جديد · ${update.versionName}" else "New update · ${update.versionName}"
        // His words, not ours: the manifest's own notes, trimmed to a notification line.
        val notes = (if (arabic) update.notesAr else update.notesEn)?.trim().orEmpty()
        val body = notes.ifEmpty {
            if (arabic) "نسخة ${update.versionName} جاهزة للتثبيت." else "Version ${update.versionName} is ready to install."
        }.take(180)

        val launch = Intent(app, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra("open", "update")
            putExtra("push_title", title)
            putExtra("push_body", body)
            putExtra("push_kind", "update")
            putExtra("push_version_code", update.versionCode.toInt())
        }
        val open = PendingIntent.getActivity(
            app,
            NOTIF_ID,
            launch,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notice = NotificationCompat.Builder(app, PushService.CHANNEL_ADMIN)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(0xFF15A1F8.toInt())
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(open)
            .build()
        try {
            nm.notify(NOTIF_ID, notice)
        } catch (_: SecurityException) {
            PdTrace.note("update.notice", "notify threw SecurityException: not posted")
            return
        }
        // The same row the screen reads, so the notice is also in Notifications, not only in the shade.
        LocalPushInbox.record(
            ctx = app,
            messageId = "update-${update.versionCode}",
            title = title,
            body = body,
            kind = "update",
            target = "update",
            versionCode = update.versionCode.toInt(),
        )
        prefs.edit().putLong(KEY_NOTIFIED_CODE, update.versionCode).apply()
        PdTrace.note("update.notice", "posted for ${update.versionName} (${update.versionCode})")
    }
}
