package com.example.Backend.services.metricshub;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.Backend.entities.MetricSnapshot;
import com.example.Backend.entities.StationTarget;
import com.example.Backend.events.MetricsUpdatedEvent;
import com.example.Backend.repos.StationTargetRepo;
import com.example.Backend.services.MetricSnapshotProcessor;
import com.google.protobuf.InvalidProtocolBufferException;

import io.opentelemetry.proto.collector.metrics.v1.ExportMetricsServiceRequest;
import io.opentelemetry.proto.common.v1.KeyValue;
import io.opentelemetry.proto.metrics.v1.Gauge;
import io.opentelemetry.proto.metrics.v1.Metric;
import io.opentelemetry.proto.metrics.v1.NumberDataPoint;
import io.opentelemetry.proto.metrics.v1.ResourceMetrics;
import io.opentelemetry.proto.metrics.v1.ScopeMetrics;
import io.opentelemetry.proto.metrics.v1.Sum;
import io.opentelemetry.proto.resource.v1.Resource;

@Service
@ConditionalOnProperty(name = "monitoring.transport", havingValue = "metricshub")
public class OtlpMetricsIngestService {

    private static final Logger log = LoggerFactory.getLogger(OtlpMetricsIngestService.class);

    private final MetricSnapshotProcessor snapshotProcessor;
    private final StationTargetRepo stationTargetRepo;
    private final HostTargetResolver hostTargetResolver;
    private final ApplicationEventPublisher eventPublisher;

    public OtlpMetricsIngestService(MetricSnapshotProcessor snapshotProcessor,
                                    StationTargetRepo stationTargetRepo,
                                    HostTargetResolver hostTargetResolver,
                                    ApplicationEventPublisher eventPublisher) {
        this.snapshotProcessor = snapshotProcessor;
        this.stationTargetRepo = stationTargetRepo;
        this.hostTargetResolver = hostTargetResolver;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public void ingest(byte[] body) throws InvalidProtocolBufferException {
        if (body == null || body.length == 0) {
            return;
        }
        ExportMetricsServiceRequest request = ExportMetricsServiceRequest.parseFrom(body);
        boolean anyApplied = false;
        for (ResourceMetrics resourceMetrics : request.getResourceMetricsList()) {
            MetricSnapshot snap = toSnapshot(resourceMetrics);
            if (snap == null || snap.getHostname() == null || snap.getHostname().isBlank()) {
                continue;
            }
            Map<String, String> attrs = attributesToMap(resourceMetrics.getResource().getAttributesList());
            String hostLabel = firstNonBlank(attrs.get("host.name"), snap.getHostname());
            String nodeId = hostTargetResolver.resolveNodeId(hostLabel).orElse(null);
            snapshotProcessor.saveAndApply(snap, nodeId);
            touchLastSeen(nodeId);
            eventPublisher.publishEvent(new MetricsUpdatedEvent(this, nodeId));
            anyApplied = true;
        }
        if (anyApplied) {
            snapshotProcessor.ensureEdgesForMainLevel();
        }
    }

    private void touchLastSeen(String nodeId) {
        if (nodeId == null) {
            return;
        }
        LocalDateTime now = LocalDateTime.now();
        stationTargetRepo.findById(nodeId).ifPresent(t -> {
            t.setLastSeenAt(now);
            t.setLastError(null);
            stationTargetRepo.save(t);
        });
    }

    MetricSnapshot toSnapshot(ResourceMetrics resourceMetrics) {
        Resource resource = resourceMetrics.getResource();
        Map<String, String> attrs = attributesToMap(resource.getAttributesList());

        String hostName = firstNonBlank(
                attrs.get("host.name"),
                attrs.get("service.name"),
                attrs.get("agent.host.name"));
        if (hostName == null) {
            return null;
        }

        Double cpuPercent = null;
        Double memoryPercent = null;
        Double hostObserved = null;

        for (ScopeMetrics scopeMetrics : resourceMetrics.getScopeMetricsList()) {
            for (Metric metric : scopeMetrics.getMetricsList()) {
                String name = metric.getName();
                Double value = readMetricValue(metric);
                if (value == null) {
                    continue;
                }
                if ("metricshub.host.observed".equals(name)) {
                    hostObserved = value;
                } else if (name.startsWith("system.cpu.utilization")) {
                    if (name.contains("state=\"idle\"") || name.contains("state=idle")) {
                        continue;
                    }
                    cpuPercent = combinePercent(cpuPercent, value);
                } else if (name.startsWith("system.memory.utilization")
                        || "system.memory.usage".equals(name)) {
                    memoryPercent = combinePercent(memoryPercent, value);
                }
            }
        }

        MetricSnapshot snap = new MetricSnapshot();
        snap.setHostname(hostName.trim().toUpperCase());
        snap.setTimestamp(LocalDateTime.now());

        if (cpuPercent != null) {
            snap.setCpuPercent(cpuPercent);
        }
        if (memoryPercent != null) {
            snap.setRamUsedPercent(memoryPercent);
        }

        if (hostObserved != null) {
            snap.setStatus(hostObserved > 0 ? "online" : "offline");
        } else if (cpuPercent != null || memoryPercent != null) {
            snap.setStatus("online");
        } else {
            snap.setStatus("offline");
        }
        return snap;
    }

    private static Double readMetricValue(Metric metric) {
        if (metric.hasGauge()) {
            return firstDataPoint(metric.getGauge());
        }
        if (metric.hasSum()) {
            return firstDataPoint(metric.getSum());
        }
        return null;
    }

    private static Double firstDataPoint(Gauge gauge) {
        if (gauge.getDataPointsCount() == 0) {
            return null;
        }
        return numberValue(gauge.getDataPoints(0));
    }

    private static Double firstDataPoint(Sum sum) {
        if (sum.getDataPointsCount() == 0) {
            return null;
        }
        return numberValue(sum.getDataPoints(0));
    }

    private static Double numberValue(NumberDataPoint point) {
        if (point.hasAsDouble()) {
            return point.getAsDouble();
        }
        if (point.hasAsInt()) {
            return (double) point.getAsInt();
        }
        return null;
    }

    private static Double combinePercent(Double existing, double raw) {
        double pct = raw <= 1.0 ? raw * 100.0 : raw;
        if (existing == null) {
            return pct;
        }
        return Math.min(100.0, existing + pct);
    }

    private static Map<String, String> attributesToMap(List<KeyValue> attributes) {
        Map<String, String> map = new HashMap<>();
        for (KeyValue kv : attributes) {
            if (kv.hasValue() && kv.getValue().hasStringValue()) {
                map.put(kv.getKey(), kv.getValue().getStringValue());
            }
        }
        return map;
    }

    private static String firstNonBlank(String... values) {
        for (String v : values) {
            if (v != null && !v.isBlank()) {
                return v.trim();
            }
        }
        return null;
    }
}
