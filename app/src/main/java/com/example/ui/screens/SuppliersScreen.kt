package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Sell
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.SparePart
import com.example.data.Supplier
import com.example.ui.UiState
import com.example.ui.components.ErrorRetryCard
import com.example.ui.components.SearchInputField
import com.example.ui.components.buildWhatsAppPhoneDigits
import com.example.ui.components.dialPhone
import com.example.ui.components.formatMoney
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.StatusCancelledColor
import com.example.ui.theme.StatusReadyColor
import com.example.ui.theme.StatusRepairingBg
import com.example.ui.theme.StatusRepairingColor

private const val FILTER_ALL = "__ALL__"
private const val FILTER_UNASSIGNED = "__UNASSIGNED__"

private val SPECIALTY_SUGGESTIONS = listOf(
    "Pantallas",
    "Baterías",
    "Accesorios",
    "SIM / Recargas",
    "Refacciones",
    "Herramientas"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SuppliersScreen(
    suppliersState: UiState<List<Supplier>>,
    partsState: UiState<List<SparePart>>,
    currency: String,
    isSaving: Boolean,
    onBack: () -> Unit,
    onSaveSupplier: (
        supplierId: String?,
        name: String,
        contactName: String,
        phone: String,
        email: String,
        specialty: String,
        notes: String,
        onDone: () -> Unit
    ) -> Unit,
    onDeleteSupplier: (String) -> Unit,
    onUpdatePartPricing: (
        partId: String,
        supplier: String,
        costPrice: Double,
        salePrice: Double,
        onDone: () -> Unit
    ) -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var supplierSearch by remember { mutableStateOf("") }
    var pricingSearch by remember { mutableStateOf("") }
    var selectedSupplierFilter by remember { mutableStateOf(FILTER_ALL) }

    var editingSupplier by remember { mutableStateOf<Supplier?>(null) }
    var showSupplierEditor by remember { mutableStateOf(false) }
    var supplierToDelete by remember { mutableStateOf<Supplier?>(null) }
    var partToPrice by remember { mutableStateOf<SparePart?>(null) }

    val suppliers = (suppliersState as? UiState.Success)?.data.orEmpty()
    val parts = (partsState as? UiState.Success)?.data.orEmpty()

    val linkedCountBySupplier by remember(suppliers, parts) {
        derivedStateOf {
            parts.groupBy { it.supplier.trim().lowercase() }
                .mapValues { it.value.size }
        }
    }

    val filteredSuppliers by remember(suppliers, supplierSearch) {
        derivedStateOf {
            val q = supplierSearch.trim().lowercase()
            if (q.isEmpty()) suppliers
            else suppliers.filter { s ->
                s.name.lowercase().contains(q) ||
                    s.contactName.lowercase().contains(q) ||
                    s.specialty.lowercase().contains(q) ||
                    s.phone.lowercase().contains(q)
            }
        }
    }

    val allSupplierNames by remember(suppliers, parts) {
        derivedStateOf {
            val saved = suppliers.map { it.name.trim() }.filter { it.isNotEmpty() }
            val fromParts = parts.map { it.supplier.trim() }.filter { it.isNotEmpty() }
            (saved + fromParts).distinctBy { it.lowercase() }
        }
    }

    val filteredParts by remember(parts, pricingSearch, selectedSupplierFilter) {
        derivedStateOf {
            val q = pricingSearch.trim().lowercase()
            parts.filter { p ->
                val partSupplier = p.supplier.trim()
                val matchesSupplier = when (selectedSupplierFilter) {
                    FILTER_ALL -> true
                    FILTER_UNASSIGNED -> partSupplier.isEmpty()
                    else -> partSupplier.equals(selectedSupplierFilter, ignoreCase = true)
                }
                val matchesQuery = q.isEmpty() ||
                    p.name.lowercase().contains(q) ||
                    p.supplier.lowercase().contains(q) ||
                    p.subcategory.lowercase().contains(q) ||
                    p.sku.lowercase().contains(q)
                matchesSupplier && matchesQuery
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopAppBar(
            title = {
                Text(
                    text = "Proveedores y precios",
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold
                )
            },
            navigationIcon = {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("suppliers_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Volver"
                    )
                }
            },
            actions = {
                if (selectedTab == 0) {
                    IconButton(
                        onClick = {
                            editingSupplier = null
                            showSupplierEditor = true
                        },
                        modifier = Modifier.testTag("add_supplier_top_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Nuevo proveedor"
                        )
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background
            )
        )

        PrimaryTabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text("Proveedores (${suppliers.size})", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                icon = { Icon(Icons.Outlined.LocalShipping, contentDescription = null, modifier = Modifier.size(18.dp)) },
                modifier = Modifier.testTag("suppliers_tab_directory")
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text("Costos y precios (${parts.size})", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                icon = { Icon(Icons.Outlined.Sell, contentDescription = null, modifier = Modifier.size(18.dp)) },
                modifier = Modifier.testTag("suppliers_tab_pricing")
            )
        }

        if (selectedTab == 0) {
            SuppliersDirectoryTab(
                suppliersState = suppliersState,
                filteredSuppliers = filteredSuppliers,
                totalSuppliers = suppliers.size,
                totalLinkedParts = parts.count { it.supplier.isNotBlank() },
                linkedCountBySupplier = linkedCountBySupplier,
                searchQuery = supplierSearch,
                onSearchChange = { supplierSearch = it },
                onAddSupplier = {
                    editingSupplier = null
                    showSupplierEditor = true
                },
                onEditSupplier = {
                    editingSupplier = it
                    showSupplierEditor = true
                },
                onDeleteSupplier = { supplierToDelete = it },
                onCallSupplier = { dialPhone(context, it.phone) },
                onWhatsAppSupplier = { openWhatsAppSupplier(context, it) },
                onViewSupplierParts = { supplier ->
                    selectedSupplierFilter = supplier.name.trim()
                    pricingSearch = ""
                    selectedTab = 1
                }
            )
        } else {
            PricingCatalogTab(
                partsState = partsState,
                filteredParts = filteredParts,
                supplierNames = allSupplierNames,
                selectedSupplierFilter = selectedSupplierFilter,
                onSelectSupplierFilter = { selectedSupplierFilter = it },
                searchQuery = pricingSearch,
                onSearchChange = { pricingSearch = it },
                currency = currency,
                onEditPricing = { partToPrice = it }
            )
        }
    }

    if (showSupplierEditor) {
        SupplierEditorDialog(
            supplier = editingSupplier,
            isSaving = isSaving,
            onDismiss = {
                showSupplierEditor = false
                editingSupplier = null
            },
            onSave = { name, contact, phone, email, specialty, notes ->
                onSaveSupplier(
                    editingSupplier?.id,
                    name,
                    contact,
                    phone,
                    email,
                    specialty,
                    notes
                ) {
                    showSupplierEditor = false
                    editingSupplier = null
                }
            }
        )
    }

    val deleteTarget = supplierToDelete
    if (deleteTarget != null) {
        AlertDialog(
            onDismissRequest = { supplierToDelete = null },
            title = { Text("Eliminar proveedor") },
            text = {
                Text("¿Eliminar a \"${deleteTarget.name}\"? Los productos seguirán conservando su historial en el inventario.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteSupplier(deleteTarget.id)
                        if (selectedSupplierFilter.equals(deleteTarget.name.trim(), ignoreCase = true)) {
                            selectedSupplierFilter = FILTER_ALL
                        }
                        supplierToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { supplierToDelete = null }) { Text("Cancelar") }
            }
        )
    }

    val pricingTarget = partToPrice
    if (pricingTarget != null) {
        PricingEditorDialog(
            part = pricingTarget,
            supplierSuggestions = allSupplierNames,
            currency = currency,
            isSaving = isSaving,
            onDismiss = { partToPrice = null },
            onSave = { supplier, cost, sale ->
                onUpdatePartPricing(pricingTarget.id, supplier, cost, sale) {
                    partToPrice = null
                }
            }
        )
    }
}

@Composable
private fun SuppliersDirectoryTab(
    suppliersState: UiState<List<Supplier>>,
    filteredSuppliers: List<Supplier>,
    totalSuppliers: Int,
    totalLinkedParts: Int,
    linkedCountBySupplier: Map<String, Int>,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    onAddSupplier: () -> Unit,
    onEditSupplier: (Supplier) -> Unit,
    onDeleteSupplier: (Supplier) -> Unit,
    onCallSupplier: (Supplier) -> Unit,
    onWhatsAppSupplier: (Supplier) -> Unit,
    onViewSupplierParts: (Supplier) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SummaryMetricCard(
                    label = "Proveedores",
                    value = "$totalSuppliers",
                    modifier = Modifier.weight(1f)
                )
                SummaryMetricCard(
                    label = "Prod. vinculados",
                    value = "$totalLinkedParts",
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SearchInputField(
                    query = searchQuery,
                    onQueryChange = onSearchChange,
                    placeholder = "Buscar proveedor, especialidad...",
                    testTag = "suppliers_search_input",
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = onAddSupplier,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    modifier = Modifier
                        .height(52.dp)
                        .testTag("new_supplier_button")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Nuevo")
                }
            }
        }

        when (suppliersState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                Box(modifier = Modifier.padding(16.dp)) {
                    ErrorRetryCard(suppliersState.message)
                }
            }
            is UiState.Success -> {
                if (filteredSuppliers.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.LocalShipping,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                text = if (totalSuppliers == 0) "Aún no tienes proveedores" else "Sin resultados",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Registra tus distribuidores para vincular costos y precios al cliente.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = onAddSupplier,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Agregar proveedor")
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 32.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filteredSuppliers, key = { it.id }) { supplier ->
                            val linkedCount = linkedCountBySupplier[supplier.name.trim().lowercase()] ?: 0
                            SupplierCard(
                                supplier = supplier,
                                linkedPartsCount = linkedCount,
                                onEdit = { onEditSupplier(supplier) },
                                onDelete = { onDeleteSupplier(supplier) },
                                onCall = { onCallSupplier(supplier) },
                                onWhatsApp = { onWhatsAppSupplier(supplier) },
                                onViewParts = { onViewSupplierParts(supplier) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PricingCatalogTab(
    partsState: UiState<List<SparePart>>,
    filteredParts: List<SparePart>,
    supplierNames: List<String>,
    selectedSupplierFilter: String,
    onSelectSupplierFilter: (String) -> Unit,
    searchQuery: String,
    onSearchChange: (String) -> Unit,
    currency: String,
    onEditPricing: (SparePart) -> Unit
) {
    val totalCostValue = filteredParts.sumOf { it.costPrice * it.quantity }
    val totalSaleValue = filteredParts.sumOf { it.salePrice * it.quantity }
    val totalProfitValue = (totalSaleValue - totalCostValue)

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SummaryMetricCard(
                    label = "Costo stock",
                    value = formatMoney(totalCostValue, currency),
                    modifier = Modifier.weight(1f)
                )
                SummaryMetricCard(
                    label = "Venta est.",
                    value = formatMoney(totalSaleValue, currency),
                    modifier = Modifier.weight(1f)
                )
                SummaryMetricCard(
                    label = "Ganancia",
                    value = formatMoney(totalProfitValue, currency),
                    highlightPositive = totalProfitValue > 0.0,
                    highlightError = totalProfitValue < 0.0,
                    modifier = Modifier.weight(1f)
                )
            }

            SearchInputField(
                query = searchQuery,
                onQueryChange = onSearchChange,
                placeholder = "Buscar producto, proveedor o SKU...",
                testTag = "pricing_search_input"
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedSupplierFilter == FILTER_ALL,
                    onClick = { onSelectSupplierFilter(FILTER_ALL) },
                    label = { Text("Todos") }
                )
                supplierNames.forEach { supName ->
                    FilterChip(
                        selected = selectedSupplierFilter.equals(supName, ignoreCase = true),
                        onClick = {
                            onSelectSupplierFilter(
                                if (selectedSupplierFilter.equals(supName, ignoreCase = true)) FILTER_ALL else supName
                            )
                        },
                        label = { Text(supName) }
                    )
                }
                FilterChip(
                    selected = selectedSupplierFilter == FILTER_UNASSIGNED,
                    onClick = {
                        onSelectSupplierFilter(
                            if (selectedSupplierFilter == FILTER_UNASSIGNED) FILTER_ALL else FILTER_UNASSIGNED
                        )
                    },
                    label = { Text("Sin proveedor") }
                )
            }
        }

        when (partsState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                Box(modifier = Modifier.padding(16.dp)) {
                    ErrorRetryCard(partsState.message)
                }
            }
            is UiState.Success -> {
                if (filteredParts.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Inventory2,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                text = "Sin productos para este filtro",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Agrega productos desde Inventario o limpia el filtro.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 32.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filteredParts, key = { it.id }) { part ->
                            PricingProductCard(
                                part = part,
                                currency = currency,
                                onEditPricing = { onEditPricing(part) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryMetricCard(
    label: String,
    value: String,
    highlightPositive: Boolean = false,
    highlightError: Boolean = false,
    modifier: Modifier = Modifier
) {
    val valueColor = when {
        highlightError -> StatusCancelledColor
        highlightPositive -> StatusReadyColor
        else -> MaterialTheme.colorScheme.onSurface
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleSmall,
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SupplierCard(
    supplier: Supplier,
    linkedPartsCount: Int,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onCall: () -> Unit,
    onWhatsApp: () -> Unit,
    onViewParts: () -> Unit
) {
    val initials = supplier.name
        .trim()
        .split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercaseChar().toString() }
        .ifEmpty { "PR" }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit)
            .testTag("supplier_card_${supplier.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = initials,
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = supplier.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (supplier.specialty.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = StatusRepairingBg
                            ) {
                                Text(
                                    text = supplier.specialty,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StatusRepairingColor,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = "$linkedPartsCount prod.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Outlined.DeleteOutline,
                        contentDescription = "Eliminar proveedor",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            if (supplier.contactName.isNotBlank() || supplier.phone.isNotBlank() || supplier.email.isNotBlank()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (supplier.contactName.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Outlined.Person, contentDescription = null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(supplier.contactName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (supplier.phone.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Outlined.Phone, contentDescription = null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(supplier.phone, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (supplier.email.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Outlined.Email, contentDescription = null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(supplier.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            if (supplier.notes.isNotBlank()) {
                Text(
                    text = supplier.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onCall,
                    enabled = supplier.phone.isNotBlank(),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Outlined.Phone, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Llamar", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = onWhatsApp,
                    enabled = supplier.phone.isNotBlank(),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Icon(Icons.Outlined.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("WhatsApp", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Button(
                    onClick = onViewParts,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("Ver costos", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
private fun PricingProductCard(
    part: SparePart,
    currency: String,
    onEditPricing: () -> Unit
) {
    val rawProfit = part.salePrice - part.costPrice
    val profitColor = when {
        rawProfit < 0.0 -> StatusCancelledColor
        rawProfit > 0.0 -> StatusReadyColor
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEditPricing)
            .testTag("pricing_card_${part.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = part.categoryBadgeText,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = "Stock: ${part.quantity}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = part.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LocalShipping,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = part.supplier.ifBlank { "Sin proveedor asignado" },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (part.supplier.isNotBlank()) MaterialTheme.colorScheme.onSurfaceVariant
                            else StatusCancelledColor
                        )
                    }
                }
                IconButton(onClick = onEditPricing) {
                    Icon(
                        Icons.Outlined.Edit,
                        contentDescription = "Editar precios",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Costo producto",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = formatMoney(part.costPrice, currency),
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Precio cliente",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = formatMoney(part.salePrice, currency),
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                        Text(
                            text = "Ganancia",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val percentText = if (part.costPrice > 0.0) " (${part.marginPercent}%)" else ""
                        Text(
                            text = "${formatMoney(rawProfit, currency)}$percentText",
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleSmall,
                            color = profitColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SupplierEditorDialog(
    supplier: Supplier?,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        contactName: String,
        phone: String,
        email: String,
        specialty: String,
        notes: String
    ) -> Unit
) {
    var name by remember { mutableStateOf(supplier?.name.orEmpty()) }
    var contactName by remember { mutableStateOf(supplier?.contactName.orEmpty()) }
    var phone by remember { mutableStateOf(supplier?.phone.orEmpty()) }
    var email by remember { mutableStateOf(supplier?.email.orEmpty()) }
    var specialty by remember { mutableStateOf(supplier?.specialty.orEmpty()) }
    var notes by remember { mutableStateOf(supplier?.notes.orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (supplier == null) "Nuevo proveedor" else "Editar proveedor",
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 100) name = it },
                    label = { Text("Nombre del proveedor *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("supplier_name_input")
                )
                OutlinedTextField(
                    value = contactName,
                    onValueChange = { if (it.length <= 100) contactName = it },
                    label = { Text("Persona de contacto") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { if (it.length <= 32) phone = it },
                    label = { Text("Teléfono / WhatsApp") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { if (it.length <= 120) email = it },
                    label = { Text("Correo electrónico") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "Especialidad",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SPECIALTY_SUGGESTIONS.forEach { sug ->
                        FilterChip(
                            selected = specialty.equals(sug, ignoreCase = true),
                            onClick = { specialty = if (specialty.equals(sug, ignoreCase = true)) "" else sug },
                            label = { Text(sug) }
                        )
                    }
                }
                OutlinedTextField(
                    value = specialty,
                    onValueChange = { if (it.length <= 80) specialty = it },
                    label = { Text("Otra especialidad (opcional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { if (it.length <= 300) notes = it },
                    label = { Text("Notas / condiciones de compra") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Text(
                        error ?: "",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank()) {
                        error = "El nombre del proveedor es obligatorio."
                    } else {
                        error = null
                        onSave(
                            name.trim(),
                            contactName.trim(),
                            phone.trim(),
                            email.trim(),
                            specialty.trim(),
                            notes.trim()
                        )
                    }
                },
                enabled = !isSaving,
                modifier = Modifier.testTag("save_supplier_button")
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun PricingEditorDialog(
    part: SparePart,
    supplierSuggestions: List<String>,
    currency: String,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (supplier: String, costPrice: Double, salePrice: Double) -> Unit
) {
    var supplier by remember { mutableStateOf(part.supplier) }
    var costText by remember { mutableStateOf(if (part.costPrice > 0.0) part.costPrice.toString() else "") }
    var saleText by remember { mutableStateOf(if (part.salePrice > 0.0) part.salePrice.toString() else "") }
    var error by remember { mutableStateOf<String?>(null) }

    val parsedCost = costText.replace(",", ".").toDoubleOrNull() ?: 0.0
    val parsedSale = saleText.replace(",", ".").toDoubleOrNull() ?: 0.0
    val profit = parsedSale - parsedCost
    val marginPct = if (parsedCost > 0.0) ((profit / parsedCost) * 100.0).toInt() else 0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    text = "Costos y precios",
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = part.name,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (supplierSuggestions.isNotEmpty()) {
                    Text(
                        "Seleccionar proveedor",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        supplierSuggestions.forEach { sup ->
                            FilterChip(
                                selected = supplier.trim().equals(sup, ignoreCase = true),
                                onClick = {
                                    supplier = if (supplier.trim().equals(sup, ignoreCase = true)) "" else sup
                                },
                                label = { Text(sup) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = supplier,
                    onValueChange = { if (it.length <= 100) supplier = it },
                    label = { Text("Proveedor") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = costText,
                        onValueChange = { costText = it },
                        label = { Text("Costo producto ($currency)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pricing_cost_input")
                    )
                    OutlinedTextField(
                        value = saleText,
                        onValueChange = { saleText = it },
                        label = { Text("Precio al cliente ($currency)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pricing_sale_input")
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Ganancia estimada",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val pctSuffix = if (parsedCost > 0.0) " ($marginPct%)" else ""
                        Text(
                            text = "${formatMoney(profit, currency)}$pctSuffix",
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = when {
                                profit < 0.0 -> StatusCancelledColor
                                profit > 0.0 -> StatusReadyColor
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                }
                if (error != null) {
                    Text(
                        error ?: "",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (parsedCost < 0.0 || parsedSale < 0.0) {
                        error = "Los precios no pueden ser negativos."
                    } else {
                        error = null
                        onSave(supplier.trim(), parsedCost, parsedSale)
                    }
                },
                enabled = !isSaving,
                modifier = Modifier.testTag("save_pricing_button")
            ) {
                Text("Actualizar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

private fun openWhatsAppSupplier(context: Context, supplier: Supplier) {
    val digits = buildWhatsAppPhoneDigits(supplier.phone)
    if (digits.isEmpty()) return
    val greeting = Uri.encode("Hola ${supplier.contactName.ifBlank { supplier.name }}, te escribo de nuestro taller para consultar disponibilidad y precios.")
    val uri = Uri.parse("https://api.whatsapp.com/send?phone=$digits&text=$greeting")
    for (pkg in listOf("com.whatsapp", "com.whatsapp.w4b")) {
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            setPackage(pkg)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(intent) }.isSuccess) return
    }
    val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$digits?text=$greeting")).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(webIntent) }
}
