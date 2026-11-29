package com.cazka.analytics.analytics.api.dto;

import java.math.BigDecimal;
import java.util.UUID;

public class LockerUtilizationItemResponse {

    private final UUID lockerId;
    private final int totalOccupiedSeconds;
    private final BigDecimal utilizationPercentage;
    private final int sessionCount;
    private final BigDecimal totalEnergyWh;

    public LockerUtilizationItemResponse(
            UUID lockerId,
            int totalOccupiedSeconds,
            BigDecimal utilizationPercentage,
            int sessionCount,
            BigDecimal totalEnergyWh) {
        this.lockerId = lockerId;
        this.totalOccupiedSeconds = totalOccupiedSeconds;
        this.utilizationPercentage = utilizationPercentage;
        this.sessionCount = sessionCount;
        this.totalEnergyWh = totalEnergyWh;
    }

    public UUID getLockerId() {
        return lockerId;
    }

    public int getTotalOccupiedSeconds() {
        return totalOccupiedSeconds;
    }

    public BigDecimal getUtilizationPercentage() {
        return utilizationPercentage;
    }

    public int getSessionCount() {
        return sessionCount;
    }

    public BigDecimal getTotalEnergyWh() {
        return totalEnergyWh;
    }
}
