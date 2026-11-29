package com.cazka.analytics.analytics.api.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public class IngestCompletedSessionRequest {

    @NotNull(message = "sessionId wajib diisi")
    private UUID sessionId;

    @NotNull(message = "stationId wajib diisi")
    private UUID stationId;

    @NotNull(message = "lockerId wajib diisi")
    private UUID lockerId;

    private UUID cardId;

    @Min(value = 0, message = "durationSeconds tidak boleh negatif")
    private int durationSeconds;

    @NotNull(message = "totalEnergyWh wajib diisi")
    @DecimalMin(value = "0.00", message = "totalEnergyWh tidak boleh negatif")
    private BigDecimal totalEnergyWh;

    @Min(value = 0, message = "totalCostRp tidak boleh negatif")
    private long totalCostRp;

    @Min(value = 0, message = "estimatedPlnCostRp tidak boleh negatif")
    private long estimatedPlnCostRp;

    @NotNull(message = "completedAt wajib diisi")
    private Instant completedAt;

    public IngestCompletedSessionRequest() {}

    public UUID getSessionId() {
        return sessionId;
    }

    public void setSessionId(UUID sessionId) {
        this.sessionId = sessionId;
    }

    public UUID getStationId() {
        return stationId;
    }

    public void setStationId(UUID stationId) {
        this.stationId = stationId;
    }

    public UUID getLockerId() {
        return lockerId;
    }

    public void setLockerId(UUID lockerId) {
        this.lockerId = lockerId;
    }

    public UUID getCardId() {
        return cardId;
    }

    public void setCardId(UUID cardId) {
        this.cardId = cardId;
    }

    public int getDurationSeconds() {
        return durationSeconds;
    }

    public void setDurationSeconds(int durationSeconds) {
        this.durationSeconds = durationSeconds;
    }

    public BigDecimal getTotalEnergyWh() {
        return totalEnergyWh;
    }

    public void setTotalEnergyWh(BigDecimal totalEnergyWh) {
        this.totalEnergyWh = totalEnergyWh;
    }

    public long getTotalCostRp() {
        return totalCostRp;
    }

    public void setTotalCostRp(long totalCostRp) {
        this.totalCostRp = totalCostRp;
    }

    public long getEstimatedPlnCostRp() {
        return estimatedPlnCostRp;
    }

    public void setEstimatedPlnCostRp(long estimatedPlnCostRp) {
        this.estimatedPlnCostRp = estimatedPlnCostRp;
    }

    public Instant getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(Instant completedAt) {
        this.completedAt = completedAt;
    }
}
