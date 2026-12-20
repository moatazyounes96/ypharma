package com.younes.pharmadex.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.younes.pharmadex.MainActivity
import com.younes.pharmadex.R
import com.younes.pharmadex.ui.components.NotifBadge
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Receives FCM pushes for private notifications sent from the admin panel, saves every received
 * notification into [LocalPushInbox] so it appears inside the in-app Notifications screen, updates
 * the bottom-bar badge live, and keeps the device's registration token synced on the users project.
 */
class PushService : FirebaseMessagingService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        AuthStore.init(applicationContext)
        if (AuthStore.signedInId != null) {
            serviceScope.launch {
                try {
                    val saved = CommunityApi.savePushToken(token)
                    if (!saved.ok) {
                        com.younes.pharmadex.ErrorReporter.enqueue(
                            applicationContext, "push", "",
                            "save_push_token(rotate) returned " + saved.status + " " + (saved.error ?: ""),
                            "auto-error",
                        )
                    }
                } catch (e: Throwable) {
                    // A rotated token that fails to save leaves the server pushing to a dead
                    // address, so the failure is reported rather than dropped (main, 19 Dec 2026).
                    com.younes.pharmadex.ErrorReporter.enqueue(
                        applicationContext, "push", "",
                        "save_push_token(rotate): " + (e.message ?: e.javaClass.simpleName),
                        "auto-error",
                    )
                }
            }
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val title = message.notification?.title?.takeIf { it.isNotBlank() }
            ?: message.data["title"]?.takeIf { it.isNotBlank() }
            ?: return
        val body = message.notification?.body
            ?: message.data["body"]
            ?: message.data["message"]
            ?: ""
        val openTarget = message.data["open"]?.trim()?.takeIf { it.isNotEmpty() }
        val kind = message.data["target_kind"]?.trim()?.takeIf { it.isNotEmpty() }
            ?: message.data["kind"]?.trim()?.takeIf { it.isNotEmpty() }
            ?: openTarget
            ?: ""
        val targetId = message.data["target_id"]?.trim()?.takeIf { it.isNotEmpty() }
            ?: message.data["post_id"]?.trim()?.takeIf { it.isNotEmpty() }
            ?: openTarget
            ?: ""
        val versionCode = message.data["version_code"]?.trim()?.toIntOrNull()
        val msgId = message.messageId?.takeIf { it.isNotBlank() }
            ?: message.data["id"]?.takeIf { it.isNotBlank() }

        // Always persist into the local inbox so every push that reaches the device appears in the
        // Notifications screen, even if the user is offline or signed in as a guest.
        val inserted = LocalPushInbox.record(
            ctx = applicationContext,
            messageId = msgId,
            title = title,
            body = body,
            kind = kind,
            target = targetId,
            versionCode = versionCode,
        )
        if (inserted) {
            Handler(Looper.getMainLooper()).post {
                val current = NotifBadge.count ?: 0
                val localUnread = LocalPushInbox.unreadCount(applicationContext)
                NotifBadge.count = maxOf(current + 1, localUnread)
            }
        }

        showAdminNotification(
            msgId = msgId,
            title = title,
            body = body,
            openTarget = openTarget,
            kind = kind,
            targetId = targetId,
            versionCode = versionCode,
        )
    }

    private fun showAdminNotification(
        msgId: String?,
        title: String,
        body: String,
        openTarget: String? = null,
        kind: String = "",
        targetId: String = "",
        versionCode: Int? = null,
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(CHANNEL_ADMIN) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_ADMIN, "pharmadex", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "pharmadex alerts, updates, and community notifications"
                    enableVibration(true)
                    enableLights(true)
                    setShowBadge(true)
                    lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
                }
            )
        }
        val notifId = if (!msgId.isNullOrBlank()) {
            (msgId.hashCode() and 0x7FFFFFFF).coerceAtLeast(1000)
        } else {
            fallbackNotifSeq.incrementAndGet()
        }
        val launchIntent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra("open", openTarget ?: "notifications")
            if (msgId != null) putExtra("push_id", msgId)
            putExtra("push_title", title)
            putExtra("push_body", body)
            if (kind.isNotEmpty()) putExtra("push_kind", kind)
            if (targetId.isNotEmpty()) putExtra("push_target", targetId)
            if (versionCode != null) putExtra("push_version_code", versionCode)
        }
        val open = PendingIntent.getActivity(
            this,
            notifId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val n = NotificationCompat.Builder(this, CHANNEL_ADMIN)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(0xFF0284C7.toInt())
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setContentIntent(open)
            .build()
        try {
            nm.notify(notifId, n)
        } catch (_: SecurityException) {
        }
    }

    companion object {
        private val fallbackNotifSeq = java.util.concurrent.atomic.AtomicInteger(1000)
        const val CHANNEL_ADMIN = "pharmadex_push_v1"
    }
}
