package com.cazka.analytics.analytics.application;

import com.cazka.analytics.analytics.api.dto.IngestCompletedSessionRequest;
import com.cazka.analytics.analytics.api.dto.IngestCompletedSessionResponse;
import com.cazka.analytics.analytics.api.dto.LockerUtilizationItemResponse;
import com.cazka.analytics.analytics.api.dto.PeriodSummaryResponse;
import com.cazka.analytics.analytics.api.dto.RealtimeOverviewResponse;
import com.cazka.analytics.analytics.api.dto.TrendsResponse;
import com.cazka.analytics.analytics.domain.PeriodType;
import com.cazka.analytics.analytics.infrastructure.AnalyticsIngestedSessionJpaEntity;
import com.cazka.analytics.analytics.infrastructure.HourlyTrafficStatJpaEntity;
import com.cazka.analytics.analytics.infrastructure.LockerUtilizationStatJpaEntity;
import com.cazka.analytics.analytics.infrastructure.SpringDataHourlyTrafficStatRepository;
import com.cazka.analytics.analytics.infrastructure.SpringDataIngestedSessionRepository;
import com.cazka.analytics.analytics.infrastructure.SpringDataLockerUtilizationStatRepository;
import com.cazka.analytics.analytics.infrastructure.SpringDataStationPeriodSummaryRepository;
import com.cazka.analytics.analytics.infrastructure.StationPeriodSummaryJpaEntity;
import com.cazka.analytics.common.error.AnalyticsException;
import com.cazka.analytics.config.AnalyticsProperties;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeParseException;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AnalyticsService {

    private static final Logger log = LoggerFactory.getLogger(AnalyticsService.class);
    private static final BigDecimal THOUSAND = new BigDecimal("1000");
    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final BigDecimal SECONDS_PER_DAY = new BigDecimal("86400");

    private final SpringDataIngestedSessionRepository ingestedSessionRepository;
    private final SpringDataStationPeriodSummaryRepository periodSummaryRepository;
    private final SpringDataHourlyTrafficStatRepository hourlyTrafficRepository;
    private final SpringDataLockerUtilizationStatRepository lockerUtilizationRepository;
    private final ZoneId stationZone;
    private final Clock clock;

    public AnalyticsService(
            SpringDataIngestedSessionRepository ingestedSessionRepository,
            SpringDataStationPeriodSummaryRepository periodSummaryRepository,
            SpringDataHourlyTrafficStatRepository hourlyTrafficRepository,
            SpringDataLockerUtilizationStatRepository lockerUtilizationRepository,
            AnalyticsProperties properties,
            Clock clock) {
        this.ingestedSessionRepository = ingestedSessionRepository;
        this.periodSummaryRepository = periodSummaryRepository;
        this.hourlyTrafficRepository = hourlyTrafficRepository;
        this.lockerUtilizationRepository = lockerUtilizationRepository;
        this.stationZone = ZoneId.of(properties.getAnalytics().getDefaultTimezone());
        this.clock = clock;
    }

    @Transactional
    public IngestCompletedSessionResponse ingestCompletedSession(
            IngestCompletedSessionRequest request) {
        if (ingestedSessionRepository.existsById(request.getSessionId())) {
            log.info("Duplicate completed session ignored: sessionId={}", request.getSessionId());
            return IngestCompletedSessionResponse.duplicateIgnored();
        }

        Instant now = clock.instant();
        try {
            ingestedSessionRepository.saveAndFlush(
                    new AnalyticsIngestedSessionJpaEntity(
                            request.getSessionId(),
                            request.getStationId(),
                            request.getCardId(),
                            request.getCompletedAt(),
                            now));
        } catch (DataIntegrityViolationException ex) {
            log.info(
                    "Concurrent duplicate completed session ignored: sessionId={}",
                    request.getSessionId());
            return IngestCompletedSessionResponse.duplicateIgnored();
        }

        ZonedDateTime localCompleted = request.getCompletedAt().atZone(stationZone);
        LocalDate localDate = localCompleted.toLocalDate();
        LocalDate weekStart = localDate.with(DayOfWeek.MONDAY);
        LocalDate monthStart = localDate.withDayOfMonth(1);
        int hourOfDay = localCompleted.getHour();

        BigDecimal energyWh = request.getTotalEnergyWh().setScale(2, RoundingMode.HALF_UP);
        BigDecimal energyKwh = energyWh.divide(THOUSAND, 4, RoundingMode.HALF_UP);

        updatePeriodSummary(
                request.getStationId(),
                PeriodType.DAILY,
                localDate,
                localDate.plusDays(1),
                request.getDurationSeconds(),
                energyKwh,
                request.getTotalCostRp(),
                request.getEstimatedPlnCostRp(),
                now);
        updatePeriodSummary(
                request.getStationId(),
                PeriodType.WEEKLY,
                weekStart,
                weekStart.plusWeeks(1),
                request.getDurationSeconds(),
                energyKwh,
                request.getTotalCostRp(),
                request.getEstimatedPlnCostRp(),
                now);
        updatePeriodSummary(
                request.getStationId(),
                PeriodType.MONTHLY,
                monthStart,
                monthStart.plusMonths(1),
                request.getDurationSeconds(),
                energyKwh,
                request.getTotalCostRp(),
                request.getEstimatedPlnCostRp(),
                now);

        updateHourlyTraffic(
                request.getStationId(), localDate, hourOfDay, energyWh, request.getTotalCostRp());
        updateLockerUtilization(
                request.getStationId(),
                request.getLockerId(),
                localDate,
                request.getDurationSeconds(),
                energyWh);

        return IngestCompletedSessionResponse.ingested(
                List.of("DAILY", "WEEKLY", "MONTHLY", "HOURLY_TRAFFIC", "LOCKER_UTILIZATION"));
    }

    @Transactional(readOnly = true)
    public RealtimeOverviewResponse getRealtimeOverview(String stationIdParam) {
        LocalDate today = clock.instant().atZone(stationZone).toLocalDate();
        UUID stationId = parseOptionalStationId(stationIdParam);

        List<StationPeriodSummaryJpaEntity> summaries =
                stationId != null
                        ? periodSummaryRepository
                                .findByStationIdAndPeriodTypeAndPeriodStartDate(
                                        stationId, PeriodType.DAILY, today)
                                .map(List::of)
                                .orElseGet(List::of)
                        : periodSummaryRepository.findByPeriodTypeAndPeriodStartDate(
                                PeriodType.DAILY, today);

        long todayRevenueRp =
                summaries.stream()
                        .mapToLong(StationPeriodSummaryJpaEntity::getTotalRevenueRp)
                        .sum();
        BigDecimal todayEnergyKwh =
                summaries.stream()
                        .map(StationPeriodSummaryJpaEntity::getTotalEnergyKwh)
                        .reduce(BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP), BigDecimal::add);

        return new RealtimeOverviewResponse(0, 0, 0, 0, todayRevenueRp, todayEnergyKwh);
    }

    @Transactional(readOnly = true)
    public PeriodSummaryResponse getPeriodSummary(
            String stationIdParam, String periodTypeParam, String startDateParam) {
        PeriodType periodType = parsePeriodType(periodTypeParam);
        LocalDate rawDate = parseDate(startDateParam);
        LocalDate periodStart = normalizePeriodStart(periodType, rawDate);
        UUID stationId = parseOptionalStationId(stationIdParam);

        List<StationPeriodSummaryJpaEntity> summaries =
                stationId != null
                        ? periodSummaryRepository
                                .findByStationIdAndPeriodTypeAndPeriodStartDate(
                                        stationId, periodType, periodStart)
                                .map(List::of)
                                .orElseGet(List::of)
                        : periodSummaryRepository.findByPeriodTypeAndPeriodStartDate(
                                periodType, periodStart);

        if (summaries.isEmpty()) {
            return new PeriodSummaryResponse(
                    periodType.name(),
                    periodStart,
                    0,
                    0,
                    0L,
                    BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP),
                    0L,
                    0L,
                    BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                    0,
                    0L);
        }

        int uniqueUsers =
                summaries.stream()
                        .mapToInt(StationPeriodSummaryJpaEntity::getUniqueUsersCount)
                        .sum();
        int totalTx =
                summaries.stream()
                        .mapToInt(StationPeriodSummaryJpaEntity::getTotalTransactions)
                        .sum();
        long totalRevenue =
                summaries.stream()
                        .mapToLong(StationPeriodSummaryJpaEntity::getTotalRevenueRp)
                        .sum();
        BigDecimal totalEnergy =
                summaries.stream()
                        .map(StationPeriodSummaryJpaEntity::getTotalEnergyKwh)
                        .reduce(BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP), BigDecimal::add);
        long totalPln =
                summaries.stream()
                        .mapToLong(StationPeriodSummaryJpaEntity::getTotalPlnCostRp)
                        .sum();
        long grossMargin = totalRevenue - totalPln;
        BigDecimal grossMarginPct = computeMarginPercentage(totalRevenue, grossMargin);

        long weightedDuration =
                summaries.stream()
                        .mapToLong(s -> (long) s.getAvgDurationSeconds() * s.getTotalTransactions())
                        .sum();
        int avgDuration = totalTx > 0 ? (int) Math.round((double) weightedDuration / totalTx) : 0;
        long avgCost = totalTx > 0 ? Math.round((double) totalRevenue / totalTx) : 0L;

        return new PeriodSummaryResponse(
                periodType.name(),
                periodStart,
                uniqueUsers,
                totalTx,
                totalRevenue,
                totalEnergy,
                totalPln,
                grossMargin,
                grossMarginPct,
                avgDuration,
                avgCost);
    }

    @Transactional(readOnly = true)
    public TrendsResponse getTrends(
            String stationIdParam, String startDateParam, String endDateParam) {
        LocalDate startDate = parseDate(startDateParam);
        LocalDate endDate = parseDate(endDateParam);
        if (startDate.isAfter(endDate)) {
            throw new AnalyticsException(
                    "ERR_INVALID_DATE_FORMAT",
                    "startDate tidak boleh lebih besar dari endDate",
                    HttpStatus.BAD_REQUEST);
        }
        UUID stationId = parseOptionalStationId(stationIdParam);

        List<StationPeriodSummaryJpaEntity> dailyRows =
                stationId != null
                        ? periodSummaryRepository
                                .findByStationIdAndPeriodTypeAndPeriodStartDateBetweenOrderByPeriodStartDateAsc(
                                        stationId, PeriodType.DAILY, startDate, endDate)
                        : periodSummaryRepository
                                .findByPeriodTypeAndPeriodStartDateBetweenOrderByPeriodStartDateAsc(
                                        PeriodType.DAILY, startDate, endDate);

        Map<LocalDate, DailyAccumulator> byDate = new TreeMap<>();
        for (StationPeriodSummaryJpaEntity row : dailyRows) {
            byDate.computeIfAbsent(row.getPeriodStartDate(), _ -> new DailyAccumulator())
                    .add(
                            row.getTotalRevenueRp(),
                            row.getTotalEnergyKwh(),
                            row.getTotalTransactions());
        }
        List<TrendsResponse.DailyTrendItem> dailyTrends =
                byDate.entrySet().stream()
                        .map(e ->
                                new TrendsResponse.DailyTrendItem(
                                        e.getKey(),
                                        e.getValue().revenueRp,
                                        e.getValue().energyKwh,
                                        e.getValue().sessionsCount))
                        .toList();

        List<HourlyTrafficStatJpaEntity> hourlyRows =
                stationId != null
                        ? hourlyTrafficRepository.findByStationIdAndDateBetweenOrderByHourOfDayAsc(
                                stationId, startDate, endDate)
                        : hourlyTrafficRepository.findByDateBetweenOrderByHourOfDayAsc(
                                startDate, endDate);

        Map<Integer, HourlyAccumulator> byHour = new TreeMap<>();
        for (HourlyTrafficStatJpaEntity row : hourlyRows) {
            byHour.computeIfAbsent(row.getHourOfDay(), _ -> new HourlyAccumulator())
                    .add(row.getActiveSessionsCount(), row.getEnergyConsumedWh());
        }
        List<TrendsResponse.PeakHourItem> peakHours =
                byHour.entrySet().stream()
                        .map(e ->
                                new TrendsResponse.PeakHourItem(
                                        e.getKey(),
                                        e.getValue().sessionsCount,
                                        e.getValue().energyWh))
                        .toList();

        return new TrendsResponse(dailyTrends, peakHours);
    }

    @Transactional(readOnly = true)
    public List<LockerUtilizationItemResponse> getUtilization(
            String stationIdParam, String dateParam) {
        LocalDate date = parseDate(dateParam);
        UUID stationId = parseOptionalStationId(stationIdParam);

        List<LockerUtilizationStatJpaEntity> rows =
                stationId != null
                        ? lockerUtilizationRepository.findByStationIdAndDateOrderByLockerIdAsc(
                                stationId, date)
                        : lockerUtilizationRepository.findByDateOrderByLockerIdAsc(date);

        return rows.stream()
                .sorted(Comparator.comparing(LockerUtilizationStatJpaEntity::getLockerId))
                .map(r ->
                        new LockerUtilizationItemResponse(
                                r.getLockerId(),
                                r.getTotalOccupiedSeconds(),
                                r.getUtilizationPercentage(),
                                r.getSessionCount(),
                                r.getTotalEnergyWh()))
                .toList();
    }

    private void updatePeriodSummary(
            UUID stationId,
            PeriodType periodType,
            LocalDate periodStart,
            LocalDate nextPeriodStart,
            int durationSeconds,
            BigDecimal energyKwh,
            long revenueRp,
            long plnCostRp,
            Instant now) {
        StationPeriodSummaryJpaEntity entity =
                periodSummaryRepository
                        .findByStationIdAndPeriodTypeAndPeriodStartDate(
                                stationId, periodType, periodStart)
                        .orElseGet(() -> {
                            StationPeriodSummaryJpaEntity fresh =
                                    new StationPeriodSummaryJpaEntity();
                            fresh.setId(UUID.randomUUID());
                            fresh.setStationId(stationId);
                            fresh.setPeriodType(periodType);
                            fresh.setPeriodStartDate(periodStart);
                            fresh.setUniqueUsersCount(0);
                            fresh.setTotalTransactions(0);
                            fresh.setTotalRevenueRp(0L);
                            fresh.setTotalEnergyKwh(
                                    BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP));
                            fresh.setTotalPlnCostRp(0L);
                            fresh.setGrossMarginRp(0L);
                            fresh.setAvgDurationSeconds(0);
                            fresh.setAvgCostPerSessionRp(0L);
                            return fresh;
                        });

        int prevTx = entity.getTotalTransactions();
        int newTx = prevTx + 1;
        long newRevenue = entity.getTotalRevenueRp() + revenueRp;
        long newPlnCost = entity.getTotalPlnCostRp() + plnCostRp;
        long newGrossMargin = newRevenue - newPlnCost;
        BigDecimal newEnergy =
                entity.getTotalEnergyKwh().add(energyKwh).setScale(4, RoundingMode.HALF_UP);
        long prevTotalDuration = (long) entity.getAvgDurationSeconds() * prevTx;
        int newAvgDuration =
                (int) Math.round((double) (prevTotalDuration + durationSeconds) / newTx);
        long newAvgCost = Math.round((double) newRevenue / newTx);

        Instant fromUtc = periodStart.atStartOfDay(stationZone).toInstant();
        Instant toUtc = nextPeriodStart.atStartOfDay(stationZone).toInstant();
        int distinctCards =
                (int)
                        ingestedSessionRepository.countDistinctCardsInPeriod(
                                stationId, fromUtc, toUtc);

        entity.setUniqueUsersCount(distinctCards);
        entity.setTotalTransactions(newTx);
        entity.setTotalRevenueRp(newRevenue);
        entity.setTotalEnergyKwh(newEnergy);
        entity.setTotalPlnCostRp(newPlnCost);
        entity.setGrossMarginRp(newGrossMargin);
        entity.setAvgDurationSeconds(newAvgDuration);
        entity.setAvgCostPerSessionRp(newAvgCost);
        entity.setUpdatedAt(now);

        periodSummaryRepository.save(entity);
    }

    private void updateHourlyTraffic(
            UUID stationId, LocalDate date, int hourOfDay, BigDecimal energyWh, long revenueRp) {
        HourlyTrafficStatJpaEntity entity =
                hourlyTrafficRepository
                        .findByStationIdAndDateAndHourOfDay(stationId, date, hourOfDay)
                        .orElseGet(() -> {
                            HourlyTrafficStatJpaEntity fresh = new HourlyTrafficStatJpaEntity();
                            fresh.setId(UUID.randomUUID());
                            fresh.setStationId(stationId);
                            fresh.setDate(date);
                            fresh.setHourOfDay(hourOfDay);
                            fresh.setActiveSessionsCount(0);
                            fresh.setEnergyConsumedWh(
                                    BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
                            fresh.setRevenueRp(0L);
                            return fresh;
                        });

        entity.setActiveSessionsCount(entity.getActiveSessionsCount() + 1);
        entity.setEnergyConsumedWh(
                entity.getEnergyConsumedWh().add(energyWh).setScale(2, RoundingMode.HALF_UP));
        entity.setRevenueRp(entity.getRevenueRp() + revenueRp);
        hourlyTrafficRepository.save(entity);
    }

    private void updateLockerUtilization(
            UUID stationId,
            UUID lockerId,
            LocalDate date,
            int durationSeconds,
            BigDecimal energyWh) {
        LockerUtilizationStatJpaEntity entity =
                lockerUtilizationRepository
                        .findByLockerIdAndDate(lockerId, date)
                        .orElseGet(() -> {
                            LockerUtilizationStatJpaEntity fresh =
                                    new LockerUtilizationStatJpaEntity();
                            fresh.setId(UUID.randomUUID());
                            fresh.setStationId(stationId);
                            fresh.setLockerId(lockerId);
                            fresh.setDate(date);
                            fresh.setTotalOccupiedSeconds(0);
                            fresh.setUtilizationPercentage(
                                    BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
                            fresh.setSessionCount(0);
                            fresh.setTotalEnergyWh(
                                    BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP));
                            return fresh;
                        });

        int newOccupied = entity.getTotalOccupiedSeconds() + durationSeconds;
        BigDecimal pct =
                BigDecimal.valueOf(newOccupied)
                        .multiply(HUNDRED)
                        .divide(SECONDS_PER_DAY, 2, RoundingMode.HALF_UP);
        if (pct.compareTo(HUNDRED) > 0) {
            pct = HUNDRED.setScale(2, RoundingMode.HALF_UP);
        }

        entity.setTotalOccupiedSeconds(newOccupied);
        entity.setUtilizationPercentage(pct);
        entity.setSessionCount(entity.getSessionCount() + 1);
        entity.setTotalEnergyWh(
                entity.getTotalEnergyWh().add(energyWh).setScale(2, RoundingMode.HALF_UP));
        lockerUtilizationRepository.save(entity);
    }

    private PeriodType parsePeriodType(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new AnalyticsException(
                    "ERR_INVALID_PERIOD_TYPE",
                    "periodType harus DAILY, WEEKLY, atau MONTHLY",
                    HttpStatus.BAD_REQUEST);
        }
        try {
            return PeriodType.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new AnalyticsException(
                    "ERR_INVALID_PERIOD_TYPE",
                    "periodType harus DAILY, WEEKLY, atau MONTHLY",
                    HttpStatus.BAD_REQUEST);
        }
    }

    private LocalDate parseDate(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new AnalyticsException(
                    "ERR_INVALID_DATE_FORMAT",
                    "Format tanggal harus YYYY-MM-DD",
                    HttpStatus.BAD_REQUEST);
        }
        try {
            return LocalDate.parse(raw.trim());
        } catch (DateTimeParseException ex) {
            throw new AnalyticsException(
                    "ERR_INVALID_DATE_FORMAT",
                    "Format tanggal harus YYYY-MM-DD",
                    HttpStatus.BAD_REQUEST);
        }
    }

    private LocalDate normalizePeriodStart(PeriodType type, LocalDate date) {
        return switch (type) {
            case DAILY -> date;
            case WEEKLY -> date.with(DayOfWeek.MONDAY);
            case MONTHLY -> date.withDayOfMonth(1);
        };
    }

    private UUID parseOptionalStationId(String stationIdParam) {
        if (stationIdParam == null
                || stationIdParam.isBlank()
                || "all".equalsIgnoreCase(stationIdParam.trim())) {
            return null;
        }
        try {
            return UUID.fromString(stationIdParam.trim());
        } catch (IllegalArgumentException ex) {
            throw new AnalyticsException(
                    "ERR_STATION_NOT_FOUND",
                    "Format stationId tidak valid atau station tidak ditemukan",
                    HttpStatus.NOT_FOUND);
        }
    }

    private BigDecimal computeMarginPercentage(long totalRevenue, long grossMargin) {
        if (totalRevenue <= 0L) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return BigDecimal.valueOf(grossMargin)
                .multiply(HUNDRED)
                .divide(BigDecimal.valueOf(totalRevenue), 2, RoundingMode.HALF_UP);
    }

    private static class DailyAccumulator {

        private long revenueRp = 0L;
        private BigDecimal energyKwh = BigDecimal.ZERO.setScale(4, RoundingMode.HALF_UP);
        private int sessionsCount = 0;

        private void add(long rev, BigDecimal kwh, int sessions) {
            this.revenueRp += rev;
            this.energyKwh = this.energyKwh.add(kwh);
            this.sessionsCount += sessions;
        }
    }

    private static class HourlyAccumulator {

        private int sessionsCount = 0;
        private BigDecimal energyWh = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        private void add(int sessions, BigDecimal wh) {
            this.sessionsCount += sessions;
            this.energyWh = this.energyWh.add(wh);
        }
    }
}
