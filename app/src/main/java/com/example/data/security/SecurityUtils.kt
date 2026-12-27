package com.example.data.security

import java.security.MessageDigest
import java.security.SecureRandom
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

enum class PasswordStrength { WEAK, FAIR, STRONG, VERY_STRONG }

object SecurityUtils {
    private val secureRandom = SecureRandom()
    private const val PBKDF2_ITERATIONS = 12_000
    private const val KEY_LENGTH_BITS = 256

    fun generateSaltHex(): String {
        val salt = ByteArray(16)
        secureRandom.nextBytes(salt)
        return salt.toHex()
    }

    fun hashPassword(password: String, saltHex: String): String {
        val saltBytes = saltHex.hexToBytes()
        val spec = PBEKeySpec(password.toCharArray(), saltBytes, PBKDF2_ITERATIONS, KEY_LENGTH_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        return factory.generateSecret(spec).encoded.toHex()
    }

    fun verifyPassword(password: String, saltHex: String, expectedHashHex: String): Boolean {
        val actual = hashPassword(password, saltHex).hexToBytes()
        val expected = expectedHashHex.hexToBytes()
        return MessageDigest.isEqual(actual, expected)
    }

    fun evaluatePasswordStrength(password: String): PasswordStrength {
        if (password.length < 8) return PasswordStrength.WEAK
        var score = 0
        if (password.length >= 10) score++
        if (password.any { it.isUpperCase() }) score++
        if (password.any { it.isLowerCase() }) score++
        if (password.any { it.isDigit() }) score++
        if (password.any { !it.isLetterOrDigit() }) score++
        return when {
            score <= 2 -> PasswordStrength.WEAK
            score == 3 -> PasswordStrength.FAIR
            score == 4 -> PasswordStrength.STRONG
            else -> PasswordStrength.VERY_STRONG
        }
    }

    fun isValidEmail(email: String): Boolean {
        val trimmed = email.trim()
        val regex = Regex("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$")
        return regex.matches(trimmed)
    }

    fun generateUniqueUid(): String {
        val firstDigit = 1 + secureRandom.nextInt(9)
        val rest = StringBuilder(9)
        repeat(9) { rest.append(secureRandom.nextInt(10)) }
        return "$firstDigit$rest"
    }

    fun generateReferralCode(uid: String): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val suffix = buildString { repeat(4) { append(chars[secureRandom.nextInt(chars.length)]) } }
        return "LXN-${uid.takeLast(4)}-$suffix"
    }

    fun generateTransactionId(): String {
        val short = UUID.randomUUID().toString().replace("-", "").uppercase(Locale.US).take(12)
        return "TXN-$short"
    }

    fun generateIdempotencyKey(prefix: String = "IDEMP"): String {
        return "${prefix}-${UUID.randomUUID().toString().take(18).uppercase(Locale.US)}"
    }

    fun generateSessionToken(): String {
        val bytes = ByteArray(32)
        secureRandom.nextBytes(bytes)
        return bytes.toHex()
    }

    fun formatInr(amountPaise: Long): String {
        val rupees = amountPaise / 100.0
        val indiaLocale = Locale.Builder().setLanguage("en").setRegion("IN").build()
        val nf = NumberFormat.getCurrencyInstance(indiaLocale)
        return nf.format(rupees)
    }

    fun formatInrCompact(amountPaise: Long): String {
        val rupees = amountPaise / 100.0
        return when {
            rupees >= 100_000 -> String.format(Locale.US, "₹%.2fL", rupees / 100_000.0)
            rupees >= 1_000 -> String.format(Locale.US, "₹%.1fk", rupees / 1_000.0)
            else -> String.format(Locale.US, "₹%.0f", rupees)
        }
    }

    fun formatTimestamp(epochMs: Long): String {
        val sdf = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US)
        return sdf.format(Date(epochMs))
    }

    fun formatShortDate(epochMs: Long): String {
        val sdf = SimpleDateFormat("dd MMM", Locale.US)
        return sdf.format(Date(epochMs))
    }

    fun maskEmail(email: String): String {
        val parts = email.split("@")
        if (parts.size != 2) return "***"
        val name = parts[0]
        val masked = if (name.length <= 2) "${name.first()}*" else "${name.take(2)}***${name.takeLast(1)}"
        return "$masked@${parts[1]}"
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

    private fun String.hexToBytes(): ByteArray {
        val len = length
        val out = ByteArray(len / 2)
        var i = 0
        while (i < len) {
            out[i / 2] = ((Character.digit(this[i], 16) shl 4) + Character.digit(this[i + 1], 16)).toByte()
            i += 2
        }
        return out
    }
}
