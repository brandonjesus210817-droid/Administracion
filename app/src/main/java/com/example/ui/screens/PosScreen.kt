package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.PartCategory
import com.example.data.PaymentMethod
import com.example.data.PosSale
import com.example.data.SaleItem
import com.example.data.SparePart
import com.example.data.WorkshopProfile
import com.example.ui.UiState
import com.example.ui.components.ErrorRetryCard
import com.example.ui.components.FolioBadge
import com.example.ui.components.SearchInputField
import com.example.ui.components.formatDateShort
import com.example.ui.components.formatMoney
import com.example.ui.components.openWhatsAppWithSale
import com.example.ui.components.shareSaleReceipt
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.StatusCancelledColor
import com.example.ui.theme.StatusReadyColor
import com.example.ui.theme.WhatsAppGreen
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PosScreen(
    partsState: UiState<List<SparePart>>,
    salesState: UiState<List<PosSale>>,
    profile: WorkshopProfile?,
    isSaving: Boolean,
    initialCategoryFilter: PartCategory? = PartCategory.ACCESORIOS,
    onBack: () -> Unit,
    onCompleteSale: (
        items: List<SaleItem>,
        paymentMethod: PaymentMethod,
        cashReceived: Double?,
        customerName: String,
        customerPhone: String,
        notes: String,
        onSuccess: (PosSale) -> Unit
    ) -> Unit,
    onDeleteSale: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val currency = profile?.currency ?: "$"
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Vender, 1 = Historial

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(initialCategoryFilter) }
    var selectedSubcategory by remember { mutableStateOf<String?>(null) }

    val cartQuantities = remember { mutableStateMapOf<String, Long>() }
    var showCheckoutDialog by remember { mutableStateOf(false) }
    var completedSaleForReceipt by remember { mutableStateOf<PosSale?>(null) }
    var saleToDelete by remember { mutableStateOf<PosSale?>(null) }

    val allParts = (partsState as? UiState.Success)?.data.orEmpty()
    val allSales = (salesState as? UiState.Success)?.data.orEmpty()

    // Collect available subcategories for the active category filter
    val availableSubcategories by remember(allParts, selectedCategory) {
        derivedStateOf {
            val baseParts = if (selectedCategory == null) allParts
            else allParts.filter { it.parsedCategory == selectedCategory }
            val fromStock = baseParts.map { it.subcategory.trim() }.filter { it.isNotEmpty() }.distinct()
            val suggested = selectedCategory?.suggestedSubcategories
                ?: PartCategory.ACCESORIOS.suggestedSubcategories
            (suggested + fromStock).distinctBy { it.lowercase() }
        }
    }

    val filteredProducts by remember(allParts, searchQuery, selectedCategory, selectedSubcategory) {
        derivedStateOf {
            val q = searchQuery.trim().lowercase()
            val sub = selectedSubcategory?.trim()?.lowercase()
            allParts.filter { part ->
                val matchesCat = selectedCategory == null || part.parsedCategory == selectedCategory
                val matchesSub = sub == null || part.subcategory.trim().lowercase() == sub
                val matchesQuery = q.isEmpty() ||
                    part.name.lowercase().contains(q) ||
                    part.subcategory.lowercase().contains(q) ||
                    part.sku.lowercase().contains(q) ||
                    part.compatibleModels.lowercase().contains(q)
                matchesCat && matchesSub && matchesQuery
            }.sortedWith(
                compareByDescending<SparePart> { it.quantity > 0 }
                    .thenBy { it.name.lowercase() }
            )
        }
    }

    val cartItems by remember(allParts, cartQuantities.toMap()) {
        derivedStateOf {
            cartQuantities.entries.mapNotNull { (partId, qty) ->
                if (qty <= 0L) return@mapNotNull null
                val part = allParts.firstOrNull { it.id == partId } ?: return@mapNotNull null
                val capped = qty.coerceAtMost(part.quantity)
                if (capped <= 0L) return@mapNotNull null
                SaleItem(
                    partId = part.id,
                    name = part.name,
                    category = part.category,
                    subcategory = part.subcategory,
                    quantity = capped,
                    unitPrice = part.salePrice,
                    subtotal = part.salePrice * capped
                )
            }
        }
    }

    val cartTotalCount = cartItems.sumOf { it.quantity }
    val cartTotalAmount = cartItems.sumOf { it.subtotal }

    val todayStartMillis = remember {
        Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
    val todaySalesTotal = allSales
        .filter { (it.createdAt?.toDate()?.time ?: 0L) >= todayStartMillis }
        .sumOf { it.totalAmount }
    val allSalesTotal = allSales.sumOf { it.totalAmount }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Punto de venta",
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("pos_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Volver")
                    }
                }
            )
        },
        bottomBar = {
            if (selectedTab == 0 && cartItems.isNotEmpty()) {
                Surface(
                    tonalElevation = 6.dp,
                    shadowElevation = 8.dp,
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        IconButton(
                            onClick = { cartQuantities.clear() },
                            modifier = Modifier.testTag("pos_clear_cart_button")
                        ) {
                            Icon(
                                Icons.Rounded.Close,
                                contentDescription = "Vaciar carrito",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "$cartTotalCount art. en carrito",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = formatMoney(cartTotalAmount, currency),
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Button(
                            onClick = { showCheckoutDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("pos_checkout_button")
                        ) {
                            Icon(Icons.Outlined.ShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Cobrar")
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Vender") },
                    modifier = Modifier.testTag("pos_tab_sell")
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Historial (${allSales.size})") },
                    modifier = Modifier.testTag("pos_tab_history")
                )
            }

            if (selectedTab == 0) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SearchInputField(
                        query = searchQuery,
                        onQueryChange = { searchQuery = it },
                        placeholder = "Buscar SIM, cable, cargador, mica...",
                        testTag = "pos_search_input"
                    )

                    // Category filter row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = {
                                selectedCategory = null
                                selectedSubcategory = null
                            },
                            label = { Text("Todo el stock") }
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

                    // Subcategory filter row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilterChip(
                            selected = selectedSubcategory == null,
                            onClick = { selectedSubcategory = null },
                            label = { Text("Todas las subcat.") }
                        )
                        availableSubcategories.forEach { sub ->
                            FilterChip(
                                selected = selectedSubcategory.equals(sub, ignoreCase = true),
                                onClick = {
                                    selectedSubcategory =
                                        if (selectedSubcategory.equals(sub, ignoreCase = true)) null else sub
                                },
                                label = { Text(sub) }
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
                        if (filteredProducts.isEmpty()) {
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
                                        imageVector = Icons.Outlined.PointOfSale,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(48.dp)
                                    )
                                    Text(
                                        text = "Sin productos en esta subcategoría",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Agrega SIM, cables o accesorios desde Inventario para venderlos aquí.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    TextButton(
                                        onClick = {
                                            selectedCategory = null
                                            selectedSubcategory = null
                                            searchQuery = ""
                                        }
                                    ) {
                                        Text("Ver todo el stock")
                                    }
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 96.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(filteredProducts, key = { it.id }) { part ->
                                    val inCart = cartQuantities[part.id] ?: 0L
                                    PosProductCard(
                                        part = part,
                                        inCart = inCart,
                                        currency = currency,
                                        onAdd = {
                                            if (inCart < part.quantity) {
                                                cartQuantities[part.id] = inCart + 1L
                                            }
                                        },
                                        onRemove = {
                                            if (inCart > 1L) {
                                                cartQuantities[part.id] = inCart - 1L
                                            } else {
                                                cartQuantities.remove(part.id)
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // Historial de ventas
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PosSummaryCard(
                            label = "Ventas de hoy",
                            value = formatMoney(todaySalesTotal, currency),
                            modifier = Modifier.weight(1f)
                        )
                        PosSummaryCard(
                            label = "Total acumulado",
                            value = formatMoney(allSalesTotal, currency),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                when (salesState) {
                    is UiState.Loading -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                    is UiState.Error -> {
                        Box(modifier = Modifier.padding(16.dp)) {
                            ErrorRetryCard(salesState.message)
                        }
                    }
                    is UiState.Success -> {
                        if (allSales.isEmpty()) {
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
                                        imageVector = Icons.Outlined.ReceiptLong,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(48.dp)
                                    )
                                    Text(
                                        text = "Aún no hay ventas registradas",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 32.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(allSales, key = { it.id }) { sale ->
                                    SaleHistoryCard(
                                        sale = sale,
                                        currency = currency,
                                        onWhatsApp = { openWhatsAppWithSale(context, sale, profile) },
                                        onShare = { shareSaleReceipt(context, sale, profile) },
                                        onDelete = { saleToDelete = sale }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCheckoutDialog && cartItems.isNotEmpty()) {
        CheckoutDialog(
            items = cartItems,
            totalAmount = cartTotalAmount,
            currency = currency,
            isSaving = isSaving,
            onDismiss = { showCheckoutDialog = false },
            onConfirm = { method, cashReceived, custName, custPhone, notes ->
                onCompleteSale(cartItems, method, cashReceived, custName, custPhone, notes) { createdSale ->
                    showCheckoutDialog = false
                    cartQuantities.clear()
                    completedSaleForReceipt = createdSale
                }
            }
        )
    }

    val receiptSale = completedSaleForReceipt
    if (receiptSale != null) {
        AlertDialog(
            onDismissRequest = { completedSaleForReceipt = null },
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
                    "¡Venta completada!",
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FolioBadge(receiptSale.folio)
                        Text(
                            text = formatMoney(receiptSale.totalAmount, currency),
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Text(
                        text = "Pago: ${receiptSale.parsedPaymentMethod.label}" +
                            if (receiptSale.changeDue > 0.0) " · Cambio: ${formatMoney(receiptSale.changeDue, currency)}" else "",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Button(
                        onClick = { openWhatsAppWithSale(context, receiptSale, profile) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WhatsAppGreen,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("pos_receipt_whatsapp_button")
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Enviar ticket por WhatsApp")
                    }
                    OutlinedButton(
                        onClick = { shareSaleReceipt(context, receiptSale, profile) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Compartir en otra app")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { completedSaleForReceipt = null }) {
                    Text("Listo")
                }
            }
        )
    }

    val deleteTarget = saleToDelete
    if (deleteTarget != null) {
        AlertDialog(
            onDismissRequest = { saleToDelete = null },
            title = { Text("Eliminar venta ${deleteTarget.folio}") },
            text = { Text("Se borrará del historial. El stock no se restaurará automáticamente.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteSale(deleteTarget.id)
                        saleToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Eliminar") }
            },
            dismissButton = {
                TextButton(onClick = { saleToDelete = null }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun PosProductCard(
    part: SparePart,
    inCart: Long,
    currency: String,
    onAdd: () -> Unit,
    onRemove: () -> Unit
) {
    val outOfStock = part.quantity <= 0L
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (outOfStock) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.surface
        ),
        border = BorderStroke(
            width = if (inCart > 0L) 1.5.dp else 1.dp,
            color = if (inCart > 0L) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pos_product_${part.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = part.categoryBadgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Text(
                    text = part.name,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = formatMoney(part.salePrice, currency),
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = if (outOfStock) "Sin stock" else "Disp: ${part.quantity}",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (outOfStock || part.lowStock) StatusCancelledColor else StatusReadyColor
                    )
                }
            }

            if (inCart > 0L) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onRemove,
                            modifier = Modifier.testTag("pos_minus_${part.id}")
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Quitar uno", modifier = Modifier.size(18.dp))
                        }
                        Text(
                            text = inCart.toString(),
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        IconButton(
                            onClick = onAdd,
                            enabled = inCart < part.quantity,
                            modifier = Modifier.testTag("pos_plus_${part.id}")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Agregar uno", modifier = Modifier.size(18.dp))
                        }
                    }
                }
            } else {
                Button(
                    onClick = onAdd,
                    enabled = !outOfStock,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("pos_add_${part.id}")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Agregar")
                }
            }
        }
    }
}

@Composable
private fun CheckoutDialog(
    items: List<SaleItem>,
    totalAmount: Double,
    currency: String,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (
        paymentMethod: PaymentMethod,
        cashReceived: Double?,
        customerName: String,
        customerPhone: String,
        notes: String
    ) -> Unit
) {
    var paymentMethod by remember { mutableStateOf(PaymentMethod.EFECTIVO) }
    var cashText by remember { mutableStateOf("") }
    var customerName by remember { mutableStateOf("") }
    var customerPhone by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    val cashReceived = cashText.toDoubleOrNull()
    val changeDue = if (paymentMethod == PaymentMethod.EFECTIVO && cashReceived != null && cashReceived >= totalAmount) {
        cashReceived - totalAmount
    } else null

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                "Confirmar cobro",
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items.forEach { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${item.quantity}x ${item.name}",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = formatMoney(item.subtotal, currency),
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                }
                HorizontalDivider()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Total", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
                    Text(
                        formatMoney(totalAmount, currency),
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                Text("Método de pago", style = MaterialTheme.typography.labelMedium)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PaymentMethod.entries.forEach { method ->
                        FilterChip(
                            selected = paymentMethod == method,
                            onClick = { paymentMethod = method },
                            label = { Text(method.label) },
                            modifier = Modifier.testTag("pos_pm_${method.name}")
                        )
                    }
                }

                if (paymentMethod == PaymentMethod.EFECTIVO) {
                    OutlinedTextField(
                        value = cashText,
                        onValueChange = { cashText = it },
                        label = { Text("Efectivo recibido ($currency) · opcional") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (changeDue != null) {
                        Text(
                            text = "Cambio a devolver: ${formatMoney(changeDue, currency)}",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                            color = StatusReadyColor
                        )
                    }
                }

                OutlinedTextField(
                    value = customerName,
                    onValueChange = { customerName = it },
                    label = { Text("Cliente (opcional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = customerPhone,
                    onValueChange = { customerPhone = it },
                    label = { Text("WhatsApp (opcional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notas (opcional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                if (error != null) {
                    Text(error.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (paymentMethod == PaymentMethod.EFECTIVO && cashReceived != null && cashReceived > 0.0 && cashReceived < totalAmount) {
                        error = "El efectivo recibido es menor al total."
                    } else {
                        error = null
                        onConfirm(paymentMethod, cashReceived, customerName, customerPhone, notes)
                    }
                },
                enabled = !isSaving,
                modifier = Modifier.testTag("pos_confirm_sale_button")
            ) {
                Text("Registrar venta")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}

@Composable
private fun PosSummaryCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SaleHistoryCard(
    sale: PosSale,
    currency: String,
    onWhatsApp: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FolioBadge(sale.folio)
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = sale.parsedPaymentMethod.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = formatMoney(sale.totalAmount, currency),
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Text(
                text = formatDateShort(sale.createdAt) + if (sale.customerName.isNotBlank()) " · ${sale.customerName}" else "",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = sale.items.joinToString(" · ") { "${it.quantity}x ${it.name}" },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onWhatsApp) {
                    Icon(
                        Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Enviar ticket por WhatsApp",
                        tint = WhatsAppGreen,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(onClick = onShare) {
                    Icon(
                        Icons.Outlined.Share,
                        contentDescription = "Compartir ticket",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Outlined.DeleteOutline,
                        contentDescription = "Eliminar venta",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}
