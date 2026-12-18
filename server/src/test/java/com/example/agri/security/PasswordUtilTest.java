package com.example.agri.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PasswordUtilTest {

    @Test
    void hashedPasswordCanBeVerified() {
        String stored = PasswordUtil.hash("123456");
        assertTrue(PasswordUtil.matches("123456", stored));
        assertFalse(PasswordUtil.matches("654321", stored));
    }
}
