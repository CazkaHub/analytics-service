package com.cazka.analytics.analytics.infrastructure;

import com.cazka.analytics.analytics.domain.PeriodType;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataStationPeriodSummaryRepository
        extends JpaRepository<StationPeriodSummaryJpaEntity, UUID> {

    Optional<StationPeriodSummaryJpaEntity> findByStationIdAndPeriodTypeAndPeriodStartDate(
            UUID stationId, PeriodType periodType, LocalDate periodStartDate);

    List<StationPeriodSummaryJpaEntity> findByPeriodTypeAndPeriodStartDate(
            PeriodType periodType, LocalDate periodStartDate);

    List<StationPeriodSummaryJpaEntity>
            findByStationIdAndPeriodTypeAndPeriodStartDateBetweenOrderByPeriodStartDateAsc(
                    UUID stationId, PeriodType periodType, LocalDate startDate, LocalDate endDate);

    List<StationPeriodSummaryJpaEntity>
            findByPeriodTypeAndPeriodStartDateBetweenOrderByPeriodStartDateAsc(
                    PeriodType periodType, LocalDate startDate, LocalDate endDate);
}
