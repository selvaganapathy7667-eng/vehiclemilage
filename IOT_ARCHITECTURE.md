# IoT Architecture (`IOT_ARCHITECTURE.md`)

## 1. End-to-End Data Flow
```text
ESP32 + Sensors (Hall Effect + YF-S201 + Optional Ultrasonic)
   │  (Every 5 seconds, Wi-Fi HTTP/HTTPS POST with X-Device-Id & X-Device-Key)
   ▼
POST /api/iot/readings  ──►  Device Secret Verification (BCrypt)
   │
   ▼
Range & Timestamp Validation + Duplicate Check (device_id, reading_id)
   │
   ▼
Array Processing (IoTReading[] & Distance[] via ArrayManager)
   │
   ▼
JDBC PreparedStatement ──► MySQL 8 (iot_readings, distance_records, iot_devices)
   │
   ▼
IoT Live Monitoring Dashboard (5s Polling) & Array Operations Page
```

## 2. Interval-Based Telemetry & Duplicate Prevention
- Each ESP32 transmission represents a **5-second interval** (`wheelRotations`, `distanceKm`, `fuelConsumedLitres`, `speedKmph`).
- Each packet includes a unique `readingId` (`DEVICE_ID-sequence-millis`).
- The database enforces `UNIQUE (device_id, reading_id)` (`uk_iot_reading_dedupe`), and `IotService` checks `existsByDeviceAndReadingId()` before inserting, ensuring retries or ESP32 reboots never double-count distance or flow.

## 3. Device Authentication & Security
- Devices are registered by an authenticated user via `POST /api/iot/devices`.
- A random secret (`riq_...`) is generated once, displayed to the user for `iot/config.h`, and stored in `iot_devices.device_secret_hash` using **BCrypt**.
- `POST /api/iot/readings` requires `X-Device-Id` and `X-Device-Key` headers. Database credentials are never exposed to the ESP32.
- ESP32 connects using the host's reachable **LAN IP** (`http://<LAN_IP>:8080/api/iot/readings`) or **HTTPS** in cloud deployments—never `localhost`.

## 4. Real Hardware vs. Simulation Isolation
- Hardware readings are stored with `source = 'IOT'` and `is_simulated = FALSE`.
- Simulator readings are stored with `source = 'SIMULATED'` and `is_simulated = TRUE` and are excluded from real telemetry unless explicitly toggled.
- IoT liquid flow consumption never creates artificial fuel purchase records in `fuel_records`.
