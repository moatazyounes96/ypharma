package com.younes.ypharma.reminders.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import com.younes.ypharma.MainActivity
import com.younes.ypharma.R
import com.younes.ypharma.reminders.alarm.DoseActionReceiver
import com.younes.ypharma.reminders.data.DoseEventWithPlan

object NotificationHelper {

    const val CHANNEL_DOSES = "channel_doses"
    const val CHANNEL_REFILL = "channel_refill"
    const val CHANNEL_SUMMARY = "channel_summary"

    const val GROUP_DOSES = "com.younes.ypharma.DOSES_GROUP"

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
        val context = com.younes.ypharma.AppSettings.localized(context)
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
                com.younes.ypharma.data.PushService.CHANNEL_ADMIN,
                "ypharma",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                enableVibration(true)
                setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
                    AudioAttributes.Builder().setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).setUsage(AudioAttributes.USAGE_NOTIFICATION).build())
                lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
            }
            manager.createNotificationChannels(listOf(dosesChannel, refillChannel, summaryChannel, pushChannel))
        }
    }

    fun showDoseNotification(context: Context, item: DoseEventWithPlan) {
        // Reached from an alarm receiver, whose context carries the device locale. Without this the
        // whole notification - title, body and the three action buttons - came out in the phone's
        // language for a user who had set the app to Arabic.
        val context = com.younes.ypharma.AppSettings.localized(context)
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
        val context = com.younes.ypharma.AppSettings.localized(context)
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
}
