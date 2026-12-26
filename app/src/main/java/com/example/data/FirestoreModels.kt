package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserConfigDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val currency: String = "PEN",
    val exchangeRate: Double = 3.49,
    val displayName: String = "",
    val email: String = "",
    val everyday: Double = 2843.0,
    val savings: Double = 14390.0,
    val invested: Double = 26179.5,
    val savingsName: String = "Ahorros",
    val investedName: String = "Invertido",
    val customSavingsFunds: List<Map<String, Any>> = emptyList(),
    val splitByCurrency: Boolean = false,
    val everydayPen: Double = 0.0,
    val everydayUsd: Double = 0.0,
    val savingsPen: Double = 0.0,
    val savingsUsd: Double = 0.0,
    val investedPen: Double = 0.0,
    val investedUsd: Double = 0.0,
    val customCategories: List<Map<String, Any>> = emptyList(),
    val recurringRules: List<Map<String, Any>> = emptyList(),
    val sankeyAhorro: Double = 1100.0,
    val sankeyInvested: Double = 600.0,
    val budgetLimits: Map<String, Double> = defaultBudgetLimits(),
    val worthData: List<Double> = defaultWorthData(),
    val whatIfFlightsMarch: Boolean = false,
    val whatIfTenLessDay: Boolean = false,
    val whatIfStopGym: Boolean = false,
    val whatIfNoStudioWork: Boolean = false,
    val debitFrozen: Boolean = false,
    val debitWallet: String = "yape",
    val debitBank: String = "Banco principal",
    val debitLast4: String = "4821",
    val debitExpiry: String = "",
    val schemaVersion: Int = MoMoneyStateMigration.CURRENT_SCHEMA_VERSION,
    val userProfile: Map<String, Any>? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class TransactionDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val txIdNum: Long = 0L,
    val name: String = "",
    val cat: String = "comida",
    val dateISO: String = MoMoneyCalculations.todayIso(),
    val time: String = "00:00",
    val amount: Double = 0.0,
    val account: String = "Débito •• 4821",
    val txType: String = "",
    val notes: String = "",
    val subscriptionFlag: Boolean = false,
    val subscriptionId: String = "",
    val cardId: String = "",
    val goalId: String = "",
    val loanId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toModel(): TransactionItem = TransactionItem(
        id = if (txIdNum != 0L) txIdNum else id.removePrefix("tx-").toLongOrNull() ?: id.hashCode().toLong(),
        name = name,
        cat = cat,
        dateISO = dateISO,
        time = time,
        amount = amount,
        account = account,
        txType = txType,
        notes = notes,
        isSubscription = subscriptionFlag,
        subscriptionId = subscriptionId.ifBlank { null },
        cardId = cardId.ifBlank { null },
        goalId = goalId.ifBlank { null },
        loanId = loanId.ifBlank { null }
    )
}

@Keep
@IgnoreExtraProperties
data class GoalDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val current: Double = 0.0,
    val target: Double = 100.0,
    val icon: String = "plane",
    val colorHex: Long = 0xFF2563EBL,
    val note: String = "",
    val customGoal: Boolean = false,
    val contributions: List<Map<String, Any>> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toModel(): GoalItem = GoalItem(
        id = id.ifBlank { "g-${name.hashCode()}" },
        name = name,
        current = current,
        target = target.coerceAtLeast(1.0),
        icon = icon,
        colorHex = colorHex,
        note = note,
        custom = customGoal,
        contributions = contributions.mapNotNull { m ->
            val amt = (m["amount"] as? Number)?.toDouble() ?: return@mapNotNull null
            GoalContribution(
                id = m["id"] as? String ?: "",
                dateISO = m["dateISO"] as? String ?: MoMoneyCalculations.todayIso(),
                amount = amt,
                note = m["note"] as? String ?: ""
            )
        }
    )
}

