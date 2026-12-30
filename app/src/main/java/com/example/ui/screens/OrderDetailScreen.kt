package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.OrderPriority
import com.example.data.OrderStatus
import com.example.data.RepairOrder
import com.example.data.WorkshopProfile
import com.example.data.shareOrderPhotosWithReceipt
import com.example.ui.components.DevicePhotosCard
import com.example.ui.components.FolioBadge
import com.example.ui.components.PriorityBadge
import com.example.ui.components.StatusPill
import com.example.ui.components.dialPhone
import com.example.ui.components.formatDateShort
import com.example.ui.components.formatMoney
import com.example.ui.components.openWhatsAppWithOrder
import com.example.ui.components.shareOrderReceipt
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.StatusReadyColor
import com.example.ui.theme.StatusWaitingColor
import com.example.ui.theme.WhatsAppGreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderDetailScreen(
    order: RepairOrder,
    profile: WorkshopProfile?,
    isSaving: Boolean,
    onBack: () -> Unit,
    onStatusChange: (OrderStatus, Boolean) -> Unit,
    onSaveDetails: (
        diagnosis: String,
        techNotes: String,
        estimatedDelivery: String,
        priority: OrderPriority,
        laborCost: Double,
        partsCost: Double,
        deposit: Double,
        warrantyDays: Long
    ) -> Unit,
    onAddPayment: (Double) -> Unit,
    onUpdatePhotos: (frontPhoto: String, rearPhoto: String) -> Unit,
    onDelete: () -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val currency = profile?.currency ?: "$"
    val isLocked = order.parsedStatus.isTerminal

    var diagnosis by remember(order.id, order.diagnosis) { mutableStateOf(order.diagnosis) }
    var techNotes by remember(order.id, order.techNotes) { mutableStateOf(order.techNotes) }
    var estimatedDelivery by remember(order.id, order.estimatedDelivery) { mutableStateOf(order.estimatedDelivery) }
    var priority by remember(order.id, order.priority) { mutableStateOf(order.parsedPriority) }
    var laborText by remember(order.id, order.laborCost) { mutableStateOf(order.laborCost.toString()) }
    var partsText by remember(order.id, order.partsCost) { mutableStateOf(order.partsCost.toString()) }
    var warrantyText by remember(order.id, order.warrantyDays) { mutableStateOf(order.warrantyDays.toString()) }

    var pendingTerminalStatus by remember { mutableStateOf<OrderStatus?>(null) }
    var markFullyPaid by remember { mutableStateOf(true) }
    var showPaymentDialog by remember { mutableStateOf(false) }
    var paymentInput by remember { mutableStateOf("") }
    var showDeleteDialog by remember { mutableStateOf(false) }

    val draftLabor = laborText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val draftParts = partsText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val draftTotal = draftLabor + draftParts

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FolioBadge(order.folio)
                        PriorityBadge(order.parsedPriority)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("order_detail_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Volver")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { shareOrderReceipt(context, order, profile) },
                        modifier = Modifier.testTag("share_receipt_button")
                    ) {
                        Icon(Icons.Outlined.Share, contentDescription = "Compartir comprobante")
                    }
                    IconButton(
                        onClick = { showDeleteDialog = true },
                        modifier = Modifier.testTag("delete_order_button")
                    ) {
                        Icon(
                            Icons.Outlined.DeleteOutline,
                            contentDescription = "Eliminar orden",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .windowInsetsPadding(WindowInsets.navigationBars),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header Summary Card
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = order.deviceTitle,
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.headlineMedium,
                            modifier = Modifier.weight(1f)
                        )
                        StatusPill(order.parsedStatus)
                    }
                    Text(
                        text = "Ingresado el ${formatDateShort(order.createdAt)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = order.issue,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (order.physicalCondition.isNotBlank()) {
                        Text(
                            text = "Estado físico: ${order.physicalCondition}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (order.imei.isNotBlank()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "IMEI: ${order.imei}",
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            IconButton(
                                onClick = { clipboard.setText(AnnotatedString(order.imei)) }
                            ) {
                                Icon(
                                    Icons.Outlined.ContentCopy,
                                    contentDescription = "Copiar IMEI",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                    if (order.lockNote.isNotBlank()) {
                        Text(
                            text = "Acceso prueba: ${order.lockNote}",
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Front & Rear Device Photos
            DevicePhotosCard(
                frontPhoto = order.frontPhoto,
                rearPhoto = order.rearPhoto,
                isEditable = !isLocked,
                onFrontChanged = { updatedFront ->
                    onUpdatePhotos(updatedFront, order.rearPhoto)
                },
                onRearChanged = { updatedRear ->
                    onUpdatePhotos(order.frontPhoto, updatedRear)
                },
                subtitle = if (isLocked) "Registro fotográfico protegido de la orden cerrada"
                else "Toca una foto para verla en grande o editarla",
                onSharePhotos = if (order.hasPhotos) {
                    { shareOrderPhotosWithReceipt(context, order, profile, preferWhatsApp = true) }
                } else null
            )

            // Status Control
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Estado de reparación",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (isLocked) {
                            Icon(
                                Icons.Outlined.Lock,
                                contentDescription = "Orden cerrada",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    if (isLocked) {
                        Text(
                            text = "Esta orden fue cerrada como ${order.parsedStatus.label}. Sus datos permanecen protegidos para registro y garantía (${order.warrantyDays} días).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OrderStatus.entries.forEach { s ->
                                FilterChip(
                                    selected = order.parsedStatus == s,
                                    onClick = {
                                        if (s != order.parsedStatus) {
                                            if (s.isTerminal) {
                                                markFullyPaid = s == OrderStatus.ENTREGADO && order.balanceDue > 0.01
                                                pendingTerminalStatus = s
                                            } else {
                                                onStatusChange(s, false)
                                            }
                                        }
                                    },
                                    label = { Text(s.shortLabel) },
                                    modifier = Modifier.testTag("detail_status_${s.name}")
                                )
                            }
                        }
                    }
                }
            }

            // Customer & Quick Contact
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column {
                        Text("Cliente", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            order.customerName,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            order.customerPhone,
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { dialPhone(context, order.customerPhone) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("call_customer_button")
                        ) {
                            Icon(Icons.Outlined.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Llamar")
                        }
                        Button(
                            onClick = {
                                openWhatsAppWithOrder(
                                    context = context,
                                    order = order,
                                    profile = profile
                                )
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = WhatsAppGreen,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("send_whatsapp_detail_button")
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("WhatsApp")
                        }
                    }
                }
            }

            // Financial Summary
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "Cobros y garantía",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        MoneyStat("Total", formatMoney(order.totalCost, currency))
                        MoneyStat("Abonado", formatMoney(order.deposit, currency), StatusReadyColor)
                        MoneyStat(
                            "Saldo",
                            formatMoney(order.balanceDue, currency),
                            if (order.balanceDue > 0.01) StatusWaitingColor else StatusReadyColor
                        )
                    }
                    if (!isLocked && order.balanceDue > 0.01) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    paymentInput = ""
                                    showPaymentDialog = true
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("register_payment_button")
                            ) {
                                Icon(Icons.Outlined.Payments, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Abono")
                            }
                            Button(
                                onClick = { onAddPayment(order.balanceDue) },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Liquidar saldo")
                            }
                        }
                    }
                }
            }

            // Editable Technical Notes & Costs (if not locked)
            if (!isLocked) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            "Diagnóstico y presupuesto",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OrderPriority.entries.forEach { p ->
                                FilterChip(
                                    selected = priority == p,
                                    onClick = { priority = p },
                                    label = { Text(p.label) }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = diagnosis,
                            onValueChange = { diagnosis = it },
                            label = { Text("Diagnóstico técnico") },
                            minLines = 2,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = techNotes,
                            onValueChange = { techNotes = it },
                            label = { Text("Notas / repuestos usados") },
                            minLines = 2,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = estimatedDelivery,
                            onValueChange = { estimatedDelivery = it },
                            label = { Text("Entrega estimada") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = laborText,
                                onValueChange = { laborText = it },
                                label = { Text("Mano obra ($currency)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = partsText,
                                onValueChange = { partsText = it },
                                label = { Text("Repuestos ($currency)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        OutlinedTextField(
                            value = warrantyText,
                            onValueChange = { warrantyText = it },
                            label = { Text("Garantía (días)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = {
                                val adjustedDeposit = order.deposit.coerceAtMost(draftTotal)
                                onSaveDetails(
                                    diagnosis,
                                    techNotes,
                                    estimatedDelivery,
                                    priority,
                                    draftLabor,
                                    draftParts,
                                    adjustedDeposit,
                                    warrantyText.toLongOrNull() ?: order.warrantyDays
                                )
                            },
                            enabled = !isSaving,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("save_order_details_button")
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Guardar cambios")
                        }
                    }
                }
            } else {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Resumen técnico", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                        Text("Diagnóstico: ${order.diagnosis.ifBlank { "—" }}", style = MaterialTheme.typography.bodyMedium)
                        Text("Notas: ${order.techNotes.ifBlank { "—" }}", style = MaterialTheme.typography.bodyMedium)
                        Text("Garantía: ${order.warrantyDays} días", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }

    // Terminal Status Confirmation Dialog
    val targetTerminal = pendingTerminalStatus
    if (targetTerminal != null) {
        AlertDialog(
            onDismissRequest = { pendingTerminalStatus = null },
            title = { Text("Cerrar orden como ${targetTerminal.label}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Una vez cerrada, esta orden quedará bloqueada para proteger el historial y la garantía.")
                    if (targetTerminal == OrderStatus.ENTREGADO && order.balanceDue > 0.01) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = markFullyPaid, onCheckedChange = { markFullyPaid = it })
                            Text("Marcar saldo pendiente (${formatMoney(order.balanceDue, currency)}) como pagado")
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onStatusChange(targetTerminal, markFullyPaid && targetTerminal == OrderStatus.ENTREGADO)
                        pendingTerminalStatus = null
                    }
                ) { Text("Confirmar") }
            },
            dismissButton = {
                TextButton(onClick = { pendingTerminalStatus = null }) { Text("Cancelar") }
            }
        )
    }

    // Register Payment Dialog
    if (showPaymentDialog) {
        AlertDialog(
            onDismissRequest = { showPaymentDialog = false },
            title = { Text("Registrar abono") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Saldo actual: ${formatMoney(order.balanceDue, currency)}")
                    OutlinedTextField(
                        value = paymentInput,
                        onValueChange = { paymentInput = it },
                        label = { Text("Monto ($currency)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amount = paymentInput.toDoubleOrNull() ?: 0.0
                        if (amount > 0.0) {
                            onAddPayment(amount)
                            showPaymentDialog = false
                        }
                    }
                ) { Text("Registrar") }
            },
            dismissButton = {
                TextButton(onClick = { showPaymentDialog = false }) { Text("Cancelar") }
            }
        )
    }

    // Delete Confirmation Dialog
    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Eliminar orden ${order.folio}") },
            text = { Text("Esta acción eliminará permanentemente la orden de tu taller.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteDialog = false
                        onDelete()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun MoneyStat(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.onSurface
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            fontFamily = SpaceGroteskFontFamily,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleLarge,
            color = valueColor
        )
    }
}
