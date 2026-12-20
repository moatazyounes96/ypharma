package com.younes.pharmadex.reminders.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.younes.pharmadex.reminders.data.RemindersDatabase
import com.younes.pharmadex.reminders.data.RemindersRepository
import com.younes.pharmadex.reminders.widget.NextDoseWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootAndRebootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        Log.d(TAG, "Received system broadcast: $action")

        // F4: the receiver is registered for several broadcasts but used to run the same full
        // reschedule for any of them, including ones it never asked for. Only the actions that
        // actually invalidate the alarm schedule do work; anything else returns immediately.
        // (LOCKED_BOOT_COMPLETED is deliberately not handled: this receiver is not direct-boot
        // aware and the app's storage is credential-encrypted, so it could not read the database.)
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED &&
            action != Intent.ACTION_TIME_CHANGED &&
            action != Intent.ACTION_TIMEZONE_CHANGED &&
            action != "android.app.action.SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED"
        ) {
            Log.d(TAG, "Ignoring unsupported action: $action")
            return
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repository = RemindersRepository.getInstance(context)
                val db = RemindersDatabase.getInstance(context)

                // 1. Regenerate 7-day rolling window (clearing stale future slots on time/timezone change)
                if (action == Intent.ACTION_TIME_CHANGED || action == Intent.ACTION_TIMEZONE_CHANGED) {
                    repository.handleTimeOrTimezoneChange()
                } else {
                    repository.generateRollingDoses(daysAhead = 7)
                }

                // 2. Schedule exact alarms for upcoming pending/snoozed doses in the next 48 hours
                val now = System.currentTimeMillis()
                val twoDaysAhead = now + (48 * 3600000L)
                val upcoming = db.doseEventDao().getPendingOrSnoozedEventsBetweenDirect(now, twoDaysAhead)

                for (item in upcoming) {
                    if (item.event.effectiveAt() > now) {
                        AlarmScheduler.scheduleDoseAlarm(context, item.event.id, item.event.effectiveAt())
                    }
                }

                // 3. Mark past unacted doses older than 3 hours as MISSED
                val overdueThreshold = now - (3 * 3600000L)
                val overdue = db.doseEventDao().getOverduePendingDoses(overdueThreshold)
                for (item in overdue) {
                    repository.markDoseMissed(item.event.id)
                }

                // F6: refresh widget after rescheduling/overdue updates before finishing broadcast.
                NextDoseWidgetProvider.refreshNow(context)

                Log.d(TAG, "Completed reboot rescheduling for ${upcoming.size} upcoming doses.")
            } catch (e: Exception) {
                Log.e(TAG, "Error in BootAndRebootReceiver: ${e.message}", e)
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private const val TAG = "BootReceiver"
    }
}
