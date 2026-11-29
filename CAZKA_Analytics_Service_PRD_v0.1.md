---
document_id: CAZKA-PRD-ANL-001
title: CAZKA Analytics Service Product Requirements Document
version: "0.1"
status: draft_for_review
language: id-ID
last_updated: 2026-11-22
parent_document:
  document_id: CAZKA-PRD-GEN-ENG-001
  version: "1.1"
related_artifacts:
  - CAZKA_ERD_v0.4.dbml
  - CAZKA_Individual_Repository_PRD_Template_v0.8.md
  - CAZKA_Core_Service_PRD_v0.1.md
  - CAZKA_Session_Service_PRD_v0.1.md
  - CAZKA_Telemetry_Service_PRD_v0.1.md
  - CAZKA_Device_Registry_Service_PRD_v0.1.md
  - CAZKA_Integration_Test_PRD_v0.1.md
repository: analytics-service
service: Analytics Service
port: 8089
runtime_environment: development
audience:
  - CAZKA project team
  - Backend developers
  - Frontend developers
  - Core/Session/Telemetry/Registry developers
  - Integration Test contributors
  - AI assistants and coding agents
---

# CAZKA — Analytics Service PRD

> Dokumen ini menetapkan kebutuhan, ownership data, ingestion completed-session, agregasi metrik bisnis/operasional, dan public API untuk repository `analytics-service`. Dokumen merupakan turunan dari General & Engineering PRD v1.1 dan harus dibaca bersama API Schema, ERD v0.4, Enum Catalog, serta PRD komponen terkait.

## Instruksi untuk Kontributor dan AI

1. General & Engineering PRD v1.1 adalah baseline utama CAZKA. PRD ini tidak boleh mengubah business rules atau product scope yang telah disetujui.
2. Analytics Service mengelola tiga tabel pada satu database PostgreSQL `cazka`: `station_period_summaries`, `hourly_traffic_stats`, dan `locker_utilization_stats`.
3. TableGroup `analytics_service` pada ERD hanya menunjukkan logical ownership tabel, bukan database/schema terpisah.
4. Analytics Service tidak boleh membaca tabel `charging_sessions`, `wallet_transactions`, `cards`, `devices`, `lockers`, `stations`, atau `device_telemetries` secara langsung. Sumber data harus diterima melalui API/event contract resmi.
5. Revenue hanya berasal dari charge payment sukses untuk sesi completed yang sah. TOPUP tidak ada dan tidak boleh dihitung sebagai revenue.
6. Energy analytics harus menggunakan data sesi/snapshot energi yang tervalidasi. Jangan menjumlahkan accumulated meter readings dari telemetry periodik.
7. Pertahankan API ID `API-ANL-01..04` dan `INT-ANL-01`, method, path, role, dan internal response shape yang tersedia. Reconciliation field money integer dan identifier UUID dicatat; jangan ubah kontrak sepihak.
8. INT-ANL-01 dipanggil oleh Core Service untuk mengirim completed-session facts. Core adalah orchestrator; Analytics tidak membaca database Session/Card/Billing.
9. INT-ANL-01 menyebut duplicate completed-session ingest akan diabaikan, tetapi ERD v0.4 belum memiliki unique session ingestion ledger/key. Ini merupakan PENDING/blocker; jangan menambah tabel/kolom secara diam-diam atau mengklaim deduplication telah dijamin hanya dengan summary table.
10. Semua Java request/response DTO wajib berupa Java class biasa, bukan `record`. JPA Entity tidak boleh dikembalikan langsung melalui API.
11. Konfigurasi menggunakan YAML dan Spring Cloud Config Client. Analytics Service tidak mengambil secret langsung dari AWS Secrets Manager serta tidak menerima secret injection terpisah.
12. Logging menggunakan Logback + SLF4J dengan structured JSON dan MDC. Dilarang mencatat password, token, private key, raw RFID UID, atau secret.
13. Database migration dilakukan melalui manual SQL yang direview dan dieksekusi manual. Flyway, Liquibase, dan Hibernate auto-migration tidak digunakan.
14. Gunakan ERD v0.4 sebagai model persistence. Perubahan schema wajib melalui reconciliation dan approval.
15. Jangan menghidupkan kembali TOPUP, automatic refund, FULL_BATTERY, NO_LOAD, overtime fee, maximum daily fee, atau threshold-based relay cutoff.
16. Seluruh agregasi tanggal/jam harus mempertimbangkan timezone station. Prototype station menggunakan `Asia/Jakarta`; timestamp antar-service tetap UTC ISO 8601.
17. Dokumen ini tidak mendefinisikan CI/CD maupun deployment.

## Status Keputusan

| Status | Makna |
|---|---|
| `DISETUJUI` | Sudah ditetapkan pada General & Engineering PRD atau disetujui eksplisit pemilik proyek. |
| `PROPOSAL DISETUJUI` | Rekomendasi engineering yang telah disetujui sebagai standar. |
| `PENDING` | Belum ada keputusan/kontrak final; implementasi yang bergantung padanya tidak boleh mengarang perilaku. |
| `NOT APPLICABLE` | Tidak relevan untuk Analytics Service; alasan dicantumkan. |
| `OUT OF SCOPE` | Bukan tanggung jawab Analytics Service atau bukan fitur prototype. |

---

# 1. Kontrol Dokumen dan Riwayat Versi

| Atribut | Nilai |
|---|---|
| Nama dokumen | Analytics Service PRD |
| Document ID | `CAZKA-PRD-ANL-001` |
| Repository | `analytics-service` |
| Service | Analytics Service |
| Versi | `0.1` |
| Status | Draft for Review |
| Parent document | General & Engineering PRD v1.1 |
| ERD baseline | CAZKA ERD v0.4 |
| Individual Repository PRD Template | v0.8 |
| Port runtime lokal | `8089` |
| Application name | `analytics-service` |
| Runtime environment | `development` |
| Database | PostgreSQL 18, satu database `cazka` |
| Pemilik | Tim proyek CAZKA |
| Format | Markdown |

## 1.1 Riwayat Versi

| Versi | Tanggal | Perubahan | Status |
|---|---|---|---|
| 0.1 | 22 Nov 2026 | PRD individual pertama Analytics Service berdasarkan General & Engineering PRD v1.1, API Schema, ERD v0.4, Enum Catalog, dan PRD komponen terkait. | Draft for Review |

# 2. Referensi dan Source Artifacts

| Artefak | Versi/ID | Bagian yang digunakan | Catatan konsistensi |
|---|---|---|---|
| General & Engineering PRD | v1.1 | Repository boundaries, functional requirements analytics, revenue/billing rules, timezone, database ownership, engineering conventions, AWS observability, testing. | Parent baseline. |
| API Schema | `Teks yang ditempel (1).txt` | `API-ANL-01..04` dan `INT-ANL-01`. | Contoh nominal masih memakai decimal Rupiah; perlu integer reconciliation. |
| ERD | `CAZKA_ERD_v0.4.dbml` | `station_period_summaries`, `hourly_traffic_stats`, `locker_utilization_stats`. | Source of truth untuk persistence fields dan indexes. |
| Enum Catalog | `Markdown yang ditempel (1)(1).md` | Enum periode dan status domain yang relevan. | Periode analytics: DAILY, WEEKLY, MONTHLY; tidak ada TOPUP/FULL_BATTERY/NO_LOAD. |
| Core Service PRD | v0.1 | Caller `INT-ANL-01`, orchestration selesai sesi, failure handling. | Core adalah source/caller completed-session ingestion. |
| Session Service PRD | v0.1 | Session status, duration, energy snapshots, completed session definition. | Session owns source session state. |
| Billing Service PRD | v0.1 | Billing breakdown, tariff PLN rate, payment/billing values. | Analytics consumes computed financial facts; tidak menghitung ulang bill. |
| Telemetry Service PRD | v0.1 | Measurement time-series dan power curve. | Analytics tidak menjumlahkan accumulated telemetry untuk billing. |
| Device Registry Service PRD | v0.1 | Station/locker metadata dan timezone. | Tidak melakukan direct DB join. |
| Integration Test PRD | v0.1 | Duplicate ingest, aggregation, revenue/energy, timezone and E2E tests. | Parent testing strategy. |

Jika contoh API lama bertentangan dengan General & Engineering PRD v1.1 atau ERD v0.4, konflik dicatat pada reconciliation table dan tidak boleh diikuti diam-diam.

# 3. Component Overview

Analytics Service mengolah fakta operasional dan finansial yang dikirim oleh service pemilik domain, kemudian menyajikan agregasi untuk Owner/Operator Dashboard.

Tanggung jawab utamanya:
- Menerima completed-session facts melalui `INT-ANL-01`.
- Mengagregasi pendapatan, energi, biaya PLN, gross margin, durasi, transaksi, dan pengguna pada tingkat station/periode.
- Mengagregasi traffic per jam.
- Mengagregasi utilisasi per locker per hari.
- Menyediakan near-real-time overview, period summary, trends, dan utilization APIs.
- Menjaga agar ringkasan tidak double-count ketika event diterima berulang.

Analytics Service bukan sumber kebenaran pembayaran, session lifecycle, meter readings, atau master station/locker. Ia menyimpan hasil agregasi untuk kebutuhan dashboard.

## 3.1 Tujuan

1. Menyediakan ringkasan near real-time untuk active sessions, occupied/available/OOS lockers, revenue, dan energi hari ini.
2. Menyediakan ringkasan harian, mingguan, dan bulanan per station.
3. Menyediakan tren revenue dan konsumsi energi.
4. Menyediakan distribusi aktivitas per jam untuk analisis peak hours.
5. Menyediakan persentase utilisasi setiap locker/station.
6. Menyediakan estimasi biaya PLN dan gross margin berdasarkan fakta sesi completed serta nilai biaya PLN yang terkait.
7. Menyediakan data agregat yang konsisten untuk dashboard OWNER/OPERATOR.
8. Mencegah duplicate completed-session ingestion menyebabkan transaksi, pendapatan, energi, atau utilisasi terhitung dua kali.
9. Menjaga batas data ownership dan tidak membaca tabel milik service lain secara langsung.

## 3.2 Non-goals

