package com.cazka.analytics.analytics.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public class PeriodSummaryResponse {

    private final String periodType;
    private final LocalDate periodStartDate;
    private final int uniqueUsersCount;
    private final int totalTransactions;
    private final long totalRevenueRp;
    private final BigDecimal totalEnergyKwh;
    private final long estimatedPlnCostRp;
    private final long grossMarginRp;
    private final BigDecimal grossMarginPercentage;
    private final int avgDurationSeconds;
    private final long avgCostPerSessionRp;

    public PeriodSummaryResponse(
            String periodType,
            LocalDate periodStartDate,
            int uniqueUsersCount,
            int totalTransactions,
            long totalRevenueRp,
            BigDecimal totalEnergyKwh,
            long estimatedPlnCostRp,
            long grossMarginRp,
            BigDecimal grossMarginPercentage,
            int avgDurationSeconds,
            long avgCostPerSessionRp) {
        this.periodType = periodType;
        this.periodStartDate = periodStartDate;
        this.uniqueUsersCount = uniqueUsersCount;
        this.totalTransactions = totalTransactions;
        this.totalRevenueRp = totalRevenueRp;
        this.totalEnergyKwh = totalEnergyKwh;
        this.estimatedPlnCostRp = estimatedPlnCostRp;
        this.grossMarginRp = grossMarginRp;
        this.grossMarginPercentage = grossMarginPercentage;
        this.avgDurationSeconds = avgDurationSeconds;
        this.avgCostPerSessionRp = avgCostPerSessionRp;
    }

    public String getPeriodType() {
        return periodType;
    }

    public LocalDate getPeriodStartDate() {
        return periodStartDate;
    }

    public int getUniqueUsersCount() {
        return uniqueUsersCount;
    }

    public int getTotalTransactions() {
        return totalTransactions;
    }

    public long getTotalRevenueRp() {
        return totalRevenueRp;
    }

    public BigDecimal getTotalEnergyKwh() {
        return totalEnergyKwh;
    }

    public long getEstimatedPlnCostRp() {
        return estimatedPlnCostRp;
    }

    public long getGrossMarginRp() {
        return grossMarginRp;
    }

    public BigDecimal getGrossMarginPercentage() {
        return grossMarginPercentage;
    }

    public int getAvgDurationSeconds() {
        return avgDurationSeconds;
    }

    public long getAvgCostPerSessionRp() {
        return avgCostPerSessionRp;
    }
}
