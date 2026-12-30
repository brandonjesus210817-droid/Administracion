package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.PartCategory
import com.example.data.SparePart
import com.example.data.Supplier
import com.example.ui.UiState
import com.example.ui.components.ErrorRetryCard
import com.example.ui.components.SearchInputField
import com.example.ui.components.formatMoney
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.StatusCancelledBg
import com.example.ui.theme.StatusCancelledColor
import com.example.ui.theme.StatusReadyColor

@Composable
fun InventoryScreen(
    partsState: UiState<List<SparePart>>,
    showOnlyLowStock: Boolean,
    currency: String,
    isSaving: Boolean,
    onToggleLowStock: (Boolean) -> Unit,
    onAdjustStock: (SparePart, Long) -> Unit,
    onSavePart: (
        partId: String?,
        name: String,
        category: PartCategory,
        subcategory: String,
        sku: String,
        compatibleModels: String,
        supplier: String,
        location: String,
        quantity: Long,
        minStock: Long,
        costPrice: Double,
        salePrice: Double,
        onDone: () -> Unit
    ) -> Unit,
    onDeletePart: (String) -> Unit,
    onOpenPos: (PartCategory?) -> Unit = {},
    suppliers: List<Supplier> = emptyList(),
    onOpenSuppliers: () -> Unit = {},
    openEditorTrigger: Int = 0
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<PartCategory?>(null) }
    var selectedSubcategory by remember { mutableStateOf<String?>(null) }
    var editingPart by remember { mutableStateOf<SparePart?>(null) }
    var showEditor by remember(openEditorTrigger) { mutableStateOf(openEditorTrigger > 0) }
    var partToDelete by remember { mutableStateOf<SparePart?>(null) }

    val allParts = (partsState as? UiState.Success)?.data.orEmpty()
    val totalUnits = allParts.sumOf { it.quantity }
    val lowStockCount = allParts.count { it.lowStock }
    val inventoryValue = allParts.sumOf { it.costPrice * it.quantity }

    val availableSubcategories by remember(allParts, selectedCategory) {
        derivedStateOf {
            val baseParts = if (selectedCategory == null) allParts
            else allParts.filter { it.parsedCategory == selectedCategory }
            val existing = baseParts.map { it.subcategory.trim() }.filter { it.isNotEmpty() }.distinct()
            val suggested = selectedCategory?.suggestedSubcategories
                ?: PartCategory.ACCESORIOS.suggestedSubcategories
            (suggested + existing).distinctBy { it.lowercase() }
        }
    }

    val filteredParts by remember(allParts, searchQuery, selectedCategory, selectedSubcategory, showOnlyLowStock) {
        derivedStateOf {
            val q = searchQuery.trim().lowercase()
            val sub = selectedSubcategory?.trim()?.lowercase()
            allParts.filter { part ->
                val matchesCat = selectedCategory == null || part.parsedCategory == selectedCategory
                val matchesSub = sub == null || part.subcategory.trim().lowercase() == sub
                val matchesLow = !showOnlyLowStock || part.lowStock
                val matchesQuery = q.isEmpty() ||
                    part.name.lowercase().contains(q) ||
                    part.subcategory.lowercase().contains(q) ||
                    part.sku.lowercase().contains(q) ||
                    part.compatibleModels.lowercase().contains(q) ||
                    part.supplier.lowercase().contains(q)
                matchesCat && matchesSub && matchesLow && matchesQuery
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Inventario",
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "${allParts.size} ref. · $totalUnits uds.",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Quick action row: Proveedores y precios + Punto de venta
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenSuppliers,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("inventory_open_suppliers_button")
                ) {
                    Icon(Icons.Outlined.LocalShipping, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Proveedores", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Button(
                    onClick = { onOpenPos(selectedCategory) },
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("inventory_open_pos_button")
                ) {
                    Icon(Icons.Outlined.PointOfSale, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Punto de venta", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }

            // Summary strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                InventoryStatPill(
                    label = "Valor costo",
                    value = formatMoney(inventoryValue, currency),
                    modifier = Modifier.weight(1f)
                )
                InventoryStatPill(
                    label = "Stock bajo",
                    value = "$lowStockCount alertas",
                    highlightError = lowStockCount > 0,
                    modifier = Modifier.weight(1f)
                )
            }

            SearchInputField(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = "Buscar SIM, cable, pantalla, SKU...",
                testTag = "inventory_search_input"
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = showOnlyLowStock,
                    onClick = { onToggleLowStock(!showOnlyLowStock) },
                    label = { Text("Stock bajo ($lowStockCount)") },
                    leadingIcon = if (lowStockCount > 0) {
                        {
                            Icon(
                                Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    } else null,
                    modifier = Modifier.testTag("filter_low_stock_chip")
                )
                FilterChip(
                    selected = selectedCategory == null,
                    onClick = {
                        selectedCategory = null
                        selectedSubcategory = null
                    },
                    label = { Text("Todos") }
                )
                PartCategory.entries.forEach { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = {
                            selectedCategory = if (selectedCategory == cat) null else cat
                            selectedSubcategory = null
                        },
                        label = { Text(cat.label) }
                    )
                }
            }

            // Subcategories strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = selectedSubcategory == null,
                    onClick = { selectedSubcategory = null },
                    label = { Text("Todas subcat.") }
                )
                availableSubcategories.forEach { sub ->
                    FilterChip(
                        selected = selectedSubcategory.equals(sub, ignoreCase = true),
                        onClick = {
                            selectedSubcategory =
                                if (selectedSubcategory.equals(sub, ignoreCase = true)) null else sub
                        },
                        label = { Text(sub) },
                        modifier = Modifier.testTag("filter_subcat_${sub.lowercase().replace(" ", "_")}")
                    )
                }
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
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Inventory2,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                text = if (allParts.isEmpty()) "Tu inventario está vacío" else "Sin repuestos que coincidan",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Button(
                                onClick = {
                                    editingPart = null
                                    showEditor = true
                                },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Agregar repuesto")
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 100.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filteredParts, key = { it.id }) { part ->
                            SparePartCard(
                                part = part,
                                currency = currency,
                                onDecrement = { onAdjustStock(part, -1L) },
                                onIncrement = { onAdjustStock(part, 1L) },
                                onEdit = {
                                    editingPart = part
                                    showEditor = true
                                },
                                onDelete = { partToDelete = part }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        PartEditorDialog(
            part = editingPart,
            suppliers = suppliers,
            currency = currency,
            isSaving = isSaving,
            onDismiss = {
                showEditor = false
                editingPart = null
            },
            onSave = { name, cat, subcat, sku, compat, supplier, loc, qty, min, cost, sale ->
                onSavePart(editingPart?.id, name, cat, subcat, sku, compat, supplier, loc, qty, min, cost, sale) {
                    showEditor = false
                    editingPart = null
                }
            }
        )
    }

    val deleteTarget = partToDelete
    if (deleteTarget != null) {
        AlertDialog(
            onDismissRequest = { partToDelete = null },
            title = { Text("Eliminar repuesto") },
            text = { Text("¿Eliminar \"${deleteTarget.name}\" del inventario?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeletePart(deleteTarget.id)
                        partToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { partToDelete = null }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun InventoryStatPill(
    label: String,
    value: String,
    highlightError: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (highlightError) StatusCancelledBg else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (highlightError) StatusCancelledColor else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium,
                color = if (highlightError) StatusCancelledColor else MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SparePartCard(
    part: SparePart,
    currency: String,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (part.lowStock) 1.5.dp else 1.dp,
            color = if (part.lowStock) StatusCancelledColor.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit)
            .testTag("part_card_${part.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                        if (part.sku.isNotBlank()) {
                            Text(
                                text = part.sku,
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (part.lowStock) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = StatusCancelledBg
                            ) {
                                Text(
                                    text = "BAJO",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = StatusCancelledColor,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = part.name,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (part.compatibleModels.isNotBlank()) {
                        Text(
                            text = part.compatibleModels,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Outlined.DeleteOutline,
                        contentDescription = "Eliminar repuesto",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Cliente ${formatMoney(part.salePrice, currency)}",
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val marginPct = if (part.costPrice > 0.0) " (${part.marginPercent}%)" else ""
                    Text(
                        text = "Costo ${formatMoney(part.costPrice, currency)} · Ganancia ${formatMoney(part.unitMargin, currency)}$marginPct",
                        style = MaterialTheme.typography.bodySmall,
                        color = StatusReadyColor
                    )
                    if (part.supplier.isNotBlank()) {
                        Text(
                            text = "Proveedor: ${part.supplier}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Inline stock stepper with full 48.dp touch targets on IconButtons
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onDecrement,
                            enabled = part.quantity > 0,
                            modifier = Modifier.testTag("part_minus_${part.id}")
                        ) {
                            Icon(
                                Icons.Rounded.Remove,
                                contentDescription = "Reducir stock",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = part.quantity.toString(),
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (part.lowStock) StatusCancelledColor else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                        IconButton(
                            onClick = onIncrement,
                            modifier = Modifier.testTag("part_plus_${part.id}")
                        ) {
                            Icon(
                                Icons.Rounded.Add,
                                contentDescription = "Aumentar stock",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PartEditorDialog(
    part: SparePart?,
    suppliers: List<Supplier>,
    currency: String,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        category: PartCategory,
        subcategory: String,
        sku: String,
        compatibleModels: String,
        supplier: String,
        location: String,
        quantity: Long,
        minStock: Long,
        costPrice: Double,
        salePrice: Double
    ) -> Unit
) {
    var name by remember { mutableStateOf(part?.name.orEmpty()) }
    var category by remember { mutableStateOf(part?.parsedCategory ?: PartCategory.ACCESORIOS) }
    var subcategory by remember { mutableStateOf(part?.subcategory.orEmpty()) }
    var sku by remember { mutableStateOf(part?.sku.orEmpty()) }
    var compatible by remember { mutableStateOf(part?.compatibleModels.orEmpty()) }
    var supplier by remember { mutableStateOf(part?.supplier.orEmpty()) }
    var location by remember { mutableStateOf(part?.location.orEmpty()) }
    var qtyText by remember { mutableStateOf((part?.quantity ?: 1L).toString()) }
    var minText by remember { mutableStateOf((part?.minStock ?: 2L).toString()) }
    var costText by remember { mutableStateOf(part?.costPrice?.toString().orEmpty()) }
    var saleText by remember { mutableStateOf(part?.salePrice?.toString().orEmpty()) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (part == null) "Nuevo producto" else "Editar producto",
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
                    onValueChange = { name = it },
                    label = { Text("Nombre *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Categoría", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PartCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = {
                                if (category != cat) {
                                    category = cat
                                    if (subcategory !in cat.suggestedSubcategories) {
                                        subcategory = ""
                                    }
                                }
                            },
                            label = { Text(cat.label) }
                        )
                    }
                }
                Text("Subcategoría", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    category.suggestedSubcategories.forEach { sub ->
                        FilterChip(
                            selected = subcategory.equals(sub, ignoreCase = true),
                            onClick = { subcategory = if (subcategory.equals(sub, ignoreCase = true)) "" else sub },
                            label = { Text(sub) }
                        )
                    }
                }
                OutlinedTextField(
                    value = subcategory,
                    onValueChange = { if (it.length <= 60) subcategory = it },
                    label = { Text("Subcategoría personalizada (opcional)") },
                    placeholder = { Text("Ej. SIM, Cables, Cargadores...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = qtyText,
                        onValueChange = { qtyText = it },
                        label = { Text("Stock") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = minText,
                        onValueChange = { minText = it },
                        label = { Text("Mínimo") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = costText,
                        onValueChange = { costText = it },
                        label = { Text("Costo producto ($currency)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = saleText,
                        onValueChange = { saleText = it },
                        label = { Text("Precio al cliente ($currency)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                val parsedCost = costText.replace(",", ".").toDoubleOrNull() ?: 0.0
                val parsedSale = saleText.replace(",", ".").toDoubleOrNull() ?: 0.0
                if (parsedCost > 0.0 || parsedSale > 0.0) {
                    val profit = parsedSale - parsedCost
                    val pct = if (parsedCost > 0.0) " (${((profit / parsedCost) * 100.0).toInt()}%)" else ""
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "Ganancia estimada",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                "${formatMoney(profit, currency)}$pct",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (profit < 0.0) StatusCancelledColor else StatusReadyColor
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = compatible,
                    onValueChange = { compatible = it },
                    label = { Text("Modelos compatibles") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = sku,
                        onValueChange = { sku = it },
                        label = { Text("SKU") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = location,
                        onValueChange = { location = it },
                        label = { Text("Ubicación") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (suppliers.isNotEmpty()) {
                    Text(
                        "Proveedores guardados",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        suppliers.forEach { sup ->
                            FilterChip(
                                selected = supplier.trim().equals(sup.name.trim(), ignoreCase = true),
                                onClick = {
                                    supplier = if (supplier.trim().equals(sup.name.trim(), ignoreCase = true)) "" else sup.name
                                },
                                label = { Text(sup.name) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = supplier,
                    onValueChange = { supplier = it },
                    label = { Text("Proveedor") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Text(error ?: "", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank()) {
                        error = "El nombre es obligatorio."
                    } else {
                        error = null
                        onSave(
                            name,
                            category,
                            subcategory,
                            sku,
                            compatible,
                            supplier,
                            location,
                            qtyText.toLongOrNull() ?: 0L,
                            minText.toLongOrNull() ?: 2L,
                            costText.replace(",", ".").toDoubleOrNull() ?: 0.0,
                            saleText.replace(",", ".").toDoubleOrNull() ?: 0.0
                        )
                    }
                },
                enabled = !isSaving
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
