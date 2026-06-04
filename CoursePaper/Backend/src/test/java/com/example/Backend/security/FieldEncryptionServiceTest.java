package com.example.Backend.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.example.Backend.services.FieldEncryptionService;

class FieldEncryptionServiceTest {

    @Test
    void encryptsAndDecryptsRoundTrip() {
        FieldEncryptionService crypto = new FieldEncryptionService("test-encryption-key-32-chars-min!!");
        String plain = "router-secret-123";

        String stored = crypto.encrypt(plain);

        assertTrue(stored.startsWith("ENC("));
        assertNotEquals(plain, stored);
        assertEquals(plain, crypto.decrypt(stored));
    }

    @Test
    void leavesPlaintextLegacyValuesUntouched() {
        FieldEncryptionService crypto = new FieldEncryptionService("test-encryption-key-32-chars-min!!");
        assertEquals("legacy-plain", crypto.decrypt("legacy-plain"));
    }
}
