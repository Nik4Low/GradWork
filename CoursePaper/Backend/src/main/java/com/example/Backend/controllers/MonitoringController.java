package com.example.Backend.controllers;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.example.Backend.dto.MetricSnapshotDto;
import com.example.Backend.dto.StationDto;
import com.example.Backend.services.MonitoringService;

@RestController
@RequestMapping("/api/monitor")
public class MonitoringController {
    private final MonitoringService monitoringService;

    public MonitoringController(MonitoringService monitoringService) {
        this.monitoringService = monitoringService;
    }

    @GetMapping("/stations")
    public List<StationDto> stations() {
        return monitoringService.getStations();
    }

    @GetMapping("/stations/{stationId}")
    public ResponseEntity<StationDto> station(@PathVariable String stationId) {
        return monitoringService.getStation(stationId)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/stations/{stationId}/history")
    public List<MetricSnapshotDto> history(
            @PathVariable String stationId,
            @RequestParam(defaultValue = "5") int minutes) {
        return monitoringService.getHistory(stationId, minutes)
                .stream()
                .map(MetricSnapshotDto::from)
                .toList();
    }
}
