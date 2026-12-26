package com.beautyplatform.integration;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
public abstract class BaseIntegrationTest {

    @LocalServerPort
    protected int port;

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        // Uses the Docker Compose PostgreSQL instance running on port 5433
        // Testcontainers is not used due to Docker Desktop 4.90+ API incompatibility
        // When Testcontainers compatibility is restored, switch back to @Container approach
        String dbPort = System.getenv("DB_PORT") != null ? System.getenv("DB_PORT") : "5433";
        registry.add("spring.datasource.url",
                () -> "jdbc:postgresql://localhost:" + dbPort + "/beautyplatform");
        registry.add("spring.datasource.username", () -> "beautyplatform");
        registry.add("spring.datasource.password", () -> "beautyplatform");
    }

    protected String baseUrl() {
        return "http://localhost:" + port + "/api";
    }
}
