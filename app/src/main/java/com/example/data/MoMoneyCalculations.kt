package com.example.data

import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import kotlin.math.roundToLong

data class BudgetItemStat(
    val info: CategoryInfo,
    val limit: Double,
    val spent: Double,
    val left: Double,
    val pct: Double,
    val isOver: Boolean
)

data class BudgetStats(
    val items: List<BudgetItemStat>,
    val totalLimit: Double,
    val totalSpent: Double,
    val totalRemaining: Double,
    val perDay: Double,
    val overItem: BudgetItemStat?,
    val donorItem: BudgetItemStat?,
    val moveAmount: Double
)

data class FlowStats(
    val salario: Double,
    val estudio: Double,
    val totalIn: Double,
    val outputs: Map<String, Double>,
    val totalExpenses: Double
)

data class LookAheadEvent(
    val idx: Int,
    val dateLabel: String,
    val name: String,
    val amount: Double,
    val icon: String,
    val after: Double
)

data class LookAheadPoint(
    val idx: Int,
    val label: String,
    val balance: Double,
    val events: List<LookAheadEvent>
)

data class CategoryMonthDelta(
    val info: CategoryInfo,
    val currentSpent: Double,
    val prevSpent: Double,
    val deltaAmount: Double,
    val deltaPct: Int?
)

data class MonthComparison(
    val currentYm: String,
    val prevYm: String,
    val currentIncome: Double,
    val prevIncome: Double,
    val incomeDeltaPct: Int?,
    val currentExpense: Double,
    val prevExpense: Double,
    val expenseDeltaPct: Int?,
    val currentNet: Double,
    val prevNet: Double,
    val netDelta: Double,
    val topCategoryDeltas: List<CategoryMonthDelta>
)

data class LookAheadData(
    val points: List<LookAheadPoint>,
    val events: List<LookAheadEvent>,
    val minVal: Double,
    val minIdx: Int,
    val minLabel: String,
    val avg: Double,
    val endBal: Double,
    val netFlow: Double,
    val savingsRate: Int,
    val cushionDays: Int
)

object MoMoneyCalculations {
    val MONTHS_ES = listOf(
        "Enero", "Febrero", "Marzo", "Abril", "Mayo", "Junio",
        "Julio", "Agosto", "Septiembre", "Octubre", "Noviembre", "Diciembre"
    )
    val MONTHS_SHORT_ES = listOf(
        "ene", "feb", "mar", "abr", "may", "jun",
        "jul", "ago", "sep", "oct", "nov", "dic"
    )

    fun currencyFactor(state: MoMoneyState): Double =
        if (state.currencyCode == CurrencyCode.PEN) state.exchangeRate else 1.0

    fun currencySymbol(state: MoMoneyState): String = state.currencyCode.symbol

    fun toDisplayAmount(state: MoMoneyState, usd: Double): Double = usd * currencyFactor(state)

    fun toBaseUSD(state: MoMoneyState, displayAmount: Double): Double =
        displayAmount / currencyFactor(state)

    fun formatMoney(state: MoMoneyState, usd: Double, showCents: Boolean = false): String {
        val value = usd * currencyFactor(state)
        val absVal = abs(value)
        val formatter = NumberFormat.getNumberInstance(Locale.US).apply {
            minimumFractionDigits = if (showCents) 2 else 0
            maximumFractionDigits = if (showCents) 2 else 0
        }
        val prefix = if (state.currencyCode == CurrencyCode.PEN) "S/ " else "$"
        val sign = if (value < -0.005) "−" else ""
        return "$sign$prefix${formatter.format(absVal)}"
    }

    fun formatUiMoney(state: MoMoneyState, usd: Double, showCents: Boolean = false): String {
        if (state.userProfile.discreetMode) {
            val prefix = if (state.currencyCode == CurrencyCode.PEN) "S/ " else "$"
            return "${prefix}••••"
        }
        return formatMoney(state, usd, showCents)
    }

    fun formatUiSignedMoney(state: MoMoneyState, usd: Double, showCents: Boolean = false): String {
        if (state.userProfile.discreetMode) {
            val prefix = if (state.currencyCode == CurrencyCode.PEN) "S/ " else "$"
            return "${prefix}••••"
        }
        val sign = if (usd > 0.005) "+" else ""
        return "$sign${formatMoney(state, usd, showCents)}"
    }

