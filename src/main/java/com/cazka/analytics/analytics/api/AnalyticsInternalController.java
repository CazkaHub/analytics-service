package com.cazka.analytics.analytics.api;

import com.cazka.analytics.analytics.api.dto.IngestCompletedSessionRequest;
import com.cazka.analytics.analytics.api.dto.IngestCompletedSessionResponse;
import com.cazka.analytics.analytics.application.AnalyticsService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/v1/analytics")
public class AnalyticsInternalController {

    private final AnalyticsService analyticsService;

    public AnalyticsInternalController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @PostMapping("/ingest-completed-session")
    public ResponseEntity<IngestCompletedSessionResponse> ingestCompletedSession(
            @Valid @RequestBody IngestCompletedSessionRequest request) {
        return ResponseEntity.ok(analyticsService.ingestCompletedSession(request));
    }
}
