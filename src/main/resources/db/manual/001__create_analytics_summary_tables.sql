-- ============================================================================
-- Migration: 001__create_analytics_summary_tables.sql
-- Service:   analytics-service
-- Database:  cazka (PostgreSQL 18)
-- Purpose:   Create Analytics-owned summary tables per ERD v0.4 plus durable
--            idempotency ledger analytics_ingested_sessions (REC-ANL-01).
--
-- Pre-checks (run manually before applying):
--   SELECT current_database(); -- expected: cazka
--   SELECT to_regclass('public.station_period_summaries'),
--          to_regclass('public.hourly_traffic_stats'),
--          to_regclass('public.locker_utilization_stats'),
--          to_regclass('public.analytics_ingested_sessions');
-- ============================================================================

BEGIN;

CREATE TABLE IF NOT EXISTS analytics_ingested_sessions (
    session_id   UUID                     PRIMARY KEY,
    station_id   UUID                     NOT NULL,
    card_id      UUID,
    completed_at TIMESTAMP WITH TIME ZONE NOT NULL,
    ingested_at  TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS ix_analytics_ingested_station_completed
    ON analytics_ingested_sessions (station_id, completed_at);

CREATE TABLE IF NOT EXISTS station_period_summaries (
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
    updated_at              TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_station_period_summary UNIQUE (station_id, period_type, period_start_date),
    CONSTRAINT ck_station_period_type CHECK (period_type IN ('DAILY', 'WEEKLY', 'MONTHLY')),
    CONSTRAINT ck_station_period_non_negative CHECK (
        unique_users_count >= 0
        AND total_transactions >= 0
        AND total_revenue_rp >= 0
        AND total_energy_kwh >= 0
        AND total_pln_cost_rp >= 0
        AND avg_duration_seconds >= 0
        AND avg_cost_per_session_rp >= 0
    )
);

CREATE TABLE IF NOT EXISTS hourly_traffic_stats (
    id                    UUID           PRIMARY KEY,
    station_id            UUID           NOT NULL,
    date                  DATE           NOT NULL,
    hour_of_day           INTEGER        NOT NULL,
    active_sessions_count INTEGER        NOT NULL DEFAULT 0,
    energy_consumed_wh    NUMERIC(14, 2) NOT NULL DEFAULT 0,
    revenue_rp            BIGINT         NOT NULL DEFAULT 0,
    CONSTRAINT uq_hourly_traffic_station_date_hour UNIQUE (station_id, date, hour_of_day),
    CONSTRAINT ck_hourly_traffic_hour_range CHECK (hour_of_day >= 0 AND hour_of_day <= 23),
    CONSTRAINT ck_hourly_traffic_non_negative CHECK (
        active_sessions_count >= 0
        AND energy_consumed_wh >= 0
        AND revenue_rp >= 0
    )
);

CREATE TABLE IF NOT EXISTS locker_utilization_stats (
    id                     UUID           PRIMARY KEY,
    station_id             UUID           NOT NULL,
    locker_id              UUID           NOT NULL,
    date                   DATE           NOT NULL,
    total_occupied_seconds INTEGER        NOT NULL DEFAULT 0,
    utilization_percentage NUMERIC(5, 2)  NOT NULL DEFAULT 0,
    session_count          INTEGER        NOT NULL DEFAULT 0,
    total_energy_wh        NUMERIC(14, 2) NOT NULL DEFAULT 0,
    CONSTRAINT uq_locker_utilization_locker_date UNIQUE (locker_id, date),
    CONSTRAINT ck_locker_utilization_non_negative CHECK (
        total_occupied_seconds >= 0
        AND session_count >= 0
        AND total_energy_wh >= 0
        AND utilization_percentage >= 0
        AND utilization_percentage <= 100
    )
);

CREATE INDEX IF NOT EXISTS ix_locker_utilization_station_date
    ON locker_utilization_stats (station_id, date);

COMMIT;

-- ============================================================================
-- Post-check validation queries:
--   SELECT table_name FROM information_schema.tables
--    WHERE table_schema = 'public'
--      AND table_name IN (
--        'analytics_ingested_sessions',
--        'station_period_summaries',
--        'hourly_traffic_stats',
--        'locker_utilization_stats'
--      );
--
-- Rollback / Recovery Note (only if no operational data exists):
--   BEGIN;
--   DROP TABLE IF EXISTS locker_utilization_stats;
--   DROP TABLE IF EXISTS hourly_traffic_stats;
--   DROP TABLE IF EXISTS station_period_summaries;
--   DROP TABLE IF EXISTS analytics_ingested_sessions;
--   COMMIT;
-- ============================================================================
