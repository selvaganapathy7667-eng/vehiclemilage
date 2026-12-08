# Sensor Calibration Guide

## 1. Wheel Circumference (`WHEEL_CIRCUMFERENCE_M`)
Formula used by RideIQ:
```text
Distance (km) = (Wheel Rotations × Wheel Circumference in metres) / 1000
```
**Calibration Steps:**
1. Mark a starting point on the tyre/wheel and on the floor.
2. Roll the wheel forward for **1 full revolution** (or 5 revolutions and divide by 5).
3. Measure the distance in metres (e.g., `1.850` m for a typical motorcycle wheel, or `0.210` m for a small benchtop demo wheel).
4. Update `#define WHEEL_CIRCUMFERENCE_M` in `config.h` and in RideIQ device settings.

## 2. YF-S201 Flow Sensor (`FLOW_PULSES_PER_LITRE`)
Typical YF-S201 nominal factor is `~450` pulses per litre (`F = 7.5 * Q (L/min)`), which varies by ±10% with flow rate.

**Calibration Steps:**
1. Pass an exact measured volume of **water** (e.g., `500 mL = 0.500 L`) through the YF-S201 sensor.
2. Read the total `flowPulses` printed on the ESP32 Serial Monitor.
3. Compute `FLOW_PULSES_PER_LITRE = totalPulses / 0.500`.
4. Update `#define FLOW_PULSES_PER_LITRE` in `config.h`.
