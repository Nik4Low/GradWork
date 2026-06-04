package com.example.Backend.services.discovery;

import java.util.ArrayList;
import java.util.List;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import com.example.Backend.config.MonitoringProperties;
import com.example.Backend.domain.DeviceProps;
import com.example.Backend.domain.NodeRole;
import com.example.Backend.entities.Node;
import com.example.Backend.repos.NodeRepo;

@Service
@ConditionalOnProperty(name = "monitoring.discovery.topology.enabled", havingValue = "true", matchIfMissing = true)
public class TopologyTargetDiscoveryService {

    private final NodeRepo nodeRepo;
    private final MonitoringProperties monitoringProperties;

    public TopologyTargetDiscoveryService(NodeRepo nodeRepo, MonitoringProperties monitoringProperties) {
        this.nodeRepo = nodeRepo;
        this.monitoringProperties = monitoringProperties;
    }

    public List<DiscoveredTarget> discover() {
        if (!monitoringProperties.getDiscovery().getTopology().isEnabled()) {
            return List.of();
        }
        List<DiscoveredTarget> out = new ArrayList<>();
        for (Node node : nodeRepo.findByNodeRole(NodeRole.DEVICE)) {
            String ip = resolveIp(node);
            if (ip == null || ip.isBlank()) {
                continue;
            }
            String hostname = resolveHostname(node, ip);
            out.add(new DiscoveredTarget(node.getNodeId(), hostname, ip.trim(), "topology"));
        }
        return out;
    }

    private static String resolveIp(Node node) {
        if (node.getIpAddress() != null && !node.getIpAddress().isBlank()) {
            return node.getIpAddress().trim();
        }
        DeviceProps props = node.getDeviceProps();
        if (props != null && props.getSwitchManagementIp() != null && !props.getSwitchManagementIp().isBlank()) {
            return props.getSwitchManagementIp().trim();
        }
        return null;
    }

    private static String resolveHostname(Node node, String ip) {
        DeviceProps props = node.getDeviceProps();
        if (props != null && props.getWorkstationRemoteEndpoint() != null
                && !props.getWorkstationRemoteEndpoint().isBlank()) {
            return props.getWorkstationRemoteEndpoint().trim();
        }
        if (node.getDomainName() != null && !node.getDomainName().isBlank()
                && node.getName() != null && !node.getName().isBlank()) {
            String shortName = node.getName().trim().toLowerCase();
            return shortName + "." + node.getDomainName().trim();
        }
        if (node.getStationName() != null && !node.getStationName().isBlank()) {
            return node.getStationName().trim();
        }
        return ip;
    }
}
