package com.example.ui.components

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.AiParseUiState
import com.example.data.MoMoneyCalculations
import com.example.data.MoMoneyCategories
import com.example.data.MoMoneyQuickRecordEngine
import com.example.data.MoMoneyState
import java.io.File
import com.example.ui.ActiveSheet
import com.example.ui.CloudUiState
import com.example.ui.MoMoneyViewModel
import com.example.ui.WidgetSystemState
import com.example.ui.screens.ExpandedWidgetCard
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AlertRedBg
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.IsDarkMode
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.OnInk
import com.example.ui.theme.PositiveGreen
import com.example.ui.theme.SheetBg
import com.example.ui.theme.SurfaceChip
import com.example.ui.theme.TrackBg
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoMoneySheetHost(
    sheet: ActiveSheet,
    state: MoMoneyState,
    cloud: CloudUiState,
    widgetSystem: WidgetSystemState,
    vm: MoMoneyViewModel
) {
    if (sheet is ActiveSheet.None) return

    if (sheet is ActiveSheet.ConfirmReset) {
        AlertDialog(
            onDismissRequest = { vm.closeSheet() },
            title = { Text("Empezar desde cero", fontWeight = FontWeight.Bold) },
            text = { Text("Se borrarán tus movimientos, metas, tarjetas, suscripciones y préstamos en este dispositivo y en tu nube privada para comenzar en cero.") },
            confirmButton = {
                TextButton(onClick = { vm.resetAllData() }) {
                    Text("Borrar todo", color = AlertRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { vm.closeSheet() }) {
                    Text("Cancelar", color = InkPrimary)
                }
            }
        )
        return
    }

    val isCompactTxSheet = sheet is ActiveSheet.QuickAddTransaction || sheet is ActiveSheet.EditTransaction
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = { vm.closeSheet() },
        sheetState = sheetState,
        containerColor = SheetBg,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(
                        top = if (isCompactTxSheet) 8.dp else 12.dp,
                        bottom = if (isCompactTxSheet) 4.dp else 8.dp
                    )
                    .size(width = 36.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(InkSecondary.copy(alpha = 0.28f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = if (isCompactTxSheet) 18.dp else 20.dp)
                .padding(bottom = if (isCompactTxSheet) 14.dp else 28.dp),
            verticalArrangement = Arrangement.spacedBy(if (isCompactTxSheet) 7.dp else 12.dp)
        ) {
            when (sheet) {
                is ActiveSheet.QuickAddTransaction -> AddEditTransactionSheet(
                    state = state,
                    editTxId = null,
                    defaultDateISO = sheet.defaultDateISO,
                    defaultIsExpense = sheet.defaultIsExpense,
                    vm = vm
                )
                is ActiveSheet.EditTransaction -> AddEditTransactionSheet(
                    state = state,
                    editTxId = sheet.txId,
                    defaultDateISO = MoMoneyCalculations.todayIso(),
                    defaultIsExpense = true,
                    vm = vm
                )
                is ActiveSheet.TransactionDetail -> TransactionDetailSheet(state, sheet.txId, vm)
                is ActiveSheet.QuickWidget -> {
                    ExpandedWidgetCard(
                        state = state,
                        onModeChange = vm::setWidgetMode,
                        onAmountChange = vm::setWidgetAmount,
                        onConceptChange = vm::setWidgetConcept,
                        onCategoryChange = vm::setWidgetCategory,
                        onMethodChange = vm::setWidgetMethod,
                        onSubmit = { vm.submitWidgetEntry(fromSheet = true) }
                    )
                }
                is ActiveSheet.ExchangeRate -> ExchangeRateSheet(state, vm)
                is ActiveSheet.EditAccounts -> EditAccountsSheet(state, vm)
                is ActiveSheet.TransferAccounts -> TransferAccountsSheet(state, sheet.defaultFrom, sheet.defaultTo, vm)
                is ActiveSheet.EditBudget -> EditSingleBudgetSheet(state, sheet.categoryKey, vm)
                is ActiveSheet.EditAllBudgets -> EditAllBudgetsSheet(state, vm)
                is ActiveSheet.PayCreditCard -> PayCreditCardSheet(state, vm)
                is ActiveSheet.EditDebitCard -> EditDebitCardSheet(state, vm)
                is ActiveSheet.AddCreditCard -> AddCreditCardSheet(state, vm)
                is ActiveSheet.EditCreditCard -> EditCreditCardSheet(state, sheet.cardId, vm)
                is ActiveSheet.AddGoal -> AddGoalSheet(state, vm)
                is ActiveSheet.ContributeGoal -> ContributeGoalSheet(state, sheet.goalId, sheet.initialIsWithdraw, vm)
                is ActiveSheet.EditGoal -> EditGoalSheet(state, sheet.goalId, vm)
                is ActiveSheet.AddLoan -> AddLoanSheet(state, sheet.defaultDueDate, vm)
                is ActiveSheet.PayLoan -> PayLoanSheet(state, sheet.loanId, vm)
                is ActiveSheet.AddEditSubscription -> AddEditSubscriptionSheet(state, sheet.subscriptionId, sheet.defaultBillingDay, vm)
                is ActiveSheet.PaySubscription -> PaySubscriptionSheet(state, sheet.subscriptionId, sheet.yearMonth, vm)
                is ActiveSheet.ProfileSync -> ProfileSyncSheet(state, cloud, vm)
                is ActiveSheet.Notifications -> NotificationsSheet(state, vm)
                is ActiveSheet.Settings -> SettingsSheet(state, cloud, widgetSystem, vm)
                is ActiveSheet.NavigationMenu -> NavigationMenuSheet(
                    state = state,
                    onNavigate = { target ->
                        vm.closeSheet()
                        vm.navigate(target)
                    },
                    onOpenCategories = { vm.openSheet(ActiveSheet.ManageCategories) },
                    onOpenRecurring = { vm.openSheet(ActiveSheet.ManageRecurring) },
                    onOpenPcSync = { vm.openSheet(ActiveSheet.ProfileSync) }
                )
                is ActiveSheet.ManageCategories -> ManageCategoriesSheet(state, vm)
                is ActiveSheet.ManageRecurring -> ManageRecurringSheet(state, vm)
                is ActiveSheet.BatchReceiptImport -> BatchReceiptImportSheet(sheet.uris, state, vm)
                ActiveSheet.None, ActiveSheet.ConfirmReset -> Unit
            }
        }
    }
}

@Composable
private fun SheetInputField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    prefix: String? = null,
    bigText: Boolean = false,
    compact: Boolean = false
) {
    val verticalPad = when {
        compact && bigText -> 9.dp
        compact -> 9.dp
        bigText -> 12.dp
        else -> 11.dp
    }
    val textSp = when {
        compact && bigText -> 19.sp
        bigText -> 22.sp
        compact -> 13.5.sp
        else -> 14.sp
    }
    val placeholderSp = when {
        compact && bigText -> 18.sp
        bigText -> 20.sp
        compact -> 12.5.sp
        else -> 13.5.sp
    }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(15.dp))
            .background(SurfaceChip)
            .border(1.dp, GlassBorder, RoundedCornerShape(15.dp))
            .padding(horizontal = 13.dp, vertical = verticalPad),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (prefix != null) {
            Text(
                prefix,
                fontSize = if (bigText) 18.sp else 13.5.sp,
                fontWeight = FontWeight.Bold,
                color = InkSecondary
            )
            Spacer(Modifier.width(7.dp))
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            textStyle = TextStyle(
                color = InkPrimary,
                fontSize = textSp,
                fontWeight = if (bigText) FontWeight.Bold else FontWeight.Medium
            ),
            modifier = Modifier.weight(1f),
            decorationBox = { inner ->
                if (value.isEmpty()) {
                    Text(
                        placeholder,
                        color = InkSecondary.copy(alpha = 0.65f),
                        fontSize = placeholderSp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                inner()
            }
        )
    }
}

