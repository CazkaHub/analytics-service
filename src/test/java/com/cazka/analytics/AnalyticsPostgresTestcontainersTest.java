package com.cazka.analytics;

import static org.assertj.core.api.Assertions.assertThat;

import com.cazka.analytics.analytics.api.dto.IngestCompletedSessionRequest;
import com.cazka.analytics.analytics.api.dto.IngestCompletedSessionResponse;
import com.cazka.analytics.analytics.application.AnalyticsService;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers(disabledWithoutDocker = true)
@SpringBootTest
class AnalyticsPostgresTestcontainersTest {

    @Container
    static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>("postgres:18-alpine")
                    .withDatabaseName("cazka")
                    .withUsername("cazka")
                    .withPassword("cazka");

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.driver-class-name", () -> "org.postgresql.Driver");
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
        registry.add("spring.jpa.hibernate.ddl-auto", () -> "validate");
        registry.add(
                "spring.sql.init.schema-locations",
                () -> "classpath:db/manual/001__create_analytics_summary_tables.sql");
        registry.add("spring.sql.init.mode", () -> "always");
        registry.add("cazka.security.jwt.public-key", TestJwtSupport::publicKeyPem);
    }

    @Autowired private AnalyticsService analyticsService;

    @Test
    void ingestsAndDeduplicatesAgainstPostgres18ManualSchema() {
        IngestCompletedSessionRequest req = new IngestCompletedSessionRequest();
        req.setSessionId(UUID.randomUUID());
        req.setStationId(UUID.randomUUID());
        req.setLockerId(UUID.randomUUID());
        req.setCardId(UUID.randomUUID());
        req.setDurationSeconds(1800);
        req.setTotalEnergyWh(new BigDecimal("120.50"));
        req.setTotalCostRp(7500L);
        req.setEstimatedPlnCostRp(205L);
        req.setCompletedAt(Instant.parse("2026-05-04T08:00:00Z"));

        IngestCompletedSessionResponse first = analyticsService.ingestCompletedSession(req);
        assertThat(first.isAcknowledged()).isTrue();
        assertThat(first.getDuplicateIgnored()).isNull();

        IngestCompletedSessionResponse replay = analyticsService.ingestCompletedSession(req);
        assertThat(replay.isAcknowledged()).isTrue();
        assertThat(replay.getDuplicateIgnored()).isTrue();
    }
}
