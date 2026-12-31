package com.younes.pharmadex.data

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.BackoffPolicy
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.ForegroundInfo
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.younes.pharmadex.R
import java.util.concurrent.TimeUnit

/**
 * Finishes what a launch could not: the migrations once per pack version, and the at-rest copy of a
 * pack that is still plaintext.
 *
 * Why this exists (31 Dec 2026): the copy of the search pack is ~20 s of work on a 140 MB file, and it
 * ran in a process the system was free to kill the moment the phone was put down. Every launch started
 * it again from zero, the pack never reached its own size, the copy never proved, and the search pack
 * stayed plaintext on his phone while search answered nothing. A worker with a foreground notification
 * is a process the system keeps: the copy finishes even when the app is gone.
 *
 * It never runs under the person using the app. The copy takes the CPU the search needs - that is the
 * 29-second search of 22 Dec 2026 - so a worker that wakes while a screen is up puts itself back in the
 * queue, and the securing screen in front of the user keeps owning that case.
 */
class PackMaintenanceWorker(appContext: Context, params: WorkerParameters) :
    CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext
        if (AppVisibility.visible) return Result.retry()
        runCatching { setForeground(foregroundInfo()) }
        val migrations = runCatching { PackMigrations.runOnce(app) }.getOrDefault(emptyList())
        if (migrations.isNotEmpty()) {
            PdTrace.note("pack.migrate", "worker applied " + migrations.joinToString(","))
        }
        val secured = runCatching { DeviceDb.retryEncryption(app, ignoreVisibility = true) }.getOrDefault(0)
        if (secured > 0) PdTrace.note("db.secure", "worker secured " + secured + " pack(s)")
        // A copy that failed for want of space, or one the system stopped, is not a reason to spin: the
        // next launch queues it again. Only work that is genuinely still outstanding is retried.
        val stillPending = runCatching {
            DeviceDb.partsAwaitingEncryption(app).isNotEmpty() || PackMigrations.pending(app)
        }.getOrDefault(false)
        PdTrace.note(
            "db.secure",
            "worker done: secured=" + secured + " migrations=" + migrations.size + " pending=" + stillPending,
        )
        return if (stillPending) Result.retry() else Result.success()
    }

    private fun foregroundInfo(): ForegroundInfo {
        val ctx = applicationContext
        val manager = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL, "Data packs", NotificationManager.IMPORTANCE_LOW)
            )
        }
        val notification = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(if (com.younes.pharmadex.AppSettings.language == com.younes.pharmadex.AppLanguage.ARABIC) "تأمين البيانات" else "Securing your data")
            .setContentText(if (com.younes.pharmadex.AppSettings.language == com.younes.pharmadex.AppLanguage.ARABIC) "بنجهّز نسخة مشفّرة من البيانات" else "Finishing the encrypted copy of a data pack")
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            ForegroundInfo(NOTIFICATION_ID, notification)
        }
    }

    companion object {
        private const val CHANNEL = "pharmadex_pack_maintenance"
        private const val NOTIFICATION_ID = 7311
        const val NAME = "pack-maintenance"

        /** Queues the job when there is something for it to do, and never otherwise. */
        fun enqueue(ctx: Context) {
            val app = ctx.applicationContext
            val needed = runCatching {
                DeviceDb.partsAwaitingEncryption(app).isNotEmpty() || PackMigrations.pending(app)
            }.getOrDefault(false)
            if (!needed) return
            val request = OneTimeWorkRequestBuilder<PackMaintenanceWorker>()
                .setBackoffCriteria(BackoffPolicy.LINEAR, 2, TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(app).enqueueUniqueWork(NAME, ExistingWorkPolicy.KEEP, request)
            PdTrace.note("db.secure", "pack maintenance queued")
        }
    }
}
