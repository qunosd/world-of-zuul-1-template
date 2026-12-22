package cn.edu.whut.sept.zuul;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordHasherTest
{
    @Test
    void shouldHashAndVerifyPassword()
    {
        String salt = PasswordHasher.newSalt();
        String hash = PasswordHasher.hash("secret123", salt);

        assertNotEquals("secret123", hash);
        assertEqualsHash(hash, PasswordHasher.hash("secret123", salt));
        assertTrue(PasswordHasher.verify("secret123", salt, hash));
        assertFalse(PasswordHasher.verify("wrong", salt, hash));
    }

    @Test
    void shouldUseDifferentSaltAndRejectMalformedInput()
    {
        String firstSalt = PasswordHasher.newSalt();
        String secondSalt = PasswordHasher.newSalt();
        String hash = PasswordHasher.hash("secret123", firstSalt);

        assertNotEquals(firstSalt, secondSalt);
        assertFalse(PasswordHasher.verify("secret123", secondSalt, hash));
        assertFalse(PasswordHasher.verify("secret123", "not-base64", hash));
        assertFalse(PasswordHasher.verify(null, firstSalt, hash));
        assertThrows(IllegalArgumentException.class,
                () -> PasswordHasher.hash(null, firstSalt));
    }

    private void assertEqualsHash(String expected, String actual)
    {
        assertTrue(expected.equals(actual));
    }
}
