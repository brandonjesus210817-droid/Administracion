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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.PointOfSale
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.OrderPriority
import com.example.data.OrderStatus
import com.example.data.RepairOrder
import com.example.data.SparePart
import com.example.data.WorkshopProfile
import com.example.ui.UiState
import com.example.ui.components.EmptyOrdersBanner
import com.example.ui.components.ErrorRetryCard
import com.example.ui.components.KpiCard
import com.example.ui.components.OrderSummaryCard
import com.example.ui.components.colors
import com.example.ui.components.formatMoney
import com.example.ui.theme.CelBluePrimary
import com.example.ui.theme.EsdTealSecondary
import com.example.ui.theme.SolderAmberTertiary
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.StatusCancelledColor
import com.example.ui.theme.StatusReadyColor

@Composable
fun DashboardScreen(
    profile: WorkshopProfile?,
    ordersState: UiState<List<RepairOrder>>,
    partsState: UiState<List<SparePart>>,
    onNewOrder: () -> Unit,
    onOpenOrder: (RepairOrder) -> Unit,
    onFilterOrdersByStatus: (OrderStatus?) -> Unit,
    onOpenLowStockInventory: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPos: () -> Unit = {}
) {
    val currency = profile?.currency ?: "$"
    val shopName = profile?.shopName?.ifBlank { "Mi Taller CelFix" } ?: "Mi Taller CelFix"
    val orders = (ordersState as? UiState.Success)?.data.orEmpty()
    val parts = (partsState as? UiState.Success)?.data.orEmpty()

    val activeOrders = orders.filter { it.parsedStatus.isActive }
    val readyOrders = orders.filter { it.parsedStatus == OrderStatus.LISTO }
    val totalCollected = orders
        .filter { it.parsedStatus != OrderStatus.CANCELADO }
        .sumOf { it.deposit }
    val pendingBalance = orders
        .filter { it.parsedStatus.isActive }
        .sumOf { it.balanceDue }
    val lowStockParts = parts.filter { it.lowStock }

    val highlightedOrders = activeOrders
        .sortedWith(
            compareByDescending<RepairOrder> { it.parsedPriority == OrderPriority.URGENTE }
                .thenByDescending { it.createdAt?.toDate()?.time ?: 0L }
        )
        .take(5)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "PANEL DE CONTROL",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = shopName,
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("dashboard_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = "Configuración del taller",
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Quick Action Banner
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Por cobrar en taller",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                        Text(
                            text = formatMoney(pendingBalance, currency),
                            fontFamily = SpaceGroteskFontFamily,
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(
                            onClick = onNewOrder,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("dashboard_new_order_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Ingreso")
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                            onClick = onOpenPos,
                            modifier = Modifier.testTag("dashboard_pos_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.PointOfSale,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    "Vender",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Error notices
        if (ordersState is UiState.Error) {
            item { ErrorRetryCard(ordersState.message) }
        }
        if (partsState is UiState.Error) {
            item { ErrorRetryCard(partsState.message) }
        }

        // KPI Grid 2x2
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        title = "En taller",
                        value = activeOrders.size.toString(),
                        subtitle = "${activeOrders.count { it.parsedPriority == OrderPriority.URGENTE }} urgentes",
                        accentColor = CelBluePrimary,
                        icon = Icons.Outlined.Build,
                        onClick = { onFilterOrdersByStatus(null) },
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = "Listas",
                        value = readyOrders.size.toString(),
                        subtitle = "Para entregar",
                        accentColor = StatusReadyColor,
                        icon = Icons.Outlined.CheckCircle,
                        onClick = { onFilterOrdersByStatus(OrderStatus.LISTO) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    KpiCard(
                        title = "Cobrado",
                        value = formatMoney(totalCollected, currency),
                        subtitle = "Abonos y entregas",
                        accentColor = EsdTealSecondary,
                        icon = Icons.Outlined.AccountBalanceWallet,
                        modifier = Modifier.weight(1f)
                    )
                    KpiCard(
                        title = "Stock bajo",
                        value = lowStockParts.size.toString(),
                        subtitle = "${parts.size} repuestos",
                        accentColor = if (lowStockParts.isNotEmpty()) StatusCancelledColor else SolderAmberTertiary,
                        icon = Icons.Outlined.Inventory2,
                        onClick = onOpenLowStockInventory,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Status breakdown chips
        if (orders.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Estado del taller",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OrderStatus.entries.forEach { status ->
                            val count = orders.count { it.parsedStatus == status }
                            val c = status.colors()
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .clickable { onFilterOrdersByStatus(status) }
                                    .testTag("status_chip_${status.name}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(26.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(c.container),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = count.toString(),
                                            fontFamily = SpaceGroteskFontFamily,
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = c.content
                                        )
                                    }
                                    Text(
                                        text = status.shortLabel,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Low stock alerts strip
        if (lowStockParts.isNotEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenLowStockInventory)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = "Alerta de stock bajo",
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${lowStockParts.size} repuesto(s) con stock bajo",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                            Text(
                                text = lowStockParts.take(3).joinToString(", ") { it.name },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        TextButton(onClick = onOpenLowStockInventory) {
                            Text("Ver")
                        }
                    }
                }
            }
        }

        // Active / Recent Orders Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Órdenes prioritarias",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (orders.isNotEmpty()) {
                    TextButton(onClick = { onFilterOrdersByStatus(null) }) {
                        Text("Ver todas")
                    }
                }
            }
        }

        when (ordersState) {
            is UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }
            is UiState.Success -> {
                if (highlightedOrders.isEmpty()) {
                    item {
                        EmptyOrdersBanner(
                            title = "Aún no hay equipos activos",
                            message = "Registra tu primera orden de reparación con folio, diagnóstico, abono y garantía.",
                            actionLabel = "Nueva orden",
                            onAction = onNewOrder
                        )
                    }
                } else {
                    items(highlightedOrders, key = { it.id }) { order ->
                        OrderSummaryCard(
                            order = order,
                            currency = currency,
                            onClick = { onOpenOrder(order) }
                        )
                    }
                }
            }
            is UiState.Error -> Unit
        }
    }
}
