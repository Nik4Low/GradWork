package com.example.Backend.services.monitoring;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;

import com.example.Backend.config.MonitoringExecutorConfig;
import com.example.Backend.config.SshProperties;
import com.example.Backend.entities.StationTarget;
import com.example.Backend.repos.StationTargetRepo;
import com.example.Backend.services.MetricSnapshotProcessor;
import com.example.Backend.services.monitoring.MonitoringTargetFilter;

@Service
@ConditionalOnExpression(
        "'${monitoring.transport:ssh}' == 'ssh' || '${monitoring.metricshub.supplement-ssh:false}' == 'true'")
public class MonitoringPollScheduler {

    private static final Logger log = LoggerFactory.getLogger(MonitoringPollScheduler.class);

    private final StationTargetRepo targetRepo;
    private final TargetPollWorker pollWorker;
    private final MetricSnapshotProcessor snapshotProcessor;
    private final SshProperties sshProperties;
    private final ThreadPoolTaskExecutor pollExecutor;

    public MonitoringPollScheduler(StationTargetRepo targetRepo,
                                   TargetPollWorker pollWorker,
                                   MetricSnapshotProcessor snapshotProcessor,
                                   SshProperties sshProperties,
                                   @org.springframework.beans.factory.annotation.Qualifier(
                                           MonitoringExecutorConfig.MONITORING_POLL_EXECUTOR)
                                   ThreadPoolTaskExecutor pollExecutor) {
        this.targetRepo = targetRepo;
        this.pollWorker = pollWorker;
        this.snapshotProcessor = snapshotProcessor;
        this.sshProperties = sshProperties;
        this.pollExecutor = pollExecutor;
    }

    @Scheduled(fixedDelayString = "${monitoring.poll-interval-ms:10000}", initialDelay = 15000)
    public void schedulePollCycle() {
        if (!sshProperties.isConfigured()) {
            log.warn("SSH collector: monitoring.ssh.user + password/key not set — skipping poll");
            return;
        }

        List<StationTarget> targets = targetRepo.findAllByEnabledTrue().stream()
                .filter(MonitoringTargetFilter::isMonitorableTarget)
                .toList();
        if (targets.isEmpty()) {
            log.debug("SSH collector: no enabled station targets");
            return;
        }

        for (StationTarget target : targets) {
            String id = target.getId();
            pollExecutor.execute(() -> pollWorker.pollById(id));
        }

        pollExecutor.execute(() -> snapshotProcessor.ensureEdgesForMainLevel());
    }
}
