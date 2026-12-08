package com.cityfix.backend.support;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;

@SpringBootTest
@ActiveProfiles("test")
public abstract class AbstractIntegrationTest {

    private static final boolean USE_EXTERNAL_POSTGRES =
            Boolean.parseBoolean(System.getProperty("cityfix.test.useExternalPostgres", "false"));

    private static final PostgreSQLContainer<?> POSTGRES = createContainer();

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private static PostgreSQLContainer<?> createContainer() {
        if (USE_EXTERNAL_POSTGRES) {
            return null;
        }
        PostgreSQLContainer<?> container = new PostgreSQLContainer<>("postgres:16-alpine")
                .withDatabaseName("cityfix_test")
                .withUsername("cityfix")
                .withPassword("cityfix_test");
        container.start();
        return container;
    }

    @DynamicPropertySource
    static void registerDatasourceProperties(DynamicPropertyRegistry registry) {
        if (POSTGRES != null) {
            registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
            registry.add("spring.datasource.username", POSTGRES::getUsername);
            registry.add("spring.datasource.password", POSTGRES::getPassword);
        }
    }

    @BeforeEach
    void cleanDatabase() {
        jdbcTemplate.execute(
                "TRUNCATE TABLE attachments, request_status_history, service_requests, users "
                        + "RESTART IDENTITY CASCADE");
    }
}
