package com.example.Backend.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import com.example.Backend.services.TopologySeedService;

@Configuration
public class TopologySeedConfig {

    @Bean
    @Profile("!test")
    @SuppressWarnings("unused")
    CommandLineRunner topologySeedRunner(TopologySeedService topologySeedService) {
        return args -> topologySeedService.seedIfEmpty();
    }
}
