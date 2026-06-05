package com.example.Backend.services.metricshub;

import java.util.Locale;
import java.util.Optional;

import org.springframework.stereotype.Component;

import com.example.Backend.entities.StationTarget;
import com.example.Backend.repos.StationTargetRepo;

@Component
public class HostTargetResolver {

    private final StationTargetRepo stationTargetRepo;

    public HostTargetResolver(StationTargetRepo stationTargetRepo) {
        this.stationTargetRepo = stationTargetRepo;
    }

    public Optional<String> resolveNodeId(String hostName) {
        if (hostName == null || hostName.isBlank()) {
            return Optional.empty();
        }
        String normalized = hostName.trim();
        String shortName = shortHostname(normalized);

        for (StationTarget target : stationTargetRepo.findAllByEnabledTrue()) {
            if (matches(target, normalized, shortName)) {
                return Optional.of(target.getId());
            }
        }
        return Optional.empty();
    }

    private static boolean matches(StationTarget target, String hostName, String shortName) {
        if (target.getId() != null && target.getId().equalsIgnoreCase(shortName)) {
            return true;
        }
        if (target.getHostname() != null && hostName.equalsIgnoreCase(target.getHostname().trim())) {
            return true;
        }
        if (target.getHostname() != null && shortName.equalsIgnoreCase(shortHostname(target.getHostname()))) {
            return true;
        }
        return false;
    }

    static String shortHostname(String host) {
        String h = host.trim();
        int dot = h.indexOf('.');
        if (dot > 0) {
            h = h.substring(0, dot);
        }
        return h;
    }
}
