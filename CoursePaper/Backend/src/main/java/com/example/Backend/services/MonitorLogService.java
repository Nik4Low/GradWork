package com.example.Backend.services;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.stereotype.Service;

import com.example.Backend.dto.StationDto;

@Service
public class MonitorLogService {

    private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("dd.MM HH:mm:ss");

    private final Map<String, String> lastState = new HashMap<>();

    public List<String> buildLogLines(List<StationDto> stations) {
        List<String> lines = new ArrayList<>();
        String ts = "[" + LocalDateTime.now().format(TS) + "]";

        for (StationDto station : stations) {
            String id = station.getId();
            if (id == null) {
                continue;
            }

            String name = resolveName(station);
            String ip = station.getIpAddress() != null ? station.getIpAddress() : "0.0.0.0";
            String status = station.getStatus() != null
                    ? station.getStatus().toLowerCase(Locale.ROOT) : "offline";
            double inKbps = station.getNetworkInKbps() == null ? 0.0 : station.getNetworkInKbps();
            double outKbps = station.getNetworkOutKbps() == null ? 0.0 : station.getNetworkOutKbps();
            long inB = Math.round(inKbps * 1000 / 8);
            long outB = Math.round(outKbps * 1000 / 8);

            String stateKey = status + "|" + (inB > 0 || outB > 0 ? "traffic" : "idle");
            String prev = lastState.get(id);
            if (stateKey.equals(prev)) {
                continue;
            }
            // Ignore initial seed "offline" before first successful poll.
            if (prev == null && !"online".equals(status)) {
                lastState.put(id, stateKey);
                continue;
            }
            lastState.put(id, stateKey);

            if ("online".equals(status)) {
                if (inB > 0 || outB > 0) {
                    lines.add(ts + " " + name + " - " + ip + " data exchange, "
                            + formatBytes(outB) + " sent, " + formatBytes(inB) + " received");
                } else {
                    lines.add(ts + " " + name + " - " + ip + " idle, connected");
                }
            } else {
                lines.add(ts + " " + name + " - " + ip + " offline, connection lost");
            }
        }
        return lines;
    }

    /** One summary line per poll cycle so the logs panel is not empty when status is unchanged. */
    public List<String> buildPollSummary(List<StationDto> stations) {
        if (stations == null || stations.isEmpty()) {
            return List.of();
        }
        int online = 0;
        for (StationDto s : stations) {
            if (s.getStatus() != null && "online".equalsIgnoreCase(s.getStatus())) {
                online++;
            }
        }
        String ts = "[" + LocalDateTime.now().format(TS) + "]";
        return List.of(ts + " Poll complete: " + online + "/" + stations.size() + " stations online");
    }

    public void reset() {
        lastState.clear();
    }

    private static String resolveName(StationDto station) {
        if (station.getStationName() != null && !station.getStationName().isBlank()) {
            return station.getStationName().toLowerCase(Locale.ROOT);
        }
        if (station.getName() != null && !station.getName().isBlank()) {
            return station.getName().toLowerCase(Locale.ROOT);
        }
        return station.getId().toLowerCase(Locale.ROOT);
    }

    static String formatBytes(long bytes) {
        if (bytes < 1024) {
            return bytes + " bytes";
        }
        if (bytes < 1_048_576) {
            return String.format(Locale.ROOT, "%.2f KB", bytes / 1024.0);
        }
        return String.format(Locale.ROOT, "%.2f MB", bytes / 1_048_576.0);
    }
}
