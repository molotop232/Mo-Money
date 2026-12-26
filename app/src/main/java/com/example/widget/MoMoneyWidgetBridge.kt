package com.example.widget

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.app.StatusBarManager
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.TileService
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.RemoteInput
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.MoMoneyCalculations
import com.example.data.MoMoneyRepository
import com.example.data.MoMoneyState

/**
 * Shared engine for privacy-first Home/Lock Screen App Widgets (opening a floating
 * translucent popup instead of MainActivity) and persistent Notification Bar controls
 * with inline RemoteInput direct reply for recording Expense/Income without leaving the shade.
 */
object MoMoneyWidgetBridge {
    const val CHANNEL_ID_WIDGET = "momoney_quick_widget"
    const val NOTIFICATION_ID_WIDGET = 4041

    const val ACTION_DIRECT_EXPENSE = "com.aistudio.momoney.ACTION_DIRECT_EXPENSE"
    const val ACTION_DIRECT_INCOME = "com.aistudio.momoney.ACTION_DIRECT_INCOME"
    const val ACTION_HIDE_NOTIF = "com.aistudio.momoney.ACTION_HIDE_NOTIF"

    const val KEY_REMOTE_INPUT_EXPENSE = "key_remote_input_expense"
    const val KEY_REMOTE_INPUT_INCOME = "key_remote_input_income"

    const val EXTRA_OPEN_ROUTE = "extra_open_route"
    const val EXTRA_IS_EXPENSE = "extra_is_expense"