- Menjadi ledger finansial atau sumber kebenaran saldo/payment.
- Melakukan pemotongan saldo atau refund.
- Menghitung ulang tagihan pelanggan.
- Mengelola tariff configuration.
- Mengubah status session atau locker.
- Menyimpan raw session facts sebagai pengganti Session Service.
- Menyimpan raw energy telemetry/power curve sebagai pengganti Telemetry Service.
- Mengelola station/locker/device master data.
- Menangani manual unlock, provisioning, atau operational override.
- Menyediakan customer mobile app.
- Menghitung top-up sebagai revenue.
- Mengaktifkan threshold, FULL_BATTERY, NO_LOAD, overtime, atau maximum daily fee.

# 4. Responsibilities, Scope, dan Boundary

## 4.1 In Scope

1. Menerima `INT-ANL-01` dari Core Service untuk sesi completed.
2. Memvalidasi completed-session facts dan logical references yang diterima.
3. Mengupdate agregasi pada tiga tabel analytics sesuai period/station/locker.
4. Menyediakan API-ANL-01 untuk realtime overview.
5. Menyediakan API-ANL-02 untuk period summary.
6. Menyediakan API-ANL-03 untuk daily trends dan peak hours distribution.
7. Menyediakan API-ANL-04 untuk locker utilization.
8. Menangani period type DAILY/WEEKLY/MONTHLY.
9. Menggunakan timezone station untuk memetakan `period_start_date`, `date`, dan `hour_of_day`.
10. Menggunakan integer Rupiah untuk nilai uang di model internal/API setelah contract reconciliation.
11. Menjaga idempotency completed-session ingestion setelah mekanisme persistence/dedup final disetujui.
12. Menyediakan logging, metrics, tracing, query error handling, serta health information.

## 4.2 Out of Scope

| Area | Owner | Batas Analytics Service |
|---|---|---|
| Sumber kebenaran charging session | Session Service | Analytics hanya menerima data completed-session melalui internal contract. |
| Payment, saldo, wallet ledger | Card Service | Analytics tidak membaca `wallet_transactions` atau `cards` langsung. |
| Tariff configuration dan calculation | Billing Service | Analytics menerima amount/estimated PLN cost yang sudah dihitung atau disetujui; tidak mengubah tagihan. |
| Master station, locker, device, timezone | Device Registry Service | Analytics menggunakan Registry contract untuk validasi/enrichment; no direct DB join. |
| Electrical telemetry dan power curve | Telemetry Service | Analytics tidak menyimpan/menghitung ulang raw measurement series. |
| Tap In/Tap Out orchestration | Core Service | Core mengirim completed-session event ke Analytics. |
| Authentication/login | Auth Service | Analytics hanya menegakkan OWNER/OPERATOR authorization. |
| Frontend visualization | `cazka-dashboard` | Analytics menyediakan API/data. |
| IoT/relay control | ESP32/Core | Not applicable. |

## 4.3 Data Ownership

<badge color="success">3 tabel dimiliki Analytics Service</badge>

| Tabel pada database `cazka` | Ownership | Isi |
|---|---|---|
| `station_period_summaries` | Analytics Service | Agregasi station per DAILY/WEEKLY/MONTHLY. |
| `hourly_traffic_stats` | Analytics Service | Agregasi traffic dan revenue per station/date/hour. |
| `locker_utilization_stats` | Analytics Service | Agregasi utilisasi per locker/date. |

Ketentuan:
- CAZKA memiliki satu database PostgreSQL `cazka`.
- `TableGroup analytics_service` pada ERD hanya menunjukkan logical table ownership.
- Analytics tidak boleh query tabel milik Auth, Registry, Card, Billing, Session, atau Telemetry secara langsung.
- Relasi `station_id` dan `locker_id` pada tabel Analytics adalah logical references ke Registry.
- `sessionId` dari INT-ANL-01 adalah identifier sumber event untuk idempotency; data source session lengkap tetap berada pada Session Service.
- Database role Analytics direkomendasikan hanya memiliki privilege pada tiga tabel miliknya; nama role dan GRANT detail masih mengikuti pending decision pada General PRD.

## 4.4 Consumers dan Providers

| Consumer/provider | Arah | Kegunaan | Contract |
|---|---|---|---|
| Core Service | Core → Analytics | Mengirim completed-session facts untuk agregasi. | `INT-ANL-01` |
| API Gateway / Dashboard | Client → Analytics | Mengambil overview, summary, trends, utilization. | `API-ANL-01..04` |
| Device Registry | Analytics → Registry | Memvalidasi station dan mendapatkan timezone/locker labels. | Internal read contract yang sesuai perlu ditetapkan; API tepatnya PENDING. |
| Session Service | Analytics → Session | Data untuk active session/locker state atau session reference validation bila dibutuhkan. | Tidak ada internal read contract final yang disepakati; PENDING. |
| Telemetry Service | Analytics → Telemetry | Energy trend/measurement summaries jika diperlukan. | Tidak ada analytics-specific contract final; PENDING. |
| Billing/Core | Upstream → Analytics | `totalCostRp` dan `estimatedPlnCostRp` dalam completed-session payload. | `INT-ANL-01`; schema nominal perlu integer reconciliation. |

# 5. Actors, Roles, dan Permissions

| Aktor | Hak | Batas |
|---|---|---|
| OWNER | Mengakses semua API analytics untuk station yang diizinkan. | Read-only terhadap hasil agregasi. |
| OPERATOR | Mengakses analytics sesuai permission yang diberikan. | Tidak mengubah summary secara manual melalui API publik. |
| Core Service identity | Memanggil INT-ANL-01 untuk ingest completed session. | Tidak boleh menggunakan endpoint ingestion untuk mengirim sesi yang belum completed atau payment belum sukses. |
| Device Registry | Menyediakan station/locker metadata. | Tidak boleh menulis tabel analytics langsung. |
| Dashboard | Menampilkan hasil API analytics. | Tidak menghitung ulang revenue/margin sebagai sumber kebenaran. |

Public API `API-ANL-01..04` mengikuti role OWNER dan OPERATOR yang tercantum di API Schema. Authorization ditegakkan di backend, bukan hanya disembunyikan di frontend.

# 6. Architecture dan Dependencies

## 6.1 Architecture Style

Analytics Service menggunakan Lightweight Hexagonal Architecture dan package-by-feature.

```text
Core Service
    |
    | INT-ANL-01: completed session facts
    v
Analytics Ingestion Controller
    |
    v
Ingest Completed Session Use Case
    |
    +----> Validation / Period Resolver
    |
    +----> Idempotency Gate (mechanism PENDING)
    |
    v
Aggregation Policies
    |
    +----> Station Period Summary
    +----> Hourly Traffic Stats
    +----> Locker Utilization Stats
    |
    v
Analytics Repository Ports
    |
    v
JPA Persistence Adapters
    |
    v
PostgreSQL database: cazka

API Gateway / Dashboard
    |
    v
Analytics Query Controllers
    |
    v
Query Use Cases
    |
    v
Analytics Read Models / Repositories
```

API-ANL-01 realtime overview memiliki kebutuhan tambahan untuk mengambil active sessions dan locker administrative/operational state. Sumber data saat ini tersebar pada Session dan Registry Service, dan contract read/aggregation final belum didefinisikan. Query tersebut tidak boleh mengambil tabel lintas-service secara langsung.

## 6.2 Dependencies

| Dependency | Penggunaan | Status |
|---|---|---|
| Java 25 | Bahasa backend | DISETUJUI |
| Spring Boot 4.1.1 | Framework | DISETUJUI |
| Maven | Build tool | DISETUJUI |
| Spring Web | API-ANL-01..04 dan INT-ANL-01 | Standar backend |
| Spring Security | OWNER/OPERATOR dan internal Core access | Standar backend; service-to-service identity detail PENDING |
| Spring Data JPA + Hibernate | Persistence tiga tabel Analytics | PROPOSAL DISETUJUI |
| PostgreSQL 18 | Database `cazka` tunggal | DISETUJUI |
| Spring Cloud Config Client | YAML dan resolved secret properties | DISETUJUI |
| Logback + SLF4J | Structured JSON logging | DISETUJUI |
| Micrometer + OpenTelemetry | Metrics/tracing | DISETUJUI |
| CloudWatch Logs/Metrics + AWS X-Ray | AWS observability | DISETUJUI |
| HTTP client | Registry/Session/Telemetry read contracts bila disepakati | PENDING per integration |
| Scheduler/background aggregation | Rebuild/recalculation jobs jika diperlukan | PENDING; tidak diasumsikan sebagai pola utama |
| Transactional Outbox | Reliable publishing/ingestion bila dibutuhkan | Tidak ditambahkan ke ERD saat ini; mechanism PENDING |

# 7. Data Sources dan Aggregation Rules

## 7.1 Source Data untuk Completed Session

INT-ANL-01 yang tersedia:

- Method: `POST`
- Path: `/internal/v1/analytics/ingest-completed-session`
- Provider: Analytics Service
- Caller: Core Service

Payload lama:

```json
{
  "sessionId": "7c9e6679-7425-40de-944b-e07fc1f90ae7",
  "stationId": "st-1001",
  "lockerId": "loc-003",
  "cardId": "crd-001",
  "durationSeconds": 4510,
  "totalEnergyWh": 18.45,
  "totalCostRp": 8500.00,
  "estimatedPlnCostRp": 26.65,
  "completedAt": "2026-10-18T07:15:10Z"
}
```

Response lama:
- `acknowledged`
- `updatedSummaries`
- Duplicate response menggunakan `acknowledged: true`, `isDuplicateIgnored: true`.

### Reconciliation wajib

| Field/payload | Isu | Tindakan |
|---|---|---|
| `sessionId` | Perlu konsisten dengan UUID ERD. | Gunakan UUID representation yang konsisten di seluruh API. |
| `stationId`, `lockerId`, `cardId` | Contoh lama memakai string non-UUID; ERD memakai UUID. | Selaraskan identifier format. |
| `durationSeconds` | Session duration pada ERD adalah durasi rental sejak `rental_started_at`, bukan seluruh durasi sejak Tap In. | Definisi harus mengikuti Session Service. |
| `totalEnergyWh` | Harus merupakan delta final-initial yang valid, bukan accumulated final reading. | Kontrak harus menyebut semantic delta energy. |
| `totalCostRp` | Contoh lama decimal Rupiah. | Ganti ke integer Rupiah. |
| `estimatedPlnCostRp` | Contoh lama decimal Rupiah. | Ganti ke integer Rupiah. |
| `completedAt` | ISO 8601 UTC. | Pertahankan. |
| `idempotencyKey` | Tidak tercantum pada payload INT-ANL-01 lama. | Perlu ditentukan apakah `sessionId` menjadi idempotency identity atau ditambah key; tidak boleh diubah sepihak. |
| `uniqueUsersCount` | Input menyertakan `cardId`, tetapi definisi unique user belum ditetapkan. | Tentukan apakah user dihitung distinct card ID atau identifier lain. |

