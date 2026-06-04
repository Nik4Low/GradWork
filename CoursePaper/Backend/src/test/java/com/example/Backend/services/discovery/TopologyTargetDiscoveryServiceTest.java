package com.example.Backend.services.discovery;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.example.Backend.config.MonitoringProperties;
import com.example.Backend.domain.DeviceProps;
import com.example.Backend.domain.NodeRole;
import com.example.Backend.entities.Node;
import com.example.Backend.repos.NodeRepo;

@ExtendWith(MockitoExtension.class)
class TopologyTargetDiscoveryServiceTest {

    @Mock private NodeRepo nodeRepo;

    private TopologyTargetDiscoveryService discoveryService;

    @BeforeEach
    void setUp() {
        MonitoringProperties props = new MonitoringProperties();
        props.getDiscovery().getTopology().setEnabled(true);
        discoveryService = new TopologyTargetDiscoveryService(nodeRepo, props);
    }

    @Test
    void discover_mapsDeviceNodesWithIp() {
        Node node = new Node();
        node.setNodeId("ws01");
        node.setNodeRole(NodeRole.DEVICE);
        node.setIpAddress("192.168.10.10");
        node.setDomainName("lab.local");
        node.setName("ws01");
        DeviceProps props = new DeviceProps();
        props.setWorkstationRemoteEndpoint("ws01.lab.local");
        node.setDeviceProps(props);

        when(nodeRepo.findByNodeRole(NodeRole.DEVICE)).thenReturn(List.of(node));

        List<DiscoveredTarget> found = discoveryService.discover();

        assertEquals(1, found.size());
        assertEquals("ws01", found.get(0).id());
        assertEquals("192.168.10.10", found.get(0).ipOverride());
        assertEquals("topology", found.get(0).source());
    }
}
