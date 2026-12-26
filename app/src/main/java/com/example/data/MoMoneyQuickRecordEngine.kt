package com.example.data

import android.content.Context
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max

data class QuickRecordOutcome(
    val transaction: TransactionItem,
    val updatedState: MoMoneyState,
    val symbol: String,
    val formattedAmount: String,
    val summaryLabel: String
)

/**
 * Shared Single-Source-of-Truth accounting processor used by the main ViewModel,
 * the floating quick-entry popup, and notification RemoteInput replies.
 */
object MoMoneyQuickRecordEngine {

    fun recomputeWorthTail(
        worthData: List<Double>,
        everyday: Double,
        savings: Double,
        invested: Double,
        customFundsTotal: Double = 0.0
    ): List<Double> {
        val base = if (worthData.isEmpty()) listOf(43.4) else worthData.dropLast(1)
        return base + ((everyday + savings + invested + customFundsTotal) / 1000.0)
    }

    fun resolveCardIndex(
        cards: List<CreditCardItem>,
        cardId: String?,
        accountLabel: String,
        fallbackIdx: Int
    ): Int {
        if (cards.isEmpty()) return -1
        if (!cardId.isNullOrBlank()) {
            val byId = cards.indexOfFirst { it.id == cardId }
            if (byId >= 0) return byId
        }
        val byLast4 = cards.indexOfFirst { it.last4.isNotBlank() && accountLabel.contains(it.last4) }
        if (byLast4 >= 0) return byLast4
        if (accountLabel.startsWith("Crédito")) {
            return fallbackIdx.coerceIn(0, cards.lastIndex)
        }
        return -1
    }

    fun isCreditPurchase(tx: TransactionItem): Boolean =
        tx.resolvedType() == "expense" && tx.amount < 0 &&
            (!tx.cardId.isNullOrBlank() || tx.account.startsWith("Crédito"))

    fun parseInternalTransferPair(
        accountLabel: String,
        savingsName: String = "Ahorros",
        investedName: String = "Invertido"
    ): Pair<String, String>? {
        val parts = accountLabel.split(Regex("→|->")).map { it.trim() }
        if (parts.size != 2) return null
        fun toKey(label: String): String? = when {
            label.equals("Diario", ignoreCase = true) -> "everyday"
            label.equals("Ahorros", ignoreCase = true) || label.equals(savingsName, ignoreCase = true) -> "savings"
            label.equals("Invertido", ignoreCase = true) || label.equals(investedName, ignoreCase = true) -> "invested"
            else -> null
        }
        val from = toKey(parts[0]) ?: return null
        val to = toKey(parts[1]) ?: return null
        if (from == to) return null
        return from to to
    }

    fun adjustAccountsForDelta(
        accounts: AccountsState,
        currency: String,
        exchangeRate: Double,
        everydayDeltaUsd: Double = 0.0,
        savingsDeltaUsd: Double = 0.0,
        investedDeltaUsd: Double = 0.0
    ): AccountsState {
        val rate = exchangeRate.coerceIn(0.5, 20.0)
        if (!accounts.splitByCurrency) {
            return accounts.copy(
                everyday = max(0.0, accounts.everyday + everydayDeltaUsd),
                savings = max(0.0, accounts.savings + savingsDeltaUsd),
                invested = max(0.0, accounts.invested + investedDeltaUsd)
            )
        }
        val isPen = currency == "PEN"
        val nextEvPen = if (isPen) max(0.0, accounts.everydayPen + everydayDeltaUsd * rate) else accounts.everydayPen
        val nextEvUsd = if (!isPen) max(0.0, accounts.everydayUsd + everydayDeltaUsd) else accounts.everydayUsd
        val nextSavPen = if (isPen) max(0.0, accounts.savingsPen + savingsDeltaUsd * rate) else accounts.savingsPen
        val nextSavUsd = if (!isPen) max(0.0, accounts.savingsUsd + savingsDeltaUsd) else accounts.savingsUsd
        val nextInvPen = if (isPen) max(0.0, accounts.investedPen + investedDeltaUsd * rate) else accounts.investedPen
        val nextInvUsd = if (!isPen) max(0.0, accounts.investedUsd + investedDeltaUsd) else accounts.investedUsd
        return accounts.copy(
            everydayPen = nextEvPen,
            everydayUsd = nextEvUsd,
            savingsPen = nextSavPen,
            savingsUsd = nextSavUsd,
            investedPen = nextInvPen,
            investedUsd = nextInvUsd,
            everyday = (nextEvPen / rate) + nextEvUsd,
            savings = (nextSavPen / rate) + nextSavUsd,
            invested = (nextInvPen / rate) + nextInvUsd
        )
    }

