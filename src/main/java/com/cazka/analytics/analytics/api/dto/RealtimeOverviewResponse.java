package com.cazka.analytics.analytics.api.dto;

import java.math.BigDecimal;

public class RealtimeOverviewResponse {

    private final int activeSessionsCount;
    private final int occupiedLockersCount;
    private final int availableLockersCount;
    private final int outOfServiceLockersCount;
    private final long todayRevenueRp;
    private final BigDecimal todayEnergyKwh;

    public RealtimeOverviewResponse(
            int activeSessionsCount,
            int occupiedLockersCount,
            int availableLockersCount,
            int outOfServiceLockersCount,
            long todayRevenueRp,
            BigDecimal todayEnergyKwh) {
        this.activeSessionsCount = activeSessionsCount;
        this.occupiedLockersCount = occupiedLockersCount;
        this.availableLockersCount = availableLockersCount;
        this.outOfServiceLockersCount = outOfServiceLockersCount;
        this.todayRevenueRp = todayRevenueRp;
        this.todayEnergyKwh = todayEnergyKwh;
    }

    public int getActiveSessionsCount() {
        return activeSessionsCount;
    }

    public int getOccupiedLockersCount() {
        return occupiedLockersCount;
    }

    public int getAvailableLockersCount() {
        return availableLockersCount;
    }

    public int getOutOfServiceLockersCount() {
        return outOfServiceLockersCount;
    }

    public long getTodayRevenueRp() {
        return todayRevenueRp;
    }

    public BigDecimal getTodayEnergyKwh() {
        return todayEnergyKwh;
    }
}
