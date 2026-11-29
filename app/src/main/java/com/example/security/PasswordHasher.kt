package com.example.security

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Cryptographic password & credential hashing utilities.
 * Never stores plaintext passwords or invitation codes.
 */
object PasswordHasher {
    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val ITERATIONS = 120_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16
    private val secureRandom = SecureRandom()

    fun hashSecret(plainText: String): String {
        val salt = ByteArray(SALT_BYTES)
        secureRandom.nextBytes(salt)
        val hash = deriveKey(plainText.toCharArray(), salt, ITERATIONS)
        val saltB64 = Base64.encodeToString(salt, Base64.NO_WRAP)
        val hashB64 = Base64.encodeToString(hash, Base64.NO_WRAP)
        return "pbkdf2_sha256\$$ITERATIONS\$$saltB64\$$hashB64"
    }

    fun verifySecret(plainText: String, storedHash: String): Boolean {
        val parts = storedHash.split("$")
        if (parts.size != 4 || parts[0] != "pbkdf2_sha256") return false
        val iterations = parts[1].toIntOrNull() ?: return false
        val salt = try {
            Base64.decode(parts[2], Base64.NO_WRAP)
        } catch (_: Exception) {
            return false
        }
        val expectedHash = try {
            Base64.decode(parts[3], Base64.NO_WRAP)
        } catch (_: Exception) {
            return false
        }
        val actualHash = deriveKey(plainText.toCharArray(), salt, iterations)
        return MessageDigest.isEqual(actualHash, expectedHash)
    }

    private fun deriveKey(chars: CharArray, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(chars, salt, iterations, KEY_LENGTH_BITS)
        return try {
            SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    fun generateClientLoginId(clientName: String): String {
        val prefix = clientName.uppercase()
            .filter { it in 'A'..'Z' }
            .take(4)
            .ifBlank { "CLNT" }
        val num = 1000 + secureRandom.nextInt(9000)
        return "PSP-$prefix-$num"
    }

    fun generateInvitationCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val sb = StringBuilder(10)
        for (i in 0 until 8) {
            if (i == 4) sb.append('-')
            sb.append(alphabet[secureRandom.nextInt(alphabet.length)])
        }
        return sb.toString()
    }

    fun generateSixDigitOtp(): String {
        val code = 100_000 + secureRandom.nextInt(900_000)
        return code.toString()
    }

    fun normalizePhone(phone: String): String =
        phone.filter { it.isDigit() }

    fun isValidEmail(email: String): Boolean {
        val trimmed = email.trim()
        return trimmed.length in 5..120 &&
            trimmed.contains("@") &&
            trimmed.substringAfter("@").contains(".")
    }
}
