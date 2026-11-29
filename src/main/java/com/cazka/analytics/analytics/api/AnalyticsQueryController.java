package com.cazka.analytics.analytics.api;

import com.cazka.analytics.analytics.api.dto.LockerUtilizationItemResponse;
import com.cazka.analytics.analytics.api.dto.PeriodSummaryResponse;
import com.cazka.analytics.analytics.api.dto.RealtimeOverviewResponse;
import com.cazka.analytics.analytics.api.dto.TrendsResponse;
import com.cazka.analytics.analytics.application.AnalyticsService;
import com.cazka.analytics.common.response.ApiResponse;
import java.time.Clock;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/analytics")
public class AnalyticsQueryController {

    private final AnalyticsService analyticsService;
    private final Clock clock;

    public AnalyticsQueryController(AnalyticsService analyticsService, Clock clock) {
        this.analyticsService = analyticsService;
        this.clock = clock;
    }

    @GetMapping("/realtime-overview")
    public ResponseEntity<ApiResponse<RealtimeOverviewResponse>> getRealtimeOverview(
            @RequestParam(name = "stationId", required = false, defaultValue = "all")
                    String stationId) {
        RealtimeOverviewResponse data = analyticsService.getRealtimeOverview(stationId);
        return ResponseEntity.ok(
                ApiResponse.ok(
                        "ANALYTICS_OVERVIEW_RETRIEVED",
                        "Ringkasan realtime berhasil diambil",
                        data,
                        clock.instant()));
    }

    @GetMapping("/period-summary")
    public ResponseEntity<ApiResponse<PeriodSummaryResponse>> getPeriodSummary(
            @RequestParam(name = "stationId", required = false, defaultValue = "all")
                    String stationId,
            @RequestParam(name = "periodType") String periodType,
            @RequestParam(name = "startDate") String startDate) {
        PeriodSummaryResponse data =
                analyticsService.getPeriodSummary(stationId, periodType, startDate);
        return ResponseEntity.ok(
                ApiResponse.ok(
                        "ANALYTICS_PERIOD_SUMMARY_RETRIEVED",
                        "Ringkasan periode berhasil diambil",
                        data,
                        clock.instant()));
    }

    @GetMapping("/trends")
    public ResponseEntity<ApiResponse<TrendsResponse>> getTrends(
            @RequestParam(name = "stationId", required = false, defaultValue = "all")
                    String stationId,
            @RequestParam(name = "startDate") String startDate,
            @RequestParam(name = "endDate") String endDate) {
        TrendsResponse data = analyticsService.getTrends(stationId, startDate, endDate);
        return ResponseEntity.ok(
                ApiResponse.ok(
                        "ANALYTICS_TRENDS_RETRIEVED",
                        "Data tren analitik berhasil diambil",
                        data,
                        clock.instant()));
    }

    @GetMapping("/utilization")
    public ResponseEntity<ApiResponse<List<LockerUtilizationItemResponse>>> getUtilization(
            @RequestParam(name = "stationId", required = false, defaultValue = "all")
                    String stationId,
            @RequestParam(name = "date") String date) {
        List<LockerUtilizationItemResponse> data = analyticsService.getUtilization(stationId, date);
        return ResponseEntity.ok(
                ApiResponse.ok(
                        "ANALYTICS_UTILIZATION_RETRIEVED",
                        "Data utilisasi loker berhasil diambil",
                        data,
                        clock.instant()));
    }
}
