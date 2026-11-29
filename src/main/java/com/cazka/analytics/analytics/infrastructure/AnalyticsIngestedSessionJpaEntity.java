package com.cazka.analytics.analytics.infrastructure;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "analytics_ingested_sessions")
public class AnalyticsIngestedSessionJpaEntity {

    @Id
    @Column(name = "session_id", nullable = false)
    private UUID sessionId;

    @Column(name = "station_id", nullable = false)
    private UUID stationId;

    @Column(name = "card_id")
    private UUID cardId;

    @Column(name = "completed_at", nullable = false)
    private Instant completedAt;

    @Column(name = "ingested_at", nullable = false)
    private Instant ingestedAt;

    public AnalyticsIngestedSessionJpaEntity() {}

    public AnalyticsIngestedSessionJpaEntity(
            UUID sessionId, UUID stationId, UUID cardId, Instant completedAt, Instant ingestedAt) {
        this.sessionId = sessionId;
        this.stationId = stationId;
        this.cardId = cardId;
        this.completedAt = completedAt;
        this.ingestedAt = ingestedAt;
    }

    public UUID getSessionId() {
        return sessionId;
    }

    public UUID getStationId() {
        return stationId;
    }

    public UUID getCardId() {
        return cardId;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public Instant getIngestedAt() {
        return ingestedAt;
    }
}
