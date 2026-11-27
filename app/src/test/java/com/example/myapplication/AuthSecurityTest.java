package com.example.myapplication;

import com.example.myapplication.core.security.PasswordHasher;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

public class AuthSecurityTest {

    @Test
    public void hashAndVerify_matchesExactPassword() {
        String hash = PasswordHasher.hash("diepnguyen123");
        assertFalse(hash.isEmpty());
        assertNotEquals("diepnguyen123", hash);
        assertTrue(PasswordHasher.verify("diepnguyen123", hash));
        assertFalse(PasswordHasher.verify("wrongpass", hash));
        assertFalse(PasswordHasher.verify("", hash));
        assertFalse(PasswordHasher.verify(null, hash));
        assertFalse(PasswordHasher.verify("diepnguyen123", ""));
        assertFalse(PasswordHasher.verify("diepnguyen123", null));
    }

    @Test
    public void hash_isDeterministicForSameInput() {
        assertTrue(PasswordHasher.hash("123456").equals(PasswordHasher.hash("123456")));
        assertNotEquals(PasswordHasher.hash("123456"), PasswordHasher.hash("admin123"));
    }
}
