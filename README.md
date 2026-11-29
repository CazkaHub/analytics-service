# CAZKA Analytics Service (`analytics-service`)

Business and operational analytics service (port `8089`) for CAZKA Phone Charging Smart Station.

## Responsibilities
- Ingests completed paid charging session facts via `INT-ANL-01` (`POST /internal/v1/analytics/ingest-completed-session`) with durable exactly-once idempotency (`analytics_ingested_sessions`).
- Aggregates station period summaries (`DAILY`/`WEEKLY`/`MONTHLY`), hourly traffic stats, and locker utilization stats in PostgreSQL 18 (`cazka`) using station timezone (`Asia/Jakarta`).
- Serves `API-ANL-01..04` (`/api/v1/analytics/{realtime-overview,period-summary,trends,utilization}`) for authenticated `OWNER`/`OPERATOR` users.

## Build & Verify
```powershell
.\mvnw.cmd spotless:apply clean verify "-Dmaven.compiler.release=23"
```
