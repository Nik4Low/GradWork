package com.example.Backend.services.monitoring;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.stereotype.Component;

import com.example.Backend.config.MonitoringProperties;

@Component
public class TargetPollCircuitBreaker {

    private final MonitoringProperties monitoringProperties;
    private final Map<String, CircuitState> states = new ConcurrentHashMap<>();

    public TargetPollCircuitBreaker(MonitoringProperties monitoringProperties) {
        this.monitoringProperties = monitoringProperties;
    }

    public boolean isOpen(String targetId) {
        if (targetId == null) {
            return false;
        }
        CircuitState state = states.get(targetId);
        if (state == null || state.openUntil == null) {
            return false;
        }
        if (Instant.now().isBefore(state.openUntil)) {
            return true;
        }
        state.openUntil = null;
        state.consecutiveConnectFailures = 0;
        return false;
    }

    public boolean shouldProbe(String targetId) {
        if (!isOpen(targetId)) {
            return true;
        }
        CircuitState state = states.get(targetId);
        if (state == null || state.lastProbeAt == null) {
            return true;
        }
        long probeIntervalSec = Math.max(60, monitoringProperties.getCircuit().getOpenDurationSec() / 5);
        return Instant.now().isAfter(state.lastProbeAt.plusSeconds(probeIntervalSec));
    }

    public void recordSuccess(String targetId) {
        if (targetId == null) {
            return;
        }
        states.compute(targetId, (id, existing) -> {
            CircuitState s = existing != null ? existing : new CircuitState();
            s.consecutiveConnectFailures = 0;
            s.openUntil = null;
            return s;
        });
    }

    public void recordConnectFailure(String targetId) {
        if (targetId == null) {
            return;
        }
        int threshold = monitoringProperties.getCircuit().getFailureThreshold();
        int openSec = monitoringProperties.getCircuit().getOpenDurationSec();
        states.compute(targetId, (id, existing) -> {
            CircuitState s = existing != null ? existing : new CircuitState();
            s.consecutiveConnectFailures++;
            if (s.consecutiveConnectFailures >= threshold) {
                s.openUntil = Instant.now().plusSeconds(openSec);
            }
            return s;
        });
    }

    public void markProbeAttempt(String targetId) {
        if (targetId == null) {
            return;
        }
        states.compute(targetId, (id, existing) -> {
            CircuitState s = existing != null ? existing : new CircuitState();
            s.lastProbeAt = Instant.now();
            return s;
        });
    }

    public boolean isCircuitOpenForHealth(String targetId) {
        return isOpen(targetId);
    }

    void resetForTests() {
        states.clear();
    }

    private static final class CircuitState {
        int consecutiveConnectFailures;
        Instant openUntil;
        Instant lastProbeAt;
    }
}
