DROP TABLE IF EXISTS locker_utilization_stats;
DROP TABLE IF EXISTS hourly_traffic_stats;
DROP TABLE IF EXISTS station_period_summaries;
DROP TABLE IF EXISTS analytics_ingested_sessions;

CREATE TABLE analytics_ingested_sessions (
    session_id   UUID                     PRIMARY KEY,
    station_id   UUID                     NOT NULL,
    card_id      UUID,
    completed_at TIMESTAMP WITH TIME ZONE NOT NULL,
    ingested_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE station_period_summaries (
    id                      UUID                     PRIMARY KEY,
    station_id              UUID                     NOT NULL,
    period_type             VARCHAR(15)              NOT NULL,
    period_start_date       DATE                     NOT NULL,
    unique_users_count      INTEGER                  NOT NULL DEFAULT 0,
    total_transactions      INTEGER                  NOT NULL DEFAULT 0,
    total_revenue_rp        BIGINT                   NOT NULL DEFAULT 0,
    total_energy_kwh        NUMERIC(14, 4)           NOT NULL DEFAULT 0,
    total_pln_cost_rp       BIGINT                   NOT NULL DEFAULT 0,
    gross_margin_rp         BIGINT                   NOT NULL DEFAULT 0,
    avg_duration_seconds    INTEGER                  NOT NULL DEFAULT 0,
    avg_cost_per_session_rp BIGINT                   NOT NULL DEFAULT 0,
    updated_at              TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_station_period_summary UNIQUE (station_id, period_type, period_start_date)
);

CREATE TABLE hourly_traffic_stats (
    id                    UUID           PRIMARY KEY,
    station_id            UUID           NOT NULL,
    date                  DATE           NOT NULL,
    hour_of_day           INTEGER        NOT NULL,
    active_sessions_count INTEGER        NOT NULL DEFAULT 0,
    energy_consumed_wh    NUMERIC(14, 2) NOT NULL DEFAULT 0,
    revenue_rp            BIGINT         NOT NULL DEFAULT 0,
    CONSTRAINT uq_hourly_traffic_station_date_hour UNIQUE (station_id, date, hour_of_day)
);

CREATE TABLE locker_utilization_stats (
    id                     UUID           PRIMARY KEY,
    station_id             UUID           NOT NULL,
    locker_id              UUID           NOT NULL,
    date                   DATE           NOT NULL,
    total_occupied_seconds INTEGER        NOT NULL DEFAULT 0,
    utilization_percentage NUMERIC(5, 2)  NOT NULL DEFAULT 0,
    session_count          INTEGER        NOT NULL DEFAULT 0,
    total_energy_wh        NUMERIC(14, 2) NOT NULL DEFAULT 0,
    CONSTRAINT uq_locker_utilization_locker_date UNIQUE (locker_id, date)
);
