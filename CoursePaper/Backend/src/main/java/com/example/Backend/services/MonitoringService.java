package com.example.Backend.services;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.example.Backend.dto.StationDto;
import com.example.Backend.entities.MetricSnapshot;
import com.example.Backend.entities.Node;
import com.example.Backend.entities.StationTarget;
import com.example.Backend.repos.MetricSnapshotRepo;
import com.example.Backend.repos.NodeRepo;
import com.example.Backend.repos.StationTargetRepo;
import com.example.Backend.services.monitoring.StationHealthService;

@Service
public class MonitoringService {
    private final NodeRepo nodeRepo;
    private final MetricSnapshotRepo snapshotRepo;
    private final StationTargetRepo stationTargetRepo;
    private final NodeMapper nodeMapper;
    private final StationHealthService stationHealthService;

    public MonitoringService(NodeRepo nodeRepo, MetricSnapshotRepo snapshotRepo,
                             StationTargetRepo stationTargetRepo, NodeMapper nodeMapper,
                             StationHealthService stationHealthService) {
        this.nodeRepo = nodeRepo;
        this.snapshotRepo = snapshotRepo;
        this.stationTargetRepo = stationTargetRepo;
        this.nodeMapper = nodeMapper;
        this.stationHealthService = stationHealthService;
    }

    public List<StationDto> getStations() {
        Map<String, StationTarget> targetsById = new HashMap<>();
        for (StationTarget t : stationTargetRepo.findAll()) {
            targetsById.put(t.getId(), t);
        }

        List<StationDto> stations = new ArrayList<>();
        for (Node node : nodeRepo.findAll()) {
            if (node.getDeviceType() != null && !node.getDeviceType().isBlank()) {
                StationDto dto = nodeMapper.toStationDto(node);
                StationTarget target = targetsById.get(node.getNodeId());
                if (target != null) {
                    stationHealthService.applyToDto(dto, target);
                } else {
                    stationHealthService.applyToDto(dto, node.getNodeId());
                }
                stations.add(dto);
            }
        }
        return stations;
    }

    public Optional<StationDto> getStation(String stationId) {
        return nodeRepo.findById(stationId).map(node -> {
            StationDto dto = nodeMapper.toStationDto(node);
            stationTargetRepo.findById(stationId).ifPresentOrElse(
                    t -> stationHealthService.applyToDto(dto, t),
                    () -> stationHealthService.applyToDto(dto, stationId));
            return dto;
        });
    }

    public List<MetricSnapshot> getHistory(String stationId, int minutes) {
        Node node = nodeRepo.findById(stationId).orElse(null);
        if (node == null) return List.of();

        LocalDateTime since = LocalDateTime.now().minusMinutes(minutes);
        String hostname = resolveHostname(node);
        if (hostname == null) return List.of();

        return snapshotRepo.findByHostnameIgnoreCaseAndTimestampAfterOrderByTimestampAsc(hostname, since);
    }

    private String resolveHostname(Node node) {
        if (node.getStationName() != null && !node.getStationName().isBlank())
            return node.getStationName();
        if (node.getName() != null && !node.getName().isBlank())
            return node.getName();
        return node.getNodeId();
    }
}
