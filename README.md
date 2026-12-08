# RideIQ – Smart Vehicle & Fuel Analytics System

**Tagline:** Smarter Rides. Better Mileage.

RideIQ is an original full-stack vehicle telemetry, fuel mileage analytics, expense forecasting, maintenance reminder, and receipt-scanning web application built with **Java 21**, **Spring Boot**, **Spring Security**, **Spring JDBC (`JdbcTemplate` / `PreparedStatement`)**, **Flyway**, **MySQL 8**, **HTML5**, **CSS3**, **Vanilla JavaScript**, and **Tesseract.js**.

---

## Core Capabilities

1. **Native Java Array Data Structures (`ArrayManager<T>`)** — Core entities (`Vehicle[]`, `Refuel[]`, `Distance[]`, `Mileage[]`, `IoTReading[]`) managed via native arrays with insertion, deletion, traversal, linear search, binary search, selection sort, insertion sort, min/max/average, duplicate detection, and `Arrays.copyOf()` resizing.
2. **IoT Telemetry (ESP32 + Sensors) & Simulation Mode** — Arduino ESP32 firmware (`iot/rideiq_esp32.ino`), `X-Device-Id`/`X-Device-Key` authentication, duplicate reading protection, 5s **IoT Live Monitoring** dashboard, and safe **Simulation Mode**.
3. **Array Operations Visualization Page** — Live user-scoped array slot inspector plus an interactive, animated sandbox for searching, sorting, inserting, deleting, and resizing arrays.
4. **User Registration & Secure Authentication** — BCrypt password hashing (`strength 12`), stateful HTTP session management, cookie-based CSRF protection (`X-XSRF-TOKEN`), and sliding-window login rate limiting (`429 Too Many Requests` after 5 failed attempts in 15 minutes).
2. **Vehicle Management** — Multi-vehicle garage (`MOTORCYCLE`, `SCOOTER`, `CAR`, `OTHER`) with Petrol, Diesel, and CNG support, search/filtering, and original unbranded geometric SVG vehicle silhouettes.
3. **Fuel Refill Management** — Paginated, sortable, date-filtered fuel logs with automatic cost computation and odometer ordering validation.
4. **Full-Tank & Partial-Refill Mileage Engine** — Exact full-tank-to-full-tank interval math that accumulates intermediate partial refills until the next full tank (`BASELINE`, `PARTIAL_ACCUMULATING`, `MEASURED`), keeping `km/L` and `km/kg` (CNG) strictly separate.
5. **Live Database Dashboard** — Real-time metrics, animated KPI counters, mileage gauge SVG, fuel tank level SVG, budget progress bar, monthly expense SVG bar chart, and mileage trend line chart (zero hardcoded stats).
6. **Fuel Expense Reports & Exports** — 9 report types (`fuel-history`, `monthly-expenses`, `yearly-expenses`, `mileage-performance`, `vehicle-comparison`, `maintenance-history`, `budget-analysis`, `trip-estimates`, `carbon-emissions`) with formula-injection-safe CSV download and clean `@media print` PDF export.
7. **Trip Cost Calculator** — One-way or round-trip fuel requirement, toll/parking totals, per-person cost split, cross-vehicle cost comparison, and saved history.
8. **Fuel Range Estimator** — Remaining range & safe usable distance above vehicle reserve buffer.
9. **Maintenance Reminders & Schedules** — Service records, upcoming/overdue detection, recurring day/km schedules, automated reminder scheduler, and animated completion states.
10. **Monthly Fuel Budget Tracker** — Overall fleet or per-vehicle budgets with utilization velocity, month-end projection, and `WARNING` / `EXCEEDED` alerts.
11. **Historical Fuel Price Comparison** — Station-by-station average/min/max price analysis and savings comparison strictly from your logged fuel records.
12. **Mileage Drop Detection** — Configurable moderate and significant drop thresholds comparing recent intervals against baseline performance.
13. **Vehicle Efficiency Score** — Composite 0–100 score across target adherence, consistency, and maintenance health.
14. **Statistical Fuel Expense Prediction** — Weighted monthly forecasting with confidence range and active budget comparison.
15. **Rule-Based Vehicle Assistant** — Deterministic user-scoped Q&A across mileage, expenses, maintenance, budgets, station prices, and emissions.
16. **Receipt OCR Scanner (Tesseract.js)** — Client-side optical text recognition with laser sweep animation, server image magic-byte validation, SHA-256 duplicate detection, and refill prefill.
17. **Estimated Carbon Emissions** — Documented DEFRA/IPCC direct combustion factors (`2.31 kg CO₂/L` Petrol, `2.68 kg CO₂/L` Diesel, `2.75 kg CO₂/kg` CNG).
18. **Notification Centre** — Deduplicated, user-scoped alerts with read/unread state management.
19. **User Profile & Preferences** — Profile editing, password change, permanent account deletion, live accent color (`BLUE` / `RED`), neon ambient toggle, and reduced-motion preference.