    fun applyTransactionImpact(
        st: MoMoneyState,
        tx: TransactionItem,
        sign: Double, // +1.0 apply, -1.0 revert
        touchedCards: MutableList<CreditCardItem>
    ): MoMoneyState {
        var evDelta = 0.0
        var savDelta = 0.0
        var invDelta = 0.0
        var cards = st.creditCards
        var goals = st.goals
        var loans = st.loans
        var sankey = st.sankeyAllocations

        val transferPair = if (tx.resolvedType() == "transfer" && tx.goalId == null && tx.cardId == null) {
            parseInternalTransferPair(tx.account, st.accounts.savingsName, st.accounts.investedName)
        } else null

        if (transferPair != null) {
            val delta = abs(tx.amount) * sign
            when (transferPair.first) {
                "everyday" -> evDelta -= delta
                "savings" -> savDelta -= delta
                "invested" -> invDelta -= delta
            }
            when (transferPair.second) {
                "everyday" -> evDelta += delta
                "savings" -> {
                    savDelta += delta
                    sankey = sankey.copy(ahorro = max(0.0, sankey.ahorro + delta))
                }
                "invested" -> {
                    invDelta += delta
                    sankey = sankey.copy(invested = max(0.0, sankey.invested + delta))
                }
            }
        } else if (tx.resolvedType() == "transfer" && tx.goalId != null) {
            // Contribution: tx.amount < 0 (everyday -> savings, goal += abs(amount))
            // Withdrawal:   tx.amount > 0 (savings -> everyday, goal -= abs(amount))
            val goalDelta = (-tx.amount) * sign
            evDelta += tx.amount * sign
            savDelta += goalDelta
            sankey = sankey.copy(ahorro = max(0.0, sankey.ahorro + goalDelta))
            goals = goals.map { g ->
                if (g.id == tx.goalId) {
                    val nextContrib = if (sign < 0) {
                        g.contributions.filterNot { it.id == "tx-${tx.id}" }
                    } else {
                        val existingIdx = g.contributions.indexOfFirst { it.id == "tx-${tx.id}" }
                        if (existingIdx >= 0) {
                            g.contributions.mapIndexed { idx, c ->
                                if (idx == existingIdx) c.copy(amount = -tx.amount, dateISO = tx.dateISO) else c
                            }
                        } else {
                            g.contributions + GoalContribution(
                                id = "tx-${tx.id}",
                                dateISO = tx.dateISO,
                                amount = -tx.amount,
                                note = tx.name
                            )
                        }
                    }
                    g.copy(current = max(0.0, g.current + goalDelta), contributions = nextContrib)
                } else g
            }
        } else if (tx.resolvedType() == "transfer" && tx.cardId != null) {
            val delta = abs(tx.amount) * sign
            if (tx.account.equals("Ahorros", ignoreCase = true)) {
                savDelta -= delta
            } else {
                evDelta -= delta
            }
            val cIdx = resolveCardIndex(cards, tx.cardId, tx.account, st.activeCreditCardIdx)
            if (cIdx >= 0) {
                cards = cards.mapIndexed { idx, card ->
                    if (idx == cIdx) {
                        val updated = card.copy(balance = (card.balance - delta).coerceIn(0.0, card.limit * 2.0))
                        touchedCards.add(updated)
                        updated
                    } else card
                }
            }
        } else if (isCreditPurchase(tx)) {
            val cIdx = resolveCardIndex(cards, tx.cardId, tx.account, st.activeCreditCardIdx)
            val matchedCard = if (cIdx >= 0) cards[cIdx] else null
            if (matchedCard != null && matchedCard.cardType != "debit") {
                val debtDelta = abs(tx.amount) * sign
                cards = cards.mapIndexed { idx, card ->
                    if (idx == cIdx) {
                        val updated = card.copy(balance = max(0.0, card.balance + debtDelta))
                        touchedCards.add(updated)
                        updated
                    } else card
                }
            } else {
                evDelta += tx.amount * sign
            }
        } else {
            evDelta += tx.amount * sign
            if (tx.loanId != null) {
                val payDelta = abs(tx.amount) * sign
                loans = loans.map { l ->
                    if (l.id == tx.loanId) {
                        val nextPaid = (l.paid + payDelta).coerceIn(0.0, l.amount)
                        l.copy(paid = nextPaid, settled = nextPaid >= l.amount - 0.01)
                    } else l
                }
            }
        }

        val nextAccounts = adjustAccountsForDelta(
            accounts = st.accounts,
            currency = st.currency,
            exchangeRate = st.exchangeRate,
            everydayDeltaUsd = evDelta,
            savingsDeltaUsd = savDelta,
            investedDeltaUsd = invDelta
        )
        val customTotal = nextAccounts.customSavingsFunds.sumOf { it.amount }
        val worth = recomputeWorthTail(st.worthData, nextAccounts.everyday, nextAccounts.savings, nextAccounts.invested, customTotal)
        return st.copy(
            accounts = nextAccounts,
            creditCards = cards,
            goals = goals,
            loans = loans,
            sankeyAllocations = sankey,
            worthData = worth
        )
    }

