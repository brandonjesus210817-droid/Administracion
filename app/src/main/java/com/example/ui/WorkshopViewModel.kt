package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CreatedOrderResult
import com.example.data.Customer
import com.example.data.OrderPriority
import com.example.data.OrderStatus
import com.example.data.PartCategory
import com.example.data.PaymentMethod
import com.example.data.PosSale
import com.example.data.RepairOrder
import com.example.data.SaleItem
import com.example.data.SparePart
import com.example.data.Supplier
import com.example.data.WorkshopProfile
import com.example.data.WorkshopRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class OrderDraftPrefill(
    val customerId: String? = null,
    val customerName: String = "",
    val customerPhone: String = ""
)

class WorkshopViewModel(
    private val repository: WorkshopRepository,
    val currentUserId: String,
    private val currentUserDisplayName: String?
) : ViewModel() {

    private companion object {
        const val TAG = "WorkshopVM"
        const val STOP_TIMEOUT_MS = 5000L
    }

    private fun unwrapFirestoreError(error: Throwable, fallbackMessage: String): UiState.Error {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, fallbackMessage, rootError)
        return UiState.Error(rootError.localizedMessage ?: fallbackMessage)
    }

    val profileState: StateFlow<UiState<WorkshopProfile?>> = repository.observeProfile(currentUserId)
        .map<WorkshopProfile?, UiState<WorkshopProfile?>> { UiState.Success(it) }
        .catch { emit(unwrapFirestoreError(it, "No se pudo cargar el perfil del taller.")) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val ordersState: StateFlow<UiState<List<RepairOrder>>> = repository.observeOrders(currentUserId)
        .map<List<RepairOrder>, UiState<List<RepairOrder>>> { UiState.Success(it) }
        .catch { emit(unwrapFirestoreError(it, "No se pudieron cargar las órdenes.")) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val customersState: StateFlow<UiState<List<Customer>>> = repository.observeCustomers(currentUserId)
        .map<List<Customer>, UiState<List<Customer>>> { UiState.Success(it) }
        .catch { emit(unwrapFirestoreError(it, "No se pudieron cargar los clientes.")) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val partsState: StateFlow<UiState<List<SparePart>>> = repository.observeParts(currentUserId)
        .map<List<SparePart>, UiState<List<SparePart>>> { UiState.Success(it) }
        .catch { emit(unwrapFirestoreError(it, "No se pudo cargar el inventario.")) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val salesState: StateFlow<UiState<List<PosSale>>> = repository.observeSales(currentUserId)
        .map<List<PosSale>, UiState<List<PosSale>>> { UiState.Success(it) }
        .catch { emit(unwrapFirestoreError(it, "No se pudo cargar el historial de ventas.")) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val suppliersState: StateFlow<UiState<List<Supplier>>> = repository.observeSuppliers(currentUserId)
        .map<List<Supplier>, UiState<List<Supplier>>> { UiState.Success(it) }
        .catch { emit(unwrapFirestoreError(it, "No se pudieron cargar los proveedores.")) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    private val _selectedOrderStatusFilter = MutableStateFlow<OrderStatus?>(null)
    val selectedOrderStatusFilter: StateFlow<OrderStatus?> = _selectedOrderStatusFilter.asStateFlow()

    private val _showOnlyLowStock = MutableStateFlow(false)
    val showOnlyLowStock: StateFlow<Boolean> = _showOnlyLowStock.asStateFlow()

    private val _orderDraftPrefill = MutableStateFlow(OrderDraftPrefill())
    val orderDraftPrefill: StateFlow<OrderDraftPrefill> = _orderDraftPrefill.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.ensureDefaultProfile(currentUserId, currentUserDisplayName)
        }
    }

    fun setOrderStatusFilter(status: OrderStatus?) {
        _selectedOrderStatusFilter.value = status
    }

    fun setShowOnlyLowStock(onlyLow: Boolean) {
        _showOnlyLowStock.value = onlyLow
    }

    fun setOrderPrefill(prefill: OrderDraftPrefill) {
        _orderDraftPrefill.value = prefill
    }

    fun clearOrderPrefill() {
        _orderDraftPrefill.value = OrderDraftPrefill()
    }

    private fun emitMessage(text: String) {
        _messages.tryEmit(text)
    }

    // --- Profile ---
    fun saveProfile(
        shopName: String,
        phone: String,
        address: String,
        currency: String,
        defaultWarrantyDays: Long,
        ticketFooter: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.saveProfile(
                currentUserId, shopName, phone, address, currency, defaultWarrantyDays, ticketFooter
            )
            _isSaving.value = false
            result.fold(
                onSuccess = {
                    emitMessage("Configuración del taller guardada")
                    onDone()
                },
                onFailure = { emitMessage(it.localizedMessage ?: "Error al guardar configuración") }
            )
        }
    }

    // --- Orders ---
    fun createOrder(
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
        customFolio: String? = null,
        frontPhoto: String = "",
        rearPhoto: String = "",
        onSuccess: (CreatedOrderResult) -> Unit
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.createOrder(
                userId = currentUserId,
                customerId = customerId,
                customerName = customerName,
                customerPhone = customerPhone,
                brand = brand,
                model = model,
                color = color,
                imei = imei,
                lockNote = lockNote,
                physicalCondition = physicalCondition,
                issue = issue,
                diagnosis = diagnosis,
                techNotes = techNotes,
                estimatedDelivery = estimatedDelivery,
                priority = priority,
                laborCost = laborCost,
                partsCost = partsCost,
                deposit = deposit,
                warrantyDays = warrantyDays,
                saveCustomerIfNew = saveCustomerIfNew,
                customFolio = customFolio,
                frontPhoto = frontPhoto,
                rearPhoto = rearPhoto
            )
            _isSaving.value = false
            result.fold(
                onSuccess = { created ->
                    clearOrderPrefill()
                    emitMessage("Orden ${created.folio} creada")
                    onSuccess(created)
                },
                onFailure = { emitMessage(it.localizedMessage ?: "No se pudo crear la orden") }
            )
        }
    }

    fun updateOrderStatus(order: RepairOrder, newStatus: OrderStatus, markFullyPaid: Boolean = false) {
        viewModelScope.launch {
            val settle = if (markFullyPaid) order.totalCost else null
            val result = repository.updateOrderStatus(currentUserId, order.id, newStatus, settle)
            result.fold(
                onSuccess = { emitMessage("Estado actualizado a ${newStatus.label}") },
                onFailure = { emitMessage(it.localizedMessage ?: "No se pudo actualizar el estado") }
            )
        }
    }

    fun updateOrderDetails(
        orderId: String,
        diagnosis: String,
        techNotes: String,
        estimatedDelivery: String,
        priority: OrderPriority,
        laborCost: Double,
        partsCost: Double,
        deposit: Double,
        warrantyDays: Long
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.updateOrderDetails(
                currentUserId, orderId, diagnosis, techNotes, estimatedDelivery,
                priority, laborCost, partsCost, deposit, warrantyDays
            )
            _isSaving.value = false
            result.fold(
                onSuccess = { emitMessage("Orden actualizada") },
                onFailure = { emitMessage(it.localizedMessage ?: "No se pudo guardar la orden") }
            )
        }
    }

    fun updateOrderPhotos(
        orderId: String,
        frontPhoto: String,
        rearPhoto: String
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.updateOrderPhotos(currentUserId, orderId, frontPhoto, rearPhoto)
            _isSaving.value = false
            result.fold(
                onSuccess = { emitMessage("Fotos del equipo guardadas") },
                onFailure = { emitMessage(it.localizedMessage ?: "No se pudieron guardar las fotos") }
            )
        }
    }

    fun addOrderPayment(order: RepairOrder, amount: Double) {
        viewModelScope.launch {
            val result = repository.addOrderPayment(currentUserId, order, amount)
            result.fold(
                onSuccess = { emitMessage("Abono registrado") },
                onFailure = { emitMessage(it.localizedMessage ?: "No se pudo registrar el abono") }
            )
        }
    }

    fun deleteOrder(orderId: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val result = repository.deleteOrder(currentUserId, orderId)
            result.fold(
                onSuccess = {
                    emitMessage("Orden eliminada")
                    onDone()
                },
                onFailure = { emitMessage(it.localizedMessage ?: "No se pudo eliminar la orden") }
            )
        }
    }

    // --- Customers ---
    fun saveCustomer(
        customerId: String?,
        name: String,
        phone: String,
        email: String,
        notes: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = if (customerId.isNullOrBlank()) {
                repository.addCustomer(currentUserId, name, phone, email, notes).map { }
            } else {
                repository.updateCustomer(currentUserId, customerId, name, phone, email, notes)
            }
            _isSaving.value = false
            result.fold(
                onSuccess = {
                    emitMessage(if (customerId.isNullOrBlank()) "Cliente agregado" else "Cliente actualizado")
                    onDone()
                },
                onFailure = { emitMessage(it.localizedMessage ?: "No se pudo guardar el cliente") }
            )
        }
    }

    fun deleteCustomer(customerId: String) {
        viewModelScope.launch {
            val result = repository.deleteCustomer(currentUserId, customerId)
            result.fold(
                onSuccess = { emitMessage("Cliente eliminado") },
                onFailure = { emitMessage(it.localizedMessage ?: "No se pudo eliminar el cliente") }
            )
        }
    }

    // --- Spare Parts ---
    fun savePart(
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
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.savePart(
                currentUserId, partId, name, category, subcategory, sku, compatibleModels,
                supplier, location, quantity, minStock, costPrice, salePrice
            )
            _isSaving.value = false
            result.fold(
                onSuccess = {
                    emitMessage(if (partId.isNullOrBlank()) "Producto agregado" else "Producto actualizado")
                    onDone()
                },
                onFailure = { emitMessage(it.localizedMessage ?: "No se pudo guardar el producto") }
            )
        }
    }

    fun adjustPartStock(part: SparePart, delta: Long) {
        val next = (part.quantity + delta).coerceIn(0L, 100_000L)
        if (next == part.quantity) return
        viewModelScope.launch {
            val result = repository.adjustPartStock(currentUserId, part.id, next)
            result.onFailure {
                emitMessage(it.localizedMessage ?: "No se pudo ajustar el stock")
            }
        }
    }

    fun deletePart(partId: String) {
        viewModelScope.launch {
            val result = repository.deletePart(currentUserId, partId)
            result.fold(
                onSuccess = { emitMessage("Producto eliminado") },
                onFailure = { emitMessage(it.localizedMessage ?: "No se pudo eliminar el producto") }
            )
        }
    }

    // --- Point of Sale (POS) ---
    fun completePosSale(
        items: List<SaleItem>,
        paymentMethod: PaymentMethod,
        cashReceived: Double?,
        customerName: String,
        customerPhone: String,
        notes: String,
        onSuccess: (PosSale) -> Unit
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.completePosSale(
                userId = currentUserId,
                items = items,
                paymentMethod = paymentMethod,
                cashReceived = cashReceived,
                customerName = customerName,
                customerPhone = customerPhone,
                notes = notes
            )
            _isSaving.value = false
            result.fold(
                onSuccess = { sale ->
                    emitMessage("Venta ${sale.folio} registrada")
                    onSuccess(sale)
                },
                onFailure = { emitMessage(it.localizedMessage ?: "No se pudo completar la venta") }
            )
        }
    }

    fun deleteSale(saleId: String) {
        viewModelScope.launch {
            val result = repository.deleteSale(currentUserId, saleId)
            result.fold(
                onSuccess = { emitMessage("Registro de venta eliminado") },
                onFailure = { emitMessage(it.localizedMessage ?: "No se pudo eliminar la venta") }
            )
        }
    }

    // --- Suppliers & Pricing ---
    fun updatePartPricing(
        partId: String,
        supplier: String,
        costPrice: Double,
        salePrice: Double,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.updatePartPricing(currentUserId, partId, supplier, costPrice, salePrice)
            _isSaving.value = false
            result.fold(
                onSuccess = {
                    emitMessage("Precios y proveedor actualizados")
                    onDone()
                },
                onFailure = { emitMessage(it.localizedMessage ?: "No se pudieron actualizar los precios") }
            )
        }
    }

    fun saveSupplier(
        supplierId: String?,
        name: String,
        contactName: String,
        phone: String,
        email: String,
        specialty: String,
        notes: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.saveSupplier(
                currentUserId, supplierId, name, contactName, phone, email, specialty, notes
            )
            _isSaving.value = false
            result.fold(
                onSuccess = {
                    emitMessage(if (supplierId.isNullOrBlank()) "Proveedor agregado" else "Proveedor actualizado")
                    onDone()
                },
                onFailure = { emitMessage(it.localizedMessage ?: "No se pudo guardar el proveedor") }
            )
        }
    }

    fun deleteSupplier(supplierId: String) {
        viewModelScope.launch {
            val result = repository.deleteSupplier(currentUserId, supplierId)
            result.fold(
                onSuccess = { emitMessage("Proveedor eliminado") },
                onFailure = { emitMessage(it.localizedMessage ?: "No se pudo eliminar el proveedor") }
            )
        }
    }
}
