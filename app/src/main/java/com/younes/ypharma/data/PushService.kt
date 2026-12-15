package com.younes.ypharma.data

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.younes.ypharma.MainActivity
import com.younes.ypharma.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Receives FCM pushes for private notifications sent from the admin panel, and keeps the
 * device's registration token saved on the users project (push_tokens via save_push_token).
 */
class PushService : FirebaseMessagingService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        AuthStore.init(applicationContext)
        if (AuthStore.signedInId != null) {
            serviceScope.launch { CommunityApi.savePushToken(token) }
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val title = message.notification?.title ?: message.data["title"] ?: return
        val body = message.notification?.body ?: message.data["body"].orEmpty()
        showAdminNotification(title, body, message.data["open"])
    }

    private fun showAdminNotification(title: String, body: String, openTarget: String? = null) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(
            NotificationChannel(CHANNEL_ADMIN, "ypharma", NotificationManager.IMPORTANCE_HIGH).apply {
                enableVibration(true)
                lockscreenVisibility = androidx.core.app.NotificationCompat.VISIBILITY_PUBLIC
            }
        )
        val notifId = (System.currentTimeMillis() % 100000).toInt()
        val open = PendingIntent.getActivity(
            this, notifId,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP).apply { if (openTarget != null) putExtra("open", openTarget) },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val n = NotificationCompat.Builder(this, CHANNEL_ADMIN)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(0xFF137A4F.toInt())
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setContentIntent(open)
            .build()
        nm.notify(notifId, n)
    }

    companion object {
        const val CHANNEL_ADMIN = "ypharma_push_v2"
    }
}
