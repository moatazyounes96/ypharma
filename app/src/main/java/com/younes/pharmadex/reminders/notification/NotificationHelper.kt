package com.younes.pharmadex.reminders.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import com.younes.pharmadex.MainActivity
import com.younes.pharmadex.R
import com.younes.pharmadex.reminders.alarm.DoseActionReceiver
import com.younes.pharmadex.reminders.data.DoseEventWithPlan

object NotificationHelper {

    const val CHANNEL_DOSES = "channel_doses"
    const val CHANNEL_REFILL = "channel_refill"
    const val CHANNEL_SUMMARY = "channel_summary"

    /**
     * Data updates: a newer catalogue file exists. Its own channel at default importance, because a
     * data file is worth knowing about and not worth an alarm sound. The release notifications come
     * down the push channel instead (PushService.CHANNEL_ADMIN); this one is local, raised by the
     * launch check, and needs no server and no new permission - POST_NOTIFICATIONS is already asked
     * for because push exists.
     */
    const val CHANNEL_DATA = "channel_data_updates"

    /** One id, so a second check for the same version replaces the notification instead of stacking. */
    const val DATA_UPDATE_NOTIFICATION_ID = 0x20000000

    const val GROUP_DOSES = "com.younes.pharmadex.DOSES_GROUP"

    /**
     * F16: dose notifications used `event.id.toInt()` and refill notifications used
     * `drugName.hashCode()`, two unrelated id spaces that can produce the same int - a refill
     * warning could then replace a dose alarm (or be cancelled by the dose action). The two
     * namespaces are now disjoint by construction: dose ids stay below 0x10000000 and refill ids
     * always have that bit set.
     */
    fun doseNotificationId(eventId: Long): Int =
        (eventId xor (eventId ushr 32)).toInt() and 0x0FFFFFFF

    fun refillNotificationId(drugName: String): Int =
        0x10000000 or (drugName.hashCode() and 0x0FFFFFFF)

    /**
     * F16: the three action buttons used `notificationId * 10 + n` as their request code, which
     * overflows for large ids and can collide. Each action now gets its own request code derived
     * without multiplication, on top of its own distinct intent action.
     */
    private fun actionRequestCode(eventId: Long, index: Int): Int =
        (doseNotificationId(eventId) and 0x0FFFFFFF) or (index shl 28)

