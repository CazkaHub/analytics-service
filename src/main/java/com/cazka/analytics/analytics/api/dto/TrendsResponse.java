package com.cazka.analytics.analytics.api.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public class TrendsResponse {

    private final List<DailyTrendItem> dailyTrends;
    private final List<PeakHourItem> peakHoursDistribution;

    public TrendsResponse(
            List<DailyTrendItem> dailyTrends, List<PeakHourItem> peakHoursDistribution) {
        this.dailyTrends = dailyTrends;
        this.peakHoursDistribution = peakHoursDistribution;
    }

    public List<DailyTrendItem> getDailyTrends() {
        return dailyTrends;
    }

    public List<PeakHourItem> getPeakHoursDistribution() {
        return peakHoursDistribution;
    }

    public static class DailyTrendItem {

        private final LocalDate date;
        private final long revenueRp;
        private final BigDecimal energyKwh;
        private final int sessionsCount;

        public DailyTrendItem(LocalDate date, long revenueRp, BigDecimal energyKwh) {
            this(date, revenueRp, energyKwh, 0);
        }

        public DailyTrendItem(
                LocalDate date, long revenueRp, BigDecimal energyKwh, int sessionsCount) {
            this.date = date;
            this.revenueRp = revenueRp;
            this.energyKwh = energyKwh;
            this.sessionsCount = sessionsCount;
        }

        public LocalDate getDate() {
            return date;
        }

        public long getRevenueRp() {
            return revenueRp;
        }

        public BigDecimal getEnergyKwh() {
            return energyKwh;
        }

        public int getSessionsCount() {
            return sessionsCount;
        }
    }

    public static class PeakHourItem {

        private final int hourOfDayWib;
        private final int activeSessionsCount;
        private final BigDecimal energyConsumedWh;

        public PeakHourItem(
                int hourOfDayWib, int activeSessionsCount, BigDecimal energyConsumedWh) {
            this.hourOfDayWib = hourOfDayWib;
            this.activeSessionsCount = activeSessionsCount;
            this.energyConsumedWh = energyConsumedWh;
        }

        public int getHourOfDayWib() {
            return hourOfDayWib;
        }

        public int getActiveSessionsCount() {
            return activeSessionsCount;
        }

        public BigDecimal getEnergyConsumedWh() {
            return energyConsumedWh;
        }
    }
}
