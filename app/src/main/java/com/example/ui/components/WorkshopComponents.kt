package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.HourglassBottom
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PriorityHigh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.OrderPriority
import com.example.data.OrderStatus
import com.example.data.PosSale
import com.example.data.RepairOrder
import com.example.data.WorkshopProfile
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import com.example.ui.theme.StatusCancelledBg
import com.example.ui.theme.StatusCancelledColor
import com.example.ui.theme.StatusDeliveredBg
import com.example.ui.theme.StatusDeliveredColor
import com.example.ui.theme.StatusDiagnosisBg
import com.example.ui.theme.StatusDiagnosisColor
import com.example.ui.theme.StatusReadyBg
import com.example.ui.theme.StatusReadyColor
import com.example.ui.theme.StatusReceivedBg
import com.example.ui.theme.StatusReceivedColor
import com.example.ui.theme.StatusRepairingBg
import com.example.ui.theme.StatusRepairingColor
import com.example.ui.theme.StatusWaitingBg
import com.example.ui.theme.StatusWaitingColor
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Locale

data class StatusColors(val content: Color, val container: Color, val icon: ImageVector)

fun OrderStatus.colors(): StatusColors = when (this) {
    OrderStatus.RECIBIDO -> StatusColors(StatusReceivedColor, StatusReceivedBg, Icons.Outlined.Inbox)
    OrderStatus.DIAGNOSTICO -> StatusColors(StatusDiagnosisColor, StatusDiagnosisBg, Icons.Outlined.Search)
    OrderStatus.ESPERANDO_REPUESTO -> StatusColors(StatusWaitingColor, StatusWaitingBg, Icons.Outlined.HourglassBottom)
    OrderStatus.EN_REPARACION -> StatusColors(StatusRepairingColor, StatusRepairingBg, Icons.Outlined.Build)
    OrderStatus.LISTO -> StatusColors(StatusReadyColor, StatusReadyBg, Icons.Outlined.CheckCircle)
    OrderStatus.ENTREGADO -> StatusColors(StatusDeliveredColor, StatusDeliveredBg, Icons.Outlined.PhoneAndroid)
    OrderStatus.CANCELADO -> StatusColors(StatusCancelledColor, StatusCancelledBg, Icons.Rounded.ErrorOutline)
}

fun formatMoney(amount: Double, currency: String = "$"): String {
    return String.format(Locale.US, "%s%.2f", currency, amount)
}

fun formatDateShort(timestamp: Timestamp?): String {
    val date = (timestamp ?: Timestamp.now()).toDate()
    val fmt = SimpleDateFormat("dd MMM, HH:mm", Locale.forLanguageTag("es"))
    return fmt.format(date)
}

fun dialPhone(context: Context, phone: String) {
    val clean = phone.filter { it.isDigit() || it == '+' }
    if (clean.isEmpty()) return
    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$clean"))
    runCatching { context.startActivity(intent) }
}

fun formatNextFolio(nextOrderNumber: Long): String {
    return String.format(Locale.US, "ORD-%04d", nextOrderNumber.coerceAtLeast(1L))
}

fun buildOrderReceiptText(order: RepairOrder, profile: WorkshopProfile?): String {
    val currency = profile?.currency ?: "$"
    val shopName = profile?.shopName ?: "Taller CelFix"
    val footer = profile?.ticketFooter ?: "Gracias por su preferencia."
    return buildString {
        appendLine("*$shopName*")
        if (!profile?.phone.isNullOrBlank()) appendLine("Tel: ${profile?.phone}")
        if (!profile?.address.isNullOrBlank()) appendLine("Dir: ${profile?.address}")
        appendLine("Comprobante de Servicio")
        appendLine("──────────────────")
        appendLine("*Folio:* ${order.folio}")
        appendLine("*Fecha:* ${formatDateShort(order.createdAt)}")
        appendLine("*Cliente:* ${order.customerName}")
        appendLine("*Equipo:* ${order.deviceTitle}${if (order.color.isNotBlank()) " (${order.color})" else ""}")
        if (order.imei.isNotBlank()) appendLine("*IMEI:* ${order.imei}")
        if (order.physicalCondition.isNotBlank()) appendLine("*Estado físico:* ${order.physicalCondition}")
        appendLine("*Falla:* ${order.issue}")
        if (order.diagnosis.isNotBlank()) appendLine("*Diagnóstico:* ${order.diagnosis}")
        appendLine("*Estado:* ${order.parsedStatus.label}")
        if (order.estimatedDelivery.isNotBlank()) appendLine("*Entrega est.:* ${order.estimatedDelivery}")
        appendLine("──────────────────")
        appendLine("*Total:* ${formatMoney(order.totalCost, currency)}")
        appendLine("*Adelanto / Abono:* ${formatMoney(order.deposit, currency)}")
        appendLine("*Saldo pendiente:* ${formatMoney(order.balanceDue, currency)}")
        appendLine("*Garantía:* ${order.warrantyDays} días")
        appendLine()
        append(footer)
    }
}

