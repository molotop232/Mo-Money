package com.example.data

import androidx.compose.ui.graphics.Color
import com.squareup.moshi.JsonClass

enum class AppScreen {
    HOME,
    BUDGETS,
    FLOW,
    ACTIVITY,
    CALENDAR,
    AHEAD,
    CARDS,
    GOALS,
    LOANS,
    SUBSCRIPTIONS,
    EXPORT,
    WIDGET
}

enum class CurrencyCode(val code: String, val symbol: String) {
    PEN("PEN", "S/"),
    USD("USD", "$")
}

data class CategoryInfo(
    val id: String,
    val label: String,
    val shortLabel: String,
    val color: Color,
    val bgColor: Color,
    val iconName: String
)

object MoMoneyCategories {
    val ALL: Map<String, CategoryInfo> = linkedMapOf(
        "hogar" to CategoryInfo("hogar", "Hogar", "Hogar", Color(0xFF3F3F46), Color(0xFFE4E4E7), "home"),
        "comida" to CategoryInfo("comida", "Comida", "Comida", Color(0xFFEA580C), Color(0xFFFFEDD5), "utensils"),
        "compras" to CategoryInfo("compras", "Compras", "Compras", Color(0xFFDC2626), Color(0xFFFEE2E2), "bag"),
        "ocio" to CategoryInfo("ocio", "Ocio", "Ocio", Color(0xFF7C3AED), Color(0xFFEDE9FE), "ticket"),
        "transporte" to CategoryInfo("transporte", "Transporte", "Transp.", Color(0xFF2563EB), Color(0xFFDBEAFE), "bus"),
        "grifo" to CategoryInfo("grifo", "Grifo", "Grifo", Color(0xFFD97706), Color(0xFFFEF3C7), "fuel"),
        "suscripciones" to CategoryInfo("suscripciones", "Suscripciones", "Suscr.", Color(0xFF0D9488), Color(0xFFCCFBF1), "repeat"),
        "ahorro" to CategoryInfo("ahorro", "Ahorrado", "Ahorro", Color(0xFFE11D48), Color(0xFFFFE4E6), "piggy"),
        "invested" to CategoryInfo("invested", "Invertido", "Invertido", Color(0xFF059669), Color(0xFFD1FAE5), "trend"),
        "disponible" to CategoryInfo("disponible", "Disponible", "Disponible", Color(0xFF6B7280), Color(0xFFF3F4F6), "wallet"),
        "salario" to CategoryInfo("salario", "Salario", "Salario", Color(0xFF126646), Color(0xFFCCF2E2), "wallet"),
        "estudio" to CategoryInfo("estudio", "Estudio / Extra", "Extra", Color(0xFF15803D), Color(0xFFDCFCE7), "briefcase"),
        "prestamo" to CategoryInfo("prestamo", "Préstamo", "Préstamo", Color(0xFF4F46E5), Color(0xFFE0E7FF), "handshake")
    )

    val BUDGET_KEYS = listOf("hogar", "comida", "grifo", "compras", "ocio", "transporte", "suscripciones")
    val FLOW_KEYS = listOf("hogar", "comida", "grifo", "compras", "ocio", "transporte", "suscripciones", "ahorro", "invested", "disponible")
    val ACTIVITY_FILTER_KEYS = BUDGET_KEYS + listOf("salario", "estudio", "prestamo")

    @Volatile
    private var customMap: Map<String, CategoryInfo> = emptyMap()

    fun syncCustom(customCategories: List<CustomCategory>) {
        customMap = customCategories.associate { c ->
            val tint = Color(c.colorHex)
            c.id to CategoryInfo(
                id = c.id,
                label = c.label,
                shortLabel = c.label.take(10),
                color = tint,
                bgColor = tint.copy(alpha = 0.16f),
                iconName = c.iconName.ifBlank { if (c.isIncome) "wallet" else "bag" }
            )
        }
    }

