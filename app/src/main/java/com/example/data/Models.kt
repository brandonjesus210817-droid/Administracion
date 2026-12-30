package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class OrderStatus(val label: String, val shortLabel: String) {
    RECIBIDO("Recibido", "Recibido"),
    DIAGNOSTICO("En diagnóstico", "Diagnóstico"),
    ESPERANDO_REPUESTO("Esperando repuesto", "Repuesto"),
    EN_REPARACION("En reparación", "Reparando"),
    LISTO("Listo para entrega", "Listo"),
    ENTREGADO("Entregado", "Entregado"),
    CANCELADO("Cancelado", "Cancelado");

    val isTerminal: Boolean
        get() = this == ENTREGADO || this == CANCELADO

    val isActive: Boolean
        get() = !isTerminal

    companion object {
        fun fromRaw(raw: String?): OrderStatus =
            entries.firstOrNull { it.name == raw } ?: RECIBIDO
    }
}

enum class OrderPriority(val label: String) {
    NORMAL("Normal"),
    URGENTE("Urgente");

    companion object {
        fun fromRaw(raw: String?): OrderPriority =
            entries.firstOrNull { it.name == raw } ?: NORMAL
    }
}

enum class PartCategory(val label: String, val suggestedSubcategories: List<String>) {
    ACCESORIOS(
        "Accesorios",
        listOf("SIM / Chips", "Cables", "Cargadores", "Fundas", "Micas / Vidrio", "Audífonos", "Adaptadores", "Memorias SD", "Recargas", "Otros")
    ),
    PANTALLAS(
        "Pantallas",
        listOf("OLED / Original", "Incell / Copia", "Touch / Cristal")
    ),
    BATERIAS(
        "Baterías",
        listOf("Original / OEM", "Genérica / Alta cap.")
    ),
    PINES_CARGA(
        "Pines de carga",
        listOf("Subplaca de carga", "Pin suelto (SMD)")
    ),
    CAMARAS(
        "Cámaras",
        listOf("Trasera", "Frontal", "Lente / Cristal")
    ),
    FLEX_PLACAS(
        "Flex / Placas",
        listOf("Flex de carga", "Flex botones", "Antena / Coaxial")
    ),
    HERRAMIENTAS(
        "Herramientas",
        listOf("Desarmadores / Pinzas", "Soldadura / Flux", "Pegamentos / Tapes")
    ),
    OTROS(
        "Otros",
        listOf("General", "Consumibles")
    );

    companion object {
        fun fromRaw(raw: String?): PartCategory =
            entries.firstOrNull { it.name == raw } ?: OTROS
    }
}

enum class PaymentMethod(val label: String) {
    EFECTIVO("Efectivo"),
    TARJETA("Tarjeta"),
    TRANSFERENCIA("Transferencia");

    companion object {
        fun fromRaw(raw: String?): PaymentMethod =
            entries.firstOrNull { it.name == raw } ?: EFECTIVO
    }
}

@Keep
@IgnoreExtraProperties
data class WorkshopProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val shopName: String = "Mi Taller CelFix",
    val phone: String = "",
    val address: String = "",
    val currency: String = "$",
    val defaultWarrantyDays: Long = 30L,
    val nextOrderNumber: Long = 1L,
    val nextSaleNumber: Long = 1L,
    val ticketFooter: String = "Gracias por confiar en nuestro taller. Presente este folio para reclamar garantía.",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Customer(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val phone: String = "",
    val email: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RepairOrder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val folio: String = "",
    val customerId: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val brand: String = "",
    val model: String = "",
    val color: String = "",
    val imei: String = "",
    val lockNote: String = "",
    val physicalCondition: String = "",
    val issue: String = "",
    val diagnosis: String = "",
    val techNotes: String = "",
    val estimatedDelivery: String = "",
    val status: String = OrderStatus.RECIBIDO.name,
    val priority: String = OrderPriority.NORMAL.name,
    val laborCost: Double = 0.0,
    val partsCost: Double = 0.0,
    val totalCost: Double = 0.0,
    val deposit: Double = 0.0,
    val warrantyDays: Long = 30L,
    val frontPhoto: String = "",
    val rearPhoto: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: OrderStatus get() = OrderStatus.fromRaw(status)
    val parsedPriority: OrderPriority get() = OrderPriority.fromRaw(priority)
    val balanceDue: Double get() = (totalCost - deposit).coerceAtLeast(0.0)
    val deviceTitle: String get() = "$brand $model".trim()
    val hasPhotos: Boolean get() = frontPhoto.isNotBlank() || rearPhoto.isNotBlank()
}

@Keep
@IgnoreExtraProperties
data class SparePart(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val category: String = PartCategory.OTROS.name,
    val subcategory: String = "",
    val sku: String = "",
    val compatibleModels: String = "",
    val supplier: String = "",
    val location: String = "",
    val quantity: Long = 0L,
    val minStock: Long = 2L,
    val costPrice: Double = 0.0,
    val salePrice: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedCategory: PartCategory get() = PartCategory.fromRaw(category)
    val lowStock: Boolean get() = quantity <= minStock
    val unitMargin: Double get() = (salePrice - costPrice).coerceAtLeast(0.0)
    val marginPercent: Int
        get() = if (costPrice > 0.0) (((salePrice - costPrice) / costPrice) * 100.0).toInt() else 0
    val categoryBadgeText: String
        get() = if (subcategory.isNotBlank()) "${parsedCategory.label} · $subcategory" else parsedCategory.label
}

@Keep
@IgnoreExtraProperties
data class Supplier(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val contactName: String = "",
    val phone: String = "",
    val email: String = "",
    val specialty: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SaleItem(
    val partId: String = "",
    val name: String = "",
    val category: String = PartCategory.ACCESORIOS.name,
    val subcategory: String = "",
    val quantity: Long = 1L,
    val unitPrice: Double = 0.0,
    val subtotal: Double = 0.0
)

@Keep
@IgnoreExtraProperties
data class PosSale(
    @DocumentId val id: String = "",
    val userId: String = "",
    val folio: String = "",
    val items: List<SaleItem> = emptyList(),
    val itemCount: Long = 0L,
    val totalAmount: Double = 0.0,
    val paymentMethod: String = PaymentMethod.EFECTIVO.name,
    val cashReceived: Double = 0.0,
    val changeDue: Double = 0.0,
    val customerName: String = "",
    val customerPhone: String = "",
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedPaymentMethod: PaymentMethod get() = PaymentMethod.fromRaw(paymentMethod)
}
