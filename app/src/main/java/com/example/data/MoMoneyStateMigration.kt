package com.example.data

import kotlin.math.max

/**
 * Non-destructive schema migration engine for Mo Money.
 * Ensures app updates can add new categories, fields, and features without ever
 * erasing or overwriting a user's existing balances, transactions, loans, goals,
 * cards, or subscriptions.
 */
object MoMoneyStateMigration {
    const val CURRENT_SCHEMA_VERSION = 5

    fun migrateState(savedState: MoMoneyState): MoMoneyState {
        var working = savedState
        val initialVersion = working.schemaVersion.coerceAtLeast(0)

        // Step 0 -> 1: Normalize baseline currency, exchange rate, worth series, and default budget categories
        if (initialVersion < 1) {
            val safeRate = if (working.exchangeRate in 0.5..20.0) working.exchangeRate else 3.49
            val safeCurrency = if (working.currency == "USD") "USD" else "PEN"
            val mergedBudgets = defaultBudgetLimits() + working.budgetLimits
            val safeWorth = if (working.worthData.size < 2) {
                val wk = (MoMoneyCalculations.totalWorth(working) / 1000.0).coerceAtLeast(0.0)
                listOf(wk, wk)
            } else {
                working.worthData
            }
            working = working.copy(
                currency = safeCurrency,
                exchangeRate = safeRate,
                budgetLimits = mergedBudgets,
                worthData = safeWorth
            )
        }

        // Step 1 -> 2: Non-destructive backfill for v2 fields (txType, loan avatars, subscription cycles, smart alert thresholds)
        if (initialVersion < 2) {
            val normalizedTxs = working.transactions.map { tx ->
                val inferredType = when {
                    tx.txType in listOf("expense", "income", "transfer") -> tx.txType
                    tx.amount > 0 -> "income"
                    else -> "expense"
                }
                tx.copy(
                    txType = inferredType,
                    dateISO = tx.dateISO.ifBlank { MoMoneyCalculations.todayIso() },
                    time = tx.time.ifBlank { "00:00" },
                    account = tx.account.ifBlank { "Débito •• 4821" }
                )
            }
            val normalizedLoans = working.loans.map { loan ->
                val avatar = when (loan.personAvatar) {
                    "male", "female", "neutral" -> loan.personAvatar
                    else -> "neutral"
                }
                loan.copy(
                    type = if (loan.type == "borrowed") "borrowed" else "lent",
                    personAvatar = avatar
                )
            }
            val normalizedSubs = working.subscriptions.map { sub ->
                sub.copy(
                    providerKey = sub.providerKey.ifBlank { "other" },
                    category = sub.category.ifBlank { "otros" },
                    billingDay = sub.billingDay.coerceIn(1, 31),
                    billingCycle = if (sub.billingCycle == "yearly") "yearly" else "monthly",
                    billingMonth = sub.billingMonth.coerceIn(1, 12),
                    account = sub.account.ifBlank { "Débito •• 4821" }
                )
            }
            val normalizedProfile = working.userProfile.copy(
                budgetAlertThresholdPct = working.userProfile.budgetAlertThresholdPct.coerceIn(50, 99)
            )
            working = working.copy(
                budgetLimits = defaultBudgetLimits() + working.budgetLimits,
                transactions = normalizedTxs,
                loans = normalizedLoans,
                subscriptions = normalizedSubs,
                userProfile = normalizedProfile
            )
        }

        // Step 2 -> 3: Backfill multi-month budget/flow selectors and credit-card due alerts without overwriting data
        if (initialVersion < 3) {
            val currentYm = MoMoneyCalculations.currentYearMonth()
            val safeBudgetYm = working.selectedBudgetMonth.ifBlank { currentYm }
            val safeFlowYm = working.selectedFlowMonth.ifBlank { currentYm }
            val safeCalIso = working.calSelectedDate.ifBlank { MoMoneyCalculations.todayIso() }
            working = working.copy(
                selectedBudgetMonth = safeBudgetYm,
                selectedFlowMonth = safeFlowYm,
                calSelectedDate = safeCalIso
            )
        }

        // Step 3 -> 4: Privacy discreet mode & biometric lock defaults are preserved non-destructively
        if (initialVersion < 4) {
            working = working.copy(
                userProfile = working.userProfile
            )
        }

        // Step 4 -> 5: Normalize customCategories & recurringRules non-destructively
        if (initialVersion < 5) {
            val cleanCats = working.customCategories.filter { it.id.isNotBlank() && it.label.isNotBlank() }
            val cleanRules = working.recurringRules.map { r ->
                r.copy(
                    dayOfMonth = r.dayOfMonth.coerceIn(1, 31),
                    amount = r.amount.coerceAtLeast(0.0),
                    categoryId = r.categoryId.ifBlank { if (r.isIncome) "salario" else "hogar" },
                    account = r.account.ifBlank { "Débito •• 4821" }
                )
            }
            working = working.copy(
                customCategories = cleanCats,
                recurringRules = cleanRules
            )
        }

        MoMoneyCategories.syncCustom(working.customCategories)

        // Always keep baseline safety invariants for any future v5+ patches without overriding user data
        val finalBudgets = defaultBudgetLimits() + working.budgetLimits
        val finalWorth = if (working.worthData.size < 2) {
            val wk = (MoMoneyCalculations.totalWorth(working) / 1000.0).coerceAtLeast(0.0)
            listOf(wk, wk)
        } else {
            working.worthData
        }
        val finalRate = if (working.exchangeRate in 0.5..20.0) working.exchangeRate else 3.49
        val safeCardIdx = if (working.creditCards.isEmpty()) 0 else working.activeCreditCardIdx.coerceIn(0, max(0, working.creditCards.lastIndex))
        val safeBudgetYm = working.resolvedBudgetMonth()
        val safeFlowYm = working.resolvedFlowMonth()

        return working.copy(
            schemaVersion = CURRENT_SCHEMA_VERSION,
            exchangeRate = finalRate,
            budgetLimits = finalBudgets,
            worthData = finalWorth,
            activeCreditCardIdx = safeCardIdx,
            selectedBudgetMonth = safeBudgetYm,
            selectedFlowMonth = safeFlowYm
        )
    }
}
