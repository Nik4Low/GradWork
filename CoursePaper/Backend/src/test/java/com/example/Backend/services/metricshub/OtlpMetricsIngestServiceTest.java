package com.example.Backend.services.metricshub;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import com.example.Backend.entities.MetricSnapshot;
import com.example.Backend.entities.StationTarget;
import com.example.Backend.events.MetricsUpdatedEvent;
import com.example.Backend.repos.StationTargetRepo;
import com.example.Backend.services.MetricSnapshotProcessor;
import com.google.protobuf.InvalidProtocolBufferException;

import io.opentelemetry.proto.collector.metrics.v1.ExportMetricsServiceRequest;
import io.opentelemetry.proto.common.v1.AnyValue;
import io.opentelemetry.proto.common.v1.KeyValue;
import io.opentelemetry.proto.metrics.v1.Gauge;
import io.opentelemetry.proto.metrics.v1.Metric;
import io.opentelemetry.proto.metrics.v1.NumberDataPoint;
import io.opentelemetry.proto.metrics.v1.ResourceMetrics;
import io.opentelemetry.proto.metrics.v1.ScopeMetrics;
import io.opentelemetry.proto.resource.v1.Resource;

@ExtendWith(MockitoExtension.class)
class OtlpMetricsIngestServiceTest {

    @Mock private MetricSnapshotProcessor snapshotProcessor;
    @Mock private StationTargetRepo stationTargetRepo;
    @Mock private HostTargetResolver hostTargetResolver;
    @Mock private ApplicationEventPublisher eventPublisher;

    private OtlpMetricsIngestService service;

    @BeforeEach
    void setUp() {
        service = new OtlpMetricsIngestService(
                snapshotProcessor, stationTargetRepo, hostTargetResolver, eventPublisher);
    }

    @Test
    void ingest_mapsCpuAndHostObserved() throws InvalidProtocolBufferException {
        when(hostTargetResolver.resolveNodeId("LAB-DC")).thenReturn(Optional.of("lab-dc"));
        StationTarget target = new StationTarget();
        target.setId("lab-dc");
        when(stationTargetRepo.findById("lab-dc")).thenReturn(Optional.of(target));

        byte[] payload = sampleRequest("LAB-DC", 0.12, 1.0).toByteArray();
        service.ingest(payload);

        verify(snapshotProcessor).saveAndApply(any(MetricSnapshot.class), eq("lab-dc"));
        verify(snapshotProcessor).ensureEdgesForMainLevel();
        verify(eventPublisher).publishEvent(any(MetricsUpdatedEvent.class));
        verify(stationTargetRepo).save(target);
    }

    @Test
    void toSnapshot_marksOfflineWhenNotObserved() {
        MetricSnapshot snap = service.toSnapshot(sampleResourceMetrics("WS01", null, 0.0));
        org.junit.jupiter.api.Assertions.assertEquals("offline", snap.getStatus());
    }

    @Test
    void ingest_diskOnly_doesNotTouchLastSeen() throws InvalidProtocolBufferException {
        when(hostTargetResolver.resolveNodeId("LAB-DEV")).thenReturn(Optional.of("lab-dev"));

        ResourceMetrics rm = ResourceMetrics.newBuilder()
                .setResource(Resource.newBuilder().addAttributes(kv("host.name", "LAB-DEV")))
                .addScopeMetrics(ScopeMetrics.newBuilder()
                        .addMetrics(gauge("metricshub.host.observed", 1.0))
                        .addMetrics(gauge("system.filesystem.utilization{mountpoint=\"C:\\\\\"}", 0.42)))
                .build();
        service.ingest(ExportMetricsServiceRequest.newBuilder().addResourceMetrics(rm).build().toByteArray());

        verify(snapshotProcessor).saveAndApply(any(MetricSnapshot.class), eq("lab-dev"));
        verify(stationTargetRepo, org.mockito.Mockito.never()).save(any());
    }

    @Test
    void toSnapshot_mapsDiskUtilization() {
        ResourceMetrics rm = ResourceMetrics.newBuilder()
                .setResource(Resource.newBuilder().addAttributes(kv("host.name", "LAB-DEV")))
                .addScopeMetrics(ScopeMetrics.newBuilder()
                        .addMetrics(gauge("system.filesystem.utilization{mountpoint=\"C:\\\\\"}", 0.42)))
                .build();
        MetricSnapshot snap = service.toSnapshot(rm);
        org.junit.jupiter.api.Assertions.assertNotNull(snap.getDiskUsageJson());
        org.junit.jupiter.api.Assertions.assertTrue(snap.getDiskUsageJson().contains("usedPercent"));
    }

    private static ExportMetricsServiceRequest sampleRequest(String host, double cpuUtil, double observed) {
        return ExportMetricsServiceRequest.newBuilder()
                .addResourceMetrics(sampleResourceMetrics(host, cpuUtil, observed))
                .build();
    }

    private static ResourceMetrics sampleResourceMetrics(String host, Double cpuUtil, double observed) {
        ResourceMetrics.Builder rm = ResourceMetrics.newBuilder()
                .setResource(Resource.newBuilder()
                        .addAttributes(kv("host.name", host)));

        ScopeMetrics.Builder sm = ScopeMetrics.newBuilder();
        sm.addMetrics(gauge("metricshub.host.observed", observed));
        if (cpuUtil != null) {
            sm.addMetrics(gauge("system.cpu.utilization", cpuUtil));
        }
        return rm.addScopeMetrics(sm).build();
    }

    private static Metric gauge(String name, double value) {
        return Metric.newBuilder()
                .setName(name)
                .setGauge(Gauge.newBuilder()
                        .addDataPoints(NumberDataPoint.newBuilder().setAsDouble(value)))
                .build();
    }

    private static KeyValue kv(String key, String value) {
        return KeyValue.newBuilder()
                .setKey(key)
                .setValue(AnyValue.newBuilder().setStringValue(value))
                .build();
    }
}