    fun createNotificationChannels(context: Context) {
        // The app's own language, not the phone's: a channel name is read in the system settings
        // long after this process is gone, so it has to be resolved once, correctly, here.
        val context = com.younes.pharmadex.AppSettings.localized(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            // Doses Channel (High priority, Alarm sound, Vibration)
            val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val audioAttributes = AudioAttributes.Builder()
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .setUsage(AudioAttributes.USAGE_ALARM)
                .build()

            val dosesChannel = NotificationChannel(
                CHANNEL_DOSES,
                context.getString(R.string.channel_doses_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.channel_doses_desc)
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 500, 200, 500)
                setSound(soundUri, audioAttributes)
                lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
            }

            // Refill Channel
            val refillChannel = NotificationChannel(
                CHANNEL_REFILL,
                context.getString(R.string.channel_refill_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.channel_refill_desc)
            }

            // Summary Channel
            val summaryChannel = NotificationChannel(
                CHANNEL_SUMMARY,
                context.getString(R.string.channel_summary_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = context.getString(R.string.channel_summary_desc)
            }

            // Admin / new-version pushes: loud, shown on the lock screen (id is new so older settings do not stick).
            val pushChannel = NotificationChannel(
                com.younes.pharmadex.data.PushService.CHANNEL_ADMIN,
                "pharmadex",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                enableVibration(true)
                setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
                    AudioAttributes.Builder().setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).setUsage(AudioAttributes.USAGE_NOTIFICATION).build())
                lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
            }
            // Data updates: default importance, no alarm sound, its own row in the system settings.
            val dataChannel = NotificationChannel(
                CHANNEL_DATA,
                if (context.getString(R.string.channel_doses_name).any { it in '\u0600'..'\u06FF' }) "تحديثات البيانات" else "Data updates",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = if (context.getString(R.string.channel_doses_name).any { it in '\u0600'..'\u06FF' })
                    "عند توفر نسخة أحدث من بيانات التفاعلات والجرعات" else "When a newer copy of the interactions and doses data exists"
            }
            manager.createNotificationChannels(listOf(dosesChannel, refillChannel, summaryChannel, pushChannel, dataChannel))
        }
    }

    fun showDoseNotification(context: Context, item: DoseEventWithPlan) {
        // The same guard the data-update notification has always had. Without it the dose path called
        // notify() on a phone where the permission was never granted: the system dropped the
        // notification with no exception, so an alarm fired and nothing appeared. The reminders
        // screen now says the permission is missing and asks for it; this guard keeps the two
        // notification paths behaving the same (main, 21 Dec 2026).
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            android.util.Log.w("NotificationHelper", "dose notification dropped: POST_NOTIFICATIONS is not granted")
            return
        }
        // Reached from an alarm receiver, whose context carries the device locale. Without this the
        // whole notification - title, body and the three action buttons - came out in the phone's
        // language for a user who had set the app to Arabic.
        val context = com.younes.pharmadex.AppSettings.localized(context)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val event = item.event
        val plan = item.plan
        val notificationId = doseNotificationId(event.id)

        // Content intent: Opens the app
        val contentIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("route", "reminders")
            putExtra("eventId", event.id)
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            contentIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Action 1: "تم أخذها" (Take)
        val takeIntent = Intent(context, DoseActionReceiver::class.java).apply {
            action = DoseActionReceiver.ACTION_TAKE
            putExtra(DoseActionReceiver.EXTRA_EVENT_ID, event.id)
            putExtra(DoseActionReceiver.EXTRA_NOTIFICATION_ID, notificationId)
        }
        val takePendingIntent = PendingIntent.getBroadcast(
            context,
            actionRequestCode(event.id, 1),
            takeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Action 2: "تأجيل" (Snooze 10m)
        val snoozeIntent = Intent(context, DoseActionReceiver::class.java).apply {
            action = DoseActionReceiver.ACTION_SNOOZE
            putExtra(DoseActionReceiver.EXTRA_EVENT_ID, event.id)
            putExtra(DoseActionReceiver.EXTRA_NOTIFICATION_ID, notificationId)
        }
        val snoozePendingIntent = PendingIntent.getBroadcast(
            context,
            actionRequestCode(event.id, 2),
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Action 3: "تخطي" (Skip)
        val skipIntent = Intent(context, DoseActionReceiver::class.java).apply {
            action = DoseActionReceiver.ACTION_SKIP
            putExtra(DoseActionReceiver.EXTRA_EVENT_ID, event.id)
            putExtra(DoseActionReceiver.EXTRA_NOTIFICATION_ID, notificationId)
        }
        val skipPendingIntent = PendingIntent.getBroadcast(
            context,
            actionRequestCode(event.id, 3),
            skipIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val doseText = "${plan.doseAmount} ${plan.doseUnit} · ${plan.instructions.label(context)}"
        val title = context.getString(R.string.notification_dose_due) + ": " + plan.customName

        val builder = NotificationCompat.Builder(context, CHANNEL_DOSES)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(doseText)
            .setStyle(NotificationCompat.BigTextStyle().bigText("$doseText\n${plan.notes ?: ""}"))
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .addAction(0, context.getString(R.string.action_take), takePendingIntent)
            .addAction(0, context.getString(R.string.action_snooze), snoozePendingIntent)
            .addAction(0, context.getString(R.string.action_skip), skipPendingIntent)
            .setGroup(GROUP_DOSES)

        manager.notify(notificationId, builder.build())
    }

    fun showRefillWarning(context: Context, drugName: String, remainingUnits: Double, unitName: String) {
        val context = com.younes.pharmadex.AppSettings.localized(context)
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val notificationId = refillNotificationId(drugName)

        val text = context.getString(
            R.string.notification_refill_warning,
            drugName,
            "$remainingUnits $unitName"
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_REFILL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.channel_refill_name))
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)

        manager.notify(notificationId, builder.build())
    }

    /**
     * Tell the user a newer data file exists, once per version.
     *
     * The owner, 16 Dec: an update that only shows inside التحديثات is an update he never sees
     * ("مش بيظهر في الاشعارات ولا في صفحة الاعدادات"). This is the notification half; the settings
     * line and the offer bar are the other two. Tapping it opens the app, where the offer bar carries
     * the download - this notification never downloads anything by itself.
     */
    fun showDataUpdateNotification(
        context: Context,
        version: Long,
        sizeText: String,
        arabic: Boolean,
        partKey: String? = null,
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        // The tap has to land on the update itself, not on a page where the person still has to ask
        // for it (his voice note, 21 Dec 2026). These are the same extras the pack notifications
        // already carry: MainActivity reads them, opens the Updates page and focuses that part's
        // card, so the offered version, its size and what it changes are already on screen.
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("open", "updates")
            putExtra("kind", "data_update")
            putExtra("version_code", version)
            if (!partKey.isNullOrBlank()) putExtra("push_target", partKey)
        }
        val pending = PendingIntent.getActivity(
            context,
            DATA_UPDATE_NOTIFICATION_ID,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_DATA)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(if (arabic) "تحديث بيانات جديد" else "New data update")
            .setContentText(
                (if (arabic) "التفاعلات والجرعات · " else "Interactions and doses · ") + sizeText +
                    (if (arabic) " · افتح التطبيق للتنزيل" else " · open the app to download")
            )
            .setStyle(NotificationCompat.BigTextStyle().bigText(
                (if (arabic) "نسخة أحدث من بيانات التفاعلات والجرعات جاهزة (" else "A newer copy of the interactions and doses data is ready (") +
                    sizeText + (if (arabic) "). لا شيء يُنزَّل حتى توافق." else "). Nothing downloads until you agree.")
            ))
            .setContentIntent(pending)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        manager.notify(DATA_UPDATE_NOTIFICATION_ID, notification)
    }
}
