package hu.bocskay.mamawidget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

class SendLoveWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val prefs = applicationContext.getSharedPreferences(MamaWidget.PREFS, Context.MODE_PRIVATE)
        val backendUrl = prefs.getString("backend_url", BuildConfig.DEFAULT_BACKEND_URL)
            ?: BuildConfig.DEFAULT_BACKEND_URL
        val sajatNev = prefs.getString("sajat_nev", "A fiad") ?: "A fiad"

        // Widget frissítése: "Küldés..."
        prefs.edit().putString("status", "Küldés...").apply()
        refreshWidget()

        return@withContext try {
            val conn = URL("$backendUrl/send-love").openConnection() as HttpURLConnection
            conn.requestMethod = "POST"
            conn.setRequestProperty("Content-Type", "application/json")
            conn.doOutput = true
            conn.connectTimeout = 10_000
            conn.readTimeout    = 10_000

            val bodyBytes = """{"kuldo":"$sajatNev"}""".toByteArray(Charsets.UTF_8)
            conn.outputStream.use { it.write(bodyBytes) }

            val code = conn.responseCode
            conn.disconnect()

            if (code == 200) {
                prefs.edit().putString("status", "✓ Elküldve!").apply()
                refreshWidget()
                Result.success()
            } else {
                prefs.edit().putString("status", "✗ Hiba ($code)").apply()
                refreshWidget()
                Result.retry()
            }
        } catch (e: Exception) {
            prefs.edit().putString("status", "✗ Hálózati hiba").apply()
            refreshWidget()
            Result.retry()
        }
    }

    private fun refreshWidget() {
        val manager = AppWidgetManager.getInstance(applicationContext)
        val ids = manager.getAppWidgetIds(
            ComponentName(applicationContext, MamaWidget::class.java)
        )
        MamaWidget.updateWidgetViews(applicationContext, manager, ids)
    }
}
