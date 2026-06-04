package com.example.Backend.services.monitoring;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import com.example.Backend.config.SshProperties;
import com.example.Backend.entities.StationTarget;
import com.example.Backend.repos.StationTargetRepo;
import com.example.Backend.services.MetricSnapshotProcessor;

@ExtendWith(MockitoExtension.class)
class MonitoringPollSchedulerTest {

    @Mock private StationTargetRepo targetRepo;
    @Mock private TargetPollWorker pollWorker;
    @Mock private MetricSnapshotProcessor snapshotProcessor;

    private MonitoringPollScheduler scheduler;
    private ThreadPoolTaskExecutor executor;

    @BeforeEach
    void setUp() {
        SshProperties ssh = new SshProperties();
        ssh.setUser("u");
        ssh.setPassword("p");
        executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(2);
        executor.setQueueCapacity(10);
        executor.initialize();
        scheduler = new MonitoringPollScheduler(targetRepo, pollWorker, snapshotProcessor, ssh, executor);
    }

    @Test
    void schedulePollCycle_submitsEachTarget() throws Exception {
        StationTarget a = new StationTarget();
        a.setId("lab-dc");
        a.setEnabled(true);
        StationTarget b = new StationTarget();
        b.setId("lab-dev");
        b.setEnabled(true);
        when(targetRepo.findAllByEnabledTrue()).thenReturn(List.of(a, b));

        scheduler.schedulePollCycle();
        executor.getThreadPoolExecutor().shutdown();
        executor.getThreadPoolExecutor().awaitTermination(3, TimeUnit.SECONDS);

        verify(pollWorker).pollById("lab-dc");
        verify(pollWorker).pollById("lab-dev");
    }
}
