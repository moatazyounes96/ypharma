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
