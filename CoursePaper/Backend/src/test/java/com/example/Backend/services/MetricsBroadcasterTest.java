package com.example.Backend.services;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import com.example.Backend.config.MonitoringProperties;
import com.example.Backend.dto.StationDto;
import com.example.Backend.events.MetricsUpdatedEvent;

@ExtendWith(MockitoExtension.class)
class MetricsBroadcasterTest {

    @Mock private SimpMessagingTemplate messagingTemplate;
    @Mock private MonitoringService monitoringService;
    @Mock private MonitorLogService monitorLogService;

    private MetricsBroadcaster broadcaster;

    @BeforeEach
    @SuppressWarnings("unused")
    void initBroadcaster() {
        MonitoringProperties props = new MonitoringProperties();
        props.getWs().setDebounceMs(0);
        broadcaster = new MetricsBroadcaster(messagingTemplate, monitoringService, monitorLogService, props);
    }

    @Test
    void onMetricsUpdated_publishesStationPatch() {
        StationDto station = new StationDto();
        station.setId("ws01");
        station.setStatus("online");

        when(monitoringService.getStation("ws01")).thenReturn(Optional.of(station));
        when(monitorLogService.buildLogLines(List.of(station))).thenReturn(List.of("[log] ws01 online"));

        broadcaster.onMetricsUpdated(new MetricsUpdatedEvent(this, "ws01"));

        verify(messagingTemplate).convertAndSend(eq(MetricsBroadcaster.TOPIC_STATION_UPDATES), eq(station));
        verify(messagingTemplate, never()).convertAndSend(eq(MetricsBroadcaster.TOPIC_STATIONS), eq(List.of(station)));
    }

    @Test
    void onMetricsUpdated_publishesFullListWhenNoStationId() {
        StationDto station = new StationDto();
        station.setId("lab-dc");
        station.setStatus("online");

        when(monitoringService.getStations()).thenReturn(List.of(station));
        when(monitorLogService.buildLogLines(List.of(station))).thenReturn(List.of());

        broadcaster.onMetricsUpdated(new MetricsUpdatedEvent(this));

        verify(messagingTemplate).convertAndSend(eq(MetricsBroadcaster.TOPIC_STATIONS), eq(List.of(station)));
    }

    @Test
    void onMetricsUpdated_skipsLogsWhenEmpty() {
        when(monitoringService.getStations()).thenReturn(List.of());
        when(monitorLogService.buildLogLines(List.of())).thenReturn(List.of());
        when(monitorLogService.buildPollSummary(List.of())).thenReturn(List.of());

        broadcaster.onMetricsUpdated(new MetricsUpdatedEvent(this));

        verify(messagingTemplate).convertAndSend(eq(MetricsBroadcaster.TOPIC_STATIONS), eq(List.of()));
    }
}
