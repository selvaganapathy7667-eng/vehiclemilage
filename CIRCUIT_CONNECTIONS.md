# Circuit Connections (`CIRCUIT_CONNECTIONS.md`)

## 1. ESP32 GPIO Pinout Summary
| Signal | Sensor | ESP32 Pin | Notes |
|---|---|---|---|
| Wheel Rotation Interrupt | Hall Effect `OUT` | **GPIO 27** | Powered by 3.3V; `INPUT_PULLUP` enabled |
| Water Flow Interrupt | YF-S201 `Yellow` | **GPIO 26** | 5V sensor output **must** pass through 5V→3.3V divider |
| Ultrasonic Trigger | HC-SR04 `TRIG` | **GPIO 14** | 3.3V output from ESP32 |
| Ultrasonic Echo | HC-SR04 `ECHO` | **GPIO 12** | 5V output **must** pass through 5V→3.3V divider |
| Power (5V) | YF-S201 & HC-SR04 `VCC` | **VIN / 5V** | USB 5V rail |
| Power (3.3V) | Hall Effect `VCC` | **3V3** | Regulated 3.3V |
| Ground | All Sensors `GND` | **GND** | Common ground |

## 2. Voltage Divider Protection (5V → 3.3V)
ESP32 GPIOs are **not 5V tolerant**. Connect a voltage divider on both YF-S201 `Yellow` (to GPIO 26) and HC-SR04 `ECHO` (to GPIO 12):

```text
5V Sensor Signal ────[ 1 kΩ ]────┬────► ESP32 GPIO (3.33V safe)
                                 │
                              [ 2 kΩ ]
                                 │
                                GND
```
Formula: `Vout = 5V × (2kΩ / (1kΩ + 2kΩ)) = 3.33V`.
