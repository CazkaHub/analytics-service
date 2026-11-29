package com.cazka.analytics.analytics.infrastructure;

import java.time.Instant;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface SpringDataIngestedSessionRepository
        extends JpaRepository<AnalyticsIngestedSessionJpaEntity, UUID> {

    @Query(
            "SELECT COUNT(DISTINCT s.cardId) FROM AnalyticsIngestedSessionJpaEntity s "
                    + "WHERE s.stationId = :stationId AND s.cardId IS NOT NULL "
                    + "AND s.completedAt >= :fromInclusive AND s.completedAt < :toExclusive")
    long countDistinctCardsInPeriod(
            @Param("stationId") UUID stationId,
            @Param("fromInclusive") Instant fromInclusive,
            @Param("toExclusive") Instant toExclusive);
}
