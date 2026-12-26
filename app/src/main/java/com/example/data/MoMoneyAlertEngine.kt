package com.example.data

import java.util.Calendar
import java.util.Locale
import kotlin.math.max
import kotlin.math.roundToInt

enum class AlertKind {
    LOAN_DUE,
    SUBSCRIPTION_DUE,
    RECURRING_DUE,
    BUDGET_LIMIT,
    CREDIT_CARD_DUE
}

enum class AlertSeverity(val sortOrder: Int) {
    CRITICAL(0),
    URGENT(1),
    WARNING(2)
}

data class SmartAlertItem(
    val key: String,
    val kind: AlertKind,
    val severity: AlertSeverity,
    val badge: String,
    val title: String,
    val subtitle: String,
    val amountLabel: String,
    val targetScreen: AppScreen,
    val daysRemaining: Int? = null
)

/**
 * Evaluates smart financial alerts:
 * - Loans due in 1–2 days (plus due today / overdue in-app awareness)
 * - Active subscriptions renewing in 1–2 days (plus due today)
 * - Monthly budget categories approaching or exceeding their configured limit
 */
object MoMoneyAlertEngine {

    fun currentTodayIso(): String {
        val cal = Calendar.getInstance()
        return String.format(
            Locale.US,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun evaluateAlerts(
        state: MoMoneyState,
        todayIso: String = currentTodayIso()
    ): List<SmartAlertItem> {
        val profile = state.userProfile
        val todayEpoch = MoMoneyCalculations.epochDayFromIso(todayIso)
            ?: MoMoneyCalculations.epochDayFromIso(MoMoneyCalculations.todayIso())
            ?: 0
        val showCents = profile.showCents
        val alerts = mutableListOf<SmartAlertItem>()

        // 1. Préstamos por vencer (1–2 días antes, vence hoy o vencidos recientes)
        if (profile.alertLoansDue) {
            state.loans.forEach { loan ->
                val remainingUsd = max(0.0, loan.amount - loan.paid)
                if (loan.settled || remainingUsd <= 0.01) return@forEach
                val dueEpoch = MoMoneyCalculations.epochDayFromIso(loan.dueDate) ?: return@forEach
                val diffDays = dueEpoch - todayEpoch
                if (diffDays <= 2) {
                    val (badge, severity) = when {
                        diffDays < -1 -> "Vencido hace ${-diffDays}d" to AlertSeverity.CRITICAL
                        diffDays == -1 -> "Venció ayer" to AlertSeverity.CRITICAL
                        diffDays == 0 -> "Vence hoy" to AlertSeverity.CRITICAL
                        diffDays == 1 -> "En 1 día" to AlertSeverity.URGENT
                        else -> "En 2 días" to AlertSeverity.WARNING
                    }
                    val dateLabel = MoMoneyCalculations.formatDateLabelEs(loan.dueDate)
                    val isBorrowed = loan.type == "borrowed"
                    val title = if (isBorrowed) {
                        "Pago de préstamo · ${loan.person}"
                    } else {
                        "Cobro de préstamo · ${loan.person}"
                    }
                    val subtitle = if (isBorrowed) {
                        when (diffDays) {
                            1 -> "Recuerda pagar mañana ($dateLabel)"
                            2 -> "Vence en 2 días ($dateLabel)"
                            0 -> "Tu cuota vence hoy ($dateLabel)"
                            else -> "Fecha límite pasada ($dateLabel)"
                        }
                    } else {
                        when (diffDays) {
                            1 -> "Cobro programado para mañana ($dateLabel)"
                            2 -> "Cobro en 2 días ($dateLabel)"
                            0 -> "Cobro programado para hoy ($dateLabel)"
                            else -> "Cobro pendiente desde $dateLabel"
                        }
                    }
                    alerts += SmartAlertItem(
                        key = "loan:${loan.id}:${loan.dueDate}:$diffDays",
                        kind = AlertKind.LOAN_DUE,
                        severity = severity,
                        badge = badge,
                        title = title,
                        subtitle = subtitle,
                        amountLabel = MoMoneyCalculations.formatMoney(state, remainingUsd, showCents = showCents),
                        targetScreen = AppScreen.LOANS,
                        daysRemaining = diffDays
                    )
                }
            }
        }

        // 2. Suscripciones activas próximas (1–2 días antes o vence hoy)
        if (profile.alertSubscriptionsDue) {
            state.subscriptions.forEach { sub ->
                if (!sub.active) return@forEach
                val nextIso = MoMoneyCalculations.nextBillingDateISO(sub, fromIso = todayIso)
                val nextYm = nextIso.take(7)
                if (MoMoneyCalculations.isSubscriptionBilledInMonth(state, sub, nextYm)) return@forEach
                val dueEpoch = MoMoneyCalculations.epochDayFromIso(nextIso) ?: return@forEach
                val diffDays = dueEpoch - todayEpoch
                if (diffDays in 0..2) {
                    val (badge, severity) = when (diffDays) {
                        0 -> "Hoy" to AlertSeverity.CRITICAL
                        1 -> "En 1 día" to AlertSeverity.URGENT
                        else -> "En 2 días" to AlertSeverity.WARNING
                    }
                    val dateLabel = MoMoneyCalculations.formatDateLabelEs(nextIso)
                    val subtitle = when (diffDays) {
                        0 -> "Cargo automático o recibo hoy ($dateLabel) · ${sub.account}"
                        1 -> "Se cobra mañana ($dateLabel) · ${sub.account}"
                        else -> "Próximo cobro en 2 días ($dateLabel) · ${sub.account}"
                    }
                    alerts += SmartAlertItem(
                        key = "sub:${sub.id}:$nextIso:$diffDays",
                        kind = AlertKind.SUBSCRIPTION_DUE,
                        severity = severity,
                        badge = badge,
                        title = "Suscripción · ${sub.name}",
                        subtitle = subtitle,
                        amountLabel = MoMoneyCalculations.formatMoney(state, sub.amount, showCents = showCents),
                        targetScreen = AppScreen.SUBSCRIPTIONS,
                        daysRemaining = diffDays
                    )
                }
            }
        }

        // 3. Presupuestos cerca del tope o superados
        if (profile.alertBudgetNearLimit) {
            val threshold = profile.budgetAlertThresholdPct.coerceIn(50, 99)
            val monthKey = todayIso.take(7)
            val stats = MoMoneyCalculations.getBudgetStats(state, yearMonth = monthKey, today = todayIso)
            stats.items.forEach { item ->
                if (item.limit <= 0.0 || item.pct < threshold.toDouble()) return@forEach
                val pctInt = item.pct.roundToInt()
                val spentLabel = MoMoneyCalculations.formatMoney(state, item.spent, showCents = showCents)
                val limitLabel = MoMoneyCalculations.formatMoney(state, item.limit, showCents = showCents)
                if (item.isOver) {
                    val overLabel = MoMoneyCalculations.formatMoney(state, -item.left, showCents = showCents)
                    alerts += SmartAlertItem(
                        key = "budget:${item.info.id}:over:$monthKey",
                        kind = AlertKind.BUDGET_LIMIT,
                        severity = AlertSeverity.CRITICAL,
                        badge = "Excedido · $pctInt%",
                        title = "Tope superado · ${item.info.label}",
                        subtitle = "Te pasaste por $overLabel ($spentLabel / $limitLabel)",
                        amountLabel = "$pctInt%",
                        targetScreen = AppScreen.BUDGETS,
                        daysRemaining = null
                    )
                } else {
                    val leftLabel = MoMoneyCalculations.formatMoney(state, item.left, showCents = showCents)
                    alerts += SmartAlertItem(
                        key = "budget:${item.info.id}:near_$threshold:$monthKey",
                        kind = AlertKind.BUDGET_LIMIT,
                        severity = if (pctInt >= 90) AlertSeverity.URGENT else AlertSeverity.WARNING,
                        badge = "Al $pctInt% del tope",
                        title = "Cerca del límite · ${item.info.label}",
                        subtitle = "Te quedan $leftLabel de $limitLabel",
                        amountLabel = "$pctInt%",
                        targetScreen = AppScreen.BUDGETS,
                        daysRemaining = null
                    )
                }
            }
        }

        // 4. Tarjetas de crédito por vencer (1–2 días antes o vence hoy)
        if (profile.alertCreditCardsDue) {
            state.creditCards.forEach { card ->
                if (card.frozen || card.balance <= 0.01) return@forEach
                val nextDueIso = MoMoneyCalculations.nextMonthlyDayIso(card.dueDay, fromIso = todayIso)
                val dueEpoch = MoMoneyCalculations.epochDayFromIso(nextDueIso) ?: return@forEach
                val diffDays = dueEpoch - todayEpoch
                if (diffDays in 0..2) {
                    val (badge, severity) = when (diffDays) {
                        0 -> "Vence hoy" to AlertSeverity.CRITICAL
                        1 -> "En 1 día" to AlertSeverity.URGENT
                        else -> "En 2 días" to AlertSeverity.WARNING
                    }
                    val dateLabel = MoMoneyCalculations.formatDateLabelEs(nextDueIso, today = todayIso)
                    val subtitle = when (diffDays) {
                        0 -> "Último día de pago para •• ${card.last4} ($dateLabel)"
                        1 -> "Pago de tarjeta •• ${card.last4} vence mañana ($dateLabel)"
                        else -> "Pago de tarjeta •• ${card.last4} en 2 días ($dateLabel)"
                    }
                    alerts += SmartAlertItem(
                        key = "card:${card.id}:$nextDueIso:$diffDays",
                        kind = AlertKind.CREDIT_CARD_DUE,
                        severity = severity,
                        badge = badge,
                        title = "Tarjeta · ${card.alias}",
                        subtitle = subtitle,
                        amountLabel = MoMoneyCalculations.formatMoney(state, card.balance, showCents = showCents),
                        targetScreen = AppScreen.CARDS,
                        daysRemaining = diffDays
                    )
                }
            }
        }

        // 5. Sueldos y pagos fijos pendientes o próximos (1–2 días antes, hoy o atrasados)
        if (profile.alertSubscriptionsDue && state.recurringRules.isNotEmpty()) {
            val monthKey = todayIso.take(7)
            val todayDay = todayIso.drop(8).take(2).toIntOrNull() ?: MoMoneyCalculations.currentDayOfMonth()
            val maxDayInMonth = MoMoneyCalculations.daysInYearMonth(monthKey)
            state.recurringRules.forEach { rule ->
                if (!rule.active || rule.lastAppliedMonth == monthKey) return@forEach
                val dueDay = rule.dayOfMonth.coerceIn(1, maxDayInMonth)
                val diffDays = dueDay - todayDay
                if (diffDays <= 2) {
                    val (badge, severity) = when {
                        diffDays < 0 -> "Pendiente hace ${-diffDays}d" to AlertSeverity.CRITICAL
                        diffDays == 0 -> "Hoy" to AlertSeverity.CRITICAL
                        diffDays == 1 -> "En 1 día" to AlertSeverity.URGENT
                        else -> "En 2 días" to AlertSeverity.WARNING
                    }
                    val kindLabel = if (rule.isIncome) "Ingreso fijo" else "Pago fijo"
                    val subtitle = when {
                        diffDays <= 0 -> "Confírmalo en Inicio con un toque · ${rule.account}"
                        diffDays == 1 -> "Programado para mañana (día $dueDay) · ${rule.account}"
                        else -> "Programado en 2 días (día $dueDay) · ${rule.account}"
                    }
                    alerts += SmartAlertItem(
                        key = "rec:${rule.id}:$monthKey:$diffDays",
                        kind = AlertKind.RECURRING_DUE,
                        severity = severity,
                        badge = badge,
                        title = "$kindLabel · ${rule.title}",
                        subtitle = subtitle,
                        amountLabel = "${if (rule.isIncome) "+" else "−"}${MoMoneyCalculations.formatMoney(state, rule.amount, showCents = showCents)}",
                        targetScreen = AppScreen.HOME,
                        daysRemaining = diffDays
                    )
                }
            }
        }

        return alerts.sortedWith(
            compareBy<SmartAlertItem> { it.severity.sortOrder }
                .thenBy { it.daysRemaining ?: 99 }
                .thenBy { it.title }
        )
    }
}
