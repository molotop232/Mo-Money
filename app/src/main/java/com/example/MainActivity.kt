package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.fragment.app.FragmentActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import com.example.data.AppScreen
import com.example.data.MoMoneyCalculations
import com.example.ui.ActiveSheet
import com.example.ui.AuthGateStatus
import com.example.ui.MoMoneyViewModel
import com.example.ui.components.AnimatedToastBanner
import com.example.ui.components.FloatingBottomDock
import com.example.ui.components.FloatingWidgetPill
import com.example.ui.components.MeshGradientBackground
import com.example.ui.components.MoMoneySheetHost
import com.example.ui.components.MoMoneyTopHeader
import com.example.ui.components.ProvideLiquidGlassBackdrop
import com.example.ui.components.liquidGlassBackdropSource
import com.example.ui.components.rememberLiquidGlassBackdropState
import com.example.ui.screens.ActivityScreen
import com.example.ui.screens.AheadScreen
import com.example.ui.screens.AuthCheckingScreen
import com.example.ui.screens.AuthSignInScreen
import com.example.ui.screens.BudgetsScreen
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.CardsScreen
import com.example.ui.screens.ExportScreen
import com.example.ui.screens.FlowScreen
import com.example.ui.screens.GoalsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InitialSetupWizard
import com.example.ui.screens.LoansScreen
import com.example.ui.screens.SubscriptionsScreen
import com.example.ui.screens.WidgetScreen
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import com.example.data.UpdateCheckResult
import com.example.data.configureAppCheck
import com.example.ui.auth.BiometricLockHelper
import com.example.ui.components.GlassStyle
import com.example.ui.components.LiquidGlassBar
import com.example.ui.components.LiquidGlassButton
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MoMoneyTheme
import com.example.ui.theme.OnInk
import com.example.ui.theme.PositiveGreen
import com.example.widget.MoMoneyAlertNotifier
import com.example.widget.MoMoneyWidgetBridge
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

