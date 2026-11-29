package com.younes.ypharma.reminders.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log

object AlarmScheduler {

    private const val TAG = "AlarmScheduler"

    /**
     * F10: dose and snooze alarms had the same identity apart from the request code, which was
     * derived by masking the event id. Two different code paths could therefore produce the same
     * PendingIntent and cancel or overwrite each other. They now use distinct intent actions, which
     * is what PendingIntent identity is really keyed on, and every cancel path uses the same action.
     */
    const val ACTION_DOSE_ALARM = "com.younes.ypharma.action.DOSE_ALARM"
    const val ACTION_SNOOZE_ALARM = "com.younes.ypharma.action.SNOOZE_ALARM"

    /**
     * PendingIntent request codes for dose and snooze alarms.
     *
     * These used to be `eventId.toInt()`, which truncates a Long: two event ids 2^32 apart, or a dose
     * alarm and a snooze alarm, could land on the same request code and cancel or overwrite each
     * other. Mixing the high and low halves keeps ids that differ anywhere distinct in practice, and
     * the snooze variant is derived separately so it can never equal a dose code.
     */
    private fun doseRequestCode(eventId: Long): Int = (eventId xor (eventId ushr 32)).toInt() and 0x0FFFFFFF
    private fun snoozeRequestCode(eventId: Long): Int = doseRequestCode(eventId) or 0x10000000

    private fun doseIntent(context: Context, eventId: Long) = Intent(context, AlarmReceiver::class.java).apply {
        action = ACTION_DOSE_ALARM
        putExtra(AlarmReceiver.EXTRA_EVENT_ID, eventId)
    }

    private fun snoozeIntent(context: Context, eventId: Long) = Intent(context, AlarmReceiver::class.java).apply {
        action = ACTION_SNOOZE_ALARM
        putExtra(AlarmReceiver.EXTRA_EVENT_ID, eventId)
        putExtra(AlarmReceiver.EXTRA_IS_SNOOZE, true)
    }

    fun scheduleDoseAlarm(context: Context, eventId: Long, scheduledAtEpoch: Long) {
        val now = System.currentTimeMillis()
        if (scheduledAtEpoch <= now) {
            Log.d(TAG, "Event $eventId is in the past ($scheduledAtEpoch <= $now), skipping alarm.")
            return
        }

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            doseRequestCode(eventId),
            doseIntent(context, eventId),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Android 12+ (API 31+) Exact Alarm Check
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (alarmManager.canScheduleExactAlarms()) {
                try {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        scheduledAtEpoch,
                        pendingIntent
                    )
                    Log.d(TAG, "Scheduled exact alarm for event $eventId at $scheduledAtEpoch")
                } catch (e: SecurityException) {
                    Log.e(TAG, "SecurityException on setExactAndAllowWhileIdle: ${e.message}")
                    alarmManager.setWindow(
                        AlarmManager.RTC_WAKEUP,
                        scheduledAtEpoch,
                        10 * 60 * 1000L,
                        pendingIntent
                    )
                }
            } else {
                Log.w(TAG, "Cannot schedule exact alarms, falling back to setWindow")
                alarmManager.setWindow(
                    AlarmManager.RTC_WAKEUP,
                    scheduledAtEpoch,
                    10 * 60 * 1000L,
                    pendingIntent
                )
            }
        } else {
            // Android 6 to 11
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                scheduledAtEpoch,
                pendingIntent
            )
            Log.d(TAG, "Scheduled exact alarm for event $eventId at $scheduledAtEpoch")
        }
    }

    fun scheduleSnoozeAlarm(context: Context, eventId: Long, snoozeMinutes: Int = 10) {
        val snoozeEpoch = System.currentTimeMillis() + (snoozeMinutes * 60 * 1000L)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            snoozeRequestCode(eventId),
            snoozeIntent(context, eventId),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            alarmManager.setWindow(
                AlarmManager.RTC_WAKEUP,
                snoozeEpoch,
                5 * 60 * 1000L,
                pendingIntent
            )
        } else {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                snoozeEpoch,
                pendingIntent
            )
        }
    }

    fun cancelSnoozeAlarm(context: Context, eventId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = PendingIntent.getBroadcast(
            context,
            snoozeRequestCode(eventId),
            snoozeIntent(context, eventId),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) { alarmManager.cancel(pi); pi.cancel() }
    }

    fun cancelDoseAlarm(context: Context, eventId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            doseRequestCode(eventId),
            doseIntent(context, eventId),
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }
}
