# ESP32 Wiring Guide & Voltage Safety

> **CRITICAL SAFETY RULE:** ESP32 GPIO pins are **3.3V logic ONLY**. Never feed a 5V sensor signal directly into an ESP32 GPIO pin. Use a resistor voltage divider (e.g., 1kΩ + 2kΩ) or a bidirectional 5V↔3.3V logic level shifter.

## Pin Mapping

| Component | Sensor Pin | ESP32 Connection | Voltage & Protection |
|---|---|---|---|
| **Hall Effect Sensor (A3144 / KY-003)** | VCC / GND / OUT | 3.3V / GND / GPIO 27 | Powered at 3.3V; 10kΩ pull-up or `INPUT_PULLUP` |
| **YF-S201 Water Flow Sensor** | Red (VCC) / Black (GND) / Yellow (Signal) | 5V (VIN) / GND / GPIO 26 (via divider) | Power at 5V; divide yellow output 5V → 3.3V (1kΩ series + 2kΩ to GND) |
| **HC-SR04 Ultrasonic (Optional)** | VCC / GND / TRIG / ECHO | 5V (VIN) / GND / GPIO 14 / GPIO 12 (via divider) | TRIG works at 3.3V; divide ECHO 5V → 3.3V (1kΩ + 2kΩ) |

## Voltage Divider Diagram (5V Signal → 3.3V ESP32 GPIO)
```text
Sensor 5V Output ───[ 1 kΩ ]───┬───► ESP32 GPIO (≈ 3.33V)
                               │
                            [ 2 kΩ ]
                               │
                              GND
```

## Prototype Fluid Safety
- Use **water** in a closed-loop or gravity-fed demonstration bottle for the YF-S201 sensor.
- **Never** connect a YF-S201 plastic hobby sensor to petrol, diesel, or fuel lines.
- Keep electronics physically isolated from water spills using a breadboard enclosure.
