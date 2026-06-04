package com.example.Backend.services.monitoring;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.example.Backend.config.MonitoringProperties;

class TargetPollCircuitBreakerTest {

    private TargetPollCircuitBreaker breaker;

    @BeforeEach
    void setUp() {
        MonitoringProperties props = new MonitoringProperties();
        props.getCircuit().setFailureThreshold(2);
        props.getCircuit().setOpenDurationSec(60);
        breaker = new TargetPollCircuitBreaker(props);
        breaker.resetForTests();
    }

    @Test
    void opensAfterConsecutiveConnectFailures() {
        breaker.recordConnectFailure("ws01");
        assertFalse(breaker.isOpen("ws01"));
        breaker.recordConnectFailure("ws01");
        assertTrue(breaker.isOpen("ws01"));
    }

    @Test
    void successResetsFailures() {
        breaker.recordConnectFailure("lab-dc");
        breaker.recordConnectFailure("lab-dc");
        assertTrue(breaker.isOpen("lab-dc"));
        breaker.recordSuccess("lab-dc");
        assertFalse(breaker.isOpen("lab-dc"));
    }
}
