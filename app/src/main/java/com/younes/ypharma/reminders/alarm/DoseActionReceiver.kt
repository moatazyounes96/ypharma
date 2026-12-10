package com.younes.ypharma.reminders.alarm

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.younes.ypharma.reminders.data.RemindersDatabase
import com.younes.ypharma.reminders.data.RemindersRepository
import com.younes.ypharma.reminders.notification.NotificationHelper
import com.younes.ypharma.reminders.widget.NextDoseWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class DoseActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val eventId = intent.getLongExtra(EXTRA_EVENT_ID, -1L)
        val notificationId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, -1)
        val action = intent.action ?: return
        if (eventId == -1L) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            // F5: the notification used to be cancelled before the database write, so a failed
            // write left the dose PENDING with no notification and no way back to it. The cancel
            // now happens only after the state change is persisted, and a throw is caught instead
            // of escaping the coroutine (which used to skip finish() and leak the broadcast).
            var persisted = false
            try {
                val repository = RemindersRepository.getInstance(context)
                val db = RemindersDatabase.getInstance(context)

                when (action) {
                    ACTION_TAKE -> {
                        val eventWithPlan = db.doseEventDao().getEventWithPlanById(eventId)
                        repository.markDoseTaken(eventId)
                        persisted = true

                        // Check stock status after decrement
                        if (eventWithPlan != null) {
                            val plan = eventWithPlan.plan
                            val stock = db.stockDao().getStockForPlan(plan.id)
                            if (stock != null && stock.remainingUnits <= stock.refillThreshold) {
                                NotificationHelper.showRefillWarning(
                                    context,
                                    plan.customName,
                                    stock.remainingUnits,
                                    stock.unitName
                                )
                            }
                        }
                    }
                    ACTION_SNOOZE -> {
                        repository.markDoseSnoozed(eventId)
                        persisted = true
                        // The snooze length is the user's setting, written by ReminderSettingsScreen
                        // ("default_snooze_min"). It used to be hardcoded to 10 here, so the screen's
                        // choice was saved and then ignored by the button the user actually pressed
                        // (review H-02). Same prefs file, same key, same default of 10.
                        val snoozeMinutes = context
                            .getSharedPreferences("yp_reminder_prefs", android.content.Context.MODE_PRIVATE)
                            .getInt("default_snooze_min", 10)
                        AlarmScheduler.scheduleSnoozeAlarm(context, eventId, snoozeMinutes = snoozeMinutes)
                    }
                    ACTION_SKIP -> {
                        repository.markDoseSkipped(eventId)
                        persisted = true
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Dose action $action failed for event $eventId", e)
            } finally {
                if (persisted) {
                    // Dismiss the notification only now that the dose state is really stored.
                    if (notificationId != -1) {
                        try {
                            val notificationManager =
                                context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                            notificationManager.cancel(notificationId)
                        } catch (_: Exception) {}
                    }
                    // F6: the home-screen widget must not keep showing the dose just handled.
                    NextDoseWidgetProvider.refresh(context)
                }
                pendingResult.finish()
            }
        }
    }

    companion object {
        private const val TAG = "DoseActionReceiver"

        const val ACTION_TAKE = "com.younes.ypharma.ACTION_TAKE_DOSE"
        const val ACTION_SNOOZE = "com.younes.ypharma.ACTION_SNOOZE_DOSE"
        const val ACTION_SKIP = "com.younes.ypharma.ACTION_SKIP_DOSE"

        const val EXTRA_EVENT_ID = "extra_event_id"
        const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    }
}
