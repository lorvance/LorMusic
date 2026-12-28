package com.lormusic.app.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobService
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.lormusic.app.MainActivity
import com.lormusic.app.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

object NewsUpdateNotifier {
    const val EXTRA_OPEN_NEWS = "com.lormusic.app.EXTRA_OPEN_NEWS"
    private const val CHANNEL_ID = "lormusic_news"
    private const val NOTIFICATION_ID = 19401
    private const val JOB_ID = 19402
    private const val PREFS_NAME = "news_notifications"
    private const val KEY_ENABLED = "enabled"
    private const val KEY_LAST_NEWS_ID = "last_notified_news_id"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_ENABLED, true)

    fun setEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_ENABLED, enabled).apply()
        if (enabled) schedule(context) else cancel(context)
    }

    fun schedule(context: Context) {
        if (!isEnabled(context)) return
        val scheduler = context.getSystemService(JobScheduler::class.java) ?: return
        if (scheduler.getPendingJob(JOB_ID) != null) return
        val info = JobInfo.Builder(
            JOB_ID,
            ComponentName(context, NewsCheckJobService::class.java)
        )
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
            .setPeriodic(30L * 60L * 1000L)
            .build()
        runCatching { scheduler.schedule(info) }
    }

    fun cancel(context: Context) {
        val scheduler = context.getSystemService(JobScheduler::class.java) ?: return
        runCatching { scheduler.cancel(JOB_ID) }
    }

    fun checkAndNotify(context: Context) {
        if (!isEnabled(context)) return
        val origin = LorAccountManager.serverOrigin().ifBlank { "https://lormusic.duckdns.org" }
        val latest = runCatching {
            val conn = (URL("$origin/news").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 10000
            }
            try {
                if (conn.responseCode != 200) return@runCatching null
                val body = conn.inputStream.bufferedReader().use { it.readText() }
                val arr = JSONObject(body).optJSONArray("items") ?: return@runCatching null
                if (arr.length() == 0) return@runCatching null
                val obj = arr.getJSONObject(0)
                val id = obj.optString("id")
                val title = obj.optString("title").ifBlank { com.lormusic.app.model.lText("Новая публикация LorMusic", "New LorMusic post", "Нова публікація LorMusic", "Neuer LorMusic-Beitrag", "Nowy post LorMusic") }
                val text = obj.optString("body").ifBlank { obj.optString("text") }
                if (id.isBlank()) null else Triple(id, title, text)
            } finally {
                conn.disconnect()
            }
        }.getOrNull() ?: return

        val (newsId, title, body) = latest
        val p = prefs(context)
        val last = p.getString(KEY_LAST_NEWS_ID, null)
        if (last == null) {
            // Seed baseline without spamming old news on first launch
            p.edit().putString(KEY_LAST_NEWS_ID, newsId).apply()
            return
        }
        if (last == newsId) return
        p.edit().putString(KEY_LAST_NEWS_ID, newsId).apply()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                return
            }
        }
        val nm = context.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && nm != null) {
            val ch = NotificationChannel(CHANNEL_ID, com.lormusic.app.model.lText("Новости LorMusic", "LorMusic News", "Новини LorMusic", "LorMusic-Neuigkeiten", "Aktualności LorMusic"), NotificationManager.IMPORTANCE_DEFAULT)
            nm.createNotificationChannel(ch)
        }
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_OPEN_NEWS, true)
        }
        val pi = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_lormusic)
            .setContentTitle(title)
            .setContentText(body.take(120).ifBlank { com.lormusic.app.model.lText("Откройте вкладку «Новости» в LorMusic", "Open the News tab in LorMusic", "Відкрийте вкладку «Новини» в LorMusic", "Öffne den Tab Neuigkeiten in LorMusic", "Otwórz kartę Aktualności w LorMusic") })
            .setStyle(NotificationCompat.BigTextStyle().bigText(body.take(300).ifBlank { title }))
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notif) }
    }
}

class NewsCheckJobService : JobService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var job: Job? = null

    override fun onStartJob(params: JobParameters?): Boolean {
        job = scope.launch {
            runCatching { NewsUpdateNotifier.checkAndNotify(applicationContext) }
            jobFinished(params, false)
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean {
        job?.cancel()
        return true
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
