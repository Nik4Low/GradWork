package com.example.Backend.support;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * H2 in-memory DB + Flyway V1 (Plan B — no Testcontainers).
 */
@SpringBootTest
@ActiveProfiles("test")
public abstract class IntegrationTestBase {
}