**Valid source requirement:** analytics hanya menerima completed-session facts setelah payment sukses dan Session Service menandai `COMPLETED`. `CANCELLED_TIMEOUT` dan `FORCE_CLOSED_ADMIN` dengan biaya dibebaskan tidak dihitung sebagai transaksi revenue.

## 7.2 Revenue

Baseline:
- Revenue berasal dari completed charge payment.
- TOPUP tidak tersedia dan bukan revenue.
- Failed payment, insufficient balance, timeout, dan force-close bukan revenue.
- Payment SUCCESS + lock failure tetap merupakan completed paid session dan tetap masuk revenue; lock failure ditangani secara operasional, bukan refund otomatis.
- Nilai revenue disimpan sebagai integer Rupiah.

**PENDING:** INT-ANL-01 mengirim `totalCostRp`, bukan `wallet_transaction_id`/payment transaction reference. Validasi sumber `totalCostRp` terhadap hasil Card payment harus menjadi tanggung jawab Core/orchestrator sebelum ingest. Analytics tidak melakukan cross-table verification terhadap wallet ledger.

## 7.3 Energy

- Analytics menggunakan `totalEnergyWh` dari completed session yang telah tervalidasi.
- `totalEnergyKwh` = total energy Wh dibagi 1000 untuk agregasi periode.
- `hourly_traffic_stats.energy_consumed_wh` dan `locker_utilization_stats.total_energy_wh` merupakan metrik agregat dari energi sesi yang diatribusikan ke periode/locker yang sesuai.
- Jangan menjumlahkan `device_telemetries.energy_wh` karena field itu accumulated meter reading.
- Missing/invalid baseline/final meter tidak boleh dikonversi menjadi konsumsi nol yang dianggap valid. Aturan apakah sesi tersebut dikirim ke Analytics dengan energy null/omitted atau ingestion ditunda masih PENDING karena INT-ANL-01 saat ini menyatakan `totalEnergyWh` wajib secara contoh, sedangkan ERD Session mengizinkan `total_energy_wh` NULL ketika meter belum valid.

## 7.4 PLN Cost dan Gross Margin

ERD menyediakan:
- `total_revenue_rp`
- `total_pln_cost_rp`
- `gross_margin_rp`

Hubungan yang dicantumkan pada ERD:
```text
gross_margin_rp = total_revenue_rp - total_pln_cost_rp
```

INT-ANL-01 saat ini mengirim `estimatedPlnCostRp` sebagai nilai sesi. Analytics mengagregasikan nilai tersebut ke period total setelah field dan sumbernya divalidasi.

API-ANL-02 contoh lama juga mengembalikan `grossMarginPercentage`. ERD tidak menyimpan kolom ini. Formula percentage belum didefinisikan secara eksplisit di baseline, sehingga:
- `grossMarginPercentage` tidak boleh diperlakukan sebagai persistent field.
- Jika API tetap memerlukan field tersebut, formula dan perilaku ketika revenue nol perlu disetujui.
- API Schema harus direkonsiliasi sebelum implementasi final.

## 7.5 Duration dan Average Cost

ERD menyediakan:
- `avg_duration_seconds`
- `avg_cost_per_session_rp`

Agregasi diharapkan memakai completed paid sessions yang memenuhi kriteria period. Sumber duration berasal dari rental duration pada Session Service, bukan waktu sejak Tap In sebelum pintu ditutup.

Formula rata-rata cost yang masuk akal adalah total revenue dibagi jumlah transaksi completed paid, tetapi formula pembagian dan rounding mode belum tercantum eksplisit. Tandai sebagai `PENDING` sampai disetujui.

## 7.6 Unique Users

`station_period_summaries.unique_users_count` menyimpan jumlah pengguna unik dalam periode. INT-ANL-01 membawa `cardId`, tetapi baseline belum menyatakan secara eksplisit apakah satu user identik dengan satu kartu, apakah pengguna dapat memiliki lebih dari satu kartu, atau apakah kartu diganti.

Jangan menganggap `COUNT(DISTINCT card_id)` otomatis sama dengan jumlah user. Definisi unique user adalah `PENDING` dan dapat memerlukan identitas lain atau penjelasan bahwa istilah "user" dalam analytics berarti unique card.

## 7.7 Period Definitions

ERD mendukung:
- `DAILY`
- `WEEKLY`
- `MONTHLY`

Timezone:
- Prototype station timezone `Asia/Jakarta`.
- `period_start_date`, `date`, dan `hour_of_day` dihitung menggunakan timezone station.
- Timestamp event dari Core tetap UTC.
- Convert UTC → station timezone sebelum menentukan bucket date/hour.
- Minggu dimulai pada hari apa (Senin/Minggu) belum dinyatakan pada API/ERD; rekomendasi ISO week Monday perlu persetujuan.
- Calendar month berarti periode per bulan kalender station; detail akhir bulan mengikuti kalender lokal.

# 8. Functional Requirements

| Requirement ID | Requirement | Priority | Acceptance criteria |
|---|---|---|---|
| FR-ANL-01 | Completed-session ingestion | MUST | INT-ANL-01 menerima completed-session facts dari Core setelah payment sukses dan session COMPLETED. |
| FR-ANL-02 | Ingestion validation | MUST | Validasi identifier, duration, energy, money integer, completedAt, dan field required sesuai contract. |
| FR-ANL-03 | Idempotent aggregation | MUST | Duplicate session ingestion tidak menambah transaksi/revenue/energy/utilization dua kali; mekanisme persistence masih contract/ERD blocker. |
| FR-ANL-04 | Realtime overview | MUST | API-ANL-01 menampilkan active sessions, occupancy, OOS, today's revenue, today's energy untuk filter station. |
| FR-ANL-05 | Period summary | MUST | API-ANL-02 mendukung DAILY/WEEKLY/MONTHLY dan mengembalikan revenue, energy, PLN cost, margin, averages. |
| FR-ANL-06 | Trends | MUST | API-ANL-03 mengembalikan daily revenue/energy trends dan peak-hour distribution. |
| FR-ANL-07 | Locker utilization | MUST | API-ANL-04 mengembalikan occupancy time, utilization percentage, session count, energy per locker/day. |
| FR-ANL-08 | Correct revenue source | MUST | Hanya charge payment sukses untuk completed paid session yang masuk revenue. |
| FR-ANL-09 | Energy aggregation | MUST | Menggunakan valid completed-session energy delta; accumulated telemetry tidak dijumlahkan. |
| FR-ANL-10 | Timezone grouping | MUST | Period/day/hour bucketing menggunakan timezone station; prototype `Asia/Jakarta`. |
| FR-ANL-11 | Dashboard data freshness | MUST | API menunjukkan waktu response/aggregation update; latency/freshness target numerik PENDING. |
| FR-ANL-12 | No cross-service DB access | MUST | External source data diperoleh melalui API/event; tidak query tabel domain lain. |
| FR-ANL-13 | Historical query | MUST | API mendukung parameter periode/tanggal/station sesuai API Schema. |
| FR-ANL-14 | Data correction/rebuild | SHOULD | Proses koreksi/rebuild summary harus dapat dilakukan secara terkontrol setelah mekanisme audit/authorization diputuskan; tidak ada public write API. |
| FR-ANL-15 | Out-of-scope protection | MUST | Tidak menghitung TOPUP, refund otomatis, FULL_BATTERY, NO_LOAD, overtime atau max daily fee. |

# 9. Public API Contract

Seluruh public endpoint:
- Base path `/api/v1`.
- Role `OWNER`, `OPERATOR`.
- Success envelope `success`, `code`, `message`, `data`, `timestamp`.
- Error envelope `success`, `code`, `message`, `errors`, `timestamp`.
- Timestamp backend ISO 8601 UTC.
- Rupiah integer, bukan decimal.

## 9.1 API-ANL-01 — Realtime Overview

| Atribut | Nilai |
|---|---|
| Method | `GET` |
| Path | `/api/v1/analytics/realtime-overview` |
| Access | OWNER, OPERATOR |
| Requirement | FR-DSH-01 |
| Tujuan | Ringkasan near real-time: active sessions, occupied/available/OOS lockers, today's revenue dan kWh. |

Query:
- `stationId`
- Contoh `all` untuk seluruh station.

Response data dari API Schema:
- `activeSessionsCount`
- `occupiedLockersCount`
- `availableLockersCount`
- `outOfServiceLockersCount`
- `todayRevenueRp`
- `todayEnergyKwh`

Error:
- `ERR_STATION_NOT_FOUND` jika filter station tidak valid.

### Data source and boundary

| Response field | Source domain | Status |
|---|---|---|
| `activeSessionsCount` | Session Service | Internal read contract untuk jumlah session ACTIVE belum didefinisikan. |
| `occupiedLockersCount` | Session Service operational state | API-SES-04 tersedia sebagai public API; internal aggregation/read contract perlu ditetapkan. |
| `availableLockersCount` | Session operational state + Registry active/OOS state | Definisi kombinasi availability/administrative status harus sinkron. |
| `outOfServiceLockersCount` | Device Registry Service | Registry contract untuk list/count by station belum dinyatakan untuk Analytics. |
| `todayRevenueRp` | Aggregated completed charge payments | Dapat diambil dari period summary DAILY setelah ingestion berjalan. |
| `todayEnergyKwh` | Aggregated valid completed-session energy | Sumber dari accepted completed-session events; tidak menggunakan periodic accumulated telemetry sum. |

API-ANL-01 disebut near real-time. Jika field revenue/energy berasal dari period summary, sedangkan active/locker state dari service lain, definisi dan timestamp freshness masing-masing source perlu diputuskan. Jangan mengklaim satu atomic snapshot jika datanya berasal dari beberapa service.

## 9.2 API-ANL-02 — Period Summary

