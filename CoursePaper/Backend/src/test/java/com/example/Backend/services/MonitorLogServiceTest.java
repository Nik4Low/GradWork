package com.example.Backend.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.example.Backend.dto.StationDto;

class MonitorLogServiceTest {

    private MonitorLogService logService;

    @BeforeEach
    @SuppressWarnings("unused")
    void initLogService() {
        logService = new MonitorLogService();
    }

    @Test
    void buildLogLines_emitsOnFirstOnlineState() {
        StationDto ws = station("ws01", "WS01", "192.168.10.10", "online", 0.0, 0.0);

        List<String> lines = logService.buildLogLines(List.of(ws));

        assertEquals(1, lines.size());
        assertTrue(lines.get(0).contains("ws01"));
        assertTrue(lines.get(0).contains("idle, connected"));
    }

    @Test
    void buildLogLines_skipsUnchangedState() {
        StationDto ws = station("ws01", "WS01", "192.168.10.10", "online", 0.0, 0.0);
        logService.buildLogLines(List.of(ws));

        List<String> second = logService.buildLogLines(List.of(ws));

        assertTrue(second.isEmpty());
    }

    @Test
    void buildLogLines_emitsTrafficChange() {
        StationDto idle = station("ws01", "WS01", "10.0.0.1", "online", 0.0, 0.0);
        logService.buildLogLines(List.of(idle));

        StationDto traffic = station("ws01", "WS01", "10.0.0.1", "online", 8.0, 16.0);
        List<String> lines = logService.buildLogLines(List.of(traffic));

        assertEquals(1, lines.size());
        assertTrue(lines.get(0).contains("data exchange"));
    }

    private static StationDto station(String id, String name, String ip, String status,
                                      double inKbps, double outKbps) {
        StationDto dto = new StationDto();
        dto.setId(id);
        dto.setName(name);
        dto.setStationName(name);
        dto.setIpAddress(ip);
        dto.setStatus(status);
        dto.setNetworkInKbps(inKbps);
        dto.setNetworkOutKbps(outKbps);
        return dto;
    }
}