    fun expenseKeys(customCategories: List<CustomCategory> = emptyList()): List<String> =
        BUDGET_KEYS + customCategories.filter { !it.isIncome }.map { it.id }

    fun incomeKeys(customCategories: List<CustomCategory> = emptyList()): List<String> =
        listOf("salario", "estudio", "prestamo") + customCategories.filter { it.isIncome }.map { it.id }

    fun activityFilterKeys(customCategories: List<CustomCategory> = emptyList()): List<String> =
        ACTIVITY_FILTER_KEYS + customCategories.map { it.id }

    const val DAYS_LEFT_IN_DEC = 7
    const val TODAY_ISO = "2026-12-24"

    fun get(id: String): CategoryInfo = ALL[id] ?: customMap[id] ?: ALL.getValue("compras")
}

@JsonClass(generateAdapter = true)
data class CustomCategory(
    val id: String,
    val label: String,
    val colorHex: Long = 0xFF6366F1L,
    val isIncome: Boolean = false,
    val iconName: String = "bag"
)

@JsonClass(generateAdapter = true)
data class RecurringRule(
    val id: String,
    val title: String,
    val isIncome: Boolean = false,
    val amount: Double = 0.0, // USD base
    val categoryId: String = "hogar",
    val account: String = "Débito •• 4821",
    val dayOfMonth: Int = 1, // 1..31
    val lastAppliedMonth: String = "", // e.g. "2026-12"
    val active: Boolean = true,
    val note: String = ""
)

@JsonClass(generateAdapter = true)
data class CustomSavingsFund(
    val id: String,
    val name: String,
    val amount: Double // USD base
)

@JsonClass(generateAdapter = true)
data class AccountsState(
    val everyday: Double = 2843.00,
    val savings: Double = 14390.00,
    val invested: Double = 26179.50,
    val savingsName: String = "Ahorros",
    val investedName: String = "Invertido",
    val customSavingsFunds: List<CustomSavingsFund> = emptyList(),
    val splitByCurrency: Boolean = false,
    val everydayPen: Double = 0.0,
    val everydayUsd: Double = 0.0,
    val savingsPen: Double = 0.0,
    val savingsUsd: Double = 0.0,
    val investedPen: Double = 0.0,
    val investedUsd: Double = 0.0
)

@JsonClass(generateAdapter = true)
data class SankeyAllocations(
    val ahorro: Double = 1100.0,
    val invested: Double = 600.0
)

@JsonClass(generateAdapter = true)
data class WhatIfFlags(
    val flightsMarch: Boolean = false,
    val tenLessDay: Boolean = false,
    val stopGym: Boolean = false,
    val noStudioWork: Boolean = false
)

@JsonClass(generateAdapter = true)
data class GoalContribution(
    val id: String = "",
    val dateISO: String = MoMoneyCalculations.todayIso(),
    val amount: Double = 0.0, // USD base
    val note: String = ""
)

@JsonClass(generateAdapter = true)
data class TransactionItem(
    val id: Long,
    val name: String,
    val cat: String,
    val dateISO: String,
    val time: String,
    val amount: Double, // USD base (negative = expense/outflow, positive = income/inflow)
    val account: String,
    val txType: String = "", // "expense" | "income" | "transfer" (blank infers from sign)
    val notes: String = "",
    val isSubscription: Boolean = false,
    val subscriptionId: String? = null,
    val cardId: String? = null,
    val goalId: String? = null,
    val loanId: String? = null
) {
    fun resolvedType(): String = when {
        txType == "transfer" -> "transfer"
        txType == "income" -> "income"
        txType == "expense" -> "expense"
        amount > 0 -> "income"
        else -> "expense"
    }
}

