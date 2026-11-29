package com.cazka.analytics.analytics.infrastructure;

import com.cazka.analytics.analytics.domain.PeriodType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "station_period_summaries")
public class StationPeriodSummaryJpaEntity {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "station_id", nullable = false)
    private UUID stationId;

    @Enumerated(EnumType.STRING)
    @Column(name = "period_type", nullable = false, length = 15)
    private PeriodType periodType;

    @Column(name = "period_start_date", nullable = false)
    private LocalDate periodStartDate;

    @Column(name = "unique_users_count", nullable = false)
    private int uniqueUsersCount;

    @Column(name = "total_transactions", nullable = false)
    private int totalTransactions;

    @Column(name = "total_revenue_rp", nullable = false)
    private long totalRevenueRp;

    @Column(name = "total_energy_kwh", nullable = false, precision = 14, scale = 4)
    private BigDecimal totalEnergyKwh;

    @Column(name = "total_pln_cost_rp", nullable = false)
    private long totalPlnCostRp;

    @Column(name = "gross_margin_rp", nullable = false)
    private long grossMarginRp;

    @Column(name = "avg_duration_seconds", nullable = false)
    private int avgDurationSeconds;

    @Column(name = "avg_cost_per_session_rp", nullable = false)
    private long avgCostPerSessionRp;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public StationPeriodSummaryJpaEntity() {}

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getStationId() {
        return stationId;
    }

    public void setStationId(UUID stationId) {
        this.stationId = stationId;
    }

    public PeriodType getPeriodType() {
        return periodType;
    }

    public void setPeriodType(PeriodType periodType) {
        this.periodType = periodType;
    }

    public LocalDate getPeriodStartDate() {
        return periodStartDate;
    }

    public void setPeriodStartDate(LocalDate periodStartDate) {
        this.periodStartDate = periodStartDate;
    }

    public int getUniqueUsersCount() {
        return uniqueUsersCount;
    }

    public void setUniqueUsersCount(int uniqueUsersCount) {
        this.uniqueUsersCount = uniqueUsersCount;
    }

    public int getTotalTransactions() {
        return totalTransactions;
    }

    public void setTotalTransactions(int totalTransactions) {
        this.totalTransactions = totalTransactions;
    }

    public long getTotalRevenueRp() {
        return totalRevenueRp;
    }

    public void setTotalRevenueRp(long totalRevenueRp) {
        this.totalRevenueRp = totalRevenueRp;
    }

    public BigDecimal getTotalEnergyKwh() {
        return totalEnergyKwh;
    }

    public void setTotalEnergyKwh(BigDecimal totalEnergyKwh) {
        this.totalEnergyKwh = totalEnergyKwh;
    }

    public long getTotalPlnCostRp() {
        return totalPlnCostRp;
    }

    public void setTotalPlnCostRp(long totalPlnCostRp) {
        this.totalPlnCostRp = totalPlnCostRp;
    }

    public long getGrossMarginRp() {
        return grossMarginRp;
    }

    public void setGrossMarginRp(long grossMarginRp) {
        this.grossMarginRp = grossMarginRp;
    }

    public int getAvgDurationSeconds() {
        return avgDurationSeconds;
    }

    public void setAvgDurationSeconds(int avgDurationSeconds) {
        this.avgDurationSeconds = avgDurationSeconds;
    }

    public long getAvgCostPerSessionRp() {
        return avgCostPerSessionRp;
    }

    public void setAvgCostPerSessionRp(long avgCostPerSessionRp) {
        this.avgCostPerSessionRp = avgCostPerSessionRp;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
