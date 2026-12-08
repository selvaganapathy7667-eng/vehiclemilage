# Hardware Requirements (`HARDWARE_REQUIREMENTS.md`)

> **Software-Only Option:** Physical hardware is **not required** to run or demonstrate RideIQ. Built-in **IoT Simulation Mode** exercises the same validated array and JDBC pipeline.

## 1. Core IoT Components (For Optional Physical Prototype)
| Component | Specification | Purpose |
|---|---|---|
| **Microcontroller** | ESP32 DevKit v1 (Wi-Fi 2.4 GHz, 3.3V GPIO) | Reads sensor interrupts, computes interval metrics, sends HTTP POST JSON |
| **Wheel Rotation Sensor** | Hall Effect Sensor (A3144 / KY-003) + Neodymium Magnet | Counts wheel revolutions for distance and speed calculation |
| **Liquid Flow Sensor** | YF-S201 Hall-Effect Water Flow Sensor | Measures **water** flow pulses for safe laboratory demonstration |
| **Level Sensor (Optional)** | HC-SR04 Ultrasonic Distance Sensor | Measures water level height in prototype demonstration tank |
| **GPS Module (Optional)** | NEO-6M UART GPS | Optional alternative outdoor distance measurement |
| **Safety & Wiring** | 1kΩ & 2kΩ resistors (or 5V↔3.3V level shifter), breadboard, jumper wires, USB cable | Protects 3.3V ESP32 GPIO pins from 5V sensor signals |

## 2. Software Requirements
- **Java:** JDK 17 or 21+
- **Build Tool:** Apache Maven 3.9+ (Maven Wrapper included)
- **Database:** MySQL Server 8.0+
- **Firmware IDE:** Arduino IDE 2.x with ESP32 Board Package (`WiFi.h`, `HTTPClient.h`)
- **Browser:** Modern desktop or mobile browser (Chrome, Edge, Firefox)

## 3. Mandatory Safety Notice
- The **YF-S201** is a plastic hobby water flow sensor. **NEVER** connect it to petrol, diesel, or any flammable fuel. Always demonstrate liquid flow using **water** in a safe benchtop container.