@JsonClass(generateAdapter = true)
data class CreditCardItem(
    val id: String,
    val alias: String,
    val bank: String,
    val network: String,
    val last4: String,
    val fullNumber: String,
    val expiry: String,
    val cvv: String,
    val limit: Double, // USD base
    val balance: Double, // USD base
    val cutoffDay: Int,
    val dueDay: Int,
    val frozen: Boolean = false,
    val revealed: Boolean = false,
    val paletteKey: String = "indigo",
    val cardType: String = "credit", // "credit" | "debit"
    val linkedWallet: String = "" // "" | "yape" | "plin"
)

@JsonClass(generateAdapter = true)
data class GoalItem(
    val id: String,
    val name: String,
    val current: Double, // USD base
    val target: Double, // USD base
    val icon: String,
    val colorHex: Long,
    val note: String,
    val custom: Boolean = false,
    val contributions: List<GoalContribution> = emptyList()
)

@JsonClass(generateAdapter = true)
data class LoanItem(
    val id: String,
    val type: String, // "lent" | "borrowed"
    val person: String,
    val amount: Double, // USD base
    val paid: Double, // USD base
    val dueDate: String,
    val note: String,
    val settled: Boolean = false,
    val personAvatar: String = "neutral" // "male" | "female" | "neutral"
)

@JsonClass(generateAdapter = true)
data class UserProfile(
    val nickname: String = "",
    val avatarIcon: String = "initials", // "initials" | "rocket" | "spark" | "crown" | "star" | "heart" | "bolt" | "compass" | "smile" | "shield" | "trend" | "custom"
    val customEmoji: String = "",
    val avatarColorKey: String = "ocean", // "ocean" | "emerald" | "violet" | "sunset" | "rose" | "obsidian"
    val accentKey: String = "obsidian", // "obsidian" | "emerald" | "sapphire" | "violet" | "amber"
    val showCents: Boolean = true,
    val compactCards: Boolean = false,
    val mainGoal: String = "",
    val topSpendCats: List<String> = emptyList(),
    val payFrequency: String = "monthly",
    val monthlyIncomeEstimate: Double = 0.0, // in active display currency during onboarding
    val preferredLogMethod: String = "quick",
    val alertLoansDue: Boolean = true,
    val alertSubscriptionsDue: Boolean = true,
    val alertBudgetNearLimit: Boolean = true,
    val alertCreditCardsDue: Boolean = true,
    val budgetAlertThresholdPct: Int = 80,
    val discreetMode: Boolean = false,
    val biometricLockEnabled: Boolean = false
)

@JsonClass(generateAdapter = true)
data class SubscriptionItem(
    val id: String,
    val name: String,
    val providerKey: String = "other",
    val category: String = "streaming", // "streaming" | "musica" | "servicios" | "internet" | "telefonia" | "otros"
    val amount: Double, // USD base
    val billingDay: Int = 1, // 1..31 recurring day of month
    val billingCycle: String = "monthly", // "monthly" | "yearly"
    val billingMonth: Int = 12, // 1..12 (used when yearly)
    val paidMonths: List<String> = emptyList(), // e.g. ["2026-12"]
    val account: String = "Débito •• 4821",
    val cardId: String? = null,
    val colorHex: Long = 0xFF0D9488L,
    val note: String = "",
    val active: Boolean = true
)

