package hu.bocskay.mamawidget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class StatusPollWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            val prefs = applicationContext.getSharedPreferences(MamaWidget.PREFS, Context.MODE_PRIVATE)
            val backendUrl = prefs.getString("backend_url", BuildConfig.DEFAULT_BACKEND_URL)
                ?: BuildConfig.DEFAULT_BACKEND_URL

            val conn = URL("$backendUrl/status").openConnection() as HttpURLConnection
            conn.connectTimeout = 10_000
            conn.readTimeout    = 10_000
            val body = conn.inputStream.bufferedReader().readText()
            conn.disconnect()

            val json       = JSONObject(body)
            val vanValasz  = json.optBoolean("anyukaValasz", false)
            val valaszSzov = json.optString("anyukaValaszSzoveg", "")

            val voltValasz = prefs.getBoolean("van_valasz", false)
            val voltSzoveg = prefs.getString("valasz_szoveg", "")

            prefs.edit()
                .putBoolean("van_valasz", vanValasz)
                .putString("valasz_szoveg", valaszSzov)
                .putString("status", "")
                .apply()

            // Értesítés ha új visszajelzés érkezett
            if (vanValasz && valaszSzov.isNotEmpty() && (!voltValasz || voltSzoveg != valaszSzov)) {
                sendNotification(valaszSzov)
            }

            val manager = AppWidgetManager.getInstance(applicationContext)
            val ids = manager.getAppWidgetIds(
                ComponentName(applicationContext, MamaWidget::class.java)
            )
            MamaWidget.updateWidgetViews(applicationContext, manager, ids)

            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }

    private fun sendNotification(szoveg: String) {
        MamaWidget.ensureNotifChannel(applicationContext)

        val openIntent = Intent(applicationContext, ConfigActivity::class.java)
        val pi = PendingIntent.getActivity(
            applicationContext, 0, openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notif = NotificationCompat.Builder(applicationContext, MamaWidget.NOTIF_CHANNEL)
            .setSmallIcon(R.drawable.ic_heart)
            .setContentTitle("Anyukád visszajelzett! ♥")
            .setContentText(szoveg)
            .setStyle(NotificationCompat.BigTextStyle().bigText(szoveg))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()

        val nm = NotificationManagerCompat.from(applicationContext)
        if (nm.areNotificationsEnabled()) {
            @Suppress("MissingPermission")
            nm.notify(MamaWidget.NOTIF_ID, notif)
        }
    }
}
