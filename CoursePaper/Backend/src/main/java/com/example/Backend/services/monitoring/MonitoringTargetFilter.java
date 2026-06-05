package com.example.Backend.services.monitoring;

import java.util.Locale;
import java.util.Set;

import com.example.Backend.entities.StationTarget;

public final class MonitoringTargetFilter {

    private static final Set<String> NON_MONITORABLE_IDS = Set.of(
            "domaindnszones", "forestdnszones", "gc", "_msdcs");

    private MonitoringTargetFilter() {}

    public static boolean isMonitorableId(String id) {
        if (id == null || id.isBlank()) {
            return false;
        }
        String lower = id.trim().toLowerCase(Locale.ROOT);
        if (NON_MONITORABLE_IDS.contains(lower)) {
            return false;
        }
        return !lower.contains("dnszones") && !lower.startsWith("_") && !lower.startsWith("gc-");
    }

    public static boolean isMonitorableTarget(StationTarget target) {
        if (target == null || !target.isEnabled()) {
            return false;
        }
        if (!isMonitorableId(target.getId())) {
            return false;
        }
        String host = target.getHostname() != null ? target.getHostname().toLowerCase(Locale.ROOT) : "";
        return !host.contains("domaindnszones") && !host.contains("forestdnszones");
    }
}