| Atribut | Nilai |
|---|---|
| Method | `GET` |
| Path | `/api/v1/analytics/period-summary` |
| Access | OWNER, OPERATOR |
| Requirement | FR-DSH-02, FR-DSH-08 |
| Tujuan | Ringkasan periode harian/mingguan/bulanan dan estimasi margin biaya PLN. |

Query:
- `stationId`
- `periodType`: `DAILY`, `WEEKLY`, `MONTHLY`
- `startDate`

Response data dari API Schema:
- `periodType`
- `periodStartDate`
- `uniqueUsersCount`
- `totalTransactions`
- `totalRevenueRp`
- `totalEnergyKwh`
- `estimatedPlnCostRp`
- `grossMarginRp`
- `grossMarginPercentage`
- `avgDurationSeconds`
- `avgCostPerSessionRp`

Error:
- `ERR_INVALID_PERIOD_TYPE` untuk period type di luar DAILY/WEEKLY/MONTHLY.

### API/ERD Reconciliation

| Field API | Tabel/kolom ERD | Catatan |
|---|---|---|
| `periodType` | `station_period_summaries.period_type` | Direct mapping. |
| `periodStartDate` | `period_start_date` | Date lokal station. |
| `uniqueUsersCount` | `unique_users_count` | Semantic user/card PENDING. |
| `totalTransactions` | `total_transactions` | Hanya completed paid session. |
| `totalRevenueRp` | `total_revenue_rp` | Integer Rupiah; API example lama decimal. |
| `totalEnergyKwh` | `total_energy_kwh` | Numeric(14,4). |
| `estimatedPlnCostRp` | `total_pln_cost_rp` | Integer Rupiah. |
| `grossMarginRp` | `gross_margin_rp` | Revenue minus PLN cost. |
| `grossMarginPercentage` | Tidak ada kolom | Derived response field; formula/zero revenue behavior PENDING. |
| `avgDurationSeconds` | `avg_duration_seconds` | Rental duration definition. |
| `avgCostPerSessionRp` | `avg_cost_per_session_rp` | Formula and rounding mode PENDING. |

Query behavior:
- `startDate` menunjuk awal periode pada timezone station.
- Untuk `DAILY`, tanggal kalender lokal.
- Untuk `WEEKLY`, tanggal harus dipetakan ke week start yang disepakati.
- Untuk `MONTHLY`, gunakan bulan kalender lokal yang mencakup startDate.
- Jika summary belum ada, semantics response (zero-filled vs not found) belum ditentukan dalam API Schema; tandai `PENDING`.

## 9.3 API-ANL-03 — Trends

| Atribut | Nilai |
|---|---|
| Method | `GET` |
| Path | `/api/v1/analytics/trends` |
| Access | OWNER, OPERATOR |
| Requirement | FR-DSH-03 |
| Tujuan | Grafik tren revenue, konsumsi energi, dan peak-hour distribution. |

Query:
- `stationId`
- `startDate`
- `endDate`

Response data:
- `dailyTrends[]`
  - `date`
  - `revenueRp`
  - `energyKwh`
- `peakHoursDistribution[]`
  - `hourOfDayWib`
  - `activeSessionsCount`
  - `energyConsumedWh`

Error:
- `ERR_INVALID_DATE_FORMAT` jika startDate/endDate bukan `YYYY-MM-DD`.
- Validasi `startDate <= endDate` direkomendasikan berdasarkan API semantics; error code khusus jika belum ada tidak boleh dikarang.

### Data source

- Daily revenue/energy trends berasal dari `station_period_summaries` dengan `period_type=DAILY`.
- Peak hour distribution berasal dari `hourly_traffic_stats`.
- `hourOfDayWib` adalah contoh nama lama; backend standard sebaiknya menggunakan nilai jam station dan timestamp UTC untuk event. API field naming perlu direkonsiliasi.
- Semantik `active_sessions_count` pada hourly table belum ditentukan: jumlah sesi yang mulai pada jam tersebut, jumlah sesi aktif pada snapshot jam tersebut, atau jumlah sesi yang overlap. Ini PENDING.
- Semantik alokasi energi ke jam juga PENDING. Jangan mengalokasikan seluruh energy session ke hour Tap Out tanpa approval, karena itu dapat mendistorsi peak-hour energy usage.

## 9.4 API-ANL-04 — Utilization

| Atribut | Nilai |
|---|---|
| Method | `GET` |
| Path | `/api/v1/analytics/utilization` |
| Access | OWNER, OPERATOR |
| Requirement | FR-DSH-04 |
| Tujuan | Data persentase utilisasi setiap locker dan station. |

Query:
- `stationId`
- `date`

Response data:
- `lockerId`
- `lockerLabel`
- `totalOccupiedSeconds`
- `utilizationPercentage`
- `sessionCount`
- `totalEnergyWh`

Error:
- `ERR_STATION_NOT_FOUND` jika station tidak ditemukan.

### Data source and calculation

- Persisted fields berasal dari `locker_utilization_stats`.
- `lockerLabel` bukan kolom dalam tabel analytics; label harus didapat dari Registry API/contract.
- `totalOccupiedSeconds` harus berasal dari occupancy/session intervals yang benar, bukan semata elapsed time Tap In sampai Tap Out jika rental dimulai hanya saat first door close.
- `sessionCount` mengikuti definisi session yang dihitung dalam periode; apakah hanya completed paid sessions atau seluruh sesi yang memiliki occupied time perlu dikonfirmasi.
- `totalEnergyWh` menggunakan valid session energy delta yang diatribusikan ke locker/day.
- `utilizationPercentage` memerlukan denominator. Formula yang mungkin adalah occupied seconds dibagi 86.400 seconds (1 hari), tetapi apakah OOS time dikeluarkan dari available time belum ditetapkan. Formula, denominator, dan rounding precision wajib diputuskan sebelum dashboard menampilkan angka sebagai final.

# 10. Internal API Contract

## 10.1 INT-ANL-01 — Ingest Completed Session

| Atribut | Nilai |
|---|---|
| Method | `POST` |
| Path | `/internal/v1/analytics/ingest-completed-session` |
| Provider | Analytics Service |
| Caller | Core Service |
| Requirement | FR-DSH-01 sampai FR-DSH-08 |
| Tujuan | Mengirim hasil sesi selesai untuk memperbarui tabel agregasi analytics. |

Request field lama:
- `sessionId`
- `stationId`
- `lockerId`
- `cardId`
- `durationSeconds`
- `totalEnergyWh`
- `totalCostRp`
- `estimatedPlnCostRp`
- `completedAt`

Expected behavior:
1. Validasi payload dan bahwa caller merupakan Core Service yang berwenang.
2. Validasi field identifiers dan numeric values.
3. Convert `completedAt` UTC ke timezone station untuk period/day/hour buckets.
4. Tentukan DAILY, WEEKLY, MONTHLY summary bucket.
5. Update `station_period_summaries`.
6. Update `hourly_traffic_stats` berdasarkan definisi hour attribution yang telah disetujui.
7. Update `locker_utilization_stats` sesuai occupancy/session time attribution yang telah disetujui.
8. Persist aggregation changes secara atomik di database Analytics.
9. Return acknowledgment dan summary categories yang diperbarui.
10. Jika session yang sama dikirim ulang, kembalikan duplicate result tanpa mengubah totals.

Response lama:
```json
{
  "acknowledged": true,
  "updatedSummaries": [
    "DAILY",
    "WEEKLY",
    "MONTHLY",
    "HOURLY_TRAFFIC",
    "LOCKER_UTILIZATION"
  ]
}
```

Duplicate response lama:
```json
{
  "acknowledged": true,
  "isDuplicateIgnored": true,
  "message": "Data sesi ini sudah pernah masuk ke agregasi analitik."
}
```

API internal response tetap mengikuti bentuk yang ada; tidak dipaksa menggunakan public API envelope.

## 10.2 Idempotency Contract Gap — Blocking

Kontrak menyatakan duplicate ingestion diabaikan, namun:
- `INT-ANL-01` tidak memiliki `idempotencyKey` eksplisit.
- `sessionId` dapat menjadi candidate source identity, tetapi kontrak belum menetapkan hal itu sebagai idempotency key.
- Tiga tabel agregasi tidak memiliki field `last_processed_session_id`.
- Unique indexes saat ini hanya pada:
  - `(station_id, period_type, period_start_date)` di `station_period_summaries`.
  - `(station_id, date, hour_of_day)` di `hourly_traffic_stats`.
  - `(locker_id, date)` di `locker_utilization_stats`.
- Tidak ada analytics ingestion ledger dalam ERD v0.4.

Unique key summary hanya mencegah summary row ganda; tidak mencegah satu session ditambahkan dua kali ke total row yang sama.

**Kesimpulan:** idempotent exactly-once aggregation belum dapat dijamin dengan ERD saat ini. Sebelum implementasi menyatakan duplicate-safe:
1. Tetapkan sessionId sebagai business event identity atau sepakati idempotency key.
2. Tentukan tempat menyimpan processed identity secara durable.
3. Jika memerlukan tabel/kolom baru, revisi ERD dan approval dahulu.
4. Tambahkan test concurrent duplicate requests.
5. Jangan mengandalkan in-memory set/cache sebagai jaminan idempotency permanen.

Item ini berstatus `PENDING` dan memblokir klaim acceptance idempotent ingestion.

# 11. Data Model dan Persistence

## 11.1 Table `station_period_summaries`

| Field | Type | Nullability/default | Fungsi |
|---|---|---|---|
| `id` | UUID | PK | Summary row ID |
| `station_id` | UUID | NOT NULL | Logical reference Registry station |
| `period_type` | VARCHAR(15) | NOT NULL | DAILY, WEEKLY, MONTHLY |
| `period_start_date` | DATE | NOT NULL | Awal periode lokal |
| `unique_users_count` | INTEGER | NOT NULL, default 0 | Jumlah user unik; semantic PENDING |
| `total_transactions` | INTEGER | NOT NULL, default 0 | Completed paid transactions |
| `total_revenue_rp` | BIGINT | NOT NULL, default 0 | Revenue integer Rupiah |
| `total_energy_kwh` | NUMERIC(14,4) | NOT NULL, default 0 | Energi valid dalam kWh |
| `total_pln_cost_rp` | BIGINT | NOT NULL, default 0 | Estimasi biaya PLN integer Rupiah |
| `gross_margin_rp` | BIGINT | NOT NULL, default 0 | Revenue - PLN cost |
| `avg_duration_seconds` | INTEGER | NOT NULL, default 0 | Rata-rata rental duration |
| `avg_cost_per_session_rp` | BIGINT | NOT NULL, default 0 | Rata-rata biaya sesi; formula PENDING |
| `updated_at` | TIMESTAMPTZ | NOT NULL, default now | Update timestamp |

