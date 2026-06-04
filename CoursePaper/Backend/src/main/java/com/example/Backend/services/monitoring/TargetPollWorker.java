package com.example.Backend.services.monitoring;

import java.io.IOException;
import java.time.Duration;
import java.time.LocalDateTime;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Component;

import com.example.Backend.config.MetricshubProperties;
import com.example.Backend.config.MonitoringProperties;
import com.example.Backend.config.SshProperties;
import com.example.Backend.entities.StationTarget;
import com.example.Backend.events.MetricsUpdatedEvent;
import com.example.Backend.repos.StationTargetRepo;
import com.example.Backend.services.MetricSnapshotProcessor;
import com.example.Backend.services.MetricsJsonParser;
import com.example.Backend.services.WindowsMetricsScriptBuilder;
import com.example.Backend.services.ssh.SshRemoteExecutor;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@Component
@ConditionalOnExpression(
        "'${monitoring.transport:ssh}' == 'ssh' || '${monitoring.metricshub.supplement-ssh:false}' == 'true'")
public class TargetPollWorker {

    private static final Logger log = LoggerFactory.getLogger(TargetPollWorker.class);

    private final StationTargetRepo targetRepo;
    private final MetricSnapshotProcessor snapshotProcessor;
    private final SshRemoteExecutor sshExecutor;
    private final SshProperties sshProperties;
    private final MonitoringProperties monitoringProperties;
    private final MetricshubProperties metricshubProperties;
    private final ObjectMapper objectMapper;
    private final ApplicationEventPublisher eventPublisher;
    private final TargetPollCircuitBreaker circuitBreaker;

    public TargetPollWorker(StationTargetRepo targetRepo,
                            MetricSnapshotProcessor snapshotProcessor,
                            SshRemoteExecutor sshExecutor,
                            SshProperties sshProperties,
                            MonitoringProperties monitoringProperties,
                            MetricshubProperties metricshubProperties,
                            ObjectMapper objectMapper,
                            ApplicationEventPublisher eventPublisher,
                            TargetPollCircuitBreaker circuitBreaker) {
        this.targetRepo = targetRepo;
        this.snapshotProcessor = snapshotProcessor;
        this.sshExecutor = sshExecutor;
        this.sshProperties = sshProperties;
        this.monitoringProperties = monitoringProperties;
        this.metricshubProperties = metricshubProperties;
        this.objectMapper = objectMapper;
        this.eventPublisher = eventPublisher;
        this.circuitBreaker = circuitBreaker;
    }

    public void pollById(String targetId) {
        if (targetId == null || targetId.isBlank()) {
            return;
        }
        targetRepo.findById(targetId).ifPresent(this::pollTarget);
    }

    public void pollTarget(StationTarget target) {
        if (target == null || target.getId() == null) {
            return;
        }
        String targetId = target.getId();

        if (sshProperties.isSkippedTarget(targetId)) {
            log.debug("SSH poll skipped for {} (monitoring.ssh.skip-target-ids)", targetId);
            return;
        }

        if (shouldSkipSshDueToFreshOtlp(target)) {
            log.debug("SSH poll skipped for {} (fresh OTLP ingest)", targetId);
            return;
        }

        if (circuitBreaker.isOpen(targetId)) {
            if (!circuitBreaker.shouldProbe(targetId)) {
                log.debug("SSH poll skipped for {} (circuit open)", targetId);
                publishUpdate(targetId);
                return;
            }
            circuitBreaker.markProbeAttempt(targetId);
        }

        String connectionHost = target.connectionHost();
        String metricsLabel = metricsDisplayLabel(target);
        try {
            String remoteCmd = WindowsMetricsScriptBuilder.buildRemotePowerShellCommand(metricsLabel);
            SshRemoteExecutor.SshResult result = sshExecutor.execute(connectionHost, remoteCmd, sshProperties);

            JsonNode root = MetricsJsonParser.parseJsonOutput(objectMapper, result.output(), "SSH");
            if (root == null) {
                if (result.exitCode() != 0) {
                    recordFailure(target, "SSH exit " + result.exitCode() + ": "
                            + MetricsJsonParser.truncate(result.output()));
                } else {
                    recordFailure(target, "Empty or invalid JSON from " + connectionHost);
                }
                publishUpdate(targetId);
                return;
            }
            if (result.exitCode() != 0) {
                log.debug("SSH exit {} for {} but metrics JSON present", result.exitCode(), targetId);
            }

            if ("offline".equalsIgnoreCase(root.path("status").asText(""))) {
                String err = root.path("error").asText("");
                recordFailure(target, err.isBlank() ? "Metrics script error on host" : err);
                publishUpdate(targetId);
                return;
            }

            snapshotProcessor.saveAndApply(
                    snapshotProcessor.buildSnapshot(root, LocalDateTime.now()), targetId);
            target.setLastSeenAt(LocalDateTime.now());
            target.setLastError(null);
            targetRepo.save(target);
            circuitBreaker.recordSuccess(targetId);
            log.info("SSH poll OK: {} ({}) cpu={}%", targetId, connectionHost,
                    root.path("cpu_percent").asText("?"));

        } catch (IOException | RuntimeException e) {
            recordFailure(target, e.getMessage());
            if (isHostUnreachable(e.getMessage())) {
                circuitBreaker.recordConnectFailure(targetId);
            }
        }
        publishUpdate(targetId);
    }

    private boolean shouldSkipSshDueToFreshOtlp(StationTarget target) {
        if (!"metricshub".equalsIgnoreCase(monitoringProperties.getTransport())
                || !metricshubProperties.isSupplementSsh()) {
            return false;
        }
        LocalDateTime seen = target.getLastSeenAt();
        if (seen == null) {
            return false;
        }
        long freshSec = metricshubProperties.getSkipSshIfOtlpFreshSec();
        return Duration.between(seen, LocalDateTime.now()).getSeconds() < freshSec;
    }

    private void publishUpdate(String targetId) {
        eventPublisher.publishEvent(new MetricsUpdatedEvent(this, targetId));
    }

    static String metricsDisplayLabel(StationTarget target) {
        String id = target.getId() != null ? target.getId() : "";
        return switch (id) {
            case "lab-dc" -> "LAB-DC";
            case "ws01" -> "WS01";
            case "lab-dev" -> "LAB-DEV";
            default -> target.getHostname() != null ? target.getHostname() : id;
        };
    }

    static boolean isHostUnreachable(String error) {
        if (error == null) {
            return false;
        }
        String e = error.toLowerCase();
        if (e.contains("timeout expired")) {
            return false;
        }
        return e.contains("connection timed out: connect")
                || e.contains("connect timed out")
                || e.contains("connection refused")
                || e.contains("no route to host")
                || e.contains("network is unreachable");
    }

    private void recordFailure(StationTarget target, String error) {
        String msg = error == null ? "unknown error" : MetricsJsonParser.truncate(error);
        target.setLastError(msg);
        targetRepo.save(target);
        log.warn("SSH poll failed for {} ({}): {}", target.getId(), target.connectionHost(), msg);
    }
}
