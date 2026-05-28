package hu.bocskay.mamawidget

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import androidx.work.*
import java.util.concurrent.TimeUnit

class MamaWidget : AppWidgetProvider() {

    companion object {
        const val ACTION_SEND_LOVE = "hu.bocskay.mamawidget.SEND_LOVE"
        const val ACTION_REFRESH   = "hu.bocskay.mamawidget.REFRESH"
        const val PREFS            = "mama_widget_prefs"
        const val NOTIF_CHANNEL    = "mama_reply"
        const val NOTIF_ID         = 42

        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, MamaWidget::class.java))
            if (ids.isNotEmpty()) {
                updateWidgetViews(context, manager, ids)
            }
        }

        fun updateWidgetViews(
            context: Context,
            manager: AppWidgetManager,
            ids: IntArray
        ) {
            val prefs      = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val valasz     = prefs.getString("valasz_szoveg", null)
            val vanValasz  = prefs.getBoolean("van_valasz", false)
            val statusText = prefs.getString("status", "") ?: ""

            val views = RemoteViews(context.packageName, R.layout.widget_mama)

            // "Szeretlek" gomb PendingIntent
            val lovePi = PendingIntent.getBroadcast(
                context, 1,
                Intent(context, MamaWidget::class.java).apply { action = ACTION_SEND_LOVE },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.btn_send_love, lovePi)

            // Frissítés gomb PendingIntent
            val refreshPi = PendingIntent.getBroadcast(
                context, 2,
                Intent(context, MamaWidget::class.java).apply { action = ACTION_REFRESH },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.btn_refresh, refreshPi)

            // Anyuka visszajelzése
            if (vanValasz && !valasz.isNullOrEmpty()) {
                views.setTextViewText(R.id.tv_reply, "♥ $valasz")
                views.setViewVisibility(R.id.tv_reply, View.VISIBLE)
                views.setViewVisibility(R.id.tv_no_reply, View.GONE)
            } else {
                views.setViewVisibility(R.id.tv_reply, View.GONE)
                views.setViewVisibility(R.id.tv_no_reply, View.VISIBLE)
            }

            // Küldés státusz szöveg
            views.setTextViewText(R.id.tv_status, statusText)

            ids.forEach { manager.updateAppWidget(it, views) }
        }

        fun ensureNotifChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val ch = NotificationChannel(
                    NOTIF_CHANNEL,
                    "Anyuka visszajelzése",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Értesítés amikor anyukád visszajelez a kijelzőn"
                }
                context.getSystemService(NotificationManager::class.java)
                    .createNotificationChannel(ch)
            }
        }
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        updateWidgetViews(context, appWidgetManager, appWidgetIds)
        schedulePeriodicPoll(context)
        // Azonnali lekérdezés is
        WorkManager.getInstance(context).enqueue(
            OneTimeWorkRequestBuilder<StatusPollWorker>().build()
        )
    }

    override fun onEnabled(context: Context) {
        ensureNotifChannel(context)
        schedulePeriodicPoll(context)
    }

    override fun onDisabled(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork("mama_poll")
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_SEND_LOVE -> WorkManager.getInstance(context).enqueue(
                OneTimeWorkRequestBuilder<SendLoveWorker>().build()
            )
            ACTION_REFRESH -> WorkManager.getInstance(context).enqueue(
                OneTimeWorkRequestBuilder<StatusPollWorker>().build()
            )
        }
    }

    private fun schedulePeriodicPoll(context: Context) {
        val req = PeriodicWorkRequestBuilder<StatusPollWorker>(15, TimeUnit.MINUTES)
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            "mama_poll",
            ExistingPeriodicWorkPolicy.KEEP,
            req
        )
    }
}
