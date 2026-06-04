package com.example.Backend.services.monitoring;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.Backend.config.MonitoringProperties;
import com.example.Backend.entities.StationTarget;

@ExtendWith(MockitoExtension.class)
class StationHealthServiceTest {

    @Mock private TargetPollCircuitBreaker circuitBreaker;

    private StationHealthService healthService;

    @BeforeEach
    void setUp() {
        MonitoringProperties props = new MonitoringProperties();
        props.getHealth().setStaleAfterSec(20);
        props.getHealth().setOfflineAfterSec(60);
        healthService = new StationHealthService(props, circuitBreaker);
    }

    @Test
    void resolveEffectiveStatus_onlineWhenRecentlySeen() {
        when(circuitBreaker.isCircuitOpenForHealth("lab-dc")).thenReturn(false);
        StationTarget t = new StationTarget();
        t.setId("lab-dc");
        t.setLastSeenAt(LocalDateTime.now().minusSeconds(5));
        assertEquals(StationHealthService.STATUS_ONLINE, healthService.resolveEffectiveStatus(t));
    }

    @Test
    void resolveEffectiveStatus_staleWhenAged() {
        when(circuitBreaker.isCircuitOpenForHealth("ws01")).thenReturn(false);
        StationTarget t = new StationTarget();
        t.setId("ws01");
        t.setLastSeenAt(LocalDateTime.now().minusSeconds(30));
        assertEquals(StationHealthService.STATUS_STALE, healthService.resolveEffectiveStatus(t));
    }

    @Test
    void resolveEffectiveStatus_offlineWhenCircuitOpen() {
        when(circuitBreaker.isCircuitOpenForHealth("ws01")).thenReturn(true);
        StationTarget t = new StationTarget();
        t.setId("ws01");
        t.setLastSeenAt(LocalDateTime.now());
        assertEquals(StationHealthService.STATUS_OFFLINE, healthService.resolveEffectiveStatus(t));
    }

    @Test
    void resolveEffectiveStatus_offlineWhenNeverSeen() {
        when(circuitBreaker.isCircuitOpenForHealth("ws01")).thenReturn(false);
        StationTarget t = new StationTarget();
        t.setId("ws01");
        assertEquals(StationHealthService.STATUS_OFFLINE, healthService.resolveEffectiveStatus(t));
    }
}
