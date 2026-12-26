package com.swe401.readymy.domain

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Turns a password into a salted, slow hash, so the password itself is never stored.
 * PBKDF2 runs a hash function many thousands of times, so guessing passwords from a stolen hash is slow.
 * The salt is a random value saved with each user, so two users with the same password get different hashes.
 * PBKDF2WithHmacSHA256 is built into Android from API 26 (the app's minSdk), so no library is needed.
 * Hashing takes about a second on purpose: call it on a background thread.
 */
object PasswordHasher {
    // OWASP's figure for PBKDF2-HMAC-SHA256. Fixed: the count is not stored per user, so changing it
    // would lock out every existing account.
    const val ITERATIONS = 600_000
    private const val KEY_BITS = 256
    private const val SALT_BYTES = 16

    /** A new random 16-byte salt, as Base64 text for the password_salt column. */
    fun newSalt(): String = Base64.getEncoder().encodeToString(ByteArray(SALT_BYTES).also { SecureRandom().nextBytes(it) })

    /** The PBKDF2 hash of [password] with [salt], as Base64 text for the password_hash column. */
    fun hash(password: String, salt: String): String {
        val spec = PBEKeySpec(password.toCharArray(), Base64.getDecoder().decode(salt), ITERATIONS, KEY_BITS)
        val key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        return Base64.getEncoder().encodeToString(key)
    }

    /** True when [password] with [salt] gives [hash]; compares in constant time. */
    fun matches(password: String, salt: String, hash: String): Boolean =
        MessageDigest.isEqual(Base64.getDecoder().decode(hash(password, salt)), Base64.getDecoder().decode(hash))
}