---

## Prerequisites & Environment Setup (Windows)

- **Java:** JDK 17 or 21+ (compiled with `--release 21`)
- **Maven:** Included via Maven Wrapper (`.\mvnw.cmd`)
- **MySQL:** MySQL Server 8.0 running on port `3306`
- **Port:** `8080` available

### 1. Database Setup
RideIQ automatically runs Flyway migrations (`V1__init_schema.sql` and `V2__seed_emission_factors.sql`) on startup and supports `createDatabaseIfNotExist=true`. You can also inspect or pre-create the database using [`database.sql`](database.sql).

### 2. Configure Database Credentials
Copy [`.env.example`](.env.example) to `.env` (git-ignored) and set your MySQL 8 credentials:

```env
DB_URL=jdbc:mysql://127.0.0.1:3306/vehicle_mileage_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Kolkata&createDatabaseIfNotExist=true
DB_USERNAME=your_mysql_username
DB_PASSWORD=your_mysql_password
SERVER_PORT=8080
```

`RideIqApplication` automatically loads `.env` values when they are not already set in your Windows/PowerShell environment.

---

## Running the Application

```powershell
# Run automated unit and integration tests (uses isolated H2 in MySQL compatibility mode)
.\mvnw.cmd test

# Build executable JAR
.\mvnw.cmd clean package

# Start RideIQ against MySQL 8 at http://localhost:8080
.\mvnw.cmd spring-boot:run
```

Then open **http://localhost:8080** in your browser, register a new account, and begin logging vehicles and fuel refills.

---

## Project Structure

- `src/main/java/com/rideiq/`
  - `analytics/` — Mileage math, drop detector, efficiency score, predictor, emission calculator
  - `config/` — Typed `RideIqProperties`
  - `controller/` — REST endpoints (`/api/**`) & page forwarding
  - `dao/` — Pure JDBC / `PreparedStatement` repositories
  - `dto/` — Validated request & response DTOs
  - `exception/` — Safe global JSON exception handling
  - `model/` — Domain POJOs
  - `scheduler/` — Periodic maintenance & budget reminder scheduler
  - `security/` — Spring Security config, BCrypt, rate limiter, user isolation helpers
  - `service/` — Transactional business services
  - `util/` & `validation/` — Formula-safe CSV export, formatting, sanitization
- `src/main/resources/db/migration/` — Versioned Flyway SQL migrations (`V1`, `V2`, `V3`)
- `src/main/resources/static/` — Original matte-black glass UI, geometric SVGs, interactive animations, IoT Live Monitoring, Array Operations page, and modular Vanilla JS
- `iot/` — ESP32 Arduino firmware (`rideiq_esp32.ino`), `config.example.h`, wiring & calibration guides
- `src/test/java/com/rideiq/` — Unit & `MockMvc` integration test suite (15 tests)

## Academic Documentation
- [`ARRAY_IMPLEMENTATION.md`](ARRAY_IMPLEMENTATION.md)
- [`IOT_ARCHITECTURE.md`](IOT_ARCHITECTURE.md)
- [`HARDWARE_REQUIREMENTS.md`](HARDWARE_REQUIREMENTS.md)
- [`CIRCUIT_CONNECTIONS.md`](CIRCUIT_CONNECTIONS.md)
- [`ALGORITHM_ANALYSIS.md`](ALGORITHM_ANALYSIS.md)
- [`PROJECT_REPORT.md`](PROJECT_REPORT.md)
