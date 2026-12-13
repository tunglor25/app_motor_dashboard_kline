<div align="center">

# Honda Air Blade 125 eSP+ · K-Line ECU Cockpit & ESP32-S3 v3.0

[![Build All (Android APK + iOS IPA + ESP32-S3 v3.0)](https://github.com/tunglor25/app_motor_dashboard_kline/actions/workflows/build-all.yml/badge.svg)](https://github.com/tunglor25/app_motor_dashboard_kline/actions/workflows/build-all.yml)
[![Release v3.0-latest](https://img.shields.io/github/v/release/tunglor25/app_motor_dashboard_kline?label=Release)](https://github.com/tunglor25/app_motor_dashboard_kline/releases/tag/v3.0-latest)

**100% Plug-and-Play Motorcycle K-Line ECU Cockpit — All Telemetry, Switches, Smartkey ID & DTCs Read Exclusively via L9637D**

**Language:** [Tiếng Việt (README.md)](README.md) · **English**

</div>

---

## 1. Overview

**Honda Air Blade 125 K-Line Dashboard (v3.0)** is a complete Plug-and-Play digital instrument cluster and ECU diagnostic solution: **zero extra wires are tapped onto motorcycle sensors or switches** (including side stand, brake levers, starter button, or Idling Stop). Every live engine metric, switch bit flag, Smartkey `ECM ID`, and trouble code is read directly over the single K-Line wire via the **L9637D transceiver** plugged into Honda's 4-pin red DLC connector, then streamed over **BLE 5.0** to **Android**, **iOS**, and **Web/PWA**.

### What's New in v3.0
- **100% Pure `L9637D` K-Line Operation — Zero Extra Wiring**: Supports both **Honda Keihin `0x72`** and **OBD-II `KWP2000`** (`10400 baud`).
- **Motorsport Carbon & Brushed Titanium UI**:
  - One-tap **Night Mode** & **High-Contrast Daylight Sun Mode** across every screen.
  - 60fps SVG Radial Tachometer + **16-segment LED Shift Bar**, with dedicated **Portrait** (`portrait.html`) and **3-Column MotoGP Landscape** (`landscape.html`) layouts.
  - Quick 1-tap cockpit controls: **C4 Horn**, **Stealth Mode**, cycle **4 DSP EQ profiles**, and interactive **Demo Mode** with a hold-to-rev **Throttle Pad**.
- **24 kHz IMA-ADPCM + Real-Time Biquad DSP Audio Engine**:
  - Hardware I2S DMA output to **MAX98357A**, **4:1 IMA-ADPCM** compression (0% hard-clipping mastered tracks), 12 ms anti-pop fade, and smart I2S clock gating when idle.
  - **4 Real-time Biquad DSP Profiles**: Trunk Punch (`HPF 260Hz + Voice`), Crystal Clear (`HPF 200Hz`), Warm Night (`6.5kHz LPF`), and Raw Bypass.
  - **3 Custom WAV Slots on 9MB FFat**: `/boot.wav`, `/warn.wav`, `/horn.wav` uploadable wirelessly via BLE or the built-in **Wi-Fi Web Control Center (`http://192.168.4.1`)**.
- **Complete Riding Suite**: **Drag Race Chrono (`0–60` & `0–100 km/h`)**, **GPS Trip Recorder + Route Map + Snapshot Share**, and persistent **NVS Protection Thresholds**.

---

## 2. System Architecture

```mermaid
flowchart LR
  ECU["Honda PGM-FI ECU (4-Pin DLC Port)"] <-->|"Single-Wire K-Line 12V (10400 baud)"| L9637["L9637D K-Line Transceiver"]
  L9637 <-->|"UART1 RX GPIO16 / TX GPIO17"| ESP["ESP32-S3 N16R8 (16MB Flash / 8MB PSRAM)"]
  BTN["Onboard BOOT Button"] -->|"GPIO0"| ESP
  ESP -->|"I2S (LRC GPIO4, BCLK GPIO8, DIN GPIO5)"| AMP["MAX98357A 3W Class-D Amp"] --> SPK["4 Ohm 3W Speaker"]
  ESP -->|"Tone PWM GPIO1"| BUZ["HXD Piezo Buzzer 2.7kHz"]
  ESP <-->|"BLE 5.0 (32B CRC32 + JSON) / Wi-Fi AP"| APP["Android Kotlin · iOS Swift · Web PWA"]
```

---

## 3. Bill of Materials (BOM)

| # | Component / Module | Recommended Specification | Role |
| :--- | :--- | :--- | :--- |
| 1 | **ESP32-S3-DevKitC-1 N16R8** | 16 MB Flash (Quad) + 8 MB OPI PSRAM | Main MCU running K-Line UART engine, IMA-ADPCM + Biquad DSP decoder, BLE 5.0 server & Wi-Fi AP |
| 2 | **L9637D Transceiver IC** | ISO 9141 / ISO 14230-4 K-Line transceiver | **Single communication gateway** reading all ECU sensors, switches, Smartkey ID & DTCs |
| 3 | **Pull-up Resistor & RX Level Divider** | `510 Ω` (0.5W) K-Line pull-up; `10kΩ / 20kΩ` divider | Ensures clean `10400 baud` waveforms and steps L9637D 5V `RX` down to `3.3V` for `GPIO 16` |
| 4 | **MAX98357A I2S Amplifier** | 3W Class-D mono DAC amplifier | Streams 24 kHz digital I2S audio to the speaker |
| 5 | **Full-Range Speaker** | `4 Ω – 3 W` or `8 Ω – 3 W` | Plays startup voice, alerts, and custom WAV clips |
| 6 | **HXD Passive Piezo Buzzer** | ~`2.7 kHz` resonant passive piezo | Plays multi-tone Smartkey chirps, shift ticks, overheat/low-battery alarms, and C4 horn |
| 7 | **DC-DC Buck Converter (12V → 5V)** | `9–24V` input, `5V 3A` regulated output | Steps switched `+12V ACC` down to 5V for ESP32-S3 & MAX98357A |
| 8 | **Power Filtering & Fuse** | `1000 µF / 16–25V` capacitor, `100nF` caps, `1–2A` fuse | Suppresses ignition transients and handles peak amplifier current draw |
| 9 | **Honda 4-Pin Red DLC Plug** | Sumitomo MT090 4-pin male plug | Direct plug-and-play interface to Honda diagnostic port — **no factory wire splicing** |

---

## 4. Exact Pinout & Wiring Guide (Verified against `AirBlade_Dashboard.ino`)

> **Zero Extra Wires:** Do NOT splice into the bike's side-stand, brake, or starter harness wires. Everything plugs solely into the **4-pin DLC diagnostic port**.

### 4.1. ESP32-S3 N16R8 GPIO Mapping

| ESP32-S3 Pin | Firmware Macro | Direction | Connected To | Wiring Notes |
| :--- | :--- | :--- | :--- | :--- |
| **`GPIO 16`** | `RX_PIN` | Input | **L9637D `RX` (Pin 1)** via divider | **MUST** divide 5V down to `3.3V` (`10kΩ` series + `20kΩ` to GND) |
| **`GPIO 17`** | `TX_PIN` | Output | **L9637D `TX` (Pin 4)** | Drives Honda `0x72` / KWP2000 wake-up & frames |
| **`GPIO 4`** | `I2S_LRC_PIN` | Output | **MAX98357A `LRC`** | Word Select / Left-Right Clock (`24 kHz`) |
| **`GPIO 8`** | `I2S_BCLK_PIN` | Output | **MAX98357A `BCLK`** | I2S Bit Clock |
| **`GPIO 5`** | `I2S_DIN_PIN` | Output | **MAX98357A `DIN`** | Processed 16-bit PCM stream (ADPCM + Biquad DSP) |
| **`GPIO 1`** | `BUZZER_PIN` | Output | **HXD Buzzer `+`** (`-` to `GND`) | Multi-tone PWM (`1500–3400 Hz`) |
| **`GPIO 0`** | `BTN_BOOT_PIN` | Input Pull-up | **Onboard `BOOT` Button** | 1x click: cycle tracks · 2x click: Stealth Mode · Hold `>= 2.5s`: Wi-Fi OTA |
| **`5V` & `GND`** | Power Rail | Power | **Buck `5V` Out** & Common `GND` | Place `1000 µF` capacitor across `5V–GND` close to MAX98357A & MCU |

### 4.2. L9637D & Honda 4-Pin DLC Connections

1. **Honda 4-Pin DLC** *(always verify polarity with a multimeter before connecting)*:
   - **`+12V ACC`** *(switched ignition 12V)* → `1–2A` inline fuse → Buck `IN+`, **L9637D Pin 3 (`VS`)**, and `510 Ω` pull-up resistor to **Pin 6 (`K`)**.
   - **`GND`** → Common ground (`Buck IN-`, `ESP32 GND`, **L9637D Pin 5 `GND`**, `MAX98357A GND`, `Buzzer -`).
   - **`K-Line`** → Connect directly to **L9637D Pin 6 (`K`)**.
   - **`SCS`** → **Leave unconnected**.
2. **L9637D (SOIC-8) Pin Summary**:
   - Pin 1 (`RX`) → `10kΩ / 20kΩ` voltage divider (`3.3V`) → `GPIO 16`
   - Pin 3 (`VS`) → `+12V ACC` (with `100nF` decoupling cap)
   - Pin 4 (`TX`) ← `GPIO 17`
   - Pin 5 (`GND`) → `GND`
   - Pin 6 (`K`) ↔ DLC `K-Line` + `510 Ω` pull-up to `+12V ACC`
   - Pin 7 (`VDD`) → `+5V` from Buck converter (with `100nF` decoupling cap)

> [!WARNING]
> Always tap switched **`+12V ACC`** (not permanent `+12V BATT`) to avoid parasitic battery drain while parked, and never apply raw 5V or 12V directly to any ESP32-S3 GPIO.

---

## 5. Complete 4-Group Honda K-Line Protocol Coverage

| Group | K-Line Table / Command (`0x72`) | Decoded Signals |
| :--- | :--- | :--- |
| **1. Realtime Live Data** | **Table `0x17`** *(fallback `0x11`)* @ 5–10 Hz | • **Engine RPM** & **Vehicle Speed (`VSS km/h`)**<br>• **Throttle Position (`TPS %` & `0.45–4.5V`)**<br>• **Coolant Temp (`ECT °C` & `V`)** & **Intake Air Temp (`IAT °C` & `V`)**<br>• **Manifold Absolute Pressure (`MAP kPa` & `V`)** & **Barometric Pressure (`Baro kPa`)**<br>• **Injector Pulse Width (`Ti ms`)** & **Ignition Timing (`°BTDC`)**<br>• **O2 Sensor (`0.1–0.9V`)**, **Fuel Trim (`STFT`/`LTFT`)**, **System Battery Voltage (`Volt`)** |
| **2. Switches & I/O Bit Flags** | **Tables `0x17` & `0x10`** *(fallback `0xD1`)* | • **Side Stand Switch**: Up / Down<br>• **Brake Switch** & **Starter Button Switch**<br>• **Idling Stop (`ISS`)**: Handlebar switch & ECM active standby state<br>• **Relays & Actuators**: Fuel Pump Relay, ACG Starter/Alternator signal, MIL / Check Engine status |
| **3. Smartkey Security & Identity** | **Tables `0x00` & `0xD0`** | • **`ECM ID` (Table `0x00`)**: Security key required for Smartkey SCU synchronization<br>• **ECU Part Number / Calibration ID (Table `0xD0`)**: e.g., `38770-K2Z-...`, exposed via `CHAR_CONTROL` & Wi-Fi Control Center |
| **4. Diagnostics & DTCs** | **Tables `0x74`, `0x73` & Cmd `0x60`** | • **Current DTCs (`0x74`)**: Formatted `C:XX-YY` (e.g., `07-02` ECT, `08-01` TPS, `52-01` CKP)<br>• **History / Stored DTCs (`0x73`)**: Formatted `H:XX-YY`<br>• **Clear DTCs**: Sends **`0x72, 0x04, 0x60, 0x2A`** (or Mode `0x04` on KWP2000 ECUs) |

---

## 6. BLE 5.0 Protocol & System Workflow

1. **Boot & FreeRTOS Audio Pipeline**: Mounts the `9 MB FFat` partition, loads saved NVS settings (`Preferences`), and launches a prioritized FreeRTOS audio task (`PRIO_CRITICAL > PRIO_HIGH > PRIO_NORMAL`) decoding **24 kHz IMA-ADPCM 4:1** (or `/boot.wav`, `/warn.wav`, `/horn.wav` from FFat) through the **4-profile Biquad DSP** and 12 ms anti-pop fade.
2. **K-Line Polling (`10400 baud`)**: Sends the Honda Keihin wake sequence (`TX LOW 70ms -> HIGH 120ms -> FE 04 72 8C -> 72 05 00 F0 99`), fetches `ECM ID` (`0x00`) and `ECU Part` (`0xD0`), then polls Live Data (`0x17`/`0x10`) and DTCs (`0x74`/`0x73`). Automatically falls back to OBD-II KWP2000 `StartCommunication 0x81` + Auto-PID discovery (`0x00`/`0x20`/`0x40`) when needed.
3. **BLE 32-Byte Triple-CRC Telemetry (`4fafc201-1fb5-459e-8fcc-c5c9c331914b`)**:
   - `CHAR_TELEMETRY` (`beb5483e-...`): Bytes `0..11` (CRC12), `12..19` (CRC20), `20` (`FW_VERSION = 30`), `21..31` (MAP, STFT, LTFT, Baro, FuelSys, HealthFlags, Peak RPM/Speed/ECT, CRC32) — 100% backward-compatible with 12B/20B/21B receivers.
   - `CHAR_DTC` (`d7e8f9a0-...`): Formatted DTC list (`C:07-02,H:08-01`).
   - `CHAR_CONTROL` (`aab1c2d3-...`): Control commands (`0x42..0x5A`) & two-way JSON config sync (`ecmId`, `ecuPart`, DSP, thresholds, slots).

---

## 7. Repository Structure & Automated CI Builds

```text
app_motor_dashboard_kline/
├── .github/workflows/build-all.yml   # Automated CI for Android APK + iOS IPA + ESP32 .bin
├── README.md                         # Vietnamese Documentation
├── README.en.md                      # English Documentation
├── firmware/AirBlade_Dashboard/      # ESP32-S3 v3.0 Firmware (INO + ADPCM tracks)
├── www/                              # Web / PWA & shared WebView Cockpit HTML
│   ├── css/app-theme.css             # Carbon & Brushed Titanium Design System
│   ├── js/app_shell.js               # Theme switcher & Bottom Dock router
│   ├── portrait.html / landscape.html
│   └── diagnostics.html / drag.html / trip_history.html / trip_result.html / settings.html
├── android-native/                   # Android Jetpack Compose + Kotlin + BLE GATT
└── ios-native/                       # iOS SwiftUI + CoreBluetooth + Live Activities
```

### Download Prebuilt Binaries
Visit [GitHub Releases (`v3.0-latest`)](https://github.com/tunglor25/app_motor_dashboard_kline/releases/tag/v3.0-latest) to download:
- `motodash-android-debug.apk` (Android 8.0+)
- `motodash-ios-unsigned.ipa` (iOS 16.0+, sideload via AltStore / Sideloadly / TrollStore)
- `AirBlade_Dashboard_v3.0.bin` (ESP32-S3 N16R8 Firmware)

### Local Compile & Flash (`arduino-cli`)
```bash
arduino-cli compile --fqbn "esp32:esp32:esp32s3:FlashSize=16M,PSRAM=opi,PartitionScheme=app3M_fat9M_16MB" firmware/AirBlade_Dashboard
arduino-cli upload -p COM3 --fqbn "esp32:esp32:esp32s3:FlashSize=16M,PSRAM=opi,PartitionScheme=app3M_fat9M_16MB" firmware/AirBlade_Dashboard
```
