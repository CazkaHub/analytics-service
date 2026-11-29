package com.cazka.analytics.analytics.infrastructure;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataHourlyTrafficStatRepository
        extends JpaRepository<HourlyTrafficStatJpaEntity, UUID> {

    Optional<HourlyTrafficStatJpaEntity> findByStationIdAndDateAndHourOfDay(
            UUID stationId, LocalDate date, int hourOfDay);

    List<HourlyTrafficStatJpaEntity> findByStationIdAndDateBetweenOrderByHourOfDayAsc(
            UUID stationId, LocalDate startDate, LocalDate endDate);

    List<HourlyTrafficStatJpaEntity> findByDateBetweenOrderByHourOfDayAsc(
            LocalDate startDate, LocalDate endDate);
}