Unique index:
- `(station_id, period_type, period_start_date)` — `uq_station_period_summary`.

## 11.2 Table `hourly_traffic_stats`

| Field | Type | Nullability/default | Fungsi |
|---|---|---|---|
| `id` | UUID | PK | Hourly row ID |
| `station_id` | UUID | NOT NULL | Logical reference Registry station |
| `date` | DATE | NOT NULL | Local station date |
| `hour_of_day` | INTEGER | NOT NULL | Local hour 0–23 |
| `active_sessions_count` | INTEGER | NOT NULL, default 0 | Activity count; exact semantics PENDING |
| `energy_consumed_wh` | NUMERIC(14,2) | NOT NULL, default 0 | Energy attributed to this hour |
| `revenue_rp` | BIGINT | NOT NULL, default 0 | Revenue attributed to this hour |

Unique index:
- `(station_id, date, hour_of_day)` — `uq_hourly_traffic_station_date_hour`.

## 11.3 Table `locker_utilization_stats`

| Field | Type | Nullability/default | Fungsi |
|---|---|---|---|
| `id` | UUID | PK | Utilization row ID |
| `station_id` | UUID | NOT NULL | Logical reference Registry station |
| `locker_id` | UUID | NOT NULL | Logical reference Registry locker |
| `date` | DATE | NOT NULL | Local station date |
| `total_occupied_seconds` | INTEGER | NOT NULL, default 0 | Total occupied duration in date |
| `utilization_percentage` | NUMERIC(5,2) | NOT NULL, default 0 | Occupancy percentage; denominator PENDING |
| `session_count` | INTEGER | NOT NULL, default 0 | Count of sessions attributed to locker/day |
| `total_energy_wh` | NUMERIC(14,2) | NOT NULL, default 0 | Valid energy attributed to locker/day |

Unique index:
- `(locker_id, date)` — `uq_locker_utilization_locker_date`.

## 11.4 Indexing and Constraints

Pertahankan seluruh unique indexes dari ERD v0.4.

Constraints yang perlu tersedia pada manual SQL bila belum terdapat pada ERD:
- `hour_of_day` antara 0 dan 23.
- `unique_users_count >= 0`.
- `total_transactions >= 0`.
- `total_revenue_rp >= 0`.
- `total_energy_kwh >= 0`.
- `total_pln_cost_rp >= 0`.
- `total_occupied_seconds >= 0`.
- `session_count >= 0`.
- `utilization_percentage` berada pada rentang valid 0–100.
- Monetary fields tetap integer Rupiah.

Penambahan SQL CHECK constraints perlu direview terhadap data dan schema actual sebelum eksekusi manual.

## 11.5 Manual SQL Migration

- Script disimpan pada `src/main/resources/db/manual/`.
- Nama script berurutan, contoh `001__create_analytics_summary_tables.sql`.
- Sertakan tujuan, pre-check, forward SQL, post-check/validation, rollback/recovery note.
- Perubahan melalui Pull Request dan review.
- Karena CAZKA memakai satu database `cazka`, eksekusi migration dikoordinasikan dengan service owner lain.
- Personel berwenang mengeksekusi script secara manual.
- Catat eksekusi pada `MANUAL_MIGRATION_LOG.md`: waktu UTC, database, script, commit/version, operator, reviewer, result, validation evidence.
- Jangan edit script yang sudah dijalankan pada database bersama; buat script koreksi baru.
- `spring.jpa.hibernate.ddl-auto: validate`.
- Flyway, Liquibase, dan schema auto-migration tidak digunakan.

# 12. Aggregation Design dan Data Semantics

## 12.1 Station Period Aggregation

Setiap accepted completed paid session harus memperbarui summary yang sesuai:
- Station dari session event.
- Period type DAILY/WEEKLY/MONTHLY.
- Period start date dalam timezone station.
- Transaction count.
- Revenue.
- Energy.
- PLN cost.
- Gross margin.
- Average duration.
- Average cost/session.
- Unique users count setelah definisi ditetapkan.

Semua update summary harus atomik agar field-field dalam satu summary row tidak berbeda karena partial write.

## 12.2 Daily Period

- `period_type = DAILY`.
- `period_start_date` adalah local calendar date berdasarkan timezone station.
- Untuk prototype: `Asia/Jakarta`.
- Revenue/energy/cost hanya mengambil event yang valid dan sudah di-accept.
- Event UTC di dekat midnight dapat masuk ke local date berbeda; konversi harus dilakukan sebelum grouping.

## 12.3 Weekly Period

- `period_type = WEEKLY`.
- `period_start_date` menyimpan tanggal awal minggu lokal.
- Definisi hari pertama minggu belum ditentukan dalam API/ERD.
- Rekomendasi ISO week (Monday start) perlu disetujui sebelum implementasi final.
- Jangan mencampurkan timezone UTC dan local week boundaries.

## 12.4 Monthly Period

- `period_type = MONTHLY`.
- `period_start_date` menyimpan hari pertama bulan lokal.
- Period boundaries menggunakan calendar month station.
- Periode tidak dihitung sebagai 30 hari berjalan.

## 12.5 Hourly Traffic Aggregation

`hourly_traffic_stats` menyediakan:
- Station/date/hour.
- Active sessions count.
- Energy consumed Wh.
- Revenue Rp.

Belum ada source event contract yang cukup untuk mendefinisikan:
- Apakah `active_sessions_count` berarti jumlah sesi yang dimulai pada jam itu.
- Apakah berarti jumlah sesi concurrent pada waktu tertentu.
- Apakah berarti seluruh sesi yang overlap dengan jam itu.
- Cara membagi energy dan revenue dari sesi yang melintasi lebih dari satu jam.

Karena itu, hour attribution algorithm ditandai `PENDING`. Jangan secara otomatis mengatribusikan seluruh revenue/energy ke hour Tap Out tanpa persetujuan.

## 12.6 Locker Utilization Aggregation

`locker_utilization_stats` menyediakan:
- `total_occupied_seconds`
- `utilization_percentage`
- `session_count`
- `total_energy_wh`

Waktu occupied harus mengikuti session/occupancy facts:
- Rental dimulai ketika pintu pertama kali berhasil ditutup.
- Rental tetap berjalan ketika pintu dibuka ulang selama sesi aktif.
- Sesi berhenti sesuai Tap Out sukses, timeout, atau force close.
- Payment success + lock failure membuat session COMPLETED, tetapi locker tetap OCCUPIED sampai barang diambil; durasi rental dan occupancy fisik tidak selalu memiliki akhir yang sama.
- Karena itu, rental duration dan physical occupied duration tidak boleh dianggap identik tanpa aturan yang eksplisit.

Denominator utilization percentage belum ditetapkan. Pilihan yang perlu disepakati:
1. Total detik kalender dalam satu hari (86.400 untuk normal day di timezone prototype).
2. Serviceable seconds, mengecualikan interval locker `OUT_OF_SERVICE`.
3. Definisi operasional lain yang ditentukan Owner.

Jangan menetapkan salah satu pilihan sebagai final sebelum disetujui.

## 12.7 Rebuild/Correction

Summary rows dapat perlu diperbaiki ketika source data dikoreksi atau event terlambat diterima.

- Tidak ada public write API untuk mengubah summary.
- Tidak ada rebuild endpoint dalam API Schema.
- Cara rebuild/recalculate, approval actor, audit evidence, dan operasi manual belum disepakati.
- Jangan melakukan full table reset atau truncate summary untuk koreksi kecil tanpa runbook dan approval.
- Rebuild procedure tetap `PENDING`.

# 13. Engineering Implementation Convention

## 13.1 Package/Folder Structure

Recommended structure:

```text
analytics-service/
├── src/
│   ├── main/
│   │   ├── java/com/cazka/analytics/
│   │   │   ├── AnalyticsServiceApplication.java
│   │   │   ├── config/
│   │   │   ├── common/
│   │   │   │   ├── error/
│   │   │   │   ├── response/
│   │   │   │   ├── logging/
│   │   │   │   ├── time/
│   │   │   │   └── money/
│   │   │   ├── overview/
│   │   │   │   ├── api/
│   │   │   │   ├── application/
│   │   │   │   ├── domain/
│   │   │   │   └── infrastructure/
│   │   │   ├── periodsummary/
│   │   │   │   ├── api/
│   │   │   │   ├── application/
│   │   │   │   ├── domain/
│   │   │   │   └── infrastructure/
│   │   │   ├── trends/
│   │   │   │   ├── api/
│   │   │   │   ├── application/
│   │   │   │   ├── domain/
│   │   │   │   └── infrastructure/
│   │   │   ├── utilization/
│   │   │   │   ├── api/
│   │   │   │   ├── application/
│   │   │   │   ├── domain/
│   │   │   │   └── infrastructure/
│   │   │   ├── ingestion/
│   │   │   │   ├── api/
│   │   │   │   ├── application/
│   │   │   │   ├── domain/
│   │   │   │   └── infrastructure/
│   │   │   └── integration/
│   │   │       ├── registry/
│   │   │       ├── session/
│   │   │       └── core/
│   │   └── resources/
│   │       ├── application.yml
│   │       ├── logback-spring.xml
│   │       └── db/manual/
│   └── test/
│       └── java/com/cazka/analytics/
│           ├── overview/
│           ├── periodsummary/
│           ├── trends/
│           ├── utilization/
│           ├── ingestion/
│           └── integration/
├── pom.xml
├── mvnw
├── mvnw.cmd
└── README.md
```

## 13.2 Package Responsibilities

