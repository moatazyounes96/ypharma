package com.younes.pharmadex.reminders.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.younes.pharmadex.reminders.data.DoseStatus
import com.younes.pharmadex.reminders.data.RemindersDatabase
import com.younes.pharmadex.reminders.notification.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action != null && action != AlarmScheduler.ACTION_DOSE_ALARM && action != AlarmScheduler.ACTION_SNOOZE_ALARM) return
        val eventId = intent.getLongExtra(EXTRA_EVENT_ID, -1L)
        if (eventId == -1L) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = RemindersDatabase.getInstance(context)
                val eventDao = db.doseEventDao()
                val item = eventDao.getEventWithPlanById(eventId)

                if (item != null) {
                    val event = item.event
                    // Only show notification if event is still pending or snoozed
                    if (event.status == DoseStatus.PENDING || event.status == DoseStatus.SNOOZED) {
                        NotificationHelper.showDoseNotification(context, item)
                    }
                }
            } catch (e: Exception) {
                android.util.Log.e("AlarmReceiver", "Failed to show dose alarm for $eventId", e)
                // An alarm that fires and shows nothing left no record anywhere a phone can see.
                // Report it as an automatic error so the next device test says why instead of
                // "the shade was empty" (device check, 21 Dec 2026).
                runCatching {
                    com.younes.pharmadex.ErrorReporter.enqueue(
                        context,
                        screen = "reminders",
                        comment = "dose alarm did not show: event $eventId",
                        error = e.stackTraceToString(),
                        source = "auto-error",
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val EXTRA_EVENT_ID = "extra_event_id"
        const val EXTRA_IS_SNOOZE = "extra_is_snooze"
    }
}
