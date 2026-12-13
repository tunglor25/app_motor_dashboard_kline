<div align="center">

# Honda Air Blade 125 eSP+ · K-Line ECU Cockpit & ESP32-S3 v3.0

[![Build All (Android APK + iOS IPA + ESP32-S3 v3.0)](https://github.com/tunglor25/app_motor_dashboard_kline/actions/workflows/build-all.yml/badge.svg)](https://github.com/tunglor25/app_motor_dashboard_kline/actions/workflows/build-all.yml)

**Hệ thống đồng hồ kỹ thuật số & chẩn đoán ECU Honda K-Line thời gian thực (Android · iOS · Web/PWA · ESP32-S3)**  
**Real-time Motorcycle K-Line ECU Digital Cockpit, Diagnostics, & Audio Telemetry System**

[Tiếng Việt](#tieng-viet) · [English](#english)

</div>

---

<a id="tieng-viet"></a>

## Tiếng Việt

### 1. Giới thiệu tổng quan

**Honda Air Blade 125 K-Line Dashboard (v3.0)** biến cụm mạch **ESP32-S3 N16R8** kết nối trực tiếp vào giắc chẩn đoán DLC (K-Line ISO 14230-4 / Honda PGM-FI) trên xe máy Honda thành một buồng lái kỹ thuật số chuẩn Motorsport chạy đồng nhất trên **Android**, **iOS**, và **Web/PWA**.

#### Điểm nổi bật phiên bản v3.0
- **Giao diện Motorsport Carbon & Brushed Titanium**:
  - Hỗ trợ **2 chế độ Đêm (Night Mode)** & **Ban ngày chống chói (Daylight Sun Mode)** bật/tắt 1 chạm.
  - Đồng hồ tua máy SVG 60fps + thanh **16 LED Shift-Light** + màn hình dọc (`portrait.html`) và màn hình ngang MotoGP 3 cột (`landscape.html`).
  - Thao tác nhanh ngay trên đồng hồ: **Còi C4**, **Stealth Mode** (im lặng đêm), đổi **4 cấu hình DSP EQ**, **Demo Mode** kèm bàn đạp **Test Ga**.
- **Động cơ K-Line KWP2000 & Honda `0x72`**:
  - Tự động Fast Init (`10400 baud`), dò PID tự động (`0x00`/`0x20`/`0x40`) và fallback sang giao thức Honda `0x72`.
  - Đọc đầy đủ cảm biến: **RPM, Speed, ECT, IAT, TPS, MAP, Baro, Battery Voltage, O2, Ignition Timing, Injector Ti, STFT, LTFT, Engine Load, Fuel System Status, Công tắc Chân chống / Phanh / Idling Stop**, cùng đỉnh phiên chạy (**Peak RPM / Max Speed / Max ECT**).
  - Đọc **Stored + Pending DTC**, giao thức Honda `0x73` và **xóa mã lỗi đèn MIL (Mode `0x04`)** trực tiếp từ App.
- **Hệ thống âm thanh 24 kHz IMA-ADPCM + Biquad DSP**:
  - Giải mã phần cứng I2S sang ampli **MAX98357A**, nén **IMA-ADPCM 4:1** tiết kiệm ~1.14 MB Flash, triệt tiêu clipping (0% hard-clip) và chống nổ loa khi bật/tắt (12 ms anti-pop fade + I2S clock gating).
  - **4 bộ lọc Biquad DSP thời gian thực**: Xuyên cốp (`HPF 260Hz + Voice`), Trong trẻo (`HPF 200Hz`), Êm dịu đêm (`6.5kHz LPF`), và Raw Bypass.
  - **3 slot WAV tùy chỉnh trên phân vùng FFat 9MB**: `/boot.wav`, `/warn.wav`, `/horn.wav` nạp không dây qua BLE hoặc Wi-Fi Web Control Center (`http://192.168.4.1`).
- **Đầy đủ công cụ lái xe**: Đo gia tốc **Drag Race (`0–60` & `0–100 km/h`)**, **Ghi hành trình GPS + Bản đồ lộ trình + Xuất ảnh chia sẻ**, và **Cài đặt ngưỡng bảo vệ NVS** (Quá nhiệt ECT, Bình yếu, Quá áp sạc, Shift RPM, Quá tốc).

---

### 2. Kiến trúc hệ thống

```mermaid
flowchart LR
  ECU["Honda PGM-FI ECU (Giắc DLC 4 chân)"] <-->|"K-Line 12V (10400 baud)"| L9637["IC L9637D K-Line Transceiver"]
  L9637 <-->|"UART1 RX GPIO16 / TX GPIO17"| ESP["ESP32-S3 N16R8 (16MB Flash / 8MB PSRAM)"]
  STAND["Công tắc chân chống & Nút BOOT"] -->|"GPIO2 / GPIO0"| ESP
  ESP -->|"I2S (LRC GPIO4, BCLK GPIO8, DIN GPIO5)"| AMP["MAX98357A Class-D 3W"] --> SPK["Loa 4 Ohm 3W"]
  ESP -->|"PWM / Tone GPIO1"| BUZ["Còi Piezo HXD 2.7kHz"]
  ESP <-->|"BLE 5.0 (Gói 32B CRC32 & Control) / Wi-Fi AP"| APP["Android Kotlin · iOS Swift · Web PWA"]
```

---

### 3. Danh sách linh kiện (BOM)

| STT | Linh kiện / Mô-đun | Thông số khuyến nghị | Vai trò trong mạch |
| :--- | :--- | :--- | :--- |
| 1 | **ESP32-S3-DevKitC-1 N16R8** | 16 MB Flash (Quad) + 8 MB OPI PSRAM | Vi điều khiển trung tâm: chạy K-Line UART, giải mã I2S ADPCM + DSP, phát BLE 5.0 & Wi-Fi AP Control Center |
| 2 | **IC L9637D** (hoặc mạch chuyển K-Line ISO 9141) | Chịu áp K-Line 12V, giao tiếp UART 5V/3.3V | Chuyển đổi mức logic giữa ESP32-S3 (3.3V) và đường dây K-Line (12V) của ECU Honda |
| 3 | **Điện trở kéo lên K-Line & Cầu phân áp / Logic Shifter** | R pull-up `510 Ω` (1/2W) lên `+12V`, cầu chia `10kΩ / 20kΩ` (nếu L9637D xuất RX 5V) | Đảm bảo dạng sóng chuẩn ISO 14230-4 ở `10400 baud` và bảo vệ chân `GPIO 16` (3.3V) |
| 4 | **Mạch khuếch đại I2S MAX98357A** | Công suất 3W Class-D, giao tiếp I2S | Nhận luồng PCM 24 kHz từ ESP32-S3 qua I2S DMA kéo loa phát nhạc chào & cảnh báo |
| 5 | **Loa toàn dải (Full-range Speaker)** | `4 Ω – 3 W` hoặc `8 Ω – 3 W` (cỡ 40mm/50mm) | Gắn trong mặt nạ/cốp xe để phát giọng nói & âm thanh cockpit |
| 6 | **Còi Buzzer Piezo HXD (Loại không mạch / Passive 2.7 kHz)** | Tần số cộng hưởng ~`2.7 kHz` | Phát các tiếng bíp Smartkey, Shift-Light, cảnh báo quá nhiệt & còi C4 |
| 7 | **Mạch hạ áp DC-DC Buck 12V → 5V** | Đầu vào `9V–24V`, đầu ra `5V – 3A` | Hạ nguồn 12V sau khóa (ACC) của xe xuống 5V nuôi ESP32-S3 và MAX98357A |
| 8 | **Tụ lọc nguồn + Diode + Cầu chì bảo vệ** | Tụ hóa `1000 µF / 16V–25V`, Diode `1N5819` hoặc `SS34`, Cầu chì `1A–2A` | Lọc xung nhiễu đánh lửa xe máy và chống sụt áp khi loa đánh bass lớn |
| 9 | **Giắc chẩn đoán Honda 4 chân (Red DLC)** | Giắc đực Sumitomo MT090 4P | Cắm trực tiếp vào giắc DLC màu đỏ dưới yên/cốp xe Honda |

---

### 4. Sơ đồ đấu nối chi tiết (Pinout xác thực từ `AirBlade_Dashboard.ino`)

#### 4.1. Bảng chân GPIO trên ESP32-S3 N16R8

| Chân ESP32-S3 | Định danh trong code | Hướng | Kết nối tới linh kiện | Ghi chú kỹ thuật |
| :--- | :--- | :--- | :--- | :--- |
| **`GPIO 16`** | `RX_PIN` | Input | **L9637D `RX`** (qua chuyển mức `3.3V`) | **BẮT BUỘC** hạ áp về 3.3V nếu IC L9637D dùng nguồn VCC 5V (tránh hỏng chân ESP32-S3) |
| **`GPIO 17`** | `TX_PIN` | Output | **L9637D `TX`** | Truyền chuỗi Fast Init & khung lệnh KWP2000 / Honda `0x72` |
| **`GPIO 4`** | `I2S_LRC_PIN` | Output | **MAX98357A `LRC`** | Xung Word Select / Left-Right Clock (`24 kHz`) |
| **`GPIO 8`** | `I2S_BCLK_PIN` | Output | **MAX98357A `BCLK`** | Xung Bit Clock I2S |
| **`GPIO 5`** | `I2S_DIN_PIN` | Output | **MAX98357A `DIN`** | Luồng dữ liệu âm thanh PCM sau giải mã ADPCM & Biquad DSP |
| **`GPIO 1`** | `BUZZER_PIN` | Output | **Còi HXD `+`** (cực `-` nối `GND`) | Phát xung PWM đa âm tần (`1500–3400 Hz`); nên đệm thêm trở `100Ω` hoặc transistor nếu còi dòng lớn |
| **`GPIO 2`** | `PIN_SIDE_STAND` | Input Pull-up | **Công tắc chân chống bên** (tín hiệu kéo mass) | Kích hoạt mức `LOW` khi hạ chống bên (`INPUT_PULLUP`); cần diode cách ly `1N4148` (cathode về phía công tắc xe) nếu đường dây chung ECU 12V |
| **`GPIO 0`** | `BTN_BOOT_PIN` | Input Pull-up | **Nút nhấn `BOOT` có sẵn** (hoặc nút ngoài nối `GND`) | 1 chạm: đổi/nghe thử nhạc · Nháy đúp 2 lần: bật/tắt Stealth · Giữ `>= 2.5s`: bật/tắt Wi-Fi Web OTA |
| **`5V` & `GND`** | Nguồn hệ thống | Power | Ngõ ra **`5V` Buck Converter** & **`GND` chung** | Nối tụ `1000µF` song song `5V–GND` gần chân `VIN` của MAX98357A và ESP32-S3 |

#### 4.2. Đấu nối IC L9637D & Giắc DLC Honda 4 chân

1. **Giắc DLC 4 chân trên xe Honda** *(với mặt ngàm hướng lên trên — luôn đo kiểm bằng đồng hồ VOM trước khi cắm)*:
   - **`+12V ACC`** *(thường dây Đen/Trắng hoặc Đỏ/Đen có điện 12V chỉ khi bật khóa)*: Nối qua cầu chì `1A–2A` vào **`IN+`** mạch Buck 12V→5V và chân **`VS`** (pin 3) + điện trở `510Ω` kéo lên **`K`** của L9637D.
   - **`GND`** *(thường dây Xanh lá)*: Nối chung mass toàn mạch (`Buck IN-`, `ESP32 GND`, `L9637D GND pin 5`, `MAX98357A GND`, `Buzzer -`).
   - **`K-Line`** *(thường dây Cam/Trắng hoặc Xanh dương nhạt)*: Nối vào chân **`K`** (pin 6) của L9637D.
   - **`SCS`** *(thường dây Nâu)*: **Bỏ trống** (chỉ dùng khi đọc/xóa lỗi thủ công bằng nháy đèn FI).
2. **Mạng giao tiếp trên IC L9637D (SOIC-8)**:
   - Pin 1 (`RX`) → qua cầu phân áp (`10kΩ` nối tiếp, `20kΩ` xuống mass) → `GPIO 16` (`ESP32 RX`)
   - Pin 2 (`LI`) → Bỏ trống hoặc nối mass qua R (theo datasheet nếu cần)
   - Pin 3 (`VCC_12V` / `VS`) → `+12V ACC` sau khóa (kèm tụ `100nF` lọc gần chân IC)
   - Pin 4 (`TX`) ← `GPIO 17` (`ESP32 TX`)
   - Pin 5 (`GND`) → `GND`
   - Pin 6 (`K`) ↔ Giắc DLC `K-Line` + Điện trở kéo lên `510Ω` nối lên `+12V ACC`
   - Pin 7 (`VDD` / `5V`) → `+5V` từ mạch Buck (kèm tụ `100nF`)
   - Pin 8 (`LO`) → Bỏ trống

> [!CAUTION]
> **Lưu ý an toàn điện xe máy:**
> - **Tuyệt đối lấy nguồn `+12V ACC` sau ổ khóa**, không lấy `+12V BATT` trực tiếp để tránh hao bình ắc quy khi dựng xe lâu ngày.
> - **Không nối thẳng chân `RX` 5V của L9637D vào `GPIO 16`** khi IC đang chạy `VDD = 5V`; hãy dùng cầu chia áp hoặc mạch chuyển mức logic 5V ↔ 3.3V.
> - Đối với tín hiệu **Chân chống bên (`GPIO 2`)**, dùng diode `1N4148` (Anode nối `GPIO 2`, Cathode nối dây công tắc báo chống) để ESP32 chỉ nhận biết trạng thái kéo mass `0V`, tuyệt đối không để áp 12V từ hệ thống xe đi ngược vào ESP32.

---

### 5. Cơ chế hoạt động của hệ thống

1. **Khởi động & Khởi tạo âm thanh (`setup()`)**:
   - ESP32-S3 tắt Brownout reset giả khi khởi động, mount phân vùng flash `FFat` (`9 MB`), nạp cấu hình người dùng từ `Preferences (NVS)` (ngưỡng cảnh báo, Stealth Mode, cấu hình DSP, âm lượng, tên BLE, track nhạc chào/cảnh báo).
   - Khởi tạo **Audio Task** trên nhân FreeRTOS riêng với hàng đợi ưu tiên (`PRIO_CRITICAL > PRIO_HIGH > PRIO_NORMAL`). Nếu không ở Stealth Mode, mạch giải mã **IMA-ADPCM 4:1** (hoặc phát `/boot.wav` từ FFat), chạy qua **4-profile Biquad DSP + Envelope Limiter**, fade-in 12 ms rồi mới mở I2S clock ra loa MAX98357A.
2. **Giao tiếp ECU K-Line (`10400 baud`)**:
   - ESP32 thực hiện xung **ISO 14230-4 Fast Init** (kéo thấp `25ms`, lên cao `25ms`, gửi `StartCommunication 0x81`).
   - Nếu ECU phản hồi, mạch chạy **Auto-PID Discovery** (`0x00`, `0x20`, `0x40`) để chỉ query những PID xe hỗ trợ nhằm tối đa tốc độ làm tươi (Hz). Nếu xe dùng chuẩn Honda nội địa cũ, mạch tự động chuyển sang bảng đọc **Honda `0x72`** và đọc lỗi **`0x73`**.
   - Định kỳ quét **Stored + Pending DTC**, theo dõi ngưỡng **Quá nhiệt ECT**, **Bình yếu / Lỗi sạc**, **Máy nguội / Đã đủ nhiệt làm nóng (Warm-up Ready)**, **Shift RPM**, và **Quên tắt khóa khi dừng xe lâu**.
3. **Giao thức BLE 5.0 32-Byte Super Telemetry**:
   - Service UUID: `4fafc201-1fb5-459e-8fcc-c5c9c331914b`
   - **`CHAR_TELEMETRY` (`beb5483e-...`)** — Gói tin **32 bytes Dual/Triple-CRC** tương thích ngược hoàn toàn 12B / 20B / 21B:
     - `Bytes 0..11`: RPM (`u16 BE`), Speed (`u8`), ECT (`i8`), TPS (`u8`), Volt×100 (`u16 BE`), IAT (`i8`), O2×100 (`u16 BE`), StatusFlags (`u8`), `CRC12` XOR.
     - `Bytes 12..19`: Góc lửa (`i8`), Phun Ti µs (`u16 BE`), Công tắc (`u8`: Chân chống, Phanh, Đề, Idling Stop, Nghiêng xe), RunTime (`u16 BE`), EngineLoad (`u8`), `CRC20` XOR.
     - `Byte 20`: `FW_VERSION` (`30` = v3.0).
     - `Bytes 21..31`: `MAP kPa` (`u8`), `STFT %` (`i8`), `LTFT %` (`i8`), `Baro kPa` (`u8`), `FuelSysStatus` (`u8`), `HealthFlags` (`u8`: Stealth, LowBatt, ChargeFault, Cold, WarmReady, Overheat, Honda72, PID-Done), `tripPeakRpm` (`u16 BE`), `tripMaxSpeed` (`u8`), `tripMaxEct` (`i8`), `CRC32` XOR.
   - **`CHAR_CONTROL` (`aab1c2d3-...`)**: Nhận lệnh điều khiển (`0x43` Còi C4, `0x44` Xóa DTC, `0x46` DSP EQ, `0x4D` Stealth Mode, `0x54` Set Thresholds, `0x59` Wi-Fi OTA, v.v.) và hỗ trợ **Read/Notify JSON cấu hình 2 chiều**.
4. **Cầu nối Ứng dụng Đa nền tảng**:
   - **Android (`android-native/`)** & **iOS (`ios-native/`)** dùng cùng một bộ giao diện `portrait.html` & `landscape.html` nhúng trong WebView bản địa (`window.AndroidDash` / `webkit.messageHandlers.iosDash`), giao tiếp 2 chiều qua `window.updateFromNative(json)`.
   - **Web / PWA (`www/`)** sử dụng `ble_manager.js` hỗ trợ cả Web Bluetooth API và Capacitor BluetoothLe Plugin.

---

### 6. Cấu trúc thư mục & Build tự động qua GitHub Actions

```text
app_motor_dashboard_kline/
├── .github/workflows/build-all.yml   # CI/CD tự động build APK + IPA + ESP32 .bin
├── firmware/
│   └── AirBlade_Dashboard/           # Firmware ESP32-S3 v3.0 (INO + ADPCM tracks)
├── www/                              # Giao diện Web / PWA & Core HTML cho WebView
│   ├── css/app-theme.css             # Carbon & Brushed Titanium Design System
│   ├── js/app_shell.js               # Theme switcher & Bottom Dock router
│   ├── portrait.html / landscape.html
│   └── diagnostics.html / drag.html / trip_history.html / trip_result.html / settings.html
├── android-native/                   # Mã nguồn Jetpack Compose + Kotlin + BLE GATT
└── ios-native/                       # Mã nguồn SwiftUI + CoreBluetooth + Live Activities
```

#### Build tự động (GitHub Actions)
Mỗi khi push lên nhánh `main` (hoặc bấm **Run workflow** thủ công trong tab **Actions**), hệ thống tự động biên dịch cả 3 nền tảng và đăng tải lên mục **Releases (`v3.0-latest`)**:
- `motodash-android-debug.apk` (Android 8.0+ / SDK 26+)
- `motodash-ios-unsigned.ipa` (iOS 16.0+, cài qua AltStore / Sideloadly / TrollStore)
- `AirBlade_Dashboard_v3.0.bin` (Nạp trực tiếp cho ESP32-S3 N16R8 qua USB hoặc Wi-Fi OTA)

#### Biên dịch & Nạp ESP32-S3 thủ công qua `arduino-cli`
```bash
arduino-cli compile \
  --fqbn "esp32:esp32:esp32s3:FlashSize=16M,PSRAM=opi,PartitionScheme=app3M_fat9M_16MB" \
  firmware/AirBlade_Dashboard

arduino-cli upload -p COM3 \
  --fqbn "esp32:esp32:esp32s3:FlashSize=16M,PSRAM=opi,PartitionScheme=app3M_fat9M_16MB" \
  firmware/AirBlade_Dashboard
```

---

<a id="english"></a>

## English

### 1. Overview

**Honda Air Blade 125 K-Line Dashboard (v3.0)** turns an **ESP32-S3 N16R8** wired to a Honda motorcycle's K-Line diagnostic port (ISO 14230-4 / Honda PGM-FI) into a luxury motorsport digital instrument cluster and audio feedback unit, seamlessly running across **Android**, **iOS**, and **Web/PWA**.

#### What's New in v3.0
- **Motorsport Carbon & Brushed Titanium UI**:
  - One-tap **Night Mode** & **High-Contrast Daylight Sun Mode** across every screen.
  - 60fps SVG Radial Tachometer + **16-segment LED Shift Bar**, available in dedicated **Portrait** (`portrait.html`) and **3-Column MotoGP Landscape** (`landscape.html`) cockpits.
  - Quick 1-tap dashboard actions: **C4 Horn**, **Stealth Mode**, cycle **4 DSP EQ profiles**, and interactive **Demo Mode** with a hold-to-rev **Throttle Pad**.
- **K-Line KWP2000 & Honda `0x72` ECU Engine**:
  - Automatic `10400 baud` Fast Init, OBD-II Auto-PID Discovery (`0x00`/`0x20`/`0x40`), and seamless fallback to legacy Honda `0x72` polling.
  - Full real-time telemetry: **RPM, Speed, ECT, IAT, TPS, MAP, Baro, Battery Voltage, O2, Ignition Timing, Injector Ti, STFT, LTFT, Engine Load, Fuel System Status, Side Stand / Brake / Idling Stop switches**, plus live session peaks (**Peak RPM / Max Speed / Max ECT**).
  - Read **Stored + Pending DTCs** (plus Honda `0x73`) and execute **MIL / DTC Clear (Mode `0x04`)** directly from the app.
- **24 kHz IMA-ADPCM + Real-Time Biquad DSP Audio Engine**:
  - Hardware I2S output to **MAX98357A** with **4:1 IMA-ADPCM** compression (saving ~1.14 MB Flash), **0% hard-clipping** mastered tracks, 12 ms anti-pop fade, and smart I2S clock gating.
  - **4 Real-time Biquad DSP Profiles**: Trunk Punch (`HPF 260Hz + Voice`), Crystal Clear (`HPF 200Hz`), Warm Night (`6.5kHz LPF`), and Raw Bypass.
  - **3 Custom WAV Slots on 9MB FFat**: `/boot.wav`, `/warn.wav`, `/horn.wav` uploadable wirelessly via BLE or the built-in **Wi-Fi Web Control Center (`http://192.168.4.1`)**.
- **Complete Riding Suite**: **Drag Race Chrono (`0–60` & `0–100 km/h`)**, **GPS Trip Recorder + Route Map + Snapshot Share**, and persistent **NVS Protection Thresholds**.

---

### 2. System Architecture

```mermaid
flowchart LR
  ECU["Honda PGM-FI ECU (4-Pin DLC Port)"] <-->|"K-Line 12V (10400 baud)"| L9637["L9637D K-Line Transceiver"]
  L9637 <-->|"UART1 RX GPIO16 / TX GPIO17"| ESP["ESP32-S3 N16R8 (16MB Flash / 8MB PSRAM)"]
  STAND["Side Stand Switch & BOOT Button"] -->|"GPIO2 / GPIO0"| ESP
  ESP -->|"I2S (LRC GPIO4, BCLK GPIO8, DIN GPIO5)"| AMP["MAX98357A 3W Class-D Amp"] --> SPK["4 Ohm 3W Speaker"]
  ESP -->|"Tone PWM GPIO1"| BUZ["HXD Piezo Buzzer 2.7kHz"]
  ESP <-->|"BLE 5.0 (32B CRC32 Telemetry + Control) / Wi-Fi AP"| APP["Android Kotlin · iOS Swift · Web PWA"]
```

---

### 3. Bill of Materials (BOM)

| # | Component / Module | Recommended Specification | Purpose |
| :--- | :--- | :--- | :--- |
| 1 | **ESP32-S3-DevKitC-1 N16R8** | 16 MB Flash + 8 MB OPI PSRAM | Main MCU: K-Line UART engine, IMA-ADPCM + Biquad DSP audio decoder, BLE 5.0 server & Wi-Fi AP Control Center |
| 2 | **L9637D Transceiver IC** | ISO 9141 / ISO 14230-4 K-Line transceiver | Bidirectional level interface between ESP32-S3 UART (3.3V) and Honda 12V single-wire K-Line |
| 3 | **Pull-up Resistor & Level Divider** | `510 Ω` (0.5W) K-Line pull-up; `10kΩ / 20kΩ` voltage divider | Ensures clean 10400 baud edges and protects `GPIO 16` from 5V L9637D RX output |
| 4 | **MAX98357A I2S Amplifier** | 3W Class-D mono DAC amplifier | Amplifies 24 kHz digital I2S audio into the under-seat / fairing speaker |
| 5 | **Full-Range Speaker** | `4 Ω – 3 W` or `8 Ω – 3 W` | Plays startup voice, warnings, and alerts cleanly through motorcycle body panels |
| 6 | **HXD Passive Piezo Buzzer** | ~`2.7 kHz` resonant passive piezo | Plays multi-tone Smartkey chirps, shift ticks, overheat/low-battery alarms, and C4 horn |
| 7 | **DC-DC Buck Converter (12V → 5V)** | `9–24V` input, `5V 3A` regulated output | Powers ESP32-S3 and MAX98357A safely from switched motorcycle `+12V ACC` |
| 8 | **Power Filtering & Protection** | `1000 µF / 16–25V` capacitor, `1–2A` inline fuse, `1N4148` diode | Suppresses ignition transients and handles peak amplifier current draw |
| 9 | **Honda 4-Pin Red DLC Plug** | Sumitomo MT090 4-pin male diagnostic plug | Plug-and-play connection to Honda diagnostic connector |

---

### 4. Exact Pinout & Wiring Guide (Verified with `AirBlade_Dashboard.ino`)

#### 4.1. ESP32-S3 N16R8 GPIO Mapping

| ESP32-S3 Pin | Firmware Macro | Direction | Connected To | Wiring Notes |
| :--- | :--- | :--- | :--- | :--- |
| **`GPIO 16`** | `RX_PIN` | Input | **L9637D `RX`** (level-shifted to `3.3V`) | **MUST** step down from 5V to 3.3V (e.g., `10kΩ` + `20kΩ` divider) if L9637D runs on 5V |
| **`GPIO 17`** | `TX_PIN` | Output | **L9637D `TX`** | Drives ISO 14230-4 Fast Init and KWP2000/Honda `0x72` frames |
| **`GPIO 4`** | `I2S_LRC_PIN` | Output | **MAX98357A `LRC`** | I2S Word Select / Left-Right Clock (`24 kHz`) |
| **`GPIO 8`** | `I2S_BCLK_PIN` | Output | **MAX98357A `BCLK`** | I2S Bit Clock |
| **`GPIO 5`** | `I2S_DIN_PIN` | Output | **MAX98357A `DIN`** | Processed 16-bit PCM stream (ADPCM + Biquad DSP) |
| **`GPIO 1`** | `BUZZER_PIN` | Output | **HXD Buzzer `+`** (`-` to `GND`) | Multi-tone square/PWM drive (`1500–3400 Hz`) |
| **`GPIO 2`** | `PIN_SIDE_STAND` | Input Pull-up | **Side Stand Switch** (active-low to GND) | Use a blocking `1N4148` diode (Anode → `GPIO 2`, Cathode → bike wire) to block any 12V pull-up on the bike harness |
| **`GPIO 0`** | `BTN_BOOT_PIN` | Input Pull-up | **Onboard `BOOT` Button** | 1x click: cycle tracks · 2x click: toggle Stealth Mode · Hold `>= 2.5s`: toggle Wi-Fi OTA |
| **`5V` & `GND`** | Power Rail | Power | **Buck `5V` Out** & Common `GND` | Place a `1000 µF` capacitor across `5V` and `GND` close to the amp/MCU |

#### 4.2. L9637D & Honda 4-Pin DLC Connections

- **Honda 4-Pin DLC** *(always verify polarity with a multimeter before connecting)*:
  - `+12V ACC` (switched ignition power) → Fuse (`1–2A`) → Buck `IN+`, L9637D pin 3 (`VS`), and `510 Ω` pull-up resistor to K-Line.
  - `GND` → Common ground (`Buck IN-`, `ESP32 GND`, `L9637D GND pin 5`, `MAX98357A GND`, `Buzzer -`).
  - `K-Line` → L9637D pin 6 (`K`) + `510 Ω` pull-up to `+12V ACC`.
  - `SCS` → Leave unconnected.
- **L9637D (SOIC-8)** summary: Pin 1 `RX` (via 3.3V divider) → `GPIO 16`; Pin 3 `VS` → `+12V ACC`; Pin 4 `TX` ← `GPIO 17`; Pin 5 `GND` → `GND`; Pin 6 `K` ↔ `K-Line`; Pin 7 `VDD` → `+5V`.

> [!WARNING]
> Never feed raw 12V or 5V directly into any ESP32-S3 GPIO, and always tap switched **`+12V ACC`** instead of permanent battery `+12V` to prevent parasitic battery drain when parked.

---

### 5. How the System Works

1. **Boot & FreeRTOS Audio Pipeline**:
   - Initializes `FFat` (9 MB partition), loads saved NVS preferences (`Preferences`), and spawns a prioritized FreeRTOS audio task. Tracks are decoded on the fly from 4-bit **IMA-ADPCM** (or `/boot.wav` / `/warn.wav` / `/horn.wav` from FFat), filtered through the active **4-profile Biquad DSP + soft envelope limiter**, ramped with a 12 ms anti-pop fade, and streamed via I2S DMA with automatic clock gating when idle.
2. **K-Line ECU Polling & Health Monitor**:
   - Runs ISO 14230-4 Fast Init (`25ms LOW / 25ms HIGH`, `10400 baud`, target `0x33`, tester `0xF1`), discovers supported OBD-II PIDs (`0x00`/`0x20`/`0x40`), and automatically supports Honda `0x72` / DTC `0x73`.
   - Evaluates configurable NVS thresholds for Redline Shift-Light, Speed Warning, ECT Overheat, Low Battery / Charging Fault, Warm-Up Ready notification, and Ignition-Left-On warning.
3. **32-Byte Triple-CRC BLE Protocol**:
   - Service UUID: `4fafc201-1fb5-459e-8fcc-c5c9c331914b`
   - `CHAR_TELEMETRY` (`beb5483e-...`) packs core ECU readings (`0..11` CRC12), extended ignition/injector/switches (`12..19` CRC20), `FW_VERSION = 30` (byte `20`), and v3.0 MAP/fuel trims/baro/health flags/session peaks (`21..31` CRC32), maintaining 100% backward compatibility with 12B/20B/21B receivers.
   - `CHAR_CONTROL` (`aab1c2d3-...`) handles single-byte & multi-byte control commands (`0x42..0x5A`) plus two-way JSON config sync.

---

### 6. Automated Builds (GitHub Actions) & Manual Flash

Every push to `main` (or manual dispatch in the **Actions** tab) runs [`.github/workflows/build-all.yml`](.github/workflows/build-all.yml) and publishes ready-to-install binaries to **GitHub Releases (`v3.0-latest`)**:
- `motodash-android-debug.apk` (Android Native Kotlin / Jetpack Compose)
- `motodash-ios-unsigned.ipa` (iOS Native SwiftUI — install via AltStore / Sideloadly / TrollStore)
- `AirBlade_Dashboard_v3.0.bin` (ESP32-S3 N16R8 Firmware)

To compile and flash ESP32-S3 locally with `arduino-cli`:

```bash
arduino-cli compile --fqbn "esp32:esp32:esp32s3:FlashSize=16M,PSRAM=opi,PartitionScheme=app3M_fat9M_16MB" firmware/AirBlade_Dashboard
arduino-cli upload -p COM3 --fqbn "esp32:esp32:esp32s3:FlashSize=16M,PSRAM=opi,PartitionScheme=app3M_fat9M_16MB" firmware/AirBlade_Dashboard
```
