package com.example.Backend.services.discovery;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.Backend.config.MonitoringProperties;
import com.example.Backend.entities.StationTarget;
import com.example.Backend.repos.StationTargetRepo;

@ExtendWith(MockitoExtension.class)
class TargetRegistryServiceTest {

    @Mock private StationTargetRepo stationTargetRepo;
    @Mock private TopologyTargetDiscoveryService topologyDiscovery;
    @Mock private DnsZoneDiscoveryService dnsDiscovery;

    private MonitoringProperties monitoringProperties;
    private TargetRegistryService registryService;

    @BeforeEach
    void setUp() {
        monitoringProperties = new MonitoringProperties();
        monitoringProperties.getDiscovery().getDns().setEnabled(true);
        monitoringProperties.getDiscovery().getDns().setDisableAfterMissedCycles(2);
        registryService = new TargetRegistryService(
                stationTargetRepo,
                monitoringProperties,
                Optional.of(topologyDiscovery),
                Optional.empty(),
                Optional.of(dnsDiscovery),
                Optional.empty());
    }

    @Test
    void syncTargets_upsertsFromTopology() {
        when(topologyDiscovery.discover()).thenReturn(List.of(
                new DiscoveredTarget("lab-dc", "lab-dc.lab.local", "192.168.10.1", "topology"),
                new DiscoveredTarget("lab-dev", "lab-dev.lab.local", "192.168.10.20", "topology")));
        when(dnsDiscovery.discover()).thenReturn(List.of());
        when(dnsDiscovery.isLastDiscoveryFailed()).thenReturn(false);
        when(stationTargetRepo.findById("lab-dc")).thenReturn(Optional.empty());
        when(stationTargetRepo.findById("lab-dev")).thenReturn(Optional.empty());
        when(stationTargetRepo.findAll()).thenReturn(List.of());

        registryService.syncTargets();

        verify(stationTargetRepo, atLeast(2)).save(any(StationTarget.class));
    }

    @Test
    void syncTargets_dnsWinsOverTopologyIp() {
        when(topologyDiscovery.discover()).thenReturn(List.of(
                new DiscoveredTarget("ws01", "ws01.lab.local", "192.168.10.99", "topology")));
        when(dnsDiscovery.discover()).thenReturn(List.of(
                new DiscoveredTarget("ws01", "ws01.lab.local", "192.168.10.10", "dns")));
        when(dnsDiscovery.isLastDiscoveryFailed()).thenReturn(false);
        when(stationTargetRepo.findById("ws01")).thenReturn(Optional.empty());
        when(stationTargetRepo.findAll()).thenReturn(List.of());

        registryService.syncTargets();

        ArgumentCaptor<StationTarget> captor = ArgumentCaptor.forClass(StationTarget.class);
        verify(stationTargetRepo).save(captor.capture());
        assertEquals("192.168.10.10", captor.getValue().getIpOverride());
        assertEquals("dns", captor.getValue().getDiscoverySource());
    }

    @Test
    void syncTargets_disablesDnsTargetAfterMissedCycles() {
        when(topologyDiscovery.discover()).thenReturn(List.of());
        when(dnsDiscovery.discover()).thenReturn(List.of());
        when(dnsDiscovery.isLastDiscoveryFailed()).thenReturn(false);

        StationTarget stale = new StationTarget();
        stale.setId("ws01");
        stale.setHostname("ws01.lab.local");
        stale.setDiscoverySource("dns");
        stale.setEnabled(true);
        stale.setMissingDiscoveryCycles(1);
        when(stationTargetRepo.findAll()).thenReturn(List.of(stale));

        registryService.syncTargets();

        assertEquals(2, stale.getMissingDiscoveryCycles());
        assertFalse(stale.isEnabled());
        verify(stationTargetRepo).save(stale);
    }

    @Test
    void syncTargets_skipsDisableWhenDnsDiscoveryFailed() {
        when(topologyDiscovery.discover()).thenReturn(List.of());
        when(dnsDiscovery.discover()).thenReturn(List.of());
        when(dnsDiscovery.isLastDiscoveryFailed()).thenReturn(true);

        StationTarget stale = new StationTarget();
        stale.setId("ws01");
        stale.setDiscoverySource("dns");
        stale.setEnabled(true);
        stale.setMissingDiscoveryCycles(1);

        registryService.syncTargets();

        verify(stationTargetRepo, never()).save(stale);
    }
}