    fun formatDisplayPlain(state: MoMoneyState, displayValue: Double, showCents: Boolean = true): String {
        val formatter = NumberFormat.getNumberInstance(Locale.US).apply {
            minimumFractionDigits = if (showCents) 2 else 0
            maximumFractionDigits = if (showCents) 2 else 0
        }
        return "${currencySymbol(state)}${formatter.format(abs(displayValue))}"
    }

    fun formatCompactMoney(state: MoMoneyState, usd: Double): String {
        val value = usd * currencyFactor(state)
        val sign = if (value < 0) "-" else "+"
        val absVal = abs(value)
        return if (absVal >= 1000.0) {
            String.format(Locale.US, "%s%.1fk", sign, absVal / 1000.0)
        } else {
            "$sign${absVal.roundToInt()}"
        }
    }

    private val WEEKDAYS_ES = listOf("Domingo", "Lunes", "Martes", "Miércoles", "Jueves", "Viernes", "Sábado")

    fun currentYear(cal: Calendar = Calendar.getInstance()): Int = cal.get(Calendar.YEAR)

    fun currentMonth0(cal: Calendar = Calendar.getInstance()): Int = cal.get(Calendar.MONTH)

    fun currentDayOfMonth(cal: Calendar = Calendar.getInstance()): Int = cal.get(Calendar.DAY_OF_MONTH)

    fun todayIso(cal: Calendar = Calendar.getInstance()): String = String.format(
        Locale.US,
        "%04d-%02d-%02d",
        cal.get(Calendar.YEAR),
        cal.get(Calendar.MONTH) + 1,
        cal.get(Calendar.DAY_OF_MONTH)
    )

    fun currentYearMonth(cal: Calendar = Calendar.getInstance()): String = String.format(
        Locale.US,
        "%04d-%02d",
        cal.get(Calendar.YEAR),
        cal.get(Calendar.MONTH) + 1
    )

    fun daysLeftInMonth(
        year: Int = currentYear(),
        month0: Int = currentMonth0(),
        fromDay: Int = currentDayOfMonth()
    ): Int {
        val cal = Calendar.getInstance().apply { set(year, month0.coerceIn(0, 11), 1, 12, 0, 0) }
        val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        return (maxDay - fromDay + 1).coerceAtLeast(1)
    }

    fun daysInYearMonth(yearMonth: String): Int {
        val parts = yearMonth.split("-")
        val y = parts.getOrNull(0)?.toIntOrNull() ?: currentYear()
        val m0 = ((parts.getOrNull(1)?.toIntOrNull() ?: (currentMonth0() + 1)) - 1).coerceIn(0, 11)
        val cal = Calendar.getInstance().apply { set(y, m0, 1, 12, 0, 0) }
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    fun shiftYearMonth(yearMonth: String, deltaMonths: Int): String {
        val parts = yearMonth.split("-")
        var y = parts.getOrNull(0)?.toIntOrNull() ?: currentYear()
        var m0 = ((parts.getOrNull(1)?.toIntOrNull() ?: (currentMonth0() + 1)) - 1).coerceIn(0, 11)
        m0 += deltaMonths
        while (m0 < 0) {
            m0 += 12
            y--
        }
        while (m0 > 11) {
            m0 -= 12
            y++
        }
        return String.format(Locale.US, "%04d-%02d", y, m0 + 1)
    }

    fun monthLabelEs(yearMonth: String): String {
        val parts = yearMonth.split("-")
        val y = parts.getOrNull(0)?.toIntOrNull() ?: currentYear()
        val m0 = ((parts.getOrNull(1)?.toIntOrNull() ?: (currentMonth0() + 1)) - 1).coerceIn(0, 11)
        return "${MONTHS_ES[m0]} $y"
    }

    fun monthShortLabelEs(yearMonth: String): String {
        val parts = yearMonth.split("-")
        val m0 = ((parts.getOrNull(1)?.toIntOrNull() ?: (currentMonth0() + 1)) - 1).coerceIn(0, 11)
        return MONTHS_ES[m0]
    }

    fun currentHeaderDateLabel(cal: Calendar = Calendar.getInstance()): String {
        val dow = WEEKDAYS_ES.getOrElse(cal.get(Calendar.DAY_OF_WEEK) - 1) { "" }
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val mName = MONTHS_SHORT_ES.getOrElse(cal.get(Calendar.MONTH)) { "" }
            .replaceFirstChar { it.titlecase(Locale.ROOT) }
        return "$dow, $day $mName"
    }

    fun addDaysIso(baseIso: String, deltaDays: Int): String {
        val ms = isoToUtcMillis(baseIso) ?: return baseIso
        val cal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = ms
            add(Calendar.DAY_OF_YEAR, deltaDays)
        }
        return utcMillisToIso(cal.timeInMillis)
    }

