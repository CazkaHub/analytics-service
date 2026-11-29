package com.cazka.analytics.analytics.infrastructure;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "locker_utilization_stats")
public class LockerUtilizationStatJpaEntity {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "station_id", nullable = false)
    private UUID stationId;

    @Column(name = "locker_id", nullable = false)
    private UUID lockerId;

    @Column(name = "date", nullable = false)
    private LocalDate date;

    @Column(name = "total_occupied_seconds", nullable = false)
    private int totalOccupiedSeconds;

    @Column(name = "utilization_percentage", nullable = false, precision = 5, scale = 2)
    private BigDecimal utilizationPercentage;

    @Column(name = "session_count", nullable = false)
    private int sessionCount;

    @Column(name = "total_energy_wh", nullable = false, precision = 14, scale = 2)
    private BigDecimal totalEnergyWh;

    public LockerUtilizationStatJpaEntity() {}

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

    public UUID getLockerId() {
        return lockerId;
    }

    public void setLockerId(UUID lockerId) {
        this.lockerId = lockerId;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public int getTotalOccupiedSeconds() {
        return totalOccupiedSeconds;
    }

    public void setTotalOccupiedSeconds(int totalOccupiedSeconds) {
        this.totalOccupiedSeconds = totalOccupiedSeconds;
    }

    public BigDecimal getUtilizationPercentage() {
        return utilizationPercentage;
    }

    public void setUtilizationPercentage(BigDecimal utilizationPercentage) {
        this.utilizationPercentage = utilizationPercentage;
    }

    public int getSessionCount() {
        return sessionCount;
    }

    public void setSessionCount(int sessionCount) {
        this.sessionCount = sessionCount;
    }

    public BigDecimal getTotalEnergyWh() {
        return totalEnergyWh;
    }

    public void setTotalEnergyWh(BigDecimal totalEnergyWh) {
        this.totalEnergyWh = totalEnergyWh;
    }
}
