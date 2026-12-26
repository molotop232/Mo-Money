package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.AccountsState
import com.example.data.AlertKind
import com.example.data.AlertSeverity
import com.example.data.AppScreen
import com.example.data.CreditCardItem
import com.example.data.CustomCategory
import com.example.data.GoalItem
import com.example.data.LoanItem
import com.example.data.MoMoneyAlertEngine
import com.example.data.MoMoneyCalculations
import com.example.data.MoMoneyQuickRecordEngine
import com.example.data.MoMoneyRepository
import com.example.data.MoMoneyState
import com.example.data.MoMoneyStateMigration
import com.example.data.RecurringRule
import com.example.data.SubscriptionItem
import com.example.data.TransactionItem
import com.example.data.UserProfile
import com.example.data.createEmptyState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MoMoneyCriticalLogicTest {

    @Test
    fun `currency conversion round trip preserves precision`() {
        val state = createEmptyState(currency = "PEN", exchangeRate = 3.50)
        val usd = MoMoneyCalculations.toBaseUSD(state, 35.0)
        assertEquals(10.0, usd, 0.0001)
        assertEquals(35.0, MoMoneyCalculations.toDisplayAmount(state, usd), 0.0001)
    }

    @Test
    fun `multi-month budget and flow stats isolate months and avoid double counting paid subs`() {
        val txs = listOf(
            TransactionItem(1L, "Almuerzo Ene", "comida", "2026-01-10", "12:00", -40.0, "Yape", txType = "expense"),
            TransactionItem(2L, "Netflix Ene", "suscripciones", "2026-01-15", "09:00", -15.0, "Débito •• 4821", txType = "expense", isSubscription = true, subscriptionId = "sub-1"),
            TransactionItem(3L, "Almuerzo Feb", "comida", "2026-02-05", "13:00", -25.0, "Yape", txType = "expense"),
            TransactionItem(4L, "Sueldo Feb", "salario", "2026-02-01", "08:00", 500.0, "Depósito", txType = "income")
        )
        val subs = listOf(
            SubscriptionItem(
                id = "sub-1",
                name = "Netflix",
                amount = 15.0,
                billingDay = 15,
                billingCycle = "monthly",
                paidMonths = listOf("2026-01"),
                active = true
            ),
            SubscriptionItem(
                id = "sub-2",
                name = "Spotify",
                amount = 10.0,
                billingDay = 20,
                billingCycle = "monthly",
                paidMonths = emptyList(),
                active = true
            )
        )
        val state = createEmptyState(currency = "USD", exchangeRate = 1.0).copy(
            transactions = txs,
            subscriptions = subs
        )

        val janStats = MoMoneyCalculations.getBudgetStats(state, yearMonth = "2026-01", today = "2026-01-25")
        val janComida = janStats.items.first { it.info.id == "comida" }
        val janSubs = janStats.items.first { it.info.id == "suscripciones" }
        assertEquals(40.0, janComida.spent, 0.001)
        // sub-1 already billed in Jan tx (15) + sub-2 pending (10) = 25 (no double-count of sub-1)
        assertEquals(25.0, janSubs.spent, 0.001)

        val febFlow = MoMoneyCalculations.getFlowStats(state, yearMonth = "2026-02", today = "2026-02-25")
        assertEquals(500.0, febFlow.totalIn, 0.001)
        // Feb: comida (25) + sub-1 pending (15) + sub-2 pending (10) = 50
        assertEquals(50.0, febFlow.totalExpenses, 0.001)
    }

    @Test
    fun `look ahead builds dynamic timeline from startIso with loans and subscriptions`() {
        val state = createEmptyState(currency = "USD", exchangeRate = 1.0, everyday = 500.0).copy(
            aheadHorizon = 15,
            subscriptions = listOf(
                SubscriptionItem(id = "sub-a", name = "Gym", amount = 30.0, billingDay = 15, active = true)
            ),
            loans = listOf(
                LoanItem(id = "ln-a", type = "lent", person = "Ana", amount = 100.0, paid = 0.0, dueDate = "2026-04-18", note = "", settled = false)
            )
        )
        val ahead = MoMoneyCalculations.buildLookAheadData(state, startIso = "2026-04-10")
        assertEquals(16, ahead.points.size)
        assertEquals("10 abr", ahead.points.first().label)
        assertTrue(ahead.events.any { it.name == "Gym" && it.amount == -30.0 })
        assertTrue(ahead.events.any { it.name == "Cobro: Ana" && it.amount == 100.0 })
    }

    @Test
    fun `loan due status and nextMonthlyDayIso handle boundary dates`() {
        val loanDueTomorrow = LoanItem("l1", "borrowed", "Luis", 100.0, 0.0, "2026-03-02", "", false)
        val (lbl, overdue) = MoMoneyCalculations.loanDueStatus(loanDueTomorrow, today = "2026-03-01")
        assertEquals("Vence mañana", lbl)
        assertFalse(overdue)

        val loanOverdue = loanDueTomorrow.copy(dueDate = "2026-02-26")
        val (lateLbl, isLate) = MoMoneyCalculations.loanDueStatus(loanOverdue, today = "2026-03-01")
        assertEquals("Vencido hace 3d", lateLbl)
        assertTrue(isLate)

        // Day 31 clamps cleanly to Feb 28 on non-leap year 2026
        assertEquals("2026-02-28", MoMoneyCalculations.nextMonthlyDayIso(31, fromIso = "2026-02-20"))
        // Already passed day 5 rolls over to next month
        assertEquals("2026-03-05", MoMoneyCalculations.nextMonthlyDayIso(5, fromIso = "2026-02-10"))
    }

    @Test
    fun `state migration v0 to v3 preserves user history and backfills missing defaults`() {
        val legacy = MoMoneyState(
            schemaVersion = 0,
            currency = "PEN",
            exchangeRate = 3.60,
            selectedBudgetMonth = "",
            selectedFlowMonth = "",
            calSelectedDate = "",
            accounts = AccountsState(everyday = 123.45, savings = 678.90, invested = 200.0),
            budgetLimits = mapOf("comida" to 350.0),
            transactions = listOf(
                TransactionItem(id = 77L, name = "Café", cat = "comida", dateISO = "", time = "", amount = -5.0, account = "")
            ),
            loans = listOf(
                LoanItem(id = "ln-x", type = "lent", person = "Mario", amount = 50.0, paid = 10.0, dueDate = "2026-05-01", note = "", personAvatar = "bad")
            ),
            worthData = listOf(1.0)
        )

        val migrated = MoMoneyStateMigration.migrateState(legacy)
        assertEquals(MoMoneyStateMigration.CURRENT_SCHEMA_VERSION, migrated.schemaVersion)
        assertEquals(123.45, migrated.accounts.everyday, 0.001)
        assertEquals(350.0, migrated.budgetLimits["comida"] ?: 0.0, 0.001)
        assertTrue((migrated.budgetLimits["hogar"] ?: 0.0) > 0.0)
        assertTrue((migrated.budgetLimits["grifo"] ?: 0.0) > 0.0)
        assertTrue(com.example.data.MoMoneyCategories.BUDGET_KEYS.contains("grifo"))
        assertEquals(1, migrated.transactions.size)
        assertEquals("expense", migrated.transactions.first().txType)
        assertEquals("neutral", migrated.loans.first().personAvatar)
        assertTrue(Regex("^\\d{4}-\\d{2}$").matches(migrated.selectedBudgetMonth))
        assertTrue(Regex("^\\d{4}-\\d{2}$").matches(migrated.selectedFlowMonth))
        assertTrue(migrated.worthData.size >= 2)
    }

    @Test
    fun `alert engine emits loan subscription budget and credit card alerts correctly`() {
        val state = createEmptyState(currency = "USD", exchangeRate = 1.0).copy(
            budgetLimits = mapOf("comida" to 100.0, "hogar" to 500.0),
            transactions = listOf(
                TransactionItem(1L, "Cena", "comida", "2026-05-01", "20:00", -85.0, "Yape", txType = "expense")
            ),
            loans = listOf(
                LoanItem("ln-1", "borrowed", "Carlos", 200.0, 50.0, "2026-05-05", "", settled = false),
                LoanItem("ln-done", "lent", "Ana", 100.0, 100.0, "2026-05-04", "", settled = true)
            ),
            subscriptions = listOf(
                SubscriptionItem("sub-1", "Spotify", amount = 12.0, billingDay = 6, active = true),
                SubscriptionItem("sub-paused", "Gym", amount = 30.0, billingDay = 5, active = false)
            ),
            creditCards = listOf(
                CreditCardItem("cc-1", "Platinum", "Banco", "Visa", "9042", "•••• 9042", "11/28", "418", 2000.0, 320.0, cutoffDay = 20, dueDay = 5, frozen = false),
                CreditCardItem("cc-frozen", "Congelada", "Banco", "Visa", "1111", "•••• 1111", "11/28", "111", 2000.0, 100.0, cutoffDay = 20, dueDay = 5, frozen = true),
                CreditCardItem("cc-zero", "Sin deuda", "Banco", "Visa", "2222", "•••• 2222", "11/28", "222", 2000.0, 0.0, cutoffDay = 20, dueDay = 5, frozen = false)
            ),
            userProfile = UserProfile(
                alertLoansDue = true,
                alertSubscriptionsDue = true,
                alertBudgetNearLimit = true,
                alertCreditCardsDue = true,
                budgetAlertThresholdPct = 80
            )
        )

        val alerts = MoMoneyAlertEngine.evaluateAlerts(state, todayIso = "2026-05-04")
        assertEquals(1, alerts.count { it.kind == AlertKind.LOAN_DUE })
        assertEquals(AlertSeverity.URGENT, alerts.first { it.kind == AlertKind.LOAN_DUE }.severity)

        assertEquals(1, alerts.count { it.kind == AlertKind.SUBSCRIPTION_DUE })
        assertEquals(2, alerts.first { it.kind == AlertKind.SUBSCRIPTION_DUE }.daysRemaining)

        assertEquals(1, alerts.count { it.kind == AlertKind.BUDGET_LIMIT })
        assertTrue(alerts.first { it.kind == AlertKind.BUDGET_LIMIT }.title.contains("Comida"))

        val cardAlerts = alerts.filter { it.kind == AlertKind.CREDIT_CARD_DUE }
        assertEquals(1, cardAlerts.size)
        assertTrue(cardAlerts.first().title.contains("Platinum"))
    }

    @Test
    fun `quick record parses direct reply text and updates accounts and cards`() {
        val parsed1 = MoMoneyQuickRecordEngine.parseDirectReplyInput("S/ 24.50 Taxi")
        assertNotNull(parsed1)
        assertEquals(24.50, parsed1!!.first, 0.001)
        assertEquals("Taxi", parsed1.second)

        val parsed2 = MoMoneyQuickRecordEngine.parseDirectReplyInput("18,5 Café")
        assertNotNull(parsed2)
        assertEquals(18.5, parsed2!!.first, 0.001)
        assertEquals("Café", parsed2.second)

        assertNull(MoMoneyQuickRecordEngine.parseDirectReplyInput("solo texto"))

        val baseState = createEmptyState(currency = "USD", exchangeRate = 1.0, everyday = 300.0, savings = 100.0).copy(
            creditCards = listOf(
                CreditCardItem("cc-1", "Platinum", "Mo", "Visa", "9042", "•••• 9042", "11/28", "418", 1000.0, 50.0, 18, 5)
            ),
            goals = listOf(
                GoalItem("g-1", "Viaje", 200.0, 500.0, "plane", 0xFF2563EBL, "")
            )
        )
        val touched = mutableListOf<CreditCardItem>()
        val ccTx = TransactionItem(10L, "Tienda", "compras", "2026-05-04", "10:00", -40.0, "Crédito •• 9042", txType = "expense", cardId = "cc-1")
        val afterCc = MoMoneyQuickRecordEngine.applyTransactionImpact(baseState, ccTx, +1.0, touched)
        assertEquals(90.0, afterCc.creditCards.first().balance, 0.001)
        assertEquals(300.0, afterCc.accounts.everyday, 0.001)

        val goalTx = TransactionItem(11L, "Aporte meta", "ahorro", "2026-05-04", "10:05", -60.0, "Débito •• 4821", txType = "transfer", goalId = "g-1")
        val afterGoal = MoMoneyQuickRecordEngine.applyTransactionImpact(afterCc, goalTx, +1.0, touched)
        assertEquals(240.0, afterGoal.accounts.everyday, 0.001)
        assertEquals(160.0, afterGoal.accounts.savings, 0.001)
        assertEquals(260.0, afterGoal.goals.first().current, 0.001)
    }

    @Test
    fun `recordQuickEntryFromOutside persists transaction and queues cloud sync`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = MoMoneyRepository(context)
        repo.saveActiveUid("test-uid")
        repo.clearPendingCloudTxIds()
        repo.clearPendingCloudCardIds()
        repo.save(
            createEmptyState(currency = "PEN", exchangeRate = 3.5, everyday = 100.0),
            "test-uid"
        )

        val outcome = MoMoneyQuickRecordEngine.recordQuickEntryFromOutside(
            context = context,
            isExpense = true,
            displayAmount = 35.0, // 10 USD at 3.5 rate
            categoryKey = "comida",
            accountLabel = "Yape",
            concept = "Almuerzo"
        )

        assertNotNull(outcome)
        val reloaded = repo.load("test-uid")
        assertEquals(1, reloaded.transactions.size)
        assertEquals("Almuerzo", reloaded.transactions.first().name)
        assertEquals(90.0, reloaded.accounts.everyday, 0.001)
        assertTrue(repo.getPendingCloudTxIds().contains(outcome!!.transaction.id.toString()))
    }

    @Test
    fun `discreet mode masks ui amounts while raw formatMoney stays numeric`() {
        val discreetPen = createEmptyState(currency = "PEN", exchangeRate = 3.5).copy(
            userProfile = UserProfile(discreetMode = true)
        )
        assertEquals("S/ ••••", MoMoneyCalculations.formatUiMoney(discreetPen, 100.0))
        assertEquals("S/ ••••", MoMoneyCalculations.formatUiSignedMoney(discreetPen, -25.0))
        assertEquals("S/ 350", MoMoneyCalculations.formatMoney(discreetPen, 100.0))

        val visibleUsd = discreetPen.copy(
            currency = "USD",
            exchangeRate = 1.0,
            userProfile = UserProfile(discreetMode = false)
        )
        assertEquals("$100", MoMoneyCalculations.formatUiMoney(visibleUsd, 100.0))
        assertEquals("+$25", MoMoneyCalculations.formatUiSignedMoney(visibleUsd, 25.0))
    }

    @Test
    fun `internal account transfers and savings card payments apply and revert cleanly`() {
        val pair = MoMoneyQuickRecordEngine.parseInternalTransferPair("Diario -> Ahorros")
        assertNotNull(pair)
        assertEquals("everyday", pair!!.first)
        assertEquals("savings", pair.second)

        val base = createEmptyState(
            currency = "USD",
            exchangeRate = 1.0,
            everyday = 400.0,
            savings = 250.0,
            invested = 100.0
        ).copy(
            creditCards = listOf(
                CreditCardItem("cc-1", "Platinum", "Mo", "Visa", "9042", "•••• 9042", "11/28", "418", 1500.0, 180.0, 18, 5)
            )
        )
        val touched = mutableListOf<CreditCardItem>()

        // Diario -> Ahorros (120)
        val xfer1 = TransactionItem(
            id = 201L,
            name = "Ahorros",
            cat = "ahorro",
            dateISO = "2026-05-10",
            time = "11:00",
            amount = -120.0,
            account = "Diario -> Ahorros",
            txType = "transfer"
        )
        val afterXfer1 = MoMoneyQuickRecordEngine.applyTransactionImpact(base, xfer1, +1.0, touched)
        assertEquals(280.0, afterXfer1.accounts.everyday, 0.001)
        assertEquals(370.0, afterXfer1.accounts.savings, 0.001)

        // Revert Diario -> Ahorros
        val revertedXfer1 = MoMoneyQuickRecordEngine.applyTransactionImpact(afterXfer1, xfer1, -1.0, touched)
        assertEquals(400.0, revertedXfer1.accounts.everyday, 0.001)
        assertEquals(250.0, revertedXfer1.accounts.savings, 0.001)

        // Pay credit card from Ahorros (80)
        val payFromSavings = TransactionItem(
            id = 202L,
            name = "Pago Platinum",
            cat = "deudas",
            dateISO = "2026-05-11",
            time = "12:00",
            amount = -80.0,
            account = "Ahorros",
            txType = "transfer",
            cardId = "cc-1"
        )
        val afterPay = MoMoneyQuickRecordEngine.applyTransactionImpact(afterXfer1, payFromSavings, +1.0, touched)
        assertEquals(290.0, afterPay.accounts.savings, 0.001)
        assertEquals(100.0, afterPay.creditCards.first().balance, 0.001)

        // Migration v3 -> latest preserves privacy toggles cleanly
        val v3State = afterPay.copy(schemaVersion = 3, userProfile = UserProfile(discreetMode = true, biometricLockEnabled = true))
        val migratedLatest = MoMoneyStateMigration.migrateState(v3State)
        assertEquals(MoMoneyStateMigration.CURRENT_SCHEMA_VERSION, migratedLatest.schemaVersion)
        assertTrue(migratedLatest.userProfile.discreetMode)
        assertTrue(migratedLatest.userProfile.biometricLockEnabled)
    }

    @Test
    fun v150_customCategoriesInFlow_recurringAlerts_andSplitCurrencyBalances() {
        val customCat = CustomCategory(id = "mascotas", label = "Mascotas", colorHex = 0xFF10B981L, isIncome = false)
        val ym = MoMoneyCalculations.currentYearMonth()
        val today = MoMoneyCalculations.todayIso()
        val dueDay = MoMoneyCalculations.currentDayOfMonth()

        val state = createEmptyState(
            currency = "PEN",
            exchangeRate = 3.50,
            userProfile = UserProfile(alertSubscriptionsDue = true)
        ).copy(
            accounts = AccountsState(
                splitByCurrency = true,
                everydayPen = 350.0, // = 100 USD
                everydayUsd = 50.0,  // total = 150 USD
                everyday = 150.0
            ),
            customCategories = listOf(customCat),
            transactions = listOf(
                TransactionItem(
                    id = 9001L,
                    name = "Veterinaria",
                    cat = "mascotas",
                    dateISO = "$ym-01",
                    time = "10:00",
                    amount = -20.0, // S/ 70 at TC 3.50
                    account = "Débito •• 4821",
                    txType = "expense"
                )
            ),
            recurringRules = listOf(
                RecurringRule(
                    id = "rec-1",
                    title = "Alquiler",
                    isIncome = false,
                    amount = 300.0,
                    categoryId = "hogar",
                    account = "Débito •• 4821",
                    dayOfMonth = dueDay,
                    lastAppliedMonth = "",
                    active = true
                )
            )
        )

        // 1. Flow includes custom category spending
        val flow = MoMoneyCalculations.getFlowStats(state, ym)
        assertEquals(20.0, flow.outputs["mascotas"] ?: 0.0, 0.001)
        assertEquals(20.0, flow.totalExpenses, 0.001)

        // 2. Alert engine emits RECURRING_DUE for pending recurring rule due today
        val alerts = MoMoneyAlertEngine.evaluateAlerts(state)
        assertTrue(alerts.any { it.kind == AlertKind.RECURRING_DUE && it.targetScreen == AppScreen.HOME })

        // 3. Real PEN/USD adjustment when splitByCurrency = true
        val touched = mutableListOf<CreditCardItem>()
        val afterPenExp = MoMoneyQuickRecordEngine.applyTransactionImpact(
            state,
            TransactionItem(
                id = 9002L,
                name = "Compra soles",
                cat = "comida",
                dateISO = today,
                time = "12:00",
                amount = -20.0, // S/ 70 at TC 3.50
                account = "Yape",
                txType = "expense"
            ),
            +1.0,
            touched
        )
        assertEquals(280.0, afterPenExp.accounts.everydayPen, 0.01)
        assertEquals(50.0, afterPenExp.accounts.everydayUsd, 0.01)
        assertEquals(130.0, afterPenExp.accounts.everyday, 0.01)

        // Switch to USD and verify USD bucket updates independently
        val afterUsdExp = MoMoneyQuickRecordEngine.applyTransactionImpact(
            afterPenExp.copy(currency = "USD"),
            TransactionItem(
                id = 9003L,
                name = "Compra dólares",
                cat = "compras",
                dateISO = today,
                time = "12:05",
                amount = -15.0,
                account = "Yape",
                txType = "expense"
            ),
            +1.0,
            touched
        )
        assertEquals(280.0, afterUsdExp.accounts.everydayPen, 0.01)
        assertEquals(35.0, afterUsdExp.accounts.everydayUsd, 0.01)
        assertEquals(115.0, afterUsdExp.accounts.everyday, 0.01)
    }

    @Test
    fun `debit card edits and Yape or Plin wallet links persist across repository reload`() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val repo = MoMoneyRepository(ctx)
        val extraDebit = CreditCardItem(
            id = "cc-debit-1",
            alias = "Cuenta Sueldo",
            bank = "Interbank",
            network = "Visa",
            last4 = "7788",
            fullNumber = "•••• •••• •••• 7788",
            expiry = "09/29",
            cvv = "•••",
            limit = 500.0,
            balance = 0.0,
            cutoffDay = 18,
            dueDay = 5,
            cardType = "debit",
            linkedWallet = "plin"
        )
        val updated = createEmptyState().copy(
            debitBank = "BBVA",
            debitLast4 = "9123",
            debitExpiry = "11/30",
            debitWallet = "plin",
            creditCards = listOf(extraDebit)
        )
        repo.save(updated, "uid-debit-test")

        val reloaded = repo.load("uid-debit-test")
        assertEquals("BBVA", reloaded.debitBank)
        assertEquals("9123", reloaded.debitLast4)
        assertEquals("11/30", reloaded.debitExpiry)
        assertEquals("plin", reloaded.debitWallet)
        assertEquals(1, reloaded.creditCards.size)
        assertEquals("debit", reloaded.creditCards.first().cardType)
        assertEquals("plin", reloaded.creditCards.first().linkedWallet)
    }

    @Test
    fun `widget quick record respects Plin wallet, debit card type, and updates remote views`() {
        val ctx = ApplicationProvider.getApplicationContext<Context>()
        val repo = MoMoneyRepository(ctx)
        repo.saveActiveUid("uid-widget-sync")
        repo.clearPendingCloudTxIds()
        repo.clearPendingCloudCardIds()

        val debitCard = CreditCardItem(
            id = "cc-deb-1",
            alias = "Débito BBVA",
            bank = "BBVA",
            network = "Visa",
            last4 = "5511",
            fullNumber = "•••• •••• •••• 5511",
            expiry = "08/30",
            cvv = "•••",
            limit = 500.0,
            balance = 0.0,
            cutoffDay = 18,
            dueDay = 5,
            cardType = "debit",
            linkedWallet = "plin"
        )
        val initial = createEmptyState(currency = "PEN", exchangeRate = 3.5, everyday = 100.0).copy(
            debitWallet = "plin",
            debitLast4 = "9123",
            widgetMethod = "",
            creditCards = listOf(debitCard)
        )
        repo.save(initial, "uid-widget-sync")

        // 1. Blank account falls back to active wallet (Plin)
        val plinOutcome = MoMoneyQuickRecordEngine.recordQuickEntryFromOutside(
            context = ctx,
            isExpense = true,
            displayAmount = 35.0, // 10 USD
            categoryKey = "comida",
            accountLabel = "",
            concept = "Almuerzo Plin"
        )
        assertNotNull(plinOutcome)
        assertEquals("Plin", plinOutcome!!.transaction.account)
        assertEquals(90.0, plinOutcome.updatedState.accounts.everyday, 0.001)

        // 2. Paying with a debit card inside creditCards deducts everyday balance, not card debt
        val debOutcome = MoMoneyQuickRecordEngine.recordQuickEntryFromOutside(
            context = ctx,
            isExpense = true,
            displayAmount = 35.0, // 10 USD
            categoryKey = "compras",
            accountLabel = "Débito •• 5511",
            cardId = "cc-deb-1",
            concept = "Farmacia"
        )
        assertNotNull(debOutcome)
        assertEquals("Débito •• 5511", debOutcome!!.transaction.account)
        assertEquals(80.0, debOutcome.updatedState.accounts.everyday, 0.001)
        assertEquals(0.0, debOutcome.updatedState.creditCards.first().balance, 0.001)

        // 3. Compact & Wide RemoteViews build cleanly with active state
        assertNotNull(com.example.widget.MoMoneyWidgetBridge.buildCompactRemoteViews(ctx, debOutcome.updatedState))
        assertNotNull(com.example.widget.MoMoneyWidgetBridge.buildWideRemoteViews(ctx, debOutcome.updatedState))
    }
}

