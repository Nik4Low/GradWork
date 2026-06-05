package com.example.Backend.services.discovery;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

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
import com.example.Backend.services.metricshub.MetricshubConfigGeneratorService;
import com.example.Backend.services.monitoring.MonitoringTargetFilter;

@Service
public class TargetRegistryService {

    private static final Logger log = LoggerFactory.getLogger(TargetRegistryService.class);
    private static final String SOURCE_DNS = "dns";

    private final StationTargetRepo stationTargetRepo;
    private final MonitoringProperties monitoringProperties;
    private final Optional<TopologyTargetDiscoveryService> topologyDiscovery;
    private final Optional<AdTargetDiscoveryService> adDiscovery;
    private final Optional<DnsZoneDiscoveryService> dnsDiscovery;
    private final Optional<MetricshubConfigGeneratorService> metricshubConfigGenerator;

    public TargetRegistryService(StationTargetRepo stationTargetRepo,
                                 MonitoringProperties monitoringProperties,
                                 Optional<TopologyTargetDiscoveryService> topologyDiscovery,
                                 Optional<AdTargetDiscoveryService> adDiscovery,
                                 Optional<DnsZoneDiscoveryService> dnsDiscovery,
                                 Optional<MetricshubConfigGeneratorService> metricshubConfigGenerator) {
        this.stationTargetRepo = stationTargetRepo;
        this.monitoringProperties = monitoringProperties;
        this.topologyDiscovery = topologyDiscovery;
        this.adDiscovery = adDiscovery;
        this.dnsDiscovery = dnsDiscovery;
        this.metricshubConfigGenerator = metricshubConfigGenerator;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onReady() {
        syncTargets();
    }

    @Scheduled(fixedDelayString = "${monitoring.discovery.interval-ms:300000}", initialDelay = 60000)
    @Transactional
    public void syncTargets() {
        Map<String, DiscoveredTarget> merged = new LinkedHashMap<>();
        Set<String> dnsIds = new HashSet<>();

        topologyDiscovery.ifPresent(svc -> merge(merged, svc.discover()));
        adDiscovery.ifPresent(svc -> merge(merged, svc.discover()));
        dnsDiscovery.ifPresent(svc -> {
            List<DiscoveredTarget> dnsTargets = svc.discover();
            for (DiscoveredTarget dt : dnsTargets) {
                if (dt.id() != null) {
                    dnsIds.add(dt.id().toLowerCase(Locale.ROOT));
                }
            }
            merge(merged, dnsTargets);
        });

        boolean dnsEnabled = monitoringProperties.getDiscovery().getDns().isEnabled();
        boolean dnsFailed = dnsDiscovery.map(DnsZoneDiscoveryService::isLastDiscoveryFailed).orElse(false);
        boolean skipLifecycle = dnsEnabled && dnsFailed;

        int upserted = 0;
        int disabledJunk = 0;
        LocalDateTime now = LocalDateTime.now();
        for (DiscoveredTarget dt : merged.values()) {
            if (dt.id() == null || dt.id().isBlank()) {
                continue;
            }
            if (!MonitoringTargetFilter.isMonitorableId(dt.id())) {
                continue;
            }
            StationTarget target = stationTargetRepo.findById(dt.id()).orElseGet(StationTarget::new);
            target.setId(dt.id());
            target.setHostname(dt.hostname() != null ? dt.hostname() : dt.id());
            if (dt.ipOverride() != null && !dt.ipOverride().isBlank()) {
                target.setIpOverride(dt.ipOverride());
            }
            target.setDiscoverySource(dt.source());
            target.setLastDiscoveredAt(now);
            target.setMissingDiscoveryCycles(0);
            target.setEnabled(true);
            stationTargetRepo.save(target);
            upserted++;
        }

        for (StationTarget existing : stationTargetRepo.findAll()) {
            if (existing.isEnabled() && !MonitoringTargetFilter.isMonitorableId(existing.getId())) {
                existing.setEnabled(false);
                stationTargetRepo.save(existing);
                disabledJunk++;
            }
        }

        int disabled = 0;
        if (!skipLifecycle && dnsEnabled) {
            int threshold = monitoringProperties.getDiscovery().getDns().getDisableAfterMissedCycles();
            for (StationTarget existing : stationTargetRepo.findAll()) {
                if (!SOURCE_DNS.equals(existing.getDiscoverySource())) {
                    continue;
                }
                String key = existing.getId() != null ? existing.getId().toLowerCase(Locale.ROOT) : null;
                if (key != null && dnsIds.contains(key)) {
                    continue;
                }
                int missed = existing.getMissingDiscoveryCycles() + 1;
                existing.setMissingDiscoveryCycles(missed);
                if (missed >= threshold && existing.isEnabled()) {
                    existing.setEnabled(false);
                    disabled++;
                }
                stationTargetRepo.save(existing);
            }
        }

        boolean mhUpdated = metricshubConfigGenerator.map(MetricshubConfigGeneratorService::syncIfChanged)
                .orElse(false);

        if (upserted == 0 && disabled == 0 && !mhUpdated) {
            log.debug("Target registry sync: no changes");
            return;
        }

        log.info("Target registry sync: {} upserted, {} dns-disabled, MH config updated={}",
                upserted, disabled, mhUpdated);
    }

    static void merge(Map<String, DiscoveredTarget> merged, List<DiscoveredTarget> list) {
        for (DiscoveredTarget dt : list) {
            String key = dt.id() != null ? dt.id().toLowerCase(Locale.ROOT) : null;
            if (key == null) {
                continue;
            }
            merged.merge(key, dt, TargetRegistryService::pickPreferred);
        }
    }

    private static DiscoveredTarget pickPreferred(DiscoveredTarget a, DiscoveredTarget b) {
        int rankA = sourceRank(a.source());
        int rankB = sourceRank(b.source());
        if (rankA != rankB) {
            return rankA > rankB ? a : b;
        }
        if (a.ipOverride() == null && b.ipOverride() != null) {
            return b;
        }
        if (b.ipOverride() == null && a.ipOverride() != null) {
            return a;
        }
        return a;
    }

    private static int sourceRank(String source) {
        if (source == null) {
            return 0;
        }
        return switch (source) {
            case "topology" -> 1;
            case "ad" -> 2;
            case "dns" -> 3;
            default -> 0;
        };
    }
}
