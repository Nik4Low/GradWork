package com.example.Backend.services.monitoring;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Locale;

import org.springframework.stereotype.Service;

import com.example.Backend.config.MonitoringProperties;
import com.example.Backend.dto.StationDto;
import com.example.Backend.entities.StationTarget;

@Service
public class StationHealthService {

    public static final String STATUS_ONLINE = "online";
    public static final String STATUS_STALE = "stale";
    public static final String STATUS_OFFLINE = "offline";

    private final MonitoringProperties monitoringProperties;
    private final TargetPollCircuitBreaker circuitBreaker;

    public StationHealthService(MonitoringProperties monitoringProperties,
                                TargetPollCircuitBreaker circuitBreaker) {
        this.monitoringProperties = monitoringProperties;
        this.circuitBreaker = circuitBreaker;
    }

    public String resolveEffectiveStatus(StationTarget target) {
        if (target == null || target.getId() == null) {
            return STATUS_OFFLINE;
        }
        if (useCircuitBreaker() && circuitBreaker.isCircuitOpenForHealth(target.getId())) {
            return STATUS_OFFLINE;
        }
        LocalDateTime lastSeen = target.getLastSeenAt();
        if (lastSeen == null) {
            return STATUS_OFFLINE;
        }
        long ageSec = Duration.between(lastSeen, LocalDateTime.now()).getSeconds();
        int staleAfter = monitoringProperties.getHealth().getStaleAfterSec();
        int offlineAfter = monitoringProperties.getHealth().getOfflineAfterSec();
        if (ageSec >= offlineAfter) {
            return STATUS_OFFLINE;
        }
        if (ageSec >= staleAfter) {
            return STATUS_STALE;
        }
        return STATUS_ONLINE;
    }

    public void applyToDto(StationDto dto, StationTarget target) {
        if (dto == null) {
            return;
        }
        String effective = resolveEffectiveStatus(target);
        dto.setStatus(effective);
    }

    public void applyToDto(StationDto dto, String targetId) {
        if (dto == null) {
            return;
        }
        String raw = dto.getStatus() != null ? dto.getStatus().toLowerCase(Locale.ROOT) : STATUS_OFFLINE;
        if (useCircuitBreaker() && targetId != null && circuitBreaker.isCircuitOpenForHealth(targetId)) {
            dto.setStatus(STATUS_OFFLINE);
            return;
        }
        if (!STATUS_ONLINE.equals(raw) && !STATUS_STALE.equals(raw)) {
            dto.setStatus(STATUS_OFFLINE);
        }
    }

    private boolean useCircuitBreaker() {
        return "ssh".equalsIgnoreCase(monitoringProperties.getTransport());
    }
}
