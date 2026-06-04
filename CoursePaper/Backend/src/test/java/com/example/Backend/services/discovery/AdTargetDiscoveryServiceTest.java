package com.example.Backend.services.discovery;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class AdTargetDiscoveryServiceTest {

    @Test
    void sanitizeId_stripsDomainSuffix() {
        assertEquals("ws01", AdTargetDiscoveryService.sanitizeId("WS01.lab.local"));
        assertEquals("lab-dc", AdTargetDiscoveryService.sanitizeId("LAB-DC"));
    }
}