fun shareOrderReceipt(context: Context, order: RepairOrder, profile: WorkshopProfile?) {
    val shopName = profile?.shopName ?: "Taller CelFix"
    val text = buildOrderReceiptText(order, profile)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Orden ${order.folio} - $shopName")
        putExtra(Intent.EXTRA_TEXT, text)
    }
    runCatching { context.startActivity(Intent.createChooser(intent, "Compartir comprobante")) }
}

fun buildWhatsAppPhoneDigits(phone: String, countryCode: String = ""): String {
    val trimmed = phone.trim()
    val rawDigits = trimmed.filter { it.isDigit() }
    if (rawDigits.isEmpty()) return ""
    if (trimmed.startsWith("+")) return rawDigits
    val codeDigits = countryCode.filter { it.isDigit() }
    return if (codeDigits.isNotEmpty() && !rawDigits.startsWith(codeDigits)) {
        "$codeDigits$rawDigits"
    } else {
        rawDigits
    }
}

fun openWhatsAppWithOrder(
    context: Context,
    order: RepairOrder,
    profile: WorkshopProfile?,
    countryCode: String = ""
) {
    val message = buildOrderReceiptText(order, profile)
    val encodedText = Uri.encode(message)
    val phoneDigits = buildWhatsAppPhoneDigits(order.customerPhone, countryCode)
    val url = if (phoneDigits.isNotEmpty()) {
        "https://api.whatsapp.com/send?phone=$phoneDigits&text=$encodedText"
    } else {
        "https://api.whatsapp.com/send?text=$encodedText"
    }
    val uri = Uri.parse(url)

    val waPackages = listOf("com.whatsapp", "com.whatsapp.w4b")
    for (pkg in waPackages) {
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            setPackage(pkg)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(intent) }.isSuccess) return
    }

    val waMeUrl = if (phoneDigits.isNotEmpty()) {
        "https://wa.me/$phoneDigits?text=$encodedText"
    } else {
        "https://wa.me/?text=$encodedText"
    }
    val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(waMeUrl)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    if (runCatching { context.startActivity(webIntent) }.isSuccess) return

    shareOrderReceipt(context, order, profile)
}

fun buildSaleReceiptText(sale: PosSale, profile: WorkshopProfile?): String {
    val currency = profile?.currency ?: "$"
    val shopName = profile?.shopName ?: "Taller CelFix"
    val footer = profile?.ticketFooter ?: "Gracias por su compra."
    return buildString {
        appendLine("*$shopName*")
        if (!profile?.phone.isNullOrBlank()) appendLine("Tel: ${profile?.phone}")
        if (!profile?.address.isNullOrBlank()) appendLine("Dir: ${profile?.address}")
        appendLine("Comprobante de Venta")
        appendLine("──────────────────")
        appendLine("*Folio:* ${sale.folio}")
        appendLine("*Fecha:* ${formatDateShort(sale.createdAt)}")
        if (sale.customerName.isNotBlank()) appendLine("*Cliente:* ${sale.customerName}")
        appendLine("──────────────────")
        sale.items.forEach { item ->
            appendLine("${item.quantity}x ${item.name} — ${formatMoney(item.subtotal, currency)}")
        }
        appendLine("──────────────────")
        appendLine("*Total:* ${formatMoney(sale.totalAmount, currency)}")
        appendLine("*Pago:* ${sale.parsedPaymentMethod.label}")
        if (sale.cashReceived > 0.0) {
            appendLine("*Recibido:* ${formatMoney(sale.cashReceived, currency)}")
            appendLine("*Cambio:* ${formatMoney(sale.changeDue, currency)}")
        }
        if (sale.notes.isNotBlank()) appendLine("*Notas:* ${sale.notes}")
        appendLine()
        append(footer)
    }
}