@Keep
@IgnoreExtraProperties
data class LoanDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = "lent",
    val person: String = "",
    val amount: Double = 1.0,
    val paid: Double = 0.0,
    val dueDate: String = "",
    val note: String = "",
    val settled: Boolean = false,
    val personAvatar: String = "neutral",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toModel(): LoanItem = LoanItem(
        id = id.ifBlank { "ln-${person.hashCode()}" },
        type = if (type == "borrowed") "borrowed" else "lent",
        person = person,
        amount = amount.coerceAtLeast(0.01),
        paid = paid.coerceAtLeast(0.0),
        dueDate = dueDate.ifBlank { MoMoneyCalculations.addDaysIso(MoMoneyCalculations.todayIso(), 30) },
        note = note,
        settled = settled,
        personAvatar = when (personAvatar) {
            "male", "female" -> personAvatar
            else -> "neutral"
        }
    )
}

@Keep
@IgnoreExtraProperties
data class CreditCardDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val alias: String = "",
    val bank: String = "",
    val network: String = "Visa",
    val last4: String = "0000",
    val expiry: String = "12/30",
    val limit: Double = 1000.0,
    val balance: Double = 0.0,
    val cutoffDay: Int = 18,
    val dueDay: Int = 5,
    val frozen: Boolean = false,
    val paletteKey: String = "indigo",
    val cardType: String = "credit",
    val linkedWallet: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toModel(existingLocal: CreditCardItem? = null): CreditCardItem = CreditCardItem(
        id = id.ifBlank { "cc-$last4" },
        alias = alias,
        bank = bank,
        network = network,
        last4 = last4,
        // Never persist or fetch full card numbers or CVV from Firestore
        fullNumber = existingLocal?.fullNumber ?: "•••• •••• •••• $last4",
        expiry = expiry,
        cvv = existingLocal?.cvv ?: "•••",
        limit = limit.coerceAtLeast(1.0),
        balance = balance.coerceAtLeast(0.0),
        cutoffDay = cutoffDay.coerceIn(1, 31),
        dueDay = dueDay.coerceIn(1, 31),
        frozen = frozen,
        revealed = existingLocal?.revealed ?: false,
        paletteKey = paletteKey,
        cardType = if (cardType == "debit") "debit" else existingLocal?.cardType ?: "credit",
        linkedWallet = when (linkedWallet) {
            "yape", "plin" -> linkedWallet
            else -> ""
        }
    )
}

@Keep
@IgnoreExtraProperties
data class SubscriptionDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val providerKey: String = "other",
    val category: String = "streaming",
    val amount: Double = 0.0,
    val billingDay: Int = 1,
    val billingCycle: String = "monthly",
    val billingMonth: Int = 12,
    val paidMonths: List<String> = emptyList(),
    val account: String = "Débito •• 4821",
    val cardId: String = "",
    val colorHex: Long = 0xFF0D9488L,
    val note: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toModel(): SubscriptionItem = SubscriptionItem(
        id = id.ifBlank { "sub-${name.hashCode()}" },
        name = name,
        providerKey = providerKey.ifBlank { "other" },
        category = category.ifBlank { "otros" },
        amount = amount.coerceAtLeast(0.01),
        billingDay = billingDay.coerceIn(1, 31),
        billingCycle = if (billingCycle == "yearly") "yearly" else "monthly",
        billingMonth = billingMonth.coerceIn(1, 12),
        paidMonths = paidMonths,
        account = account.ifBlank { "Débito •• 4821" },
        cardId = cardId.ifBlank { null },
        colorHex = colorHex,
        note = note,
        active = active
    )
}

object FirestoreMappers {
    fun userProfileToMap(p: UserProfile): Map<String, Any> = hashMapOf(
        "nickname" to p.nickname.take(32),
        "avatarIcon" to p.avatarIcon.ifBlank { "initials" }.take(20),
        "customEmoji" to p.customEmoji.take(8),
        "avatarColorKey" to p.avatarColorKey.ifBlank { "ocean" }.take(20),
        "accentKey" to p.accentKey.ifBlank { "obsidian" }.take(20),
        "showCents" to p.showCents,
        "compactCards" to p.compactCards,
        "mainGoal" to p.mainGoal.take(64),
        "topSpendCats" to p.topSpendCats.take(6).map { it.take(32) },
        "payFrequency" to p.payFrequency.ifBlank { "monthly" }.take(20),
        "monthlyIncomeEstimate" to p.monthlyIncomeEstimate.coerceAtLeast(0.0),
        "preferredLogMethod" to p.preferredLogMethod.ifBlank { "quick" }.take(20),
        "alertLoansDue" to p.alertLoansDue,
        "alertSubscriptionsDue" to p.alertSubscriptionsDue,
        "alertBudgetNearLimit" to p.alertBudgetNearLimit,
        "alertCreditCardsDue" to p.alertCreditCardsDue,
        "budgetAlertThresholdPct" to p.budgetAlertThresholdPct.coerceIn(50, 99),
        "discreetMode" to p.discreetMode,
        "biometricLockEnabled" to p.biometricLockEnabled
    )