@JsonClass(generateAdapter = true)
data class MoMoneyState(
    val currency: String = "PEN",
    val exchangeRate: Double = 3.49,
    val screen: String = AppScreen.HOME.name,
    val summaryPeriod: String = "week", // "week" | "month"
    val selectedBudgetKey: String = "comida",
    val selectedFlowKey: String = "comida",
    val activitySearch: String = "",
    val activityType: String = "all", // "all" | "expense" | "income"
    val activityCat: String = "all",
    val calYear: Int = MoMoneyCalculations.currentYear(),
    val calMonth: Int = MoMoneyCalculations.currentMonth0(), // 0-indexed
    val calSelectedDate: String = MoMoneyCalculations.todayIso(),
    val selectedBudgetMonth: String = MoMoneyCalculations.currentYearMonth(),
    val selectedFlowMonth: String = MoMoneyCalculations.currentYearMonth(),
    val loanFilter: String = "all", // "all" | "lent" | "borrowed" | "paid"
    val aheadHorizon: Int = 90,
    val aheadCursorIdx: Int = 21,
    val whatIf: WhatIfFlags = WhatIfFlags(),
    val accounts: AccountsState = AccountsState(),
    val sankeyAllocations: SankeyAllocations = SankeyAllocations(),
    val budgetLimits: Map<String, Double> = defaultBudgetLimits(),
    val worthData: List<Double> = defaultWorthData(),
    val transactions: List<TransactionItem> = defaultTransactions(),
    val cardTab: String = "debit", // "debit" | "credit"
    val cardFrozen: Boolean = false,
    val cardRevealed: Boolean = false,
    val debitWallet: String = "yape", // "yape" | "plin"
    val debitBank: String = "Banco principal",
    val debitLast4: String = "4821",
    val debitExpiry: String = "",
    val activeCreditCardIdx: Int = 0,
    val creditCards: List<CreditCardItem> = defaultCreditCards(),
    val goals: List<GoalItem> = defaultGoals(),
    val loans: List<LoanItem> = defaultLoans(),
    val subscriptions: List<SubscriptionItem> = defaultSubscriptions(),
    val exportRange: String = "all", // "all" | "month" | "week"
    val widgetSize: String = "expanded", // "compact" | "expanded"
    val widgetMode: String = "expense", // "expense" | "income"
    val widgetAmount: Double = 15.0, // in active display currency
    val widgetCategory: String = "comida",
    val widgetMethod: String = "Yape",
    val widgetConcept: String = "",
    val customCategories: List<CustomCategory> = emptyList(),
    val recurringRules: List<RecurringRule> = emptyList(),
    val darkMode: Boolean = false,
    val userProfile: UserProfile = UserProfile(),
    val schemaVersion: Int = MoMoneyStateMigration.CURRENT_SCHEMA_VERSION
) {
    val currencyCode: CurrencyCode
        get() = if (currency == "USD") CurrencyCode.USD else CurrencyCode.PEN

    val currentScreen: AppScreen
        get() = AppScreen.entries.firstOrNull { it.name == screen } ?: AppScreen.HOME

    fun resolvedBudgetMonth(): String =
        selectedBudgetMonth.takeIf { Regex("^\\d{4}-\\d{2}$").matches(it) }
            ?: MoMoneyCalculations.currentYearMonth()

    fun resolvedFlowMonth(): String =
        selectedFlowMonth.takeIf { Regex("^\\d{4}-\\d{2}$").matches(it) }
            ?: MoMoneyCalculations.currentYearMonth()
}

fun defaultBudgetLimits(): Map<String, Double> = linkedMapOf(
    "hogar" to 1800.0,
    "comida" to 900.0,
    "grifo" to 120.0,
    "compras" to 500.0,
    "ocio" to 400.0,
    "transporte" to 240.0,
    "suscripciones" to 100.0
)

fun defaultWorthData(): List<Double> = listOf(
    40.2, 40.3, 40.5, 40.7, 40.6, 40.9, 41.2, 41.4, 41.6, 41.9, 42.2, 42.5, 42.8, 43.1, 43.4
)

