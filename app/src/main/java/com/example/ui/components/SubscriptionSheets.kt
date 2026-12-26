package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.MoMoneyCalculations
import com.example.data.MoMoneyState
import com.example.ui.MoMoneyViewModel
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AlertRedBg
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.OnInk
import com.example.ui.theme.PositiveGreen
import com.example.ui.theme.PositiveGreenBg
import com.example.ui.theme.SurfaceChip
import com.example.ui.theme.TrackBg
import java.util.Locale

@Composable
internal fun AddEditSubscriptionSheet(
    state: MoMoneyState,
    existingId: String?,
    defaultBillingDay: Int,
    vm: MoMoneyViewModel
) {
    val existing = remember(existingId, state.subscriptions) {
        existingId?.let { id -> state.subscriptions.firstOrNull { it.id == id } }
    }
    val sym = MoMoneyCalculations.currencySymbol(state)

    var providerKey by remember(existing?.id) { mutableStateOf(existing?.providerKey ?: "netflix") }
    var name by remember(existing?.id) { mutableStateOf(existing?.name ?: "Netflix") }
    var category by remember(existing?.id) { mutableStateOf(existing?.category ?: "streaming") }
    var amountStr by remember(existing?.id) {
        val initDisp = existing?.let {
            String.format(Locale.US, "%.2f", MoMoneyCalculations.toDisplayAmount(state, it.amount))
        } ?: String.format(Locale.US, "%.2f", MoMoneyCalculations.toDisplayAmount(state, 13.0))
        mutableStateOf(initDisp)
    }
    var billingDay by remember(existing?.id, defaultBillingDay) {
        mutableIntStateOf(existing?.billingDay ?: defaultBillingDay.coerceIn(1, 31))
    }
    var billingCycle by remember(existing?.id) { mutableStateOf(existing?.billingCycle ?: "monthly") }
    var billingMonth by remember(existing?.id) { mutableIntStateOf(existing?.billingMonth ?: 12) }
    var account by remember(existing?.id) {
        mutableStateOf(
            existing?.account ?: state.creditCards.firstOrNull()?.let { "Crédito •• ${it.last4}" } ?: "Débito •• 4821"
        )
    }
    var selectedCardId by remember(existing?.id) {
        mutableStateOf(existing?.cardId ?: if (account.startsWith("Crédito")) state.creditCards.firstOrNull()?.id else null)
    }
    var isActive by remember(existing?.id) { mutableStateOf(existing?.active ?: true) }
    var colorHex by remember(existing?.id) { mutableLongStateOf(existing?.colorHex ?: 0xFFE50914L) }
    var note by remember(existing?.id) { mutableStateOf(existing?.note ?: "") }
    val paymentOptions = remember(state.creditCards) {
        buildList<Pair<String, String?>> {
            state.creditCards.forEach { c -> add("Crédito •• ${c.last4}" to c.id) }
            add("Débito •• 4821" to null)
            add("Yape" to null)
            add("Plin" to null)
            add("Efectivo" to null)
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = if (existing != null) "Editar suscripción" else "Nueva suscripción o recibo",
            fontSize = 19.sp,
            fontWeight = FontWeight.Bold,
            color = InkPrimary
        )
        SubscriptionLogoBadge(
            providerKey = providerKey,
            name = name.ifBlank { "?" },
            colorHex = colorHex,
            size = 36.dp
        )
    }

    // Visual brand / service preset picker
    Text("Elige empresa o servicio", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = InkSecondary)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SubscriptionCatalog.PRESETS.forEach { preset ->
            val selected = providerKey == preset.providerKey
            Column(
                modifier = Modifier
                    .width(62.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (selected) SurfaceChip else Color.Transparent)
                    .then(
                        if (selected) Modifier.border(1.5.dp, InkPrimary, RoundedCornerShape(14.dp))
                        else Modifier
                    )
                    .clickable {
                        providerKey = preset.providerKey
                        category = preset.category
                        colorHex = preset.colorHex
                        if (preset.defaultName.isNotBlank()) {
                            name = preset.defaultName
                        } else if (existing == null) {
                            name = ""
                        }
                        if (existing == null) {
                            amountStr = String.format(
                                Locale.US,
                                "%.2f",
                                MoMoneyCalculations.toDisplayAmount(state, preset.suggestedUsd)
                            )
                            note = preset.defaultNote
                        }
                    }
                    .padding(vertical = 8.dp, horizontal = 4.dp)
                    .testTag("sub_preset_${preset.providerKey}"),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                SubscriptionLogoBadge(
                    providerKey = preset.providerKey,
                    name = preset.label,
                    colorHex = preset.colorHex,
                    size = 34.dp
                )
                Text(
                    text = preset.label,
                    fontSize = 10.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) InkPrimary else InkSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }

    // Name & Amount inputs
    SubSheetField(name, { name = it }, "Nombre (ej. Netflix, Enel, Win Fibra)")
    SubSheetField(
        value = amountStr,
        onValueChange = { amountStr = it },
        placeholder = "0.00",
        prefix = sym,
        keyboardType = KeyboardType.Decimal,
        bigText = true
    )

    // Category selector
    Text("Categoría", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = InkSecondary)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        SubscriptionCatalog.FORM_CATEGORIES.forEach { (k, label) ->
            val active = category == k
            Surface(
                onClick = { category = k },
                shape = CircleShape,
                color = if (active) InkPrimary else SurfaceChip,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text(
                    text = label,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (active) OnInk else InkPrimary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                )
            }
        }
    }

    // Billing cycle & Day stepper
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .clip(CircleShape)
                .background(TrackBg)
                .padding(4.dp)
        ) {
            listOf("monthly" to "Mensual", "yearly" to "Anual").forEach { (k, lbl) ->
                val act = billingCycle == k
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .clip(CircleShape)
                        .background(if (act) SurfaceChip else Color.Transparent)
                        .clickable { billingCycle = k }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(lbl, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = if (act) InkPrimary else InkSecondary)
                }
            }
        }

        // Day-of-month stepper (1..31)
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(SurfaceChip)
                .padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { billingDay = if (billingDay <= 1) 31 else billingDay - 1 }) {
                Icon(Icons.Outlined.Remove, contentDescription = "Día anterior", tint = InkPrimary, modifier = Modifier.size(16.dp))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(42.dp)) {
                Text("DÍA", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = InkSecondary)
                Text("$billingDay", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
            }
            IconButton(onClick = { billingDay = if (billingDay >= 31) 1 else billingDay + 1 }) {
                Icon(Icons.Outlined.Add, contentDescription = "Día siguiente", tint = InkPrimary, modifier = Modifier.size(16.dp))
            }
        }
    }

    if (billingCycle == "yearly") {
        Text("Mes de renovación", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = InkSecondary)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            MoMoneyCalculations.MONTHS_SHORT_ES.forEachIndexed { idx, mLabel ->
                val mNum = idx + 1
                val act = billingMonth == mNum
                Surface(
                    onClick = { billingMonth = mNum },
                    shape = CircleShape,
                    color = if (act) InkPrimary else SurfaceChip,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Text(
                        text = mLabel.replaceFirstChar { it.uppercase() },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (act) OnInk else InkPrimary,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)
                    )
                }
            }
        }
    }

    // Payment method
    Text("Medio de pago", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = InkSecondary)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        paymentOptions.forEach { (method, cardId) ->
            val act = if (cardId != null) selectedCardId == cardId || account == method else selectedCardId == null && account == method
            Surface(
                onClick = {
                    account = method
                    selectedCardId = cardId
                },
                shape = CircleShape,
                color = if (act) InkPrimary else SurfaceChip,
                modifier = Modifier.minimumInteractiveComponentSize()
            ) {
                Text(
                    text = method,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (act) OnInk else InkPrimary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                )
            }
        }
    }

    // Color swatch picker for custom icon styling
    Text("Color del icono", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = InkSecondary)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SubscriptionCatalog.COLOR_PALETTE.forEach { hex ->
            val selected = colorHex == hex
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color(hex))
                    .then(if (selected) Modifier.border(2.5.dp, InkPrimary, CircleShape) else Modifier)
                    .clickable { colorHex = hex },
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Icon(Icons.Outlined.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }
        }
    }

    // Optional note
    SubSheetField(note, { note = it }, "Nota (ej. Plan Estándar, N° suministro)")

    // Active / paused switch
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(SurfaceChip)
            .border(1.dp, GlassBorder, RoundedCornerShape(14.dp))
            .clickable { isActive = !isActive }
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (isActive) "Suscripción activa" else "Suscripción pausada",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = InkPrimary
            )
            Text(
                text = if (isActive) "Se suma en Presupuestos, Flujo y Proyección" else "Excluida temporalmente de cálculos y cobros",
                fontSize = 10.5.sp,
                color = InkSecondary
            )
        }
        IosSwitch(checked = isActive, onCheckedChange = { isActive = !isActive }, testTag = "sub_active_switch")
    }

    // Save button
    Surface(
        onClick = {
            val parsed = amountStr.replace(',', '.').toDoubleOrNull() ?: 0.0
            vm.saveSubscription(
                existingId = existing?.id,
                name = name,
                providerKey = providerKey,
                category = category,
                displayAmount = parsed,
                billingDay = billingDay,
                billingCycle = billingCycle,
                billingMonth = billingMonth,
                account = account,
                colorHex = colorHex,
                note = note,
                cardId = selectedCardId,
                active = isActive
            )
        },
        shape = CircleShape,
        color = InkPrimary,
        modifier = Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .testTag("save_subscription_button")
    ) {
        Text(
            text = if (existing != null) "Guardar cambios" else "Agregar al calendario",
            color = OnInk,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(vertical = 13.dp)
        )
    }

    if (existing != null) {
        Surface(
            onClick = { vm.deleteSubscription(existing.id) },
            shape = CircleShape,
            color = AlertRedBg,
            modifier = Modifier
                .fillMaxWidth()
                .minimumInteractiveComponentSize()
        ) {
            Text(
                text = "Eliminar suscripción",
                color = AlertRed,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(vertical = 11.dp)
            )
        }
    }
}