    fun userProfileFromMap(raw: Map<String, Any>?, fallback: UserProfile): UserProfile {
        if (raw == null || raw.isEmpty()) return fallback
        val topCats = (raw["topSpendCats"] as? List<*>)?.mapNotNull { it as? String } ?: fallback.topSpendCats
        return fallback.copy(
            nickname = (raw["nickname"] as? String) ?: fallback.nickname,
            avatarIcon = (raw["avatarIcon"] as? String)?.ifBlank { fallback.avatarIcon } ?: fallback.avatarIcon,
            customEmoji = (raw["customEmoji"] as? String) ?: fallback.customEmoji,
            avatarColorKey = (raw["avatarColorKey"] as? String)?.ifBlank { fallback.avatarColorKey } ?: fallback.avatarColorKey,
            accentKey = (raw["accentKey"] as? String)?.ifBlank { fallback.accentKey } ?: fallback.accentKey,
            showCents = (raw["showCents"] as? Boolean) ?: fallback.showCents,
            compactCards = (raw["compactCards"] as? Boolean) ?: fallback.compactCards,
            mainGoal = (raw["mainGoal"] as? String) ?: fallback.mainGoal,
            topSpendCats = topCats,
            payFrequency = (raw["payFrequency"] as? String)?.ifBlank { fallback.payFrequency } ?: fallback.payFrequency,
            monthlyIncomeEstimate = (raw["monthlyIncomeEstimate"] as? Number)?.toDouble()?.coerceAtLeast(0.0)
                ?: fallback.monthlyIncomeEstimate,
            preferredLogMethod = (raw["preferredLogMethod"] as? String)?.ifBlank { fallback.preferredLogMethod }
                ?: fallback.preferredLogMethod,
            alertLoansDue = (raw["alertLoansDue"] as? Boolean) ?: fallback.alertLoansDue,
            alertSubscriptionsDue = (raw["alertSubscriptionsDue"] as? Boolean) ?: fallback.alertSubscriptionsDue,
            alertBudgetNearLimit = (raw["alertBudgetNearLimit"] as? Boolean) ?: fallback.alertBudgetNearLimit,
            alertCreditCardsDue = (raw["alertCreditCardsDue"] as? Boolean) ?: fallback.alertCreditCardsDue,
            budgetAlertThresholdPct = (raw["budgetAlertThresholdPct"] as? Number)?.toInt()?.coerceIn(50, 99)
                ?: fallback.budgetAlertThresholdPct,
            discreetMode = (raw["discreetMode"] as? Boolean) ?: fallback.discreetMode,
            biometricLockEnabled = (raw["biometricLockEnabled"] as? Boolean) ?: fallback.biometricLockEnabled
        )
    }

