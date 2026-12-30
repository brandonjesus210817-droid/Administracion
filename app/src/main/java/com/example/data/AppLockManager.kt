package com.example.data

import android.content.Context
import android.util.Base64
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.fragment.app.FragmentActivity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.security.MessageDigest
import java.security.SecureRandom

private val Context.appLockDataStore: DataStore<Preferences> by preferencesDataStore(name = "celfix_app_lock")

enum class LockMode(val label: String) {
    PIN("PIN numérico"),
    PASSWORD("Contraseña");

    companion object {
        fun fromRaw(raw: String?): LockMode =
            entries.firstOrNull { it.name == raw } ?: PIN
    }
}

data class AppLockSettings(
    val isLoaded: Boolean = false,
    val isEnabled: Boolean = false,
    val mode: LockMode = LockMode.PIN,
    val biometricEnabled: Boolean = false,
    val lockOnBackground: Boolean = true,
    val hasCredential: Boolean = false,
    val failedAttempts: Int = 0,
    val lockedUntilMs: Long = 0L
) {
    val isActivelyProtecting: Boolean
        get() = isEnabled && hasCredential
}

class AppLockManager(private val context: Context) {

    companion object {
        private val KEY_ENABLED = booleanPreferencesKey("lock_enabled")
        private val KEY_MODE = stringPreferencesKey("lock_mode")
        private val KEY_BIOMETRIC = booleanPreferencesKey("biometric_enabled")
        private val KEY_LOCK_ON_BG = booleanPreferencesKey("lock_on_background")
        private val KEY_HASH = stringPreferencesKey("credential_hash")
        private val KEY_SALT = stringPreferencesKey("credential_salt")
        private val KEY_FAILED_ATTEMPTS = intPreferencesKey("failed_attempts")
        private val KEY_LOCKED_UNTIL = longPreferencesKey("locked_until_ms")

        private const val MAX_FAILED_ATTEMPTS = 5
        private const val COOLDOWN_MS = 30_000L

        fun showBiometricPrompt(
            activity: FragmentActivity,
            title: String = "Desbloquear CelFix",
            subtitle: String = "Usa tu huella digital o reconocimiento facial",
            negativeButtonText: String = "Usar PIN / contraseña",
            onSuccess: () -> Unit,
            onError: (String) -> Unit
        ) {
            val executor = ContextCompat.getMainExecutor(activity)
            val callback = object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    if (errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON &&
                        errorCode != BiometricPrompt.ERROR_USER_CANCELED
                    ) {
                        onError(errString.toString())
                    }
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    onError("No se reconoció tu biometría. Intenta de nuevo.")
                }
            }

            val prompt = BiometricPrompt(activity, executor, callback)
            val info = BiometricPrompt.PromptInfo.Builder()
                .setTitle(title)
                .setSubtitle(subtitle)
                .setAllowedAuthenticators(
                    BiometricManager.Authenticators.BIOMETRIC_STRONG or
                        BiometricManager.Authenticators.BIOMETRIC_WEAK
                )
                .setNegativeButtonText(negativeButtonText)
                .build()

