package com.example.Backend.services;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.Backend.events.MetricsUpdatedEvent;
import com.example.Backend.repos.NodeRepo;

/**
 * Dev-only fallback when SSH/WinRM polling is not ready. Disabled by default;
 * set monitoring.dev.lab-force-online=true only for UI demos without lab SSH.
 */
@Service
@Profile("dev")
@ConditionalOnProperty(name = "monitoring.dev.lab-force-online", havingValue = "true", matchIfMissing = false)
public class DevLabStationOnlineService {

    private static final Logger log = LoggerFactory.getLogger(DevLabStationOnlineService.class);
    private static final List<String> LAB_NODE_IDS = List.of("lab-dc", "ws01", "lab-dev");

    private final NodeRepo nodeRepo;
    private final ApplicationEventPublisher eventPublisher;

    public DevLabStationOnlineService(NodeRepo nodeRepo, ApplicationEventPublisher eventPublisher) {
        this.nodeRepo = nodeRepo;
        this.eventPublisher = eventPublisher;
    }

    @Scheduled(fixedRateString = "${monitoring.poll-interval-ms:10000}", initialDelay = 20000)
    @Transactional
    public void ensureLabDevicesOnline() {
        boolean changed = false;
        for (String id : LAB_NODE_IDS) {
            changed |= nodeRepo.findById(id).map(node -> {
                if (!"online".equalsIgnoreCase(node.getStatus())) {
                    node.setStatus("online");
                    if (node.getCpuLoad() == null || node.getCpuLoad() <= 0) {
                        node.setCpuLoad(5.0);
                    }
                    if (node.getMemoryLoad() == null || node.getMemoryLoad() <= 0) {
                        node.setMemoryLoad(40.0);
                    }
                    nodeRepo.save(node);
                    log.debug("Dev lab-force-online: set {} online", id);
                    return true;
                }
                return false;
            }).orElse(false);
        }
        if (changed) {
            eventPublisher.publishEvent(new MetricsUpdatedEvent(this));
        }
    }
}
