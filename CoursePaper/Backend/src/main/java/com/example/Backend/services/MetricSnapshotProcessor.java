package com.example.Backend.services;

import com.example.Backend.entities.Edge;
import com.example.Backend.entities.Level;
import com.example.Backend.entities.MetricSnapshot;
import com.example.Backend.entities.Node;
import com.example.Backend.repos.EdgeRepo;
import com.example.Backend.repos.LevelRepo;
import com.example.Backend.repos.MetricSnapshotRepo;
import com.example.Backend.repos.NodeRepo;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.StreamSupport;

@Service
public class MetricSnapshotProcessor {

    private static final Logger log = LoggerFactory.getLogger(MetricSnapshotProcessor.class);
    static final String DEFAULT_LEVEL_ID = "region:kam";

    private final MetricSnapshotRepo snapshotRepo;
    private final NodeRepo nodeRepo;
    private final LevelRepo levelRepo;
    private final EdgeRepo edgeRepo;
    private final ObjectMapper objectMapper;

    public MetricSnapshotProcessor(MetricSnapshotRepo snapshotRepo, NodeRepo nodeRepo,
                                   LevelRepo levelRepo, EdgeRepo edgeRepo,
                                   ObjectMapper objectMapper) {
        this.snapshotRepo = snapshotRepo;
        this.nodeRepo = nodeRepo;
        this.levelRepo = levelRepo;
        this.edgeRepo = edgeRepo;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public void ingestMachineNode(JsonNode machine, LocalDateTime timestamp) {
        MetricSnapshot snap = buildSnapshot(machine, timestamp);
        if (snap.getHostname() == null || snap.getHostname().isBlank()) {
            return;
        }
        saveAndApply(snap);
    }

    @Transactional
    public void saveAndApply(MetricSnapshot snap) {
        saveAndApply(snap, null);
    }

    @Transactional
    public void saveAndApply(MetricSnapshot snap, String preferredNodeId) {
        snapshotRepo.save(snap);
        updateNodeFromSnapshot(snap, preferredNodeId);
    }

    @Transactional
    public void markOffline(String hostname) {
        markOffline(hostname, null);
    }

    @Transactional
    public void markOffline(String hostname, String preferredNodeId) {
        if (preferredNodeId != null && !preferredNodeId.isBlank()) {
            nodeRepo.findById(preferredNodeId.trim()).ifPresent(node -> {
                node.setStatus("offline");
                nodeRepo.save(node);
            });
            return;
        }
        String host = hostname == null ? "" : hostname.trim();
        if (host.isEmpty()) {
            return;
        }
        MetricSnapshot snap = new MetricSnapshot();
        snap.setHostname(host.toUpperCase());
        snap.setTimestamp(LocalDateTime.now());
        snap.setStatus("offline");
        saveAndApply(snap);
    }

    public MetricSnapshot buildSnapshot(JsonNode machine, LocalDateTime timestamp) {
        String hostname = machine.path("hostname").asText("").trim();
        if (hostname.isEmpty()) {
            hostname = machine.path("computer").asText("").trim();
        }

        MetricSnapshot snap = new MetricSnapshot();
        snap.setHostname(hostname.isEmpty() ? hostname : hostname.toUpperCase());
        snap.setTimestamp(timestamp != null ? timestamp : LocalDateTime.now());
        snap.setCpuPercent(doubleOrNull(machine, "cpu_percent"));
        snap.setRamTotalGb(doubleOrNull(machine, "ram_total_gb"));
        snap.setRamUsedGb(doubleOrNull(machine, "ram_used_gb"));
        snap.setRamUsedPercent(doubleOrNull(machine, "ram_used_percent"));
        snap.setNetworkInBytesPerSec(longOrNull(machine, "network_in_bytes_sec"));
        snap.setNetworkOutBytesPerSec(longOrNull(machine, "network_out_bytes_sec"));
        snap.setIpAddress(textOrNull(machine, "ip"));
        snap.setMacAddress(textOrNull(machine, "mac"));
        snap.setOperatingSystem(textOrNull(machine, "os"));
        snap.setDomain(textOrNull(machine, "domain"));
        snap.setStatus(textOrNull(machine, "status"));

        JsonNode disks = machine.path("disks");
        if (disks.isArray() && !disks.isEmpty()) {
            try {
                snap.setDiskUsageJson(objectMapper.writeValueAsString(disks));
            } catch (com.fasterxml.jackson.core.JsonProcessingException ignored) {
                // skip disk JSON on serialization failure
            }
        }
        if (snap.getStatus() == null || snap.getStatus().isBlank()) {
            snap.setStatus(snap.getCpuPercent() != null ? "online" : "offline");
        }
        return snap;
    }

    public LocalDateTime parseTimestamp(String tsStr) {
        if (tsStr == null || tsStr.isBlank()) {
            return LocalDateTime.now();
        }
        try {
            return LocalDateTime.parse(tsStr, DateTimeFormatter.ISO_DATE_TIME);
        } catch (DateTimeParseException e) {
            return LocalDateTime.now();
        }
    }

    @Transactional
    public void ensureEdgesForMainLevel() {
        Level level = levelRepo.findById(DEFAULT_LEVEL_ID).orElse(null);
        if (level == null) {
            return;
        }

        List<Node> nodes = new ArrayList<>();
        nodeRepo.findByLevel_LevelId(DEFAULT_LEVEL_ID).forEach(nodes::add);
        if (nodes.size() < 2) {
            return;
        }

        Node server = null;
        List<Node> workstations = new ArrayList<>();
        for (Node n : nodes) {
            String dt = n.getDeviceType() != null ? n.getDeviceType().toLowerCase() : "";
            if ("server".equals(dt)) {
                server = n;
            } else if ("workstation".equals(dt)) {
                workstations.add(n);
            }
        }
        Node serverNode = server == null ? nodes.get(0) : server;
        final String serverId = serverNode.getNodeId();
        for (Node ws : workstations) {
            if (serverId.equals(ws.getNodeId())) {
                continue;
            }
            String edgeId = "main-" + serverId + "-" + ws.getNodeId();
            if (edgeRepo.findById(edgeId).isEmpty()) {
                Edge edge = new Edge();
                edge.setEdgeId(edgeId);
                edge.setLevel(level);
                edge.setSourceNodeId(serverId);
                edge.setTargetNodeId(ws.getNodeId());
                edge.setColor("#7375D8");
                edge.setLabel("");
                edgeRepo.save(edge);
                log.info("Created edge {} -> {}", serverId, ws.getNodeId());
            }
        }
    }

    private void updateNodeFromSnapshot(MetricSnapshot snap, String preferredNodeId) {
        Node node = null;
        if (preferredNodeId != null && !preferredNodeId.isBlank()) {
            node = nodeRepo.findById(preferredNodeId.trim()).orElse(null);
        }
        if (node == null) {
            Optional<Node> match = StreamSupport.stream(nodeRepo.findAll().spliterator(), false)
                    .filter(n -> matchesNode(n, snap))
                    .findFirst();
            node = match.orElse(null);
        }
        if (node == null) {
            log.debug("No node matched for metrics from {}", snap.getHostname());
            return;
        }

        if (snap.getCpuPercent() != null) {
            node.setCpuLoad(snap.getCpuPercent());
        }
        if (snap.getRamUsedPercent() != null) {
            node.setMemoryLoad(snap.getRamUsedPercent());
        }
        if (snap.getNetworkInBytesPerSec() != null) {
            node.setNetworkInKbps((double) snap.getNetworkInBytesPerSec() * 8 / 1000.0);
        }
        if (snap.getNetworkOutBytesPerSec() != null) {
            node.setNetworkOutKbps((double) snap.getNetworkOutBytesPerSec() * 8 / 1000.0);
        }
        if (snap.getStatus() != null) {
            node.setStatus(snap.getStatus());
        }
        if (snap.getIpAddress() != null && !snap.getIpAddress().isBlank()) {
            node.setIpAddress(snap.getIpAddress());
        }
        if (snap.getMacAddress() != null && !snap.getMacAddress().isBlank()) {
            node.setMacAddress(snap.getMacAddress());
        }
        if (snap.getOperatingSystem() != null && !snap.getOperatingSystem().isBlank()) {
            node.setOperatingSystem(snap.getOperatingSystem());
        }
        if (snap.getDomain() != null && !snap.getDomain().isBlank()) {
            node.setDomainName(snap.getDomain());
        }

        nodeRepo.save(node);
    }

    boolean matchesNode(Node node, MetricSnapshot snap) {
        if (node.getNodeRole() == com.example.Backend.domain.NodeRole.NAV
                || node.getNodeRole() == com.example.Backend.domain.NodeRole.ROOM) {
            return false;
        }
        String name = node.getName() != null ? node.getName().toUpperCase() : "";
        String station = node.getStationName() != null ? node.getStationName().toUpperCase() : "";
        String nodeId = node.getNodeId() != null ? node.getNodeId().toUpperCase() : "";
        String host = snap.getHostname() == null ? "" : snap.getHostname().toUpperCase();
        String hostBase = hostBase(host);

        if (name.equals(host) || station.equals(host) || nodeId.equals(host)) {
            return true;
        }
        if (!hostBase.isEmpty() && (nodeId.equals(hostBase) || name.equals(hostBase) || station.equals(hostBase))) {
            return true;
        }

        String nodeIp = node.getIpAddress() != null ? node.getIpAddress().trim() : "";
        String snapIp = snap.getIpAddress() != null ? snap.getIpAddress().trim() : "";
        if (!nodeIp.isEmpty() && !snapIp.isEmpty() && nodeIp.equals(snapIp)) {
            return true;
        }

        if (!name.isEmpty() && host.contains(name.replace(" ", ""))) {
            return true;
        }
        if (!nodeId.isEmpty() && host.contains(nodeId)) {
            return true;
        }
        return !station.isEmpty() && host.contains(station.replace(" ", ""));
    }

    private static String hostBase(String host) {
        if (host == null || host.isBlank()) {
            return "";
        }
        int dot = host.indexOf('.');
        return dot > 0 ? host.substring(0, dot) : host;
    }

    private static Double doubleOrNull(JsonNode node, String field) {
        JsonNode v = node.path(field);
        return v.isNumber() ? v.doubleValue() : null;
    }

    private static Long longOrNull(JsonNode node, String field) {
        JsonNode v = node.path(field);
        return v.isNumber() ? v.longValue() : null;
    }

    private static String textOrNull(JsonNode node, String field) {
        JsonNode v = node.path(field);
        if (v.isMissingNode() || v.isNull()) {
            return null;
        }
        String text = v.asText("");
        return text.isBlank() ? null : text;
    }
}