            runCatching { prompt.authenticate(info) }.onFailure {
                onError("No se pudo iniciar la autenticación biométrica.")
            }
        }
    }

    val settingsFlow: Flow<AppLockSettings> = context.appLockDataStore.data.map { prefs ->
        val hash = prefs[KEY_HASH].orEmpty()
        val salt = prefs[KEY_SALT].orEmpty()
        AppLockSettings(
            isLoaded = true,
            isEnabled = prefs[KEY_ENABLED] ?: false,
            mode = LockMode.fromRaw(prefs[KEY_MODE]),
            biometricEnabled = prefs[KEY_BIOMETRIC] ?: false,
            lockOnBackground = prefs[KEY_LOCK_ON_BG] ?: true,
            hasCredential = hash.isNotBlank() && salt.isNotBlank(),
            failedAttempts = prefs[KEY_FAILED_ATTEMPTS] ?: 0,
            lockedUntilMs = prefs[KEY_LOCKED_UNTIL] ?: 0L
        )
    }

    fun isBiometricAvailable(): Boolean {
        val manager = BiometricManager.from(context)
        val result = manager.canAuthenticate(
            BiometricManager.Authenticators.BIOMETRIC_STRONG or
                BiometricManager.Authenticators.BIOMETRIC_WEAK
        )
        return result == BiometricManager.BIOMETRIC_SUCCESS
    }

    suspend fun saveLockConfiguration(
        mode: LockMode,
        newSecret: String,
        biometricEnabled: Boolean,
        lockOnBackground: Boolean
    ) {
        val saltBytes = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val saltB64 = Base64.encodeToString(saltBytes, Base64.NO_WRAP)
        val hashB64 = hashSecret(newSecret, saltBytes)

        context.appLockDataStore.edit { prefs ->
            prefs[KEY_ENABLED] = true
            prefs[KEY_MODE] = mode.name
            prefs[KEY_BIOMETRIC] = biometricEnabled
            prefs[KEY_LOCK_ON_BG] = lockOnBackground
            prefs[KEY_SALT] = saltB64
            prefs[KEY_HASH] = hashB64
            prefs[KEY_FAILED_ATTEMPTS] = 0
            prefs[KEY_LOCKED_UNTIL] = 0L
        }
    }

    suspend fun updatePreferences(
        biometricEnabled: Boolean,
        lockOnBackground: Boolean
    ) {
        context.appLockDataStore.edit { prefs ->
            prefs[KEY_BIOMETRIC] = biometricEnabled
            prefs[KEY_LOCK_ON_BG] = lockOnBackground
        }
    }

    suspend fun disableAndClearLock() {
        context.appLockDataStore.edit { prefs ->
            prefs[KEY_ENABLED] = false
            prefs[KEY_BIOMETRIC] = false
            prefs.remove(KEY_HASH)
            prefs.remove(KEY_SALT)
            prefs[KEY_FAILED_ATTEMPTS] = 0
            prefs[KEY_LOCKED_UNTIL] = 0L
        }
    }

    suspend fun verifySecret(candidate: String): Boolean {
        var matched = false
        context.appLockDataStore.edit { prefs ->
            val lockedUntil = prefs[KEY_LOCKED_UNTIL] ?: 0L
            val now = System.currentTimeMillis()
            if (now < lockedUntil) {
                matched = false
                return@edit
            }
            val savedSalt = prefs[KEY_SALT].orEmpty()
            val savedHash = prefs[KEY_HASH].orEmpty()
            if (savedSalt.isBlank() || savedHash.isBlank()) {
                matched = true
                return@edit
            }
            val saltBytes = runCatching { Base64.decode(savedSalt, Base64.NO_WRAP) }.getOrNull()
            val candidateHash = if (saltBytes != null) hashSecret(candidate, saltBytes) else ""
            if (MessageDigest.isEqual(
                    candidateHash.toByteArray(Charsets.UTF_8),
                    savedHash.toByteArray(Charsets.UTF_8)
                )
            ) {
                matched = true
                prefs[KEY_FAILED_ATTEMPTS] = 0
                prefs[KEY_LOCKED_UNTIL] = 0L
            } else {
                val nextAttempts = (prefs[KEY_FAILED_ATTEMPTS] ?: 0) + 1
                if (nextAttempts >= MAX_FAILED_ATTEMPTS) {
                    prefs[KEY_FAILED_ATTEMPTS] = 0
                    prefs[KEY_LOCKED_UNTIL] = now + COOLDOWN_MS
                } else {
                    prefs[KEY_FAILED_ATTEMPTS] = nextAttempts
                }
                matched = false
            }
        }
        return matched
    }

    suspend fun resetFailedAttempts() {
        context.appLockDataStore.edit { prefs ->
            prefs[KEY_FAILED_ATTEMPTS] = 0
            prefs[KEY_LOCKED_UNTIL] = 0L
        }
    }

    private fun hashSecret(secret: String, salt: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(salt)
        val hashed = digest.digest(secret.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(hashed, Base64.NO_WRAP)
    }
}
