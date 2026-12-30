package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Locale

data class CreatedOrderResult(
    val orderId: String,
    val folio: String
)

class WorkshopRepository(
    private val db: FirebaseFirestore
) {
    private val auth = Firebase.auth

    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Inicia sesión con Google para continuar.")
        if (expectedUserId != null && uid != expectedUserId) {
            throw IllegalStateException("La sesión activa cambió. Vuelve a intentar.")
        }
        return uid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)
    private fun customersCol(uid: String) = userDoc(uid).collection("customers")
    private fun ordersCol(uid: String) = userDoc(uid).collection("orders")
    private fun partsCol(uid: String) = userDoc(uid).collection("parts")
    private fun salesCol(uid: String) = userDoc(uid).collection("sales")
    private fun suppliersCol(uid: String) = userDoc(uid).collection("suppliers")

    // --- Real-time Observers ---

    fun observeProfile(userId: String): Flow<WorkshopProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            userDoc(userId).snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            WorkshopProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeCustomers(userId: String): Flow<List<Customer>> = flow {
        val path = "users/$userId/customers"
        emitAll(
            customersCol(userId).snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Customer::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.name.lowercase(Locale.getDefault()) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeOrders(userId: String): Flow<List<RepairOrder>> = flow {
        val path = "users/$userId/orders"
        emitAll(
            ordersCol(userId).snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        RepairOrder::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeParts(userId: String): Flow<List<SparePart>> = flow {
        val path = "users/$userId/parts"
        emitAll(
            partsCol(userId).snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SparePart::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.name.lowercase(Locale.getDefault()) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeSales(userId: String): Flow<List<PosSale>> = flow {
        val path = "users/$userId/sales"
        emitAll(
            salesCol(userId).snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PosSale::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeSuppliers(userId: String): Flow<List<Supplier>> = flow {
        val path = "users/$userId/suppliers"
        emitAll(
            suppliersCol(userId).snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Supplier::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.name.lowercase(Locale.getDefault()) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    // --- Profile & Settings ---

    suspend fun ensureDefaultProfile(userId: String, displayName: String?): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val docRef = userDoc(uid)
            val snapshot = docRef.get().await()
            if (!snapshot.exists()) {
                val defaultName = if (!displayName.isNullOrBlank()) {
                    "Taller ${displayName.substringBefore(' ').take(30)}"
                } else {
                    "Mi Taller CelFix"
                }
                val payload = mapOf(
                    "userId" to uid,
                    "shopName" to defaultName.take(80),
                    "currency" to "$",
                    "defaultWarrantyDays" to 30L,
                    "nextOrderNumber" to 1L,
                    "ticketFooter" to "Gracias por confiar en nuestro taller. Presente este folio para garantía.",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveProfile(
        userId: String,
        shopName: String,
        phone: String,
        address: String,
        currency: String,
        defaultWarrantyDays: Long,
        ticketFooter: String
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val cleanShop = shopName.trim().take(80)
            require(cleanShop.isNotEmpty()) { "El nombre del taller es obligatorio." }
            val cleanCurrency = currency.trim().ifEmpty { "$" }.take(8)
            val cleanWarranty = defaultWarrantyDays.coerceIn(0L, 730L)
            val docRef = userDoc(uid)
            val snap = docRef.get().await()
            if (snap.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "shopName" to cleanShop,
                    "phone" to phone.trim().take(40),
                    "address" to address.trim().take(200),
                    "currency" to cleanCurrency,
                    "defaultWarrantyDays" to cleanWarranty,
                    "ticketFooter" to ticketFooter.trim().take(240),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updates).await()
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "shopName" to cleanShop,
                    "phone" to phone.trim().take(40),
                    "address" to address.trim().take(200),
                    "currency" to cleanCurrency,
                    "defaultWarrantyDays" to cleanWarranty,
                    "nextOrderNumber" to 1L,
                    "ticketFooter" to ticketFooter.trim().take(240),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Customers ---

    suspend fun addCustomer(
        userId: String,
        name: String,
        phone: String,
        email: String = "",
        notes: String = ""
    ): Result<String> {
        var path = "users/$userId/customers"
        return try {
            val uid = requireUserId(userId)
            val cleanName = name.trim().take(100)
            val cleanPhone = phone.trim().take(40)
            require(cleanName.isNotEmpty()) { "El nombre del cliente es obligatorio." }
            require(cleanPhone.isNotEmpty()) { "El teléfono del cliente es obligatorio." }

            val docRef = customersCol(uid).document()
            path = docRef.path
            val payload = mapOf<String, Any?>(
                "userId" to uid,
                "name" to cleanName,
                "phone" to cleanPhone,
                "email" to email.trim().take(120).ifEmpty { null },
                "notes" to notes.trim().take(500).ifEmpty { null },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateCustomer(
        userId: String,
        customerId: String,
        name: String,
        phone: String,
        email: String,
        notes: String
    ): Result<Unit> {
        val path = "users/$userId/customers/$customerId"
        return try {
            val uid = requireUserId(userId)
            require(customerId.isNotBlank()) { "Cliente inválido." }
            val cleanName = name.trim().take(100)
            val cleanPhone = phone.trim().take(40)
            require(cleanName.isNotEmpty()) { "El nombre del cliente es obligatorio." }
            require(cleanPhone.isNotEmpty()) { "El teléfono del cliente es obligatorio." }

            val updates = mapOf<String, Any>(
                "name" to cleanName,
                "phone" to cleanPhone,
                "email" to email.trim().take(120),
                "notes" to notes.trim().take(500),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            customersCol(uid).document(customerId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCustomer(userId: String, customerId: String): Result<Unit> {
        val path = "users/$userId/customers/$customerId"
        return try {
            val uid = requireUserId(userId)
            require(customerId.isNotBlank()) { "Cliente inválido." }
            customersCol(uid).document(customerId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Repair Orders ---

    suspend fun createOrder(
        userId: String,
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
        rearPhoto: String = ""
    ): Result<CreatedOrderResult> {
        var path = "users/$userId/orders"
        return try {
            val uid = requireUserId(userId)
            val cleanCustomerName = customerName.trim().take(100)
            val cleanCustomerPhone = customerPhone.trim().take(40)
            val cleanBrand = brand.trim().take(50)
            val cleanModel = model.trim().take(80)
            val cleanIssue = issue.trim().take(500)

            require(cleanCustomerName.isNotEmpty()) { "Ingresa el nombre del cliente." }
            require(cleanCustomerPhone.isNotEmpty()) { "Ingresa el teléfono del cliente." }
            require(cleanBrand.isNotEmpty()) { "Selecciona o escribe la marca." }
            require(cleanModel.isNotEmpty()) { "Ingresa el modelo del equipo." }
            require(cleanIssue.isNotEmpty()) { "Describe la falla reportada." }

            val cleanLabor = laborCost.coerceIn(0.0, 10_000_000.0)
            val cleanParts = partsCost.coerceIn(0.0, 10_000_000.0)
            val totalCost = (cleanLabor + cleanParts).coerceIn(0.0, 10_000_000.0)
            val cleanDeposit = deposit.coerceIn(0.0, totalCost)
            val cleanWarranty = warrantyDays.coerceIn(0L, 730L)

            var resolvedCustomerId = customerId?.takeIf { it.isNotBlank() }
            if (resolvedCustomerId == null && saveCustomerIfNew) {
                val createdCust = addCustomer(uid, cleanCustomerName, cleanCustomerPhone)
                resolvedCustomerId = createdCust.getOrNull()
            }

            val profileRef = userDoc(uid)
            val orderRef = ordersCol(uid).document()
            path = orderRef.path

            val manualFolio = customFolio?.trim()?.take(32)?.ifEmpty { null }
            val createdFolio = db.runTransaction { tx ->
                val profileSnap = tx.get(profileRef)
                val orderNumber = if (profileSnap.exists()) {
                    (profileSnap.getLong("nextOrderNumber") ?: 1L).coerceAtLeast(1L)
                } else {
                    1L
                }
                val folio = manualFolio ?: String.format(Locale.US, "ORD-%04d", orderNumber)
                val nextCounter = if (manualFolio == null) orderNumber + 1L else orderNumber

                if (profileSnap.exists()) {
                    if (nextCounter != orderNumber) {
                        tx.update(
                            profileRef,
                            mapOf(
                                "nextOrderNumber" to nextCounter,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                } else {
                    tx.set(
                        profileRef,
                        mapOf(
                            "userId" to uid,
                            "shopName" to "Mi Taller CelFix",
                            "currency" to "$",
                            "defaultWarrantyDays" to 30L,
                            "nextOrderNumber" to nextCounter,
                            "ticketFooter" to "Gracias por confiar en nuestro taller. Presente este folio para garantía.",
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                val orderPayload = mapOf<String, Any?>(
                    "userId" to uid,
                    "folio" to folio,
                    "customerId" to resolvedCustomerId?.take(128),
                    "customerName" to cleanCustomerName,
                    "customerPhone" to cleanCustomerPhone,
                    "brand" to cleanBrand,
                    "model" to cleanModel,
                    "color" to color.trim().take(40).ifEmpty { null },
                    "imei" to imei.trim().take(40).ifEmpty { null },
                    "lockNote" to lockNote.trim().take(120).ifEmpty { null },
                    "physicalCondition" to physicalCondition.trim().take(400).ifEmpty { null },
                    "issue" to cleanIssue,
                    "diagnosis" to diagnosis.trim().take(600).ifEmpty { null },
                    "techNotes" to techNotes.trim().take(600).ifEmpty { null },
                    "estimatedDelivery" to estimatedDelivery.trim().take(80).ifEmpty { null },
                    "status" to OrderStatus.RECIBIDO.name,
                    "priority" to priority.name,
                    "laborCost" to cleanLabor,
                    "partsCost" to cleanParts,
                    "totalCost" to totalCost,
                    "deposit" to cleanDeposit,
                    "warrantyDays" to cleanWarranty,
                    "frontPhoto" to frontPhoto.take(MAX_PHOTO_BASE64_LENGTH).ifEmpty { null },
                    "rearPhoto" to rearPhoto.take(MAX_PHOTO_BASE64_LENGTH).ifEmpty { null },
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>

                tx.set(orderRef, orderPayload)
                folio
            }.await()

            Result.success(CreatedOrderResult(orderId = orderRef.id, folio = createdFolio))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateOrderStatus(
        userId: String,
        orderId: String,
        newStatus: OrderStatus,
        settleDepositTo: Double? = null
    ): Result<Unit> {
        val path = "users/$userId/orders/$orderId"
        return try {
            val uid = requireUserId(userId)
            require(orderId.isNotBlank()) { "Orden inválida." }
            val updates = mutableMapOf<String, Any>(
                "status" to newStatus.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (settleDepositTo != null) {
                updates["deposit"] = settleDepositTo.coerceAtLeast(0.0)
            }
            ordersCol(uid).document(orderId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateOrderDetails(
        userId: String,
        orderId: String,
        diagnosis: String,
        techNotes: String,
        estimatedDelivery: String,
        priority: OrderPriority,
        laborCost: Double,
        partsCost: Double,
        deposit: Double,
        warrantyDays: Long
    ): Result<Unit> {
        val path = "users/$userId/orders/$orderId"
        return try {
            val uid = requireUserId(userId)
            require(orderId.isNotBlank()) { "Orden inválida." }
            val cleanLabor = laborCost.coerceIn(0.0, 10_000_000.0)
            val cleanParts = partsCost.coerceIn(0.0, 10_000_000.0)
            val totalCost = (cleanLabor + cleanParts).coerceIn(0.0, 10_000_000.0)
            val cleanDeposit = deposit.coerceIn(0.0, totalCost)
            val cleanWarranty = warrantyDays.coerceIn(0L, 730L)

            val updates = mapOf<String, Any>(
                "diagnosis" to diagnosis.trim().take(600),
                "techNotes" to techNotes.trim().take(600),
                "estimatedDelivery" to estimatedDelivery.trim().take(80),
                "priority" to priority.name,
                "laborCost" to cleanLabor,
                "partsCost" to cleanParts,
                "totalCost" to totalCost,
                "deposit" to cleanDeposit,
                "warrantyDays" to cleanWarranty,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ordersCol(uid).document(orderId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateOrderPhotos(
        userId: String,
        orderId: String,
        frontPhoto: String,
        rearPhoto: String
    ): Result<Unit> {
        val path = "users/$userId/orders/$orderId"
        return try {
            val uid = requireUserId(userId)
            require(orderId.isNotBlank()) { "Orden inválida." }
            val cleanFront = frontPhoto.trim()
            val cleanRear = rearPhoto.trim()
            require(cleanFront.length <= MAX_PHOTO_BASE64_LENGTH && cleanRear.length <= MAX_PHOTO_BASE64_LENGTH) {
                "La foto es demasiado grande. Intenta con otra imagen."
            }
            ordersCol(uid).document(orderId).update(
                mapOf(
                    "frontPhoto" to cleanFront,
                    "rearPhoto" to cleanRear,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addOrderPayment(
        userId: String,
        order: RepairOrder,
        paymentAmount: Double
    ): Result<Unit> {
        val path = "users/$userId/orders/${order.id}"
        return try {
            val uid = requireUserId(userId)
            require(order.id.isNotBlank()) { "Orden inválida." }
            require(paymentAmount > 0.0) { "El abono debe ser mayor a cero." }
            val newDeposit = (order.deposit + paymentAmount).coerceAtMost(order.totalCost)
            ordersCol(uid).document(order.id).update(
                mapOf(
                    "deposit" to newDeposit,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteOrder(userId: String, orderId: String): Result<Unit> {
        val path = "users/$userId/orders/$orderId"
        return try {
            val uid = requireUserId(userId)
            require(orderId.isNotBlank()) { "Orden inválida." }
            ordersCol(uid).document(orderId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Spare Parts Inventory ---

    suspend fun savePart(
        userId: String,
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
        salePrice: Double
    ): Result<Unit> {
        var path = "users/$userId/parts"
        return try {
            val uid = requireUserId(userId)
            val cleanName = name.trim().take(120)
            val cleanSubcat = subcategory.trim().take(60)
            require(cleanName.isNotEmpty()) { "El nombre del producto es obligatorio." }
            val cleanQty = quantity.coerceIn(0L, 100_000L)
            val cleanMin = minStock.coerceIn(0L, 100_000L)
            val cleanCost = costPrice.coerceIn(0.0, 10_000_000.0)
            val cleanSale = salePrice.coerceIn(0.0, 10_000_000.0)

            if (partId.isNullOrBlank()) {
                val docRef = partsCol(uid).document()
                path = docRef.path
                val payload = mapOf<String, Any?>(
                    "userId" to uid,
                    "name" to cleanName,
                    "category" to category.name,
                    "subcategory" to cleanSubcat.ifEmpty { null },
                    "sku" to sku.trim().take(60).ifEmpty { null },
                    "compatibleModels" to compatibleModels.trim().take(240).ifEmpty { null },
                    "supplier" to supplier.trim().take(100).ifEmpty { null },
                    "location" to location.trim().take(80).ifEmpty { null },
                    "quantity" to cleanQty,
                    "minStock" to cleanMin,
                    "costPrice" to cleanCost,
                    "salePrice" to cleanSale,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(payload).await()
            } else {
                path = "users/$uid/parts/$partId"
                val updates = mapOf<String, Any>(
                    "name" to cleanName,
                    "category" to category.name,
                    "subcategory" to cleanSubcat,
                    "sku" to sku.trim().take(60),
                    "compatibleModels" to compatibleModels.trim().take(240),
                    "supplier" to supplier.trim().take(100),
                    "location" to location.trim().take(80),
                    "quantity" to cleanQty,
                    "minStock" to cleanMin,
                    "costPrice" to cleanCost,
                    "salePrice" to cleanSale,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                partsCol(uid).document(partId).update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (partId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adjustPartStock(userId: String, partId: String, newQuantity: Long): Result<Unit> {
        val path = "users/$userId/parts/$partId"
        return try {
            val uid = requireUserId(userId)
            require(partId.isNotBlank()) { "Repuesto inválido." }
            val cleanQty = newQuantity.coerceIn(0L, 100_000L)
            partsCol(uid).document(partId).update(
                mapOf(
                    "quantity" to cleanQty,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePart(userId: String, partId: String): Result<Unit> {
        val path = "users/$userId/parts/$partId"
        return try {
            val uid = requireUserId(userId)
            require(partId.isNotBlank()) { "Repuesto inválido." }
            partsCol(uid).document(partId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Point of Sale (POS) ---

    suspend fun completePosSale(
        userId: String,
        items: List<SaleItem>,
        paymentMethod: PaymentMethod,
        cashReceived: Double?,
        customerName: String,
        customerPhone: String,
        notes: String
    ): Result<PosSale> {
        var path = "users/$userId/sales"
        return try {
            val uid = requireUserId(userId)
            require(items.isNotEmpty()) { "Agrega al menos un producto al carrito." }
            require(items.size <= 50) { "Máximo 50 productos distintos por venta." }

            val totalItems = items.sumOf { it.quantity.coerceAtLeast(1L) }
            val totalAmount = items.sumOf { (it.unitPrice.coerceAtLeast(0.0) * it.quantity.coerceAtLeast(1L)) }
                .coerceIn(0.0, 10_000_000.0)
            val cleanCash = if (paymentMethod == PaymentMethod.EFECTIVO && cashReceived != null && cashReceived > 0.0) {
                cashReceived.coerceIn(0.0, 10_000_000.0)
            } else null
            val changeDue = if (cleanCash != null && cleanCash >= totalAmount) {
                (cleanCash - totalAmount).coerceIn(0.0, 10_000_000.0)
            } else null

            val profileRef = userDoc(uid)
            val saleRef = salesCol(uid).document()
            path = saleRef.path

            val cleanCustomerName = customerName.trim().take(100)
            val cleanCustomerPhone = customerPhone.trim().take(40)
            val cleanNotes = notes.trim().take(300)

            val createdSale = db.runTransaction { tx ->
                // Read phase first (Firestore transaction requirement)
                val profileSnap = tx.get(profileRef)
                val partSnaps = items.map { item ->
                    val ref = partsCol(uid).document(item.partId)
                    item to tx.get(ref)
                }

                // Validate stock availability for every item
                partSnaps.forEach { (item, snap) ->
                    if (!snap.exists()) {
                        throw IllegalStateException("El producto \"${item.name}\" ya no existe en inventario.")
                    }
                    val currentQty = snap.getLong("quantity") ?: 0L
                    if (currentQty < item.quantity) {
                        throw IllegalStateException("Stock insuficiente para \"${item.name}\" (disponibles: $currentQty).")
                    }
                }

                val saleNumber = if (profileSnap.exists()) {
                    (profileSnap.getLong("nextSaleNumber") ?: 1L).coerceAtLeast(1L)
                } else 1L
                val folio = String.format(Locale.US, "VTA-%04d", saleNumber)

                // Write phase: update profile sale counter
                if (profileSnap.exists()) {
                    tx.update(
                        profileRef,
                        mapOf(
                            "nextSaleNumber" to (saleNumber + 1L),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                // Write phase: decrement stock atomically
                partSnaps.forEach { (item, snap) ->
                    val currentQty = snap.getLong("quantity") ?: 0L
                    val newQty = (currentQty - item.quantity).coerceAtLeast(0L)
                    tx.update(
                        snap.reference,
                        mapOf(
                            "quantity" to newQty,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                val itemMaps = items.map { item ->
                    mapOf<String, Any>(
                        "partId" to item.partId,
                        "name" to item.name.take(120),
                        "category" to item.category,
                        "subcategory" to item.subcategory.take(60),
                        "quantity" to item.quantity.coerceAtLeast(1L),
                        "unitPrice" to item.unitPrice.coerceAtLeast(0.0),
                        "subtotal" to (item.unitPrice.coerceAtLeast(0.0) * item.quantity.coerceAtLeast(1L))
                    )
                }

                val payload = mapOf<String, Any?>(
                    "userId" to uid,
                    "folio" to folio,
                    "items" to itemMaps,
                    "itemCount" to totalItems,
                    "totalAmount" to totalAmount,
                    "paymentMethod" to paymentMethod.name,
                    "cashReceived" to cleanCash,
                    "changeDue" to changeDue,
                    "customerName" to cleanCustomerName.ifEmpty { null },
                    "customerPhone" to cleanCustomerPhone.ifEmpty { null },
                    "notes" to cleanNotes.ifEmpty { null },
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>

                tx.set(saleRef, payload)

                PosSale(
                    id = saleRef.id,
                    userId = uid,
                    folio = folio,
                    items = items,
                    itemCount = totalItems,
                    totalAmount = totalAmount,
                    paymentMethod = paymentMethod.name,
                    cashReceived = cleanCash ?: 0.0,
                    changeDue = changeDue ?: 0.0,
                    customerName = cleanCustomerName,
                    customerPhone = cleanCustomerPhone,
                    notes = cleanNotes
                )
            }.await()

            Result.success(createdSale)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSale(userId: String, saleId: String): Result<Unit> {
        val path = "users/$userId/sales/$saleId"
        return try {
            val uid = requireUserId(userId)
            require(saleId.isNotBlank()) { "Venta inválida." }
            salesCol(uid).document(saleId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Quick Part Pricing & Supplier Link ---

    suspend fun updatePartPricing(
        userId: String,
        partId: String,
        supplier: String,
        costPrice: Double,
        salePrice: Double
    ): Result<Unit> {
        val path = "users/$userId/parts/$partId"
        return try {
            val uid = requireUserId(userId)
            require(partId.isNotBlank()) { "Producto inválido." }
            partsCol(uid).document(partId).update(
                mapOf(
                    "supplier" to supplier.trim().take(100),
                    "costPrice" to costPrice.coerceIn(0.0, 10_000_000.0),
                    "salePrice" to salePrice.coerceIn(0.0, 10_000_000.0),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Suppliers ---

    suspend fun saveSupplier(
        userId: String,
        supplierId: String?,
        name: String,
        contactName: String,
        phone: String,
        email: String,
        specialty: String,
        notes: String
    ): Result<Unit> {
        var path = "users/$userId/suppliers"
        return try {
            val uid = requireUserId(userId)
            val cleanName = name.trim().take(100)
            require(cleanName.isNotEmpty()) { "El nombre del proveedor es obligatorio." }

            if (supplierId.isNullOrBlank()) {
                val docRef = suppliersCol(uid).document()
                path = docRef.path
                val payload = mapOf<String, Any?>(
                    "userId" to uid,
                    "name" to cleanName,
                    "contactName" to contactName.trim().take(100).ifEmpty { null },
                    "phone" to phone.trim().take(40).ifEmpty { null },
                    "email" to email.trim().take(120).ifEmpty { null },
                    "specialty" to specialty.trim().take(100).ifEmpty { null },
                    "notes" to notes.trim().take(400).ifEmpty { null },
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                docRef.set(payload).await()
            } else {
                path = "users/$uid/suppliers/$supplierId"
                val updates = mapOf<String, Any>(
                    "name" to cleanName,
                    "contactName" to contactName.trim().take(100),
                    "phone" to phone.trim().take(40),
                    "email" to email.trim().take(120),
                    "specialty" to specialty.trim().take(100),
                    "notes" to notes.trim().take(400),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                suppliersCol(uid).document(supplierId).update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (supplierId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSupplier(userId: String, supplierId: String): Result<Unit> {
        val path = "users/$userId/suppliers/$supplierId"
        return try {
            val uid = requireUserId(userId)
            require(supplierId.isNotBlank()) { "Proveedor inválido." }
            suppliersCol(uid).document(supplierId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
