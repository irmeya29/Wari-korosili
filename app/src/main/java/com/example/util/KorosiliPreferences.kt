package com.example.util

import android.content.Context
import android.content.SharedPreferences
import android.hardware.biometrics.BiometricManager
import android.os.Build
import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Local device preferences & salted PIN security helper for Korosili.
 */
class KorosiliPreferences(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isOnboardingCompleted(): Boolean =
        prefs.getBoolean(KEY_ONBOARDING_DONE, false)

    fun setOnboardingCompleted(completed: Boolean) {
        prefs.edit().putBoolean(KEY_ONBOARDING_DONE, completed).apply()
    }

    fun isHideBalancesEnabled(): Boolean =
        prefs.getBoolean(KEY_HIDE_BALANCES, false)

    fun setHideBalancesEnabled(hidden: Boolean) {
        prefs.edit().putBoolean(KEY_HIDE_BALANCES, hidden).apply()
    }

    fun isDarkModeEnabled(): Boolean =
        prefs.getBoolean(KEY_DARK_MODE, false)

    fun setDarkModeEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DARK_MODE, enabled).apply()
    }

    fun getLastAccountId(): String? =
        prefs.getString(KEY_LAST_ACCOUNT_ID, null)?.takeIf { it.isNotBlank() }

    fun setLastAccountId(accountId: String) {
        if (accountId.isNotBlank()) {
            prefs.edit().putString(KEY_LAST_ACCOUNT_ID, accountId).apply()
        }
    }

    fun getLastExpenseCategoryId(): String? =
        prefs.getString(KEY_LAST_EXPENSE_CAT_ID, null)?.takeIf { it.isNotBlank() }

    fun setLastExpenseCategoryId(categoryId: String) {
        if (categoryId.isNotBlank()) {
            prefs.edit().putString(KEY_LAST_EXPENSE_CAT_ID, categoryId).apply()
        }
    }

    fun getLastIncomeCategoryId(): String? =
        prefs.getString(KEY_LAST_INCOME_CAT_ID, null)?.takeIf { it.isNotBlank() }

    fun setLastIncomeCategoryId(categoryId: String) {
        if (categoryId.isNotBlank()) {
            prefs.edit().putString(KEY_LAST_INCOME_CAT_ID, categoryId).apply()
        }
    }

    fun isPinLockEnabled(): Boolean =
        !prefs.getString(KEY_PIN_HASH, null).isNullOrBlank() &&
            !prefs.getString(KEY_PIN_SALT, null).isNullOrBlank()

    fun isBiometricUnlockEnabled(): Boolean =
        isPinLockEnabled() && prefs.getBoolean(KEY_BIOMETRIC_ENABLED, false)

    fun setBiometricUnlockEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_BIOMETRIC_ENABLED, enabled && isPinLockEnabled()).apply()
    }

    fun savePin(pin: String) {
        require(pin.length == 4 && pin.all { it.isDigit() }) { "Le code PIN doit contenir 4 chiffres." }
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = derivePinHash(pin, salt)
        prefs.edit()
            .putString(KEY_PIN_SALT, Base64.encodeToString(salt, Base64.NO_WRAP))
            .putString(KEY_PIN_HASH, Base64.encodeToString(hash, Base64.NO_WRAP))
            .apply()
    }

    fun verifyPin(candidate: String): Boolean {
        val saltB64 = prefs.getString(KEY_PIN_SALT, null) ?: return false
        val hashB64 = prefs.getString(KEY_PIN_HASH, null) ?: return false
        return try {
            val salt = Base64.decode(saltB64, Base64.NO_WRAP)
            val expected = Base64.decode(hashB64, Base64.NO_WRAP)
            val actual = derivePinHash(candidate, salt)
            MessageDigest.isEqual(expected, actual)
        } catch (_: Exception) {
            false
        }
    }

    fun clearPin() {
        prefs.edit()
            .remove(KEY_PIN_SALT)
            .remove(KEY_PIN_HASH)
            .putBoolean(KEY_BIOMETRIC_ENABLED, false)
            .apply()
    }

    private fun derivePinHash(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, PBKDF2_ITERATIONS, 256)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } catch (_: Exception) {
            // Fallback to salted SHA-256 on older JVMs lacking PBKDF2WithHmacSHA256
            MessageDigest.getInstance("SHA-256").run {
                update(salt)
                digest(pin.toByteArray(Charsets.UTF_8))
            }
        } finally {
            spec.clearPassword()
        }
    }

    companion object {
        private const val PREFS_NAME = "korosili_prefs"
        private const val KEY_ONBOARDING_DONE = "onboarding_completed"
        private const val KEY_HIDE_BALANCES = "hide_balances_enabled"
        private const val KEY_DARK_MODE = "dark_mode_enabled"
        private const val KEY_LAST_ACCOUNT_ID = "last_account_id"
        private const val KEY_LAST_EXPENSE_CAT_ID = "last_expense_category_id"
        private const val KEY_LAST_INCOME_CAT_ID = "last_income_category_id"
        private const val KEY_PIN_SALT = "security_pin_salt"
        private const val KEY_PIN_HASH = "security_pin_hash"
        private const val KEY_BIOMETRIC_ENABLED = "security_biometric_enabled"
        private const val PBKDF2_ITERATIONS = 10_000

        fun isBiometricHardwareAvailable(context: Context): Boolean {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return false
            return try {
                val manager = context.getSystemService(BiometricManager::class.java) ?: return false
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK) ==
                        BiometricManager.BIOMETRIC_SUCCESS
                } else {
                    @Suppress("DEPRECATION")
                    manager.canAuthenticate() == BiometricManager.BIOMETRIC_SUCCESS
                }
            } catch (_: Exception) {
                false
            }
        }
    }
}
