package com.example.security

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object PasswordHasher {
    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val ITERATIONS = 120_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16

    data class HashedPassword(
        val hashBase64: String,
        val saltBase64: String
    )

    fun hashPassword(password: String): HashedPassword {
        val salt = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(salt)
        val hash = deriveKey(password.toCharArray(), salt)
        return HashedPassword(
            hashBase64 = Base64.encodeToString(hash, Base64.NO_WRAP),
            saltBase64 = Base64.encodeToString(salt, Base64.NO_WRAP)
        )
    }

    fun verifyPassword(password: String, expectedHashBase64: String, saltBase64: String): Boolean {
        return try {
            val salt = Base64.decode(saltBase64, Base64.NO_WRAP)
            val expectedHash = Base64.decode(expectedHashBase64, Base64.NO_WRAP)
            val actualHash = deriveKey(password.toCharArray(), salt)
            MessageDigest.isEqual(actualHash, expectedHash)
        } catch (_: Exception) {
            false
        }
    }

    private fun deriveKey(password: CharArray, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(password, salt, ITERATIONS, KEY_LENGTH_BITS)
        return try {
            val factory = SecretKeyFactory.getInstance(ALGORITHM)
            factory.generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}

object InputValidators {
    private val gmailRegex = Regex("^[A-Za-z0-9._%+\\-]+@gmail\\.com$", RegexOption.IGNORE_CASE)
    private val emailRegex = Regex("^[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}$")
    private val phoneRegex = Regex("^[6-9]\\d{9}$")
    private val ifscRegex = Regex("^[A-Z]{4}0[A-Z0-9]{6}$")
    private val upiRegex = Regex("^[A-Za-z0-9.\\-_]{2,64}@[A-Za-z]{2,32}$")

    fun isValidGmail(email: String): Boolean = gmailRegex.matches(email.trim())

    fun isValidGoogleEmail(email: String): Boolean = emailRegex.matches(email.trim())

    fun isValidPhone(phone: String): Boolean {
        val digits = phone.filter { it.isDigit() }
        val normalized = if (digits.length == 12 && digits.startsWith("91")) digits.drop(2) else digits
        return phoneRegex.matches(normalized) || (digits.length in 10..13)
    }

    fun normalizePhone(phone: String): String {
        val digits = phone.filter { it.isDigit() }
        return if (digits.length == 10) "+91$digits" else "+$digits"
    }

    fun passwordStrengthError(password: String): String? {
        if (password.length < 8) return "Password must be at least 8 characters."
        if (!password.any { it.isUpperCase() }) return "Include at least one uppercase letter."
        if (!password.any { it.isLowerCase() }) return "Include at least one lowercase letter."
        if (!password.any { it.isDigit() }) return "Include at least one number."
        if (!password.any { !it.isLetterOrDigit() }) return "Include at least one special symbol (e.g. @, #, !)."
        return null
    }

    fun isValidBankAccountNumber(accountNumber: String): Boolean {
        val digits = accountNumber.filter { it.isDigit() }
        return digits.length in 9..18
    }

    fun isValidIfsc(ifsc: String): Boolean = ifscRegex.matches(ifsc.trim().uppercase())

    fun isValidUpi(upi: String): Boolean = upi.isBlank() || upiRegex.matches(upi.trim())
}

object MaskingUtils {
    fun maskBankAccount(accountNumber: String): String {
        val digits = accountNumber.filter { it.isDigit() }
        if (digits.length <= 4) return "****$digits"
        return "**** **** ${digits.takeLast(4)}"
    }
}
