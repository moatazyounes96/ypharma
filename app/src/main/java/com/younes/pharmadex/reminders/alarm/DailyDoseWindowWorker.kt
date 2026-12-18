package com.younes.pharmadex.reminders.alarm

import android.content.Context
import android.util.Log
import androidx.work.*
import com.younes.pharmadex.reminders.data.RemindersDatabase
import com.younes.pharmadex.reminders.data.RemindersRepository
import java.util.concurrent.TimeUnit

class DailyDoseWindowWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        Log.d(TAG, "DailyDoseWindowWorker executing periodic rolling window update")
        return try {
            val repository = RemindersRepository.getInstance(applicationContext)
            val db = RemindersDatabase.getInstance(applicationContext)

            // 1. Generate 7-day rolling window
            repository.generateRollingDoses(daysAhead = 7)

            // 2. Schedule upcoming alarms for next 48 hours
            val now = System.currentTimeMillis()
            val twoDaysAhead = now + (48 * 3600000L)
            val upcoming = db.doseEventDao().getPendingOrSnoozedEventsBetweenDirect(now, twoDaysAhead)
            for (item in upcoming) {
                if (item.event.effectiveAt() > now) {
                    AlarmScheduler.scheduleDoseAlarm(applicationContext, item.event.id, item.event.effectiveAt())
                }
            }

            // 3. Mark past unacted doses older than 3 hours as MISSED
            val overdueThreshold = now - (3 * 3600000L)
            val overdue = db.doseEventDao().getOverduePendingDoses(overdueThreshold)
            for (item in overdue) {
                repository.markDoseMissed(item.event.id)
            }

            Result.success()
        } catch (e: Exception) {
            Log.e(TAG, "Error in DailyDoseWindowWorker: ${e.message}", e)
            Result.retry()
        }
    }

    companion object {
        private const val TAG = "DoseWorker"
        const val WORK_NAME = "DailyDoseWindowWork"

        fun enqueuePeriodicWork(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiresBatteryNotLow(false)
                .build()

            val workRequest = PeriodicWorkRequestBuilder<DailyDoseWindowWorker>(
                24, TimeUnit.HOURS,
                1, TimeUnit.HOURS // 1 hour flex interval
            )
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                workRequest
            )
        }
    }
}