| Package | Tanggung jawab | Batas |
|---|---|---|
| `overview` | Realtime overview API dan read use case. | Tidak query domain tables lintas service. |
| `periodsummary` | Period summary query dan representation. | Tidak menghitung ulang tagihan pelanggan. |
| `trends` | Daily trends dan peak-hour distribution. | Tidak membaca raw telemetry table. |
| `utilization` | Locker utilization query. | Tidak mengelola Registry locker status. |
| `ingestion` | INT-ANL-01, validation, idempotency gate, aggregation command. | Tidak menentukan payment success sendiri; trusts authorized Core request and validates payload. |
| `integration.registry` | Station/locker labels, timezone, station existence. | Tidak query Registry tables. |
| `integration.session` | Read/validation contract if approved. | Contract not final; no direct DB access. |
| `integration.core` | Internal request identity/correlation boundary where needed. | Tidak membuat tap/session orchestration logic. |
| `common.time` | Timezone conversion and period boundaries. | Tidak hard-code UTC date buckets. |
| `common.money` | Integer Rupiah mapping/validation. | Tidak menggunakan float/double. |

## 13.3 Class/Module Responsibilities

| Class/module | Tanggung jawab | Boleh bergantung pada | Tidak boleh dilakukan |
|---|---|---|---|
| `RealtimeOverviewController` | API-ANL-01 binding/response. | Overview query use case. | Direct repository query. |
| `PeriodSummaryController` | API-ANL-02. | Period summary use case. | Update summary. |
| `TrendsController` | API-ANL-03. | Trends query use case. | Read Telemetry DB. |
| `UtilizationController` | API-ANL-04. | Utilization query use case, Registry adapter. | Query Registry table. |
| `CompletedSessionIngestionController` | INT-ANL-01 binding and internal authorization. | Ingestion use case. | Aggregation logic inside controller. |
| `IngestCompletedSessionUseCase` | Validate event, determine period buckets, orchestrate aggregation. | Domain policies, repository ports. | Payment verification via Card DB. |
| `CompletedSessionValidator` | Validate required fields, ranges, session status assertion metadata. | DTO/domain model. | Query Session tables. |
| `AggregationPeriodResolver` | Resolve DAILY/WEEKLY/MONTHLY and local date/hour from UTC completedAt + station timezone. | Time policy/Registry context. | Assume UTC is station local time. |
| `StationPeriodAggregationPolicy` | Calculate updates for `station_period_summaries`. | Completed-session facts, current summary. | Include top-up/rejected payment. |
| `HourlyTrafficAggregationPolicy` | Calculate hourly updates once hour attribution is finalized. | Approved event/hour facts. | Guess semantics of active sessions/energy allocation. |
| `LockerUtilizationAggregationPolicy` | Calculate occupied duration and energy per locker/day once rules are finalized. | Approved occupancy/session intervals. | Assume rental duration equals physical occupancy without rule. |
| `IdempotencyGate` | Prevent duplicate session aggregation. | Approved persistence mechanism. | Claim DB-backed idempotency before schema mechanism exists. |
| `AnalyticsSummaryRepositoryAdapter` | Persistence for three analytics tables. | JPA. | Query external domain tables. |
| `RegistryMetadataClient` | Resolve station timezone and locker label. | Registry API contract. | Direct query Registry tables. |
| `MoneyMapper` | Convert API money fields to integer Rupiah. | DTO/domain. | Round fractional currency silently. |

## 13.4 Design Patterns

| Pattern | Penerapan | Alasan/batas |
|---|---|---|
| Repository | Summary table persistence ports/adapters. | Isolate persistence. |
| Adapter | Registry metadata client and internal Core ingestion boundary. | Isolate external services/contracts. |
| Strategy/Policy | Period aggregation policy per summary category. | Use only if each aggregation formula differs materially. |
| Mapper | API DTO ↔ domain value ↔ JPA entity. | Prevent exposing persistence entities. |
| Dependency Injection | Constructor injection. | Backend convention. |
| Unit of Work / Transaction Script | Atomic updates to one ingestion event's summaries. | Keep summary changes consistent. |

## 13.5 DTO, Domain Model, Entity, Mapper

- Semua Java request/response DTO menggunakan class biasa, bukan `record`.
- API DTO terpisah dari JPA entities.
- Aggregation domain model menyatakan metric units eksplisit.
- Money values menggunakan `long`/`Long` atau `BigInteger` sesuai batas; gunakan integer Rupiah.
- Energy values menggunakan `BigDecimal` dengan unit yang jelas (`Wh`, `kWh`).
- Timestamp disimpan UTC; period bucket date/hour disimpan dalam local station timezone.
- Mapper tidak boleh melakukan hidden rounding atau conversion yang mengubah sumber data.

## 13.6 Transaction Boundary dan Concurrency

- INT-ANL-01 harus memperbarui seluruh summary rows yang relevan dalam satu transaksi lokal.
- Perhitungan bucket dilakukan sebelum membuka transaksi bila dapat dilakukan tanpa membahayakan consistency.
- Unique constraints mengamankan satu summary row per station/period/date, satu hourly row per station/date/hour, satu utilization row per locker/date.
- Upsert/increment operation harus menghindari lost update pada concurrent completed sessions.
- Duplicate ingestion gate harus durable; mekanisme final masih PENDING karena ERD belum memiliki ingestion identity store.
- Tidak ada distributed transaction dengan Core/Session/Card.
- Jika Core retry karena timeout tanpa mengetahui commit outcome, Analytics harus mengembalikan prior result setelah dedup mechanism final tersedia.
- Jangan mengandalkan in-memory cache untuk idempotency setelah restart.
- Transactional Outbox di sisi Core adalah bagian dari upstream delivery reliability; Analytics tetap harus idempotent terhadap duplicate.

# 14. Security dan Privacy

1. Public API analytics hanya untuk OWNER dan OPERATOR.
2. INT-ANL-01 hanya boleh diakses Core Service identity yang berwenang.
3. Analytics Service tidak menerima raw RFID UID.
4. `cardId` dalam ingestion hanya digunakan sesuai definisi unique user setelah disepakati; jangan expose cardId pada public analytics response.
5. Jangan log token, password, AWS secret, private key, certificate private material, atau full ingestion payload.
6. Jangan mengambil AWS Secrets Manager secret secara langsung.
7. Datasource credentials diterima melalui Spring Cloud Config.
8. Database role Analytics hanya diberi privilege terhadap tabel yang dimiliki service setelah GRANT final ditetapkan.
9. Query API harus membatasi filter station sesuai authorization scope.
10. Tidak boleh mengekspos detail internal source event, sensitive user/card identifiers, atau audit data ke public dashboard.

# 15. Error Handling, Resilience, dan Recovery

| Kondisi | Expected handling |
|---|---|
| Invalid period type | Public API mengembalikan `ERR_INVALID_PERIOD_TYPE`. |
| Invalid date format | Public API mengembalikan `ERR_INVALID_DATE_FORMAT`. |
| Station tidak ditemukan | `ERR_STATION_NOT_FOUND` sesuai API Schema. |
| Duplicate completed-session ingest | Return duplicate-ignored result; durable detection mechanism PENDING. |
| Ingestion payload invalid | Reject internal request; no partial aggregation. |
| Database unavailable | Transaction rollback; caller receives failure and may retry with same event identity. |
| Concurrent summary update | Atomic upsert/locking prevents lost updates. |
| Registry metadata unavailable | Fail or degrade only according to approved source contract; do not create fake station/timezone. |
| Missing/invalid energy | Do not invent 0 as valid energy; intake behavior requires INT-ANL-01 nullable/omission reconciliation. |
| Missing estimated PLN cost | Reject or accept partial metrics only after contract decision; do not silently default to zero. |
| Core retry after timeout | Same session event must not be counted twice. |
| Period summary not found | API behavior zero-filled vs not-found is PENDING. |
| Cross-service dependency unavailable | Timeouts and retry only transient failure; don't use direct database fallback. |
| Partial aggregation failure | All three summary category updates included in the same local transaction if same event mutates them. |
| Wrong station timezone | Reject or delay aggregate until Registry metadata verified; do not default arbitrarily to UTC. |

Retry:
- Maksimum tiga percobaan awal, exponential backoff hanya untuk transient errors.
- Mutating ingestion retry wajib memakai identity yang sama.
- Jangan retry invalid payload, invalid period, authorization failure, atau station not found.
- Error response internal mempertahankan shape INT-ANL-01 yang telah disepakati.

# 16. Configuration dan Single Runtime Environment

Analytics Service menggunakan satu runtime environment `development`. Developer-local execution dan Testcontainers adalah cara development/testing, bukan environment deployment tambahan.

## 16.1 Spring YAML

Contoh:

```yaml
server:
  port: ${CAZKA_SERVER_PORT:8089}

spring:
  application:
    name: analytics-service
  threads:
    virtual:
      enabled: true
  datasource:
    url: jdbc:postgresql://${CAZKA_POSTGRES_HOST:localhost}:${CAZKA_POSTGRES_PORT:5432}/${CAZKA_POSTGRES_DATABASE:cazka}
    username: ${CAZKA_POSTGRES_USERNAME}
    password: ${CAZKA_POSTGRES_PASSWORD}
    hikari:
      maximum-pool-size: 15
      minimum-idle: 5
      connection-timeout: 2000
  jpa:
    open-in-view: false
    hibernate:
      ddl-auto: validate

cazka:
  analytics:
    default-timezone: ${CAZKA_ANALYTICS_DEFAULT_TIMEZONE:Asia/Jakarta}
```

Catatan:
- Station timezone authoritative berasal dari Registry station metadata.
- `default-timezone` adalah bootstrap/local fallback untuk prototype; jangan menggunakannya untuk mengabaikan timezone station.
- `CAZKA_POSTGRES_USERNAME` dan `CAZKA_POSTGRES_PASSWORD` adalah resolved secret properties dari Spring Cloud Config.
- Tidak ada direct AWS Secrets Manager access.
- `application.properties` tidak digunakan.

## 16.2 Configuration Ownership

| Property | Tujuan | Source |
|---|---|---|
| `CAZKA_SERVER_PORT` | Default port `8089` | YAML/Config Server |
| `spring.application.name` | `analytics-service` | YAML |
| `CAZKA_POSTGRES_HOST` | PostgreSQL host | Config Server YAML |
| `CAZKA_POSTGRES_PORT` | PostgreSQL port, default 5432 | Config Server YAML |
| `CAZKA_POSTGRES_DATABASE` | Single database `cazka` | Config Server YAML |
| `CAZKA_POSTGRES_USERNAME` | Analytics DB username | AWS Secrets Manager melalui Config Server |
| `CAZKA_POSTGRES_PASSWORD` | Analytics DB password | AWS Secrets Manager melalui Config Server |
| `CAZKA_ANALYTICS_DEFAULT_TIMEZONE` | Prototype fallback timezone | YAML/Config Server; `Asia/Jakarta` |
| HTTP connect/read timeout | Registry/internal client | Config Server YAML; nilai numerik pending |

