package com.example.util

import android.content.Context
import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom

/**
 * Stores an optional on-device 4-digit cashier PIN as a salted SHA-256 hash.
 * Note: Cloud Firestore access remains protected by Google Sign-In (1x setup).
 * No default or plaintext PIN is ever stored.
 */
object PinLockUtil {
    private const val PREFS_NAME = "mama_diba_pin_prefs"
    private const val KEY_ENABLED = "pin_lock_enabled"
    private const val KEY_SALT = "pin_lock_salt"
    private const val KEY_HASH = "pin_lock_hash"
    const val PIN_LENGTH = 4

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isPinEnabled(context: Context): Boolean {
        val p = prefs(context)
        return p.getBoolean(KEY_ENABLED, false) &&
            !p.getString(KEY_SALT, null).isNullOrBlank() &&
            !p.getString(KEY_HASH, null).isNullOrBlank()
    }

    fun isValidPinFormat(pin: String): Boolean =
        pin.length == PIN_LENGTH && pin.all { it.isDigit() }

    fun savePin(context: Context, pin: String): Boolean {
        if (!isValidPinFormat(pin)) return false
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = hashPin(pin, salt)
        prefs(context).edit()
            .putBoolean(KEY_ENABLED, true)
            .putString(KEY_SALT, Base64.encodeToString(salt, Base64.NO_WRAP))
            .putString(KEY_HASH, Base64.encodeToString(hash, Base64.NO_WRAP))
            .apply()
        return true
    }

    fun verifyPin(context: Context, pin: String): Boolean {
        if (!isValidPinFormat(pin)) return false
        val p = prefs(context)
        val saltStr = p.getString(KEY_SALT, null) ?: return false
        val hashStr = p.getString(KEY_HASH, null) ?: return false
        return try {
            val salt = Base64.decode(saltStr, Base64.NO_WRAP)
            val expected = Base64.decode(hashStr, Base64.NO_WRAP)
            val actual = hashPin(pin, salt)
            MessageDigest.isEqual(expected, actual)
        } catch (_: Exception) {
            false
        }
    }

    fun disablePin(context: Context) {
        prefs(context).edit()
            .putBoolean(KEY_ENABLED, false)
            .remove(KEY_SALT)
            .remove(KEY_HASH)
            .apply()
    }

    private fun hashPin(pin: String, salt: ByteArray): ByteArray {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(salt)
        return digest.digest(pin.toByteArray(Charsets.UTF_8))
    }
}
