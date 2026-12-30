package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.dp
import com.example.data.OrderPriority
import com.example.data.OrderStatus
import com.example.data.RepairOrder
import com.example.ui.UiState
import com.example.ui.components.EmptyOrdersBanner
import com.example.ui.components.ErrorRetryCard
import com.example.ui.components.OrderSummaryCard
import com.example.ui.components.SearchInputField
import com.example.ui.theme.SpaceGroteskFontFamily

@Composable
fun OrdersScreen(
    ordersState: UiState<List<RepairOrder>>,
    selectedStatus: OrderStatus?,
    currency: String,
    onSelectStatus: (OrderStatus?) -> Unit,
    onOpenOrder: (RepairOrder) -> Unit,
    onNewOrder: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val allOrders = (ordersState as? UiState.Success)?.data.orEmpty()

    val filteredOrders by remember(allOrders, selectedStatus, searchQuery) {
        derivedStateOf {
            val q = searchQuery.trim().lowercase()
            allOrders.filter { order ->
                val matchesStatus = selectedStatus == null || order.parsedStatus == selectedStatus
                val matchesQuery = q.isEmpty() ||
                    order.folio.lowercase().contains(q) ||
                    order.customerName.lowercase().contains(q) ||
                    order.customerPhone.lowercase().contains(q) ||
                    order.brand.lowercase().contains(q) ||
                    order.model.lowercase().contains(q) ||
                    order.imei.lowercase().contains(q) ||
                    order.issue.lowercase().contains(q)
                matchesStatus && matchesQuery
            }.sortedWith(
                compareByDescending<RepairOrder> { it.parsedStatus.isActive }
                    .thenByDescending { it.parsedPriority == OrderPriority.URGENTE && it.parsedStatus.isActive }
                    .thenByDescending { it.createdAt?.toDate()?.time ?: 0L }
            )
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
                Text(
                    text = "Órdenes",
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "${filteredOrders.size} mostradas",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            SearchInputField(
                query = searchQuery,
                onQueryChange = { searchQuery = it },
                placeholder = "Buscar folio, cliente, modelo o IMEI...",
                testTag = "orders_search_input"
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = selectedStatus == null,
                    onClick = { onSelectStatus(null) },
                    label = { Text("Todas (${allOrders.size})") },
                    modifier = Modifier.testTag("filter_order_ALL")
                )
                OrderStatus.entries.forEach { status ->
                    val count = allOrders.count { it.parsedStatus == status }
                    FilterChip(
                        selected = selectedStatus == status,
                        onClick = { onSelectStatus(if (selectedStatus == status) null else status) },
                        label = { Text("${status.shortLabel} ($count)") },
                        modifier = Modifier.testTag("filter_order_${status.name}")
                    )
                }
            }
        }

        when (ordersState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                Box(modifier = Modifier.padding(16.dp)) {
                    ErrorRetryCard(ordersState.message)
                }
            }
            is UiState.Success -> {
                if (filteredOrders.isEmpty()) {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        item {
                            EmptyOrdersBanner(
                                title = if (allOrders.isEmpty()) "Sin órdenes registradas" else "Sin coincidencias",
                                message = if (allOrders.isEmpty()) {
                                    "Toca el botón para registrar el ingreso de un equipo."
                                } else {
                                    "Prueba cambiando el filtro de estado o el término de búsqueda."
                                },
                                actionLabel = if (allOrders.isEmpty()) "Nueva orden" else "Mostrar todas",
                                onAction = {
                                    if (allOrders.isEmpty()) onNewOrder()
                                    else {
                                        searchQuery = ""
                                        onSelectStatus(null)
                                    }
                                }
                            )
                            Spacer(Modifier.height(80.dp))
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 100.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filteredOrders, key = { it.id }) { order ->
                            OrderSummaryCard(
                                order = order,
                                currency = currency,
                                onClick = { onOpenOrder(order) }
                            )
                        }
                    }
                }
            }
        }
    }
}