    fun configCreateMap(
        userId: String,
        displayName: String,
        email: String,
        state: MoMoneyState
    ): Map<String, Any> = hashMapOf(
        "userId" to userId,
        "currency" to if (state.currency == "USD") "USD" else "PEN",
        "exchangeRate" to state.exchangeRate.coerceIn(0.5, 20.0),
        "displayName" to displayName.take(100),
        "email" to email.take(160),
        "everyday" to state.accounts.everyday.coerceAtLeast(0.0),
        "savings" to state.accounts.savings.coerceAtLeast(0.0),
        "invested" to state.accounts.invested.coerceAtLeast(0.0),
        "savingsName" to state.accounts.savingsName.ifBlank { "Ahorros" }.take(50),
        "investedName" to state.accounts.investedName.ifBlank { "Invertido" }.take(50),
        "customSavingsFunds" to state.accounts.customSavingsFunds.take(20).map { f ->
            mapOf("id" to f.id.take(50), "name" to f.name.take(50), "amount" to f.amount.coerceAtLeast(0.0))
        },
        "splitByCurrency" to state.accounts.splitByCurrency,
        "everydayPen" to state.accounts.everydayPen.coerceAtLeast(0.0),
        "everydayUsd" to state.accounts.everydayUsd.coerceAtLeast(0.0),
        "savingsPen" to state.accounts.savingsPen.coerceAtLeast(0.0),
        "savingsUsd" to state.accounts.savingsUsd.coerceAtLeast(0.0),
        "investedPen" to state.accounts.investedPen.coerceAtLeast(0.0),
        "investedUsd" to state.accounts.investedUsd.coerceAtLeast(0.0),
        "customCategories" to customCategoriesToMaps(state.customCategories),
        "recurringRules" to recurringRulesToMaps(state.recurringRules),
        "sankeyAhorro" to state.sankeyAllocations.ahorro.coerceAtLeast(0.0),
        "sankeyInvested" to state.sankeyAllocations.invested.coerceAtLeast(0.0),
        "budgetLimits" to state.budgetLimits.entries.take(30).associate { it.key to it.value.coerceAtLeast(0.0) },
        "worthData" to state.worthData.ifEmpty { defaultWorthData() }.takeLast(60),
        "whatIfFlightsMarch" to state.whatIf.flightsMarch,
        "whatIfTenLessDay" to state.whatIf.tenLessDay,
        "whatIfStopGym" to state.whatIf.stopGym,
        "whatIfNoStudioWork" to state.whatIf.noStudioWork,
        "debitFrozen" to state.cardFrozen,
        "debitWallet" to if (state.debitWallet == "plin") "plin" else "yape",
        "debitBank" to state.debitBank.trim().ifBlank { "Banco principal" }.take(60),
        "debitLast4" to state.debitLast4.filter { it.isDigit() }.takeLast(4).padStart(4, '0'),
        "debitExpiry" to state.debitExpiry.trim().take(8),
        "schemaVersion" to state.schemaVersion.coerceAtLeast(MoMoneyStateMigration.CURRENT_SCHEMA_VERSION),
        "userProfile" to userProfileToMap(state.userProfile),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun customCategoriesToMaps(items: List<CustomCategory>): List<Map<String, Any>> =
        items.take(30).map { c ->
            mapOf(
                "id" to c.id.take(40),
                "label" to c.label.take(40),
                "colorHex" to c.colorHex,
                "isIncome" to c.isIncome,
                "iconName" to c.iconName.take(24)
            )
        }

    fun recurringRulesToMaps(items: List<RecurringRule>): List<Map<String, Any>> =
        items.take(40).map { r ->
            mapOf(
                "id" to r.id.take(60),
                "title" to r.title.take(80),
                "isIncome" to r.isIncome,
                "amount" to r.amount.coerceAtLeast(0.0),
                "categoryId" to r.categoryId.take(40),
                "account" to r.account.take(60),
                "dayOfMonth" to r.dayOfMonth.coerceIn(1, 31),
                "lastAppliedMonth" to r.lastAppliedMonth.take(12),
                "active" to r.active,
                "note" to r.note.take(160)
            )
        }

    fun configUpdateMap(
        displayName: String,
        email: String,
        state: MoMoneyState
    ): Map<String, Any> = hashMapOf(
        "currency" to if (state.currency == "USD") "USD" else "PEN",
        "exchangeRate" to state.exchangeRate.coerceIn(0.5, 20.0),
        "displayName" to displayName.take(100),
        "email" to email.take(160),
        "everyday" to state.accounts.everyday.coerceAtLeast(0.0),
        "savings" to state.accounts.savings.coerceAtLeast(0.0),
        "invested" to state.accounts.invested.coerceAtLeast(0.0),
        "savingsName" to state.accounts.savingsName.ifBlank { "Ahorros" }.take(50),
        "investedName" to state.accounts.investedName.ifBlank { "Invertido" }.take(50),
        "customSavingsFunds" to state.accounts.customSavingsFunds.take(20).map { f ->
            mapOf("id" to f.id.take(50), "name" to f.name.take(50), "amount" to f.amount.coerceAtLeast(0.0))
        },
        "splitByCurrency" to state.accounts.splitByCurrency,
        "everydayPen" to state.accounts.everydayPen.coerceAtLeast(0.0),
        "everydayUsd" to state.accounts.everydayUsd.coerceAtLeast(0.0),
        "savingsPen" to state.accounts.savingsPen.coerceAtLeast(0.0),
        "savingsUsd" to state.accounts.savingsUsd.coerceAtLeast(0.0),
        "investedPen" to state.accounts.investedPen.coerceAtLeast(0.0),
        "investedUsd" to state.accounts.investedUsd.coerceAtLeast(0.0),
        "customCategories" to customCategoriesToMaps(state.customCategories),
        "recurringRules" to recurringRulesToMaps(state.recurringRules),
        "sankeyAhorro" to state.sankeyAllocations.ahorro.coerceAtLeast(0.0),
        "sankeyInvested" to state.sankeyAllocations.invested.coerceAtLeast(0.0),
        "budgetLimits" to state.budgetLimits.entries.take(30).associate { it.key to it.value.coerceAtLeast(0.0) },
        "worthData" to state.worthData.ifEmpty { defaultWorthData() }.takeLast(60),
        "whatIfFlightsMarch" to state.whatIf.flightsMarch,
        "whatIfTenLessDay" to state.whatIf.tenLessDay,
        "whatIfStopGym" to state.whatIf.stopGym,
        "whatIfNoStudioWork" to state.whatIf.noStudioWork,
        "debitFrozen" to state.cardFrozen,
        "debitWallet" to if (state.debitWallet == "plin") "plin" else "yape",
        "debitBank" to state.debitBank.trim().ifBlank { "Banco principal" }.take(60),
        "debitLast4" to state.debitLast4.filter { it.isDigit() }.takeLast(4).padStart(4, '0'),
        "debitExpiry" to state.debitExpiry.trim().take(8),
        "schemaVersion" to state.schemaVersion.coerceAtLeast(MoMoneyStateMigration.CURRENT_SCHEMA_VERSION),
        "userProfile" to userProfileToMap(state.userProfile),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun txUpdateFields(tx: TransactionItem): Map<String, Any> = hashMapOf(
        "txIdNum" to tx.id,
        "name" to tx.name.trim().ifEmpty { "Movimiento" }.take(120),
        "cat" to tx.cat.ifBlank { "comida" }.take(32),
        "dateISO" to if (Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(tx.dateISO)) tx.dateISO else MoMoneyCalculations.todayIso(),
        "time" to tx.time.ifBlank { "00:00" }.take(10),
        "amount" to tx.amount,
        "account" to tx.account.ifBlank { "Débito •• 4821" }.take(60),
        "txType" to tx.txType.take(20),
        "notes" to tx.notes.take(240),
        "subscriptionFlag" to tx.isSubscription,
        "subscriptionId" to (tx.subscriptionId ?: "").take(128),
        "cardId" to (tx.cardId ?: "").take(128),
        "goalId" to (tx.goalId ?: "").take(128),
        "loanId" to (tx.loanId ?: "").take(128),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun txCreateMap(userId: String, tx: TransactionItem): Map<String, Any> =
        txUpdateFields(tx) + mapOf(
            "userId" to userId,
            "createdAt" to FieldValue.serverTimestamp()
        )

    fun txDocId(tx: TransactionItem): String = "tx-${tx.id}"

    fun goalContributionsToMaps(items: List<GoalContribution>): List<Map<String, Any>> =
        items.takeLast(100).map { c ->
            mapOf(
                "id" to c.id.take(80),
                "dateISO" to c.dateISO.take(20),
                "amount" to c.amount,
                "note" to c.note.take(120)
            )
        }

    fun goalUpdateFields(g: GoalItem): Map<String, Any> = hashMapOf(
        "name" to g.name.trim().ifEmpty { "Meta" }.take(100),
        "current" to g.current.coerceAtLeast(0.0),
        "target" to g.target.coerceAtLeast(1.0),
        "icon" to g.icon.ifBlank { "plane" }.take(30),
        "colorHex" to g.colorHex,
        "note" to g.note.take(160),
        "customGoal" to g.custom,
        "contributions" to goalContributionsToMaps(g.contributions),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun goalCreateMap(userId: String, g: GoalItem): Map<String, Any> =
        goalUpdateFields(g) + mapOf(
            "userId" to userId,
            "createdAt" to FieldValue.serverTimestamp()
        )

    fun loanCreateMap(userId: String, l: LoanItem): Map<String, Any> = hashMapOf(
        "userId" to userId,
        "type" to if (l.type == "borrowed") "borrowed" else "lent",
        "person" to l.person.trim().ifEmpty { "Contacto" }.take(100),
        "amount" to l.amount.coerceAtLeast(0.01),
        "paid" to l.paid.coerceAtLeast(0.0),
        "dueDate" to l.dueDate.ifBlank { MoMoneyCalculations.addDaysIso(MoMoneyCalculations.todayIso(), 30) }.take(20),
        "note" to l.note.take(160),
        "settled" to l.settled,
        "personAvatar" to when (l.personAvatar) {
            "male", "female" -> l.personAvatar
            else -> "neutral"
        },
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun creditCardUpdateFields(c: CreditCardItem): Map<String, Any> {
        val cleanLast4 = c.last4.filter { it.isDigit() }.takeLast(4).padStart(4, '0')
        val resolvedType = if (c.cardType == "debit") "debit" else "credit"
        val resolvedWallet = if (resolvedType == "debit" && c.linkedWallet in listOf("yape", "plin")) c.linkedWallet else ""
        return hashMapOf(
            "alias" to c.alias.trim().ifEmpty { "Tarjeta" }.take(80),
            "bank" to c.bank.trim().ifEmpty { "Banco" }.take(80),
            "network" to c.network.ifBlank { "Visa" }.take(30),
            "last4" to cleanLast4,
            "expiry" to c.expiry.ifBlank { "12/30" }.take(10),
            "limit" to c.limit.coerceAtLeast(1.0),
            "balance" to c.balance.coerceAtLeast(0.0),
            "cutoffDay" to c.cutoffDay.coerceIn(1, 31),
            "dueDay" to c.dueDay.coerceIn(1, 31),
            "frozen" to c.frozen,
            "paletteKey" to c.paletteKey.ifBlank { "indigo" }.take(30),
            "cardType" to resolvedType,
            "linkedWallet" to resolvedWallet,
            "updatedAt" to FieldValue.serverTimestamp()
        )
    }

    fun creditCardCreateMap(userId: String, c: CreditCardItem): Map<String, Any> =
        creditCardUpdateFields(c) + mapOf(
            "userId" to userId,
            "createdAt" to FieldValue.serverTimestamp()
        )

    fun subscriptionUpdateFields(s: SubscriptionItem): Map<String, Any> = hashMapOf(
        "name" to s.name.trim().ifEmpty { "Suscripción" }.take(100),
        "providerKey" to s.providerKey.ifBlank { "other" }.take(32),
        "category" to s.category.ifBlank { "otros" }.take(32),
        "amount" to s.amount.coerceAtLeast(0.01),
        "billingDay" to s.billingDay.coerceIn(1, 31),
        "billingCycle" to if (s.billingCycle == "yearly") "yearly" else "monthly",
        "billingMonth" to s.billingMonth.coerceIn(1, 12),
        "paidMonths" to s.paidMonths.take(120),
        "account" to s.account.ifBlank { "Débito •• 4821" }.take(60),
        "cardId" to (s.cardId ?: "").take(128),
        "colorHex" to s.colorHex,
        "note" to s.note.take(160),
        "active" to s.active,
        "updatedAt" to FieldValue.serverTimestamp()
    )

    fun subscriptionCreateMap(userId: String, s: SubscriptionItem): Map<String, Any> =
        subscriptionUpdateFields(s) + mapOf(
            "userId" to userId,
            "createdAt" to FieldValue.serverTimestamp()
        )

    fun sanitizeDocId(raw: String, fallbackPrefix: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_-]"), "").take(120)
        return cleaned.ifEmpty { "$fallbackPrefix-${System.currentTimeMillis()}" }
    }
}
