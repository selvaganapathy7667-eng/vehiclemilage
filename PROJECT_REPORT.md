# Project Report: Vehicle Fuel Mileage Tracker (RideIQ)

## 1. Abstract
**RideIQ (Vehicle Fuel Mileage Tracker)** is a full-stack Java 21, Spring Boot, JDBC, and MySQL 8 web application designed to help vehicle owners track fuel refills, compute accurate full-tank and partial-refill mileage, monitor monthly fuel budgets, schedule maintenance, and ingest live IoT telemetry from an ESP32 microcontroller. Core domain logic is structured around **native Java arrays (`Vehicle[]`, `Refuel[]`, `Distance[]`, `Mileage[]`, `IoTReading[]`)** managed by a custom `ArrayManager<T>` class with sorting, searching, traversal, and dynamic `Arrays.copyOf()` resizing.

## 2. Problem Statement
Manual fuel notebooks and generic spreadsheets fail to handle partial refills accurately, lack per-user data isolation, do not detect sudden mileage drops, and cannot visualize how core array data structures operate behind real-world telemetry.

## 3. Objectives
- Implement persistent vehicle, refuel, distance, and mileage management using **JDBC `PreparedStatement` + MySQL 8** (no Hibernate/JPA).
- Use **native Java arrays** (`ArrayManager<T>`) for core sorting, searching, duplicate detection, and statistical calculations.
- Integrate **ESP32 IoT telemetry** (Hall effect wheel rotation sensor + YF-S201 water flow prototype sensor) with device authentication, duplicate prevention, and a software **Simulation Mode**.
- Provide an educational **Array Operations** visualization page alongside a futuristic matte-black dashboard.

## 4. Proposed System & Architecture
`Manual / IoT Input → REST API → Validation & Ownership Check → User-Scoped ArrayManager<T> → JDBC PreparedStatement → MySQL 8 → Live Dashboard`

### Entity-Relationship Summary
```text
users (1) ──< vehicles (N) ──< fuel_records (N)
   │             ├──< maintenance_records / maintenance_schedules
   │             ├──< iot_devices ──< iot_readings
   │             ├──< distance_records
   │             └──< mileage_records
   └──< budgets, trip_estimates, notifications, receipt_uploads, assistant_history, user_preferences
```

## 5. Data Flow Summary
1. **Authentication:** Browser users log in via BCrypt-verified sessions + `XSRF-TOKEN`; ESP32 devices authenticate via `X-Device-Id` + `X-Device-Key` (`device_secret_hash`).
2. **Array Processing:** Relevant database rows are loaded into user-scoped arrays (`Vehicle[100]`, `Refuel[1000]`, `Distance[1000]`, `Mileage[1000]`, `IoTReading[1000]`), processed, and persisted.
3. **Analytics & Visualization:** Dashboard gauges, charts, IoT live polling, and Array Operations cells reflect live database state.

## 6. Testing Results
- **Automated Suite (`.\mvnw.cmd clean test package -o`):** **15 tests passed, 0 failures, 0 errors, 0 skipped** across:
  - `ArrayManagerTest` (array insert, delete, resize, linear/binary search, selection/insertion sort, min/max/avg, wheel distance formula)
  - `MileageCalculatorTest` (full-tank & partial-refill accumulation, CNG vs Petrol units)
  - `Phase2IntegrationTest` (auth, CSRF, vehicle CRUD, fuel CRUD, cross-user isolation)
  - `Phase3DashboardTest` (real DB dashboard stats & static assets)
  - `Phase4ToolsTest` (trip calculator, fuel range, maintenance, budgets, fuel price comparison)
  - `Phase5IntelTest` (efficiency score, mileage drop alert, prediction, emissions, assistant, receipt OCR, notifications, CSV/JSON reports)
  - `Phase6SecurityAndEdgeCasesTest` (CSV formula neutralization, rate limiting `429`, magic-byte upload check, account deletion)
  - `IotAndArrayIntegrationTest` (ESP32 registration, device auth `401`, interval ingestion, duplicate reading prevention, simulation isolation, array snapshot API)
- **Physical Hardware Status:** Physical ESP32 hardware testing is **pending** (not connected in this environment); firmware is complete in `iot/` and all ingestion paths are verified via integration tests and Simulation Mode.

## 7. Limitations & Future Enhancements
- **Limitations:** YF-S201 is a water-based hobby sensor for safe academic demonstration only; single-node in-memory HTTP sessions are used.
- **Future Enhancements:** Industrial fuel-rated flow sensors for real vehicles, MQTT/WebSocket broker support, multi-node Redis session store, and mobile companion app.