fun defaultTransactions(): List<TransactionItem> = listOf(
    TransactionItem(101, "Café Lumen", "comida", "2026-12-24", "08:52", -24.50, "Débito •• 4821"),
    TransactionItem(102, "Paper Daily", "suscripciones", "2026-12-24", "06:00", -12.00, "Débito •• 4821"),
    TransactionItem(103, "Norr Groceries", "comida", "2026-12-23", "18:24", -182.00, "Débito •• 4821"),
    TransactionItem(104, "White & Paper", "compras", "2026-12-23", "16:10", -64.00, "Crédito •• 9042"),
    TransactionItem(105, "Osteria Nove", "comida", "2026-12-22", "20:15", -118.00, "Crédito •• 9042"),
    TransactionItem(106, "Cabify / Metro", "transporte", "2026-12-21", "09:05", -36.00, "Débito •• 4821"),
    TransactionItem(107, "Almuerzo ejecutivo", "comida", "2026-12-20", "13:30", -48.00, "Débito •• 4821"),
    TransactionItem(108, "Cine Lux", "ocio", "2026-12-19", "19:40", -68.00, "Débito •• 4821"),
    TransactionItem(109, "Proyecto Freelance", "estudio", "2026-12-18", "11:20", 1250.00, "Depósito directo"),
    TransactionItem(110, "Supermercado Wong", "comida", "2026-12-16", "17:45", -165.50, "Débito •• 4821"),
    TransactionItem(111, "Salario Diciembre", "salario", "2026-12-15", "07:00", 5400.00, "Depósito directo"),
    TransactionItem(112, "Ropa de verano", "compras", "2026-12-14", "15:10", -240.00, "Crédito •• 9042"),
    TransactionItem(113, "Grifo / Gasolina", "grifo", "2026-12-12", "14:20", -94.00, "Débito •• 4821"),
    TransactionItem(114, "Concierto acústico", "ocio", "2026-12-11", "21:00", -145.00, "Crédito •• 9042"),
    TransactionItem(115, "Tienda Norte Tech", "compras", "2026-12-08", "15:50", -222.00, "Crédito •• 9042"),
    TransactionItem(116, "Restaurante La Mar", "comida", "2026-12-06", "14:00", -98.00, "Débito •• 4821"),
    TransactionItem(117, "Luz e Internet fibra", "hogar", "2026-12-05", "10:15", -160.00, "Débito •• 4821"),
    TransactionItem(118, "Taxi aeropuerto", "transporte", "2026-12-04", "06:30", -56.00, "Débito •• 4821"),
    TransactionItem(119, "Streamify + Cloud", "suscripciones", "2026-12-03", "00:05", -82.00, "Débito •• 4821"),
    TransactionItem(120, "Alquiler diciembre", "hogar", "2026-12-01", "08:00", -1620.00, "Débito •• 4821")
)

fun defaultCreditCards(): List<CreditCardItem> = listOf(
    CreditCardItem(
        id = "cc-1",
        alias = "Mo Platinum",
        bank = "Mo Bank",
        network = "Visa",
        last4 = "9042",
        fullNumber = "4532 8910 3312 9042",
        expiry = "11/28",
        cvv = "418",
        limit = 6000.0,
        balance = 1420.50,
        cutoffDay = 18,
        dueDay = 5,
        frozen = false,
        revealed = false,
        paletteKey = "indigo"
    )
)

fun defaultGoals(): List<GoalItem> = listOf(
    GoalItem("emergency", "Fondo de emergencia", 8400.0, 10000.0, "shield", 0xFF0D9488L, "Colchón de 6 meses", false),
    GoalItem("japan", "Viaje a Japón", 4190.0, 5500.0, "plane", 0xFF2563EBL, "Abril 2027", false),
    GoalItem("laptop", "Nueva Laptop", 1800.0, 2400.0, "laptop", 0xFF7C3AEDL, "Renovación trabajo", false)
)

fun defaultLoans(): List<LoanItem> = listOf(
    LoanItem("ln-1", "lent", "Carlos Mendoza", 350.0, 100.0, "2027-01-15", "Reparación de auto", false, "male"),
    LoanItem("ln-2", "lent", "Lucía Paredes", 180.0, 180.0, "2026-12-20", "Entradas concierto", true, "female"),
    LoanItem("ln-3", "borrowed", "Hermano (Diego)", 260.0, 60.0, "2027-01-30", "Pasaje aéreo compartido", false, "male")
)

