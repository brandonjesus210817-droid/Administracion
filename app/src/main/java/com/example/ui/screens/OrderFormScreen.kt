package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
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
import com.example.data.Customer
import com.example.data.OrderPriority
import com.example.data.OrderStatus
import com.example.data.RepairOrder
import com.example.data.WorkshopProfile
import com.example.data.shareOrderPhotosWithReceipt
import com.example.ui.OrderDraftPrefill
import com.example.ui.components.DevicePhotosCard
import com.example.ui.components.formatMoney
import com.example.ui.components.formatNextFolio
import com.example.ui.components.openWhatsAppWithOrder
import com.example.ui.components.shareOrderReceipt
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.WhatsAppGreen

private val QUICK_BRANDS = listOf("Samsung", "Apple", "Xiaomi", "Motorola", "Huawei", "Oppo", "Honor", "Otro")
private val CONDITION_TAGS = listOf(
    "Pantalla rota", "No enciende", "Mojado", "Tapa dañada", "Batería inflada", "Sin bandeja SIM"
)
private val DELIVERY_PRESETS = listOf("Mismo día", "24 hrs", "48 hrs", "3-5 días")
private val COUNTRY_CODES = listOf("", "+52", "+57", "+54", "+51", "+56", "+502", "+503", "+504", "+506", "+507", "+593", "+1", "+34")

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun OrderFormScreen(
    customers: List<Customer>,
    profile: WorkshopProfile?,
    prefill: OrderDraftPrefill,
    defaultWarrantyDays: Long,
    currency: String,
    isSaving: Boolean,
    onBack: () -> Unit,
    onOpenCreatedOrder: (String) -> Unit,
    onSubmit: (
        customerId: String?,
        customerName: String,
        customerPhone: String,
        brand: String,
        model: String,
        color: String,
        imei: String,
        lockNote: String,
        physicalCondition: String,
        issue: String,
        diagnosis: String,
        techNotes: String,
        estimatedDelivery: String,
        priority: OrderPriority,
        laborCost: Double,
        partsCost: Double,
        deposit: Double,
        warrantyDays: Long,
        saveCustomerIfNew: Boolean,
        customFolio: String?,
        frontPhoto: String,
        rearPhoto: String,
        onCreated: (orderId: String, folio: String) -> Unit
    ) -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val autoFolio = remember(profile?.nextOrderNumber) {
        formatNextFolio(profile?.nextOrderNumber ?: 1L)
    }

    var useCustomFolio by remember { mutableStateOf(false) }
    var customFolioText by remember { mutableStateOf("") }
    var createdOrderForShare by remember { mutableStateOf<RepairOrder?>(null) }
    var selectedCountryCode by remember { mutableStateOf("+52") }

    var selectedCustomerId by remember { mutableStateOf(prefill.customerId) }
    var customerName by remember { mutableStateOf(prefill.customerName) }
    var customerPhone by remember { mutableStateOf(prefill.customerPhone) }
    var saveCustomerIfNew by remember { mutableStateOf(prefill.customerId == null) }
    var showCustomerPicker by remember { mutableStateOf(false) }

    var brand by remember { mutableStateOf("Samsung") }
    var customBrand by remember { mutableStateOf("") }
    var model by remember { mutableStateOf("") }
    var color by remember { mutableStateOf("") }
    var imei by remember { mutableStateOf("") }
    var lockNote by remember { mutableStateOf("") }
    val selectedConditions = remember { mutableStateListOf<String>() }
    var extraCondition by remember { mutableStateOf("") }
    var frontPhoto by remember { mutableStateOf("") }
    var rearPhoto by remember { mutableStateOf("") }

    var issue by remember { mutableStateOf("") }
    var diagnosis by remember { mutableStateOf("") }
    var techNotes by remember { mutableStateOf("") }
    var estimatedDelivery by remember { mutableStateOf("24 hrs") }
    var priority by remember { mutableStateOf(OrderPriority.NORMAL) }

    var laborText by remember { mutableStateOf("") }
    var partsText by remember { mutableStateOf("") }
    var depositText by remember { mutableStateOf("") }
    var warrantyText by remember { mutableStateOf(defaultWarrantyDays.toString()) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val laborCost = laborText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val partsCost = partsText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val totalCost = laborCost + partsCost
    val deposit = depositText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
    val balanceDue = (totalCost - deposit).coerceAtLeast(0.0)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Nueva orden de ingreso",
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("new_order_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Volver")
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
            // Folio Card
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = if (useCustomFolio) "FOLIO PERSONALIZADO" else "FOLIO AUTOMÁTICO",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f)
                            )
                            Text(
                                text = if (useCustomFolio && customFolioText.isNotBlank()) customFolioText.trim() else autoFolio,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.testTag("new_order_folio_preview")
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Editar",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(Modifier.width(6.dp))
                            Switch(
                                checked = useCustomFolio,
                                onCheckedChange = { enabled ->
                                    useCustomFolio = enabled
                                    if (enabled && customFolioText.isBlank()) {
                                        customFolioText = autoFolio
                                    }
                                },
                                modifier = Modifier.testTag("custom_folio_switch")
                            )
                        }
                    }
                    if (useCustomFolio) {
                        OutlinedTextField(
                            value = customFolioText,
                            onValueChange = { if (it.length <= 32) customFolioText = it },
                            label = { Text("Escribe tu folio (ej. CEL-0105)") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("custom_folio_input")
                        )
                    }
                }
            }

            // Section 1: Customer
            SectionCard("1. Datos del cliente") {
                if (customers.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showCustomerPicker = true }) {
                            Icon(Icons.Rounded.PersonSearch, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Elegir existente")
                        }
                        DropdownMenu(
                            expanded = showCustomerPicker,
                            onDismissRequest = { showCustomerPicker = false }
                        ) {
                            customers.forEach { c ->
                                DropdownMenuItem(
                                    text = { Text("${c.name} · ${c.phone}") },
                                    onClick = {
                                        selectedCustomerId = c.id
                                        customerName = c.name
                                        customerPhone = c.phone
                                        saveCustomerIfNew = false
                                        showCustomerPicker = false
                                    }
                                )
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = customerName,
                    onValueChange = {
                        customerName = it
                        selectedCustomerId = null
                    },
                    label = { Text("Nombre completo *") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("order_customer_name_input")
                )
                OutlinedTextField(
                    value = customerPhone,
                    onValueChange = {
                        customerPhone = it
                        selectedCustomerId = null
                    },
                    label = { Text("Teléfono / WhatsApp *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("order_customer_phone_input")
                )
                if (selectedCustomerId == null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            "Guardar en directorio de clientes",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Switch(
                            checked = saveCustomerIfNew,
                            onCheckedChange = { saveCustomerIfNew = it }
                        )
                    }
                }
            }

            // Section 2: Device
            SectionCard("2. Equipo") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    QUICK_BRANDS.forEach { b ->
                        FilterChip(
                            selected = brand == b,
                            onClick = { brand = b },
                            label = { Text(b) }
                        )
                    }
                }
                if (brand == "Otro") {
                    OutlinedTextField(
                        value = customBrand,
                        onValueChange = { customBrand = it },
                        label = { Text("Especificar marca *") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it },
                    label = { Text("Modelo (ej. Galaxy A54, iPhone 13) *") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("order_model_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = color,
                        onValueChange = { color = it },
                        label = { Text("Color") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = lockNote,
                        onValueChange = { lockNote = it },
                        label = { Text("PIN / Patrón prueba") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = imei,
                    onValueChange = { imei = it },
                    label = { Text("IMEI / N° de serie (opcional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "Estado físico al recibir",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    CONDITION_TAGS.forEach { tag ->
                        val active = selectedConditions.contains(tag)
                        FilterChip(
                            selected = active,
                            onClick = {
                                if (active) selectedConditions.remove(tag) else selectedConditions.add(tag)
                            },
                            label = { Text(tag) }
                        )
                    }
                }
                OutlinedTextField(
                    value = extraCondition,
                    onValueChange = { extraCondition = it },
                    label = { Text("Detalle estético adicional") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Device Front & Rear Photos
            DevicePhotosCard(
                frontPhoto = frontPhoto,
                rearPhoto = rearPhoto,
                isEditable = true,
                onFrontChanged = { frontPhoto = it },
                onRearChanged = { rearPhoto = it },
                title = "3. Fotos del equipo"
            )

            // Section 4: Fault & Diagnosis
            SectionCard("4. Falla y prioridad") {
                OutlinedTextField(
                    value = issue,
                    onValueChange = { issue = it },
                    label = { Text("Falla reportada por el cliente *") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("order_issue_input")
                )
                OutlinedTextField(
                    value = diagnosis,
                    onValueChange = { diagnosis = it },
                    label = { Text("Diagnóstico inicial (opcional)") },
                    minLines = 2,
                    maxLines = 3,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OrderPriority.entries.forEach { p ->
                        FilterChip(
                            selected = priority == p,
                            onClick = { priority = p },
                            label = { Text(p.label) },
                            modifier = Modifier.testTag("order_priority_${p.name}")
                        )
                    }
                }
                Text(
                    "Entrega estimada",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DELIVERY_PRESETS.forEach { preset ->
                        FilterChip(
                            selected = estimatedDelivery == preset,
                            onClick = { estimatedDelivery = preset },
                            label = { Text(preset) }
                        )
                    }
                }
            }

            // Section 5: Cost & Warranty
            SectionCard("5. Presupuesto y garantía") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = laborText,
                        onValueChange = { laborText = it },
                        label = { Text("Mano de obra ($currency)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("order_labor_input")
                    )
                    OutlinedTextField(
                        value = partsText,
                        onValueChange = { partsText = it },
                        label = { Text("Repuestos ($currency)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("order_parts_cost_input")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = depositText,
                        onValueChange = { depositText = it },
                        label = { Text("Adelanto ($currency)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = warrantyText,
                        onValueChange = { warrantyText = it },
                        label = { Text("Garantía (días)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("Total estimado", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                formatMoney(totalCost, currency),
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleLarge
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Saldo pendiente", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                formatMoney(balanceDue, currency),
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = techNotes,
                    onValueChange = { techNotes = it },
                    label = { Text("Notas internas (opcional)") },
                    maxLines = 3,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (validationError != null) {
                Text(
                    text = validationError ?: "",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            Button(
                onClick = {
                    val resolvedBrand = if (brand == "Otro") customBrand.trim() else brand
                    val manualFolio = if (useCustomFolio) customFolioText.trim() else null
                    when {
                        useCustomFolio && manualFolio.isNullOrBlank() -> validationError = "Escribe un folio válido o desactiva editar folio."
                        customerName.isBlank() -> validationError = "Ingresa el nombre del cliente."
                        customerPhone.isBlank() -> validationError = "Ingresa el teléfono del cliente."
                        resolvedBrand.isBlank() -> validationError = "Especifica la marca del celular."
                        model.isBlank() -> validationError = "Ingresa el modelo del equipo."
                        issue.isBlank() -> validationError = "Describe la falla reportada."
                        deposit > totalCost -> validationError = "El adelanto no puede superar el total (${formatMoney(totalCost, currency)})."
                        else -> {
                            validationError = null
                            val conditionCombined = (selectedConditions + listOf(extraCondition.trim()).filter { it.isNotEmpty() })
                                .joinToString(", ")
                            val resolvedWarranty = warrantyText.toLongOrNull() ?: defaultWarrantyDays
                            onSubmit(
                                selectedCustomerId,
                                customerName,
                                customerPhone,
                                resolvedBrand,
                                model,
                                color,
                                imei,
                                lockNote,
                                conditionCombined,
                                issue,
                                diagnosis,
                                techNotes,
                                estimatedDelivery,
                                priority,
                                laborCost,
                                partsCost,
                                deposit,
                                resolvedWarranty,
                                saveCustomerIfNew,
                                manualFolio,
                                frontPhoto,
                                rearPhoto
                            ) { createdId, createdFolio ->
                                createdOrderForShare = RepairOrder(
                                    id = createdId,
                                    folio = createdFolio,
                                    customerId = selectedCustomerId.orEmpty(),
                                    customerName = customerName.trim(),
                                    customerPhone = customerPhone.trim(),
                                    brand = resolvedBrand,
                                    model = model.trim(),
                                    color = color.trim(),
                                    imei = imei.trim(),
                                    physicalCondition = conditionCombined,
                                    issue = issue.trim(),
                                    diagnosis = diagnosis.trim(),
                                    estimatedDelivery = estimatedDelivery,
                                    status = OrderStatus.RECIBIDO.name,
                                    priority = priority.name,
                                    laborCost = laborCost,
                                    partsCost = partsCost,
                                    totalCost = totalCost,
                                    deposit = deposit,
                                    warrantyDays = resolvedWarranty,
                                    frontPhoto = frontPhoto,
                                    rearPhoto = rearPhoto
                                )
                            }
                        }
                    }
                },
                enabled = !isSaving,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("submit_new_order_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(22.dp)
                    )
                } else {
                    Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Registrar orden", style = MaterialTheme.typography.labelLarge)
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }

    val createdOrder = createdOrderForShare
    if (createdOrder != null) {
        val phoneHasPlus = createdOrder.customerPhone.trim().startsWith("+")
        AlertDialog(
            onDismissRequest = {
                createdOrderForShare = null
                onBack()
            },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = WhatsAppGreen,
                    modifier = Modifier.size(36.dp)
                )
            },
            title = {
                Text(
                    "¡Orden registrada!",
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    "FOLIO",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                                )
                                Text(
                                    text = createdOrder.folio,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            IconButton(
                                onClick = { clipboard.setText(AnnotatedString(createdOrder.folio)) },
                                modifier = Modifier.testTag("copy_created_folio_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ContentCopy,
                                    contentDescription = "Copiar folio",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }

                    Text(
                        text = "${createdOrder.customerName} · ${createdOrder.deviceTitle}\nTotal: ${formatMoney(createdOrder.totalCost, currency)} · Saldo: ${formatMoney(createdOrder.balanceDue, currency)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    if (!phoneHasPlus) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Prefijo de país para WhatsApp (${createdOrder.customerPhone})",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                COUNTRY_CODES.forEach { code ->
                                    FilterChip(
                                        selected = selectedCountryCode == code,
                                        onClick = { selectedCountryCode = code },
                                        label = { Text(if (code.isEmpty()) "Ninguno" else code) }
                                    )
                                }
                            }
                        }
                    }

                    Button(
                        onClick = {
                            openWhatsAppWithOrder(
                                context = context,
                                order = createdOrder,
                                profile = profile,
                                countryCode = if (phoneHasPlus) "" else selectedCountryCode
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WhatsAppGreen,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("send_whatsapp_new_order_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Send,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Enviar por WhatsApp")
                    }

                    if (createdOrder.hasPhotos) {
                        OutlinedButton(
                            onClick = { shareOrderPhotosWithReceipt(context, createdOrder, profile, preferWhatsApp = true) },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, WhatsAppGreen),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = WhatsAppGreen),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("send_whatsapp_photos_new_order_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Enviar fotos + recibo por WhatsApp")
                        }
                    }

                    OutlinedButton(
                        onClick = { shareOrderReceipt(context, createdOrder, profile) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Share,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Compartir en otra app")
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val id = createdOrder.id
                        createdOrderForShare = null
                        onOpenCreatedOrder(id)
                    }
                ) { Text("Ver orden") }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        createdOrderForShare = null
                        onBack()
                    }
                ) { Text("Listo") }
            }
        )
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit
) {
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
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
            content()
        }
    }
}
