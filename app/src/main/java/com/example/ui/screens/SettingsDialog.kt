package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.AppLockManager
import com.example.data.AppLockSettings
import com.example.data.LockMode
import com.example.data.WorkshopProfile
import com.example.ui.theme.SpaceGroteskFontFamily
import kotlinx.coroutines.launch

private val CURRENCY_OPTIONS = listOf("$", "Q", "S/", "€", "Bs", "RD$")

@Composable
fun SettingsDialog(
    profile: WorkshopProfile?,
    userEmail: String?,
    isSaving: Boolean,
    appLockSettings: AppLockSettings,
    canUseBiometric: Boolean,
    appLockManager: AppLockManager,
    onLockNow: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (
        shopName: String,
        phone: String,
        address: String,
        currency: String,
        defaultWarrantyDays: Long,
        ticketFooter: String
    ) -> Unit,
    onSignOut: () -> Unit
) {
    var shopName by remember(profile) { mutableStateOf(profile?.shopName ?: "Mi Taller CelFix") }
    var phone by remember(profile) { mutableStateOf(profile?.phone.orEmpty()) }
    var address by remember(profile) { mutableStateOf(profile?.address.orEmpty()) }
    var currency by remember(profile) { mutableStateOf(profile?.currency ?: "$") }
    var warrantyText by remember(profile) { mutableStateOf((profile?.defaultWarrantyDays ?: 30L).toString()) }
    var footer by remember(profile) {
        mutableStateOf(
            profile?.ticketFooter
                ?: "Gracias por confiar en nuestro taller. Presente este folio para garantía."
        )
    }
    var showSecurityDialog by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                "Configuración del taller",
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
                // Security summary card
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (appLockSettings.isActivelyProtecting) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                        }
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Security,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Seguridad de acceso",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                                Text(
                                    text = if (appLockSettings.isActivelyProtecting) {
                                        val bioLabel = if (appLockSettings.biometricEnabled && canUseBiometric) " + Biometría" else ""
                                        "Activo · ${appLockSettings.mode.label}$bioLabel"
                                    } else {
                                        "Desactivado · Protege tu app con PIN o huella"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showSecurityDialog = true },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("open_security_setup_button")
                            ) {
                                Text(if (appLockSettings.isActivelyProtecting) "Gestionar" else "Configurar")
                            }
                            if (appLockSettings.isActivelyProtecting) {
                                OutlinedButton(
                                    onClick = {
                                        onDismiss()
                                        onLockNow()
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.testTag("lock_now_button")
                                ) {
                                    Icon(Icons.Outlined.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Bloquear")
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                OutlinedTextField(
                    value = shopName,
                    onValueChange = { shopName = it },
                    label = { Text("Nombre del taller") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Teléfono del taller") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Dirección") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "Moneda",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CURRENCY_OPTIONS.forEach { sym ->
                        FilterChip(
                            selected = currency == sym,
                            onClick = { currency = sym },
                            label = { Text(sym) }
                        )
                    }
                }
                OutlinedTextField(
                    value = warrantyText,
                    onValueChange = { warrantyText = it },
                    label = { Text("Garantía por defecto (días)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = footer,
                    onValueChange = { footer = it },
                    label = { Text("Pie de comprobante") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                if (!userEmail.isNullOrBlank()) {
                    Text(
                        text = "Cuenta: $userEmail",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = onSignOut,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Cerrar sesión")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (shopName.isNotBlank()) {
                        onSave(
                            shopName,
                            phone,
                            address,
                            currency,
                            warrantyText.toLongOrNull() ?: 30L,
                            footer
                        )
                    }
                },
                enabled = !isSaving
            ) { Text("Guardar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        }
    )

    if (showSecurityDialog) {
        SecuritySetupDialog(
            settings = appLockSettings,
            canUseBiometric = canUseBiometric,
            appLockManager = appLockManager,
            onDismiss = { showSecurityDialog = false }
        )
    }
}

@Composable
private fun SecuritySetupDialog(
    settings: AppLockSettings,
    canUseBiometric: Boolean,
    appLockManager: AppLockManager,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var mode by remember { mutableStateOf(settings.mode) }
    var currentSecret by remember { mutableStateOf("") }
    var secret by remember { mutableStateOf("") }
    var confirmSecret by remember { mutableStateOf("") }
    var biometricEnabled by remember { mutableStateOf(settings.biometricEnabled && canUseBiometric) }
    var lockOnBg by remember { mutableStateOf(settings.lockOnBackground) }
    var error by remember { mutableStateOf<String?>(null) }
    var isWorking by remember { mutableStateOf(false) }

    val hasExisting = settings.isActivelyProtecting

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (hasExisting) "Gestionar seguridad" else "Configurar bloqueo",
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
                if (hasExisting) {
                    OutlinedTextField(
                        value = currentSecret,
                        onValueChange = {
                            error = null
                            currentSecret = it
                        },
                        label = { Text("PIN / contraseña actual (para cambiar o desactivar)") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = if (settings.mode == LockMode.PIN) KeyboardType.NumberPassword
                            else KeyboardType.Password
                        ),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Text("Tipo de clave", style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LockMode.entries.forEach { m ->
                        FilterChip(
                            selected = mode == m,
                            onClick = {
                                mode = m
                                secret = ""
                                confirmSecret = ""
                                error = null
                            },
                            label = { Text(m.label) },
                            modifier = Modifier.testTag("security_mode_${m.name}")
                        )
                    }
                }

                OutlinedTextField(
                    value = secret,
                    onValueChange = { value ->
                        error = null
                        secret = if (mode == LockMode.PIN) value.filter { it.isDigit() }.take(8) else value.take(32)
                    },
                    label = {
                        Text(
                            when {
                                hasExisting -> "Nuevo ${mode.label.lowercase()} (opcional)"
                                mode == LockMode.PIN -> "PIN (4 a 8 dígitos)"
                                else -> "Contraseña (mín. 4 caracteres)"
                            }
                        )
                    },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = if (mode == LockMode.PIN) KeyboardType.NumberPassword
                        else KeyboardType.Password
                    ),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("security_secret_input")
                )

                if (!hasExisting || secret.isNotEmpty()) {
                    OutlinedTextField(
                        value = confirmSecret,
                        onValueChange = { value ->
                            error = null
                            confirmSecret = if (mode == LockMode.PIN) value.filter { it.isDigit() }.take(8) else value.take(32)
                        },
                        label = { Text("Confirmar ${mode.label.lowercase()}") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(
                            keyboardType = if (mode == LockMode.PIN) KeyboardType.NumberPassword
                            else KeyboardType.Password
                        ),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("security_confirm_input")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Huella o reconocimiento facial", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            if (canUseBiometric) "Permitir desbloqueo biométrico rápido"
                            else "No hay biometría configurada en este dispositivo",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = biometricEnabled && canUseBiometric,
                        onCheckedChange = { biometricEnabled = it },
                        enabled = canUseBiometric,
                        modifier = Modifier.testTag("security_biometric_switch")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Bloquear al salir de la app", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "Pide clave al volver de segundo plano",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = lockOnBg,
                        onCheckedChange = { lockOnBg = it },
                        modifier = Modifier.testTag("security_bg_switch")
                    )
                }

                if (hasExisting) {
                    OutlinedButton(
                        onClick = {
                            if (currentSecret.isEmpty()) {
                                error = "Ingresa tu clave actual para desactivar el bloqueo."
                                return@OutlinedButton
                            }
                            isWorking = true
                            scope.launch {
                                val ok = appLockManager.verifySecret(currentSecret)
                                if (ok) {
                                    appLockManager.disableAndClearLock()
                                    isWorking = false
                                    onDismiss()
                                } else {
                                    isWorking = false
                                    error = "La clave actual no es correcta."
                                }
                            }
                        },
                        enabled = !isWorking,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("security_disable_button")
                    ) {
                        Text("Desactivar bloqueo")
                    }
                }

                if (!error.isNullOrBlank()) {
                    Text(
                        text = error.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val changingSecret = !hasExisting || secret.isNotEmpty()
                    if (changingSecret) {
                        if (secret.length < 4) {
                            error = if (mode == LockMode.PIN) "El PIN debe tener al menos 4 dígitos."
                            else "La contraseña debe tener al menos 4 caracteres."
                            return@Button
                        }
                        if (secret != confirmSecret) {
                            error = "Las claves no coinciden."
                            return@Button
                        }
                    }

                    isWorking = true
                    scope.launch {
                        if (hasExisting && changingSecret) {
                            if (currentSecret.isEmpty() || !appLockManager.verifySecret(currentSecret)) {
                                isWorking = false
                                error = "Ingresa tu clave actual correcta para cambiarla."
                                return@launch
                            }
                        }
                        if (changingSecret) {
                            appLockManager.saveLockConfiguration(mode, secret, biometricEnabled && canUseBiometric, lockOnBg)
                        } else {
                            appLockManager.updatePreferences(biometricEnabled && canUseBiometric, lockOnBg)
                        }
                        isWorking = false
                        onDismiss()
                    }
                },
                enabled = !isWorking,
                modifier = Modifier.testTag("security_save_button")
            ) {
                Text("Guardar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}
