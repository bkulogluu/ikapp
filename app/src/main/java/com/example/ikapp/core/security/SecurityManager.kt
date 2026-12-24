package com.example.ikapp.core.security

import android.app.Activity
import android.content.Context
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import android.view.WindowManager
import com.example.ikapp.core.model.SecuritySettings
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Uygulama içi kilit güvenliği: tuzlanmış SHA-256 PIN doğrulama,
 * sabit zamanlı karşılaştırma, biyometrik prompt ve FLAG_SECURE yönetimi.
 */
object PinCrypto {
    private val random = SecureRandom()

    fun generateSalt(): String {
        val bytes = ByteArray(16)
        random.nextBytes(bytes)
        return encodeBytes(bytes)
    }

    fun hashPin(pin: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val salted = "$salt:$pin".toByteArray(Charsets.UTF_8)
        // Basit iterasyonlu güçlendirme
        var hash = digest.digest(salted)
        repeat(2048) {
            digest.reset()
            hash = digest.digest(hash + salt.toByteArray(Charsets.UTF_8))
        }
        return encodeBytes(hash)
    }

    fun verifyPin(pin: String, salt: String, expectedHash: String): Boolean {
        val actual = hashPin(pin, salt).toByteArray(Charsets.UTF_8)
        val expected = expectedHash.toByteArray(Charsets.UTF_8)
        return MessageDigest.isEqual(actual, expected)
    }

    private fun encodeBytes(bytes: ByteArray): String {
        val hex = CharArray(bytes.size * 2)
        val chars = "0123456789abcdef"
        for (i in bytes.indices) {
            val v = bytes[i].toInt() and 0xFF
            hex[i * 2] = chars[v ushr 4]
            hex[i * 2 + 1] = chars[v and 0x0F]
        }
        return String(hex)
    }
}

class SecurityManager(private val context: Context) {

    private val prefs = context.getSharedPreferences("ikapp_security", Context.MODE_PRIVATE)
    private var lastBackgroundedAt: Long = 0L

    fun loadSettings(): SecuritySettings {
        val hasPin = !prefs.getString(KEY_PIN_HASH, null).isNullOrEmpty()
        return SecuritySettings(
            isLockEnabled = prefs.getBoolean(KEY_LOCK_ENABLED, false) && hasPin,
            hasPin = hasPin,
            isBiometricEnabled = prefs.getBoolean(KEY_BIOMETRIC_ENABLED, false),
            isScreenshotBlocked = prefs.getBoolean(KEY_SCREENSHOT_BLOCKED, false),
            autoLockSeconds = prefs.getInt(KEY_AUTO_LOCK_SECONDS, 30)
        )
    }

    fun savePin(pin: String): SecuritySettings {
        val salt = PinCrypto.generateSalt()
        val hash = PinCrypto.hashPin(pin, salt)
        prefs.edit()
            .putString(KEY_PIN_SALT, salt)
            .putString(KEY_PIN_HASH, hash)
            .putBoolean(KEY_LOCK_ENABLED, true)
            .apply()
        return loadSettings()
    }

    fun verifyPin(pin: String): Boolean {
        val salt = prefs.getString(KEY_PIN_SALT, null) ?: return false
        val expected = prefs.getString(KEY_PIN_HASH, null) ?: return false
        return PinCrypto.verifyPin(pin, salt, expected)
    }

    fun disableLock(): SecuritySettings {
        prefs.edit()
            .remove(KEY_PIN_SALT)
            .remove(KEY_PIN_HASH)
            .putBoolean(KEY_LOCK_ENABLED, false)
            .putBoolean(KEY_BIOMETRIC_ENABLED, false)
            .apply()
        return loadSettings()
    }

    fun setBiometricEnabled(enabled: Boolean): SecuritySettings {
        prefs.edit().putBoolean(KEY_BIOMETRIC_ENABLED, enabled).apply()
        return loadSettings()
    }

    fun setScreenshotBlocked(blocked: Boolean): SecuritySettings {
        prefs.edit().putBoolean(KEY_SCREENSHOT_BLOCKED, blocked).apply()
        return loadSettings()
    }

    fun setAutoLockSeconds(seconds: Int): SecuritySettings {
        prefs.edit().putInt(KEY_AUTO_LOCK_SECONDS, seconds).apply()
        return loadSettings()
    }

    fun onAppBackgrounded(nowMillis: Long = System.currentTimeMillis()) {
        lastBackgroundedAt = nowMillis
    }

    fun shouldRelock(nowMillis: Long = System.currentTimeMillis()): Boolean {
        val settings = loadSettings()
        if (!settings.isLockEnabled) return false
        if (lastBackgroundedAt == 0L) return true
        val elapsedSec = (nowMillis - lastBackgroundedAt) / 1000L
        return elapsedSec >= settings.autoLockSeconds
    }

    fun applyScreenshotProtection(activity: Activity, blocked: Boolean) {
        if (blocked) {
            activity.window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        } else {
            activity.window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }
    }

    fun canUseBiometrics(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val bm = context.getSystemService(BiometricManager::class.java) ?: return false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                bm.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK) ==
                    BiometricManager.BIOMETRIC_SUCCESS
            } else {
                @Suppress("DEPRECATION")
                bm.canAuthenticate() == BiometricManager.BIOMETRIC_SUCCESS
            }
        } else {
            true
        }
    }

    fun showBiometricPrompt(
        activity: Activity,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            onError("Bu cihazda biyometrik kilit desteklenmiyor")
            return
        }
        val cancellation = CancellationSignal()
        val prompt = BiometricPrompt.Builder(activity)
            .setTitle("ikapp Kilidini Aç")
            .setSubtitle("Özel anılarına erişmek için doğrula")
            .setNegativeButton(
                "PIN Kullan",
                activity.mainExecutor
            ) { _, _ -> /* Kullanıcı PIN ekranında kalır */ }
            .build()

        prompt.authenticate(
            cancellation,
            activity.mainExecutor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) {
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
                    if (errorCode != BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED) {
                        onError(errString?.toString() ?: "Doğrulama başarısız")
                    }
                }
            }
        )
    }

    companion object {
        private const val KEY_PIN_SALT = "pin_salt"
        private const val KEY_PIN_HASH = "pin_hash"
        private const val KEY_LOCK_ENABLED = "lock_enabled"
        private const val KEY_BIOMETRIC_ENABLED = "bio_enabled"
        private const val KEY_SCREENSHOT_BLOCKED = "flag_secure"
        private const val KEY_AUTO_LOCK_SECONDS = "auto_lock_sec"
    }
}
