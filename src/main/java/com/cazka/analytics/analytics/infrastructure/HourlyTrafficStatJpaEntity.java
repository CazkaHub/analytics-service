package com.cazka.analytics.analytics.infrastructure;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "hourly_traffic_stats")
public class HourlyTrafficStatJpaEntity {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "station_id", nullable = false)
    private UUID stationId;

    @Column(name = "date", nullable = false)
    private LocalDate date;

    @Column(name = "hour_of_day", nullable = false)
    private int hourOfDay;

    @Column(name = "active_sessions_count", nullable = false)
    private int activeSessionsCount;

    @Column(name = "energy_consumed_wh", nullable = false, precision = 14, scale = 2)
    private BigDecimal energyConsumedWh;

    @Column(name = "revenue_rp", nullable = false)
    private long revenueRp;

    public HourlyTrafficStatJpaEntity() {}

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

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public int getHourOfDay() {
        return hourOfDay;
    }

    public void setHourOfDay(int hourOfDay) {
        this.hourOfDay = hourOfDay;
    }

    public int getActiveSessionsCount() {
        return activeSessionsCount;
    }

    public void setActiveSessionsCount(int activeSessionsCount) {
        this.activeSessionsCount = activeSessionsCount;
    }

    public BigDecimal getEnergyConsumedWh() {
        return energyConsumedWh;
    }

    public void setEnergyConsumedWh(BigDecimal energyConsumedWh) {
        this.energyConsumedWh = energyConsumedWh;
    }

    public long getRevenueRp() {
        return revenueRp;
    }

    public void setRevenueRp(long revenueRp) {
        this.revenueRp = revenueRp;
    }
}
