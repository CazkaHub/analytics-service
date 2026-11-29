package com.cazka.analytics.analytics.infrastructure;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataLockerUtilizationStatRepository
        extends JpaRepository<LockerUtilizationStatJpaEntity, UUID> {

    Optional<LockerUtilizationStatJpaEntity> findByLockerIdAndDate(UUID lockerId, LocalDate date);

    List<LockerUtilizationStatJpaEntity> findByStationIdAndDateOrderByLockerIdAsc(
            UUID stationId, LocalDate date);

    List<LockerUtilizationStatJpaEntity> findByDateOrderByLockerIdAsc(LocalDate date);
}
