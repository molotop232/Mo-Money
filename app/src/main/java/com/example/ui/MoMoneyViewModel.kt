package com.example.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiParseUiState
import com.example.data.AppScreen
import com.example.data.CreditCardItem
import com.example.data.ExportHelper
import com.example.data.GoalContribution
import com.example.data.GoalItem
import com.example.data.LoanItem
import com.example.data.MoMoneyAiParser
import com.example.data.MoMoneyAlertEngine
import com.example.data.MoMoneyCalculations
import com.example.data.MoMoneyCategories
import com.example.data.MoMoneyCloudRepository
import com.example.data.MoMoneyQuickRecordEngine
import com.example.data.MoMoneyRepository
import com.example.data.MoMoneyState
import com.example.data.MoMoneyStateMigration
import com.example.data.MoMoneyUpdateChecker
import com.example.data.ParsedMovementResult
import com.example.data.SubscriptionItem
import com.example.data.TransactionItem
import com.example.data.UpdateCheckResult
import com.example.data.UserProfile
import com.example.data.createDemoState
import com.example.data.createEmptyState
import com.example.data.defaultBudgetLimits
import com.example.ui.auth.AuthResult
import com.example.ui.auth.GoogleAuthHelper
import com.example.widget.MoMoneyAlertNotifier
import com.example.widget.MoMoneyWidgetBridge
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

enum class SyncStatus {
    LOCAL_ONLY,
    SIGNING_IN,
    SYNCING,
    SYNCED,
    ERROR
}

enum class AuthGateStatus {
    CHECKING,
    SIGNED_OUT,
    DEMO,
    NEEDS_SETUP,
    READY
}

data class AuthUserUiState(
    val uid: String = "",
    val displayName: String = "",
    val email: String = "",
    val initials: String = "MO"
) {
    val isSignedIn: Boolean get() = uid.isNotBlank()
}

data class CloudUiState(
    val user: AuthUserUiState = AuthUserUiState(),
    val status: SyncStatus = SyncStatus.LOCAL_ONLY,
    val authGate: AuthGateStatus = AuthGateStatus.CHECKING,
    val lastSyncedLabel: String = "",
    val lastError: String? = null,
    val databaseId: String = ""
) {
    val isDemo: Boolean get() = authGate == AuthGateStatus.DEMO
}

data class WidgetSystemState(
    val notifEnabled: Boolean = false,
    val lockScreenPublic: Boolean = true,
    val placedWidgetsCount: Int = 0,
    val hasPermission: Boolean = true,
    val pinSupported: Boolean = false
)

sealed interface ActiveSheet {
    data object None : ActiveSheet
    data class QuickAddTransaction(
        val defaultDateISO: String = MoMoneyCalculations.todayIso(),
        val defaultIsExpense: Boolean = true
    ) : ActiveSheet
    data class EditTransaction(val txId: Long) : ActiveSheet
    data class TransactionDetail(val txId: Long) : ActiveSheet
    data object QuickWidget : ActiveSheet
    data object ExchangeRate : ActiveSheet
    data object EditAccounts : ActiveSheet
    data class TransferAccounts(
        val defaultFrom: String = "everyday",
        val defaultTo: String = "savings"
    ) : ActiveSheet
    data class EditBudget(val categoryKey: String) : ActiveSheet
    data object EditAllBudgets : ActiveSheet
    data object PayCreditCard : ActiveSheet
    data object EditDebitCard : ActiveSheet
    data object AddCreditCard : ActiveSheet
    data class EditCreditCard(val cardId: String) : ActiveSheet
    data object AddGoal : ActiveSheet
    data class ContributeGoal(val goalId: String, val initialIsWithdraw: Boolean = false) : ActiveSheet
    data class EditGoal(val goalId: String) : ActiveSheet
    data class AddLoan(val defaultDueDate: String = MoMoneyCalculations.addDaysIso(MoMoneyCalculations.todayIso(), 30)) : ActiveSheet
    data class PayLoan(val loanId: String) : ActiveSheet
    data class AddEditSubscription(
        val subscriptionId: String? = null,
        val defaultBillingDay: Int = MoMoneyCalculations.currentDayOfMonth()
    ) : ActiveSheet
    data class PaySubscription(
        val subscriptionId: String,
        val yearMonth: String
    ) : ActiveSheet
    data object ProfileSync : ActiveSheet
    data object Notifications : ActiveSheet
    data object Settings : ActiveSheet
    data object ConfirmReset : ActiveSheet
    data object NavigationMenu : ActiveSheet
    data object ManageCategories : ActiveSheet
    data object ManageRecurring : ActiveSheet
    data class BatchReceiptImport(val uris: List<Uri>) : ActiveSheet
}

class MoMoneyViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = MoMoneyRepository(application)
    private val cloudRepo = MoMoneyCloudRepository(application)
    private val firebaseAuth: FirebaseAuth = Firebase.auth

    private val _state = MutableStateFlow(
        createEmptyState().copy(darkMode = repository.loadDarkModePreference())
    )
    val state: StateFlow<MoMoneyState> = _state.asStateFlow()

    private val _cloud = MutableStateFlow(
        CloudUiState(
            databaseId = cloudRepo.currentDatabaseId(),
            authGate = AuthGateStatus.CHECKING
        )
    )
    val cloud: StateFlow<CloudUiState> = _cloud.asStateFlow()

    private val _activeSheet = MutableStateFlow<ActiveSheet>(ActiveSheet.None)
    val activeSheet: StateFlow<ActiveSheet> = _activeSheet.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _widgetSystem = MutableStateFlow(WidgetSystemState())
    val widgetSystem: StateFlow<WidgetSystemState> = _widgetSystem.asStateFlow()

    private val _updateManifestUrl = MutableStateFlow(repository.getUpdateManifestUrl())
    val updateManifestUrl: StateFlow<String> = _updateManifestUrl.asStateFlow()

    private val _updateState = MutableStateFlow<UpdateCheckResult>(UpdateCheckResult.Idle)
    val updateState: StateFlow<UpdateCheckResult> = _updateState.asStateFlow()

    private val _updateBannerDismissed = MutableStateFlow(false)
    val updateBannerDismissed: StateFlow<Boolean> = _updateBannerDismissed.asStateFlow()

    private val _aiParseState = MutableStateFlow<AiParseUiState>(AiParseUiState.Idle)
    val aiParseState: StateFlow<AiParseUiState> = _aiParseState.asStateFlow()

    private val _parsedAiDraft = MutableStateFlow<ParsedMovementResult?>(null)
    val parsedAiDraft: StateFlow<ParsedMovementResult?> = _parsedAiDraft.asStateFlow()

    private var toastJob: Job? = null
    private var persistJob: Job? = null
    private var configSyncJob: Job? = null
    private var activeSyncUid: String? = null
    private val syncJobs = mutableListOf<Job>()
    private var authListener: FirebaseAuth.AuthStateListener? = null
    private var autoSignInAttempted = false
    private var lastExternalRevision: Long = repository.getExternalRevision()
    private var pendingLaunchScreen: AppScreen? = null

    private data class PendingDebitOverride(
        val bank: String,
        val last4: String,
        val expiry: String,
        val wallet: String,
        val frozen: Boolean,
        val createdAtMs: Long
    )

    @Volatile
    private var pendingDebitOverride: PendingDebitOverride? = null

    @Volatile
    private var configWriteHoldUntilMs: Long = 0L

    init {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            val current = auth.currentUser
            if (current != null && current.uid.isNotBlank()) {
                attachCloudUser(current)
            } else {
                detachCloudListeners()
                repository.saveActiveUid(null)
                val empty = createEmptyState().copy(darkMode = repository.loadDarkModePreference())
                _state.value = empty
                _cloud.value = CloudUiState(
                    databaseId = cloudRepo.currentDatabaseId(),
                    authGate = AuthGateStatus.SIGNED_OUT
                )
            }
        }
        authListener = listener
        firebaseAuth.addAuthStateListener(listener)
        refreshWidgetSystemStatus()
        if (_updateManifestUrl.value.isNotBlank()) {
            checkForUpdates(silent = true)
        }
    }

    override fun onCleared() {
        authListener?.let { firebaseAuth.removeAuthStateListener(it) }
        detachCloudListeners()
        super.onCleared()
    }

    private fun extractInitials(user: FirebaseUser): String {
        val source = user.displayName?.takeIf { it.isNotBlank() } ?: user.email?.substringBefore("@") ?: "MO"
        val parts = source.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        return when {
            parts.size >= 2 -> "${parts[0].first().uppercaseChar()}${parts[1].first().uppercaseChar()}"
            parts.isNotEmpty() -> parts[0].take(2).uppercase(Locale.ROOT)
            else -> "MO"
        }
    }

    private fun nowTimeLabel(): String {
        val now = Calendar.getInstance()
        return String.format(Locale.US, "%02d:%02d", now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE))
    }

    private fun markSynced() {
        _cloud.update {
            it.copy(
                status = SyncStatus.SYNCED,
                lastSyncedLabel = nowTimeLabel(),
                lastError = null
            )
        }
    }

    private fun markSyncError(message: String) {
        _cloud.update {
            it.copy(
                status = SyncStatus.ERROR,
                lastError = message
            )
        }
    }

    private fun detachCloudListeners() {
        activeSyncUid = null
        configSyncJob?.cancel()
        configSyncJob = null
        configWriteHoldUntilMs = 0L
        pendingDebitOverride = null
        syncJobs.forEach { it.cancel() }
        syncJobs.clear()
    }

    private fun attachCloudUser(user: FirebaseUser) {
        val uid = user.uid
        if (uid.isBlank() || activeSyncUid == uid) return
        detachCloudListeners()
        activeSyncUid = uid

        val uiUser = AuthUserUiState(
            uid = uid,
            displayName = user.displayName.orEmpty().ifBlank { user.email?.substringBefore("@").orEmpty() },
            email = user.email.orEmpty(),
            initials = extractInitials(user)
        )
        _cloud.update {
            it.copy(
                user = uiUser,
                status = SyncStatus.SYNCING,
                authGate = AuthGateStatus.CHECKING,
                lastError = null
            )
        }

        val bootstrapJob = viewModelScope.launch {
            val loadedPair = withContext(Dispatchers.IO) {
                repository.saveActiveUid(uid)
                val loaded = repository.load(uid).copy(darkMode = repository.loadDarkModePreference())
                loaded to repository.getExternalRevision()
            }
            val loaded = loadedPair.first
            val cached = pendingLaunchScreen?.let { target ->
                pendingLaunchScreen = null
                loaded.copy(screen = target.name)
            } ?: loaded
            MoMoneyCategories.syncCustom(cached.customCategories)
            _state.value = cached
            lastExternalRevision = loadedPair.second
            viewModelScope.launch(Dispatchers.IO) {
                MoMoneyWidgetBridge.refreshAll(getApplication(), cached)
                MoMoneyAlertNotifier.evaluateAndDispatchSystemAlerts(getApplication(), cached)
            }
            refreshWidgetSystemStatus()

            val hasRemote = cloudRepo.hasRemoteConfig(uid)
            if (activeSyncUid != uid) return@launch

            when {
                hasRemote.isSuccess && hasRemote.getOrNull() == true -> {
                    _cloud.update { it.copy(authGate = AuthGateStatus.READY) }
                    startSnapshotObservers(uid)
                }
                hasRemote.isSuccess && hasRemote.getOrNull() == false -> {
                    // Brand-new customer: prompt clean personal setup instead of uploading fake demo data
                    _cloud.update {
                        it.copy(
                            status = SyncStatus.SYNCED,
                            authGate = AuthGateStatus.NEEDS_SETUP,
                            lastError = null
                        )
                    }
                }
                else -> {
                    // Network error: enter READY with their own cached data if available, else show setup/retry
                    val hasLocalRecords = cached.transactions.isNotEmpty() ||
                        cached.accounts.everyday > 0.0 ||
                        cached.accounts.savings > 0.0 ||
                        cached.accounts.invested > 0.0 ||
                        cached.goals.isNotEmpty() ||
                        cached.subscriptions.isNotEmpty()
                    markSyncError("Sin conexión con la nube. Trabajando con copia local.")
                    _cloud.update {
                        it.copy(
                            authGate = if (hasLocalRecords) AuthGateStatus.READY else AuthGateStatus.NEEDS_SETUP
                        )
                    }
                }
            }
        }
        syncJobs.add(bootstrapJob)
    }

    private fun startSnapshotObservers(uid: String) {
        syncJobs += viewModelScope.launch {
            cloudRepo.observeUserConfig(uid).collect { cfg ->
                if (cfg == null) return@collect
                if (configSyncJob?.isActive == true || System.currentTimeMillis() < configWriteHoldUntilMs) {
                    return@collect
                }
                val activeOverride = pendingDebitOverride
                val pendingDebit = if (activeOverride != null) {
                    val expired = (System.currentTimeMillis() - activeOverride.createdAtMs) > 15_000L
                    val cfgWallet = if (cfg.debitWallet == "plin") "plin" else "yape"
                    val cfgLast4 = cfg.debitLast4.filter { it.isDigit() }.takeLast(4).padStart(4, '0')
                    val matches = cfgWallet == activeOverride.wallet &&
                        cfg.debitBank == activeOverride.bank &&
                        cfgLast4 == activeOverride.last4 &&
                        cfg.debitExpiry == activeOverride.expiry &&
                        cfg.debitFrozen == activeOverride.frozen
                    if (expired || matches) {
                        pendingDebitOverride = null
                        null
                    } else {
                        activeOverride
                    }
                } else null
                _state.update { current ->
                    val resolvedDebitLast4 = pendingDebit?.last4
                        ?: (cfg.debitLast4.filter { it.isDigit() }.takeLast(4).takeIf { it.length == 4 } ?: current.debitLast4)
                    val customCats = cfg.customCategories.mapNotNull { m ->
                        val id = m["id"] as? String ?: return@mapNotNull null
                        val label = m["label"] as? String ?: return@mapNotNull null
                        val colorHex = (m["colorHex"] as? Number)?.toLong() ?: 0xFF6366F1L
                        val isIncome = (m["isIncome"] as? Boolean) ?: false
                        val iconName = (m["iconName"] as? String) ?: if (isIncome) "wallet" else "bag"
                        com.example.data.CustomCategory(id, label, colorHex, isIncome, iconName)
                    }
                    MoMoneyCategories.syncCustom(customCats)
                    val next = current.copy(
                        currency = if (cfg.currency == "USD") "USD" else "PEN",
                        exchangeRate = cfg.exchangeRate.coerceIn(0.5, 20.0),
                        accounts = current.accounts.copy(
                            everyday = cfg.everyday.coerceAtLeast(0.0),
                            savings = cfg.savings.coerceAtLeast(0.0),
                            invested = cfg.invested.coerceAtLeast(0.0),
                            savingsName = cfg.savingsName.ifBlank { "Ahorros" },
                            investedName = cfg.investedName.ifBlank { "Invertido" },
                            customSavingsFunds = cfg.customSavingsFunds.mapNotNull { m ->
                                val id = m["id"] as? String ?: return@mapNotNull null
                                val name = m["name"] as? String ?: return@mapNotNull null
                                val amt = (m["amount"] as? Number)?.toDouble()?.coerceAtLeast(0.0) ?: 0.0
                                com.example.data.CustomSavingsFund(id = id, name = name, amount = amt)
                            },
                            splitByCurrency = cfg.splitByCurrency,
                            everydayPen = cfg.everydayPen.coerceAtLeast(0.0),
                            everydayUsd = cfg.everydayUsd.coerceAtLeast(0.0),
                            savingsPen = cfg.savingsPen.coerceAtLeast(0.0),
                            savingsUsd = cfg.savingsUsd.coerceAtLeast(0.0),
                            investedPen = cfg.investedPen.coerceAtLeast(0.0),
                            investedUsd = cfg.investedUsd.coerceAtLeast(0.0)
                        ),
                        customCategories = customCats,
                        recurringRules = cfg.recurringRules.mapNotNull { m ->
                            val id = m["id"] as? String ?: return@mapNotNull null
                            val title = m["title"] as? String ?: return@mapNotNull null
                            com.example.data.RecurringRule(
                                id = id,
                                title = title,
                                isIncome = (m["isIncome"] as? Boolean) ?: false,
                                amount = (m["amount"] as? Number)?.toDouble()?.coerceAtLeast(0.0) ?: 0.0,
                                categoryId = (m["categoryId"] as? String) ?: "hogar",
                                account = (m["account"] as? String)?.ifBlank { null } ?: "Débito •• ${resolvedDebitLast4.ifBlank { "4821" }}",
                                dayOfMonth = (m["dayOfMonth"] as? Number)?.toInt()?.coerceIn(1, 31) ?: 1,
                                lastAppliedMonth = (m["lastAppliedMonth"] as? String) ?: "",
                                active = (m["active"] as? Boolean) ?: true,
                                note = (m["note"] as? String) ?: ""
                            )
                        },
                        sankeyAllocations = current.sankeyAllocations.copy(
                            ahorro = cfg.sankeyAhorro.coerceAtLeast(0.0),
                            invested = cfg.sankeyInvested.coerceAtLeast(0.0)
                        ),
                        budgetLimits = if (cfg.budgetLimits.isEmpty()) current.budgetLimits else cfg.budgetLimits,
                        worthData = if (cfg.worthData.size < 2) current.worthData else cfg.worthData,
                        whatIf = current.whatIf.copy(
                            flightsMarch = cfg.whatIfFlightsMarch,
                            tenLessDay = cfg.whatIfTenLessDay,
                            stopGym = cfg.whatIfStopGym,
                            noStudioWork = cfg.whatIfNoStudioWork
                        ),
                        cardFrozen = pendingDebit?.frozen ?: cfg.debitFrozen,
                        debitWallet = pendingDebit?.wallet ?: if (cfg.debitWallet == "plin") "plin" else "yape",
                        debitBank = pendingDebit?.bank ?: cfg.debitBank.ifBlank { current.debitBank },
                        debitLast4 = resolvedDebitLast4,
                        debitExpiry = pendingDebit?.expiry ?: cfg.debitExpiry,
                        schemaVersion = maxOf(current.schemaVersion, cfg.schemaVersion),
                        userProfile = com.example.data.FirestoreMappers.userProfileFromMap(cfg.userProfile, current.userProfile)
                    )
                    val migrated = MoMoneyStateMigration.migrateState(next)
                    migrated
                }
                val snap = _state.value
                viewModelScope.launch(Dispatchers.IO) {
                    repository.save(snap, uid)
                    MoMoneyWidgetBridge.refreshAll(getApplication(), snap)
                }
                markSynced()
            }
        }
        syncJobs += viewModelScope.launch {
            cloudRepo.observeTransactions(uid).collect { remoteTxs ->
                val mapped = remoteTxs.map { it.toModel() }
                _state.update { current -> current.copy(transactions = mapped) }
                val snap = _state.value
                viewModelScope.launch(Dispatchers.IO) {
                    repository.save(snap, uid)
                    MoMoneyWidgetBridge.refreshAll(getApplication(), snap)
                    MoMoneyAlertNotifier.evaluateAndDispatchSystemAlerts(getApplication(), snap)
                }
                markSynced()
            }
        }
        syncJobs += viewModelScope.launch {
            cloudRepo.observeGoals(uid).collect { remoteGoals ->
                val mapped = remoteGoals.map { it.toModel() }
                _state.update { current -> current.copy(goals = mapped) }
                val snap = _state.value
                viewModelScope.launch(Dispatchers.IO) { repository.save(snap, uid) }
            }
        }
        syncJobs += viewModelScope.launch {
            cloudRepo.observeLoans(uid).collect { remoteLoans ->
                val mapped = remoteLoans.map { it.toModel() }
                _state.update { current -> current.copy(loans = mapped) }
                val snap = _state.value
                viewModelScope.launch(Dispatchers.IO) {
                    repository.save(snap, uid)
                    MoMoneyAlertNotifier.evaluateAndDispatchSystemAlerts(getApplication(), snap)
                }
            }
        }
        syncJobs += viewModelScope.launch {
            cloudRepo.observeCreditCards(uid).collect { remoteCards ->
                _state.update { current ->
                    val byId = current.creditCards.associateBy { it.id }
                    val mapped = remoteCards.map { it.toModel(byId[it.id]) }
                    val safeIdx = if (mapped.isEmpty()) 0 else current.activeCreditCardIdx.coerceIn(0, mapped.lastIndex)
                    current.copy(creditCards = mapped, activeCreditCardIdx = safeIdx)
                }
                val snap = _state.value
                viewModelScope.launch(Dispatchers.IO) { repository.save(snap, uid) }
            }
        }
        syncJobs += viewModelScope.launch {
            cloudRepo.observeSubscriptions(uid).collect { remoteSubs ->
                val mapped = remoteSubs.map { it.toModel() }
                _state.update { current -> current.copy(subscriptions = mapped) }
                val snap = _state.value
                viewModelScope.launch(Dispatchers.IO) {
                    repository.save(snap, uid)
                    MoMoneyWidgetBridge.refreshAll(getApplication(), snap)
                    MoMoneyAlertNotifier.evaluateAndDispatchSystemAlerts(getApplication(), snap)
                }
            }
        }
    }

    fun completeInitialSetup(
        currency: String,
        exchangeRate: Double,
        everydayDisplay: Double,
        savingsDisplay: Double,
        investedDisplay: Double,
        profile: UserProfile,
        loadDemoData: Boolean
    ) {
        val user = _cloud.value.user
        val uid = user.uid.takeIf { it.isNotBlank() } ?: return
        val safeRate = exchangeRate.coerceIn(0.5, 20.0)
        val factor = if (currency == "PEN") safeRate else 1.0
        val dark = repository.loadDarkModePreference()
        val smartBudgets = buildSmartBudgetLimits(
            incomeUsd = profile.monthlyIncomeEstimate.coerceAtLeast(0.0) / factor,
            topCats = profile.topSpendCats
        )
        val finalProfile = profile.copy(
            nickname = profile.nickname.trim().ifBlank {
                user.displayName.substringBefore(" ").ifBlank { "" }
            }
        )
        val initial = if (loadDemoData) {
            createDemoState(currency = currency, exchangeRate = safeRate).copy(
                darkMode = dark,
                userProfile = finalProfile
            )
        } else {
            createEmptyState(
                currency = currency,
                exchangeRate = safeRate,
                everyday = (everydayDisplay.coerceAtLeast(0.0) / factor),
                savings = (savingsDisplay.coerceAtLeast(0.0) / factor),
                invested = (investedDisplay.coerceAtLeast(0.0) / factor),
                budgetLimits = smartBudgets,
                userProfile = finalProfile
            ).copy(darkMode = dark)
        }

        MoMoneyCategories.syncCustom(initial.customCategories)
        _state.value = initial
        repository.save(initial, uid)
        _cloud.update { it.copy(status = SyncStatus.SYNCING, lastError = null) }

        viewModelScope.launch {
            val res = cloudRepo.pushFullState(user.displayName, user.email, initial)
            if (res.isSuccess) {
                markSynced()
                _cloud.update { it.copy(authGate = AuthGateStatus.READY) }
                startSnapshotObservers(uid)
                showToast(
                    if (loadDemoData) "Datos de ejemplo cargados en tu nube"
                    else "¡Listo, ${finalProfile.nickname.ifBlank { "bienvenido" }}! Tu nube privada está activa"
                )
            } else {
                markSyncError("Se guardó local; toca Sincronizar cuando tengas red.")
                _cloud.update { it.copy(authGate = AuthGateStatus.READY) }
                startSnapshotObservers(uid)
            }
        }
    }

    private fun buildSmartBudgetLimits(incomeUsd: Double, topCats: List<String>): Map<String, Double> {
        if (incomeUsd <= 10.0) return defaultBudgetLimits()
        // Allocate ~70% of estimated monthly income across budget categories, boosting user's top 3 categories
        val baseWeights = linkedMapOf(
            "hogar" to 0.30,
            "comida" to 0.16,
            "grifo" to 0.05,
            "compras" to 0.08,
            "ocio" to 0.06,
            "transporte" to 0.06,
            "suscripciones" to 0.04
        )
        topCats.forEach { raw ->
            val mappedKey = when (raw) {
                "comer_fuera", "antojos", "delivery" -> "comida"
                "suscripciones" -> "suscripciones"
                "compras" -> "compras"
                "salidas" -> "ocio"
                else -> null
            }
            if (mappedKey != null) {
                baseWeights[mappedKey] = (baseWeights[mappedKey] ?: 0.05) + 0.04
            }
        }
        return baseWeights.mapValues { (_, w) ->
            kotlin.math.max(20.0, kotlin.math.round(incomeUsd * w))
        }
    }

    fun updateUserProfile(transform: (UserProfile) -> UserProfile) {
        updateAndPersist(syncConfig = true) { st -> st.copy(userProfile = transform(st.userProfile)) }
    }

    fun reopenOnboarding() {
        closeSheet()
        _cloud.update { it.copy(authGate = AuthGateStatus.NEEDS_SETUP, lastError = null) }
    }

    fun loadDemoData() {
        val user = _cloud.value.user
        val uid = user.uid.takeIf { it.isNotBlank() }
        val current = _state.value
        val demo = repository.loadDemo(uid, currency = current.currency, exchangeRate = current.exchangeRate)
            .copy(screen = current.screen, darkMode = current.darkMode)
        MoMoneyCategories.syncCustom(demo.customCategories)
        repository.save(demo, uid)
        _state.value = demo
        if (user.isSignedIn) {
            _cloud.update { it.copy(status = SyncStatus.SYNCING) }
            mirrorCloud { cloudRepo.pushFullState(user.displayName, user.email, demo) }
        }
        MoMoneyWidgetBridge.refreshAll(getApplication(), demo)
        closeSheet()
        showToast("Datos de ejemplo cargados para explorar")
    }

    fun attemptAutoSignInOnce(context: Context) {
        if (autoSignInAttempted || firebaseAuth.currentUser != null) return
        autoSignInAttempted = true
        viewModelScope.launch {
            val res = GoogleAuthHelper.attemptAutoSignIn(context)
            if (res is AuthResult.Success) {
                attachCloudUser(res.user)
            }
        }
    }

    fun signInWithGoogle(context: Context) {
        _cloud.update { it.copy(status = SyncStatus.SIGNING_IN, lastError = null) }
        viewModelScope.launch {
            when (val res = GoogleAuthHelper.signInInteractive(context)) {
                is AuthResult.Success -> {
                    attachCloudUser(res.user)
                    showToast("Conectado con ${res.user.email ?: "Google"}")
                }
                is AuthResult.Cancelled -> {
                    _cloud.update { it.copy(status = SyncStatus.LOCAL_ONLY) }
                }
                is AuthResult.NoAuthorizedAccount -> {
                    _cloud.update { it.copy(status = SyncStatus.LOCAL_ONLY) }
                }
                is AuthResult.Failure -> {
                    _cloud.update { it.copy(status = SyncStatus.ERROR, lastError = res.message) }
                    showToast(res.message)
                }
            }
        }
    }

    fun signOutGoogle(context: Context) {
        viewModelScope.launch {
            GoogleAuthHelper.signOut(context) {
                detachCloudListeners()
            }
            _state.value = createEmptyState().copy(darkMode = repository.loadDarkModePreference())
            _cloud.value = CloudUiState(
                databaseId = cloudRepo.currentDatabaseId(),
                authGate = AuthGateStatus.SIGNED_OUT
            )
            closeSheet()
            showToast("Sesión de Google cerrada")
        }
    }

    fun enterDemoMode(nickname: String = "", currency: String = "PEN", mainGoal: String = "") {
        val safeName = nickname.trim().take(32)
        val safeCurrency = if (currency == "USD") "USD" else "PEN"
        val demoState = createDemoState(currency = safeCurrency).copy(
            darkMode = repository.loadDarkModePreference(),
            userProfile = UserProfile(
                nickname = safeName,
                mainGoal = mainGoal.trim().take(64)
            )
        )
        MoMoneyCategories.syncCustom(demoState.customCategories)
        _state.value = demoState
        val demoInitials = if (safeName.isNotBlank()) {
            safeName.split(Regex("\\s+")).filter { it.isNotBlank() }.take(2)
                .map { it.first().uppercaseChar() }.joinToString("").ifEmpty { "DM" }
        } else "DM"
        _cloud.value = CloudUiState(
            user = AuthUserUiState(
                uid = "",
                displayName = safeName.ifBlank { "Modo Demo" },
                email = "Prueba interactiva local",
                initials = demoInitials
            ),
            status = SyncStatus.LOCAL_ONLY,
            authGate = AuthGateStatus.DEMO,
            databaseId = cloudRepo.currentDatabaseId()
        )
        closeSheet()
        showToast(if (safeName.isNotBlank()) "Bienvenido al Demo, $safeName" else "Modo Demo activo · Explora libremente")
    }

    fun exitDemoToPresentation() {
        _state.value = createEmptyState().copy(darkMode = repository.loadDarkModePreference())
        _cloud.value = CloudUiState(
            databaseId = cloudRepo.currentDatabaseId(),
            authGate = AuthGateStatus.SIGNED_OUT
        )
        closeSheet()
    }

    fun syncNow() {
        val user = _cloud.value.user
        if (!user.isSignedIn) {
            showToast("Conecta tu cuenta de Google primero")
            return
        }
        _cloud.update { it.copy(status = SyncStatus.SYNCING, lastError = null) }
        viewModelScope.launch {
            val res = cloudRepo.pushFullState(user.displayName, user.email, _state.value)
            if (res.isSuccess) {
                markSynced()
                showToast("Sincronizado en tiempo real con la nube")
            } else {
                markSyncError("No se pudo sincronizar ahora.")
                showToast("Error al sincronizar con la nube")
            }
        }
    }

    fun exportJsonBackup(context: Context) {
        val ok = ExportHelper.exportJsonBackup(context, _state.value)
        showToast(if (ok) "Respaldo JSON listo para guardar en Drive" else "No se pudo generar el respaldo")
    }

    fun exportPcCompanion(context: Context) {
        val ok = ExportHelper.exportPcCompanionHtml(context)
        showToast(if (ok) "Archivo PC en tiempo real listo para compartir" else "No se pudo generar el archivo PC")
    }

    private fun syncConfigIfSignedIn(@Suppress("UNUSED_PARAMETER") updated: MoMoneyState) {
        val user = _cloud.value.user
        if (!user.isSignedIn) return
        configWriteHoldUntilMs = System.currentTimeMillis() + 8_000L
        configSyncJob?.cancel()
        configSyncJob = viewModelScope.launch {
            try {
                delay(60L)
                val latestSnapshot = _state.value
                val res = cloudRepo.upsertUserConfig(user.displayName, user.email, latestSnapshot)
                configWriteHoldUntilMs = System.currentTimeMillis() + 1_200L
                if (res.isSuccess) markSynced() else markSyncError("No se pudo actualizar config en la nube.")
            } catch (e: CancellationException) {
                throw e
            }
        }
    }

    private fun syncDebitFieldsIfSignedIn(updated: MoMoneyState) {
        val user = _cloud.value.user
        if (!user.isSignedIn) return
        configWriteHoldUntilMs = System.currentTimeMillis() + 8_000L
        viewModelScope.launch {
            try {
                val res = cloudRepo.updateDebitCardFields(user.displayName, user.email, updated)
                configWriteHoldUntilMs = System.currentTimeMillis() + 1_500L
                if (res.isSuccess) markSynced() else markSyncError("No se pudo actualizar la tarjeta en la nube.")
            } catch (e: CancellationException) {
                throw e
            }
        }
    }

    private fun mirrorCloud(block: suspend () -> Result<Unit>) {
        if (!_cloud.value.user.isSignedIn) return
        viewModelScope.launch {
            try {
                val res = block()
                if (res.isSuccess) markSynced() else markSyncError("Error al sincronizar cambio.")
            } catch (e: CancellationException) {
                throw e
            }
        }
    }

    private fun persistAsync(snapshot: MoMoneyState, immediate: Boolean = true) {
        if (_cloud.value.isDemo) return
        val uid = _cloud.value.user.uid.takeIf { it.isNotBlank() }
        persistJob?.cancel()
        persistJob = viewModelScope.launch(Dispatchers.IO) {
            if (!immediate) delay(160L)
            repository.save(snapshot, uid)
            lastExternalRevision = repository.getExternalRevision()
            MoMoneyWidgetBridge.refreshAll(getApplication(), snapshot)
            MoMoneyAlertNotifier.evaluateAndDispatchSystemAlerts(getApplication(), snapshot)
        }
    }

    private fun updateAndPersist(
        syncConfig: Boolean = false,
        skipDefaultConfigSync: Boolean = false,
        immediatePersist: Boolean = true,
        transform: (MoMoneyState) -> MoMoneyState
    ) {
        var latest: MoMoneyState? = null
        _state.update { current ->
            val updated = transform(current)
            latest = updated
            updated
        }
        latest?.let { snapshot ->
            persistAsync(snapshot, immediate = immediatePersist)
            if (syncConfig && !skipDefaultConfigSync) {
                syncConfigIfSignedIn(snapshot)
            }
        }
    }

    fun toggleDarkMode() {
        val nextDark = !_state.value.darkMode
        repository.saveDarkModePreference(nextDark)
        updateAndPersist { it.copy(darkMode = nextDark) }
        showToast(if (nextDark) "Modo nocturno activado" else "Modo claro activado")
    }

    fun toggleDiscreetMode() {
        val nextDiscreet = !_state.value.userProfile.discreetMode
        updateAndPersist(syncConfig = true) { st ->
            st.copy(userProfile = st.userProfile.copy(discreetMode = nextDiscreet))
        }
        showToast(if (nextDiscreet) "Modo discreto: montos ocultos" else "Montos visibles")
    }

    fun setBiometricLockEnabled(enabled: Boolean) {
        updateAndPersist(syncConfig = true) { st ->
            st.copy(userProfile = st.userProfile.copy(biometricLockEnabled = enabled))
        }
        showToast(if (enabled) "Bloqueo biométrico activado" else "Bloqueo biométrico desactivado")
    }

    fun showToast(message: String) {
        toastJob?.cancel()
        _toastMessage.value = message
        toastJob = viewModelScope.launch {
            delay(2800L)
            _toastMessage.value = null
        }
    }

    fun openSheet(sheet: ActiveSheet) {
        if (sheet is ActiveSheet.QuickAddTransaction || sheet is ActiveSheet.EditTransaction) {
            _aiParseState.value = AiParseUiState.Idle
            _parsedAiDraft.value = null
        }
        _activeSheet.value = sheet
    }

    fun closeSheet() {
        _aiParseState.value = AiParseUiState.Idle
        _parsedAiDraft.value = null
        _activeSheet.value = ActiveSheet.None
    }

    fun navigate(screen: AppScreen) {
        updateAndPersist { it.copy(screen = screen.name) }
    }

    fun navigateFromIntent(screen: AppScreen) {
        closeSheet()
        if (_cloud.value.authGate == AuthGateStatus.READY || _cloud.value.authGate == AuthGateStatus.DEMO) {
            navigate(screen)
        } else {
            pendingLaunchScreen = screen
        }
    }

    fun handleBack(): Boolean {
        if (_activeSheet.value !is ActiveSheet.None) {
            closeSheet()
            return true
        }
        if (_state.value.currentScreen != AppScreen.HOME) {
            navigate(AppScreen.HOME)
            return true
        }
        return false
    }

    fun setCurrency(currency: String) {
        if (_state.value.currency == currency) return
        updateAndPersist(syncConfig = true) { it.copy(currency = currency) }
        val rate = String.format(Locale.US, "%.2f", _state.value.exchangeRate)
        showToast(if (currency == "PEN") "Moneda: Soles (TC: S/ $rate)" else "Moneda: Dólares (\$ USD)")
    }

    fun updateExchangeRate(rate: Double) {
        val safeRate = rate.coerceIn(0.5, 20.0)
        updateAndPersist(syncConfig = true) { it.copy(exchangeRate = safeRate) }
        closeSheet()
        showToast("Tipo de cambio: S/ ${String.format(Locale.US, "%.2f", safeRate)}")
    }

    fun setSummaryPeriod(period: String) {
        updateAndPersist { it.copy(summaryPeriod = period) }
    }

    fun selectBudgetKey(key: String) {
        updateAndPersist { it.copy(selectedBudgetKey = key) }
    }

    fun updateBudgetLimit(key: String, displayAmount: Double) {
        val current = _state.value
        val baseUsd = max(10.0, MoMoneyCalculations.toBaseUSD(current, displayAmount))
        updateAndPersist(syncConfig = true) { st ->
            st.copy(budgetLimits = st.budgetLimits + (key to baseUsd))
        }
        closeSheet()
        showToast("Presupuesto actualizado")
    }

    fun updateAllBudgetLimits(displayAmounts: Map<String, Double>) {
        val current = _state.value
        updateAndPersist(syncConfig = true) { st ->
            val updated = st.budgetLimits.toMutableMap()
            displayAmounts.forEach { (k, dispVal) ->
                if (dispVal > 0) {
                    updated[k] = MoMoneyCalculations.toBaseUSD(current, dispVal)
                }
            }
            st.copy(budgetLimits = updated)
        }
        closeSheet()
        showToast("Todos los presupuestos actualizados")
    }

    fun rebalanceBudget(fromKey: String, toKey: String, amountUsd: Double) {
        updateAndPersist(syncConfig = true) { st ->
            val map = st.budgetLimits.toMutableMap()
            map[fromKey] = max(0.0, (map[fromKey] ?: 0.0) - amountUsd)
            map[toKey] = (map[toKey] ?: 0.0) + amountUsd
            st.copy(budgetLimits = map)
        }
        val st = _state.value
        showToast(
            "Moviste ${MoMoneyCalculations.formatMoney(st, amountUsd)} de " +
                "${MoMoneyCategories.get(fromKey).label} a ${MoMoneyCategories.get(toKey).label}"
        )
    }

    fun selectFlowKey(key: String) {
        updateAndPersist { it.copy(selectedFlowKey = key) }
    }

    fun shiftBudgetMonth(delta: Int) {
        updateAndPersist { st ->
            st.copy(selectedBudgetMonth = MoMoneyCalculations.shiftYearMonth(st.resolvedBudgetMonth(), delta))
        }
    }

    fun shiftFlowMonth(delta: Int) {
        updateAndPersist { st ->
            st.copy(selectedFlowMonth = MoMoneyCalculations.shiftYearMonth(st.resolvedFlowMonth(), delta))
        }
    }

    fun updateAccounts(everydayDisplay: Double, savingsDisplay: Double, investedDisplay: Double) {
        val current = _state.value
        val everydayUsd = max(0.0, MoMoneyCalculations.toBaseUSD(current, everydayDisplay))
        val savingsUsd = max(0.0, MoMoneyCalculations.toBaseUSD(current, savingsDisplay))
        val investedUsd = max(0.0, MoMoneyCalculations.toBaseUSD(current, investedDisplay))
        updateAndPersist(syncConfig = true) { st ->
            val customTotal = st.accounts.customSavingsFunds.sumOf { it.amount }
            val newWorth = recomputeWorthTail(st.worthData, everydayUsd, savingsUsd, investedUsd, customTotal)
            st.copy(
                accounts = st.accounts.copy(
                    everyday = everydayUsd,
                    savings = savingsUsd,
                    invested = investedUsd
                ),
                worthData = newWorth
            )
        }
        closeSheet()
        showToast("Saldos de cuentas actualizados")
    }

    fun updateAccountsCustom(
        everydayDisplay: Double,
        savingsDisplay: Double,
        investedDisplay: Double,
        savingsName: String,
        investedName: String,
        customFunds: List<com.example.data.CustomSavingsFund>
    ) {
        val current = _state.value
        val everydayUsd = max(0.0, MoMoneyCalculations.toBaseUSD(current, everydayDisplay))
        val savingsUsd = max(0.0, MoMoneyCalculations.toBaseUSD(current, savingsDisplay))
        val investedUsd = max(0.0, MoMoneyCalculations.toBaseUSD(current, investedDisplay))
        val customTotal = customFunds.sumOf { it.amount }
        updateAndPersist(syncConfig = true) { st ->
            val newWorth = recomputeWorthTail(st.worthData, everydayUsd, savingsUsd, investedUsd, customTotal)
            st.copy(
                accounts = st.accounts.copy(
                    everyday = everydayUsd,
                    savings = savingsUsd,
                    invested = investedUsd,
                    savingsName = savingsName.trim().ifEmpty { "Ahorros" },
                    investedName = investedName.trim().ifEmpty { "Invertido" },
                    customSavingsFunds = customFunds
                ),
                worthData = newWorth
            )
        }
        closeSheet()
        showToast("Cuentas y fondos actualizados")
    }

    fun updateAccountsSplit(
        splitByCurrency: Boolean,
        evPen: Double, evUsd: Double,
        savPen: Double, savUsd: Double,
        invPen: Double, invUsd: Double,
        savingsName: String,
        investedName: String,
        customFunds: List<com.example.data.CustomSavingsFund>
    ) {
        val current = _state.value
        val rate = current.exchangeRate.coerceIn(0.5, 20.0)
        val everydayTotalUsd = max(0.0, evUsd) + max(0.0, evPen) / rate
        val savingsTotalUsd = max(0.0, savUsd) + max(0.0, savPen) / rate
        val investedTotalUsd = max(0.0, invUsd) + max(0.0, invPen) / rate
        val customTotal = customFunds.sumOf { it.amount }
        updateAndPersist(syncConfig = true) { st ->
            val newWorth = recomputeWorthTail(st.worthData, everydayTotalUsd, savingsTotalUsd, investedTotalUsd, customTotal)
            st.copy(
                accounts = st.accounts.copy(
                    everyday = everydayTotalUsd,
                    savings = savingsTotalUsd,
                    invested = investedTotalUsd,
                    savingsName = savingsName.trim().ifEmpty { "Ahorros" },
                    investedName = investedName.trim().ifEmpty { "Invertido" },
                    customSavingsFunds = customFunds,
                    splitByCurrency = splitByCurrency,
                    everydayPen = max(0.0, evPen),
                    everydayUsd = max(0.0, evUsd),
                    savingsPen = max(0.0, savPen),
                    savingsUsd = max(0.0, savUsd),
                    investedPen = max(0.0, invPen),
                    investedUsd = max(0.0, invUsd)
                ),
                worthData = newWorth
            )
        }
        closeSheet()
        showToast("Saldos en S/ y $ actualizados")
    }

    // Custom categories CRUD
    fun addCustomCategory(label: String, isIncome: Boolean, colorHex: Long, budgetDisplay: Double = 0.0) {
        val clean = label.trim().take(28)
        if (clean.isEmpty()) {
            showToast("Escribe un nombre para la categoría")
            return
        }
        val slug = clean.lowercase(Locale.ROOT).replace(Regex("[^a-z0-9]+"), "_").trim('_').ifEmpty { "cat" }
        val id = "c_${slug}_${(System.currentTimeMillis() % 10000)}"
        val current = _state.value
        val limitUsd = if (!isIncome && budgetDisplay > 0.0) MoMoneyCalculations.toBaseUSD(current, budgetDisplay) else 0.0
        val newCat = com.example.data.CustomCategory(
            id = id,
            label = clean,
            colorHex = colorHex,
            isIncome = isIncome,
            iconName = if (isIncome) "wallet" else "bag"
        )
        updateAndPersist(syncConfig = true) { st ->
            val updatedCats = st.customCategories + newCat
            MoMoneyCategories.syncCustom(updatedCats)
            val updatedBudgets = if (!isIncome && limitUsd > 0.0) st.budgetLimits + (id to limitUsd) else st.budgetLimits
            st.copy(customCategories = updatedCats, budgetLimits = updatedBudgets)
        }
        showToast("Categoría \"$clean\" creada")
    }

    fun deleteCustomCategory(categoryId: String) {
        updateAndPersist(syncConfig = true) { st ->
            val updatedCats = st.customCategories.filterNot { it.id == categoryId }
            MoMoneyCategories.syncCustom(updatedCats)
            val updatedBudgets = st.budgetLimits - categoryId
            st.copy(customCategories = updatedCats, budgetLimits = updatedBudgets)
        }
        showToast("Categoría eliminada")
    }

    // Recurring income/expense rules CRUD + 1-tap confirm/skip
    fun upsertRecurringRule(
        ruleId: String?,
        title: String,
        isIncome: Boolean,
        displayAmount: Double,
        categoryId: String,
        account: String,
        dayOfMonth: Int,
        note: String = ""
    ) {
        val cleanTitle = title.trim().take(60)
        if (cleanTitle.isEmpty() || displayAmount <= 0.0) {
            showToast("Completa el nombre y un monto mayor a 0")
            return
        }
        val current = _state.value
        val usdAmt = MoMoneyCalculations.toBaseUSD(current, displayAmount)
        val safeDay = dayOfMonth.coerceIn(1, 31)
        val id = ruleId ?: "rec-${System.currentTimeMillis()}"
        updateAndPersist(syncConfig = true) { st ->
            val existing = st.recurringRules.firstOrNull { it.id == id }
            val updated = com.example.data.RecurringRule(
                id = id,
                title = cleanTitle,
                isIncome = isIncome,
                amount = usdAmt,
                categoryId = categoryId.ifBlank { if (isIncome) "salario" else "hogar" },
                account = account.ifBlank { "Débito •• ${st.debitLast4.ifBlank { "4821" }}" },
                dayOfMonth = safeDay,
                lastAppliedMonth = existing?.lastAppliedMonth ?: "",
                active = existing?.active ?: true,
                note = note.trim().take(120)
            )
            val list = if (existing == null) st.recurringRules + updated
            else st.recurringRules.map { if (it.id == id) updated else it }
            st.copy(recurringRules = list)
        }
        showToast(if (ruleId == null) "Regla fija guardada" else "Regla fija actualizada")
    }

    fun toggleRecurringRuleActive(ruleId: String) {
        updateAndPersist(syncConfig = true) { st ->
            st.copy(recurringRules = st.recurringRules.map { if (it.id == ruleId) it.copy(active = !it.active) else it })
        }
    }

    fun deleteRecurringRule(ruleId: String) {
        updateAndPersist(syncConfig = true) { st ->
            st.copy(recurringRules = st.recurringRules.filterNot { it.id == ruleId })
        }
        showToast("Regla fija eliminada")
    }

    fun confirmRecurringRule(ruleId: String) {
        val current = _state.value
        val rule = current.recurringRules.firstOrNull { it.id == ruleId } ?: return
        val ym = MoMoneyCalculations.currentYearMonth()
        val signedAmt = if (rule.isIncome) abs(rule.amount) else -abs(rule.amount)
        val newTx = TransactionItem(
            id = System.currentTimeMillis(),
            name = rule.title,
            cat = rule.categoryId,
            dateISO = MoMoneyCalculations.todayIso(),
            time = nowTimeLabel(),
            amount = signedAmt,
            account = rule.account,
            txType = if (rule.isIncome) "income" else "expense",
            notes = rule.note.ifBlank { "Registro automático confirmado" }
        )
        updateAndPersist(syncConfig = true) { st ->
            val nextAccounts = MoMoneyQuickRecordEngine.adjustAccountsForDelta(
                accounts = st.accounts,
                currency = st.currency,
                exchangeRate = st.exchangeRate,
                everydayDeltaUsd = signedAmt
            )
            val customTotal = nextAccounts.customSavingsFunds.sumOf { it.amount }
            st.copy(
                transactions = listOf(newTx) + st.transactions,
                accounts = nextAccounts,
                worthData = recomputeWorthTail(st.worthData, nextAccounts.everyday, nextAccounts.savings, nextAccounts.invested, customTotal),
                recurringRules = st.recurringRules.map {
                    if (it.id == ruleId) it.copy(lastAppliedMonth = ym) else it
                }
            )
        }
        mirrorCloud { cloudRepo.upsertTransaction(newTx) }
        showToast("Registrado: ${rule.title}")
    }

    fun skipRecurringRuleForMonth(ruleId: String) {
        val ym = MoMoneyCalculations.currentYearMonth()
        updateAndPersist(syncConfig = true) { st ->
            st.copy(
                recurringRules = st.recurringRules.map {
                    if (it.id == ruleId) it.copy(lastAppliedMonth = ym) else it
                }
            )
        }
        showToast("Omitido por este mes")
    }

    fun saveBatchParsedMovements(items: List<ParsedMovementResult>) {
        if (items.isEmpty()) return
        val current = _state.value
        val now = System.currentTimeMillis()
        val timeLabel = nowTimeLabel()
        val newTxs = items.mapIndexed { idx, p ->
            val usdAmt = MoMoneyCalculations.toBaseUSD(current, abs(p.amountDisplay))
            val signed = if (p.isExpense) -usdAmt else usdAmt
            val accountLabel = when {
                p.accountHint.contains("yape", ignoreCase = true) -> "Yape"
                p.accountHint.contains("plin", ignoreCase = true) -> "Plin"
                p.accountHint.contains("crédito", ignoreCase = true) || p.accountHint.contains("credito", ignoreCase = true) -> "Crédito •• 9042"
                p.accountHint.contains("efectivo", ignoreCase = true) -> "Efectivo"
                else -> "Débito •• ${current.debitLast4}"
            }
            TransactionItem(
                id = now + idx,
                name = p.concept.trim().ifEmpty { "Pago Yape/Plin" },
                cat = p.categoryId.ifBlank { if (p.isExpense) "comida" else "estudio" },
                dateISO = p.dateISO.ifBlank { MoMoneyCalculations.todayIso() },
                time = timeLabel,
                amount = signed,
                account = accountLabel,
                txType = if (p.isExpense) "expense" else "income",
                notes = p.notes.ifBlank { "Importado en lote" }
            )
        }
        val netDelta = newTxs.sumOf { it.amount }
        updateAndPersist(syncConfig = true) { st ->
            val nextAccounts = MoMoneyQuickRecordEngine.adjustAccountsForDelta(
                accounts = st.accounts,
                currency = st.currency,
                exchangeRate = st.exchangeRate,
                everydayDeltaUsd = netDelta
            )
            val customTotal = nextAccounts.customSavingsFunds.sumOf { it.amount }
            st.copy(
                transactions = newTxs + st.transactions,
                accounts = nextAccounts,
                worthData = recomputeWorthTail(st.worthData, nextAccounts.everyday, nextAccounts.savings, nextAccounts.invested, customTotal)
            )
        }
        newTxs.forEach { tx -> mirrorCloud { cloudRepo.upsertTransaction(tx) } }
        closeSheet()
        showToast("${newTxs.size} movimientos importados correctamente")
    }

    fun exportVisualPdf(context: Context) {
        val ok = com.example.data.VisualReportHelper.exportMonthlyPdf(context, _state.value)
        showToast(if (ok) "Reporte PDF listo para compartir" else "No se pudo generar el PDF")
    }

    fun exportVisualImage(context: Context) {
        val ok = com.example.data.VisualReportHelper.exportSummaryImagePng(context, _state.value)
        showToast(if (ok) "Imagen resumen lista para compartir" else "No se pudo generar la imagen")
    }

    fun transferBetweenAccounts(
        fromKey: String,
        toKey: String,
        displayAmount: Double,
        note: String = ""
    ) {
        if (fromKey == toKey) {
            showToast("Elige dos cuentas diferentes")
            return
        }
        val st = _state.value
        val baseUsd = MoMoneyCalculations.toBaseUSD(st, displayAmount)
        if (baseUsd <= 0.0) {
            showToast("Ingresa un monto válido")
            return
        }
        val fromAvail = when (fromKey) {
            "everyday" -> st.accounts.everyday
            "savings" -> st.accounts.savings
            "invested" -> st.accounts.invested
            else -> 0.0
        }
        if (baseUsd > fromAvail + 0.01) {
            showToast("Saldo insuficiente en ${accountTitle(fromKey)}")
            return
        }
        val fromLabel = accountTitle(fromKey)
        val toLabel = accountTitle(toKey)
        val now = Calendar.getInstance()
        val time = String.format(Locale.US, "%02d:%02d", now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE))
        val tx = TransactionItem(
            id = System.currentTimeMillis(),
            name = "Transferencia $fromLabel → $toLabel",
            cat = if (toKey == "invested" || fromKey == "invested") "invested" else "ahorro",
            dateISO = MoMoneyCalculations.todayIso(),
            time = time,
            amount = -baseUsd,
            account = "$fromLabel → $toLabel",
            txType = "transfer",
            notes = note.trim().ifBlank { "Movimiento interno entre cuentas" }
        )
        val touchedCards = mutableListOf<CreditCardItem>()
        updateAndPersist(syncConfig = true) { current ->
            val applied = applyTransactionImpact(current, tx, +1.0, touchedCards)
            applied.copy(transactions = listOf(tx) + applied.transactions)
        }
        mirrorCloud { cloudRepo.upsertTransaction(tx) }
        closeSheet()
        showToast("Moviste ${MoMoneyCalculations.formatMoney(st, baseUsd)} de $fromLabel a $toLabel")
    }

    private fun accountTitle(key: String): String {
        val acc = _state.value.accounts
        return when (key) {
            "savings" -> acc.savingsName.ifBlank { "Ahorros" }
            "invested" -> acc.investedName.ifBlank { "Invertido" }
            else -> "Diario"
        }
    }

    fun parseReceiptWithAi(context: Context, uri: Uri) {
        _aiParseState.value = AiParseUiState.Loading("Analizando boleta con Gemini IA...")
        viewModelScope.launch {
            val result = MoMoneyAiParser.parseReceiptUri(context, uri, _state.value)
            result.onSuccess { parsed ->
                _parsedAiDraft.value = parsed
                _aiParseState.value = AiParseUiState.Idle
                showToast("Boleta leída · Revisa y guarda")
            }.onFailure { err ->
                _aiParseState.value = AiParseUiState.Error(err.message ?: "No se pudo leer la boleta.")
            }
        }
    }

    fun parseVoiceWithAi(transcript: String) {
        _aiParseState.value = AiParseUiState.Loading("Interpretando dictado con Gemini IA...")
        viewModelScope.launch {
            val result = MoMoneyAiParser.parseVoiceOrText(transcript, _state.value)
            result.onSuccess { parsed ->
                _parsedAiDraft.value = parsed
                _aiParseState.value = AiParseUiState.Idle
                showToast("Dictado interpretado · Revisa y guarda")
            }.onFailure { err ->
                _aiParseState.value = AiParseUiState.Error(err.message ?: "No se pudo interpretar el dictado.")
            }
        }
    }

    fun consumeParsedAiDraft() {
        _parsedAiDraft.value = null
    }

    fun resetAiParseState() {
        _aiParseState.value = AiParseUiState.Idle
    }

    // Activity
    fun setActivitySearch(q: String) {
        updateAndPersist(immediatePersist = false) { it.copy(activitySearch = q) }
    }

    fun setActivityType(type: String) {
        updateAndPersist { it.copy(activityType = type) }
    }

    fun setActivityCat(cat: String) {
        updateAndPersist { it.copy(activityCat = cat) }
    }

    // Centralized SSOT financial impact helpers delegated to shared MoMoneyQuickRecordEngine
    private fun recomputeWorthTail(
        worthData: List<Double>,
        everyday: Double,
        savings: Double,
        invested: Double,
        customFundsTotal: Double = _state.value.accounts.customSavingsFunds.sumOf { it.amount }
    ): List<Double> = MoMoneyQuickRecordEngine.recomputeWorthTail(worthData, everyday, savings, invested, customFundsTotal)

    private fun resolveCardIndex(
        cards: List<CreditCardItem>,
        cardId: String?,
        accountLabel: String,
        fallbackIdx: Int
    ): Int = MoMoneyQuickRecordEngine.resolveCardIndex(cards, cardId, accountLabel, fallbackIdx)

    private fun applyTransactionImpact(
        st: MoMoneyState,
        tx: TransactionItem,
        sign: Double, // +1.0 apply, -1.0 revert
        touchedCards: MutableList<CreditCardItem>
    ): MoMoneyState = MoMoneyQuickRecordEngine.applyTransactionImpact(st, tx, sign, touchedCards)

    // Transactions
    fun addTransaction(
        name: String,
        cat: String,
        isExpense: Boolean,
        displayAmount: Double,
        dateISO: String,
        account: String,
        cardId: String? = null,
        notes: String = "",
        time: String = ""
    ) {
        if (displayAmount <= 0.0) {
            showToast("Ingresa un monto válido")
            return
        }
        val current = _state.value
        val baseUsd = MoMoneyCalculations.toBaseUSD(current, displayAmount)
        val signedUsd = if (isExpense) -baseUsd else baseUsd
        val catInfo = MoMoneyCategories.get(cat)
        val finalName = name.trim().ifEmpty { "${if (isExpense) "Gasto" else "Ingreso"} · ${catInfo.label}" }
        val now = Calendar.getInstance()
        val finalTime = time.trim().ifBlank {
            String.format(Locale.US, "%02d:%02d", now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE))
        }

        val resolvedCardId = if (
            cardId != null ||
            account.startsWith("Crédito") ||
            (account.startsWith("Débito") && current.creditCards.any { it.cardType == "debit" && account.contains(it.last4) })
        ) {
            val idx = resolveCardIndex(current.creditCards, cardId, account, current.activeCreditCardIdx)
            if (idx >= 0) current.creditCards[idx].id else null
        } else null

        val newTx = TransactionItem(
            id = System.currentTimeMillis(),
            name = finalName,
            cat = cat,
            dateISO = dateISO.ifBlank { MoMoneyCalculations.todayIso() },
            time = finalTime,
            amount = signedUsd,
            account = account,
            txType = if (isExpense) "expense" else "income",
            notes = notes.trim(),
            cardId = resolvedCardId
        )

        val touchedCards = mutableListOf<CreditCardItem>()
        updateAndPersist(syncConfig = true) { st ->
            val applied = applyTransactionImpact(st, newTx, +1.0, touchedCards)
            applied.copy(transactions = listOf(newTx) + applied.transactions)
        }
        mirrorCloud { cloudRepo.upsertTransaction(newTx) }
        touchedCards.distinctBy { it.id }.forEach { card -> mirrorCloud { cloudRepo.upsertCreditCard(card) } }
        closeSheet()
        val sym = MoMoneyCalculations.currencySymbol(current)
        val prefix = if (isExpense) "−" else "+"
        showToast("Registrado: $prefix$sym${String.format(Locale.US, "%.2f", displayAmount)}")
    }

    fun editTransaction(
        txId: Long,
        name: String,
        cat: String,
        isExpense: Boolean,
        displayAmount: Double,
        dateISO: String,
        account: String,
        cardId: String? = null,
        notes: String = "",
        time: String = ""
    ) {
        if (displayAmount <= 0.0) {
            showToast("Ingresa un monto válido")
            return
        }
        val current = _state.value
        val existing = current.transactions.firstOrNull { it.id == txId } ?: return
        val baseUsd = MoMoneyCalculations.toBaseUSD(current, displayAmount)
        val isTransfer = existing.resolvedType() == "transfer"
        val isGoalWithdrawal = isTransfer && existing.goalId != null && existing.amount > 0
        val signedUsd = when {
            isGoalWithdrawal -> baseUsd
            isTransfer || isExpense -> -baseUsd
            else -> baseUsd
        }
        val catInfo = MoMoneyCategories.get(cat)
        val finalName = name.trim().ifEmpty { existing.name.ifBlank { catInfo.label } }

        val resolvedCardId = when {
            isTransfer && existing.cardId != null -> existing.cardId
            cardId != null || account.startsWith("Crédito") ||
                (account.startsWith("Débito") && current.creditCards.any { it.cardType == "debit" && account.contains(it.last4) }) -> {
                val idx = resolveCardIndex(current.creditCards, cardId, account, current.activeCreditCardIdx)
                if (idx >= 0) current.creditCards[idx].id else null
            }
            else -> null
        }

        val updatedTx = existing.copy(
            name = finalName,
            cat = cat,
            dateISO = dateISO.ifBlank { existing.dateISO },
            time = time.trim().ifBlank { existing.time },
            amount = signedUsd,
            account = account.ifBlank { existing.account },
            txType = if (isTransfer) "transfer" else if (isExpense) "expense" else "income",
            notes = notes.trim(),
            cardId = resolvedCardId
        )

        val touchedCards = mutableListOf<CreditCardItem>()
        updateAndPersist(syncConfig = true) { st ->
            val reverted = applyTransactionImpact(st, existing, -1.0, touchedCards)
            val applied = applyTransactionImpact(reverted, updatedTx, +1.0, touchedCards)
            applied.copy(
                transactions = applied.transactions.map { if (it.id == txId) updatedTx else it }
            )
        }
        mirrorCloud { cloudRepo.upsertTransaction(updatedTx) }
        touchedCards.distinctBy { it.id }.forEach { card -> mirrorCloud { cloudRepo.upsertCreditCard(card) } }
        if (updatedTx.goalId != null) {
            _state.value.goals.firstOrNull { it.id == updatedTx.goalId }?.let { g ->
                mirrorCloud { cloudRepo.upsertGoal(g) }
            }
        }
        if (updatedTx.loanId != null) {
            _state.value.loans.firstOrNull { it.id == updatedTx.loanId }?.let { l ->
                mirrorCloud { cloudRepo.upsertLoan(l) }
            }
        }
        closeSheet()
        showToast("Movimiento actualizado")
    }

    fun deleteTransaction(txId: Long) {
        val target = _state.value.transactions.firstOrNull { it.id == txId } ?: return
        val touchedCards = mutableListOf<CreditCardItem>()
        var updatedSub: SubscriptionItem? = null
        var updatedGoal: GoalItem? = null
        var updatedLoan: LoanItem? = null

        updateAndPersist(syncConfig = true) { st ->
            val reverted = applyTransactionImpact(st, target, -1.0, touchedCards)
            val nextSubs = if (target.subscriptionId != null) {
                val ym = target.dateISO.take(7)
                reverted.subscriptions.map { s ->
                    if (s.id == target.subscriptionId && s.paidMonths.contains(ym)) {
                        val next = s.copy(paidMonths = s.paidMonths.filterNot { it == ym })
                        updatedSub = next
                        next
                    } else s
                }
            } else reverted.subscriptions

            if (target.goalId != null) {
                updatedGoal = reverted.goals.firstOrNull { it.id == target.goalId }
            }
            if (target.loanId != null) {
                updatedLoan = reverted.loans.firstOrNull { it.id == target.loanId }
            }

            reverted.copy(
                transactions = reverted.transactions.filterNot { it.id == txId },
                subscriptions = nextSubs
            )
        }
        mirrorCloud { cloudRepo.deleteTransaction(txId) }
        touchedCards.distinctBy { it.id }.forEach { card -> mirrorCloud { cloudRepo.upsertCreditCard(card) } }
        updatedSub?.let { s -> mirrorCloud { cloudRepo.upsertSubscription(s) } }
        updatedGoal?.let { g -> mirrorCloud { cloudRepo.upsertGoal(g) } }
        updatedLoan?.let { l -> mirrorCloud { cloudRepo.upsertLoan(l) } }
        closeSheet()
        showToast("Movimiento eliminado")
    }

    // Calendar
    fun changeCalMonth(delta: Int) {
        updateAndPersist { st ->
            var m = st.calMonth + delta
            var y = st.calYear
            if (m < 0) {
                m = 11
                y--
            }
            if (m > 11) {
                m = 0
                y++
            }
            val selected = String.format(Locale.US, "%04d-%02d-01", y, m + 1)
            st.copy(calYear = y, calMonth = m, calSelectedDate = selected)
        }
    }

    fun selectCalDate(iso: String) {
        updateAndPersist { it.copy(calSelectedDate = iso) }
    }

    // Look Ahead
    fun setAheadHorizon(days: Int) {
        updateAndPersist { it.copy(aheadHorizon = days, aheadCursorIdx = min(it.aheadCursorIdx, days)) }
    }

    fun setAheadCursorIdx(idx: Int) {
        updateAndPersist { it.copy(aheadCursorIdx = idx.coerceIn(0, it.aheadHorizon)) }
    }

    fun toggleWhatIf(key: String) {
        updateAndPersist(syncConfig = true) { st ->
            val w = st.whatIf
            val next = when (key) {
                "flightsMarch" -> w.copy(flightsMarch = !w.flightsMarch)
                "tenLessDay" -> w.copy(tenLessDay = !w.tenLessDay)
                "stopGym" -> w.copy(stopGym = !w.stopGym)
                "noStudioWork" -> w.copy(noStudioWork = !w.noStudioWork)
                else -> w
            }
            st.copy(whatIf = next)
        }
    }

    // Cards
    fun setCardTab(tab: String) {
        updateAndPersist { it.copy(cardTab = tab) }
    }

    fun toggleDebitReveal() {
        updateAndPersist { it.copy(cardRevealed = !it.cardRevealed) }
    }

    fun toggleDebitFreeze() {
        val nextFrozen = !_state.value.cardFrozen
        val cur = _state.value
        pendingDebitOverride = PendingDebitOverride(
            bank = cur.debitBank,
            last4 = cur.debitLast4,
            expiry = cur.debitExpiry,
            wallet = cur.debitWallet,
            frozen = nextFrozen,
            createdAtMs = System.currentTimeMillis()
        )
        updateAndPersist(syncConfig = true) { it.copy(cardFrozen = nextFrozen) }
        showToast(if (nextFrozen) "Tarjeta congelada" else "Tarjeta activa")
    }

    fun setDebitWallet(wallet: String) {
        val normalized = if (wallet == "plin") "plin" else "yape"
        val cur = _state.value
        if (cur.debitWallet == normalized) return
        val label = if (normalized == "plin") "Plin" else "Yape"
        pendingDebitOverride = PendingDebitOverride(
            bank = cur.debitBank,
            last4 = cur.debitLast4,
            expiry = cur.debitExpiry,
            wallet = normalized,
            frozen = cur.cardFrozen,
            createdAtMs = System.currentTimeMillis()
        )
        updateAndPersist(syncConfig = false, skipDefaultConfigSync = true) { st ->
            val updatedWidgetMethod = if (st.widgetMethod == "Yape" || st.widgetMethod == "Plin" || st.widgetMethod.isBlank()) label else st.widgetMethod
            st.copy(debitWallet = normalized, widgetMethod = updatedWidgetMethod)
        }
        syncDebitFieldsIfSignedIn(_state.value)
        showToast("Débito vinculado a $label")
    }

    fun updateDebitCard(bank: String, last4: String, expiry: String, wallet: String) {
        val digits = last4.filter { it.isDigit() }
        if (digits.isNotEmpty() && digits.length < 4) {
            showToast("Ingresa los 4 últimos dígitos de la tarjeta")
            return
        }
        val cur = _state.value
        val cleanBank = bank.trim().ifBlank { "Banco principal" }.take(60)
        val cleanLast4 = if (digits.length >= 4) {
            digits.takeLast(4)
        } else {
            cur.debitLast4.filter { it.isDigit() }.takeLast(4).padStart(4, '0')
        }
        val cleanExpiry = expiry.trim().take(8)
        val normalizedWallet = if (wallet == "plin") "plin" else "yape"
        val walletLabel = if (normalizedWallet == "plin") "Plin" else "Yape"
        pendingDebitOverride = PendingDebitOverride(
            bank = cleanBank,
            last4 = cleanLast4,
            expiry = cleanExpiry,
            wallet = normalizedWallet,
            frozen = cur.cardFrozen,
            createdAtMs = System.currentTimeMillis()
        )
        updateAndPersist(syncConfig = false, skipDefaultConfigSync = true) { st ->
            val updatedWidgetMethod = when {
                st.widgetMethod == "Yape" || st.widgetMethod == "Plin" || st.widgetMethod.isBlank() -> walletLabel
                st.widgetMethod.startsWith("Débito") -> "Débito •• $cleanLast4"
                else -> st.widgetMethod
            }
            st.copy(
                debitBank = cleanBank,
                debitLast4 = cleanLast4,
                debitExpiry = cleanExpiry,
                debitWallet = normalizedWallet,
                widgetMethod = updatedWidgetMethod
            )
        }
        syncDebitFieldsIfSignedIn(_state.value)
        closeSheet()
        showToast("Tarjeta de débito actualizada ($walletLabel)")
    }

    fun selectCreditCard(idx: Int) {
        updateAndPersist { it.copy(activeCreditCardIdx = idx.coerceIn(0, max(0, it.creditCards.lastIndex))) }
    }

    fun toggleCreditReveal() {
        updateAndPersist { st ->
            st.copy(
                creditCards = st.creditCards.mapIndexed { idx, c ->
                    if (idx == st.activeCreditCardIdx) c.copy(revealed = !c.revealed) else c
                }
            )
        }
    }

    fun toggleCreditFreeze() {
        var nowFrozen = false
        var updatedCard: CreditCardItem? = null
        updateAndPersist { st ->
            st.copy(
                creditCards = st.creditCards.mapIndexed { idx, c ->
                    if (idx == st.activeCreditCardIdx) {
                        nowFrozen = !c.frozen
                        val next = c.copy(frozen = nowFrozen)
                        updatedCard = next
                        next
                    } else c
                }
            )
        }
        updatedCard?.let { card -> mirrorCloud { cloudRepo.upsertCreditCard(card) } }
        showToast(if (nowFrozen) "Tarjeta congelada" else "Tarjeta activa")
    }

    fun payCreditCard(displayAmount: Double, sourceAccountKey: String = "everyday") {
        val st = _state.value
        val card = st.creditCards.getOrNull(st.activeCreditCardIdx) ?: return
        val baseUsd = min(card.balance, MoMoneyCalculations.toBaseUSD(st, displayAmount))
        if (baseUsd <= 0.0) {
            showToast("Ingresa un monto válido")
            return
        }
        val sourceAvail = if (sourceAccountKey == "savings") st.accounts.savings else st.accounts.everyday
        if (baseUsd > sourceAvail + 0.01) {
            val label = if (sourceAccountKey == "savings") "Ahorros" else "Diario"
            showToast("Saldo insuficiente en $label")
            return
        }
        val sourceLabel = if (sourceAccountKey == "savings") "Ahorros" else "Débito •• ${st.debitLast4.ifBlank { "4821" }}"
        val now = Calendar.getInstance()
        val time = String.format(Locale.US, "%02d:%02d", now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE))
        val tx = TransactionItem(
            id = System.currentTimeMillis(),
            name = "Pago ${card.alias}",
            cat = "compras",
            dateISO = MoMoneyCalculations.todayIso(),
            time = time,
            amount = -baseUsd,
            account = sourceLabel,
            txType = "transfer",
            notes = "Abono a tarjeta •• ${card.last4} desde ${if (sourceAccountKey == "savings") "Ahorros" else "Diario"}",
            cardId = card.id
        )
        var updatedCard: CreditCardItem? = null
        updateAndPersist(syncConfig = true) { current ->
            val newEveryday = if (sourceAccountKey == "savings") current.accounts.everyday else max(0.0, current.accounts.everyday - baseUsd)
            val newSavings = if (sourceAccountKey == "savings") max(0.0, current.accounts.savings - baseUsd) else current.accounts.savings
            val newWorth = recomputeWorthTail(current.worthData, newEveryday, newSavings, current.accounts.invested)
            current.copy(
                creditCards = current.creditCards.mapIndexed { idx, c ->
                    if (idx == current.activeCreditCardIdx) {
                        val next = c.copy(balance = max(0.0, c.balance - baseUsd))
                        updatedCard = next
                        next
                    } else c
                },
                accounts = current.accounts.copy(everyday = newEveryday, savings = newSavings),
                transactions = listOf(tx) + current.transactions,
                worthData = newWorth
            )
        }
        mirrorCloud { cloudRepo.upsertTransaction(tx) }
        updatedCard?.let { c -> mirrorCloud { cloudRepo.upsertCreditCard(c) } }
        closeSheet()
        showToast("Pago aplicado a ${card.alias}")
    }

    fun addCreditCard(
        alias: String,
        bank: String,
        last4: String,
        limitDisplay: Double,
        balanceDisplay: Double,
        cardType: String = "credit",
        expiry: String = "08/30",
        linkedWallet: String = ""
    ) {
        val st = _state.value
        val digits = last4.filter { it.isDigit() }
        if (digits.isNotEmpty() && digits.length < 4) {
            showToast("Ingresa los 4 últimos dígitos de la tarjeta")
            return
        }
        val cleanLast4 = digits.takeLast(4).padStart(4, '0')
        val resolvedType = if (cardType == "debit") "debit" else "credit"
        val resolvedWallet = if (resolvedType == "debit" && linkedWallet in listOf("yape", "plin")) linkedWallet else ""
        val cleanExpiry = expiry.trim().ifBlank { "08/30" }.take(10)
        val palettes = listOf("indigo", "emerald", "rose", "slate")
        val card = CreditCardItem(
            id = "cc-${System.currentTimeMillis()}",
            alias = alias.trim().ifEmpty { if (resolvedType == "debit") "Débito Nueva" else "Crédito Nueva" },
            bank = bank.trim().ifEmpty { "Banco Personal" },
            network = if (st.creditCards.size % 2 == 0) "Visa" else "Mastercard",
            last4 = cleanLast4,
            fullNumber = "•••• •••• •••• $cleanLast4",
            expiry = cleanExpiry,
            cvv = "•••",
            limit = max(100.0, MoMoneyCalculations.toBaseUSD(st, limitDisplay)),
            balance = max(0.0, MoMoneyCalculations.toBaseUSD(st, balanceDisplay)),
            cutoffDay = 18,
            dueDay = 5,
            paletteKey = palettes[st.creditCards.size % palettes.size],
            cardType = resolvedType,
            linkedWallet = resolvedWallet
        )
        updateAndPersist { current ->
            val list = current.creditCards + card
            current.copy(
                creditCards = list,
                activeCreditCardIdx = list.lastIndex,
                cardTab = "credit"
            )
        }
        mirrorCloud { cloudRepo.upsertCreditCard(card) }
        closeSheet()
        showToast("Tarjeta añadida")
    }

    fun editCreditCard(
        cardId: String,
        alias: String,
        bank: String,
        last4: String,
        limitDisplay: Double,
        balanceDisplay: Double,
        cutoffDay: Int,
        dueDay: Int,
        paletteKey: String,
        cardType: String = "credit",
        expiry: String = "",
        linkedWallet: String = ""
    ) {
        val st = _state.value
        val digits = last4.filter { it.isDigit() }
        if (digits.isNotEmpty() && digits.length < 4) {
            showToast("Ingresa los 4 últimos dígitos de la tarjeta")
            return
        }
        val cleanLast4 = digits.takeLast(4).padStart(4, '0')
        val limitUsd = max(100.0, MoMoneyCalculations.toBaseUSD(st, limitDisplay))
        val balanceUsd = max(0.0, MoMoneyCalculations.toBaseUSD(st, balanceDisplay))
        val cleanCutoff = cutoffDay.coerceIn(1, 31)
        val cleanDue = dueDay.coerceIn(1, 31)
        val cleanPalette = if (paletteKey in listOf("indigo", "emerald", "rose", "slate")) paletteKey else "indigo"
        val resolvedType = if (cardType == "debit") "debit" else "credit"
        val resolvedWallet = if (resolvedType == "debit" && linkedWallet in listOf("yape", "plin")) linkedWallet else ""

        var updatedCard: CreditCardItem? = null
        updateAndPersist { current ->
            current.copy(
                creditCards = current.creditCards.map { c ->
                    if (c.id == cardId) {
                        val next = c.copy(
                            alias = alias.trim().ifEmpty { c.alias },
                            bank = bank.trim().ifEmpty { c.bank },
                            last4 = cleanLast4,
                            fullNumber = "•••• •••• •••• $cleanLast4",
                            expiry = expiry.trim().ifBlank { c.expiry }.take(10),
                            limit = limitUsd,
                            balance = balanceUsd,
                            cutoffDay = cleanCutoff,
                            dueDay = cleanDue,
                            paletteKey = cleanPalette,
                            cardType = resolvedType,
                            linkedWallet = resolvedWallet
                        )
                        updatedCard = next
                        next
                    } else c
                }
            )
        }
        updatedCard?.let { card -> mirrorCloud { cloudRepo.upsertCreditCard(card) } }
        closeSheet()
        showToast("Tarjeta actualizada")
    }

    fun deleteCreditCard(cardId: String) {
        val unlinkedTxs = mutableListOf<TransactionItem>()
        val unlinkedSubs = mutableListOf<SubscriptionItem>()
        updateAndPersist { current ->
            val cleanedTxs = current.transactions.map { tx ->
                if (tx.cardId == cardId) {
                    val next = tx.copy(cardId = null)
                    unlinkedTxs.add(next)
                    next
                } else tx
            }
            val cleanedSubs = current.subscriptions.map { sub ->
                if (sub.cardId == cardId) {
                    val next = sub.copy(cardId = null)
                    unlinkedSubs.add(next)
                    next
                } else sub
            }
            val remaining = current.creditCards.filterNot { it.id == cardId }
            val nextIdx = if (remaining.isEmpty()) 0 else current.activeCreditCardIdx.coerceIn(0, remaining.lastIndex)
            current.copy(
                creditCards = remaining,
                activeCreditCardIdx = nextIdx,
                transactions = cleanedTxs,
                subscriptions = cleanedSubs
            )
        }
        mirrorCloud { cloudRepo.deleteCreditCard(cardId) }
        unlinkedTxs.forEach { tx -> mirrorCloud { cloudRepo.upsertTransaction(tx) } }
        unlinkedSubs.forEach { sub -> mirrorCloud { cloudRepo.upsertSubscription(sub) } }
        closeSheet()
        showToast("Tarjeta eliminada")
    }

    // Goals
    fun addGoal(name: String, targetDisplay: Double, initialDisplay: Double, note: String, icon: String, colorHex: Long) {
        val st = _state.value
        val goal = GoalItem(
            id = "g-${System.currentTimeMillis()}",
            name = name.trim().ifEmpty { "Meta personal" },
            current = max(0.0, MoMoneyCalculations.toBaseUSD(st, initialDisplay)),
            target = max(10.0, MoMoneyCalculations.toBaseUSD(st, targetDisplay)),
            icon = icon,
            colorHex = colorHex,
            note = note.trim().ifEmpty { "Meta personal" },
            custom = true
        )
        updateAndPersist { it.copy(goals = it.goals + goal) }
        mirrorCloud { cloudRepo.upsertGoal(goal) }
        closeSheet()
        showToast("Meta creada")
    }

    fun updateGoal(
        goalId: String,
        name: String,
        targetDisplay: Double,
        note: String,
        icon: String,
        colorHex: Long,
        currentDisplay: Double? = null
    ) {
        val st = _state.value
        val existingGoal = st.goals.firstOrNull { it.id == goalId } ?: return
        val newCurrentUsd = currentDisplay?.let { max(0.0, MoMoneyCalculations.toBaseUSD(st, it)) }
        val deltaUsd = if (newCurrentUsd != null) newCurrentUsd - existingGoal.current else 0.0
        val shouldSyncAdjustment = newCurrentUsd != null && kotlin.math.abs(deltaUsd) >= 0.01

        val nowMs = System.currentTimeMillis()
        val now = Calendar.getInstance()
        val time = String.format(Locale.US, "%02d:%02d", now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE))
        val today = MoMoneyCalculations.todayIso()
        val adjustContribution = if (shouldSyncAdjustment) {
            GoalContribution(
                id = "tx-$nowMs",
                dateISO = today,
                amount = deltaUsd,
                note = if (deltaUsd > 0) "Ajuste (+) en ${name.trim().ifEmpty { existingGoal.name }}" else "Ajuste (−) en ${name.trim().ifEmpty { existingGoal.name }}"
            )
        } else null
        val adjustTx = if (shouldSyncAdjustment) {
            TransactionItem(
                id = nowMs,
                name = if (deltaUsd > 0) "Ajuste meta (+): ${name.trim().ifEmpty { existingGoal.name }}" else "Ajuste meta (−): ${name.trim().ifEmpty { existingGoal.name }}",
                cat = "ahorro",
                dateISO = today,
                time = time,
                amount = -deltaUsd, // negative = everyday->savings, positive = savings->everyday
                account = "Débito •• ${st.debitLast4.ifBlank { "4821" }}",
                txType = "transfer",
                notes = "Ajuste manual desde editar meta",
                goalId = goalId
            )
        } else null

        var updatedGoal: GoalItem? = null
        updateAndPersist(syncConfig = shouldSyncAdjustment) { current ->
            val newEveryday = if (shouldSyncAdjustment) max(0.0, current.accounts.everyday - deltaUsd) else current.accounts.everyday
            val newSavings = if (shouldSyncAdjustment) max(0.0, current.accounts.savings + deltaUsd) else current.accounts.savings
            val customTotal = current.accounts.customSavingsFunds.sumOf { it.amount }
            val newWorth = if (shouldSyncAdjustment) {
                recomputeWorthTail(current.worthData, newEveryday, newSavings, current.accounts.invested, customTotal)
            } else current.worthData

            current.copy(
                goals = current.goals.map { g ->
                    if (g.id == goalId) {
                        val next = g.copy(
                            name = name.trim().ifEmpty { g.name },
                            target = max(1.0, MoMoneyCalculations.toBaseUSD(st, targetDisplay)),
                            current = newCurrentUsd ?: g.current,
                            note = note.trim(),
                            icon = icon,
                            colorHex = colorHex,
                            contributions = if (adjustContribution != null) g.contributions + adjustContribution else g.contributions
                        )
                        updatedGoal = next
                        next
                    } else g
                },
                transactions = if (adjustTx != null) listOf(adjustTx) + current.transactions else current.transactions,
                accounts = if (shouldSyncAdjustment) current.accounts.copy(everyday = newEveryday, savings = newSavings) else current.accounts,
                sankeyAllocations = if (shouldSyncAdjustment) current.sankeyAllocations.copy(ahorro = max(0.0, current.sankeyAllocations.ahorro + deltaUsd)) else current.sankeyAllocations,
                worthData = newWorth
            )
        }
        updatedGoal?.let { g -> mirrorCloud { cloudRepo.upsertGoal(g) } }
        adjustTx?.let { tx -> mirrorCloud { cloudRepo.upsertTransaction(tx) } }
        closeSheet()
        showToast("Meta actualizada")
    }

    fun contributeGoal(goalId: String, displayAmount: Double) {
        if (displayAmount <= 0.0) return
        val st = _state.value
        val goal = st.goals.firstOrNull { it.id == goalId } ?: return
        val baseUsd = MoMoneyCalculations.toBaseUSD(st, displayAmount)
        val nowMs = System.currentTimeMillis()
        val now = Calendar.getInstance()
        val time = String.format(Locale.US, "%02d:%02d", now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE))
        val today = MoMoneyCalculations.todayIso()
        val contribution = GoalContribution(
            id = "tx-$nowMs",
            dateISO = today,
            amount = baseUsd,
            note = "Aporte a ${goal.name}"
        )
        val tx = TransactionItem(
            id = nowMs,
            name = "Aporte meta: ${goal.name}",
            cat = "ahorro",
            dateISO = today,
            time = time,
            amount = -baseUsd,
            account = "Débito •• ${st.debitLast4.ifBlank { "4821" }}",
            txType = "transfer",
            notes = "Transferencia a ahorros (${goal.name})",
            goalId = goalId
        )
        var updatedGoal: GoalItem? = null
        updateAndPersist(syncConfig = true) { current ->
            val newEveryday = max(0.0, current.accounts.everyday - baseUsd)
            val newSavings = current.accounts.savings + baseUsd
            val customTotal = current.accounts.customSavingsFunds.sumOf { it.amount }
            val newWorth = recomputeWorthTail(current.worthData, newEveryday, newSavings, current.accounts.invested, customTotal)
            current.copy(
                goals = current.goals.map { g ->
                    if (g.id == goalId) {
                        val next = g.copy(
                            current = g.current + baseUsd,
                            contributions = g.contributions + contribution
                        )
                        updatedGoal = next
                        next
                    } else g
                },
                transactions = listOf(tx) + current.transactions,
                accounts = current.accounts.copy(everyday = newEveryday, savings = newSavings),
                sankeyAllocations = current.sankeyAllocations.copy(
                    ahorro = current.sankeyAllocations.ahorro + baseUsd
                ),
                worthData = newWorth
            )
        }
        updatedGoal?.let { g -> mirrorCloud { cloudRepo.upsertGoal(g) } }
        mirrorCloud { cloudRepo.upsertTransaction(tx) }
        if (_activeSheet.value is ActiveSheet.ContributeGoal) closeSheet()
        showToast("+${MoMoneyCalculations.currencySymbol(st)}${displayAmount.toInt()} a ${goal.name}")
    }

    fun withdrawGoal(goalId: String, displayAmount: Double) {
        if (displayAmount <= 0.0) {
            showToast("Ingresa un monto válido")
            return
        }
        val st = _state.value
        val goal = st.goals.firstOrNull { it.id == goalId } ?: return
        if (goal.current <= 0.0) {
            showToast("Esta meta no tiene saldo para retirar")
            return
        }
        val requestedUsd = MoMoneyCalculations.toBaseUSD(st, displayAmount)
        val actualUsd = min(goal.current, requestedUsd)
        val actualDisplay = MoMoneyCalculations.toDisplayAmount(st, actualUsd)

        val nowMs = System.currentTimeMillis()
        val now = Calendar.getInstance()
        val time = String.format(Locale.US, "%02d:%02d", now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE))
        val today = MoMoneyCalculations.todayIso()
        val contribution = GoalContribution(
            id = "tx-$nowMs",
            dateISO = today,
            amount = -actualUsd,
            note = "Retiro de ${goal.name}"
        )
        val tx = TransactionItem(
            id = nowMs,
            name = "Retiro meta: ${goal.name}",
            cat = "ahorro",
            dateISO = today,
            time = time,
            amount = actualUsd, // positive = returns from savings to everyday
            account = "Débito •• ${st.debitLast4.ifBlank { "4821" }}",
            txType = "transfer",
            notes = "Devolución a saldo diario (${goal.name})",
            goalId = goalId
        )
        var updatedGoal: GoalItem? = null
        updateAndPersist(syncConfig = true) { current ->
            val newEveryday = current.accounts.everyday + actualUsd
            val newSavings = max(0.0, current.accounts.savings - actualUsd)
            val customTotal = current.accounts.customSavingsFunds.sumOf { it.amount }
            val newWorth = recomputeWorthTail(current.worthData, newEveryday, newSavings, current.accounts.invested, customTotal)
            current.copy(
                goals = current.goals.map { g ->
                    if (g.id == goalId) {
                        val next = g.copy(
                            current = max(0.0, g.current - actualUsd),
                            contributions = g.contributions + contribution
                        )
                        updatedGoal = next
                        next
                    } else g
                },
                transactions = listOf(tx) + current.transactions,
                accounts = current.accounts.copy(everyday = newEveryday, savings = newSavings),
                sankeyAllocations = current.sankeyAllocations.copy(
                    ahorro = max(0.0, current.sankeyAllocations.ahorro - actualUsd)
                ),
                worthData = newWorth
            )
        }
        updatedGoal?.let { g -> mirrorCloud { cloudRepo.upsertGoal(g) } }
        mirrorCloud { cloudRepo.upsertTransaction(tx) }
        if (_activeSheet.value is ActiveSheet.ContributeGoal) closeSheet()
        showToast("−${MoMoneyCalculations.currencySymbol(st)}${String.format(Locale.US, "%.2f", actualDisplay)} de ${goal.name}")
    }

    fun deleteGoalContribution(goalId: String, contributionId: String) {
        val st = _state.value
        val goal = st.goals.firstOrNull { it.id == goalId } ?: return
        val contrib = goal.contributions.firstOrNull { it.id == contributionId } ?: return
        val linkedTxId = contributionId.removePrefix("tx-").toLongOrNull()
        val delta = contrib.amount // positive = was deposit, negative = was withdrawal

        var updatedGoal: GoalItem? = null
        var deletedTxId: Long? = null
        updateAndPersist(syncConfig = true) { current ->
            val newEveryday = max(0.0, current.accounts.everyday + delta)
            val newSavings = max(0.0, current.accounts.savings - delta)
            val customTotal = current.accounts.customSavingsFunds.sumOf { it.amount }
            val newWorth = recomputeWorthTail(current.worthData, newEveryday, newSavings, current.accounts.invested, customTotal)
            val nextTxs = if (linkedTxId != null && current.transactions.any { it.id == linkedTxId }) {
                deletedTxId = linkedTxId
                current.transactions.filterNot { it.id == linkedTxId }
            } else current.transactions

            current.copy(
                goals = current.goals.map { g ->
                    if (g.id == goalId) {
                        val next = g.copy(
                            current = max(0.0, g.current - delta),
                            contributions = g.contributions.filterNot { it.id == contributionId }
                        )
                        updatedGoal = next
                        next
                    } else g
                },
                transactions = nextTxs,
                accounts = current.accounts.copy(everyday = newEveryday, savings = newSavings),
                sankeyAllocations = current.sankeyAllocations.copy(
                    ahorro = max(0.0, current.sankeyAllocations.ahorro - delta)
                ),
                worthData = newWorth
            )
        }
        updatedGoal?.let { g -> mirrorCloud { cloudRepo.upsertGoal(g) } }
        deletedTxId?.let { txId -> mirrorCloud { cloudRepo.deleteTransaction(txId) } }
        showToast("Registro revertido de ${goal.name}")
    }

    fun deleteGoal(goalId: String) {
        val unlinkedTxs = mutableListOf<TransactionItem>()
        updateAndPersist { st ->
            val cleanedTxs = st.transactions.map { tx ->
                if (tx.goalId == goalId) {
                    val next = tx.copy(goalId = null)
                    unlinkedTxs.add(next)
                    next
                } else tx
            }
            st.copy(
                goals = st.goals.filterNot { g -> g.id == goalId },
                transactions = cleanedTxs
            )
        }
        mirrorCloud { cloudRepo.deleteGoal(goalId) }
        unlinkedTxs.forEach { tx -> mirrorCloud { cloudRepo.upsertTransaction(tx) } }
        showToast("Meta eliminada")
    }

    // Loans
    fun setLoanFilter(filter: String) {
        updateAndPersist { it.copy(loanFilter = filter) }
    }

    fun addLoan(
        type: String,
        person: String,
        amountDisplay: Double,
        paidDisplay: Double,
        dueDate: String,
        note: String,
        personAvatar: String = "neutral"
    ) {
        val st = _state.value
        val amountUsd = MoMoneyCalculations.toBaseUSD(st, amountDisplay)
        val paidUsd = min(amountUsd, max(0.0, MoMoneyCalculations.toBaseUSD(st, paidDisplay)))
        if (person.isBlank() || amountUsd <= 0.0) {
            showToast("Completa persona y monto")
            return
        }
        val safeAvatar = when (personAvatar) {
            "male", "female" -> personAvatar
            else -> "neutral"
        }
        val loan = LoanItem(
            id = "ln-${System.currentTimeMillis()}",
            type = type,
            person = person.trim(),
            amount = amountUsd,
            paid = paidUsd,
            dueDate = dueDate.ifBlank { MoMoneyCalculations.addDaysIso(MoMoneyCalculations.todayIso(), 30) },
            note = note.trim(),
            settled = paidUsd >= amountUsd - 0.01,
            personAvatar = safeAvatar
        )
        updateAndPersist { it.copy(loans = listOf(loan) + it.loans) }
        mirrorCloud { cloudRepo.upsertLoan(loan) }
        closeSheet()
        showToast("Préstamo registrado")
    }

    fun payLoan(loanId: String, displayAmount: Double, logInActivity: Boolean) {
        val st = _state.value
        val loan = st.loans.firstOrNull { it.id == loanId } ?: return
        val baseUsd = MoMoneyCalculations.toBaseUSD(st, displayAmount)
        if (baseUsd <= 0.0) return

        val now = Calendar.getInstance()
        val time = String.format(Locale.US, "%02d:%02d", now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE))

        var updatedLoan: LoanItem? = null
        var createdTx: TransactionItem? = null
        updateAndPersist(syncConfig = logInActivity) { current ->
            val updatedLoans = current.loans.map { l ->
                if (l.id == loanId) {
                    val nextPaid = min(l.amount, l.paid + baseUsd)
                    val next = l.copy(paid = nextPaid, settled = nextPaid >= l.amount - 0.01)
                    updatedLoan = next
                    next
                } else l
            }
            if (logInActivity) {
                val incoming = loan.type == "lent"
                val tx = TransactionItem(
                    id = System.currentTimeMillis(),
                    name = "Abono préstamo: ${loan.person}",
                    cat = "prestamo",
                    dateISO = MoMoneyCalculations.todayIso(),
                    time = time,
                    amount = if (incoming) baseUsd else -baseUsd,
                    account = "Débito •• ${st.debitLast4.ifBlank { "4821" }}",
                    txType = if (incoming) "income" else "expense",
                    notes = loan.note,
                    loanId = loan.id
                )
                createdTx = tx
                val newEveryday = max(0.0, current.accounts.everyday + tx.amount)
                val customTotal = current.accounts.customSavingsFunds.sumOf { it.amount }
                val newWorth = recomputeWorthTail(current.worthData, newEveryday, current.accounts.savings, current.accounts.invested, customTotal)
                current.copy(
                    loans = updatedLoans,
                    transactions = listOf(tx) + current.transactions,
                    accounts = current.accounts.copy(everyday = newEveryday),
                    worthData = newWorth
                )
            } else {
                current.copy(loans = updatedLoans)
            }
        }
        updatedLoan?.let { l -> mirrorCloud { cloudRepo.upsertLoan(l) } }
        createdTx?.let { tx -> mirrorCloud { cloudRepo.upsertTransaction(tx) } }
        closeSheet()
        showToast("Abono registrado")
    }

    fun markLoanPaid(loanId: String) {
        val person = _state.value.loans.firstOrNull { it.id == loanId }?.person ?: return
        var updatedLoan: LoanItem? = null
        updateAndPersist { st ->
            st.copy(
                loans = st.loans.map { l ->
                    if (l.id == loanId) {
                        val next = l.copy(paid = l.amount, settled = true)
                        updatedLoan = next
                        next
                    } else l
                }
            )
        }
        updatedLoan?.let { l -> mirrorCloud { cloudRepo.upsertLoan(l) } }
        showToast("Préstamo de $person marcado como pagado")
    }

    fun deleteLoan(loanId: String) {
        val unlinkedTxs = mutableListOf<TransactionItem>()
        updateAndPersist { st ->
            val cleanedTxs = st.transactions.map { tx ->
                if (tx.loanId == loanId) {
                    val next = tx.copy(loanId = null)
                    unlinkedTxs.add(next)
                    next
                } else tx
            }
            st.copy(
                loans = st.loans.filterNot { l -> l.id == loanId },
                transactions = cleanedTxs
            )
        }
        mirrorCloud { cloudRepo.deleteLoan(loanId) }
        unlinkedTxs.forEach { tx -> mirrorCloud { cloudRepo.upsertTransaction(tx) } }
        showToast("Préstamo eliminado")
    }

    // Subscriptions
    fun saveSubscription(
        existingId: String?,
        name: String,
        providerKey: String,
        category: String,
        displayAmount: Double,
        billingDay: Int,
        billingCycle: String,
        billingMonth: Int,
        account: String,
        colorHex: Long,
        note: String,
        cardId: String? = null,
        active: Boolean = true
    ) {
        val st = _state.value
        val baseUsd = MoMoneyCalculations.toBaseUSD(st, displayAmount)
        if (name.isBlank() || baseUsd <= 0.0) {
            showToast("Completa nombre y monto válido")
            return
        }
        val cleanDay = billingDay.coerceIn(1, 31)
        val cleanMonth = billingMonth.coerceIn(1, 12)
        val existing = existingId?.let { id -> st.subscriptions.firstOrNull { it.id == id } }
        val resolvedCardId = if (
            cardId != null ||
            account.startsWith("Crédito") ||
            (account.startsWith("Débito") && st.creditCards.any { it.cardType == "debit" && account.contains(it.last4) })
        ) {
            val idx = resolveCardIndex(st.creditCards, cardId, account, st.activeCreditCardIdx)
            if (idx >= 0) st.creditCards[idx].id else null
        } else null
        val item = SubscriptionItem(
            id = existing?.id ?: "sub-${System.currentTimeMillis()}",
            name = name.trim(),
            providerKey = providerKey.ifBlank { "other" },
            category = category.ifBlank { "otros" },
            amount = baseUsd,
            billingDay = cleanDay,
            billingCycle = if (billingCycle == "yearly") "yearly" else "monthly",
            billingMonth = cleanMonth,
            paidMonths = existing?.paidMonths ?: emptyList(),
            account = account.ifBlank { "Débito •• ${st.debitLast4.ifBlank { "4821" }}" },
            cardId = resolvedCardId,
            colorHex = colorHex,
            note = note.trim(),
            active = active
        )
        updateAndPersist { current ->
            val updated = if (existing != null) {
                current.subscriptions.map { if (it.id == existing.id) item else it }
            } else {
                current.subscriptions + item
            }
            current.copy(subscriptions = updated.sortedBy { it.billingDay })
        }
        mirrorCloud { cloudRepo.upsertSubscription(item) }
        closeSheet()
        showToast(if (existing != null) "${item.name} actualizada" else "${item.name} agregada al calendario")
    }

    fun toggleSubscriptionActive(subId: String) {
        var updatedSub: SubscriptionItem? = null
        updateAndPersist { current ->
            current.copy(
                subscriptions = current.subscriptions.map { s ->
                    if (s.id == subId) {
                        val next = s.copy(active = !s.active)
                        updatedSub = next
                        next
                    } else s
                }
            )
        }
        updatedSub?.let { s ->
            mirrorCloud { cloudRepo.upsertSubscription(s) }
            showToast(if (s.active) "${s.name} reactivada" else "${s.name} pausada")
        }
    }

    fun paySubscription(
        subId: String,
        yearMonth: String,
        displayAmount: Double,
        logInActivity: Boolean
    ) {
        val st = _state.value
        val sub = st.subscriptions.firstOrNull { it.id == subId } ?: return
        val baseUsd = if (displayAmount > 0.0) MoMoneyCalculations.toBaseUSD(st, displayAmount) else sub.amount
        val now = Calendar.getInstance()
        val time = String.format(Locale.US, "%02d:%02d", now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE))
        val today = MoMoneyCalculations.todayIso()
        val targetDateISO = if (yearMonth == today.take(7)) {
            today
        } else {
            val parts = yearMonth.split("-")
            val y = parts.getOrNull(0)?.toIntOrNull() ?: MoMoneyCalculations.currentYear()
            val m0 = ((parts.getOrNull(1)?.toIntOrNull() ?: (MoMoneyCalculations.currentMonth0() + 1)) - 1).coerceIn(0, 11)
            val maxD = Calendar.getInstance().apply { set(y, m0, 1, 12, 0, 0) }.getActualMaximum(Calendar.DAY_OF_MONTH)
            String.format(Locale.US, "%04d-%02d-%02d", y, m0 + 1, sub.billingDay.coerceIn(1, maxD))
        }

        var updatedSub: SubscriptionItem? = null
        var createdTx: TransactionItem? = null
        val touchedCards = mutableListOf<CreditCardItem>()

        updateAndPersist(syncConfig = logInActivity) { current ->
            val nextSubs = current.subscriptions.map { s ->
                if (s.id == subId) {
                    val months = if (s.paidMonths.contains(yearMonth)) s.paidMonths else s.paidMonths + yearMonth
                    val next = s.copy(paidMonths = months)
                    updatedSub = next
                    next
                } else s
            }
            if (logInActivity) {
                val tx = TransactionItem(
                    id = System.currentTimeMillis(),
                    name = sub.name,
                    cat = "suscripciones",
                    dateISO = targetDateISO,
                    time = time,
                    amount = -baseUsd,
                    account = sub.account,
                    txType = "expense",
                    notes = "Cobro recurrente (${sub.billingCycle})",
                    isSubscription = true,
                    subscriptionId = sub.id,
                    cardId = sub.cardId
                )
                createdTx = tx
                val applied = applyTransactionImpact(current.copy(subscriptions = nextSubs), tx, +1.0, touchedCards)
                applied.copy(transactions = listOf(tx) + applied.transactions)
            } else {
                current.copy(subscriptions = nextSubs)
            }
        }
        updatedSub?.let { s -> mirrorCloud { cloudRepo.upsertSubscription(s) } }
        createdTx?.let { tx -> mirrorCloud { cloudRepo.upsertTransaction(tx) } }
        touchedCards.distinctBy { it.id }.forEach { c -> mirrorCloud { cloudRepo.upsertCreditCard(c) } }
        closeSheet()
        showToast("${sub.name} registrada como pagada")
    }

    fun unmarkSubscriptionPaid(subId: String, yearMonth: String) {
        val sub = _state.value.subscriptions.firstOrNull { it.id == subId } ?: return
        var updatedSub: SubscriptionItem? = null
        updateAndPersist { current ->
            current.copy(
                subscriptions = current.subscriptions.map { s ->
                    if (s.id == subId) {
                        val next = s.copy(paidMonths = s.paidMonths.filterNot { it == yearMonth })
                        updatedSub = next
                        next
                    } else s
                }
            )
        }
        updatedSub?.let { s -> mirrorCloud { cloudRepo.upsertSubscription(s) } }
        closeSheet()
        showToast("${sub.name} marcada como pendiente")
    }

    fun deleteSubscription(subId: String) {
        val name = _state.value.subscriptions.firstOrNull { it.id == subId }?.name ?: "Suscripción"
        val unlinkedTxs = mutableListOf<TransactionItem>()
        updateAndPersist { st ->
            val cleanedTxs = st.transactions.map { tx ->
                if (tx.subscriptionId == subId) {
                    val next = tx.copy(isSubscription = false, subscriptionId = null)
                    unlinkedTxs.add(next)
                    next
                } else tx
            }
            st.copy(
                subscriptions = st.subscriptions.filterNot { s -> s.id == subId },
                transactions = cleanedTxs
            )
        }
        mirrorCloud { cloudRepo.deleteSubscription(subId) }
        unlinkedTxs.forEach { tx -> mirrorCloud { cloudRepo.upsertTransaction(tx) } }
        closeSheet()
        showToast("$name eliminada")
    }

    // Export
    fun setExportRange(range: String) {
        updateAndPersist { it.copy(exportRange = range) }
    }

    fun exportExcel(context: Context) {
        val ok = ExportHelper.exportWorkbookXlsx(context, _state.value)
        showToast(if (ok) "Libro Excel (${_state.value.currency}) listo para compartir" else "No se pudo exportar Excel")
    }

    fun exportCsv(context: Context, kind: String) {
        val ok = ExportHelper.exportCsv(context, _state.value, kind)
        showToast(if (ok) "CSV de $kind listo para compartir" else "No se pudo exportar CSV")
    }

    // Widget
    fun setWidgetSize(size: String) {
        updateAndPersist { it.copy(widgetSize = size) }
    }

    fun setWidgetMode(mode: String) {
        updateAndPersist { st ->
            val validCats = if (mode == "expense") {
                MoMoneyCategories.expenseKeys(st.customCategories)
            } else {
                MoMoneyCategories.incomeKeys(st.customCategories)
            }
            val cat = if (validCats.contains(st.widgetCategory)) st.widgetCategory else validCats.first()
            st.copy(widgetMode = mode, widgetCategory = cat)
        }
    }

    fun setWidgetAmount(amount: Double) {
        updateAndPersist { it.copy(widgetAmount = max(0.0, amount)) }
    }

    fun setWidgetCategory(cat: String) {
        updateAndPersist { it.copy(widgetCategory = cat) }
    }

    fun setWidgetMethod(method: String) {
        updateAndPersist { it.copy(widgetMethod = method) }
    }

    fun setWidgetConcept(concept: String) {
        updateAndPersist(immediatePersist = false) { it.copy(widgetConcept = concept) }
    }

    fun submitWidgetEntry(fromSheet: Boolean, overrideAmount: Double? = null) {
        val st = _state.value
        val dispAmt = overrideAmount ?: st.widgetAmount
        if (dispAmt <= 0.0) {
            showToast("Ingresa un monto válido")
            return
        }
        val isExp = if (overrideAmount != null) true else st.widgetMode == "expense"
        val baseUsd = MoMoneyCalculations.toBaseUSD(st, dispAmt)
        val signedUsd = if (isExp) -baseUsd else baseUsd
        val cat = st.widgetCategory.ifBlank { "comida" }
        val catInfo = MoMoneyCategories.get(cat)
        val name = st.widgetConcept.trim().ifEmpty { "${if (isExp) "Consumo" else "Ingreso"} · ${catInfo.label}" }
        val now = Calendar.getInstance()
        val time = String.format(Locale.US, "%02d:%02d", now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE))

        val defaultWalletLabel = if (st.debitWallet == "plin") "Plin" else "Yape"
        val rawMethod = st.widgetMethod.ifBlank { defaultWalletLabel }
        val normalizedMethod = if (rawMethod == "Débito") "Débito •• ${st.debitLast4.ifBlank { "4821" }}" else rawMethod
        val resolvedCard = if (
            normalizedMethod.startsWith("Crédito") ||
            (normalizedMethod.startsWith("Débito") && st.creditCards.any { it.cardType == "debit" && normalizedMethod.contains(it.last4) })
        ) {
            val idx = resolveCardIndex(st.creditCards, null, normalizedMethod, st.activeCreditCardIdx)
            if (idx >= 0) st.creditCards[idx] else null
        } else null
        val finalAccount = resolvedCard?.let { card ->
            val typeLbl = if (card.cardType == "debit") "Débito" else "Crédito"
            "$typeLbl •• ${card.last4}"
        } ?: normalizedMethod

        val tx = TransactionItem(
            id = System.currentTimeMillis(),
            name = name,
            cat = cat,
            dateISO = MoMoneyCalculations.todayIso(),
            time = time,
            amount = signedUsd,
            account = finalAccount,
            txType = if (isExp) "expense" else "income",
            notes = "Registro rápido desde Widget",
            cardId = resolvedCard?.id
        )

        val touchedCards = mutableListOf<CreditCardItem>()
        updateAndPersist(syncConfig = true) { current ->
            val applied = applyTransactionImpact(current, tx, +1.0, touchedCards)
            applied.copy(
                transactions = listOf(tx) + applied.transactions,
                widgetConcept = ""
            )
        }
        mirrorCloud { cloudRepo.upsertTransaction(tx) }
        touchedCards.distinctBy { it.id }.forEach { c -> mirrorCloud { cloudRepo.upsertCreditCard(c) } }
        if (fromSheet) closeSheet()
        val sym = MoMoneyCalculations.currencySymbol(st)
        showToast("Registrado: ${if (isExp) "−" else "+"}$sym${String.format(Locale.US, "%.2f", dispAmt)} (${tx.account})")
    }

    fun resetAllData() {
        val current = _state.value
        val user = _cloud.value.user
        val uid = user.uid.takeIf { it.isNotBlank() }
        val fresh = repository.clearToEmpty(
            uid = uid,
            currency = current.currency,
            exchangeRate = current.exchangeRate
        ).copy(screen = current.screen, darkMode = current.darkMode)
        repository.save(fresh, uid)
        _state.value = fresh
        if (user.isSignedIn) {
            _cloud.update { it.copy(status = SyncStatus.SYNCING) }
            mirrorCloud { cloudRepo.pushFullState(user.displayName, user.email, fresh) }
        }
        MoMoneyWidgetBridge.refreshAll(getApplication(), fresh)
        closeSheet()
        showToast("Todos tus datos fueron limpiados a cero")
    }

    // Native Home/Lock Screen Widgets & Persistent Notification Bar Widget
    fun refreshWidgetSystemStatus() {
        val ctx = getApplication<Application>()
        viewModelScope.launch(Dispatchers.IO) {
            val next = WidgetSystemState(
                notifEnabled = repository.isNotifWidgetEnabled(),
                lockScreenPublic = repository.isNotifLockScreenPublic(),
                placedWidgetsCount = MoMoneyWidgetBridge.countPlacedWidgets(ctx),
                hasPermission = MoMoneyWidgetBridge.hasNotificationPermission(ctx),
                pinSupported = MoMoneyWidgetBridge.isPinSupported(ctx)
            )
            _widgetSystem.value = next
        }
    }

    fun setNotifWidgetEnabled(enabled: Boolean) {
        val ctx = getApplication<Application>()
        repository.saveNotifWidgetEnabled(enabled)
        if (enabled) {
            val posted = MoMoneyWidgetBridge.showPersistentNotification(
                ctx,
                _state.value,
                repository.isNotifLockScreenPublic()
            )
            if (posted) {
                showToast("Widget activo en barra de notificaciones y pantalla de bloqueo")
            } else {
                showToast("Permite las notificaciones para mostrar el widget en la barra")
            }
        } else {
            MoMoneyWidgetBridge.cancelPersistentNotification(ctx)
            showToast("Widget ocultado de la barra de notificaciones")
        }
        refreshWidgetSystemStatus()
    }

    fun setNotifLockScreenPublic(isPublic: Boolean) {
        val ctx = getApplication<Application>()
        repository.saveNotifLockScreenPublic(isPublic)
        if (repository.isNotifWidgetEnabled()) {
            MoMoneyWidgetBridge.showPersistentNotification(ctx, _state.value, isPublic)
        }
        refreshWidgetSystemStatus()
        showToast(
            if (isPublic) "Botones rápidos visibles en pantalla de encendido"
            else "Oculto hasta desbloquear"
        )
    }

    fun syncExternalWidgetTransactions() {
        val ctx = getApplication<Application>()
        val isSignedIn = _cloud.value.user.isSignedIn
        val cloudUid = _cloud.value.user.uid.takeIf { it.isNotBlank() }
        viewModelScope.launch(Dispatchers.IO) {
            val rev = repository.getExternalRevision()
            val pendingTxIds = repository.getPendingCloudTxIds()
            val pendingCardIds = repository.getPendingCloudCardIds()
            val uid = cloudUid ?: repository.loadActiveUid()
            if (!_cloud.value.isDemo && (rev != lastExternalRevision || pendingTxIds.isNotEmpty() || pendingCardIds.isNotEmpty())) {
                lastExternalRevision = rev
                val reloaded = repository.load(uid).copy(darkMode = repository.loadDarkModePreference())
                MoMoneyCategories.syncCustom(reloaded.customCategories)
                _state.value = reloaded
                if (isSignedIn && (pendingTxIds.isNotEmpty() || pendingCardIds.isNotEmpty())) {
                    val pendingTxSet = pendingTxIds.mapNotNull { it.toLongOrNull() }.toSet()
                    val newTxs = reloaded.transactions.filter { it.id in pendingTxSet }
                    newTxs.forEach { tx -> mirrorCloud { cloudRepo.upsertTransaction(tx) } }
                    val touchedCards = reloaded.creditCards.filter { it.id in pendingCardIds }
                    touchedCards.forEach { card -> mirrorCloud { cloudRepo.upsertCreditCard(card) } }
                    syncConfigIfSignedIn(reloaded)
                    repository.clearPendingCloudTxIds()
                    repository.clearPendingCloudCardIds()
                } else if (pendingTxIds.isNotEmpty() || pendingCardIds.isNotEmpty()) {
                    repository.clearPendingCloudTxIds()
                    repository.clearPendingCloudCardIds()
                }
            }
            val nextWidgetStatus = WidgetSystemState(
                notifEnabled = repository.isNotifWidgetEnabled(),
                lockScreenPublic = repository.isNotifLockScreenPublic(),
                placedWidgetsCount = MoMoneyWidgetBridge.countPlacedWidgets(ctx),
                hasPermission = MoMoneyWidgetBridge.hasNotificationPermission(ctx),
                pinSupported = MoMoneyWidgetBridge.isPinSupported(ctx)
            )
            _widgetSystem.value = nextWidgetStatus
            val currentState = _state.value
            MoMoneyWidgetBridge.refreshAll(ctx, currentState)
            if (!_cloud.value.isDemo) {
                MoMoneyAlertNotifier.evaluateAndDispatchSystemAlerts(ctx, currentState)
            }
        }
    }

    fun triggerAlertCheckNow() {
        val ctx = getApplication<Application>()
        val current = _state.value
        val alerts = MoMoneyAlertEngine.evaluateAlerts(current)
        refreshWidgetSystemStatus()
        if (alerts.isEmpty()) {
            showToast("Sin alertas pendientes de préstamos, suscripciones o topes")
            return
        }
        if (!MoMoneyWidgetBridge.hasNotificationPermission(ctx)) {
            showToast("Activa el permiso de notificaciones para recibir avisos en el teléfono")
            return
        }
        val sent = MoMoneyAlertNotifier.evaluateAndDispatchSystemAlerts(ctx, current, forceResend = true)
        showToast(
            if (sent > 0) "Se enviaron $sent ${if (sent == 1) "alerta" else "alertas"} al panel de notificaciones"
            else "No hay alertas nuevas por enviar"
        )
    }

    fun saveUpdateManifestUrl(url: String) {
        val clean = url.trim()
        _updateManifestUrl.value = clean
        repository.saveUpdateManifestUrl(clean)
    }

    fun checkForUpdates(silent: Boolean = false) {
        val targetUrl = _updateManifestUrl.value
        _updateState.value = UpdateCheckResult.Checking
        viewModelScope.launch {
            val result = MoMoneyUpdateChecker.checkForUpdates(targetUrl)
            _updateState.value = result
            if (result is UpdateCheckResult.UpdateAvailable) {
                _updateBannerDismissed.value = false
            }
            if (!silent) {
                when (result) {
                    is UpdateCheckResult.UpdateAvailable ->
                        showToast("Nueva versión disponible: v${result.manifest.version}")
                    is UpdateCheckResult.UpToDate ->
                        showToast("Mo Money v${result.localVersion} está al día")
                    is UpdateCheckResult.NoManifestConfigured ->
                        showToast("Versión actual v${result.localVersion} · Datos protegidos (Esquema v${MoMoneyStateMigration.CURRENT_SCHEMA_VERSION})")
                    is UpdateCheckResult.Error ->
                        showToast(result.message)
                    else -> Unit
                }
            }
        }
    }

    fun dismissUpdateBanner() {
        _updateBannerDismissed.value = true
    }

    fun openUpdateDownload(context: Context) {
        val current = _updateState.value as? UpdateCheckResult.UpdateAvailable ?: return
        val url = current.manifest.androidDownloadUrl.trim()
        val fileName = MoMoneyUpdateChecker.apkDisplayFileName(current.manifest.version)
        if (url.isNotBlank() && MoMoneyUpdateChecker.openDownloadUrl(context, url)) {
            showToast("Descargando $fileName...")
        } else {
            showToast("Actualiza con el archivo $fileName sin desinstalar la app.")
        }
    }
}