class MainActivity : FragmentActivity() {
    private val viewModel: MoMoneyViewModel by viewModels()
    private var appUnlocked by mutableStateOf(false)
    private var biometricPromptInFlight = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        lifecycleScope.launch(Dispatchers.IO) {
            MoMoneyAlertNotifier.schedulePeriodicCheck(applicationContext)
        }
        handleWidgetLaunchIntent(intent)
        setContent {
            val appState by viewModel.state.collectAsStateWithLifecycle()
            val lockRequired = appState.userProfile.biometricLockEnabled && !appUnlocked
            MoMoneyTheme(
                darkMode = appState.darkMode,
                accentKey = appState.userProfile.accentKey
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    MoMoneyApp(vm = viewModel)
                    if (lockRequired) {
                        BiometricLockOverlay(
                            onUnlockClick = { triggerBiometricUnlock() }
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        configureAppCheck(this, intent)
        handleWidgetLaunchIntent(intent)
    }

    override fun onResume() {
        super.onResume()
        viewModel.syncExternalWidgetTransactions()
        val st = viewModel.state.value
        if (st.userProfile.biometricLockEnabled && !appUnlocked && !biometricPromptInFlight) {
            triggerBiometricUnlock()
        }
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations && !biometricPromptInFlight && viewModel.state.value.userProfile.biometricLockEnabled) {
            appUnlocked = false
        }
    }

    private fun triggerBiometricUnlock() {
        if (biometricPromptInFlight) return
        if (!BiometricLockHelper.canAuthenticate(this)) {
            appUnlocked = true
            return
        }
        biometricPromptInFlight = true
        BiometricLockHelper.authenticate(
            activity = this,
            title = "Desbloquear Mo Money",
            subtitle = "Confirma tu identidad para ver tus finanzas",
            onSuccess = {
                biometricPromptInFlight = false
                appUnlocked = true
            },
            onError = {
                biometricPromptInFlight = false
            }
        )
    }

    private fun handleWidgetLaunchIntent(intent: Intent?) {
        when (intent?.getStringExtra(MoMoneyWidgetBridge.EXTRA_OPEN_ROUTE)) {
            MoMoneyWidgetBridge.ROUTE_OPEN_EXPENSE ->
                viewModel.openSheet(ActiveSheet.QuickAddTransaction(defaultIsExpense = true))
            MoMoneyWidgetBridge.ROUTE_OPEN_INCOME ->
                viewModel.openSheet(ActiveSheet.QuickAddTransaction(defaultIsExpense = false))
            MoMoneyWidgetBridge.ROUTE_OPEN_QUICK_WIDGET ->
                viewModel.openSheet(ActiveSheet.QuickWidget)
            MoMoneyWidgetBridge.ROUTE_OPEN_QUICK_ADD ->
                viewModel.openSheet(ActiveSheet.QuickAddTransaction(defaultIsExpense = true))
        }
        val targetScreenName = intent?.getStringExtra(MoMoneyAlertNotifier.EXTRA_OPEN_SCREEN)
        if (!targetScreenName.isNullOrBlank()) {
            AppScreen.entries.firstOrNull { it.name == targetScreenName }?.let { screen ->
                viewModel.navigateFromIntent(screen)
            }
        }
    }
}

@Composable
private fun MoMoneyApp(vm: MoMoneyViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    val cloud by vm.cloud.collectAsStateWithLifecycle()
    val activeSheet by vm.activeSheet.collectAsStateWithLifecycle()
    val toastMessage by vm.toastMessage.collectAsStateWithLifecycle()
    val widgetSystem by vm.widgetSystem.collectAsStateWithLifecycle()
    val updateState by vm.updateState.collectAsStateWithLifecycle()
    val updateBannerDismissed by vm.updateBannerDismissed.collectAsStateWithLifecycle()
    val context = LocalContext.current

    // Attempt silent Google sign-in once for returning authorized users
    LaunchedEffect(Unit) {
        vm.attemptAutoSignInOnce(context)
    }

    when (cloud.authGate) {
        AuthGateStatus.CHECKING -> {
            AuthCheckingScreen()
            return
        }
        AuthGateStatus.SIGNED_OUT -> {
            AuthSignInScreen(
                cloud = cloud,
                onSignInClick = { vm.signInWithGoogle(context) },
                onEnterDemo = vm::enterDemoMode,
                onToggleDarkMode = vm::toggleDarkMode
            )
            return
        }
        AuthGateStatus.NEEDS_SETUP -> {
            InitialSetupWizard(
                cloud = cloud,
                initialProfile = state.userProfile,
                onComplete = vm::completeInitialSetup,
                onSignOut = { vm.signOutGoogle(context) },
                onToggleDarkMode = vm::toggleDarkMode
            )
            return
        }
        AuthGateStatus.DEMO, AuthGateStatus.READY -> Unit
    }

    key(cloud.user.uid) {
    val scrollState = rememberScrollState()
    val backdropState = rememberLiquidGlassBackdropState()
    backdropState.scrollTickProvider = { scrollState.value }

    // Scroll to top when navigating between screens
    LaunchedEffect(state.currentScreen) {
        scrollState.scrollTo(0)
    }

    // Back press returns from secondary screens or closes sheets
    BackHandler(enabled = state.currentScreen != AppScreen.HOME || activeSheet !is ActiveSheet.None) {
        vm.handleBack()
    }

    ProvideLiquidGlassBackdrop(backdropState) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Unblurred live source layer: sharp scrolling content refracts around floating glass rims
            MeshGradientBackground(
                modifier = Modifier.liquidGlassBackdropSource(backdropState)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 600.dp)
                        .align(Alignment.TopCenter)
                        .verticalScroll(scrollState)
                        .padding(horizontal = 16.dp)
                ) {
                    // Top clearance so content scrolls cleanly beneath floating glass header
                    Spacer(
                        modifier = Modifier
                            .windowInsetsPadding(WindowInsets.statusBars)
                            .height(86.dp)
                    )

                    if (cloud.isDemo) {
                        androidx.compose.material3.Surface(
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                            color = com.example.ui.theme.PositiveGreen.copy(alpha = 0.14f),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                com.example.ui.theme.PositiveGreen.copy(alpha = 0.4f)
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                                .testTag("demo_mode_banner")
                        ) {
                            androidx.compose.foundation.layout.Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceBetween
                            ) {
                                androidx.compose.foundation.layout.Column(modifier = Modifier.weight(1f)) {
                                    androidx.compose.material3.Text(
                                        text = "Modo Demo interactivo",
                                        fontSize = 12.sp,
                                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                                        color = com.example.ui.theme.PositiveGreen
                                    )
                                    androidx.compose.material3.Text(
                                        text = "Prueba libremente. Conecta Google para guardar tus datos.",
                                        fontSize = 10.5.sp,
                                        color = com.example.ui.theme.InkSecondary
                                    )
                                }
                                androidx.compose.material3.Surface(
                                    onClick = { vm.signInWithGoogle(context) },
                                    shape = androidx.compose.foundation.shape.CircleShape,
                                    color = com.example.ui.theme.InkPrimary,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("demo_connect_google_btn")
                                ) {
                                    androidx.compose.material3.Text(
                                        text = "Conectar Google",
                                        color = com.example.ui.theme.OnInk,
                                        fontSize = 11.sp,
                                        fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }

                    AnimatedContent(
                        targetState = state.currentScreen,
                        transitionSpec = {
                            (fadeIn(tween(140)) + slideInVertically(tween(140)) { it / 20 }) togetherWith fadeOut(tween(100))
                        },
                        label = "screenTransition"
                    ) { screen ->
                        when (screen) {
                            AppScreen.HOME -> HomeScreen(
                                state = state,
                                onNavigate = vm::navigate,
                                onPeriodChange = vm::setSummaryPeriod,
                                onTxClick = { id -> vm.openSheet(ActiveSheet.TransactionDetail(id)) },
                                onInvestedClick = { vm.showToast("Portafolio Invertido: +11.4% anual") },
                                onEditAccounts = { vm.openSheet(ActiveSheet.EditAccounts) },
                                onTransferAccounts = { vm.openSheet(ActiveSheet.TransferAccounts()) },
                                onConfirmRecurring = vm::confirmRecurringRule,
                                onSkipRecurring = vm::skipRecurringRuleForMonth,
                                onManageRecurring = { vm.openSheet(ActiveSheet.ManageRecurring) },
                                onBatchImportReceipts = { uris -> vm.openSheet(ActiveSheet.BatchReceiptImport(uris)) }
                            )
                            AppScreen.BUDGETS -> BudgetsScreen(
                                state = state,
                                onSelectBudget = vm::selectBudgetKey,
                                onEditBudget = { k -> vm.openSheet(ActiveSheet.EditBudget(k)) },
                                onEditAllBudgets = { vm.openSheet(ActiveSheet.EditAllBudgets) },
                                onRebalance = vm::rebalanceBudget,
                                onChangeMonth = vm::shiftBudgetMonth,
                                onTxClick = { id -> vm.openSheet(ActiveSheet.TransactionDetail(id)) },
                                onQuickAddCategory = { _ -> vm.openSheet(ActiveSheet.QuickAddTransaction()) }
                            )
                            AppScreen.FLOW -> FlowScreen(
                                state = state,
                                onSelectFlowKey = vm::selectFlowKey,
                                onChangeMonth = vm::shiftFlowMonth
                            )
                            AppScreen.ACTIVITY -> ActivityScreen(
                                state = state,
                                onSearchChange = vm::setActivitySearch,
                                onTypeChange = vm::setActivityType,
                                onCatChange = vm::setActivityCat,
                                onTxClick = { id -> vm.openSheet(ActiveSheet.TransactionDetail(id)) },
                                onDeleteTx = vm::deleteTransaction
                            )
                            AppScreen.CALENDAR -> CalendarScreen(
                                state = state,
                                onChangeMonth = vm::changeCalMonth,
                                onSelectDate = vm::selectCalDate,
                                onRegisterForDate = { iso -> vm.openSheet(ActiveSheet.QuickAddTransaction(iso)) },
                                onTxClick = { id -> vm.openSheet(ActiveSheet.TransactionDetail(id)) }
                            )
                            AppScreen.AHEAD -> AheadScreen(
                                state = state,
                                onHorizonChange = vm::setAheadHorizon,
                                onCursorChange = vm::setAheadCursorIdx,
                                onToggleWhatIf = vm::toggleWhatIf
                            )
                            AppScreen.CARDS -> CardsScreen(
                                state = state,
                                holderName = cloud.user.displayName.ifBlank { cloud.user.email.substringBefore("@").ifBlank { "Titular" } },
                                onTabChange = vm::setCardTab,
                                onToggleDebitReveal = vm::toggleDebitReveal,
                                onToggleDebitFreeze = vm::toggleDebitFreeze,
                                onDebitWalletChange = vm::setDebitWallet,
                                onEditDebitCard = { vm.openSheet(ActiveSheet.EditDebitCard) },
                                onSelectCreditCard = vm::selectCreditCard,
                                onToggleCreditReveal = vm::toggleCreditReveal,
                                onToggleCreditFreeze = vm::toggleCreditFreeze,
                                onOpenPayCredit = { vm.openSheet(ActiveSheet.PayCreditCard) },
                                onOpenAddCredit = { vm.openSheet(ActiveSheet.AddCreditCard) },
                                onOpenEditCredit = { id -> vm.openSheet(ActiveSheet.EditCreditCard(id)) }
                            )
                            AppScreen.GOALS -> GoalsScreen(
                                state = state,
                                onAddGoalClick = { vm.openSheet(ActiveSheet.AddGoal) },
                                onContributeQuick = vm::contributeGoal,
                                onContributeCustom = { id -> vm.openSheet(ActiveSheet.ContributeGoal(id, initialIsWithdraw = false)) },
                                onWithdrawCustom = { id -> vm.openSheet(ActiveSheet.ContributeGoal(id, initialIsWithdraw = true)) },
                                onEditGoal = { id -> vm.openSheet(ActiveSheet.EditGoal(id)) },
                                onDeleteGoal = vm::deleteGoal
                            )
                            AppScreen.LOANS -> LoansScreen(
                                state = state,
                                onFilterChange = vm::setLoanFilter,
                                onAddLoanClick = { date -> vm.openSheet(ActiveSheet.AddLoan(date)) },
                                onPayLoanClick = { id -> vm.openSheet(ActiveSheet.PayLoan(id)) },
                                onMarkPaid = vm::markLoanPaid,
                                onDeleteLoan = vm::deleteLoan
                            )
                            AppScreen.SUBSCRIPTIONS -> SubscriptionsScreen(
                                state = state,
                                onAddClick = { day -> vm.openSheet(ActiveSheet.AddEditSubscription(null, day)) },
                                onEditClick = { id -> vm.openSheet(ActiveSheet.AddEditSubscription(id)) },
                                onPayClick = { id, ym -> vm.openSheet(ActiveSheet.PaySubscription(id, ym)) },
                                onToggleActive = vm::toggleSubscriptionActive,
                                onDeleteClick = vm::deleteSubscription
                            )
                            AppScreen.EXPORT -> ExportScreen(
                                state = state,
                                onRangeChange = vm::setExportRange,
                                onExportExcel = { vm.exportExcel(context) },
                                onExportCsv = { kind -> vm.exportCsv(context, kind) },
                                onExportPdf = { vm.exportVisualPdf(context) },
                                onExportImage = { vm.exportVisualImage(context) }
                            )
                            AppScreen.WIDGET -> WidgetScreen(
                                state = state,
                                widgetSystem = widgetSystem,
                                onSizeChange = vm::setWidgetSize,
                                onModeChange = vm::setWidgetMode,
                                onAmountChange = vm::setWidgetAmount,
                                onConceptChange = vm::setWidgetConcept,
                                onCategoryChange = vm::setWidgetCategory,
                                onMethodChange = vm::setWidgetMethod,
                                onSubmit = { overrideAmt -> vm.submitWidgetEntry(fromSheet = false, overrideAmount = overrideAmt) },
                                onToggleNotifWidget = vm::setNotifWidgetEnabled,
                                onToggleLockScreenPublic = vm::setNotifLockScreenPublic,
                                onRefreshWidgetStatus = vm::refreshWidgetSystemStatus,
                                onShowMessage = vm::showToast,
                                onOpenQuickEntry = { isExp ->
                                    vm.openSheet(ActiveSheet.QuickAddTransaction(defaultIsExpense = isExp))
                                }
                            )
                        }
                    }

                    // Bottom clearance for floating widget pill + floating dock
                    Spacer(
                        modifier = Modifier
                            .height(148.dp)
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    )
                }
            }

            // Floating Liquid Glass Top Header Bar
            MoMoneyTopHeader(
                state = state,
                userInitials = cloud.user.initials,
                isCloudSynced = cloud.user.isSignedIn,
                onBack = { vm.navigate(AppScreen.HOME) },
                onSelectCurrency = vm::setCurrency,
                onEditExchangeRate = { vm.openSheet(ActiveSheet.ExchangeRate) },
                onToggleDarkMode = vm::toggleDarkMode,
                onToggleDiscreetMode = vm::toggleDiscreetMode,
                onSettingsClick = { vm.openSheet(ActiveSheet.Settings) },
                onNotificationClick = { vm.openSheet(ActiveSheet.Notifications) },
                onProfileClick = { vm.openSheet(ActiveSheet.ProfileSync) },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .widthIn(max = 600.dp)
            )

            // Floating Quick Widget Trigger Pill
            FloatingWidgetPill(
                onClick = { vm.openSheet(ActiveSheet.QuickWidget) },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(end = 16.dp, bottom = 78.dp)
            )

            // Floating Liquid Glass Bottom Dock + Obsidian Glass Quick-Add FAB
            FloatingBottomDock(
                currentScreen = state.currentScreen,
                onSelectScreen = vm::navigate,
                onQuickAddClick = { vm.openSheet(ActiveSheet.QuickAddTransaction()) },
                onOpenMenu = { vm.openSheet(ActiveSheet.NavigationMenu) },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .widthIn(max = 600.dp)
            )

            // Toast Notification Banner
            AnimatedToastBanner(
                message = toastMessage,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(top = 8.dp)
            )

            // Subtle In-App Update Available Banner
            val availableUpdate = updateState as? UpdateCheckResult.UpdateAvailable
            AnimatedVisibility(
                visible = availableUpdate != null && !updateBannerDismissed,
                enter = fadeIn(tween(220)) + slideInVertically(tween(220)) { -it },
                exit = fadeOut(tween(180)) + slideOutVertically(tween(180)) { -it },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(top = 86.dp, start = 16.dp, end = 16.dp)
                    .widthIn(max = 560.dp)
            ) {
                if (availableUpdate != null) {
                    LiquidGlassBar(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("update_available_banner"),
                        shape = RoundedCornerShape(20.dp),
                        style = GlassStyle.Regular,
                        blurRadius = 20.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.SystemUpdate,
                                    contentDescription = null,
                                    tint = PositiveGreen,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Nueva versión disponible (v${availableUpdate.manifest.version})",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = InkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    onClick = { vm.openUpdateDownload(context) },
                                    shape = CircleShape,
                                    color = InkPrimary,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("update_banner_action_btn")
                                ) {
                                    Text(
                                        text = "Actualizar",
                                        color = OnInk,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                                    )
                                }
                                IconButton(
                                    onClick = vm::dismissUpdateBanner,
                                    modifier = Modifier.testTag("update_banner_dismiss_btn")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Cerrar aviso de actualización",
                                        tint = InkSecondary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // All modal bottom sheets & dialogs
        MoMoneySheetHost(sheet = activeSheet, state = state, cloud = cloud, widgetSystem = widgetSystem, vm = vm)
    }
    }
}

@Composable
private fun BiometricLockOverlay(
    onUnlockClick: () -> Unit
) {
    MeshGradientBackground(modifier = Modifier.fillMaxSize().testTag("biometric_lock_overlay")) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            LiquidGlassBar(
                modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                style = GlassStyle.Regular,
                blurRadius = 24.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Fingerprint,
                        contentDescription = "Bloqueo biométrico",
                        tint = InkPrimary,
                        modifier = Modifier.size(48.dp)
                    )
                    Text(
                        text = "Mo Money bloqueado",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = InkPrimary
                    )
                    Text(
                        text = "Tus saldos y movimientos están protegidos. Verifica tu identidad para continuar.",
                        fontSize = 12.5.sp,
                        color = InkSecondary,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                    Spacer(Modifier.height(4.dp))
                    LiquidGlassButton(
                        onClick = onUnlockClick,
                        style = GlassStyle.Obsidian,
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 13.dp),
                        modifier = Modifier.fillMaxWidth().testTag("biometric_unlock_btn")
                    ) {
                        Text(
                            text = "Desbloquear con huella o PIN",
                            color = OnInk,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
