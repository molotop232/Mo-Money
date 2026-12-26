package com.example.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.app.RemoteInput
import com.example.data.MoMoneyCategories
import com.example.data.MoMoneyQuickRecordEngine
import com.example.data.MoMoneyRepository

class MoMoneyCompactWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val repo = MoMoneyRepository(context)
        val st = repo.load(repo.loadActiveUid())
        val views = MoMoneyWidgetBridge.buildCompactRemoteViews(context, st)
        appWidgetIds.forEach { appWidgetManager.updateAppWidget(it, views) }
    }
}

class MoMoneyWideWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val repo = MoMoneyRepository(context)
        val st = repo.load(repo.loadActiveUid())
        val views = MoMoneyWidgetBridge.buildWideRemoteViews(context, st)
        appWidgetIds.forEach { appWidgetManager.updateAppWidget(it, views) }
    }
}

/**
 * Processes inline RemoteInput replies ("− Gasto" / "+ Ingreso") directly inside the
 * Notification Bar without opening any window or the full native app.
 */
class MoMoneyQuickActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val repo = MoMoneyRepository(context)
        when (intent.action) {
            MoMoneyWidgetBridge.ACTION_HIDE_NOTIF -> {
                repo.saveNotifWidgetEnabled(false)
                MoMoneyWidgetBridge.cancelPersistentNotification(context)
            }
            MoMoneyWidgetBridge.ACTION_DIRECT_EXPENSE,
            MoMoneyWidgetBridge.ACTION_DIRECT_INCOME -> {
                val isExpense = intent.action == MoMoneyWidgetBridge.ACTION_DIRECT_EXPENSE
                val inputKey = if (isExpense) {
                    MoMoneyWidgetBridge.KEY_REMOTE_INPUT_EXPENSE
                } else {
                    MoMoneyWidgetBridge.KEY_REMOTE_INPUT_INCOME
                }
                val rawInput = RemoteInput.getResultsFromIntent(intent)
                    ?.getCharSequence(inputKey)
                    ?.toString()
                    .orEmpty()

                val current = repo.load(repo.loadActiveUid())
                MoMoneyCategories.syncCustom(current.customCategories)

                val parsed = MoMoneyQuickRecordEngine.parseDirectReplyInput(rawInput)
                if (parsed == null) {
                    Toast.makeText(
                        context,
                        "Escribe un monto válido (ej. 15 Café)",
                        Toast.LENGTH_SHORT
                    ).show()
                    MoMoneyWidgetBridge.showPersistentNotification(
                        context = context,
                        state = current,
                        publicOnLockScreen = repo.isNotifLockScreenPublic(),
                        feedbackLine = "Formato: escribe un monto (ej. 15 Café)"
                    )
                    return
                }

                val (amount, concept) = parsed
                val defaultCat = if (isExpense) {
                    val expKeys = MoMoneyCategories.expenseKeys(current.customCategories)
                    if (current.widgetCategory in expKeys) current.widgetCategory else "comida"
                } else {
                    val incKeys = MoMoneyCategories.incomeKeys(current.customCategories)
                    if (current.widgetCategory in incKeys) current.widgetCategory else "salario"
                }
                val defaultWalletLabel = if (current.debitWallet == "plin") "Plin" else "Yape"
                val rawMethod = current.widgetMethod.ifBlank { defaultWalletLabel }
                val defaultMethod = if (rawMethod == "Débito") {
                    "Débito •• ${current.debitLast4.ifBlank { "4821" }}"
                } else rawMethod
                val matchedCardId = if (
                    defaultMethod.startsWith("Crédito") ||
                    (defaultMethod.startsWith("Débito") && current.creditCards.any { it.cardType == "debit" && defaultMethod.contains(it.last4) })
                ) {
                    val idx = MoMoneyQuickRecordEngine.resolveCardIndex(
                        current.creditCards,
                        null,
                        defaultMethod,
                        current.activeCreditCardIdx
                    )
                    if (idx >= 0) current.creditCards[idx].id else null
                } else null

                val outcome = MoMoneyQuickRecordEngine.recordQuickEntryFromOutside(
                    context = context,
                    isExpense = isExpense,
                    displayAmount = amount,
                    categoryKey = defaultCat,
                    accountLabel = defaultMethod,
                    cardId = matchedCardId,
                    concept = concept,
                    sourceNote = "Registrado directo desde notificación"
                ) ?: return

                MoMoneyWidgetBridge.refreshAll(context, outcome.updatedState)
                val sign = if (isExpense) "−" else "+"
                val line = "✓ Guardado: $sign${outcome.symbol}${outcome.formattedAmount} · ${outcome.summaryLabel}"
                if (repo.isNotifWidgetEnabled()) {
                    MoMoneyWidgetBridge.showPersistentNotification(
                        context = context,
                        state = outcome.updatedState,
                        publicOnLockScreen = repo.isNotifLockScreenPublic(),
                        feedbackLine = line
                    )
                }
                Toast.makeText(context, line, Toast.LENGTH_SHORT).show()
            }
        }
    }
}
