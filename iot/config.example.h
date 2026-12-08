// RideIQ ESP32 Configuration Template
// Copy this file to config.h (never commit config.h with real secrets).

#pragma once

// Wi-Fi Credentials
#define WIFI_SSID     "YOUR_WIFI_SSID"
#define WIFI_PASSWORD "YOUR_WIFI_PASSWORD"

// RideIQ Backend Endpoint
// IMPORTANT: Never use "localhost" or "127.0.0.1" on ESP32 (that refers to the ESP32 itself).
// Use your computer's reachable LAN IP (e.g., http://192.168.1.42:8080/api/iot/readings)
// or your deployed HTTPS URL (e.g., https://rideiq.example.com/api/iot/readings).
#define SERVER_URL "http://192.168.1.42:8080/api/iot/readings"

// Registered IoT Device Credentials (obtained once from RideIQ -> IoT Live Monitoring -> Register Device)
#define DEVICE_ID     "RIDEIQ-ESP32-001"
#define DEVICE_SECRET "riq_paste_your_generated_secret_here"
#define VEHICLE_ID    1

// Sensor Calibration Constants
#define WHEEL_CIRCUMFERENCE_M   1.850f  // Measure full wheel rollout in metres
#define FLOW_PULSES_PER_LITRE   450.0f  // YF-S201 typical ~450 pulses/litre (calibrate with measured water)
#define TANK_HEIGHT_CM          22.0f   // Optional ultrasonic prototype tank height (cm)
#define SEND_INTERVAL_MS        5000UL  // Transmit interval readings every 5 seconds