@Composable
private fun PrimarySheetButton(
    text: String,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = InkPrimary,
        shadowElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
    ) {
        Text(
            text = text,
            color = OnInk,
            fontSize = 14.5.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(vertical = if (compact) 12.dp else 14.dp),
            textAlign = TextAlign.Center
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddEditTransactionSheet(
    state: MoMoneyState,
    editTxId: Long?,
    defaultDateISO: String,
    defaultIsExpense: Boolean = true,
    vm: MoMoneyViewModel
) {
    val existing = remember(editTxId, state.transactions) {
        editTxId?.let { id -> state.transactions.firstOrNull { it.id == id } }
    }
    val sym = MoMoneyCalculations.currencySymbol(state)
    val isTransfer = existing?.resolvedType() == "transfer"

    var isExpense by remember(existing?.id, defaultIsExpense) {
        mutableStateOf(if (existing != null) existing.amount < 0 else defaultIsExpense)
    }
    var amountStr by remember(existing?.id) {
        mutableStateOf(
            if (existing != null) String.format(Locale.US, "%.2f", MoMoneyCalculations.toDisplayAmount(state, abs(existing.amount)))
            else ""
        )
    }
    var nameStr by remember(existing?.id) { mutableStateOf(existing?.name ?: "") }
    var dateStr by remember(existing?.id, defaultDateISO) { mutableStateOf(existing?.dateISO ?: defaultDateISO) }
    val defaultNowTime = remember {
        val cal = java.util.Calendar.getInstance()
        String.format(Locale.US, "%02d:%02d", cal.get(java.util.Calendar.HOUR_OF_DAY), cal.get(java.util.Calendar.MINUTE))
    }
    var timeStr by remember(existing?.id) { mutableStateOf(existing?.time?.ifBlank { defaultNowTime } ?: defaultNowTime) }
    var showTimePicker by remember { mutableStateOf(false) }
    var notesStr by remember(existing?.id) { mutableStateOf(existing?.notes ?: "") }
    var account by remember(existing?.id) { mutableStateOf(existing?.account ?: "Débito •• ${state.debitLast4}") }
    var selectedCardId by remember(existing?.id) { mutableStateOf(existing?.cardId) }
    var selectedCat by remember(existing?.id) { mutableStateOf(existing?.cat ?: "comida") }

    val cats = when {
        isTransfer -> listOf(existing?.cat ?: "ahorro")
        isExpense -> MoMoneyCategories.expenseKeys(state.customCategories)
        else -> MoMoneyCategories.incomeKeys(state.customCategories)
    }
    if (!cats.contains(selectedCat)) selectedCat = cats.first()

    val isPlin = state.debitWallet == "plin"
    val methodOptions = remember(state.creditCards, state.debitWallet, state.debitLast4) {
        buildList<Triple<String, String, String?>> {
            add(Triple(if (isPlin) "Débito (Plin)" else "Débito (Yape)", "Débito •• ${state.debitLast4}", null))
            state.creditCards.forEach { card ->
                val typeLabel = if (card.cardType == "debit") "Débito" else "Crédito"
                add(Triple("••${card.last4}", "$typeLabel •• ${card.last4}", card.id))
            }
            add(Triple("Yape", "Yape", null))
            add(Triple("Plin", "Plin", null))
            add(Triple("Efectivo", "Efectivo", null))
        }
    }

    val context = LocalContext.current
    val aiParseState by vm.aiParseState.collectAsStateWithLifecycle()
    val parsedAiDraft by vm.parsedAiDraft.collectAsStateWithLifecycle()
    var showVoiceManualDialog by remember { mutableStateOf(false) }
    var voiceManualDraft by remember { mutableStateOf("") }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            vm.parseReceiptWithAi(context, uri)
        }
    }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { saved ->
        val uri = pendingCameraUri
        if (saved && uri != null) {
            vm.parseReceiptWithAi(context, uri)
        }
    }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
                ?.trim()
                .orEmpty()
            if (spoken.isNotBlank()) {
                vm.parseVoiceWithAi(spoken)
            } else {
                vm.showToast("No se escuchó ningún texto.")
            }
        }
    }

    LaunchedEffect(parsedAiDraft) {
        val draft = parsedAiDraft ?: return@LaunchedEffect
        isExpense = draft.isExpense
        if (draft.amountDisplay > 0.0) {
            amountStr = String.format(Locale.US, "%.2f", draft.amountDisplay)
        }
        nameStr = draft.concept
        dateStr = draft.dateISO
        selectedCat = draft.categoryId
        account = draft.accountHint
        selectedCardId = state.creditCards.firstOrNull {
            it.last4.isNotBlank() && draft.accountHint.contains(it.last4)
        }?.id ?: if (draft.accountHint.startsWith("Crédito")) {
            state.creditCards.firstOrNull { it.cardType != "debit" }?.id ?: state.creditCards.firstOrNull()?.id
        } else null
        if (draft.notes.isNotBlank()) {
            notesStr = draft.notes
        }
        vm.consumeParsedAiDraft()
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = if (existing != null) "Editar movimiento" else "Registrar movimiento",
            fontSize = 17.5.sp,
            fontWeight = FontWeight.Bold,
            color = InkPrimary
        )
        if (existing == null && !isTransfer) {
            Surface(
                onClick = { vm.openSheet(ActiveSheet.TransferAccounts()) },
                shape = CircleShape,
                color = SurfaceChip,
                border = BorderStroke(1.dp, GlassBorder),
                modifier = Modifier.minimumInteractiveComponentSize().testTag("tx_switch_transfer_btn")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Outlined.SwapHoriz, contentDescription = null, tint = InkPrimary, modifier = Modifier.size(14.dp))
                    Text("Transferir", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = InkPrimary)
                }
            }
        }
    }

    if (!isTransfer) {
        Row(modifier = Modifier.fillMaxWidth().clip(CircleShape).background(TrackBg).padding(3.dp)) {
            listOf(true to "Gasto", false to "Ingreso").forEach { (exp, lbl) ->
                val act = isExpense == exp
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .background(if (act) SurfaceChip else Color.Transparent)
                        .clickable { isExpense = exp }
                        .padding(vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(lbl, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = if (act) InkPrimary else InkSecondary)
                }
            }
        }
    }

    if (existing == null && !isTransfer) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(SurfaceChip)
                .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.padding(start = 2.dp, end = 2.dp)
                ) {
                    Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = InkPrimary, modifier = Modifier.size(14.dp))
                    Text("IA", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
                }
                Surface(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    shape = RoundedCornerShape(11.dp),
                    color = TrackBg,
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("ai_scan_gallery_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 7.dp, horizontal = 4.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.PhotoLibrary, contentDescription = "Elegir boleta", tint = InkPrimary, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("Boleta", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = InkPrimary, maxLines = 1)
                    }
                }
                Surface(
                    onClick = {
                        val receiptsDir = File(context.cacheDir, "receipts").apply { mkdirs() }
                        val photoFile = File(receiptsDir, "receipt_${System.currentTimeMillis()}.jpg")
                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", photoFile)
                        pendingCameraUri = uri
                        takePictureLauncher.launch(uri)
                    },
                    shape = RoundedCornerShape(11.dp),
                    color = TrackBg,
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("ai_scan_camera_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 7.dp, horizontal = 4.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.CameraAlt, contentDescription = "Tomar foto de boleta", tint = InkPrimary, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("Cámara", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = InkPrimary, maxLines = 1)
                    }
                }
                Surface(
                    onClick = {
                        val speechIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-PE")
                            putExtra(RecognizerIntent.EXTRA_PROMPT, "Ej: Gasté 45 soles en grifo Primax con Yape")
                        }
                        if (speechIntent.resolveActivity(context.packageManager) != null) {
                            speechLauncher.launch(speechIntent)
                        } else {
                            showVoiceManualDialog = true
                        }
                    },
                    shape = RoundedCornerShape(11.dp),
                    color = InkPrimary,
                    modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("ai_voice_dictate_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 7.dp, horizontal = 4.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.Mic, contentDescription = "Dictar movimiento", tint = OnInk, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("Dictar", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = OnInk, maxLines = 1)
                    }
                }
            }
            when (val st = aiParseState) {
                is AiParseUiState.Loading -> {
                    Row(
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(13.dp), strokeWidth = 2.dp, color = InkPrimary)
                        Text(st.label, fontSize = 11.sp, color = InkSecondary, fontWeight = FontWeight.Medium)
                    }
                }
                is AiParseUiState.Error -> {
                    Text(st.message, fontSize = 11.sp, color = AlertRed, fontWeight = FontWeight.Medium, modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp))
                }
                AiParseUiState.Idle -> Unit
            }
        }
    }

    if (showVoiceManualDialog) {
        AlertDialog(
            onDismissRequest = { showVoiceManualDialog = false },
            title = { Text("Interpretar frase con IA", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Escribe o pega lo que gastaste o recibiste:", fontSize = 12.5.sp, color = InkSecondary)
                    SheetInputField(
                        value = voiceManualDraft,
                        onValueChange = { voiceManualDraft = it },
                        placeholder = "Ej. Gasté 50 en grifo con Yape",
                        modifier = Modifier.testTag("ai_manual_voice_input")
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val txt = voiceManualDraft.trim()
                        showVoiceManualDialog = false
                        if (txt.isNotEmpty()) {
                            vm.parseVoiceWithAi(txt)
                            voiceManualDraft = ""
                        }
                    }
                ) {
                    Text("Analizar", color = InkPrimary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showVoiceManualDialog = false }) {
                    Text("Cancelar", color = InkSecondary)
                }
            }
        )
    }

    SheetInputField(
        value = amountStr,
        onValueChange = { amountStr = it },
        placeholder = "0.00",
        prefix = sym,
        keyboardType = KeyboardType.Decimal,
        bigText = true,
        compact = true
    )
    Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
        SheetInputField(
            value = nameStr,
            onValueChange = { nameStr = it },
            placeholder = "Concepto (ej. Almuerzo)",
            modifier = Modifier.weight(1.25f),
            compact = true
        )
        SheetInputField(
            value = notesStr,
            onValueChange = { notesStr = it },
            placeholder = "Nota (opc.)",
            modifier = Modifier.weight(0.95f),
            compact = true
        )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
        SheetInputField(
            value = dateStr,
            onValueChange = { dateStr = it },
            placeholder = "YYYY-MM-DD",
            modifier = Modifier.weight(1.35f),
            compact = true
        )
        Surface(
            onClick = { showTimePicker = true },
            shape = RoundedCornerShape(15.dp),
            color = SurfaceChip,
            border = BorderStroke(1.dp, GlassBorder),
            modifier = Modifier
                .weight(0.85f)
                .minimumInteractiveComponentSize()
                .testTag("tx_time_picker_button")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Hora ", fontSize = 10.5.sp, fontWeight = FontWeight.Medium, color = InkSecondary)
                Text(timeStr, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
            }
        }
    }
    if (showTimePicker) {
        val parts = timeStr.split(":")
        val initH = (parts.getOrNull(0)?.toIntOrNull() ?: 12).coerceIn(0, 23)
        val initM = (parts.getOrNull(1)?.toIntOrNull() ?: 0).coerceIn(0, 59)
        val tpState = androidx.compose.material3.rememberTimePickerState(
            initialHour = initH,
            initialMinute = initM,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Hora del movimiento", fontWeight = FontWeight.Bold) },
            text = { androidx.compose.material3.TimePicker(state = tpState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        timeStr = String.format(Locale.US, "%02d:%02d", tpState.hour, tpState.minute)
                        showTimePicker = false
                    }
                ) {
                    Text("Aceptar", color = InkPrimary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text("Cancelar", color = InkSecondary)
                }
            }
        )
    }

    if (!isTransfer) {
        val catListState = rememberLazyListState()
        LaunchedEffect(selectedCat, cats) {
            val idx = cats.indexOf(selectedCat)
            if (idx >= 0) {
                catListState.animateScrollToItem(idx)
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Categoría", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = InkSecondary)
            Text("Desliza →", fontSize = 10.sp, fontWeight = FontWeight.Medium, color = InkSecondary.copy(alpha = 0.72f))
        }
        LazyRow(
            state = catListState,
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            contentPadding = PaddingValues(horizontal = 1.dp)
        ) {
            items(cats, key = { it }) { cid ->
                val cat = MoMoneyCategories.get(cid)
                val act = cid == selectedCat
                Surface(
                    onClick = { selectedCat = cid },
                    shape = RoundedCornerShape(13.dp),
                    color = if (act) cat.color else SurfaceChip,
                    border = if (act) null else BorderStroke(1.dp, GlassBorder),
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("tx_cat_$cid")
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 11.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(categoryIconVector(cat.iconName), null, tint = if (act) Color.White else InkPrimary, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(cat.shortLabel, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = if (act) Color.White else InkPrimary, maxLines = 1)
                    }
                }
            }
        }
    }

    Text("Método / Cuenta", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = InkSecondary)
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(7.dp),
        contentPadding = PaddingValues(horizontal = 1.dp)
    ) {
        items(methodOptions, key = { "${it.second}_${it.third ?: "base"}" }) { (shortLbl, fullAccount, cardId) ->
            val act = if (cardId != null) selectedCardId == cardId || account == fullAccount else selectedCardId == null && account == fullAccount
            Surface(
                onClick = {
                    account = fullAccount
                    selectedCardId = cardId
                },
                shape = CircleShape,
                color = if (act) InkPrimary else SurfaceChip,
                border = if (act) null else BorderStroke(1.dp, GlassBorder),
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text(
                    shortLbl,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (act) OnInk else InkSecondary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
            }
        }
    }

    PrimarySheetButton(
        text = if (existing != null) "Guardar cambios" else "Guardar ${if (isExpense) "gasto" else "ingreso"}",
        compact = true
    ) {
        val dispAmt = amountStr.replace(',', '.').toDoubleOrNull() ?: 0.0
        if (existing != null) {
            vm.editTransaction(existing.id, nameStr, selectedCat, isExpense, dispAmt, dateStr, account, selectedCardId, notesStr, timeStr)
        } else {
            vm.addTransaction(nameStr, selectedCat, isExpense, dispAmt, dateStr, account, selectedCardId, notesStr, timeStr)
        }
    }

    if (existing != null) {
        Surface(
            onClick = { vm.deleteTransaction(existing.id) },
            shape = CircleShape,
            color = AlertRedBg,
            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
        ) {
            Text(
                "Eliminar movimiento",
                color = AlertRed,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(vertical = 10.dp),
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun TransactionDetailSheet(state: MoMoneyState, txId: Long, vm: MoMoneyViewModel) {
    val tx = state.transactions.firstOrNull { it.id == txId } ?: return
    val cat = MoMoneyCategories.get(tx.cat)
    val linkLabel = when {
        tx.isSubscription || tx.subscriptionId != null -> "Suscripción vinculada"
        tx.goalId != null -> "Transferencia a meta"
        tx.loanId != null -> "Abono de préstamo"
        tx.resolvedType() == "transfer" && tx.cardId != null -> "Pago de tarjeta"
        tx.resolvedType() == "transfer" && MoMoneyQuickRecordEngine.parseInternalTransferPair(tx.account) != null -> "Transferencia entre cuentas"
        tx.cardId != null -> "Compra con crédito"
        else -> null
    }

    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        CategoryIconBox(cat, size = 46.dp, iconSize = 22.dp, cornerRadius = 14.dp)
        Column {
            Text(tx.name, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
            Text("${cat.label} · ${MoMoneyCalculations.formatDateLabelEs(tx.dateISO)} · ${tx.time}", fontSize = 12.sp, color = InkSecondary)
        }
    }
    Text(
        text = "${if (tx.amount > 0) "+" else ""}${MoMoneyCalculations.formatMoney(state, tx.amount, showCents = true)}",
        fontSize = 32.sp,
        fontWeight = FontWeight.Bold,
        color = if (tx.amount > 0) PositiveGreen else InkPrimary
    )
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Cuenta / Método", fontSize = 12.5.sp, color = InkSecondary)
            Text(tx.account, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = InkPrimary)
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Equivalente en USD", fontSize = 12.5.sp, color = InkSecondary)
            Text(String.format(Locale.US, "$%.2f", abs(tx.amount)), fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = InkPrimary)
        }
        if (linkLabel != null) {
            Spacer(Modifier.height(6.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Vínculo", fontSize = 12.5.sp, color = InkSecondary)
                Text(linkLabel, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = InkPrimary)
            }
        }
        if (tx.notes.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text("Notas: ${tx.notes}", fontSize = 12.sp, color = InkSecondary)
        }
    }
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
            onClick = { vm.openSheet(ActiveSheet.EditTransaction(tx.id)) },
            shape = CircleShape,
            color = InkPrimary,
            modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
        ) {
            Text("Editar", color = OnInk, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 13.dp), textAlign = TextAlign.Center)
        }
        Surface(
            onClick = { vm.deleteTransaction(tx.id) },
            shape = CircleShape,
            color = AlertRedBg,
            modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
        ) {
            Text("Eliminar", color = AlertRed, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 13.dp), textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun ExchangeRateSheet(state: MoMoneyState, vm: MoMoneyViewModel) {
    var rateStr by remember { mutableStateOf(String.format(Locale.US, "%.2f", state.exchangeRate)) }
    Text("Tipo de cambio (USD → PEN)", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
    Text("Todos los montos en Soles se recalculan al instante con este valor.", fontSize = 12.5.sp, color = InkSecondary)
    SheetInputField(rateStr, { rateStr = it }, "3.49", prefix = "S/", keyboardType = KeyboardType.Decimal, bigText = true)
    PrimarySheetButton("Actualizar TC") {
        val parsed = rateStr.replace(',', '.').toDoubleOrNull() ?: state.exchangeRate
        vm.updateExchangeRate(parsed)
    }
}

@Composable
private fun EditSingleBudgetSheet(state: MoMoneyState, key: String, vm: MoMoneyViewModel) {
    val cat = MoMoneyCategories.get(key)
    val sym = MoMoneyCalculations.currencySymbol(state)
    val initialDisp = MoMoneyCalculations.toDisplayAmount(state, state.budgetLimits[key] ?: 100.0).roundToInt()
    var limitStr by remember(key) { mutableStateOf(initialDisp.toString()) }

    Text("Editar límite: ${cat.label}", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
    SheetInputField(limitStr, { limitStr = it }, "0", prefix = sym, keyboardType = KeyboardType.Decimal, bigText = true)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(-50 to "−${sym}50", 50 to "+${sym}50", 200 to "+${sym}200").forEach { (delta, lbl) ->
            GlassCompactTile(
                modifier = Modifier.weight(1f),
                shape = CircleShape,
                onClick = {
                    val cur = limitStr.replace(',', '.').toDoubleOrNull() ?: initialDisp.toDouble()
                    limitStr = max(10.0, cur + delta).roundToInt().toString()
                }
            ) {
                Text(lbl, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = InkPrimary, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            }
        }
    }
    PrimarySheetButton("Guardar límite") {
        vm.updateBudgetLimit(key, limitStr.replace(',', '.').toDoubleOrNull() ?: initialDisp.toDouble())
    }
}

@Composable
private fun EditAllBudgetsSheet(state: MoMoneyState, vm: MoMoneyViewModel) {
    val sym = MoMoneyCalculations.currencySymbol(state)
    val expenseKeys = remember(state.customCategories) {
        MoMoneyCategories.expenseKeys(state.customCategories)
    }
    val values = remember(expenseKeys, state.currency, state.exchangeRate) {
        mutableStateMapOf<String, String>().apply {
            expenseKeys.forEach { k ->
                put(k, MoMoneyCalculations.toDisplayAmount(state, state.budgetLimits[k] ?: 100.0).roundToInt().toString())
            }
        }
    }

    Text("Editar todos los presupuestos", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
    expenseKeys.forEach { k ->
        val cat = MoMoneyCategories.get(k)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(SurfaceChip)
                .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(cat.color))
                Text(cat.label, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = InkPrimary)
            }
            Row(
                modifier = Modifier
                    .width(106.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(TrackBg)
                    .border(1.dp, GlassBorder, RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(sym, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = InkSecondary)
                Spacer(Modifier.width(4.dp))
                BasicTextField(
                    value = values[k].orEmpty(),
                    onValueChange = { values[k] = it },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    textStyle = TextStyle(color = InkPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.End),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
    PrimarySheetButton("Guardar todos") {
        val parsed = values.mapValues { (_, v) -> v.replace(',', '.').toDoubleOrNull() ?: 0.0 }
        vm.updateAllBudgetLimits(parsed)
    }
}

@Composable
private fun PayCreditCardSheet(state: MoMoneyState, vm: MoMoneyViewModel) {
    val cc = state.creditCards.getOrNull(state.activeCreditCardIdx) ?: return
    val sym = MoMoneyCalculations.currencySymbol(state)
    val balDisp = MoMoneyCalculations.toDisplayAmount(state, cc.balance).roundToInt()
    var payStr by remember { mutableStateOf(balDisp.toString()) }
    var sourceAccount by remember { mutableStateOf("everyday") }

    Text("Pagar ${cc.alias}", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
    Text("Deuda actual: ${MoMoneyCalculations.formatMoney(state, cc.balance, showCents = true)}", fontSize = 12.5.sp, color = InkSecondary)
    SheetInputField(payStr, { payStr = it }, "0.00", prefix = sym, keyboardType = KeyboardType.Decimal, bigText = true)

    Text("Descontar desde", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = InkSecondary)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(
            Triple("everyday", "Diario", state.accounts.everyday),
            Triple("savings", "Ahorros", state.accounts.savings)
        ).forEach { (key, label, bal) ->
            val act = sourceAccount == key
            Surface(
                onClick = { sourceAccount = key },
                shape = RoundedCornerShape(14.dp),
                color = if (act) InkPrimary else SurfaceChip,
                border = if (act) null else BorderStroke(1.dp, GlassBorder),
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("pay_card_src_$key")
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                    Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (act) OnInk else InkPrimary)
                    Text(
                        "Disp: ${MoMoneyCalculations.formatMoney(state, bal)}",
                        fontSize = 10.5.sp,
                        color = if (act) OnInk.copy(alpha = 0.78f) else InkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    PrimarySheetButton("Pagar tarjeta", modifier = Modifier.testTag("confirm_pay_credit_card_btn")) {
        vm.payCreditCard(payStr.replace(',', '.').toDoubleOrNull() ?: 0.0, sourceAccount)
    }
}

@Composable
private fun TransferAccountsSheet(
    state: MoMoneyState,
    defaultFrom: String,
    defaultTo: String,
    vm: MoMoneyViewModel
) {
    val sym = MoMoneyCalculations.currencySymbol(state)
    var fromKey by remember(defaultFrom) { mutableStateOf(defaultFrom) }
    var toKey by remember(defaultTo) { mutableStateOf(if (defaultTo == defaultFrom) "savings" else defaultTo) }
    var amountStr by remember { mutableStateOf("") }
    var noteStr by remember { mutableStateOf("") }

    val accountList = listOf(
        Triple("everyday", "Diario", state.accounts.everyday),
        Triple("savings", state.accounts.savingsName.ifBlank { "Ahorros" }, state.accounts.savings),
        Triple("invested", state.accounts.investedName.ifBlank { "Invertido" }, state.accounts.invested)
    )

    Text("Mover dinero entre cuentas", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
    Text(
        "Transfiere entre tus cuentas sin alterar tus presupuestos de gastos ni tu patrimonio total.",
        fontSize = 12.sp,
        color = InkSecondary
    )

    Text("Cuenta de origen", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = InkSecondary)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        accountList.forEach { (key, label, bal) ->
            val act = fromKey == key
            Surface(
                onClick = {
                    fromKey = key
                    if (toKey == key) {
                        toKey = accountList.first { it.first != key }.first
                    }
                },
                shape = RoundedCornerShape(14.dp),
                color = if (act) InkPrimary else SurfaceChip,
                border = if (act) null else BorderStroke(1.dp, GlassBorder),
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("transfer_from_$key")
            ) {
                Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = if (act) OnInk else InkPrimary)
                    Text(
                        MoMoneyCalculations.formatUiMoney(state, bal),
                        fontSize = 10.sp,
                        color = if (act) OnInk.copy(alpha = 0.78f) else InkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    Text("Cuenta de destino", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = InkSecondary)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        accountList.forEach { (key, label, bal) ->
            val act = toKey == key
            val disabled = fromKey == key
            Surface(
                onClick = { if (!disabled) toKey = key },
                shape = RoundedCornerShape(14.dp),
                color = when {
                    act -> PositiveGreen
                    disabled -> TrackBg.copy(alpha = 0.5f)
                    else -> SurfaceChip
                },
                border = if (act) null else BorderStroke(1.dp, GlassBorder),
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("transfer_to_$key")
            ) {
                Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        label,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            act -> Color.White
                            disabled -> InkSecondary.copy(alpha = 0.45f)
                            else -> InkPrimary
                        }
                    )
                    Text(
                        MoMoneyCalculations.formatUiMoney(state, bal),
                        fontSize = 10.sp,
                        color = when {
                            act -> Color.White.copy(alpha = 0.85f)
                            disabled -> InkSecondary.copy(alpha = 0.4f)
                            else -> InkSecondary
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    SheetInputField(
        value = amountStr,
        onValueChange = { amountStr = it },
        placeholder = "0.00",
        modifier = Modifier.testTag("transfer_amount_input"),
        keyboardType = KeyboardType.Decimal,
        prefix = sym,
        bigText = true
    )
    SheetInputField(
        value = noteStr,
        onValueChange = { noteStr = it },
        placeholder = "Nota opcional (ej. Ahorro del mes)",
        modifier = Modifier.testTag("transfer_note_input")
    )

    PrimarySheetButton("Confirmar transferencia", modifier = Modifier.testTag("confirm_transfer_btn")) {
        val disp = amountStr.replace(',', '.').toDoubleOrNull() ?: 0.0
        vm.transferBetweenAccounts(fromKey, toKey, disp, noteStr)
    }
}

@Composable
private fun EditAccountsSheet(state: MoMoneyState, vm: MoMoneyViewModel) {
    val sym = MoMoneyCalculations.currencySymbol(state)
    var everydayStr by remember(state.currency, state.exchangeRate) {
        mutableStateOf(
            String.format(Locale.US, "%.2f", MoMoneyCalculations.toDisplayAmount(state, state.accounts.everyday))
        )
    }
    var savingsName by remember(state.accounts.savingsName) {
        mutableStateOf(state.accounts.savingsName.ifBlank { "Ahorros" })
    }
    var savingsStr by remember(state.currency, state.exchangeRate) {
        mutableStateOf(
            String.format(Locale.US, "%.2f", MoMoneyCalculations.toDisplayAmount(state, state.accounts.savings))
        )
    }
    var investedName by remember(state.accounts.investedName) {
        mutableStateOf(state.accounts.investedName.ifBlank { "Invertido" })
    }
    var investedStr by remember(state.currency, state.exchangeRate) {
        mutableStateOf(
            String.format(Locale.US, "%.2f", MoMoneyCalculations.toDisplayAmount(state, state.accounts.invested))
        )
    }
    var customFunds by remember(state.accounts.customSavingsFunds) {
        mutableStateOf(state.accounts.customSavingsFunds.map { fund ->
            Triple(fund.id, fund.name, String.format(Locale.US, "%.2f", MoMoneyCalculations.toDisplayAmount(state, fund.amount)))
        })
    }

    var splitByCurrency by remember(state.accounts.splitByCurrency) {
        mutableStateOf(state.accounts.splitByCurrency)
    }
    var evPenStr by remember(state.accounts.everydayPen) {
        mutableStateOf(String.format(Locale.US, "%.2f", state.accounts.everydayPen))
    }
    var evUsdStr by remember(state.accounts.everydayUsd) {
        mutableStateOf(String.format(Locale.US, "%.2f", state.accounts.everydayUsd))
    }
    var savPenStr by remember(state.accounts.savingsPen) {
        mutableStateOf(String.format(Locale.US, "%.2f", state.accounts.savingsPen))
    }
    var savUsdStr by remember(state.accounts.savingsUsd) {
        mutableStateOf(String.format(Locale.US, "%.2f", state.accounts.savingsUsd))
    }
    var invPenStr by remember(state.accounts.investedPen) {
        mutableStateOf(String.format(Locale.US, "%.2f", state.accounts.investedPen))
    }
    var invUsdStr by remember(state.accounts.investedUsd) {
        mutableStateOf(String.format(Locale.US, "%.2f", state.accounts.investedUsd))
    }

    Text("Ajustar saldos y fondos", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
    Text(
        "Edita nombres de fondos, saldos y activa el desglose real en S/ y $ si tienes cuentas en ambas monedas.",
        fontSize = 12.sp,
        color = InkSecondary
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(SurfaceChip)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text("Separar saldos reales en S/ y $", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
            Text(
                "Total convertido con TC S/ ${String.format(Locale.US, "%.2f", state.exchangeRate)}",
                fontSize = 10.5.sp,
                color = InkSecondary
            )
        }
        androidx.compose.material3.Switch(
            checked = splitByCurrency,
            onCheckedChange = { enabled ->
                splitByCurrency = enabled
                if (enabled && state.accounts.everydayPen == 0.0 && state.accounts.everydayUsd == 0.0) {
                    if (state.currency == "PEN") {
                        evPenStr = everydayStr
                        savPenStr = savingsStr
                        invPenStr = investedStr
                    } else {
                        evUsdStr = everydayStr
                        savUsdStr = savingsStr
                        invUsdStr = investedStr
                    }
                }
            },
            modifier = Modifier.testTag("edit_accounts_split_switch")
        )
    }

    if (splitByCurrency) {
        Text("Saldo diario (S/ y $)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = InkSecondary)
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SheetInputField(evPenStr, { evPenStr = it }, "0.00", Modifier.weight(1f), KeyboardType.Decimal, "S/")
            SheetInputField(evUsdStr, { evUsdStr = it }, "0.00", Modifier.weight(1f), KeyboardType.Decimal, "$")
        }
        Text("Fondo de ahorro", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = InkSecondary)
        SheetInputField(savingsName, { savingsName = it }, "Nombre (ej. Ahorros)")
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SheetInputField(savPenStr, { savPenStr = it }, "0.00", Modifier.weight(1f), KeyboardType.Decimal, "S/")
            SheetInputField(savUsdStr, { savUsdStr = it }, "0.00", Modifier.weight(1f), KeyboardType.Decimal, "$")
        }
        Text("Fondo de inversión", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = InkSecondary)
        SheetInputField(investedName, { investedName = it }, "Nombre (ej. Invertido)")
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SheetInputField(invPenStr, { invPenStr = it }, "0.00", Modifier.weight(1f), KeyboardType.Decimal, "S/")
            SheetInputField(invUsdStr, { invUsdStr = it }, "0.00", Modifier.weight(1f), KeyboardType.Decimal, "$")
        }
    } else {
        Text("Saldo diario (efectivo / débito)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = InkSecondary)
        SheetInputField(
            value = everydayStr,
            onValueChange = { everydayStr = it },
            placeholder = "0.00",
            modifier = Modifier.testTag("edit_accounts_everyday_input"),
            keyboardType = KeyboardType.Decimal,
            prefix = sym,
            bigText = true
        )

        Spacer(Modifier.height(4.dp))
        Text("Fondo de ahorro", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = InkSecondary)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SheetInputField(
                value = savingsName,
                onValueChange = { savingsName = it },
                placeholder = "Nombre (ej. Ahorros)",
                modifier = Modifier.weight(1.1f).testTag("edit_accounts_savings_name_input")
            )
            SheetInputField(
                value = savingsStr,
                onValueChange = { savingsStr = it },
                placeholder = "0.00",
                modifier = Modifier.weight(0.9f).testTag("edit_accounts_savings_input"),
                keyboardType = KeyboardType.Decimal,
                prefix = sym
            )
        }

        Spacer(Modifier.height(4.dp))
        Text("Fondo de inversión", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = InkSecondary)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SheetInputField(
                value = investedName,
                onValueChange = { investedName = it },
                placeholder = "Nombre (ej. Invertido)",
                modifier = Modifier.weight(1.1f).testTag("edit_accounts_invested_name_input")
            )
            SheetInputField(
                value = investedStr,
                onValueChange = { investedStr = it },
                placeholder = "0.00",
                modifier = Modifier.weight(0.9f).testTag("edit_accounts_invested_input"),
                keyboardType = KeyboardType.Decimal,
                prefix = sym
            )
        }
    }

    if (customFunds.isNotEmpty()) {
        Spacer(Modifier.height(4.dp))
        Text("Otros fondos de ahorro", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = InkSecondary)
        customFunds.forEachIndexed { index, (fundId, fName, fAmt) ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SheetInputField(
                    value = fName,
                    onValueChange = { newName ->
                        customFunds = customFunds.toMutableList().also {
                            it[index] = Triple(fundId, newName, fAmt)
                        }
                    },
                    placeholder = "Nombre del fondo",
                    modifier = Modifier.weight(1.1f).testTag("custom_fund_name_$index")
                )
                SheetInputField(
                    value = fAmt,
                    onValueChange = { newAmt ->
                        customFunds = customFunds.toMutableList().also {
                            it[index] = Triple(fundId, fName, newAmt)
                        }
                    },
                    placeholder = "0.00",
                    modifier = Modifier.weight(0.9f).testTag("custom_fund_amt_$index"),
                    keyboardType = KeyboardType.Decimal,
                    prefix = sym
                )
                Surface(
                    onClick = {
                        customFunds = customFunds.filterIndexed { i, _ -> i != index }
                    },
                    shape = CircleShape,
                    color = AlertRedBg,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Eliminar fondo",
                        tint = AlertRed,
                        modifier = Modifier.padding(8.dp).size(18.dp)
                    )
                }
            }
        }
    }

    Surface(
        onClick = {
            customFunds = customFunds + Triple(
                "fund-${System.currentTimeMillis()}",
                "Fondo ${customFunds.size + 1}",
                "0.00"
            )
        },
        shape = CircleShape,
        color = SurfaceChip,
        border = BorderStroke(1.dp, GlassBorder),
        modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("add_custom_fund_btn")
    ) {
        Row(
            modifier = Modifier.padding(vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Outlined.Add, contentDescription = null, tint = InkPrimary, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Agregar otro fondo de ahorro", color = InkPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
        }
    }

    PrimarySheetButton("Guardar saldos y cuentas", modifier = Modifier.testTag("save_accounts_btn")) {
        val funds = customFunds.map { (fId, fName, fAmt) ->
            val amtDisplay = fAmt.replace(',', '.').toDoubleOrNull() ?: 0.0
            val amtUsd = max(0.0, MoMoneyCalculations.toBaseUSD(state, amtDisplay))
            com.example.data.CustomSavingsFund(
                id = fId,
                name = fName.trim().ifEmpty { "Fondo de ahorro" },
                amount = amtUsd
            )
        }
        if (splitByCurrency) {
            val evPen = evPenStr.replace(',', '.').toDoubleOrNull() ?: state.accounts.everydayPen
            val evUsd = evUsdStr.replace(',', '.').toDoubleOrNull() ?: state.accounts.everydayUsd
            val savPen = savPenStr.replace(',', '.').toDoubleOrNull() ?: state.accounts.savingsPen
            val savUsd = savUsdStr.replace(',', '.').toDoubleOrNull() ?: state.accounts.savingsUsd
            val invPen = invPenStr.replace(',', '.').toDoubleOrNull() ?: state.accounts.investedPen
            val invUsd = invUsdStr.replace(',', '.').toDoubleOrNull() ?: state.accounts.investedUsd
            vm.updateAccountsSplit(true, evPen, evUsd, savPen, savUsd, invPen, invUsd, savingsName, investedName, funds)
        } else {
            val ev = everydayStr.replace(',', '.').toDoubleOrNull()
                ?: MoMoneyCalculations.toDisplayAmount(state, state.accounts.everyday)
            val sav = savingsStr.replace(',', '.').toDoubleOrNull()
                ?: MoMoneyCalculations.toDisplayAmount(state, state.accounts.savings)
            val inv = investedStr.replace(',', '.').toDoubleOrNull()
                ?: MoMoneyCalculations.toDisplayAmount(state, state.accounts.invested)
            vm.updateAccountsCustom(ev, sav, inv, savingsName, investedName, funds)
        }
    }
}

@Composable
private fun AddCreditCardSheet(state: MoMoneyState, vm: MoMoneyViewModel) {
    val sym = MoMoneyCalculations.currencySymbol(state)
    var cardType by remember { mutableStateOf("credit") }
    var alias by remember { mutableStateOf("") }
    var bank by remember { mutableStateOf("Banco Personal") }
    var last4 by remember { mutableStateOf("") }
    var expiry by remember { mutableStateOf("08/30") }
    var limit by remember { mutableStateOf("") }
    var balance by remember { mutableStateOf("0") }
    var linkedWallet by remember { mutableStateOf("") }

    Text("Añadir tarjeta", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
    Row(modifier = Modifier.fillMaxWidth().clip(CircleShape).background(TrackBg).padding(4.dp)) {
        listOf("credit" to "Crédito", "debit" to "Débito").forEach { (typeKey, label) ->
            val sel = cardType == typeKey
            Box(
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .background(if (sel) InkPrimary else Color.Transparent)
                    .clickable { cardType = typeKey }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (sel) OnInk else InkSecondary
                )
            }
        }
    }
    SheetInputField(alias, { alias = it }, "Alias (ej. Oro, Signature, Nómina)")
    SheetInputField(bank, { bank = it }, "Banco")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SheetInputField(last4, { last4 = it.filter { ch -> ch.isDigit() }.take(4) }, "Últimos 4", Modifier.weight(1f), KeyboardType.Number)
        SheetInputField(limit, { limit = it }, if (cardType == "debit") "Saldo ($sym)" else "Límite ($sym)", Modifier.weight(1f), KeyboardType.Decimal)
    }
    SheetInputField(expiry, { expiry = it.take(8) }, "Vence (MM/AA)")
    if (cardType == "credit") {
        SheetInputField(balance, { balance = it }, "Saldo usado ($sym opc.)", keyboardType = KeyboardType.Decimal)
    } else {
        Text("Billetera vinculada (opcional)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = InkSecondary)
        Row(
            modifier = Modifier.fillMaxWidth().clip(CircleShape).background(TrackBg).padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf("" to "Ninguna", "yape" to "Yape", "plin" to "Plin").forEach { (key, label) ->
                val sel = linkedWallet == key
                val bgColor = when {
                    !sel -> Color.Transparent
                    key == "plin" -> Color(0xFF007FC6)
                    key == "yape" -> Color(0xFF742284)
                    else -> InkPrimary
                }
                val fgColor = when {
                    !sel -> InkSecondary
                    key.isEmpty() -> OnInk
                    else -> Color.White
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .background(bgColor)
                        .clickable { linkedWallet = key }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = fgColor)
                }
            }
        }
    }
    PrimarySheetButton("Agregar tarjeta") {
        vm.addCreditCard(
            alias = alias,
            bank = bank,
            last4 = last4,
            limitDisplay = limit.replace(',', '.').toDoubleOrNull() ?: 3000.0,
            balanceDisplay = balance.replace(',', '.').toDoubleOrNull() ?: 0.0,
            cardType = cardType,
            expiry = expiry,
            linkedWallet = linkedWallet
        )
    }
}

@Composable
private fun EditCreditCardSheet(state: MoMoneyState, cardId: String, vm: MoMoneyViewModel) {
    val card = state.creditCards.firstOrNull { it.id == cardId } ?: return
    val sym = MoMoneyCalculations.currencySymbol(state)
    var cardType by remember(card.id) { mutableStateOf(card.cardType) }
    var alias by remember(card.id) { mutableStateOf(card.alias) }
    var bank by remember(card.id) { mutableStateOf(card.bank) }
    var last4 by remember(card.id) { mutableStateOf(card.last4) }
    var expiry by remember(card.id) { mutableStateOf(card.expiry) }
    var linkedWallet by remember(card.id) { mutableStateOf(card.linkedWallet) }
    var limitStr by remember(card.id, state.currency, state.exchangeRate) {
        mutableStateOf(String.format(Locale.US, "%.2f", MoMoneyCalculations.toDisplayAmount(state, card.limit)))
    }
    var balanceStr by remember(card.id, state.currency, state.exchangeRate) {
        mutableStateOf(String.format(Locale.US, "%.2f", MoMoneyCalculations.toDisplayAmount(state, card.balance)))
    }
    var cutoffStr by remember(card.id) { mutableStateOf(card.cutoffDay.toString()) }
    var dueStr by remember(card.id) { mutableStateOf(card.dueDay.toString()) }
    var paletteKey by remember(card.id) { mutableStateOf(card.paletteKey) }

    Text("Configuración de tarjeta", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
    Text("Configura si es de crédito o débito, cupo y datos asociados", fontSize = 12.sp, color = InkSecondary)

    Text("Tipo de tarjeta", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = InkSecondary)
    Row(modifier = Modifier.fillMaxWidth().clip(CircleShape).background(TrackBg).padding(4.dp)) {
        listOf("credit" to "Crédito", "debit" to "Débito").forEach { (typeKey, label) ->
            val sel = cardType == typeKey
            Box(
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .background(if (sel) InkPrimary else Color.Transparent)
                    .clickable { cardType = typeKey }
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (sel) OnInk else InkSecondary
                )
            }
        }
    }

    SheetInputField(alias, { alias = it }, "Alias de la tarjeta", Modifier.testTag("edit_card_alias_input"))
    SheetInputField(bank, { bank = it }, "Banco", Modifier.testTag("edit_card_bank_input"))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SheetInputField(
            value = last4,
            onValueChange = { last4 = it.filter { ch -> ch.isDigit() }.take(4) },
            placeholder = "Últimos 4",
            modifier = Modifier.weight(0.9f).testTag("edit_card_last4_input"),
            keyboardType = KeyboardType.Number
        )
        SheetInputField(
            value = limitStr,
            onValueChange = { limitStr = it },
            placeholder = if (cardType == "debit") "Saldo disp. ($sym)" else "Límite ($sym)",
            modifier = Modifier.weight(1.1f).testTag("edit_card_limit_input"),
            keyboardType = KeyboardType.Decimal,
            prefix = sym
        )
    }
    SheetInputField(expiry, { expiry = it.take(8) }, "Vence (MM/AA)")
    if (cardType == "credit") {
        SheetInputField(
            value = balanceStr,
            onValueChange = { balanceStr = it },
            placeholder = "Saldo usado ($sym)",
            modifier = Modifier.testTag("edit_card_balance_input"),
            keyboardType = KeyboardType.Decimal,
            prefix = sym
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SheetInputField(
                value = cutoffStr,
                onValueChange = { cutoffStr = it.filter { ch -> ch.isDigit() }.take(2) },
                placeholder = "Día corte (1-31)",
                modifier = Modifier.weight(1f).testTag("edit_card_cutoff_input"),
                keyboardType = KeyboardType.Number
            )
            SheetInputField(
                value = dueStr,
                onValueChange = { dueStr = it.filter { ch -> ch.isDigit() }.take(2) },
                placeholder = "Día pago (1-31)",
                modifier = Modifier.weight(1f).testTag("edit_card_due_input"),
                keyboardType = KeyboardType.Number
            )
        }
    } else {
        Text("Billetera vinculada", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = InkSecondary)
        Row(
            modifier = Modifier.fillMaxWidth().clip(CircleShape).background(TrackBg).padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            listOf("" to "Ninguna", "yape" to "Yape", "plin" to "Plin").forEach { (key, label) ->
                val sel = linkedWallet == key
                val bgColor = when {
                    !sel -> Color.Transparent
                    key == "plin" -> Color(0xFF007FC6)
                    key == "yape" -> Color(0xFF742284)
                    else -> InkPrimary
                }
                val fgColor = when {
                    !sel -> InkSecondary
                    key.isEmpty() -> OnInk
                    else -> Color.White
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .background(bgColor)
                        .clickable { linkedWallet = key }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = fgColor)
                }
            }
        }
    }

    Text("Color de tarjeta", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = InkSecondary)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        listOf(
            "indigo" to "Índigo",
            "emerald" to "Verde",
            "rose" to "Rubí",
            "slate" to "Grafito"
        ).forEach { (key, label) ->
            val act = paletteKey == key
            Surface(
                onClick = { paletteKey = key },
                shape = CircleShape,
                color = if (act) InkPrimary else SurfaceChip,
                border = if (act) null else BorderStroke(1.dp, GlassBorder),
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .testTag("edit_card_palette_$key")
            ) {
                Text(
                    label,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (act) OnInk else InkPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 9.dp)
                )
            }
        }
    }

    PrimarySheetButton("Guardar cambios", modifier = Modifier.testTag("edit_card_save_btn")) {
        val lim = limitStr.replace(',', '.').toDoubleOrNull()
            ?: MoMoneyCalculations.toDisplayAmount(state, card.limit)
        val bal = balanceStr.replace(',', '.').toDoubleOrNull()
            ?: MoMoneyCalculations.toDisplayAmount(state, card.balance)
        val cut = cutoffStr.toIntOrNull() ?: card.cutoffDay
        val due = dueStr.toIntOrNull() ?: card.dueDay
        vm.editCreditCard(card.id, alias, bank, last4, lim, bal, cut, due, paletteKey, cardType, expiry, linkedWallet)
    }

    Surface(
        onClick = { vm.deleteCreditCard(card.id) },
        shape = CircleShape,
        color = AlertRedBg,
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("edit_card_delete_btn")
    ) {
        Text(
            "Eliminar tarjeta",
            color = AlertRed,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(vertical = 12.dp),
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun AddGoalSheet(state: MoMoneyState, vm: MoMoneyViewModel) {
    val sym = MoMoneyCalculations.currencySymbol(state)
    var name by remember { mutableStateOf("") }
    var target by remember { mutableStateOf("") }
    var initial by remember { mutableStateOf("0") }
    var note by remember { mutableStateOf("") }

    Text("Añadir nueva meta", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
    SheetInputField(name, { name = it }, "Nombre de la meta")
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SheetInputField(target, { target = it }, "Objetivo ($sym)", Modifier.weight(1f), KeyboardType.Decimal)
        SheetInputField(initial, { initial = it }, "Inicial ($sym)", Modifier.weight(1f), KeyboardType.Decimal)
    }
    SheetInputField(note, { note = it }, "Nota o fecha (ej. Dic 2027)")
    PrimarySheetButton("Guardar meta") {
        vm.addGoal(
            name,
            target.replace(',', '.').toDoubleOrNull() ?: 1000.0,
            initial.replace(',', '.').toDoubleOrNull() ?: 0.0,
            note,
            "plane",
            0xFF2563EBL
        )
    }
}

@Composable
private fun EditGoalSheet(state: MoMoneyState, goalId: String, vm: MoMoneyViewModel) {
    val goal = state.goals.firstOrNull { it.id == goalId } ?: return
    val sym = MoMoneyCalculations.currencySymbol(state)
    var name by remember(goal.id) { mutableStateOf(goal.name) }
    var currentStr by remember(goal.id, state.currency, state.exchangeRate) {
        mutableStateOf(String.format(Locale.US, "%.2f", MoMoneyCalculations.toDisplayAmount(state, goal.current)))
    }
    LaunchedEffect(goal.current) {
        val displayed = String.format(Locale.US, "%.2f", MoMoneyCalculations.toDisplayAmount(state, goal.current))
        if (currentStr != displayed) currentStr = displayed
    }
    var targetStr by remember(goal.id, state.currency, state.exchangeRate) {
        mutableStateOf(String.format(Locale.US, "%.2f", MoMoneyCalculations.toDisplayAmount(state, goal.target)))
    }
    var note by remember(goal.id) { mutableStateOf(goal.note) }
    var selectedIcon by remember(goal.id) { mutableStateOf(goal.icon) }
    var selectedColorHex by remember(goal.id) { mutableStateOf(goal.colorHex) }

    Text("Editar meta establecida", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
    Text("Modifica el nombre, monto acumulado, objetivo o revierte aportes anteriores.", fontSize = 12.sp, color = InkSecondary)
    SheetInputField(name, { name = it }, "Nombre de la meta", modifier = Modifier.testTag("edit_goal_name_input"))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SheetInputField(
            currentStr,
            { currentStr = it },
            "Acumulado ($sym)",
            modifier = Modifier.weight(1f).testTag("edit_goal_current_input"),
            keyboardType = KeyboardType.Decimal,
            prefix = sym
        )
        SheetInputField(
            targetStr,
            { targetStr = it },
            "Objetivo ($sym)",
            modifier = Modifier.weight(1f).testTag("edit_goal_target_input"),
            keyboardType = KeyboardType.Decimal,
            prefix = sym
        )
    }
    SheetInputField(note, { note = it }, "Nota (ej. Dic 2027)", modifier = Modifier.testTag("edit_goal_note_input"))

    if (goal.contributions.isNotEmpty()) {
        Spacer(Modifier.height(4.dp))
        Text("Historial reciente de aportes / retiros", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = InkSecondary)
        val recent = remember(goal.contributions) { goal.contributions.takeLast(6).reversed() }
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            recent.forEach { c ->
                val isWithdraw = c.amount < 0
                val prefix = if (isWithdraw) "−" else "+"
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SurfaceChip,
                    border = BorderStroke(1.dp, GlassBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "$prefix${MoMoneyCalculations.formatMoney(state, kotlin.math.abs(c.amount))}",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isWithdraw) AlertRed else PositiveGreen
                            )
                            Text(
                                text = "${c.note.ifBlank { if (isWithdraw) "Retiro" else "Aporte" }} · ${MoMoneyCalculations.formatDateLabelEs(c.dateISO)}",
                                fontSize = 10.5.sp,
                                color = InkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { vm.deleteGoalContribution(goal.id, c.id) },
                            modifier = Modifier.testTag("delete_goal_contrib_${c.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Revertir registro",
                                tint = AlertRed,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    PrimarySheetButton("Guardar cambios", modifier = Modifier.testTag("save_edit_goal_btn")) {
        val t = targetStr.replace(',', '.').toDoubleOrNull() ?: MoMoneyCalculations.toDisplayAmount(state, goal.target)
        val c = currentStr.replace(',', '.').toDoubleOrNull()
        vm.updateGoal(goal.id, name, t, note, selectedIcon, selectedColorHex, currentDisplay = c)
    }
}

@Composable
private fun ContributeGoalSheet(
    state: MoMoneyState,
    goalId: String,
    initialIsWithdraw: Boolean,
    vm: MoMoneyViewModel
) {
    val goal = state.goals.firstOrNull { it.id == goalId } ?: return
    val sym = MoMoneyCalculations.currencySymbol(state)
    var isWithdraw by remember(goalId, initialIsWithdraw) { mutableStateOf(initialIsWithdraw) }
    var amtStr by remember(goalId, initialIsWithdraw) { mutableStateOf("") }
    val currentDisplay = MoMoneyCalculations.toDisplayAmount(state, goal.current)

    Text(
        if (isWithdraw) "Restar de ${goal.name}" else "Aportar a ${goal.name}",
        fontSize = 19.sp,
        fontWeight = FontWeight.Bold,
        color = InkPrimary
    )
    Text(
        "Saldo actual en esta meta: ${MoMoneyCalculations.formatMoney(state, goal.current)} · Sincronizado con tus movimientos y ahorros.",
        fontSize = 11.5.sp,
        color = InkSecondary
    )

    Row(modifier = Modifier.fillMaxWidth().clip(CircleShape).background(TrackBg).padding(4.dp)) {
        listOf(false to "+ Aportar", true to "− Retirar / Restar").forEach { (withdrawMode, label) ->
            val act = isWithdraw == withdrawMode
            Box(
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .background(
                        when {
                            act && withdrawMode -> AlertRedBg
                            act -> SurfaceChip
                            else -> Color.Transparent
                        }
                    )
                    .clickable { isWithdraw = withdrawMode }
                    .padding(vertical = 9.dp)
                    .testTag(if (withdrawMode) "goal_mode_withdraw" else "goal_mode_deposit"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = when {
                        act && withdrawMode -> AlertRed
                        act -> InkPrimary
                        else -> InkSecondary
                    }
                )
            }
        }
    }

    SheetInputField(
        amtStr,
        { amtStr = it },
        "200",
        modifier = Modifier.testTag("goal_amount_input"),
        prefix = sym,
        keyboardType = KeyboardType.Decimal,
        bigText = true
    )

    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(20, 50, 100, 200).forEach { preset ->
            val labelPrefix = if (isWithdraw) "−" else "+"
            Surface(
                onClick = { amtStr = preset.toString() },
                shape = CircleShape,
                color = if (isWithdraw) AlertRedBg else SurfaceChip,
                border = BorderStroke(1.dp, GlassBorder),
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize()
            ) {
                Text(
                    "$labelPrefix$sym$preset",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isWithdraw) AlertRed else InkPrimary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
        }
    }

    if (isWithdraw && currentDisplay > 0.0) {
        Text(
            "Al retirar, el monto se resta de esta meta y regresa automáticamente a tu saldo diario.",
            fontSize = 11.sp,
            color = InkSecondary
        )
    }

    PrimarySheetButton(
        if (isWithdraw) "Restar de la meta" else "Aportar ahora",
        modifier = Modifier.testTag("goal_submit_btn")
    ) {
        val v = amtStr.replace(',', '.').toDoubleOrNull() ?: 0.0
        if (v > 0) {
            if (isWithdraw) vm.withdrawGoal(goalId, v) else vm.contributeGoal(goalId, v)
        } else {
            vm.showToast("Ingresa un monto válido")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddLoanSheet(state: MoMoneyState, defaultDueDate: String, vm: MoMoneyViewModel) {
    val sym = MoMoneyCalculations.currencySymbol(state)
    var type by remember { mutableStateOf("lent") }
    var person by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var paid by remember { mutableStateOf("0") }
    var dueDate by remember(defaultDueDate) { mutableStateOf(defaultDueDate) }
    var note by remember { mutableStateOf("") }
    var personAvatar by remember { mutableStateOf("male") }
    var showDatePicker by remember { mutableStateOf(false) }

    Text("Nuevo préstamo", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
    Row(modifier = Modifier.fillMaxWidth().clip(CircleShape).background(TrackBg).padding(4.dp)) {
        listOf("lent" to "Me deben (Presté)", "borrowed" to "Yo debo").forEach { (k, lbl) ->
            val act = type == k
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .background(if (act) SurfaceChip else Color.Transparent)
                    .clickable { type = k }
                    .padding(vertical = 9.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(lbl, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = if (act) InkPrimary else InkSecondary)
            }
        }
    }
    SheetInputField(person, { person = it }, "Persona o entidad")
    Text("Icono de la persona", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = InkSecondary)
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("male" to "Hombre", "female" to "Mujer", "neutral" to "Iniciales").forEach { (key, label) ->
            val active = personAvatar == key
            Surface(
                onClick = { personAvatar = key },
                shape = RoundedCornerShape(14.dp),
                color = if (active) InkPrimary else SurfaceChip,
                border = if (active) null else BorderStroke(1.dp, GlassBorder),
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("loan_avatar_$key")
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 9.dp, horizontal = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    LoanPersonAvatarBadge(
                        person = person.ifBlank { "A" },
                        avatarType = key,
                        size = 32.dp
                    )
                    Text(
                        text = label,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (active) OnInk else InkPrimary
                    )
                }
            }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SheetInputField(amount, { amount = it }, "Monto ($sym)", Modifier.weight(1f), KeyboardType.Decimal)
        SheetInputField(paid, { paid = it }, "Pagado ($sym)", Modifier.weight(1f), KeyboardType.Decimal)
    }

    // Interactive due date picker row
    Surface(
        onClick = { showDatePicker = true },
        shape = RoundedCornerShape(16.dp),
        color = SurfaceChip,
        border = BorderStroke(1.dp, GlassBorder),
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Fecha de vencimiento", fontSize = 10.5.sp, color = InkSecondary, fontWeight = FontWeight.Medium)
                Text(MoMoneyCalculations.formatFullDateEs(dueDate), fontSize = 14.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
            }
            Text("Cambiar", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (IsDarkMode) Color(0xFFA5B4FC) else Color(0xFF4F46E5))
        }
    }

    if (showDatePicker) {
        val pickerState = androidx.compose.material3.rememberDatePickerState(
            initialSelectedDateMillis = MoMoneyCalculations.isoToUtcMillis(dueDate)
        )
        androidx.compose.material3.DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { ms ->
                            dueDate = MoMoneyCalculations.utcMillisToIso(ms)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Aceptar", color = InkPrimary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancelar", color = InkSecondary)
                }
            }
        ) {
            androidx.compose.material3.DatePicker(state = pickerState)
        }
    }

    SheetInputField(note, { note = it }, "Nota o motivo (opcional)")
    PrimarySheetButton("Guardar préstamo") {
        vm.addLoan(
            type,
            person,
            amount.replace(',', '.').toDoubleOrNull() ?: 0.0,
            paid.replace(',', '.').toDoubleOrNull() ?: 0.0,
            dueDate,
            note,
            personAvatar
        )
    }
}

@Composable
private fun PayLoanSheet(state: MoMoneyState, loanId: String, vm: MoMoneyViewModel) {
    val loan = state.loans.firstOrNull { it.id == loanId } ?: return
    val sym = MoMoneyCalculations.currencySymbol(state)
    val remDisp = MoMoneyCalculations.toDisplayAmount(state, max(0.0, loan.amount - loan.paid)).roundToInt()
    var amtStr by remember { mutableStateOf(remDisp.toString()) }
    var logInActivity by remember { mutableStateOf(true) }

    Text("Abonar a ${loan.person}", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
    Text("Restante: ${MoMoneyCalculations.formatMoney(state, max(0.0, loan.amount - loan.paid))}", fontSize = 12.5.sp, color = InkSecondary)
    SheetInputField(amtStr, { amtStr = it }, "0.00", prefix = sym, keyboardType = KeyboardType.Decimal, bigText = true)
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.clickable { logInActivity = !logInActivity }
    ) {
        Checkbox(
            checked = logInActivity,
            onCheckedChange = { logInActivity = it },
            colors = CheckboxDefaults.colors(checkedColor = InkPrimary)
        )
        Text("Registrar también en Actividad", fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = InkSecondary)
    }
    PrimarySheetButton("Registrar abono") {
        vm.payLoan(loanId, amtStr.replace(',', '.').toDoubleOrNull() ?: 0.0, logInActivity)
    }
}

@Composable
private fun EditDebitCardSheet(state: MoMoneyState, vm: MoMoneyViewModel) {
    var bank by remember { mutableStateOf(state.debitBank) }
    var last4 by remember { mutableStateOf(state.debitLast4) }
    var expiry by remember { mutableStateOf(state.debitExpiry) }
    var wallet by remember { mutableStateOf(if (state.debitWallet == "plin") "plin" else "yape") }

    Text("Editar tarjeta de débito", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
    Text(
        "Solo guardamos el banco, los últimos 4 dígitos y la fecha opcional. Nunca guardamos el número completo ni el CVV.",
        fontSize = 12.sp,
        color = InkSecondary
    )

    SheetInputField(
        value = bank,
        onValueChange = { bank = it.take(60) },
        placeholder = "Banco o entidad (ej. BCP, Interbank, BBVA)",
        modifier = Modifier.testTag("edit_debit_bank_input")
    )
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SheetInputField(
            value = last4,
            onValueChange = { last4 = it.filter { ch -> ch.isDigit() }.take(4) },
            placeholder = "Últimos 4 dígitos",
            modifier = Modifier.weight(1f).testTag("edit_debit_last4_input"),
            keyboardType = KeyboardType.Number
        )
        SheetInputField(
            value = expiry,
            onValueChange = { expiry = it.take(8) },
            placeholder = "Vence (MM/AA)",
            modifier = Modifier.weight(1f).testTag("edit_debit_expiry_input")
        )
    }
    if (last4.isNotEmpty() && last4.length < 4) {
        Text(
            "Ingresa los 4 dígitos completos (${last4.length}/4).",
            fontSize = 11.sp,
            color = AlertRed,
            fontWeight = FontWeight.Medium
        )
    }

    Text("Billetera vinculada", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = InkSecondary)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(TrackBg)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        listOf("yape" to "Yape", "plin" to "Plin").forEach { (key, label) ->
            val sel = wallet == key
            Box(
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .background(if (sel) (if (key == "plin") Color(0xFF007FC6) else Color(0xFF742284)) else Color.Transparent)
                    .clickable { wallet = key }
                    .padding(vertical = 8.dp)
                    .testTag("edit_debit_wallet_$key"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (sel) Color.White else InkSecondary
                )
            }
        }
    }

    PrimarySheetButton("Guardar cambios", modifier = Modifier.testTag("save_debit_card_btn")) {
        vm.updateDebitCard(bank, last4, expiry, wallet)
    }
}