fun shareSaleReceipt(context: Context, sale: PosSale, profile: WorkshopProfile?) {
    val shopName = profile?.shopName ?: "Taller CelFix"
    val text = buildSaleReceiptText(sale, profile)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Venta ${sale.folio} - $shopName")
        putExtra(Intent.EXTRA_TEXT, text)
    }
    runCatching { context.startActivity(Intent.createChooser(intent, "Compartir ticket de venta")) }
}

fun openWhatsAppWithSale(
    context: Context,
    sale: PosSale,
    profile: WorkshopProfile?,
    countryCode: String = ""
) {
    val message = buildSaleReceiptText(sale, profile)
    val encodedText = Uri.encode(message)
    val phoneDigits = buildWhatsAppPhoneDigits(sale.customerPhone, countryCode)
    val url = if (phoneDigits.isNotEmpty()) {
        "https://api.whatsapp.com/send?phone=$phoneDigits&text=$encodedText"
    } else {
        "https://api.whatsapp.com/send?text=$encodedText"
    }
    val uri = Uri.parse(url)

    for (pkg in listOf("com.whatsapp", "com.whatsapp.w4b")) {
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            setPackage(pkg)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (runCatching { context.startActivity(intent) }.isSuccess) return
    }

    val waMeUrl = if (phoneDigits.isNotEmpty()) {
        "https://wa.me/$phoneDigits?text=$encodedText"
    } else {
        "https://wa.me/?text=$encodedText"
    }
    val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(waMeUrl)).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    if (runCatching { context.startActivity(webIntent) }.isSuccess) return

    shareSaleReceipt(context, sale, profile)
}


@Composable
fun StatusPill(
    status: OrderStatus,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = status.colors()
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = colors.container,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 8.dp else 10.dp,
                vertical = if (compact) 3.dp else 4.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(colors.content)
            )
            Text(
                text = if (compact) status.shortLabel else status.label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.content,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun FolioBadge(folio: String, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier
    ) {
        Text(
            text = folio.ifBlank { "ORD-...." },
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun PriorityBadge(priority: OrderPriority, modifier: Modifier = Modifier) {
    if (priority != OrderPriority.URGENTE) return
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = StatusCancelledBg,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.PriorityHigh,
                contentDescription = "Prioridad urgente",
                tint = StatusCancelledColor,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = "URGENTE",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = StatusCancelledColor
            )
        }
    }
}

@Composable
fun SearchInputField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    testTag: String,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        placeholder = {
            Text(
                placeholder,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        },
        leadingIcon = {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = "Buscar",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        trailingIcon = {
            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Limpiar búsqueda",
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = MaterialTheme.colorScheme.surface,
            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag(testTag)
    )
}

@Composable
fun KpiCard(
    title: String,
    value: String,
    subtitle: String? = null,
    accentColor: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accentColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = value,
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun OrderSummaryCard(
    order: RepairOrder,
    currency: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val status = order.parsedStatus
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (order.parsedPriority == OrderPriority.URGENTE && status.isActive) 1.5.dp else 1.dp,
            color = if (order.parsedPriority == OrderPriority.URGENTE && status.isActive) {
                StatusCancelledColor.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("order_card_${order.folio}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FolioBadge(order.folio)
                    PriorityBadge(order.parsedPriority)
                }
                StatusPill(status, compact = true)
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = order.deviceTitle.ifBlank { "Equipo sin especificar" },
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = order.issue,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = order.customerName,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = formatDateShort(order.createdAt),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = formatMoney(order.totalCost, currency),
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (order.balanceDue > 0.01) {
                        Text(
                            text = "Saldo: ${formatMoney(order.balanceDue, currency)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = StatusWaitingColor
                        )
                    } else if (order.totalCost > 0.0) {
                        Text(
                            text = "Pagado",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = StatusReadyColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyOrdersBanner(
    title: String,
    message: String,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_empty_orders_1798599247196)
    } else null

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AsyncImage(
                model = R.drawable.img_empty_orders_1798599247196,
                contentDescription = "Ilustración de estación de reparación de celulares",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .aspectRatio(4f / 3f)
                    .clip(RoundedCornerShape(16.dp))
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("empty_state_action_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Bolt,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(actionLabel)
            }
        }
    }
}

@Composable
fun ErrorRetryCard(
    message: String,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
        }
    }
}