    const val ROUTE_OPEN_QUICK_WIDGET = "open_quick_widget"
    const val ROUTE_OPEN_QUICK_ADD = "open_quick_add"
    const val ROUTE_OPEN_EXPENSE = "open_expense"
    const val ROUTE_OPEN_INCOME = "open_income"

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun isPinSupported(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = context.getSystemService(AppWidgetManager::class.java)
            mgr?.isRequestPinAppWidgetSupported == true
        } else {
            false
        }
    }

    fun requestPinWidget(context: Context, wide: Boolean): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        val mgr = context.getSystemService(AppWidgetManager::class.java) ?: return false
        if (!mgr.isRequestPinAppWidgetSupported) return false
        val provider = ComponentName(
            context,
            if (wide) MoMoneyWideWidgetProvider::class.java else MoMoneyCompactWidgetProvider::class.java
        )
        return try {
            mgr.requestPinAppWidget(provider, null, null)
        } catch (_: Exception) {
            false
        }
    }

    fun isQuickTileRequestSupported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

    /**
     * Prompts the Android 13+ system panel to add Mo Money directly into the user's
     * top Quick Settings control panel ("Panel de control superior").
     */
    fun requestAddQuickSettingsTile(context: Context, onResultMessage: (String) -> Unit) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            onResultMessage("Desliza el panel superior → Editar (+) → agrega Mo Money")
            return
        }
        val statusBarManager = context.getSystemService(StatusBarManager::class.java)
        if (statusBarManager == null) {
            onResultMessage("Desliza el panel superior → Añadir un control → Mo Money")
            return
        }
        try {
            statusBarManager.requestAddTileService(
                ComponentName(context, MoMoneyQuickSettingsTileService::class.java),
                context.getString(R.string.qs_tile_label),
                Icon.createWithResource(context, R.drawable.ic_qs_momoney),
                ContextCompat.getMainExecutor(context)
            ) { resultCode ->
                val msg = when (resultCode) {
                    StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED ->
                        "¡Icono Mo Money añadido al panel superior!"
                    StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED ->
                        "Mo Money ya está en tu panel superior"
                    else ->
                        "También puedes añadirlo desde Panel superior → Editar → Añadir un control"
                }
                onResultMessage(msg)
            }
        } catch (_: Exception) {
            onResultMessage("Desliza el panel superior → Editar → Añadir un control → Mo Money")
        }
    }

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            val channel = NotificationChannel(
                CHANNEL_ID_WIDGET,
                context.getString(R.string.notif_channel_widget_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = context.getString(R.string.notif_channel_widget_desc)
                setShowBadge(false)
                enableLights(false)
                enableVibration(false)
                lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
            }
            manager.createNotificationChannel(channel)
        }
    }

    private fun resolveDisplayTags(context: Context, state: MoMoneyState?): Triple<String, String, String> {
        val resolved = state ?: MoMoneyRepository(context).let { it.load(it.loadActiveUid()) }
        val walletLabel = if (resolved.debitWallet == "plin") "Plin" else "Yape"
        val rawMethod = resolved.widgetMethod.ifBlank { walletLabel }
        val methodLabel = if (rawMethod == "Débito") {
            "Débito •• ${resolved.debitLast4.ifBlank { "4821" }}"
        } else {
            rawMethod
        }
        val sym = MoMoneyCalculations.currencySymbol(resolved)
        return Triple(walletLabel, methodLabel, sym)
    }

    fun refreshAll(context: Context, state: MoMoneyState? = null) {
        val repo = MoMoneyRepository(context)
        val resolvedState = state ?: repo.load(repo.loadActiveUid())
        updateAllAppWidgets(context, resolvedState)
        if (repo.isNotifWidgetEnabled() && hasNotificationPermission(context)) {
            showPersistentNotification(context, resolvedState, repo.isNotifLockScreenPublic())
        } else if (!repo.isNotifWidgetEnabled()) {
            cancelPersistentNotification(context)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            try {
                TileService.requestListeningState(
                    context,
                    ComponentName(context, MoMoneyQuickSettingsTileService::class.java)
                )
            } catch (_: Exception) {
                // Safe ignore on unsupported launchers/OS states
            }
        }
    }

    fun updateAllAppWidgets(context: Context, state: MoMoneyState) {
        val manager = AppWidgetManager.getInstance(context)
        val compactIds = manager.getAppWidgetIds(ComponentName(context, MoMoneyCompactWidgetProvider::class.java))
        val wideIds = manager.getAppWidgetIds(ComponentName(context, MoMoneyWideWidgetProvider::class.java))

        if (compactIds.isNotEmpty()) {
            val views = buildCompactRemoteViews(context, state)
            compactIds.forEach { manager.updateAppWidget(it, views) }
        }
        if (wideIds.isNotEmpty()) {
            val views = buildWideRemoteViews(context, state)
            wideIds.forEach { manager.updateAppWidget(it, views) }
        }
    }

    fun buildCompactRemoteViews(context: Context, state: MoMoneyState? = null): RemoteViews {
        val (_, methodLabel, sym) = resolveDisplayTags(context, state)
        return RemoteViews(context.packageName, R.layout.widget_compact_layout).apply {
            setTextViewText(R.id.widget_subtitle, "$methodLabel · $sym · Rápido")
            setOnClickPendingIntent(R.id.widget_root, openFloatingPopupPendingIntent(context, isExpense = true, reqCode = 101))
            setOnClickPendingIntent(R.id.widget_btn_expense, openFloatingPopupPendingIntent(context, isExpense = true, reqCode = 201))
            setOnClickPendingIntent(R.id.widget_btn_income, openFloatingPopupPendingIntent(context, isExpense = false, reqCode = 202))
        }
    }

    fun buildWideRemoteViews(context: Context, state: MoMoneyState? = null): RemoteViews {
        val (_, methodLabel, sym) = resolveDisplayTags(context, state)
        return RemoteViews(context.packageName, R.layout.widget_wide_layout).apply {
            setTextViewText(R.id.widget_title, "Mo Money · $methodLabel")
            setTextViewText(R.id.widget_subtitle, "$sym · Sin montos")
            setTextViewText(R.id.widget_btn_quick, "⚡ Rápido")
            setOnClickPendingIntent(R.id.widget_root, openFloatingPopupPendingIntent(context, isExpense = true, reqCode = 102))
            setOnClickPendingIntent(R.id.widget_btn_expense, openFloatingPopupPendingIntent(context, isExpense = true, reqCode = 203))
            setOnClickPendingIntent(R.id.widget_btn_income, openFloatingPopupPendingIntent(context, isExpense = false, reqCode = 204))
            setOnClickPendingIntent(R.id.widget_btn_quick, openFloatingPopupPendingIntent(context, isExpense = true, reqCode = 205))
        }
    }

    /**
     * Shows or updates the persistent notification bar widget with inline RemoteInput actions
     * for Expense and Income. Never exposes account balances.
     */
    fun showPersistentNotification(
        context: Context,
        state: MoMoneyState? = null,
        publicOnLockScreen: Boolean = true,
        feedbackLine: String? = null
    ): Boolean {
        if (!hasNotificationPermission(context)) return false
        ensureNotificationChannel(context)
        val (_, methodLabel, sym) = resolveDisplayTags(context, state)

        val visibility = if (publicOnLockScreen) {
            NotificationCompat.VISIBILITY_PUBLIC
        } else {
            NotificationCompat.VISIBILITY_PRIVATE
        }

        val expenseInput = RemoteInput.Builder(KEY_REMOTE_INPUT_EXPENSE)
            .setLabel("Monto ($sym) y nota (ej. 15 Café)")
            .setChoices(arrayOf("10 Café", "15 Pasaje", "25 Almuerzo"))
            .build()

        val incomeInput = RemoteInput.Builder(KEY_REMOTE_INPUT_INCOME)
            .setLabel("Monto ($sym) y nota (ej. 200 Bono)")
            .setChoices(arrayOf("50 Extra", "100 Venta", "500 Pago"))
            .build()

        val expenseAction = NotificationCompat.Action.Builder(
            R.drawable.ic_notif_momoney,
            "− Gasto",
            remoteInputBroadcastPendingIntent(context, ACTION_DIRECT_EXPENSE, 401)
        )
            .addRemoteInput(expenseInput)
            .setAllowGeneratedReplies(false)
            .build()

        val incomeAction = NotificationCompat.Action.Builder(
            R.drawable.ic_notif_momoney,
            "+ Ingreso",
            remoteInputBroadcastPendingIntent(context, ACTION_DIRECT_INCOME, 402)
        )
            .addRemoteInput(incomeInput)
            .setAllowGeneratedReplies(false)
            .build()

        val contentText = feedbackLine ?: "Por $methodLabel · Toca Gasto o Ingreso para registrar"

        val notification = NotificationCompat.Builder(context, CHANNEL_ID_WIDGET)
            .setSmallIcon(R.drawable.ic_notif_momoney)
            .setContentTitle("Mo Money · $methodLabel ($sym)")
            .setContentText(contentText)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setVisibility(visibility)
            .setContentIntent(openFloatingPopupPendingIntent(context, isExpense = true, reqCode = 301))
            .addAction(expenseAction)
            .addAction(incomeAction)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_WIDGET, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun cancelPersistentNotification(context: Context) {
        try {
            NotificationManagerCompat.from(context).cancel(NOTIFICATION_ID_WIDGET)
        } catch (_: Exception) {
            // Safe ignore
        }
    }

    fun countPlacedWidgets(context: Context): Int {
        val manager = AppWidgetManager.getInstance(context)
        val compact = manager.getAppWidgetIds(ComponentName(context, MoMoneyCompactWidgetProvider::class.java)).size
        val wide = manager.getAppWidgetIds(ComponentName(context, MoMoneyWideWidgetProvider::class.java)).size
        return compact + wide
    }

    /**
     * Launches only the lightweight translucent floating mini-window over the current screen,
     * never bringing up the full MainActivity.
     */
    private fun openFloatingPopupPendingIntent(context: Context, isExpense: Boolean, reqCode: Int): PendingIntent {
        val intent = Intent(context, QuickEntryPopupActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_IS_EXPENSE, isExpense)
            putExtra(EXTRA_OPEN_ROUTE, if (isExpense) ROUTE_OPEN_EXPENSE else ROUTE_OPEN_INCOME)
        }
        return PendingIntent.getActivity(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun remoteInputBroadcastPendingIntent(context: Context, actionName: String, reqCode: Int): PendingIntent {
        val intent = Intent(context, MoMoneyQuickActionReceiver::class.java).apply {
            action = actionName
        }
        val flags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        return PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            flags
        )
    }
}
