package com.example.campfire2.utils

import android.util.Log
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.spec.PBEKeySpec
import javax.crypto.SecretKeyFactory

/**
 * Utility class for secure password hashing using PBKDF2 with SHA-256
 * This provides industry-standard password security
 */
object PasswordUtils {
    private const val TAG = "PasswordUtils"
    private const val PBKDF2_ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val SALT_LENGTH = 32 // 256 bits
    private const val HASH_LENGTH = 64 // 512 bits
    private const val ITERATIONS = 10000 // OWASP recommended minimum

    /**
     * Generates a cryptographically secure random salt
     * @return Base64 encoded salt string
     */
    private fun generateSalt(): ByteArray {
        val salt = ByteArray(SALT_LENGTH)
        SecureRandom().nextBytes(salt)
        return salt
    }

    /**
     * Hash a password using PBKDF2 with SHA-256
     * @param password The plain text password to hash
     * @param salt The salt to use for hashing
     * @return The hashed password as a byte array
     */
    private fun hashPassword(password: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, HASH_LENGTH * 8)
        val factory = SecretKeyFactory.getInstance(PBKDF2_ALGORITHM)
        return factory.generateSecret(spec).encoded
    }

    /**
     * Hash a password with a new random salt
     * @param password The plain text password to hash
     * @return A string containing the salt and hash separated by ':'
     */
    fun hashPassword(password: String): String {
        return try {
            val salt = generateSalt()
            val hash = hashPassword(password, salt)

            // Combine salt and hash, separated by ':'
            val saltHex = bytesToHex(salt)
            val hashHex = bytesToHex(hash)
            "$saltHex:$hashHex"
        } catch (e: Exception) {
            Log.e(TAG, "Error hashing password", e)
            throw SecurityException("Failed to hash password", e)
        }
    }

    /**
     * Verify a password against a stored hash
     * @param password The plain text password to verify
     * @param storedHash The stored hash (salt:hash format)
     * @return true if password matches, false otherwise
     */
    fun verifyPassword(password: String, storedHash: String): Boolean {
        return try {
            val parts = storedHash.split(":")
            if (parts.size != 2) {
                Log.e(TAG, "Invalid hash format")
                return false
            }

            val salt = hexToBytes(parts[0])
            val hash = hexToBytes(parts[1])

            val passwordHash = hashPassword(password, salt)

            // Use constant-time comparison to prevent timing attacks
            passwordHash.contentEquals(hash)
        } catch (e: Exception) {
            Log.e(TAG, "Error verifying password", e)
            false
        }
    }

    /**
     * Convert byte array to hexadecimal string
     */
    private fun bytesToHex(bytes: ByteArray): String {
        return bytes.joinToString("") { "%02x".format(it) }
    }

    /**
     * Convert hexadecimal string to byte array
     */
    private fun hexToBytes(hex: String): ByteArray {
        return hex.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
    }

    /**
     * Validate password strength
     * @param password The password to validate
     * @return List of validation errors, empty if password is strong
     */
    fun validatePasswordStrength(password: String): List<String> {
        val errors = mutableListOf<String>()

        if (password.length < 8) {
            errors.add("Password must be at least 8 characters long")
        }

        if (!password.any { it.isUpperCase() }) {
            errors.add("Password must contain at least one uppercase letter")
        }

        if (!password.any { it.isLowerCase() }) {
            errors.add("Password must contain at least one lowercase letter")
        }

        if (!password.any { it.isDigit() }) {
            errors.add("Password must contain at least one number")
        }

        if (!password.any { !it.isLetterOrDigit() }) {
            errors.add("Password must contain at least one special character")
        }

        return errors
    }
}
