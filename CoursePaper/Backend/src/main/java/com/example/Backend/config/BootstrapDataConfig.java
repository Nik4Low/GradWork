package com.example.Backend.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.example.Backend.entities.AppUser;
import com.example.Backend.repos.AppUserRepo;

@Configuration
public class BootstrapDataConfig {

    private static final Logger log = LoggerFactory.getLogger(BootstrapDataConfig.class);

    @Bean
    public CommandLineRunner seedDefaultUser(AppUserRepo appUserRepo, PasswordEncoder passwordEncoder) {
        return args -> {
            if (appUserRepo.findByUsername("admin").isPresent()) {
                return;
            }

            AppUser admin = new AppUser();
            admin.setUsername("admin");
            admin.setPasswordHash(passwordEncoder.encode("admin123"));
            admin.setDisplayName("Network Administrator");
            admin.setRole("ADMIN");
            admin.setEnabled(true);

            appUserRepo.save(admin);
            log.info("Default admin user created");
        };
    }
}
