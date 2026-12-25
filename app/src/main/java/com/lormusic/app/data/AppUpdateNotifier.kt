package com.lormusic.app.data

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.lormusic.app.BuildConfig
import com.lormusic.app.MainActivity
import com.lormusic.app.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

object AppUpdateNotifier {
    const val EXTRA_OPEN_UPDATE = "com.lormusic.app.EXTRA_OPEN_UPDATE"
    private const val CHANNEL_ID = "lormusic_updates"
    private const val NOTIFICATION_ID = 19301
    private const val JOB_ID = 19302
    private const val PREFS_NAME = "update_notifications"
    private const val KEY_ENABLED = "enabled"
    private const val KEY_LAST_NOTIFIED = "last_notified_version"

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
            ComponentName(context, UpdateCheckJobService::class.java)
        )
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
            .setPeriodic(12L * 60L * 60L * 1000L)
            .build()
        runCatching { scheduler.schedule(info) }
    }

    fun cancel(context: Context) {
        val scheduler = context.getSystemService(JobScheduler::class.java) ?: return
        runCatching { scheduler.cancel(JOB_ID) }
    }

    fun notifyIfNew(context: Context, info: AppUpdateInfo) {
        if (!isEnabled(context)) return
        val p = prefs(context)
        if (p.getString(KEY_LAST_NOTIFIED, null) == info.versionName) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val lang = context.getSharedPreferences("lormusic_prefs", Context.MODE_PRIVATE)
            .getString("app_language", "ru") ?: "ru"

        val channelName = when (lang) {
            "ru" -> "Обновления LorMusic"
            "uk" -> "Оновлення LorMusic"
            "kk" -> "LorMusic жаңартулары"
            "de" -> "LorMusic-Updates"
            "pl" -> "Aktualizacje LorMusic"
            else -> "LorMusic Updates"
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(NotificationManager::class.java)
            if (nm != null && nm.getNotificationChannel(CHANNEL_ID) == null) {
                nm.createNotificationChannel(
                    NotificationChannel(CHANNEL_ID, channelName, NotificationManager.IMPORTANCE_DEFAULT)
                )
            }
        }

        val title = when (lang) {
            "ru" -> "Доступно обновление LorMusic v${info.versionName}"
            "uk" -> "Доступне оновлення LorMusic v${info.versionName}"
            "kk" -> "LorMusic v${info.versionName} жаңартуы қолжетімді"
            "de" -> "LorMusic v${info.versionName} verfügbar"
            "pl" -> "Dostępna aktualizacja LorMusic v${info.versionName}"
            else -> "LorMusic v${info.versionName} available"
        }
        val firstLine = info.changelog
            .lineSequence()
            .map { it.trim().trimStart('-', '*', '#', ' ') }
            .firstOrNull { it.isNotBlank() }
            ?: when (lang) {
                "ru" -> "Нажмите, чтобы посмотреть изменения и установить обновление."
                "uk" -> "Натисніть, щоб переглянути зміни та встановити оновлення."
                "kk" -> "Өзгерістерді көру және орнату үшін түртіңіз."
                "de" -> "Tippen, um Änderungen anzuzeigen und das Update zu installieren."
                "pl" -> "Dotknij, aby zobaczyć zmiany i zainstalować aktualizację."
                else -> "Tap to view changelog and install the update."
            }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_UPDATE, true)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_lormusic)
            .setContentTitle(title)
            .setContentText(firstLine)
            .setStyle(NotificationCompat.BigTextStyle().bigText(info.changelog.take(400)))
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
            p.edit().putString(KEY_LAST_NOTIFIED, info.versionName).apply()
        }
    }
}

class UpdateCheckJobService : JobService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var runningJob: Job? = null

    override fun onStartJob(params: JobParameters?): Boolean {
        if (!AppUpdateNotifier.isEnabled(applicationContext)) {
            jobFinished(params, false)
            return false
        }
        runningJob?.cancel()
        runningJob = scope.launch {
            try {
                val manager = UpdateManager(applicationContext)
                val state = manager.checkForUpdates(BuildConfig.VERSION_NAME, includeBeta = false)
                if (state is UpdateState.Available) {
                    AppUpdateNotifier.notifyIfNew(applicationContext, state.info)
                }
            } finally {
                jobFinished(params, false)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean {
        runningJob?.cancel()
        return true
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }
}
