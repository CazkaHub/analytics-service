package com.cazka.analytics.analytics.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class IngestCompletedSessionResponse {

    private final boolean acknowledged;
    private final Boolean isDuplicateIgnored;
    private final List<String> updatedSummaries;
    private final String message;

    public IngestCompletedSessionResponse(
            boolean acknowledged,
            Boolean isDuplicateIgnored,
            List<String> updatedSummaries,
            String message) {
        this.acknowledged = acknowledged;
        this.isDuplicateIgnored = isDuplicateIgnored;
        this.updatedSummaries = updatedSummaries;
        this.message = message;
    }

    public static IngestCompletedSessionResponse ingested(List<String> updatedSummaries) {
        return new IngestCompletedSessionResponse(true, null, updatedSummaries, null);
    }

    public static IngestCompletedSessionResponse duplicateIgnored() {
        return new IngestCompletedSessionResponse(
                true, Boolean.TRUE, null, "Data sesi ini sudah pernah masuk ke agregasi analitik.");
    }

    public boolean isAcknowledged() {
        return acknowledged;
    }

    @JsonProperty("isDuplicateIgnored")
    public Boolean getDuplicateIgnored() {
        return isDuplicateIgnored;
    }

    public List<String> getUpdatedSummaries() {
        return updatedSummaries;
    }

    public String getMessage() {
        return message;
    }
}
