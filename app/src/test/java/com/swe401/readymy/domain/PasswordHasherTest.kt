package com.swe401.readymy.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Base64

class PasswordHasherTest {
    private val salt = PasswordHasher.newSalt()

    @Test fun same_password_and_salt_give_same_hash() {
        assertEquals(PasswordHasher.hash("safety123", salt), PasswordHasher.hash("safety123", salt))
    }

    @Test fun right_password_matches_wrong_one_does_not() {
        val hash = PasswordHasher.hash("safety123", salt)
        assertTrue(PasswordHasher.matches("safety123", salt, hash))
        assertFalse(PasswordHasher.matches("safety124", salt, hash))
    }

    @Test fun two_salts_differ() { assertNotEquals(PasswordHasher.newSalt(), PasswordHasher.newSalt()) }

    @Test fun hash_is_not_the_password() { assertNotEquals("safety123", PasswordHasher.hash("safety123", salt)) }

    @Test fun salt_is_16_bytes() { assertEquals(16, Base64.getDecoder().decode(salt).size) }

    @Test fun different_salt_gives_different_hash() {
        assertNotEquals(PasswordHasher.hash("safety123", salt), PasswordHasher.hash("safety123", PasswordHasher.newSalt()))
    }

    // Pins the algorithm, key length and iteration count: changing any of them would lock out existing accounts.
    // Expected value from Python: hashlib.pbkdf2_hmac('sha256', b'safety123', bytes(16), 600000, 32).
    @Test fun known_answer() {
        assertEquals("mp2acbBJmDR6SKihvS+OCHj+6dsSXZK9661sBoBRZEo=", PasswordHasher.hash("safety123", "AAAAAAAAAAAAAAAAAAAAAA=="))
    }
}
