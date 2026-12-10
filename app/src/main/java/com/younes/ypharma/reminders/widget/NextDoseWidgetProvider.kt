package com.younes.ypharma.reminders.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.younes.ypharma.MainActivity
import com.younes.ypharma.R
import com.younes.ypharma.reminders.data.RemindersDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class NextDoseWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        if (appWidgetIds.isEmpty()) return
        // onUpdate returns as soon as this method does, and Android may then kill the process
        // before the database read finishes (Doze makes that likely). goAsync keeps it alive
        // until every widget has been redrawn.
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                for (appWidgetId in appWidgetIds) render(context, appWidgetManager, appWidgetId)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        /**
         * F6: the widget only refreshed on its own periodic update, so after taking, skipping or
         * snoozing a dose it kept showing the dose that was just handled. Every dose state change
         * now calls this to redraw all placed widgets immediately.
         */
        fun refresh(context: Context) {
            try {
                val manager = AppWidgetManager.getInstance(context) ?: return
                val ids = manager.getAppWidgetIds(ComponentName(context, NextDoseWidgetProvider::class.java))
                if (ids == null || ids.isEmpty()) return
                for (id in ids) updateAppWidget(context, manager, id)
            } catch (_: Exception) {}
        }

        fun updateAppWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            CoroutineScope(Dispatchers.IO).launch { render(context, appWidgetManager, appWidgetId) }
        }

        private suspend fun render(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val views = RemoteViews(context.packageName, R.layout.next_dose_widget_layout)

            // Intent to open app directly into reminders screen
            val intent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("route", "reminders")
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)

            try {
                    val db = RemindersDatabase.getInstance(context)
                    val nextEvent = db.doseEventDao().getNextUpcomingEvent(System.currentTimeMillis()).firstOrNull()

                    // The widget is read on the home screen, so it has to speak the app's language,
                    // not the last language this process happened to format in.
                    // The stored value is AppLanguage.raw ("english"/"arabic"/"both"), never a
                    // two-letter tag: comparing it against "ar" was false for every Arabic user, which
                    // left the whole widget in English (review H-01). from() also maps a stale "both"
                    // to English rather than to a mixed widget.
                    val arabic = com.younes.ypharma.AppLanguage.from(
                        context.getSharedPreferences("yp_settings", android.content.Context.MODE_PRIVATE)
                            .getString("yp_language", null)
                    ) == com.younes.ypharma.AppLanguage.ARABIC
                    views.setTextViewText(R.id.widget_title,
                        if (arabic) "ypharma · الجرعة القادمة" else "ypharma · Next dose")

                    if (nextEvent != null) {
                        // Western digits in both languages (Moa, 10 Dec 2026); only the marker is
                        // localised, so the widget matches AppSettings.time in the app itself.
                        val at = Date(nextEvent.event.effectiveAt())
                        val timeStr = SimpleDateFormat("hh:mm", Locale.US).format(at) + " " +
                            SimpleDateFormat("a", if (arabic) Locale("ar", "EG") else Locale.US).format(at)
                        val drugText = nextEvent.plan.customName
                        val detailText = "${nextEvent.plan.doseAmount} ${nextEvent.plan.doseUnit}"

                        views.setTextViewText(R.id.widget_time, timeStr)
                        views.setTextViewText(R.id.widget_drug_name, drugText)
                        views.setTextViewText(R.id.widget_details, detailText)
                    } else {
                        views.setTextViewText(R.id.widget_time, "--:--")
                        views.setTextViewText(R.id.widget_drug_name, if (arabic) "لا توجد جرعات قادمة" else "No upcoming doses")
                        views.setTextViewText(R.id.widget_details, "ypharma")
                    }

                    appWidgetManager.updateAppWidget(appWidgetId, views)
            } catch (_: Exception) {}
        }
    }
}
