package com.example.Backend.services.discovery;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.Backend.config.MonitoringProperties;
import com.example.Backend.entities.StationTarget;
import com.example.Backend.repos.StationTargetRepo;

@ExtendWith(MockitoExtension.class)
class TargetRegistryServiceTest {

    @Mock private StationTargetRepo stationTargetRepo;
    @Mock private TopologyTargetDiscoveryService topologyDiscovery;

    private TargetRegistryService registryService;

    @BeforeEach
    void setUp() {
        registryService = new TargetRegistryService(
                stationTargetRepo,
                new MonitoringProperties(),
                Optional.of(topologyDiscovery),
                Optional.empty());
    }

    @Test
    void syncTargets_upsertsFromTopology() {
        when(topologyDiscovery.discover()).thenReturn(List.of(
                new DiscoveredTarget("lab-dc", "lab-dc.lab.local", "192.168.10.1", "topology"),
                new DiscoveredTarget("lab-dev", "lab-dev.lab.local", "192.168.10.20", "topology")));
        when(stationTargetRepo.findById("lab-dc")).thenReturn(Optional.empty());
        when(stationTargetRepo.findById("lab-dev")).thenReturn(Optional.empty());

        registryService.syncTargets();

        verify(stationTargetRepo, atLeast(2)).save(any(StationTarget.class));
    }
}
