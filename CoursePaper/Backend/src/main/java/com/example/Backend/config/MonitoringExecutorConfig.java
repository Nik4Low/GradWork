package com.example.Backend.config;

import java.util.concurrent.ThreadPoolExecutor;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

@Configuration
public class MonitoringExecutorConfig {

    public static final String MONITORING_POLL_EXECUTOR = "monitoringPollExecutor";

    @Bean(name = MONITORING_POLL_EXECUTOR)
    public ThreadPoolTaskExecutor monitoringPollExecutor(MonitoringProperties monitoringProperties) {
        int size = Math.max(1, monitoringProperties.getPoll().getPoolSize());
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(size);
        executor.setMaxPoolSize(size);
        executor.setQueueCapacity(size * 4);
        executor.setThreadNamePrefix("monitor-poll-");
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        executor.initialize();
        return executor;
    }
}
