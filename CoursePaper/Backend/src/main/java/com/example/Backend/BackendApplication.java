package com.example.Backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;

import com.example.Backend.config.CorsProperties;
import com.example.Backend.config.FieldEncryptionProperties;
import com.example.Backend.config.JwtProperties;
import com.example.Backend.config.MetricshubProperties;
import com.example.Backend.config.MonitoringProperties;
import com.example.Backend.config.SshProperties;

@SpringBootApplication
@EnableScheduling
@EnableConfigurationProperties({
        CorsProperties.class,
        JwtProperties.class,
        FieldEncryptionProperties.class,
        MonitoringProperties.class,
        MetricshubProperties.class,
        SshProperties.class
})
public class BackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(BackendApplication.class, args);
    }
}
