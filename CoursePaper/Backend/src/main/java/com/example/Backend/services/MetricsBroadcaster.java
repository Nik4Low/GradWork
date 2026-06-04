package com.example.Backend.services;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

import com.example.Backend.config.MonitoringProperties;
import com.example.Backend.dto.StationDto;
import com.example.Backend.events.MetricsUpdatedEvent;

@Component
public class MetricsBroadcaster {

    public static final String TOPIC_STATIONS = "/topic/stations";
    public static final String TOPIC_STATION_UPDATES = "/topic/station-updates";
    public static final String TOPIC_LOGS = "/topic/logs";

    private final SimpMessagingTemplate messagingTemplate;
    private final MonitoringService monitoringService;
    private final MonitorLogService monitorLogService;
    private final MonitoringProperties monitoringProperties;
    private final AtomicLong lastFullBroadcastMs = new AtomicLong(0);

    public MetricsBroadcaster(SimpMessagingTemplate messagingTemplate,
                              MonitoringService monitoringService,
                              MonitorLogService monitorLogService,
                              MonitoringProperties monitoringProperties) {
        this.messagingTemplate = messagingTemplate;
        this.monitoringService = monitoringService;
        this.monitorLogService = monitorLogService;
        this.monitoringProperties = monitoringProperties;
    }

    @EventListener
    public void onMetricsUpdated(MetricsUpdatedEvent event) {
        String stationId = event.getStationId();
        if (stationId != null && !stationId.isBlank()) {
            publishStationPatch(stationId);
            return;
        }
        publishFullStationsDebounced();
    }

    private void publishStationPatch(String stationId) {
        monitoringService.getStation(stationId).ifPresent(station -> {
            messagingTemplate.convertAndSend(TOPIC_STATION_UPDATES, station);
            List<String> logLines = monitorLogService.buildLogLines(List.of(station));
            if (!logLines.isEmpty()) {
                messagingTemplate.convertAndSend(TOPIC_LOGS, logLines);
            }
        });
    }

    private void publishFullStationsDebounced() {
        long debounce = monitoringProperties.getWs().getDebounceMs();
        long now = System.currentTimeMillis();
        long last = lastFullBroadcastMs.get();
        if (now - last < debounce) {
            return;
        }
        if (!lastFullBroadcastMs.compareAndSet(last, now)) {
            return;
        }

        List<StationDto> stations = monitoringService.getStations();
        messagingTemplate.convertAndSend(TOPIC_STATIONS, stations);

        List<String> logLines = new ArrayList<>(monitorLogService.buildLogLines(stations));
        if (logLines.isEmpty()) {
            logLines.addAll(monitorLogService.buildPollSummary(stations));
        }
        if (!logLines.isEmpty()) {
            messagingTemplate.convertAndSend(TOPIC_LOGS, logLines);
        }
    }
}
