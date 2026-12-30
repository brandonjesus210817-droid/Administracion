package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Backspace
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.AppLockManager
import com.example.data.AppLockSettings
import com.example.data.LockMode
import com.example.ui.theme.SpaceGroteskFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun AppLockScreen(
    settings: AppLockSettings,
    canUseBiometric: Boolean,
    appLockManager: AppLockManager,
    onRequestBiometric: (onSuccess: () -> Unit, onError: (String) -> Unit) -> Unit,
    onUnlocked: () -> Unit,
    onResetAndSignOut: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var input by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isVerifying by remember { mutableStateOf(false) }
    var showForgotDialog by remember { mutableStateOf(false) }
    var remainingCooldownSec by remember(settings.lockedUntilMs) {
        mutableLongStateOf(((settings.lockedUntilMs - System.currentTimeMillis()) / 1000L).coerceAtLeast(0L))
    }

    LaunchedEffect(settings.lockedUntilMs) {
        while (true) {
            val left = ((settings.lockedUntilMs - System.currentTimeMillis()) / 1000L).coerceAtLeast(0L)
            remainingCooldownSec = left
            if (left <= 0L) break
            delay(500L)
        }
    }

    val biometricAllowed = settings.biometricEnabled && canUseBiometric && remainingCooldownSec <= 0L

    LaunchedEffect(biometricAllowed) {
        if (biometricAllowed) {
            withFrameNanos { }
            delay(250L)
            onRequestBiometric(
                {
                    scope.launch { appLockManager.resetFailedAttempts() }
                    onUnlocked()
                },
                { err -> errorMessage = err }
            )
        }
    }

    fun submitSecret() {
        if (isVerifying || remainingCooldownSec > 0L) return
        if (input.isEmpty()) {
            errorMessage = if (settings.mode == LockMode.PIN) "Ingresa tu PIN" else "Ingresa tu contraseña"
            return
        }
        isVerifying = true
        errorMessage = null
        scope.launch {
            val ok = appLockManager.verifySecret(input)
            isVerifying = false
            if (ok) {
                input = ""
                onUnlocked()
            } else {
                input = ""
                errorMessage = "Credencial incorrecta. Intenta de nuevo."
            }
        }
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxSize()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Header
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(top = 24.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = "Aplicación bloqueada",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(34.dp)
                    )
                }
                Text(
                    text = "CelFix bloqueado",
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = if (remainingCooldownSec > 0L) {
                        "Demasiados intentos. Espera ${remainingCooldownSec}s para reintentar."
                    } else if (biometricAllowed) {
                        "Usa tu huella, rostro o ingresa tu ${if (settings.mode == LockMode.PIN) "PIN" else "contraseña"}."
                    } else {
                        "Ingresa tu ${if (settings.mode == LockMode.PIN) "PIN de acceso" else "contraseña de acceso"}."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (remainingCooldownSec > 0L) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }

            // Input area (PIN keypad OR Password field)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.widthIn(max = 360.dp)
            ) {
                if (settings.mode == LockMode.PIN) {
                    val dotCount = maxOf(4, input.length).coerceAtMost(8)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 8.dp)
                    ) {
                        repeat(dotCount) { idx ->
                            val filled = idx < input.length
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (filled) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    .border(
                                        width = 1.5.dp,
                                        color = if (filled) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outlineVariant,
                                        shape = CircleShape
                                    )
                            )
                        }
                    }

                    if (!errorMessage.isNullOrBlank()) {
                        Text(
                            text = errorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center
                        )
                    }

                    NumericKeypad(
                        enabled = remainingCooldownSec <= 0L && !isVerifying,
                        showBiometric = biometricAllowed,
                        onDigit = { digit ->
                            if (input.length < 8) {
                                errorMessage = null
                                input += digit
                            }
                        },
                        onBackspace = {
                            if (input.isNotEmpty()) {
                                input = input.dropLast(1)
                            }
                        },
                        onBiometric = {
                            errorMessage = null
                            onRequestBiometric(
                                {
                                    scope.launch { appLockManager.resetFailedAttempts() }
                                    onUnlocked()
                                },
                                { err -> errorMessage = err }
                            )
                        }
                    )

                    Button(
                        onClick = ::submitSecret,
                        enabled = input.length >= 4 && remainingCooldownSec <= 0L && !isVerifying,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("lock_unlock_button")
                    ) {
                        Text("Desbloquear")
                    }
                } else {
                    OutlinedTextField(
                        value = input,
                        onValueChange = {
                            errorMessage = null
                            input = it
                        },
                        enabled = remainingCooldownSec <= 0L && !isVerifying,
                        label = { Text("Contraseña") },
                        singleLine = true,
                        visualTransformation = if (passwordVisible) VisualTransformation.None
                        else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Outlined.VisibilityOff
                                    else Icons.Outlined.Visibility,
                                    contentDescription = if (passwordVisible) "Ocultar contraseña" else "Mostrar contraseña"
                                )
                            }
                        },
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Password,
                            imeAction = ImeAction.Done
                        ),
                        keyboardActions = KeyboardActions(onDone = { submitSecret() }),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("lock_password_input")
                    )

                    if (!errorMessage.isNullOrBlank()) {
                        Text(
                            text = errorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center
                        )
                    }

                    Button(
                        onClick = ::submitSecret,
                        enabled = input.isNotEmpty() && remainingCooldownSec <= 0L && !isVerifying,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("lock_unlock_button")
                    ) {
                        Text("Desbloquear")
                    }

                    if (biometricAllowed) {
                        OutlinedButton(
                            onClick = {
                                errorMessage = null
                                onRequestBiometric(
                                    {
                                        scope.launch { appLockManager.resetFailedAttempts() }
                                        onUnlocked()
                                    },
                                    { err -> errorMessage = err }
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("lock_biometric_button")
                        ) {
                            Icon(Icons.Outlined.Fingerprint, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Usar huella / rostro")
                        }
                    }
                }
            }

            // Recovery option
            TextButton(
                onClick = { showForgotDialog = true },
                modifier = Modifier.testTag("lock_forgot_button")
            ) {
                Text(
                    "¿Olvidaste tu acceso? Cerrar sesión",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (showForgotDialog) {
        AlertDialog(
            onDismissRequest = { showForgotDialog = false },
            title = { Text("Restablecer acceso") },
            text = {
                Text("Se cerrará tu sesión de Google y se desactivará el bloqueo local. Tus órdenes, inventario y clientes seguirán seguros en la nube.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showForgotDialog = false
                        onResetAndSignOut()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Cerrar sesión") }
            },
            dismissButton = {
                TextButton(onClick = { showForgotDialog = false }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun NumericKeypad(
    enabled: Boolean,
    showBiometric: Boolean,
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
    onBiometric: () -> Unit
) {
    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9")
    )
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                row.forEach { digit ->
                    KeypadButton(
                        label = digit,
                        enabled = enabled,
                        onClick = { onDigit(digit) }
                    )
                }
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier.size(68.dp),
                contentAlignment = Alignment.Center
            ) {
                if (showBiometric) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier
                            .size(68.dp)
                            .clip(CircleShape)
                            .clickable(enabled = enabled, onClick = onBiometric)
                            .testTag("lock_keypad_biometric")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Fingerprint,
                                contentDescription = "Desbloquear con biometría",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                }
            }
            KeypadButton(
                label = "0",
                enabled = enabled,
                onClick = { onDigit("0") }
            )
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                modifier = Modifier
                    .size(68.dp)
                    .clip(CircleShape)
                    .clickable(enabled = enabled, onClick = onBackspace)
                    .testTag("lock_keypad_backspace")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Backspace,
                        contentDescription = "Borrar dígito",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun KeypadButton(
    label: String,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = Modifier
            .size(68.dp)
            .clip(CircleShape)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
            .clickable(enabled = enabled, onClick = onClick)
            .testTag("lock_key_$label")
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