    fun formatDateLabelEs(iso: String, today: String = todayIso()): String {
        if (iso.isBlank()) return ""
        val yesterday = addDaysIso(today, -1)
        val parts = iso.split("-")
        if (parts.size != 3) return iso
        val month = parts[1].toIntOrNull() ?: return iso
        val day = parts[2].toIntOrNull() ?: return iso
        val mName = MONTHS_SHORT_ES.getOrElse(month - 1) { "" }
        if (iso == today) return "Hoy, $day $mName"
        if (iso == yesterday) return "Ayer, $day $mName"
        return "$day $mName"
    }

    fun formatFullDateEs(iso: String): String {
        val parts = iso.split("-")
        if (parts.size != 3) return iso
        val year = parts[0].toIntOrNull() ?: return iso
        val month = parts[1].toIntOrNull() ?: return iso
        val day = parts[2].toIntOrNull() ?: return iso
        val cal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(year, month - 1, day, 12, 0, 0)
        }
        val dow = WEEKDAYS_ES.getOrElse(cal.get(Calendar.DAY_OF_WEEK) - 1) { "" }
        val mName = MONTHS_SHORT_ES.getOrElse(month - 1) { "" }
        return "$dow, $day $mName $year"
    }

    fun isoToUtcMillis(iso: String): Long? {
        val parts = iso.split("-")
        if (parts.size != 3) return null
        val y = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        val d = parts[2].toIntOrNull() ?: return null
        return Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(y, m - 1, d, 12, 0, 0)
        }.timeInMillis
    }

    fun utcMillisToIso(millis: Long): String {
        val cal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = millis
        }
        return String.format(
            Locale.US,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun epochDayFromIso(iso: String): Int? {
        if (iso.length < 10) return null
        val y = iso.substring(0, 4).toIntOrNull() ?: return null
        val m = iso.substring(5, 7).toIntOrNull() ?: return null
        val d = iso.substring(8, 10).toIntOrNull() ?: return null
        // Howard Hinnant's branch-free Gregorian days-from-civil algorithm (zero heap allocations)
        val yy = if (m <= 2) y - 1 else y
        val era = if (yy >= 0) yy / 400 else (yy - 399) / 400
        val yoe = yy - era * 400
        val mp = m + if (m > 2) -3 else 9
        val doy = (153 * mp + 2) / 5 + d - 1
        val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
        return era * 146097 + doe - 719468
    }

    fun todayEpochDay(today: String = todayIso()): Int = epochDayFromIso(today) ?: 0

    fun daysUntilFromToday(dueISO: String, today: String = todayIso()): Int? {
        val dueDay = epochDayFromIso(dueISO) ?: return null
        val todayDay = epochDayFromIso(today) ?: return null
        return dueDay - todayDay
    }

    /**
     * Returns (label, isOverdue) relative to today's real date.
     */
    fun loanDueStatus(loan: LoanItem, today: String = todayIso()): Pair<String, Boolean> {
        if (loan.settled) return "Pagado" to false
        val diff = daysUntilFromToday(loan.dueDate, today) ?: return formatDateLabelEs(loan.dueDate, today) to false
        return when {
            diff < -1 -> "Vencido hace ${-diff}d" to true
            diff == -1 -> "Venció ayer" to true
            diff == 0 -> "Vence hoy" to false
            diff == 1 -> "Vence mañana" to false
            else -> "En $diff días" to false
        }
    }

    /**
     * Computes the next due/cutoff ISO date for a monthly day-of-month (1..31) starting from [fromIso].
     */
    fun nextMonthlyDayIso(dayOfMonth: Int, fromIso: String = todayIso()): String {
        val parts = fromIso.split("-")
        val startY = parts.getOrNull(0)?.toIntOrNull() ?: currentYear()
        val startM0 = ((parts.getOrNull(1)?.toIntOrNull() ?: (currentMonth0() + 1)) - 1).coerceIn(0, 11)
        val fromDay = epochDayFromIso(fromIso) ?: todayEpochDay(fromIso)
        val cal = Calendar.getInstance()
        for (offset in 0..2) {
            var m0 = startM0 + offset
            var y = startY
            while (m0 > 11) {
                m0 -= 12
                y++
            }
            cal.set(y, m0, 1, 12, 0, 0)
            val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
            val d = dayOfMonth.coerceIn(1, maxDay)
            val iso = String.format(Locale.US, "%04d-%02d-%02d", y, m0 + 1, d)
            val isoEpoch = epochDayFromIso(iso) ?: continue
            if (isoEpoch >= fromDay) return iso
        }
        return fromIso
    }

    fun initialsOf(name: String): String {
        val initials = name.trim().split(Regex("\\s+"))
            .filter { it.isNotEmpty() }
            .take(2)
            .map { it.first().uppercaseChar() }
            .joinToString("")
        return initials.ifEmpty { "?" }
    }

    fun totalWorth(state: MoMoneyState): Double =
        state.accounts.everyday +
            state.accounts.savings +
            state.accounts.invested +
            state.accounts.customSavingsFunds.sumOf { it.amount }

    fun monthNetDelta(state: MoMoneyState, yearMonth: String = currentYearMonth()): Double {
        val monthTxs = state.transactions.filter { it.dateISO.startsWith(yearMonth) && it.resolvedType() != "transfer" }
        val income = monthTxs.filter { it.amount > 0 }.sumOf { it.amount }
        val billedExpense = monthTxs.filter { it.amount < 0 }.sumOf { abs(it.amount) }
        val y = yearMonth.take(4).toIntOrNull() ?: currentYear()
        val m0 = ((yearMonth.drop(5).take(2).toIntOrNull() ?: (currentMonth0() + 1)) - 1).coerceIn(0, 11)
        val pendingSubs = pendingSubscriptionsForMonth(state, y, m0).sumOf { it.amount }
        return income - billedExpense - pendingSubs
    }

    fun isSubscriptionBilledInMonth(state: MoMoneyState, sub: SubscriptionItem, yearMonth: String): Boolean {
        if (sub.paidMonths.contains(yearMonth)) return true
        return state.transactions.any { it.subscriptionId == sub.id && it.dateISO.startsWith(yearMonth) }
    }

    fun pendingSubscriptionsForMonth(
        state: MoMoneyState,
        year: Int = currentYear(),
        month0: Int = currentMonth0()
    ): List<SubscriptionItem> {
        val ym = String.format(Locale.US, "%04d-%02d", year, month0 + 1)
        return state.subscriptions.filter { sub ->
            if (!sub.active) return@filter false
            val dueThisMonth = if (sub.billingCycle == "yearly") (sub.billingMonth - 1) == month0 else true
            dueThisMonth && !isSubscriptionBilledInMonth(state, sub, ym)
        }
    }

    fun nextBillingDateISO(sub: SubscriptionItem, fromIso: String = todayIso()): String {
        val parts = fromIso.split("-")
        val startY = parts.getOrNull(0)?.toIntOrNull() ?: currentYear()
        val startM0 = ((parts.getOrNull(1)?.toIntOrNull() ?: (currentMonth0() + 1)) - 1).coerceIn(0, 11)
        val fromDay = epochDayFromIso(fromIso) ?: todayEpochDay(fromIso)
        val cal = Calendar.getInstance()
        for (offset in 0..13) {
            var m0 = startM0 + offset
            var y = startY
            while (m0 > 11) {
                m0 -= 12
                y++
            }
            val dueInMonth = if (sub.billingCycle == "yearly") (sub.billingMonth - 1) == m0 else true
            if (!dueInMonth) continue
            cal.set(y, m0, 1, 12, 0, 0)
            val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
            val day = sub.billingDay.coerceIn(1, maxDay)
            val iso = String.format(Locale.US, "%04d-%02d-%02d", y, m0 + 1, day)
            val ym = String.format(Locale.US, "%04d-%02d", y, m0 + 1)
            val isoDay = epochDayFromIso(iso) ?: continue
            if (isoDay >= fromDay && !sub.paidMonths.contains(ym)) {
                return iso
            }
        }
        val fallbackDay = sub.billingDay.coerceIn(1, 28)
        return String.format(Locale.US, "%04d-%02d-%02d", startY, startM0 + 1, fallbackDay)
    }

    fun getSpentByCategory(
        state: MoMoneyState,
        period: String = "month",
        yearMonth: String = currentYearMonth(),
        today: String = todayIso()
    ): Map<String, Double> {
        val map = LinkedHashMap<String, Double>()
        MoMoneyCategories.expenseKeys(state.customCategories).forEach { map[it] = 0.0 }
        val weekStart = addDaysIso(today, -6)
        state.transactions.forEach { tx ->
            if (tx.amount < 0 && tx.resolvedType() != "transfer" && map.containsKey(tx.cat)) {
                val isWeek = tx.dateISO in weekStart..today
                val isMonth = tx.dateISO.startsWith(yearMonth)
                if ((period == "month" && isMonth) || (period == "week" && isWeek)) {
                    map[tx.cat] = (map[tx.cat] ?: 0.0) + abs(tx.amount)
                }
            }
        }
        // Include active unbilled subscriptions in "suscripciones" without double-counting
        val y = yearMonth.take(4).toIntOrNull() ?: currentYear()
        val m0 = ((yearMonth.drop(5).take(2).toIntOrNull() ?: (currentMonth0() + 1)) - 1).coerceIn(0, 11)
        val pendingSubs = pendingSubscriptionsForMonth(state, y, m0)
        val pendingTotal = if (period == "month") {
            pendingSubs.sumOf { it.amount }
        } else {
            val cal = Calendar.getInstance().apply { set(y, m0, 1, 12, 0, 0) }
            val maxD = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
            pendingSubs.filter { sub ->
                val iso = String.format(Locale.US, "%04d-%02d-%02d", y, m0 + 1, sub.billingDay.coerceIn(1, maxD))
                iso in weekStart..today
            }.sumOf { it.amount }
        }
        if (pendingTotal > 0.0) {
            map["suscripciones"] = (map["suscripciones"] ?: 0.0) + pendingTotal
        }
        return map
    }

    fun pendingRecurringRules(state: MoMoneyState, today: String = todayIso()): List<RecurringRule> {
        val currentYm = today.take(7)
        val todayDay = today.drop(8).take(2).toIntOrNull() ?: currentDayOfMonth()
        return state.recurringRules.filter { rule ->
            rule.active && rule.lastAppliedMonth != currentYm && rule.dayOfMonth <= todayDay
        }.sortedBy { it.dayOfMonth }
    }

    fun accountSplitLabel(state: MoMoneyState, key: String): String? {
        if (!state.accounts.splitByCurrency || state.userProfile.discreetMode) return null
        val (pen, usd) = when (key) {
            "everyday" -> state.accounts.everydayPen to state.accounts.everydayUsd
            "savings" -> state.accounts.savingsPen to state.accounts.savingsUsd
            "invested" -> state.accounts.investedPen to state.accounts.investedUsd
            else -> return null
        }
        if (pen <= 0.0 && usd <= 0.0) return null
        val nf = NumberFormat.getNumberInstance(Locale.US).apply {
            minimumFractionDigits = 0
            maximumFractionDigits = 0
        }
        return "S/${nf.format(pen)} · $${nf.format(usd)}"
    }

    fun getBudgetStats(
        state: MoMoneyState,
        yearMonth: String = currentYearMonth(),
        today: String = todayIso()
    ): BudgetStats {
        val spentMap = getSpentByCategory(state, "month", yearMonth = yearMonth, today = today)
        var totalRemaining = 0.0
        var totalLimit = 0.0
        var totalSpent = 0.0

        val items = MoMoneyCategories.expenseKeys(state.customCategories).map { key ->
            val info = MoMoneyCategories.get(key)
            val limit = state.budgetLimits[key] ?: 0.0
            val spent = spentMap[key] ?: 0.0
            val left = limit - spent
            totalLimit += limit
            totalSpent += spent
            totalRemaining += left
            BudgetItemStat(
                info = info,
                limit = limit,
                spent = spent,
                left = left,
                pct = if (limit > 0) (spent / limit) * 100.0 else 0.0,
                isOver = left < 0.0
            )
        }

        val currentYm = today.take(7)
        val divisorDays = if (yearMonth == currentYm) {
            val todayY = today.take(4).toIntOrNull() ?: currentYear()
            val todayM0 = ((today.drop(5).take(2).toIntOrNull() ?: (currentMonth0() + 1)) - 1).coerceIn(0, 11)
            val todayDay = today.drop(8).take(2).toIntOrNull() ?: currentDayOfMonth()
            daysLeftInMonth(todayY, todayM0, todayDay)
        } else {
            daysInYearMonth(yearMonth)
        }
        val perDay = max(0.0, (totalRemaining / divisorDays.coerceAtLeast(1)).roundToLong().toDouble())
        val overItem = items.firstOrNull { it.isOver }
        val donorItem = if (overItem != null) {
            items.filter { !it.isOver && it.left >= abs(overItem.left) + 1.0 }
                .maxByOrNull { it.left }
        } else null
        val moveAmount = if (overItem != null) {
            kotlin.math.ceil(abs(overItem.left) / 5.0) * 5.0
        } else 0.0

        return BudgetStats(
            items = items,
            totalLimit = totalLimit,
            totalSpent = totalSpent,
            totalRemaining = totalRemaining,
            perDay = perDay,
            overItem = overItem,
            donorItem = donorItem,
            moveAmount = moveAmount
        )
    }

    fun getFlowStats(
        state: MoMoneyState,
        yearMonth: String = currentYearMonth(),
        today: String = todayIso()
    ): FlowStats {
        val spent = getSpentByCategory(state, "month", yearMonth = yearMonth, today = today)
        val incomeTxs = state.transactions.filter {
            it.amount > 0 && it.resolvedType() != "transfer" && it.dateISO.startsWith(yearMonth)
        }
        val salario = incomeTxs.filter { it.cat == "salario" }.sumOf { it.amount }
        val estudio = incomeTxs.filter { it.cat != "salario" }.sumOf { it.amount }
        val totalIn = salario + estudio
        val ahorro = state.sankeyAllocations.ahorro
        val invested = state.sankeyAllocations.invested
        val expenseKeys = MoMoneyCategories.expenseKeys(state.customCategories)
        val totalExpenses = expenseKeys.sumOf { spent[it] ?: 0.0 }
        val disponible = max(0.0, totalIn - totalExpenses - ahorro - invested)

        val outputs = LinkedHashMap<String, Double>()
        expenseKeys.forEach { outputs[it] = spent[it] ?: 0.0 }
        outputs["ahorro"] = ahorro
        outputs["invested"] = invested
        outputs["disponible"] = disponible

        return FlowStats(
            salario = salario,
            estudio = estudio,
            totalIn = totalIn,
            outputs = outputs,
            totalExpenses = totalExpenses
        )
    }

    private fun isGymSubscription(sub: SubscriptionItem): Boolean {
        val lower = sub.name.lowercase(Locale.ROOT)
        return sub.providerKey == "gym" || lower.contains("gym") || lower.contains("gimnasio")
    }

    private fun subscriptionEventIcon(sub: SubscriptionItem): String = when (sub.category) {
        "servicios" -> "receipt"
        "internet" -> "cloud"
        "telefonia" -> "receipt"
        "musica" -> "repeat"
        "streaming" -> "repeat"
        else -> if (isGymSubscription(sub)) "dumbbell" else "repeat"
    }

    fun buildLookAheadData(state: MoMoneyState, startIso: String = todayIso()): LookAheadData {
        val horizon = state.aheadHorizon
        val base = state.accounts.everyday
        val dailySaveBonus = if (state.whatIf.tenLessDay) 10.0 else 0.0

        // Derive recurring cashflow baselines from the active month, falling back to latest active month
        val startYm = startIso.take(7)
        val nonTransferTxs = state.transactions.filter { it.resolvedType() != "transfer" }
        val currentMonthTxs = nonTransferTxs.filter { it.dateISO.startsWith(startYm) }
        val baselineTxs = if (currentMonthTxs.isNotEmpty()) {
            currentMonthTxs
        } else {
            val latestYm = nonTransferTxs.maxOfOrNull { it.dateISO.take(7) } ?: startYm
            nonTransferTxs.filter { it.dateISO.startsWith(latestYm) }
        }
        val monthlySalary = baselineTxs.filter { it.amount > 0 && it.cat == "salario" }.sumOf { it.amount }
        val monthlyExtra = baselineTxs.filter { it.amount > 0 && it.cat == "estudio" }.sumOf { it.amount }
        val monthlyHousing = baselineTxs.filter { it.amount < 0 && it.cat == "hogar" && !it.isSubscription }.sumOf { abs(it.amount) }
        val variableSpendTotal = baselineTxs.filter {
            it.amount < 0 && !it.isSubscription && it.cat != "hogar" && it.cat != "suscripciones" && it.cat != "prestamo"
        }.sumOf { abs(it.amount) }
        val baselineDays = if (currentMonthTxs.isNotEmpty()) {
            (startIso.drop(8).take(2).toIntOrNull() ?: currentDayOfMonth()).coerceIn(1, 31).toDouble()
        } else {
            28.0
        }
        val dailyVariable = (variableSpendTotal / baselineDays).coerceIn(0.0, 250.0)
        val effectiveDailyBurn = max(0.0, dailyVariable - dailySaveBonus)

        // Active subscriptions & unsettled loans indexed for O(1) day checks
        val activeSubs = state.subscriptions.filter { it.active }
        val unpaidLoansByIso = state.loans.filter { !it.settled && (it.amount - it.paid) > 0.01 }
            .groupBy { it.dueDate }

        val startParts = startIso.split("-")
        val sY = startParts.getOrNull(0)?.toIntOrNull() ?: currentYear()
        val sM0 = ((startParts.getOrNull(1)?.toIntOrNull() ?: (currentMonth0() + 1)) - 1).coerceIn(0, 11)
        val sD = (startParts.getOrNull(2)?.toIntOrNull() ?: currentDayOfMonth()).coerceIn(1, 31)
        val cal = Calendar.getInstance().apply {
            set(sY, sM0, sD, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }

        val points = ArrayList<LookAheadPoint>(horizon + 1)
        val allEvents = mutableListOf<LookAheadEvent>()
        var balance = base
        var minVal = balance
        var minIdx = 0

        for (i in 0..horizon) {
            if (i > 0) cal.add(Calendar.DAY_OF_YEAR, 1)
            val year = cal.get(Calendar.YEAR)
            val month = cal.get(Calendar.MONTH)
            val day = cal.get(Calendar.DAY_OF_MONTH)
            val maxDayInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
            val iso = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, day)
            val ym = String.format(Locale.US, "%04d-%02d", year, month + 1)
            val label = "$day ${MONTHS_SHORT_ES[month]}"
            val rawDayEvents = mutableListOf<Triple<String, Double, String>>()

            if (i > 0) {
                balance -= effectiveDailyBurn

                // Recurring housing derived from current Hogar expenses
                if (day == 1 && monthlyHousing > 0.0) {
                    balance -= monthlyHousing
                    rawDayEvents.add(Triple("Hogar / Alquiler", -monthlyHousing, "home"))
                }

                // Recurring salary derived from current Salario inflows (bi-weekly split)
                if ((day == 5 || day == 25) && monthlySalary > 0.0) {
                    val halfSalary = monthlySalary / 2.0
                    balance += halfSalary
                    val lbl = if (day == 5) "Salario (quincena)" else "Salario (cierre)"
                    rawDayEvents.add(Triple(lbl, halfSalary, "wallet"))
                }

                // Extra / Freelance income derived from current Estudio inflows
                if (day == 15 && monthlyExtra > 0.0 && !state.whatIf.noStudioWork) {
                    balance += monthlyExtra
                    rawDayEvents.add(Triple("Estudio / Extra", monthlyExtra, "briefcase"))
                }

                // Dynamic recurring projection for EVERY active subscription
                activeSubs.forEach { sub ->
                    if (state.whatIf.stopGym && isGymSubscription(sub)) return@forEach
                    val dueThisMonth = if (sub.billingCycle == "yearly") (sub.billingMonth - 1) == month else true
                    if (!dueThisMonth) return@forEach
                    val clampedDueDay = sub.billingDay.coerceIn(1, maxDayInMonth)
                    if (clampedDueDay == day && !isSubscriptionBilledInMonth(state, sub, ym)) {
                        balance -= sub.amount
                        rawDayEvents.add(Triple(sub.name, -sub.amount, subscriptionEventIcon(sub)))
                    }
                }

                // Unpaid loans maturing on this date
                unpaidLoansByIso[iso]?.forEach { loan ->
                    val rem = max(0.0, loan.amount - loan.paid)
                    val delta = if (loan.type == "lent") rem else -rem
                    val lbl = if (loan.type == "lent") "Cobro: ${loan.person}" else "Pago préstamo: ${loan.person}"
                    balance += delta
                    rawDayEvents.add(Triple(lbl, delta, "handshake"))
                }

                // Optional What-If scenario toggle for planned March flights
                if (state.whatIf.flightsMarch && month == Calendar.MARCH && day == 10) {
                    balance -= 680.0
                    rawDayEvents.add(Triple("Vuelos en marzo", -680.0, "plane"))
                }
            }

            val roundedVal = balance.roundToLong().toDouble()
            val mapped = rawDayEvents.map { (name, amt, icon) ->
                LookAheadEvent(i, label, name, amt, icon, roundedVal)
            }
            points.add(LookAheadPoint(i, label, roundedVal, mapped))
            allEvents.addAll(mapped)
            if (roundedVal < minVal) {
                minVal = roundedVal
                minIdx = i
            }
        }

        val avg = if (points.isNotEmpty()) points.map { it.balance }.average().roundToLong().toDouble() else 0.0
        val endBal = points.lastOrNull()?.balance ?: base
        val netFlow = endBal - base
        val totalIncome = allEvents.filter { it.amount > 0 }.sumOf { it.amount }
        val savingsRate = if (totalIncome > 0) max(0, ((netFlow / totalIncome) * 100.0).roundToInt()) else 0
        val monthlySubsTotal = activeSubs
            .filter { !(state.whatIf.stopGym && isGymSubscription(it)) }
            .sumOf { if (it.billingCycle == "yearly") it.amount / 12.0 else it.amount }
        val totalDailyBurn = max(15.0, effectiveDailyBurn + (monthlyHousing + monthlySubsTotal) / 30.0)
        val cushionDays = max(1, (max(0.0, base) / totalDailyBurn).roundToInt())

        return LookAheadData(
            points = points,
            events = allEvents,
            minVal = minVal,
            minIdx = minIdx,
            minLabel = points.getOrNull(minIdx)?.label ?: "",
            avg = avg,
            endBal = endBal,
            netFlow = netFlow,
            savingsRate = savingsRate,
            cushionDays = cushionDays
        )
    }

    fun compareMonths(
        state: MoMoneyState,
        currentYm: String = currentYearMonth(),
        prevYm: String = shiftYearMonth(currentYm, -1),
        today: String = todayIso()
    ): MonthComparison {
        val curTxs = state.transactions.filter { it.dateISO.startsWith(currentYm) && it.resolvedType() != "transfer" }
        val prevTxs = state.transactions.filter { it.dateISO.startsWith(prevYm) && it.resolvedType() != "transfer" }

        val curIncome = curTxs.filter { it.amount > 0 }.sumOf { it.amount }
        val prevIncome = prevTxs.filter { it.amount > 0 }.sumOf { it.amount }

        val curSpentMap = getSpentByCategory(state, "month", yearMonth = currentYm, today = today)
        val prevSpentMap = getSpentByCategory(state, "month", yearMonth = prevYm, today = today)

        val curExpense = curSpentMap.values.sum()
        val prevExpense = prevSpentMap.values.sum()

        fun pctDelta(cur: Double, prev: Double): Int? =
            if (prev > 0.01) (((cur - prev) / prev) * 100.0).roundToInt() else null

        val catDeltas = MoMoneyCategories.expenseKeys(state.customCategories).map { key ->
            val curVal = curSpentMap[key] ?: 0.0
            val prevVal = prevSpentMap[key] ?: 0.0
            CategoryMonthDelta(
                info = MoMoneyCategories.get(key),
                currentSpent = curVal,
                prevSpent = prevVal,
                deltaAmount = curVal - prevVal,
                deltaPct = pctDelta(curVal, prevVal)
            )
        }
            .filter { it.currentSpent > 0.01 || it.prevSpent > 0.01 }
            .sortedByDescending { max(it.currentSpent, it.prevSpent) }
            .take(4)

        val curNet = curIncome - curExpense
        val prevNet = prevIncome - prevExpense
        return MonthComparison(
            currentYm = currentYm,
            prevYm = prevYm,
            currentIncome = curIncome,
            prevIncome = prevIncome,
            incomeDeltaPct = pctDelta(curIncome, prevIncome),
            currentExpense = curExpense,
            prevExpense = prevExpense,
            expenseDeltaPct = pctDelta(curExpense, prevExpense),
            currentNet = curNet,
            prevNet = prevNet,
            netDelta = curNet - prevNet,
            topCategoryDeltas = catDeltas
        )
    }

    fun getFilteredExportTransactions(state: MoMoneyState, today: String = todayIso()): List<TransactionItem> {
        val currentYm = today.take(7)
        val weekStart = addDaysIso(today, -6)
        return state.transactions.filter { tx ->
            when (state.exportRange) {
                "month" -> tx.dateISO.startsWith(currentYm)
                "week" -> tx.dateISO in weekStart..today
                else -> true
            }
        }.sortedByDescending { it.dateISO + " " + it.time }
    }
}
