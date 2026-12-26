package com.example.widget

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
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import com.example.data.AlertKind
import com.example.data.AlertSeverity
import com.example.data.AppScreen
import com.example.data.MoMoneyAlertEngine
import com.example.data.MoMoneyRepository
import com.example.data.MoMoneyState

/**
 * Dispatches real Android system notifications for smart alerts:
 * - Loans due in 1–2 days (or due today)
 * - Active subscriptions renewing in 1–2 days
 * - Budget categories approaching or exceeding their configured limit
 */
object MoMoneyAlertNotifier {
    const val CHANNEL_ID_ALERTS = "momoney_smart_alerts"
    private const val ALERT_GROUP_KEY = "momoney_smart_alerts_group"
    private const val ALERT_JOB_ID = 4201
    private const val CHECK_INTERVAL_MS = 6L * 60L * 60L * 1000L // Every 6 hours

    const val EXTRA_OPEN_SCREEN = "extra_open_screen"

    fun ensureAlertsChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            val channel = NotificationChannel(
                CHANNEL_ID_ALERTS,
                context.getString(R.string.notif_channel_alerts_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notif_channel_alerts_desc)
                setShowBadge(true)
                lockscreenVisibility = NotificationCompat.VISIBILITY_PRIVATE
            }
            manager.createNotificationChannel(channel)
        }
    }

    /**
     * Evaluates current state against smart alert rules and posts Android notifications
     * for any newly triggered alerts. Returns the number of notifications dispatched.
     */
    fun evaluateAndDispatchSystemAlerts(
        context: Context,
        state: MoMoneyState,
        forceResend: Boolean = false
    ): Int {
        val alerts = MoMoneyAlertEngine.evaluateAlerts(state)
        val repo = MoMoneyRepository(context)
        val activeKeys = alerts.map { it.key }.toSet()

        if (!MoMoneyWidgetBridge.hasNotificationPermission(context)) {
            repo.markAlertKeysDispatched(emptySet(), activeKeys = activeKeys)
            return 0
        }

        val alreadyDispatched = if (forceResend) emptySet() else repo.getDispatchedAlertKeys()
        val toSend = alerts.filter { it.key !in alreadyDispatched }.take(6)

        if (toSend.isEmpty()) {
            repo.markAlertKeysDispatched(emptySet(), activeKeys = activeKeys)
            return 0
        }

        ensureAlertsChannel(context)
        val manager = NotificationManagerCompat.from(context)
        var sentCount = 0

        toSend.forEach { alert ->
            val notifId = 4200 + (alert.key.hashCode() and 0x0FFF)
            val priority = when (alert.severity) {
                AlertSeverity.CRITICAL -> NotificationCompat.PRIORITY_HIGH
                AlertSeverity.URGENT, AlertSeverity.WARNING -> NotificationCompat.PRIORITY_DEFAULT
            }
            val categoryLabel = when (alert.kind) {
                AlertKind.LOAN_DUE -> "Préstamos"
                AlertKind.SUBSCRIPTION_DUE -> "Suscripciones"
                AlertKind.RECURRING_DUE -> "Pagos fijos"
                AlertKind.BUDGET_LIMIT -> "Presupuestos"
                AlertKind.CREDIT_CARD_DUE -> "Tarjetas"
            }
            val summaryBody = "${alert.badge} · ${alert.subtitle} (${alert.amountLabel})"
            val notification = NotificationCompat.Builder(context, CHANNEL_ID_ALERTS)
                .setSmallIcon(R.drawable.ic_notif_momoney)
                .setSubText(categoryLabel)
                .setContentTitle(alert.title)
                .setContentText("${alert.badge} · ${alert.subtitle}")
                .setStyle(NotificationCompat.BigTextStyle().bigText(summaryBody))
                .setPriority(priority)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .setAutoCancel(true)
                .setGroup(ALERT_GROUP_KEY)
                .setContentIntent(openScreenPendingIntent(context, alert.targetScreen, notifId))
                .build()

            try {
                manager.notify(notifId, notification)
                sentCount++
            } catch (_: SecurityException) {
                // Permission revoked mid-flight; ignore safely
            }
        }

        repo.markAlertKeysDispatched(
            newKeys = toSend.map { it.key }.toSet(),
            activeKeys = activeKeys
        )
        return sentCount
    }

    fun schedulePeriodicCheck(context: Context) {
        val scheduler = context.getSystemService(JobScheduler::class.java) ?: return
        if (scheduler.getPendingJob(ALERT_JOB_ID) != null) return
        val job = JobInfo.Builder(
            ALERT_JOB_ID,
            ComponentName(context, MoMoneyAlertCheckJobService::class.java)
        )
            .setPeriodic(CHECK_INTERVAL_MS)
            .setPersisted(false)
            .build()
        try {
            scheduler.schedule(job)
        } catch (_: Exception) {
            // Safe ignore on restricted OEM profiles
        }
    }

    private fun openScreenPendingIntent(
        context: Context,
        screen: AppScreen,
        reqCode: Int
    ): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_SCREEN, screen.name)
        }
        return PendingIntent.getActivity(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

class MoMoneyAlertCheckJobService : JobService() {
    override fun onStartJob(params: JobParameters?): Boolean {
        val repo = MoMoneyRepository(applicationContext)
        val uid = repo.loadActiveUid()
        if (!uid.isNullOrBlank()) {
            val state = repo.load(uid)
            MoMoneyAlertNotifier.evaluateAndDispatchSystemAlerts(applicationContext, state)
        }
        return false
    }

    override fun onStopJob(params: JobParameters?): Boolean = false
}