@Composable
internal fun PaySubscriptionSheet(
    state: MoMoneyState,
    subscriptionId: String,
    yearMonth: String,
    vm: MoMoneyViewModel
) {
    val sub = state.subscriptions.firstOrNull { it.id == subscriptionId } ?: return
    val sym = MoMoneyCalculations.currencySymbol(state)
    val isAlreadyPaid = sub.paidMonths.contains(yearMonth)
    val initDisp = String.format(Locale.US, "%.2f", MoMoneyCalculations.toDisplayAmount(state, sub.amount))
    var amtStr by remember(sub.id, yearMonth) { mutableStateOf(initDisp) }
    var logInActivity by remember { mutableStateOf(true) }

    val monthLabel = remember(yearMonth) {
        val parts = yearMonth.split("-")
        val y = parts.getOrNull(0) ?: ""
        val m = (parts.getOrNull(1)?.toIntOrNull() ?: 12) - 1
        "${MoMoneyCalculations.MONTHS_ES.getOrElse(m) { "" }} $y"
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        SubscriptionLogoBadge(
            providerKey = sub.providerKey,
            name = sub.name,
            colorHex = sub.colorHex,
            size = 44.dp,
            isPaid = isAlreadyPaid,
            showPaidCheck = isAlreadyPaid
        )
        Column {
            Text(sub.name, fontSize = 19.sp, fontWeight = FontWeight.Bold, color = InkPrimary)
            Text(
                text = "$monthLabel · ${sub.account}",
                fontSize = 12.sp,
                color = InkSecondary
            )
        }
    }

    if (isAlreadyPaid) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = PositiveGreenBg,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Este recibo ya está marcado como pagado en $monthLabel.",
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = PositiveGreen,
                modifier = Modifier.padding(14.dp)
            )
        }
        Surface(
            onClick = { vm.unmarkSubscriptionPaid(sub.id, yearMonth) },
            shape = CircleShape,
            color = SurfaceChip,
            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize()
        ) {
            Text(
                text = "Marcar como pendiente",
                color = InkPrimary,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(vertical = 12.dp)
            )
        }
    } else {
        Text(
            "Puedes ajustar el monto real del recibo antes de registrar el pago.",
            fontSize = 12.sp,
            color = InkSecondary
        )
        SubSheetField(
            value = amtStr,
            onValueChange = { amtStr = it },
            placeholder = "0.00",
            prefix = sym,
            keyboardType = KeyboardType.Decimal,
            bigText = true
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.clickable { logInActivity = !logInActivity }
        ) {
            Checkbox(
                checked = logInActivity,
                onCheckedChange = { logInActivity = it },
                colors = CheckboxDefaults.colors(checkedColor = InkPrimary)
            )
            Text("Registrar también en Actividad y descontar saldo", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = InkSecondary)
        }
        Surface(
            onClick = {
                val parsed = amtStr.replace(',', '.').toDoubleOrNull() ?: 0.0
                vm.paySubscription(sub.id, yearMonth, parsed, logInActivity)
            },
            shape = CircleShape,
            color = InkPrimary,
            modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("confirm_pay_subscription_btn")
        ) {
            Text(
                text = "Registrar cobro ahora",
                color = OnInk,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(vertical = 13.dp)
            )
        }
    }
}

@Composable
private fun SubSheetField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    keyboardType: KeyboardType = KeyboardType.Text,
    prefix: String? = null,
    bigText: Boolean = false
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(SurfaceChip)
            .border(1.dp, GlassBorder, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = if (bigText) 12.dp else 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (prefix != null) {
            Text(prefix, fontSize = if (bigText) 20.sp else 14.sp, fontWeight = FontWeight.Bold, color = InkSecondary)
            Spacer(Modifier.width(8.dp))
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            textStyle = TextStyle(
                color = InkPrimary,
                fontSize = if (bigText) 22.sp else 14.sp,
                fontWeight = if (bigText) FontWeight.Bold else FontWeight.Medium
            ),
            modifier = Modifier.weight(1f),
            decorationBox = { inner ->
                if (value.isEmpty()) {
                    Text(placeholder, fontSize = if (bigText) 20.sp else 14.sp, color = InkSecondary.copy(alpha = 0.65f))
                }
                inner()
            }
        )
    }
}
