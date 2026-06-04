package com.example.Backend.services.monitoring;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.context.ApplicationEventPublisher;

import com.example.Backend.config.MetricshubProperties;
import com.example.Backend.config.MonitoringProperties;
import com.example.Backend.config.SshProperties;
import com.example.Backend.entities.MetricSnapshot;
import com.example.Backend.entities.StationTarget;
import com.example.Backend.events.MetricsUpdatedEvent;
import com.example.Backend.repos.StationTargetRepo;
import com.example.Backend.services.MetricSnapshotProcessor;
import com.example.Backend.services.MetricsJsonParser;
import com.example.Backend.services.ssh.SshRemoteExecutor;
import com.fasterxml.jackson.databind.ObjectMapper;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TargetPollWorkerTest {

    @Mock private StationTargetRepo targetRepo;
    @Mock private MetricSnapshotProcessor snapshotProcessor;
    @Mock private SshRemoteExecutor sshExecutor;
    @Mock private ApplicationEventPublisher eventPublisher;
    @Mock private TargetPollCircuitBreaker circuitBreaker;

    private SshProperties sshProperties;
    private MonitoringProperties monitoringProperties;
    private MetricshubProperties metricshubProperties;
    private TargetPollWorker worker;
    private ObjectMapper objectMapper;

    @BeforeEach
    void initWorker() {
        sshProperties = new SshProperties();
        sshProperties.setUser("LAB\\monitor");
        sshProperties.setPassword("secret");
        sshProperties.setCommandTimeoutSec(8);
        monitoringProperties = new MonitoringProperties();
        monitoringProperties.setTransport("ssh");
        metricshubProperties = new MetricshubProperties();
        objectMapper = new ObjectMapper();
        worker = new TargetPollWorker(
                targetRepo, snapshotProcessor, sshExecutor,
                sshProperties, monitoringProperties, metricshubProperties,
                objectMapper, eventPublisher, circuitBreaker);
        when(circuitBreaker.isOpen(any())).thenReturn(false);
    }

    @Test
    void pollTarget_parsesOnlineJsonAndUpdatesTarget() throws Exception {
        StationTarget target = new StationTarget();
        target.setId("ws01");
        target.setHostname("ws01.lab.local");

        String json = """
                {"hostname":"WS01","status":"online","cpu_percent":12.5}\
                """;
        when(sshExecutor.execute(any(), any(), any()))
                .thenReturn(new SshRemoteExecutor.SshResult(0, json));

        worker.pollTarget(target);

        verify(snapshotProcessor).saveAndApply(nullable(MetricSnapshot.class), eq("ws01"));
        verify(circuitBreaker).recordSuccess("ws01");
        verify(eventPublisher).publishEvent(any(MetricsUpdatedEvent.class));
    }

    @Test
    void pollTarget_recordsCircuitFailureOnConnectTimeout() throws Exception {
        StationTarget target = new StationTarget();
        target.setId("ws01");
        target.setHostname("ws01.lab.local");

        when(sshExecutor.execute(any(), any(), any()))
                .thenThrow(new java.io.IOException("Connection timed out: connect"));

        worker.pollTarget(target);

        verify(circuitBreaker).recordConnectFailure("ws01");
        verify(snapshotProcessor, never()).markOffline(any(), any());
    }

    @Test
    void isHostUnreachable_distinguishesCommandTimeoutFromConnect() {
        assertEquals(false, TargetPollWorker.isHostUnreachable("Timeout expired: 15 SECONDS"));
        assertEquals(true, TargetPollWorker.isHostUnreachable("Connection timed out: connect"));
    }

    @Test
    void pollTarget_skipsConfiguredIds() throws Exception {
        sshProperties.setSkipTargetIds("lab-dc");
        StationTarget target = new StationTarget();
        target.setId("lab-dc");
        target.setHostname("lab-dc.lab.local");

        worker.pollTarget(target);

        verify(sshExecutor, never()).execute(any(), any(), any());
    }

    @Test
    void metricsDisplayLabel_usesShortNames() {
        StationTarget ws = new StationTarget();
        ws.setId("ws01");
        ws.setHostname("ws01.lab.local");
        assertEquals("WS01", TargetPollWorker.metricsDisplayLabel(ws));
    }

    @Test
    void extractJsonLine_delegatesToMetricsJsonParser() {
        String mixed = "stderr line\n{\"status\":\"online\"}\n";
        assertEquals("{\"status\":\"online\"}", MetricsJsonParser.extractJsonLine(mixed));
    }
}
