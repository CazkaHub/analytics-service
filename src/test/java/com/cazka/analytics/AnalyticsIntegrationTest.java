package com.cazka.analytics;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.cazka.analytics.analytics.infrastructure.SpringDataHourlyTrafficStatRepository;
import com.cazka.analytics.analytics.infrastructure.SpringDataIngestedSessionRepository;
import com.cazka.analytics.analytics.infrastructure.SpringDataLockerUtilizationStatRepository;
import com.cazka.analytics.analytics.infrastructure.SpringDataStationPeriodSummaryRepository;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class AnalyticsIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private SpringDataIngestedSessionRepository ingestedRepo;
    @Autowired private SpringDataStationPeriodSummaryRepository periodRepo;
    @Autowired private SpringDataHourlyTrafficStatRepository hourlyRepo;
    @Autowired private SpringDataLockerUtilizationStatRepository utilRepo;

    @DynamicPropertySource
    static void jwtProps(DynamicPropertyRegistry registry) {
        registry.add("cazka.security.jwt.public-key", TestJwtSupport::publicKeyPem);
    }

    @BeforeEach
    void setUp() {
        utilRepo.deleteAll();
        hourlyRepo.deleteAll();
        periodRepo.deleteAll();
        ingestedRepo.deleteAll();
    }

    @Test
    void ingestAggregatesExactlyOnceAndServesAllFourAnalyticsApis() throws Exception {
        UUID stationId = UUID.randomUUID();
        UUID lockerId = UUID.randomUUID();
        UUID cardId = UUID.randomUUID();
        UUID sessionId = UUID.randomUUID();

        // 2026-05-01T18:30:00Z = 2026-05-02 01:30 WIB (Asia/Jakarta, UTC+7) -> hour 1, date
        // 2026-05-02
        String payload =
                """
                {
                  "sessionId": "%s",
                  "stationId": "%s",
                  "lockerId": "%s",
                  "cardId": "%s",
                  "durationSeconds": 3600,
                  "totalEnergyWh": 250.00,
                  "totalCostRp": 10000,
                  "estimatedPlnCostRp": 425,
                  "completedAt": "2026-05-01T18:30:00Z"
                }
                """
                        .formatted(sessionId, stationId, lockerId, cardId);

        mockMvc.perform(
                        post("/internal/v1/analytics/ingest-completed-session")
                                .header("X-Request-Id", "req-anl-1")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(payload))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Request-Id", "req-anl-1"))
                .andExpect(jsonPath("$.acknowledged").value(true))
                .andExpect(jsonPath("$.updatedSummaries", hasSize(5)));

        // Duplicate replay must be ignored without double-counting
        mockMvc.perform(
                        post("/internal/v1/analytics/ingest-completed-session")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.acknowledged").value(true))
                .andExpect(jsonPath("$.isDuplicateIgnored").value(true));

        String ownerToken = TestJwtSupport.token("owner1", "OWNER");

        // Unauthenticated -> 401
        mockMvc.perform(get("/api/v1/analytics/realtime-overview"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("ERR_UNAUTHORIZED"));

        // API-ANL-01 realtime overview
        mockMvc.perform(
                        get("/api/v1/analytics/realtime-overview")
                                .param("stationId", "all")
                                .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("ANALYTICS_OVERVIEW_RETRIEVED"));

        // API-ANL-02 period summary (DAILY on WIB local date 2026-05-02)
        mockMvc.perform(
                        get("/api/v1/analytics/period-summary")
                                .param("stationId", stationId.toString())
                                .param("periodType", "DAILY")
                                .param("startDate", "2026-05-02")
                                .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalTransactions").value(1))
                .andExpect(jsonPath("$.data.uniqueUsersCount").value(1))
                .andExpect(jsonPath("$.data.totalRevenueRp").value(10000))
                .andExpect(jsonPath("$.data.estimatedPlnCostRp").value(425))
                .andExpect(jsonPath("$.data.grossMarginRp").value(9575))
                .andExpect(jsonPath("$.data.totalEnergyKwh").value(0.25))
                .andExpect(jsonPath("$.data.avgDurationSeconds").value(3600))
                .andExpect(jsonPath("$.data.avgCostPerSessionRp").value(10000));

        // API-ANL-02 invalid periodType -> 400 ERR_INVALID_PERIOD_TYPE
        mockMvc.perform(
                        get("/api/v1/analytics/period-summary")
                                .param("periodType", "YEARLY")
                                .param("startDate", "2026-05-02")
                                .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ERR_INVALID_PERIOD_TYPE"));

        // API-ANL-03 trends (daily + WIB hour 1)
        mockMvc.perform(
                        get("/api/v1/analytics/trends")
                                .param("stationId", stationId.toString())
                                .param("startDate", "2026-05-01")
                                .param("endDate", "2026-05-03")
                                .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.dailyTrends", hasSize(1)))
                .andExpect(jsonPath("$.data.dailyTrends[0].date").value("2026-05-02"))
                .andExpect(jsonPath("$.data.dailyTrends[0].revenueRp").value(10000))
                .andExpect(jsonPath("$.data.peakHoursDistribution", hasSize(1)))
                .andExpect(jsonPath("$.data.peakHoursDistribution[0].hourOfDayWib").value(1))
                .andExpect(
                        jsonPath("$.data.peakHoursDistribution[0].activeSessionsCount").value(1));

        // API-ANL-03 invalid date -> 400 ERR_INVALID_DATE_FORMAT
        mockMvc.perform(
                        get("/api/v1/analytics/trends")
                                .param("startDate", "not-a-date")
                                .param("endDate", "2026-05-03")
                                .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ERR_INVALID_DATE_FORMAT"));

        // API-ANL-04 utilization (3600 / 86400 * 100 = 4.17%)
        mockMvc.perform(
                        get("/api/v1/analytics/utilization")
                                .param("stationId", stationId.toString())
                                .param("date", "2026-05-02")
                                .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(1)))
                .andExpect(jsonPath("$.data[0].lockerId").value(lockerId.toString()))
                .andExpect(jsonPath("$.data[0].totalOccupiedSeconds").value(3600))
                .andExpect(jsonPath("$.data[0].utilizationPercentage").value(4.17))
                .andExpect(jsonPath("$.data[0].sessionCount").value(1));
    }
}