# 17. Logging, Metrics, Tracing, dan Observability

Implementasi logging menggunakan Logback + SLF4J, structured JSON, `logback-spring.xml`, serta MDC.

## 17.1 Operation Logging Map

| Operation | Success | Rejection/failure | Safe context |
|---|---|---|---|
| `COMPLETED_SESSION_INGEST` | INFO | WARN invalid event, ERROR persistence/integration failure | requestId, sessionId, stationId, lockerId, completedAt, outcome |
| `AGGREGATION_UPDATE` | INFO/DEBUG | ERROR transaction failure | stationId, periodType, periodStartDate, summary categories |
| `DUPLICATE_SESSION_INGEST` | INFO | WARN if duplicate identity conflicts with different payload | sessionId, idempotency fingerprint, outcome |
| `REALTIME_OVERVIEW_QUERY` | DEBUG/INFO | WARN invalid station, ERROR dependency/query failure | requestId, station filter, source freshness, durationMs |
| `PERIOD_SUMMARY_QUERY` | DEBUG/INFO | WARN invalid period/date, ERROR DB failure | requestId, stationId, periodType, periodStartDate |
| `TRENDS_QUERY` | DEBUG/INFO | WARN invalid range, ERROR DB failure | requestId, stationId, date range |
| `UTILIZATION_QUERY` | DEBUG/INFO | WARN station missing, ERROR Registry/query failure | requestId, stationId, date |
| `SUMMARY_REBUILD` | Not active in API | N/A | PENDING; only after approved operational procedure |

Do not log card data as user labels or include the entire internal ingestion payload automatically.

## 17.2 Structured JSON Fields

Gunakan field standar:
- `timestamp`
- `level`
- `service`
- `environment`
- `logger`
- `message`
- `requestId`
- `traceId`
- `spanId`
- `operation`
- `durationMs`
- `outcome`
- `errorCode`
- `stationId`
- `lockerId`
- `sessionId`

Tidak semua field diperlukan pada setiap log.

## 17.3 Metrics

Micrometer metrics yang direkomendasikan:
- `cazka_analytics_completed_session_ingested_total`
- `cazka_analytics_completed_session_rejected_total`
- `cazka_analytics_duplicate_ingest_total`
- `cazka_analytics_aggregation_duration`
- `cazka_analytics_aggregation_failures_total`
- `cazka_analytics_station_summary_rows`
- `cazka_analytics_hourly_summary_rows`
- `cazka_analytics_utilization_summary_rows`
- `cazka_analytics_api_request_duration`
- `cazka_analytics_api_errors_total`
- `cazka_analytics_source_freshness_seconds` jika freshness source dapat diukur.

Hindari session/station/locker UUID sebagai metric labels ber-cardinality tinggi. Gunakan labels terbatas seperti operation, periodType, outcome, and errorCategory.

## 17.4 Tracing

- OpenTelemetry untuk HTTP API, internal ingestion, dan dependency calls.
- Propagate `X-Request-Id` dan W3C Trace Context.
- Span names stabil: `analytics.ingest-completed-session`, `analytics.aggregate-period`, `analytics.update-hourly`, `analytics.update-utilization`, `analytics.realtime-overview`, `analytics.period-summary`, `analytics.trends`, `analytics.utilization`.
- AWS observability backend: CloudWatch Logs, CloudWatch Metrics, AWS X-Ray/CloudWatch Transaction Search, CloudWatch Agent collector.
- Retention, alert thresholds, SLO, RTO, dan RPO mengikuti PENDING pada General PRD.

# 18. Non-Functional Requirements

| ID | Kategori | Requirement | Validasi |
|---|---|---|---|
| ANL-NFR-01 | Accuracy | Revenue hanya dari completed charge payment; no top-up. | Ingestion/aggregation tests. |
| ANL-NFR-02 | Idempotency | Repeated session event tidak menambah agregasi dua kali. | Concurrent duplicate tests after mechanism finalized. |
| ANL-NFR-03 | Financial integrity | Money values integer Rupiah; no float/double. | Unit/contract tests. |
| ANL-NFR-04 | Energy integrity | Energi dari validated session delta; no accumulated telemetry summation. | Reconciliation tests with Session/Telemetry. |
| ANL-NFR-05 | Time accuracy | Period/hour uses station timezone. | Midnight/week/month boundary tests. |
| ANL-NFR-06 | Authorization | Analytics APIs only OWNER/OPERATOR. | Security tests. |
| ANL-NFR-07 | Data ownership | No direct read/write of external domain tables. | Code/DB grant review. |
| ANL-NFR-08 | Consistency | One ingestion transaction updates relevant aggregates atomically. | DB transaction integration tests. |
| ANL-NFR-09 | Observability | Ingestion and query failures traceable across Core/API Gateway. | Logs/trace inspection. |
| ANL-NFR-10 | Performance | Summary query performance measured against actual data volumes. | Load tests; numeric target PENDING. |

Numeric latency, throughput, freshness SLA, data retention, and recovery objectives have not been fixed.

# 19. Testing Strategy dan Test Matrix

## 19.1 Unit Tests

Tools: JUnit 5 + Mockito.

Test classes/use cases:
- `IngestCompletedSessionUseCaseTest`
- `CompletedSessionValidatorTest`
- `AggregationPeriodResolverTest`
- `StationPeriodAggregationPolicyTest`
- `HourlyTrafficAggregationPolicyTest`
- `LockerUtilizationAggregationPolicyTest`
- `PeriodSummaryQueryUseCaseTest`
- `TrendsQueryUseCaseTest`
- `UtilizationQueryUseCaseTest`
- `MoneyMapperTest`
- `TimezoneConversionTest`

Cakupan:
- Valid/invalid completed session.
- DAILY/WEEKLY/MONTHLY period boundary.
- UTC → Asia/Jakarta date conversion.
- Revenue calculation source handling.
- PLN cost and gross margin.
- Integer currency mapping.
- Empty period behavior once decided.
- Duplicate event identity after design finalized.
- Energy attribution and invalid energy policy.

## 19.2 Integration Tests

Tools: Spring Boot Test + Testcontainers PostgreSQL 18.

Cakupan:
- Manual SQL schema for all three Analytics tables.
- Unique summary constraints.
- Atomic update of period/hourly/utilization summaries.
- Upsert under concurrent ingestion.
- Transaction rollback when one aggregation update fails.
- Query per station/date/period.
- Integer money persistence and NUMERIC energy persistence.
- Timezone bucket storage.
- Duplicate session behavior after dedup schema/design approval.
- Registry metadata adapter contract once available.

## 19.3 API Contract Tests

Berdasarkan API Schema:
- API-ANL-01: `stationId` filter, all stations, invalid station, OWNER/OPERATOR.
- API-ANL-02: DAILY/WEEKLY/MONTHLY, invalid period, date period selection, fields mapping.
- API-ANL-03: valid date range, invalid format, daily trend/hours output.
- API-ANL-04: station/date filter, locker label metadata, utilization values.
- INT-ANL-01: valid event, invalid data, duplicate ignored result, monetary integer values, authorized Core caller.

Contract tests harus mengikuti bentuk ID/method/path yang telah ditetapkan. Field schema conflicts menjadi blocked sampai API Schema direkonsiliasi.

## 19.4 Aggregation Test Scenarios

| Test ID | Scenario | Expected result |
|---|---|---|
| ANL-IT-01 | First valid completed paid session | Relevant station summaries increment once. |
| ANL-IT-02 | Same session sent twice | Duplicate ignored; all totals unchanged after first processing. |
| ANL-IT-03 | Two sessions same station/day | DAILY transaction/revenue/energy totals aggregate correctly. |
| ANL-IT-04 | Session completed near UTC/local midnight | Period bucket uses Asia/Jakarta local date. |
| ANL-IT-05 | Weekly boundary | Event assigned to approved week start rule; test blocked until rule finalized. |
| ANL-IT-06 | Month boundary | Event assigned to correct calendar month in station timezone. |
| ANL-IT-07 | Timeout session | Not counted as paid transaction/revenue. |
| ANL-IT-08 | FORCE_CLOSED_ADMIN | Not counted as revenue or normal paid transaction. |
| ANL-IT-09 | Payment SUCCESS but lock failure | Completed paid revenue remains included, per business rule. |
| ANL-IT-10 | Invalid/missing energy | No invented valid energy; behavior follows nullable source contract once finalized. |
| ANL-IT-11 | Invalid estimated PLN cost | No silent zero-cost assumption. |
| ANL-IT-12 | Concurrent completed-session ingestion | No lost increments and no duplicate counting after dedup design finalized. |
| ANL-IT-13 | API-ANL-02 gross margin | Revenue minus PLN cost equals gross margin. |
| ANL-IT-14 | API-ANL-03 trends | Daily trend rows and hourly rows map to expected station/time buckets. |
| ANL-IT-15 | API-ANL-04 utilization | Occupancy seconds/percentage match approved denominator and source interval semantics. |
| ANL-IT-16 | API authorization | Unauthorized role cannot read analytics. |
| ANL-IT-17 | Registry unavailable | API/ingestion does not fabricate station timezone/locker metadata. |
| ANL-IT-18 | DB restart after committed ingestion | Aggregates remain persisted; retries do not duplicate once durable idempotency is implemented. |

## 19.5 Test Data and Environment

- Hanya satu runtime environment `development`.
- Integration tests memakai disposable PostgreSQL 18 Testcontainers.
- Test fixtures meliputi station, locker, completed session, card, tariff, cost/energy values, dan timezone boundaries.
- Jangan menggunakan customer raw UID atau secret live.
- Test fixture identifiers harus valid UUID sesuai final API/ERD contract.
- Tidak ada minimum code coverage percentage yang ditetapkan.

# 20. Acceptance Criteria dan Definition of Done

Analytics Service memenuhi PRD bila:

