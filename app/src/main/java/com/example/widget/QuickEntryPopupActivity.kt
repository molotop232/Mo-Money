package com.example.widget

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.MoMoneyCalculations
import com.example.data.MoMoneyCategories
import com.example.data.MoMoneyQuickRecordEngine
import com.example.data.MoMoneyRepository
import com.example.data.MoMoneyState
import com.example.ui.components.categoryIconVector
import com.example.ui.theme.GlassBgStrong
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MoMoneyTheme
import com.example.ui.theme.OnInk
import com.example.ui.theme.PositiveGreen
import com.example.ui.theme.SurfaceChip
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Compact translucent floating mini-card launched from widgets or the Quick Settings panel.
 * Drops down smoothly from the top edge and slides back up when saved or dismissed,
 * without opening MainActivity or displaying any account balances.
 */
class QuickEntryPopupActivity : ComponentActivity() {
    private var initialExpenseState by mutableStateOf(true)
    private var launchNonce by mutableStateOf(0)
    private var popupDarkMode by mutableStateOf(false)
    private var popupAccentKey by mutableStateOf("obsidian")
    private var popupState by mutableStateOf<MoMoneyState?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        readLaunchArgs(intent)
        reloadPersistedState()

        setContent {
            val loadedState = popupState ?: return@setContent
            MoMoneyTheme(darkMode = popupDarkMode, accentKey = popupAccentKey) {
                CompactQuickPopupOverlay(
                    state = loadedState,
                    initialIsExpense = initialExpenseState,
                    launchNonce = launchNonce,
                    onFinished = { closeWithoutApp() },
                    onCommitRecord = { isExp, amount, cat, account, cardId, note ->
                        val outcome = MoMoneyQuickRecordEngine.recordQuickEntryFromOutside(
                            context = this,
                            isExpense = isExp,
                            displayAmount = amount,
                            categoryKey = cat,
                            accountLabel = account,
                            cardId = cardId,
                            concept = note,
                            sourceNote = "Registrado desde mini ventana rápida"
                        )
                        if (outcome != null) {
                            popupState = outcome.updatedState
                            MoMoneyWidgetBridge.refreshAll(this, outcome.updatedState)
                            val sign = if (isExp) "−" else "+"
                            Toast.makeText(
                                this,
                                "Mo Money: $sign${outcome.symbol}${outcome.formattedAmount} (${outcome.summaryLabel})",
                                Toast.LENGTH_SHORT
                            ).show()
                            true
                        } else {
                            Toast.makeText(this, "Ingresa un monto válido", Toast.LENGTH_SHORT).show()
                            false
                        }
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        readLaunchArgs(intent)
        reloadPersistedState()
        launchNonce++
    }

    private fun reloadPersistedState() {
        val repo = MoMoneyRepository(this)
        val loaded = repo.load(repo.loadActiveUid())
        MoMoneyCategories.syncCustom(loaded.customCategories)
        popupDarkMode = repo.loadDarkModePreference()
        popupAccentKey = loaded.userProfile.accentKey
        popupState = loaded
    }

    private fun readLaunchArgs(intent: Intent?) {
        val route = intent?.getStringExtra(MoMoneyWidgetBridge.EXTRA_OPEN_ROUTE)
        initialExpenseState = when (route) {
            MoMoneyWidgetBridge.ROUTE_OPEN_INCOME -> false
            MoMoneyWidgetBridge.ROUTE_OPEN_EXPENSE -> true
            else -> intent?.getBooleanExtra(MoMoneyWidgetBridge.EXTRA_IS_EXPENSE, true) ?: true
        }
    }

    @Suppress("DEPRECATION")
    private fun closeWithoutApp() {
        finish()
        overridePendingTransition(0, 0)
    }
}

@Composable
private fun CompactQuickPopupOverlay(
    state: MoMoneyState,
    initialIsExpense: Boolean,
    launchNonce: Int,
    onFinished: () -> Unit,
    onCommitRecord: (
        isExpense: Boolean,
        displayAmount: Double,
        categoryKey: String,
        accountLabel: String,
        cardId: String?,
        note: String
    ) -> Boolean
) {
    var isExpense by remember(initialIsExpense, launchNonce) { mutableStateOf(initialIsExpense) }
    var amountText by remember(launchNonce) { mutableStateOf("") }
    var noteText by remember(launchNonce) { mutableStateOf("") }

    val cats = if (isExpense) MoMoneyCategories.expenseKeys(state.customCategories) else MoMoneyCategories.incomeKeys(state.customCategories)
    var selectedCat by remember(initialIsExpense, launchNonce) {
        mutableStateOf(
            if (state.widgetCategory in cats) state.widgetCategory else cats.first()
        )
    }
    LaunchedEffect(isExpense) {
        if (selectedCat !in cats) selectedCat = cats.first()
    }

    val debitLast4 = state.debitLast4.ifBlank { "4821" }
    val defaultWallet = if (state.debitWallet == "plin") "Plin" else "Yape"
    val rawMethod = state.widgetMethod.ifBlank { defaultWallet }
    val initialMethod = if (rawMethod == "Débito") "Débito •• $debitLast4" else rawMethod

    var selectedMethod by remember(launchNonce, state.debitWallet, debitLast4, state.widgetMethod) {
        mutableStateOf(initialMethod)
    }
    var selectedCardId by remember(launchNonce, state.widgetMethod, state.creditCards) {
        mutableStateOf(
            if (initialMethod.startsWith("Crédito") ||
                (initialMethod.startsWith("Débito") && state.creditCards.any { it.cardType == "debit" && initialMethod.contains(it.last4) })
            ) {
                state.creditCards.firstOrNull { it.last4.isNotBlank() && initialMethod.contains(it.last4) }?.id
            } else null
        )
    }

    val sym = MoMoneyCalculations.currencySymbol(state)
    val focusRequester = remember { FocusRequester() }
    val scope = rememberCoroutineScope()
    var cardVisible by remember { mutableStateOf(false) }
    var isClosing by remember { mutableStateOf(false) }

    val scrimAlpha by animateFloatAsState(
        targetValue = if (cardVisible) 0.32f else 0f,
        animationSpec = tween(durationMillis = 200),
        label = "scrimAlpha"
    )

    fun animateExitUp() {
        if (isClosing) return
        isClosing = true
        cardVisible = false
        scope.launch {
            delay(235L)
            onFinished()
        }
    }

    BackHandler(enabled = !isClosing) {
        animateExitUp()
    }

    LaunchedEffect(launchNonce) {
        isClosing = false
        cardVisible = true
        delay(120L)
        try {
            focusRequester.requestFocus()
        } catch (_: Exception) {
            // Optional focus
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = scrimAlpha))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { animateExitUp() }
            )
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(top = 12.dp, start = 18.dp, end = 18.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        AnimatedVisibility(
            visible = cardVisible,
            enter = slideInVertically(
                initialOffsetY = { fullHeight -> -fullHeight - 140 },
                animationSpec = spring(
                    dampingRatio = 0.80f,
                    stiffness = Spring.StiffnessMediumLow
                )
            ) + fadeIn(animationSpec = tween(170)),
            exit = slideOutVertically(
                targetOffsetY = { fullHeight -> -fullHeight - 160 },
                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
            ) + fadeOut(animationSpec = tween(170))
        ) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = GlassBgStrong,
                border = BorderStroke(1.dp, GlassBorder),
                shadowElevation = 16.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 356.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // 1. Compact Header: Bolt + Gasto/Ingreso switch + Close
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Outlined.Bolt, contentDescription = null, tint = InkPrimary, modifier = Modifier.size(16.dp))
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(SurfaceChip)
                                    .border(1.dp, GlassBorder, CircleShape)
                                    .padding(2.dp)
                            ) {
                                listOf(true to "Gasto", false to "Ingreso").forEach { (expFlag, lbl) ->
                                    val active = isExpense == expFlag
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    active && expFlag -> InkPrimary
                                                    active && !expFlag -> PositiveGreen
                                                    else -> Color.Transparent
                                                }
                                            )
                                            .clickable(enabled = !isClosing) { isExpense = expFlag }
                                            .padding(horizontal = 12.dp, vertical = 5.dp)
                                            .testTag(if (expFlag) "popup_mode_expense" else "popup_mode_income")
                                    ) {
                                        Text(
                                            lbl,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (active) OnInk else InkSecondary
                                        )
                                    }
                                }
                            }
                        }

                        IconButton(
                            onClick = { animateExitUp() },
                            modifier = Modifier.testTag("popup_close_btn")
                        ) {
                            Icon(Icons.Outlined.Close, contentDescription = "Cerrar", tint = InkSecondary, modifier = Modifier.size(17.dp))
                        }
                    }

                    // 2. Single-row Amount + Optional Note
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(0.95f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(SurfaceChip)
                                .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                sym,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isExpense) InkSecondary else PositiveGreen
                            )
                            Spacer(Modifier.width(6.dp))
                            BasicTextField(
                                value = amountText,
                                onValueChange = { if (it.length <= 10) amountText = it },
                                singleLine = true,
                                enabled = !isClosing,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                textStyle = TextStyle(color = InkPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold),
                                cursorBrush = SolidColor(InkPrimary),
                                modifier = Modifier
                                    .weight(1f)
                                    .focusRequester(focusRequester)
                                    .testTag("popup_amount_input"),
                                decorationBox = { inner ->
                                    if (amountText.isEmpty()) {
                                        Text("0.00", color = InkSecondary.copy(alpha = 0.45f), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                    }
                                    inner()
                                }
                            )
                        }

                        Row(
                            modifier = Modifier
                                .weight(1.15f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(SurfaceChip)
                                .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BasicTextField(
                                value = noteText,
                                onValueChange = { if (it.length <= 36) noteText = it },
                                singleLine = true,
                                enabled = !isClosing,
                                textStyle = TextStyle(color = InkPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium),
                                cursorBrush = SolidColor(InkPrimary),
                                modifier = Modifier.fillMaxWidth().testTag("popup_note_input"),
                                decorationBox = { inner ->
                                    if (noteText.isEmpty()) {
                                        Text(
                                            if (isExpense) "Nota (Café...)" else "Nota (Bono...)",
                                            color = InkSecondary.copy(alpha = 0.6f),
                                            fontSize = 12.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    inner()
                                }
                            )
                        }
                    }

                    // 3. Single-line horizontal Category chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        cats.forEach { cid ->
                            val info = MoMoneyCategories.get(cid)
                            val active = cid == selectedCat
                            Surface(
                                onClick = { if (!isClosing) selectedCat = cid },
                                shape = CircleShape,
                                color = if (active) info.color.copy(alpha = 0.18f) else SurfaceChip,
                                border = BorderStroke(1.dp, if (active) info.color else GlassBorder),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("popup_cat_$cid")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = categoryIconVector(info.iconName),
                                        contentDescription = null,
                                        tint = info.color,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        info.shortLabel,
                                        fontSize = 11.sp,
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                        color = if (active) InkPrimary else InkSecondary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    // 4. Single-line horizontal Payment Method chips
                    val methods = buildList<Pair<String, String?>> {
                        if (state.debitWallet == "plin") {
                            add("Plin" to null)
                            add("Yape" to null)
                        } else {
                            add("Yape" to null)
                            add("Plin" to null)
                        }
                        add("Efectivo" to null)
                        add("Débito •• $debitLast4" to null)
                        state.creditCards.forEach { card ->
                            if (card.cardType == "debit") {
                                add("Débito •• ${card.last4}" to card.id)
                            } else if (isExpense) {
                                add("Crédito •• ${card.last4}" to card.id)
                            }
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        methods.forEach { (label, cardId) ->
                            val active = selectedMethod == label && selectedCardId == cardId
                            Surface(
                                onClick = {
                                    if (!isClosing) {
                                        selectedMethod = label
                                        selectedCardId = cardId
                                    }
                                },
                                shape = CircleShape,
                                color = if (active) InkPrimary else SurfaceChip,
                                border = if (active) null else BorderStroke(1.dp, GlassBorder),
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Text(
                                    label,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (active) OnInk else InkPrimary,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    // 5. Compact Guardar button (animates upward and closes when committed)
                    Surface(
                        onClick = {
                            if (isClosing) return@Surface
                            val parsed = amountText.replace(',', '.').toDoubleOrNull() ?: 0.0
                            val ok = onCommitRecord(isExpense, parsed, selectedCat, selectedMethod, selectedCardId, noteText)
                            if (ok) {
                                animateExitUp()
                            }
                        },
                        shape = CircleShape,
                        color = if (isExpense) InkPrimary else PositiveGreen,
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .testTag("popup_save_btn")
                    ) {
                        Text(
                            if (isExpense) "Guardar gasto" else "Guardar ingreso",
                            color = OnInk,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 11.dp)
                        )
                    }
                }
            }
        }
    }
}
