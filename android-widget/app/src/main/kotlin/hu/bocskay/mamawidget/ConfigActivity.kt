package hu.bocskay.mamawidget

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager

class ConfigActivity : AppCompatActivity() {

    private var widgetId = AppWidgetManager.INVALID_APPWIDGET_ID

    private val notifPermLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* eredmény csendben kezelve */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        widgetId = intent.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        // Ha widgetként nyílt meg, alapértelmezetten RESULT_CANCELED
        // (ha a felhasználó visszanyom, nem kerül fel a widget)
        setResult(RESULT_CANCELED)

        // Android 13+ értesítési engedély kérése
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }

        setContentView(R.layout.activity_config)

        val prefs = getSharedPreferences(MamaWidget.PREFS, MODE_PRIVATE)

        val etUrl  = findViewById<EditText>(R.id.et_backend_url)
        val etNev  = findViewById<EditText>(R.id.et_sajat_nev)
        val btnSave = findViewById<Button>(R.id.btn_save)

        etUrl.setText(prefs.getString("backend_url", BuildConfig.DEFAULT_BACKEND_URL))
        etNev.setText(prefs.getString("sajat_nev", "A fiad"))

        btnSave.setOnClickListener {
            val url = etUrl.text.toString().trim().trimEnd('/')
            val nev = etNev.text.toString().trim().ifEmpty { "A fiad" }

            if (url.isEmpty() || url == "https://CHANGE_ME.railway.app") {
                Toast.makeText(this, "Add meg a backend URL-t!", Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }

            prefs.edit()
                .putString("backend_url", url)
                .putString("sajat_nev", nev)
                .apply()

            MamaWidget.ensureNotifChannel(this)

            // Azonnali státusz lekérdezés
            WorkManager.getInstance(this).enqueue(
                OneTimeWorkRequestBuilder<StatusPollWorker>().build()
            )

            Toast.makeText(this, "Beállítások mentve!", Toast.LENGTH_SHORT).show()

            if (widgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                // Widget configure flow: jelezzük sikerét és bezárjuk
                val resultIntent = Intent().apply {
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
                }
                setResult(RESULT_OK, resultIntent)
                finish()
            }
        }
    }
}
