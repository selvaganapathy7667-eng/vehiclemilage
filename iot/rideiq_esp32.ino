/*
 * RideIQ – Smart Vehicle & Fuel Analytics System
 * ESP32 Telemetry Firmware (Arduino Framework)
 *
 * Sensors:
 *  - Hall Effect Sensor (GPIO 27): Wheel rotation pulses (1 pulse/rotation)
 *  - YF-S201 Flow Sensor (GPIO 26): Water-based prototype liquid flow pulses
 *  - Optional HC-SR04 Ultrasonic (TRIG GPIO 14, ECHO GPIO 12 via 5V->3.3V divider)
 *
 * SAFETY NOTICE:
 *  YF-S201 is a hobby water flow sensor. Use ONLY with water for safe academic
 *  demonstrations. NEVER connect it to petrol, diesel, or flammable fuels.
 */

#include <WiFi.h>
#include <HTTPClient.h>
#include "config.h"

static const int PIN_HALL_SENSOR = 27;
static const int PIN_FLOW_SENSOR = 26;
static const int PIN_TRIG        = 14;
static const int PIN_ECHO        = 12;

volatile unsigned long hallPulseCount = 0;
volatile unsigned long flowPulseCount = 0;

unsigned long lastSendMillis = 0;
unsigned long readingSequence = 0;

void IRAM_ATTR onHallPulse() {
  hallPulseCount++;
}

void IRAM_ATTR onFlowPulse() {
  flowPulseCount++;
}

void connectWiFiIfNeeded() {
  if (WiFi.status() == WL_CONNECTED) {
    return;
  }
  Serial.print("[WiFi] Connecting to ");
  Serial.println(WIFI_SSID);
  WiFi.mode(WIFI_STA);
  WiFi.begin(WIFI_SSID, WIFI_PASSWORD);

  unsigned long startAttempt = millis();
  while (WiFi.status() != WL_CONNECTED && millis() - startAttempt < 12000) {
    delay(300);
    Serial.print(".");
  }
  Serial.println();
  if (WiFi.status() == WL_CONNECTED) {
    Serial.print("[WiFi] Connected. IP: ");
    Serial.println(WiFi.localIP());
  } else {
    Serial.println("[WiFi] Connection failed. Will retry next cycle.");
  }
}

float readFuelLevelPercent() {
  digitalWrite(PIN_TRIG, LOW);
  delayMicroseconds(2);
  digitalWrite(PIN_TRIG, HIGH);
  delayMicroseconds(10);
  digitalWrite(PIN_TRIG, LOW);

  long durationUs = pulseIn(PIN_ECHO, HIGH, 25000);
  if (durationUs <= 0) {
    return -1.0f; // Sensor unavailable / disconnected
  }
  float distanceCm = (durationUs * 0.0343f) / 2.0f;
  if (distanceCm < 0.0f || distanceCm > TANK_HEIGHT_CM * 1.5f) {
    return -1.0f;
  }
  float filledCm = max(0.0f, TANK_HEIGHT_CM - distanceCm);
  float pct = (filledCm / TANK_HEIGHT_CM) * 100.0f;
  return min(100.0f, max(0.0f, pct));
}

void setup() {
  Serial.begin(115200);
  pinMode(PIN_HALL_SENSOR, INPUT_PULLUP);
  pinMode(PIN_FLOW_SENSOR, INPUT_PULLUP);
  pinMode(PIN_TRIG, OUTPUT);
  pinMode(PIN_ECHO, INPUT);

  attachInterrupt(digitalPinToInterrupt(PIN_HALL_SENSOR), onHallPulse, FALLING);
  attachInterrupt(digitalPinToInterrupt(PIN_FLOW_SENSOR), onFlowPulse, FALLING);

  connectWiFiIfNeeded();
  lastSendMillis = millis();
}

void loop() {
  connectWiFiIfNeeded();

  unsigned long now = millis();
  if (now - lastSendMillis < SEND_INTERVAL_MS) {
    delay(50);
    return;
  }

  unsigned long elapsedMs = now - lastSendMillis;
  lastSendMillis = now;

  noInterrupts();
  unsigned long wheelPulses = hallPulseCount;
  unsigned long flowPulses  = flowPulseCount;
  hallPulseCount = 0;
  flowPulseCount = 0;
  interrupts();

  float elapsedHours = (float)elapsedMs / 3600000.0f;
  float distanceKm   = ((float)wheelPulses * WHEEL_CIRCUMFERENCE_M) / 1000.0f;
  float fuelLitres   = (FLOW_PULSES_PER_LITRE > 0.0f) ? ((float)flowPulses / FLOW_PULSES_PER_LITRE) : 0.0f;
  float speedKmph    = (elapsedHours > 0.0f) ? (distanceKm / elapsedHours) : 0.0f;
  float flowRateLph  = (elapsedHours > 0.0f) ? (fuelLitres / elapsedHours) : 0.0f;
  float fuelLevelPct = readFuelLevelPercent();

  readingSequence++;
  String readingId = String(DEVICE_ID) + "-" + String(readingSequence) + "-" + String(now);

  String json = "{";
  json += "\"deviceId\":\"" + String(DEVICE_ID) + "\",";
  json += "\"readingId\":\"" + readingId + "\",";
  json += "\"vehicleId\":" + String(VEHICLE_ID) + ",";
  json += "\"wheelRotations\":" + String(wheelPulses) + ",";
  json += "\"distanceKm\":" + String(distanceKm, 4) + ",";
  json += "\"fuelConsumedLitres\":" + String(fuelLitres, 4) + ",";
  json += "\"speedKmph\":" + String(speedKmph, 2) + ",";
  if (fuelLevelPct >= 0.0f) {
    json += "\"fuelLevelPercent\":" + String(fuelLevelPct, 1) + ",";
  }
  json += "\"flowRateLph\":" + String(flowRateLph, 3) + ",";
  json += "\"rssi\":" + String(WiFi.RSSI()) + ",";
  json += "\"source\":\"IOT\"";
  json += "}";

  if (WiFi.status() == WL_CONNECTED) {
    HTTPClient http;
    http.begin(SERVER_URL);
    http.addHeader("Content-Type", "application/json");
    http.addHeader("X-Device-Id", DEVICE_ID);
    http.addHeader("X-Device-Key", DEVICE_SECRET);

    int code = http.POST(json);
    Serial.printf("[HTTP] POST %d -> %s\n", code, json.c_str());
    http.end();
  } else {
    Serial.println("[HTTP] Skipped POST: Wi-Fi offline.");
  }
}
