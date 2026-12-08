# RideIQ ESP32 IoT Firmware

This folder contains the Arduino-framework ESP32 firmware and hardware guides for **RideIQ**.

## Files
- `rideiq_esp32.ino` — ESP32 sketch counting Hall-effect wheel pulses, YF-S201 water flow pulses, and optional ultrasonic tank level every 5 seconds.
- `config.example.h` — Template for Wi-Fi credentials, server URL, `DEVICE_ID`, `DEVICE_SECRET`, and sensor calibration constants.
- `WIRING_GUIDE.md` — Safe pinout and 5V-to-3.3V level shifting / resistor divider guide.
- `CALIBRATION.md` — How to calibrate wheel circumference and YF-S201 flow pulses/litre.

## Quick Start
1. Copy `config.example.h` to `config.h` (never commit `config.h`).
2. In the RideIQ web app (**IoT Live Monitoring → Register Device**), register your ESP32 and copy the generated `DEVICE_ID` and `DEVICE_SECRET` into `config.h`.
3. Set `SERVER_URL` to your computer's reachable LAN IP (for example `http://192.168.1.42:8080/api/iot/readings`) — **never** `localhost`.
4. Flash `rideiq_esp32.ino` to your ESP32 using Arduino IDE (`ESP32 Dev Module`).

> **Safety Warning:** The YF-S201 is a hobby water flow sensor. Use it **only with water** for safe laboratory demonstration. Never connect it to petrol, diesel, or any flammable fuel.
