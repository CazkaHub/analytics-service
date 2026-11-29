# CAZKA — Analytics Service Actual Implementation (v1.0)

## 1. Service Identity & Runtime Baseline
- **Service Name**: `analytics-service`
- **Root Package**: `com.cazka.analytics`
- **Default Port**: `8089` (configured in `Infrastructure/config/analytics-service.yml`)
- **Stack**: Java 25 (`-Dmaven.compiler.release=23` locally on JDK 23), Spring Boot `4.1.1`, Spring Cloud `2025.1.5`, Spring Data JPA + PostgreSQL 18 (`ddl-auto: validate`), Spring Security (stateless RS256 JWT via Nimbus JOSE + JWT), Spotless Google Java Format AOSP (`3.11.0`).
- **Config Server Profiles**: `postgres`, `jwt`, `observability` (YAML list in `src/main/resources/application.yml`, importing `configserver:${CAZKA_CONFIG_SERVER_URI:http://localhost:8888}`).
- **Logging**: Dual-mode `logback-spring.xml` — plain text console for local (`!prod & !aws`) and JSON `LogstashEncoder` for deploy (`prod,aws`), with `X-Request-Id` MDC correlation.

## 2. Database Ownership & Manual Migration
- **Owned Tables** in PostgreSQL 18 database `cazka` (`001__create_analytics_summary_tables.sql`, zero cross-service DB queries):
  1. `station_period_summaries` (`uq_station_period_summary (station_id, period_type, period_start_date)`)
  2. `hourly_traffic_stats` (`uq_hourly_traffic_station_date_hour (station_id, date, hour_of_day)`)
  3. `locker_utilization_stats` (`uq_locker_utilization_locker_date (locker_id, date)`)
  4. `analytics_ingested_sessions` (`session_id UUID PRIMARY KEY`) — durable exactly-once idempotency ledger (`REC-ANL-01`).

## 3. Implemented APIs & Internal Contracts

### Internal API
| ID | Method & Path | Description |
| :--- | :--- | :--- |
| `INT-ANL-01` | `POST /internal/v1/analytics/ingest-completed-session` | Accepts completed paid session facts from `core-service`. Converts UTC `completedAt` to station timezone (`Asia/Jakarta`), guarantees durable exactly-once ingestion via `analytics_ingested_sessions`, and atomically updates `DAILY`/`WEEKLY`/`MONTHLY`, `hourly_traffic_stats`, and `locker_utilization_stats`. Duplicate replays return `{ acknowledged: true, isDuplicateIgnored: true }`. |

### Public REST APIs (JWT RS256: `OWNER` or `OPERATOR`)
| ID | Method & Path | Description |
| :--- | :--- | :--- |
| `API-ANL-01` | `GET /api/v1/analytics/realtime-overview?stationId=all` | Returns today's aggregated revenue (`todayRevenueRp`), energy (`todayEnergyKwh`), and operational counters. |
| `API-ANL-02` | `GET /api/v1/analytics/period-summary?stationId=&periodType=&startDate=` | Returns `DAILY`/`WEEKLY`/`MONTHLY` summary (`totalRevenueRp`, `estimatedPlnCostRp`, `grossMarginRp`, `grossMarginPercentage`, `totalEnergyKwh`, `avgDurationSeconds`, `avgCostPerSessionRp`, `uniqueUsersCount`). Validates `400 ERR_INVALID_PERIOD_TYPE` & `400 ERR_INVALID_DATE_FORMAT`. |
| `API-ANL-03` | `GET /api/v1/analytics/trends?stationId=&startDate=&endDate=` | Returns `dailyTrends[]` and `peakHoursDistribution[]` (`hourOfDayWib`). |
| `API-ANL-04` | `GET /api/v1/analytics/utilization?stationId=&date=` | Returns per-locker `totalOccupiedSeconds`, `utilizationPercentage` (`occupied / 86400 * 100`, capped at `100.00`), `sessionCount`, and `totalEnergyWh`. |

## 4. Verification Summary
- **Maven & Spotless**: `mvnw.cmd -f analytics-service\pom.xml spotless:apply clean verify "-Dmaven.compiler.release=23"` -> **BUILD SUCCESS** (2/2 H2+MockMvc tests PASS, 1 PostgreSQL 18 Testcontainers test skipped when Docker unavailable).
- **Config Server**: `mvnw.cmd -f Infrastructure\pom.xml test "-Dmaven.compiler.release=23"` -> **2/2 PASS**.
- **Hygiene Scan**: 0 prohibited items (`System.out`, `public record `, `FULL_BATTERY`, `NO_LOAD`, `TOPUP`).
- **Live Local Verification**: Applied `001__create_analytics_summary_tables.sql` to PostgreSQL 18.4 (`cazka`), started Config Server (`8888`) + `analytics-service` (`8089`) + `api-gateway` (`8081`), verified `INT-ANL-01` + `API-ANL-01..04` through Gateway.