fun defaultSubscriptions(): List<SubscriptionItem> = listOf(
    SubscriptionItem("sub-luz", "Luz (Enel)", "luz", "servicios", 38.00, 5, "monthly", 12, listOf("2026-12"), "Débito •• 4821", null, 0xFFEAB308L, "Recibo mensual de energía"),
    SubscriptionItem("sub-disney", "Disney+", "disney", "streaming", 9.00, 12, "monthly", 12, listOf("2026-12"), "Crédito •• 9042", "cc-1", 0xFF113CCFL, "Plan Estándar"),
    SubscriptionItem("sub-agua", "Agua (Sedapal)", "agua", "servicios", 18.50, 15, "monthly", 12, listOf("2026-12"), "Débito •• 4821", null, 0xFF0EA5E9L, "Recibo mensual de agua"),
    SubscriptionItem("sub-icloud", "iCloud+", "icloud", "otros", 2.99, 18, "monthly", 12, listOf("2026-12"), "Crédito •• 9042", "cc-1", 0xFF38BDF8L, "200 GB respaldo nube"),
    SubscriptionItem("sub-internet", "Internet Fibra", "internet", "internet", 31.00, 20, "monthly", 12, emptyList(), "Débito •• 4821", null, 0xFF2563EBL, "Fibra óptica 300 Mbps"),
    SubscriptionItem("sub-pospago", "Plan Pospago", "pospago", "telefonia", 16.00, 24, "monthly", 12, emptyList(), "Yape", null, 0xFF10B981L, "Datos ilimitados + llamadas"),
    SubscriptionItem("sub-netflix", "Netflix", "netflix", "streaming", 13.00, 26, "monthly", 12, emptyList(), "Crédito •• 9042", "cc-1", 0xFFE50914L, "Plan Estándar HD"),
    SubscriptionItem("sub-spotify", "Spotify Duo", "spotify", "musica", 6.50, 28, "monthly", 12, emptyList(), "Débito •• 4821", null, 0xFF1DB954L, "Música sin anuncios")
)

fun createInitialState(): MoMoneyState = MoMoneyState()

fun createDemoState(
    currency: String = "PEN",
    exchangeRate: Double = 3.49
): MoMoneyState = MoMoneyState(
    currency = currency,
    exchangeRate = exchangeRate,
    calYear = 2026,
    calMonth = 11,
    calSelectedDate = "2026-12-24",
    selectedBudgetMonth = "2026-12",
    selectedFlowMonth = "2026-12"
)

/**
 * Clean blank slate for real paying customers starting with their own personal finances.
 * Zero demo transactions, cards, goals, loans, or subscriptions are seeded.
 */
fun createEmptyState(
    currency: String = "PEN",
    exchangeRate: Double = 3.49,
    everyday: Double = 0.0,
    savings: Double = 0.0,
    invested: Double = 0.0,
    budgetLimits: Map<String, Double> = defaultBudgetLimits(),
    userProfile: UserProfile = UserProfile()
): MoMoneyState {
    val totalWorthK = ((everyday + savings + invested) / 1000.0).coerceAtLeast(0.0)
    return MoMoneyState(
        currency = currency,
        exchangeRate = exchangeRate.coerceIn(0.5, 20.0),
        accounts = AccountsState(
            everyday = everyday.coerceAtLeast(0.0),
            savings = savings.coerceAtLeast(0.0),
            invested = invested.coerceAtLeast(0.0)
        ),
        sankeyAllocations = SankeyAllocations(ahorro = 0.0, invested = 0.0),
        budgetLimits = budgetLimits,
        worthData = listOf(totalWorthK, totalWorthK),
        transactions = emptyList(),
        creditCards = emptyList(),
        goals = emptyList(),
        loans = emptyList(),
        subscriptions = emptyList(),
        activeCreditCardIdx = 0,
        userProfile = userProfile
    )
}