    /**
     * Parses direct notification text such as "15 Café", "25.50 Almuerzo", "S/ 40", or "Taxi 18,5".
     * Returns (positiveAmount, optionalConcept) or null when no valid positive number exists.
     */
    fun parseDirectReplyInput(raw: String): Pair<Double, String>? {
        val cleaned = raw.trim()
        if (cleaned.isEmpty()) return null
        val regex = Regex("""(\d+(?:[.,]\d{1,2})?)""")
        val match = regex.find(cleaned) ?: return null
        val amount = match.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return null
        if (amount <= 0.0) return null

        val withoutNum = cleaned.removeRange(match.range)
            .replace(Regex("""(?i)(?:\bs\s*/|\b(?:pen|usd)\b)"""), "")
            .replace("$", "")
            .replace(Regex("""^\s*[-+·,:]+\s*"""), "")
            .replace(Regex("""\s+"""), " ")
            .trim()
        return amount to withoutNum
    }

    /**
     * Records a transaction directly into the active user's persisted SSOT store from outside
     * the main app (floating popup or notification RemoteInput), keeping card debt and cloud queue in sync.
     */
    fun recordQuickEntryFromOutside(
        context: Context,
        isExpense: Boolean,
        displayAmount: Double,
        categoryKey: String,
        accountLabel: String,
        cardId: String? = null,
        concept: String = "",
        sourceNote: String = "Registro rápido"
    ): QuickRecordOutcome? {
        if (displayAmount <= 0.0) return null
        val repo = MoMoneyRepository(context)
        val uid = repo.loadActiveUid()
        val current = repo.load(uid)

        MoMoneyCategories.syncCustom(current.customCategories)
        val validCats = if (isExpense) {
            MoMoneyCategories.expenseKeys(current.customCategories)
        } else {
            MoMoneyCategories.incomeKeys(current.customCategories)
        }
        val resolvedCat = if (categoryKey in validCats) categoryKey else validCats.first()
        val catInfo = MoMoneyCategories.get(resolvedCat)

        val baseUsd = MoMoneyCalculations.toBaseUSD(current, displayAmount)
        val signedUsd = if (isExpense) -baseUsd else baseUsd
        val defaultWalletLabel = if (current.debitWallet == "plin") "Plin" else "Yape"
        val resolvedMethod = accountLabel.ifBlank { current.widgetMethod.ifBlank { defaultWalletLabel } }
        val resolvedCardId = if (
            !cardId.isNullOrBlank() ||
            resolvedMethod.startsWith("Crédito") ||
            (resolvedMethod.startsWith("Débito") && current.creditCards.any { it.cardType == "debit" && resolvedMethod.contains(it.last4) })
        ) {
            val idx = resolveCardIndex(current.creditCards, cardId, resolvedMethod, current.activeCreditCardIdx)
            if (idx >= 0) current.creditCards[idx].id else null
        } else null
        val finalAccount = if (resolvedCardId != null) {
            current.creditCards.firstOrNull { it.id == resolvedCardId }?.let { card ->
                val typeLabel = if (card.cardType == "debit") "Débito" else "Crédito"
                "$typeLabel •• ${card.last4}"
            } ?: resolvedMethod
        } else {
            resolvedMethod
        }

        val now = Calendar.getInstance()
        val time = String.format(Locale.US, "%02d:%02d", now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE))
        val finalName = concept.trim().ifEmpty {
            "${if (isExpense) "Gasto rápido" else "Ingreso rápido"} · ${catInfo.label}"
        }
        val txId = System.currentTimeMillis()
        val tx = TransactionItem(
            id = txId,
            name = finalName,
            cat = resolvedCat,
            dateISO = MoMoneyCalculations.todayIso(),
            time = time,
            amount = signedUsd,
            account = finalAccount,
            txType = if (isExpense) "expense" else "income",
            notes = sourceNote,
            cardId = resolvedCardId
        )

        val touchedCards = mutableListOf<CreditCardItem>()
        val applied = applyTransactionImpact(current, tx, +1.0, touchedCards)
        val updated = applied.copy(
            transactions = listOf(tx) + applied.transactions,
            widgetMode = if (isExpense) "expense" else "income",
            widgetCategory = resolvedCat,
            widgetMethod = finalAccount
        )

        repo.save(updated, uid)
        repo.enqueuePendingCloudTxId(txId)
        touchedCards.distinctBy { it.id }.forEach { repo.enqueuePendingCloudCardId(it.id) }

        val sym = MoMoneyCalculations.currencySymbol(current)
        val amtFormatted = String.format(Locale.US, "%.2f", displayAmount)
        return QuickRecordOutcome(
            transaction = tx,
            updatedState = updated,
            symbol = sym,
            formattedAmount = amtFormatted,
            summaryLabel = finalName
        )
    }
}