1. Tiga tabel analytics tersedia sesuai ERD v0.4.
2. INT-ANL-01 menerima completed paid session dari Core sesuai contract final.
3. Revenue berasal dari completed charge payments saja.
4. TOPUP/timeout/force close/failed payments tidak menambah revenue.
5. Period summary DAILY/WEEKLY/MONTHLY berjalan sesuai timezone station.
6. API-ANL-01 menampilkan active sessions/locker state/revenue/energy dari source yang valid.
7. API-ANL-02 menampilkan period metrics dan PLN/gross margin.
8. API-ANL-03 menampilkan daily trends dan hourly distribution sesuai attribution rules yang disetujui.
9. API-ANL-04 menampilkan locker utilization sesuai formula denominator yang disetujui.
10. Money values integer Rupiah.
11. Energy memakai valid completed-session delta; raw accumulated meter telemetry tidak dijumlahkan.
12. Idempotency ingestion dibuktikan secara durable; jika ERD perlu berubah, revisi mendapat approval.
13. Tidak ada direct DB access ke tabel service lain.
14. Manual SQL migration direview dan dicatat.
15. YAML + Spring Cloud Config Client digunakan.
16. DTO Java memakai class biasa, bukan record.
17. Logback JSON, MDC, metrics, dan tracing diterapkan.
18. Unit, integration, contract, and aggregation tests lulus.
19. Pending data semantics dan service integration contracts yang menjadi blocker telah diputuskan sebelum hasil analytics dinyatakan final.

# 21. Risks, Assumptions, dan Constraints

| ID | Risiko/asumsi | Dampak | Mitigasi | Status |
|---|---|---|---|---|
| ANL-R01 | INT-ANL-01 duplicate-ignore behavior belum didukung durable idempotency table/key pada ERD. | Revenue/transaction/energy dapat double-count. | Finalisasi event identity dan persistence design; update ERD bila diperlukan. | BLOCKER/PENDING |
| ANL-R02 | INT-ANL-01 tidak menyebut status payment atau payment transaction reference. | Analytics harus percaya caller mengirim hanya completed paid sessions. | Core wajib memanggil setelah Card SUCCESS dan Session COMPLETED; contract assertions. | PENDING contract detail |
| ANL-R03 | UniqueUsersCount semantic belum jelas. | Dashboard angka user unik bisa salah. | Putuskan unique card vs unique person/user. | PENDING |
| ANL-R04 | Hourly active session semantics tidak jelas. | Peak hour chart tidak konsisten. | Tetapkan started/overlap/concurrent snapshot semantics. | PENDING |
| ANL-R05 | Revenue/energy attribution ke jam belum jelas. | Hourly trends bisa menyesatkan. | Tentukan event attribution atau interval distribution. | PENDING |
| ANL-R06 | Utilization denominator belum ditetapkan. | Percentage utilization bisa salah. | Putuskan calendar time vs serviceable time excl OOS. | PENDING |
| ANL-R07 | Utilization duration dan rental duration berbeda ketika door open/recovery/lock-failure. | Occupancy analytics tidak akurat. | Gunakan physical occupancy interval facts, bukan durationSeconds saja. | PENDING |
| ANL-R08 | API overview membutuhkan data live lintas Session/Registry. | Tidak ada atomic/canonical snapshot. | Tentukan read APIs/cache/freshness behavior. | PENDING |
| ANL-R09 | ERD summaries tidak menyimpan source records. | Rebuild/correction difficult. | Tentukan source replay/rebuild/audit approach tanpa asumsi. | PENDING |
| ANL-R10 | API Schema money samples menggunakan decimal Rupiah. | API/frontend numeric mismatch. | Reconcile ke integer Rupiah. | PENDING |

# 22. Pending Decisions

| ID | Decision needed | Why needed | Blocks |
|---|---|---|---|
| ANL-P01 | Durable idempotency identity/persistence for INT-ANL-01 | Prevent duplicate aggregation after retries/restarts. | Completed-session ingestion acceptance |
| ANL-P02 | API/ERD update if ingestion ledger required | Current ERD lacks per-session processed identity. | Exactly-once aggregation guarantee |
| ANL-P03 | `uniqueUsersCount` definition | User vs card semantics. | Period summary accuracy |
| ANL-P04 | Weekly period first day | Week boundaries. | WEEKLY summary |
| ANL-P05 | `active_sessions_count` hourly semantics | Count started, overlapping or concurrent snapshot. | Peak hour chart |
| ANL-P06 | Hourly energy/revenue attribution | Completed session may span multiple hours. | Hourly trends |
| ANL-P07 | Utilization denominator | Calendar seconds vs serviceable seconds excluding OOS. | Utilization percentage |
| ANL-P08 | Physical occupancy interval source contract | Rental duration not identical to occupancy in lock failure/open-door cases. | Locker utilization |
| ANL-P09 | Registry station/locker metadata read API | Station validation, timezone and lockerLabel. | API-ANL-01/04 |
| ANL-P10 | Session active/operational-state read contract | Realtime active and occupancy counts. | API-ANL-01 |
| ANL-P11 | Empty summary behavior | Zero-filled response vs not-found. | API-ANL-02/03/04 |
| ANL-P12 | grossMarginPercentage formula and zero revenue behavior | API field has no ERD column. | API-ANL-02 |
| ANL-P13 | Average cost/session formula and rounding | API/ERD field lacks explicit formula. | API-ANL-02 |
| ANL-P14 | Missing/invalid energy in INT-ANL-01 | Session schema permits NULL energy but ingest example includes numeric energy. | Partial metric ingestion |
| ANL-P15 | Estimated PLN cost source validation | Confirm Core/Billing passes value based on applicable tariff snapshot. | Margin accuracy |
| ANL-P16 | Data correction/rebuild and audit procedure | Summary corrections cannot be made with public API. | Operational support |
| ANL-P17 | Numeric API examples/UUID reconciliation | Existing contract examples use decimal money and string IDs. | API implementation |
| ANL-P18 | Database role/grants for Analytics | Least-privilege on shared DB. | DB security |

# 23. Reconciliation dan Change Impact

| Source artifact | Current issue | Required action | Affected component |
|---|---|---|---|
| API Schema `INT-ANL-01` | `totalCostRp` and `estimatedPlnCostRp` examples decimal. | Align to integer Rupiah. | Core, Analytics |
| API Schema `INT-ANL-01` | Duplicate-ignore stated but no durable event key/ledger in ERD. | Define event identity and persistence. | Core, Analytics, ERD |
| API Schema `INT-ANL-01` | IDs in example use non-UUID identifiers. | Reconcile with ERD UUID. | Core, Analytics, Registry, Session, Card |
| API Schema `INT-ANL-01` | No explicit payment SUCCESS/session COMPLETED assertion field. | Decide whether caller guarantee/documented precondition is sufficient or contract needs metadata. | Core, Card, Session, Analytics |
| API Schema `API-ANL-01..04` | Decimal money examples. | Use integer Rupiah. | Dashboard, Analytics |
| API Schema `API-ANL-02` | `grossMarginPercentage` exists only in API sample. | Define formula or remove field after approval. | Dashboard, Analytics |
| API Schema `API-ANL-03` | `hourOfDayWib` field name mixes timezone/presentation. | Align with station timezone/UTC convention. | Dashboard, Analytics |
| API Schema `API-ANL-04` | `lockerLabel` not owned by Analytics. | Add Registry metadata read contract or adjust response. | Registry, Dashboard, Analytics |
| ERD v0.4 | Three aggregate tables do not persist per-session dedup identity. | Review schema impact; don't edit until approved. | Analytics |
| ERD v0.4 | Utilization/traffic fields have no calculation semantics. | Document definitions and formulas. | Analytics, Dashboard |
| General PRD v1.1 | Revenue, energy and OOS semantics. | Keep as authoritative baseline; detailed analytics formulas pending. | Analytics |
| Core Service PRD v0.1 | Calls INT-ANL-01 after completed session. | Confirm delivery retry/idempotency contract. | Core, Analytics |
| Session Service PRD v0.1 | Owns session and rental/energy duration facts. | Provide approved duration/occupancy source. | Session, Analytics |
| Device Registry Service PRD v0.1 | Owns station/locker metadata/timezone. | Provide read contract for analytics queries. | Registry, Analytics |
| Integration Test PRD v0.1 | Needs duplicate ingest and revenue/energy aggregation tests. | Add cases for new idempotency/formula decisions. | Integration Test |

# 24. Glossary

| Istilah | Definisi |
|---|---|
| Completed session | Session yang telah berhasil diselesaikan setelah payment SUCCESS. |
| Revenue | Total charge payment sukses dari completed sessions. |
| PLN cost | Estimasi biaya listrik yang berkaitan dengan energi sesi. |
| Gross margin | Revenue dikurangi estimated PLN cost sesuai ERD. |
| Period summary | Agregasi station per DAILY/WEEKLY/MONTHLY. |
| Hourly traffic | Agregasi penggunaan/energi/revenue per station dan jam lokal. |
| Locker utilization | Occupancy duration/availability metric per locker dan tanggal. |
| Unique user | Pengguna unik dalam periode; definisi identity PENDING. |
| Idempotent ingest | Pemrosesan ulang event yang sama tidak mengubah agregasi setelah pemrosesan pertama. |
| Accumulated meter | Total kumulatif energi dari PZEM, bukan konsumsi interval. |

# 25. Review Notes

1. PRD ini memakai General & Engineering PRD v1.1, API Schema, ERD v0.4, Enum Catalog, dan PRD komponen terkait.
2. Analytics Service memiliki tiga tabel: `station_period_summaries`, `hourly_traffic_stats`, dan `locker_utilization_stats`.
3. Satu PostgreSQL database `cazka` digunakan seluruh service; table ownership tetap terpisah secara logis.
4. `INT-ANL-01` dipanggil Core Service untuk completed-session facts.
5. Revenue hanya berasal dari completed successful charge payments. TOPUP tidak ada.
6. Energi menggunakan valid session energy delta; tidak menjumlahkan accumulated telemetry periodik.
7. API-ANL-01..04 dipertahankan dari API Schema, dengan reconciliation money integer, UUID, timezone, dan aggregation semantics.
8. Idempotency persistence, unique user definition, hourly attribution, utilization denominator, dan realtime source contracts tetap PENDING.
9. Status dokumen adalah Draft for Review; beberapa pending decisions merupakan blocker untuk menyatakan semua analytics metrics final.

---

**Akhir dokumen — CAZKA Analytics Service PRD v0.1**
