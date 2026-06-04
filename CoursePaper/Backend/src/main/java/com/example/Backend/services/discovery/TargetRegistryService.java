package com.example.Backend.services.discovery;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.Backend.config.MonitoringProperties;
import com.example.Backend.entities.StationTarget;
import com.example.Backend.repos.StationTargetRepo;

@Service
public class TargetRegistryService {

    private static final Logger log = LoggerFactory.getLogger(TargetRegistryService.class);

    private final StationTargetRepo stationTargetRepo;
    private final MonitoringProperties monitoringProperties;
    private final Optional<TopologyTargetDiscoveryService> topologyDiscovery;
    private final Optional<AdTargetDiscoveryService> adDiscovery;

    public TargetRegistryService(StationTargetRepo stationTargetRepo,
                                 MonitoringProperties monitoringProperties,
                                 Optional<TopologyTargetDiscoveryService> topologyDiscovery,
                                 Optional<AdTargetDiscoveryService> adDiscovery) {
        this.stationTargetRepo = stationTargetRepo;
        this.monitoringProperties = monitoringProperties;
        this.topologyDiscovery = topologyDiscovery;
        this.adDiscovery = adDiscovery;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onReady() {
        syncTargets();
    }

    @Scheduled(fixedDelayString = "${monitoring.discovery.interval-ms:300000}", initialDelay = 60000)
    @Transactional
    public void syncTargets() {
        Map<String, DiscoveredTarget> merged = new LinkedHashMap<>();

        topologyDiscovery.ifPresent(svc -> merge(merged, svc.discover()));
        adDiscovery.ifPresent(svc -> merge(merged, svc.discover()));

        if (merged.isEmpty()) {
            return;
        }

        int upserted = 0;
        for (DiscoveredTarget dt : merged.values()) {
            if (dt.id() == null || dt.id().isBlank()) {
                continue;
            }
            StationTarget target = stationTargetRepo.findById(dt.id()).orElseGet(StationTarget::new);
            target.setId(dt.id());
            target.setHostname(dt.hostname() != null ? dt.hostname() : dt.id());
            if (dt.ipOverride() != null && !dt.ipOverride().isBlank()) {
                target.setIpOverride(dt.ipOverride());
            }
            target.setEnabled(true);
            stationTargetRepo.save(target);
            upserted++;
        }
        log.info("Target registry sync: {} targets (topology+ad)", upserted);
    }

    private static void merge(Map<String, DiscoveredTarget> merged, List<DiscoveredTarget> list) {
        for (DiscoveredTarget dt : list) {
            String key = dt.id() != null ? dt.id().toLowerCase(Locale.ROOT) : null;
            if (key == null) {
                continue;
            }
            merged.merge(key, dt, (a, b) -> {
                if (a.ipOverride() == null && b.ipOverride() != null) {
                    return b;
                }
                if ("topology".equals(a.source())) {
                    return a;
                }
                return b;
            });
        }
    }
}
