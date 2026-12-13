<div align="center">

# Honda Air Blade 125 eSP+ · K-Line ECU Cockpit & ESP32-S3 v3.0

[![Build All (Android APK + iOS IPA + ESP32-S3 v3.0)](https://github.com/tunglor25/app_motor_dashboard_kline/actions/workflows/build-all.yml/badge.svg)](https://github.com/tunglor25/app_motor_dashboard_kline/actions/workflows/build-all.yml)

**Hệ thống đồng hồ kỹ thuật số & chẩn đoán ECU Honda K-Line — Đọc 100% qua duy nhất IC L9637D (Không đấu nối thêm dây)**  
**100% Plug-and-Play K-Line ECU Cockpit — All Telemetry, Switches, Smartkey ID & DTCs Read Exclusively via L9637D**

[Tiếng Việt](#tieng-viet) · [English](#english)

</div>

---

<a id="tieng-viet"></a>

## Tiếng Việt

### 1. Giới thiệu tổng quan

**Honda Air Blade 125 K-Line Dashboard (v3.0)** là giải pháp cắm-là-chạy (Plug & Play) hoàn chỉnh: **không cắt nối thêm bất kỳ dây cảm biến nào trên xe** (kể cả chân chống, phanh, nút đề hay Idling Stop). Mọi dữ liệu vận hành, trạng thái công tắc, mã Smartkey ECM ID và mã lỗi đều được đọc trực tiếp từ đường truyền K-Line duy nhất qua **IC L9637D** tại giắc chẩn đoán DLC 4 chân trên xe Honda, sau đó truyền qua **BLE 5.0** lên ứng dụng **Android**, **iOS**, và **Web/PWA**.

#### Điểm nổi bật phiên bản v3.0
- **Đọc toàn bộ 4 nhóm dữ liệu Honda Keihin K-Line (`0x72`) & OBD-II (`KWP2000`)** chỉ qua 2 dây UART (`TX`/`RX`) nối với chip `L9637D`.
- **Giao diện Motorsport Carbon & Brushed Titanium**:
  - Hỗ trợ **2 chế độ Đêm (Night Mode)** & **Ban ngày chống chói (Daylight Sun Mode)** bật/tắt 1 chạm.
  - Đồng hồ tua máy SVG 60fps + thanh **16 LED Shift-Light** + màn hình dọc (`portrait.html`) và màn hình ngang MotoGP 3 cột (`landscape.html`).
  - Điều khiển nhanh ngay trên đồng hồ: **Còi C4**, **Stealth Mode** (im lặng đêm), đổi **4 cấu hình DSP EQ**, **Demo Mode** kèm bàn đạp **Test Ga**.
- **Hệ thống âm thanh 24 kHz IMA-ADPCM + Biquad DSP**:
  - Giải mã phần cứng I2S sang ampli **MAX98357A**, nén **IMA-ADPCM 4:1** (0% hard-clip), fade-in/out 12 ms chống nổ loa, tự ngắt clock I2S khi rảnh.
  - **4 bộ lọc Biquad DSP**: Xuyên cốp (`HPF 260Hz + Voice`), Trong trẻo (`HPF 200Hz`), Êm dịu đêm (`6.5kHz LPF`), và Raw Bypass.
  - **3 slot WAV tùy chỉnh trên phân vùng FFat 9MB**: `/boot.wav`, `/warn.wav`, `/horn.wav` nạp không dây qua BLE hoặc Wi-Fi Web Control Center (`http://192.168.4.1`).
- **Bộ công cụ lái xe đầy đủ**: Đo gia tốc **Drag Race (`0–60` & `0–100 km/h`)**, **Ghi hành trình GPS + Bản đồ + Xuất ảnh chia sẻ**, và **Cài đặt ngưỡng NVS**.

---

### 2. Kiến trúc hệ thống

```mermaid
flowchart LR
  ECU["Honda PGM-FI ECU (Giắc DLC 4 chân)"] <-->|"Duy nhất dây K-Line 12V (10400 baud)"| L9637["IC L9637D K-Line Transceiver"]
  L9637 <-->|"UART1 RX GPIO16 / TX GPIO17"| ESP["ESP32-S3 N16R8 (16MB Flash / 8MB PSRAM)"]
  BTN["Nút BOOT trên board"] -->|"GPIO0"| ESP
  ESP -->|"I2S (LRC GPIO4, BCLK GPIO8, DIN GPIO5)"| AMP["MAX98357A Class-D 3W"] --> SPK["Loa 4 Ohm 3W"]
  ESP -->|"PWM / Tone GPIO1"| BUZ["Còi Piezo HXD 2.7kHz"]
  ESP <-->|"BLE 5.0 (Gói 32B CRC32 & JSON) / Wi-Fi AP"| APP["Android Kotlin · iOS Swift · Web PWA"]
```

---

### 3. Danh sách linh kiện (BOM)

| STT | Linh kiện / Mô-đun | Thông số khuyến nghị | Vai trò trong mạch |
| :--- | :--- | :--- | :--- |
| 1 | **ESP32-S3-DevKitC-1 N16R8** | 16 MB Flash (Quad) + 8 MB OPI PSRAM | Vi điều khiển trung tâm: giao tiếp K-Line KWP2000/Honda `0x72`, giải mã I2S ADPCM + DSP, BLE 5.0 & Wi-Fi AP Control Center |
| 2 | **IC L9637D** (ISO 9141 / ISO 14230-4) | Transceiver K-Line 12V ↔ UART | **Cổng giao tiếp duy nhất** đọc toàn bộ cảm biến, công tắc, Smartkey ID & DTC từ ECU xe |
| 3 | **Trở kéo lên K-Line & Cầu phân áp RX** | Pull-up `510 Ω` (0.5W) lên `+12V ACC`; cầu chia `10kΩ / 20kΩ` | Chuẩn hóa sườn xung `10400 baud` và hạ tín hiệu `RX` 5V từ L9637D xuống `3.3V` an toàn cho `GPIO 16` |
| 4 | **Mạch khuếch đại I2S MAX98357A** | 3W Class-D mono DAC | Nhận luồng PCM 24 kHz từ ESP32-S3 qua I2S DMA kéo loa phát nhạc chào & cảnh báo |
| 5 | **Loa toàn dải (Full-range Speaker)** | `4 Ω – 3 W` hoặc `8 Ω – 3 W` | Gắn trong mặt nạ/cốp xe để phát giọng nói & âm thanh cockpit |
| 6 | **Còi Buzzer Piezo HXD (Passive 2.7 kHz)** | Tần số cộng hưởng ~`2.7 kHz` | Phát tiếng bíp Smartkey, Shift-Light, cảnh báo quá nhiệt, bình yếu & còi C4 |
| 7 | **Mạch hạ áp DC-DC Buck 12V → 5V** | Vào `9V–24V`, ra `5V – 3A` | Hạ nguồn 12V sau khóa (`ACC`) xuống 5V cấp cho ESP32-S3 & MAX98357A |
| 8 | **Tụ lọc nguồn & Cầu chì bảo vệ** | Tụ hóa `1000 µF / 16V–25V`, tụ gốm `100nF`, cầu chì `1A–2A` | Lọc nhiễu xung đánh lửa và chống sụt áp khi loa phát âm lượng lớn |
| 9 | **Giắc chẩn đoán Honda 4 chân (Red DLC)** | Giắc đực Sumitomo MT090 4P | Cắm trực tiếp vào giắc DLC màu đỏ trên xe — **không trích dây zin** |

---

### 4. Sơ đồ đấu nối chi tiết (Pinout xác thực từ `AirBlade_Dashboard.ino`)

> **Nguyên tắc đấu nối:** Không nối thêm bất kỳ dây nào vào công tắc chân chống, tay phanh hay ổ đề trên xe. Toàn bộ hệ thống chỉ cắm vào **4 chân của giắc DLC**.

#### 4.1. Bảng chân GPIO trên ESP32-S3 N16R8

| Chân ESP32-S3 | Định danh trong code | Hướng | Kết nối tới linh kiện | Ghi chú kỹ thuật |
| :--- | :--- | :--- | :--- | :--- |
| **`GPIO 16`** | `RX_PIN` | Input | **L9637D `RX` (pin 1)** qua cầu phân áp | **BẮT BUỘC** hạ từ 5V về `3.3V` (`10kΩ` nối tiếp + `20kΩ` xuống mass) |
| **`GPIO 17`** | `TX_PIN` | Output | **L9637D `TX` (pin 4)** | Truyền xung Wake-up & khung lệnh Honda `0x72` / KWP2000 |
| **`GPIO 4`** | `I2S_LRC_PIN` | Output | **MAX98357A `LRC`** | Xung Word Select / Left-Right Clock (`24 kHz`) |
| **`GPIO 8`** | `I2S_BCLK_PIN` | Output | **MAX98357A `BCLK`** | Xung Bit Clock I2S |
| **`GPIO 5`** | `I2S_DIN_PIN` | Output | **MAX98357A `DIN`** | Luồng PCM 16-bit sau giải mã ADPCM & Biquad DSP |
| **`GPIO 1`** | `BUZZER_PIN` | Output | **Còi HXD `+`** (`-` nối `GND`) | Xung PWM đa âm tần `1500–3400 Hz` |
| **`GPIO 0`** | `BTN_BOOT_PIN` | Input Pull-up | **Nút `BOOT` trên board** | 1 chạm: thử nhạc · 2 chạm: Stealth Mode · Giữ `>= 2.5s`: Wi-Fi OTA |
| **`5V` & `GND`** | Nguồn hệ thống | Power | **Ngõ ra `5V` Buck** & **`GND` chung** | Đặt tụ `1000µF` song song `5V–GND` gần chân nguồn MAX98357A & ESP32-S3 |

#### 4.2. Đấu nối IC L9637D & Giắc DLC Honda 4 chân

1. **Giắc DLC 4 chân trên xe Honda** *(luôn đo kiểm bằng đồng hồ VOM trước khi cấp nguồn)*:
   - **`+12V ACC`** *(chỉ có 12V khi bật khóa)* → qua cầu chì `1A–2A` → Buck `IN+`, **L9637D Pin 3 (`VS`)**, và trở kéo lên `510 Ω` nối sang **Pin 6 (`K`)**.
   - **`GND`** → Mass chung (`Buck IN-`, `ESP32 GND`, **L9637D Pin 5 `GND`**, `MAX98357A GND`, `Còi -`).
   - **`K-Line`** → nối thẳng vào **L9637D Pin 6 (`K`)**.
   - **`SCS`** → **Bỏ trống**.
2. **Tổng hợp các chân L9637D (SOIC-8)**:
   - Pin 1 (`RX`) → Cầu phân áp `10kΩ / 20kΩ` (`3.3V`) → `GPIO 16`
   - Pin 3 (`VS`) → `+12V ACC` (kèm tụ `100nF` lọc nhiễu sát IC)
   - Pin 4 (`TX`) ← `GPIO 17`
   - Pin 5 (`GND`) → `GND`
   - Pin 6 (`K`) ↔ Giắc DLC `K-Line` + Trở pull-up `510 Ω` lên `+12V ACC`
   - Pin 7 (`VDD`) → `+5V` từ mạch Buck (kèm tụ `100nF`)

---

### 5. Chi tiết 4 nhóm dữ liệu Honda K-Line đọc trực tiếp từ L9637D

| Nhóm dữ liệu | Bảng / Lệnh K-Line (`0x72`) | Dữ liệu giải mã |
| :--- | :--- | :--- |
| **1. Thông số động cơ & Vận hành (Realtime Live Data)** | **Bảng `0x17`** *(fallback `0x11`)*, cập nhật 5–10 Hz | • **Vòng tua máy (`RPM`)** & **Tốc độ bánh xe (`VSS km/h`)**<br>• **Bướm ga (`TPS %` & `Volt 0.45–4.5V`)**<br>• **Nhiệt độ nước mát (`ECT °C` & `Volt`)** & **Khí nạp (`IAT °C` & `Volt`)**<br>• **Áp suất tuyệt đối cổ hút (`MAP kPa` & `Volt`)** & **Khí quyển (`Baro kPa`)**<br>• **Độ rộng xung phun xăng (`Injector Ti ms`)** & **Góc đánh lửa (`°BTDC`)**<br>• **Cảm biến Oxy (`O2 0.1–0.9V`)**, **Hệ số bù trừ xăng (`STFT`/`LTFT`)**, **Điện áp hệ thống (`Volt`)** |
| **2. Trạng thái công tắc & Tín hiệu I/O (Bit Flags)** | **Bảng `0x17` & `0x10`** *(fallback `0xD1`)* | • **Công tắc chân chống cạnh (`Side Stand`)**: Gạt lên / Hạ xuống<br>• **Công tắc phanh (`Brake Switch`)** & **Nút bấm đề (`Starter Switch`)**<br>• **Idling Stop (`ISS`)**: Trạng thái công tắc tay lái & trạng thái ECM đang chờ ngắt máy tạm thời<br>• **Rơ-le & chấp hành**: Rơ-le bơm xăng, tín hiệu cuộn đề ACG & đèn báo lỗi MIL |
| **3. Bảo mật Smartkey & Định danh ECM** | **Bảng `0x00` & `0xD0`** | • **Mã bảo mật `ECM ID` (Bảng `0x00`)**: Dùng đồng bộ với hộp điều khiển Smartkey SCU<br>• **Mã phụ tùng / Calibration ID (Bảng `0xD0`)**: Đọc chuỗi mã đời ECM (vd `38770-K2Z-...`), hiển thị qua `CHAR_CONTROL` & Wi-Fi Control Center |
| **4. Chẩn đoán & Xóa lỗi hệ thống** | **Bảng `0x74`, `0x73` & Lệnh `0x60`** | • **Mã lỗi hiện tại (`Current DTCs - Bảng 0x74`)**: Định dạng `C:XX-YY` (vd `07-02` ECT, `08-01` TPS, `52-01` CKP)<br>• **Mã lỗi lịch sử (`History DTCs - Bảng 0x73`)**: Định dạng `H:XX-YY`<br>• **Xóa mã lỗi (`Clear DTC`)**: Gửi lệnh **`0x72, 0x04, 0x60, 0x2A`** (hoặc Mode `0x04` ở xe KWP2000) |

---

### 6. Giao thức BLE 5.0 & Cơ chế hoạt động

1. **Khởi tạo & Âm thanh FreeRTOS**: Mở phân vùng `FFat` (`9 MB`), nạp cấu hình NVS (`Preferences`), chạy nhân Audio FreeRTOS (`PRIO_CRITICAL > PRIO_HIGH > PRIO_NORMAL`) giải mã **24 kHz IMA-ADPCM 4:1** (hoặc WAV tùy chỉnh `/boot.wav`, `/warn.wav`, `/horn.wav`), lọc **4 chế độ Biquad DSP**, fade 12 ms chống nổ loa.
2. **Khởi tạo K-Line (`10400 baud`)**: Kích xung Honda Keihin (`TX LOW 70ms -> HIGH 120ms -> FE 04 72 8C -> 72 05 00 F0 99`), đọc sẵn `ECM ID` (`0x00`) & `ECU Part` (`0xD0`), sau đó quay vòng đọc Live Data (`0x17`/`0x10`) và DTC (`0x74`/`0x73`). Nếu xe dùng chuẩn OBD-II KWP2000, mạch tự fallback sang `StartCommunication 0x81` + Auto-PID Discovery (`0x00`/`0x20`/`0x40`).
3. **BLE 32-Byte Triple-CRC Telemetry (`4fafc201-1fb5-459e-8fcc-c5c9c331914b`)**:
   - `CHAR_TELEMETRY` (`beb5483e-...`): Đóng gói `0..11` (CRC12), `12..19` (CRC20), `20` (`FW_VERSION = 30`), `21..31` (MAP, STFT, LTFT, Baro, FuelSys, HealthFlags, Peak RPM/Speed/ECT, CRC32) tương thích ngược hoàn toàn 12B/20B/21B.
   - `CHAR_DTC` (`d7e8f9a0-...`): Danh sách mã lỗi dạng chuỗi (`C:07-02,H:08-01`).
   - `CHAR_CONTROL` (`aab1c2d3-...`): Lệnh điều khiển (`0x42..0x5A`) & đồng bộ JSON 2 chiều (bao gồm `ecmId`, `ecuPart`).

---

### 7. Cấu trúc thư mục & Build tự động qua GitHub Actions

```text
app_motor_dashboard_kline/
├── .github/workflows/build-all.yml   # CI/CD tự động build APK + IPA + ESP32 .bin
├── firmware/AirBlade_Dashboard/      # Firmware ESP32-S3 v3.0 (INO + ADPCM tracks)
├── www/                              # Giao diện Web / PWA & Core HTML cho WebView
│   ├── css/app-theme.css             # Carbon & Brushed Titanium Design System
│   ├── js/app_shell.js               # Theme switcher & Bottom Dock router
│   ├── portrait.html / landscape.html
│   └── diagnostics.html / drag.html / trip_history.html / trip_result.html / settings.html
├── android-native/                   # Android Jetpack Compose + Kotlin + BLE GATT
└── ios-native/                       # iOS SwiftUI + CoreBluetooth + Live Activities
```

Tải bản build tự động mới nhất tại **Releases (`v3.0-latest`)**:
- `motodash-android-debug.apk` · `motodash-ios-unsigned.ipa` · `AirBlade_Dashboard_v3.0.bin`

```bash
arduino-cli compile --fqbn "esp32:esp32:esp32s3:FlashSize=16M,PSRAM=opi,PartitionScheme=app3M_fat9M_16MB" firmware/AirBlade_Dashboard
arduino-cli upload -p COM3 --fqbn "esp32:esp32:esp32s3:FlashSize=16M,PSRAM=opi,PartitionScheme=app3M_fat9M_16MB" firmware/AirBlade_Dashboard
```

---

<a id="english"></a>

## English

### 1. Overview

**Honda Air Blade 125 K-Line Dashboard (v3.0)** is a **100% Plug-and-Play** telemetry and diagnostic system: **zero extra wires are tapped onto motorcycle sensors or switches**. Every engine metric, switch flag (Side Stand, Brake, Starter, Idling Stop), Smartkey ECM ID, and trouble code is read solely through the single **L9637D K-Line transceiver** connected to Honda's 4-pin red DLC connector, then streamed over **BLE 5.0** to **Android**, **iOS**, and **Web/PWA**.

#### Highlights in v3.0
- **Complete 4-Group Honda Keihin `0x72` & OBD-II `KWP2000` Support** purely via L9637D K-Line.
- **Motorsport Carbon & Brushed Titanium UI** with one-tap **Night Mode / High-Contrast Daylight Sun Mode**, 60fps SVG Tachometer, 16-LED shift bar, **Portrait** + **3-Column Landscape** cockpits, quick ESP32 controls (**C4 Horn, Stealth Mode, DSP EQ, Demo + Throttle Pad**), Drag Chrono, GPS Trip Logger, and Settings Studio.
- **24 kHz IMA-ADPCM + Real-Time Biquad DSP Audio Engine**: 4:1 compressed flash tracks (0% hard-clipping), 4 Biquad DSP filters, 12 ms anti-pop fade, smart I2S clock gating, and 3 FFat WAV slots (`/boot.wav`, `/warn.wav`, `/horn.wav`) uploadable over BLE or Wi-Fi AP (`http://192.168.4.1`).

---

### 2. System Architecture

```mermaid
flowchart LR
  ECU["Honda PGM-FI ECU (4-Pin DLC Port)"] <-->|"Single-Wire K-Line 12V (10400 baud)"| L9637["L9637D K-Line Transceiver"]
  L9637 <-->|"UART1 RX GPIO16 / TX GPIO17"| ESP["ESP32-S3 N16R8 (16MB Flash / 8MB PSRAM)"]
  BTN["Onboard BOOT Button"] -->|"GPIO0"| ESP
  ESP -->|"I2S (LRC GPIO4, BCLK GPIO8, DIN GPIO5)"| AMP["MAX98357A 3W Class-D Amp"] --> SPK["4 Ohm 3W Speaker"]
  ESP -->|"PWM Tone GPIO1"| BUZ["HXD Piezo Buzzer 2.7kHz"]
  ESP <-->|"BLE 5.0 (32B CRC32 + JSON) / Wi-Fi AP"| APP["Android Kotlin · iOS Swift · Web PWA"]
```

---

### 3. Bill of Materials (BOM)

| # | Component | Recommended Spec | Role |
| :--- | :--- | :--- | :--- |
| 1 | **ESP32-S3-DevKitC-1 N16R8** | 16 MB Flash + 8 MB OPI PSRAM | Main MCU running K-Line engine, IMA-ADPCM + Biquad DSP audio, BLE 5.0 & Wi-Fi AP |
| 2 | **L9637D Transceiver IC** | ISO 9141 / ISO 14230-4 K-Line | **Single communication gateway** reading all ECU sensors, switches, Smartkey ID & DTCs |
| 3 | **Pull-up Resistor & Level Divider** | `510 Ω` (0.5W) K-Line pull-up; `10kΩ / 20kΩ` divider | Maintains clean `10400 baud` waveform and steps L9637D 5V `RX` down to `3.3V` for `GPIO 16` |
| 4 | **MAX98357A I2S Amplifier** | 3W Class-D mono DAC | Outputs 24 kHz digital audio over I2S DMA |
| 5 | **Full-Range Speaker** | `4 Ω – 3 W` or `8 Ω – 3 W` | Plays voice greetings, warnings, and custom WAV slots |
| 6 | **HXD Passive Piezo Buzzer** | ~`2.7 kHz` passive piezo | Plays multi-tone Smartkey chirps, shift ticks, overheat/low-battery alarms & C4 horn |
| 7 | **DC-DC Buck Converter (12V → 5V)** | `9–24V` in, `5V 3A` out | Steps switched `+12V ACC` down to 5V for ESP32-S3 & MAX98357A |
| 8 | **Power Filtering & Fuse** | `1000 µF / 16–25V` cap, `100nF` decoupling caps, `1–2A` fuse | Filters ignition transients and prevents speaker brownouts |
| 9 | **Honda 4-Pin Red DLC Connector** | Sumitomo MT090 4P male plug | Direct plug-and-play connection to Honda diagnostic port |

---

### 4. Pinout & Wiring Guide (Zero Extra Bike Wires)

| ESP32-S3 Pin | Firmware Macro | Direction | Connected To | Notes |
| :--- | :--- | :--- | :--- | :--- |
| **`GPIO 16`** | `RX_PIN` | Input | **L9637D `RX` (Pin 1)** via divider | **MUST** divide 5V down to `3.3V` (`10kΩ` series + `20kΩ` to GND) |
| **`GPIO 17`** | `TX_PIN` | Output | **L9637D `TX` (Pin 4)** | Drives Honda `0x72` / KWP2000 wake-up & frames |
| **`GPIO 4`** | `I2S_LRC_PIN` | Output | **MAX98357A `LRC`** | Word Select (`24 kHz`) |
| **`GPIO 8`** | `I2S_BCLK_PIN` | Output | **MAX98357A `BCLK`** | Bit Clock |
| **`GPIO 5`** | `I2S_DIN_PIN` | Output | **MAX98357A `DIN`** | Processed 16-bit PCM stream |
| **`GPIO 1`** | `BUZZER_PIN` | Output | **HXD Buzzer `+`** (`-` to `GND`) | Multi-tone PWM (`1500–3400 Hz`) |
| **`GPIO 0`** | `BTN_BOOT_PIN` | Input Pull-up | **Onboard `BOOT` Button** | 1x click: cycle tracks · 2x click: Stealth Mode · Hold `>= 2.5s`: Wi-Fi OTA |
| **`5V` & `GND`** | Power | Power | **Buck `5V` Out** & Common `GND` | Place `1000 µF` capacitor across `5V–GND` near MAX98357A |

- **Honda 4-Pin DLC** *(verify polarity with a multimeter first)*:
  - `+12V ACC` → `1–2A` fuse → Buck `IN+`, L9637D Pin 3 (`VS`), and `510 Ω` pull-up to Pin 6 (`K`).
  - `GND` → Common ground (`Buck IN-`, `ESP32 GND`, L9637D Pin 5 `GND`, `MAX98357A GND`, `Buzzer -`).
  - `K-Line` → L9637D Pin 6 (`K`).
  - `SCS` → Leave unconnected.
- **L9637D Pin 7 (`VDD`)** connects to `+5V` (with `100nF` decoupling cap to `GND`).

---

### 5. Complete 4-Group Honda K-Line Protocol Coverage

| Group | K-Line Table / Command | Decoded Signals |
| :--- | :--- | :--- |
| **1. Realtime Live Data** | **Table `0x17`** *(fallback `0x11`)* @ 5–10 Hz | RPM, Vehicle Speed (`VSS`), TPS (`%` & `0.45–4.5V`), ECT (`°C` & `V`), IAT (`°C` & `V`), MAP (`kPa` & `V`), Injector Pulse Width (`ms`), Ignition Timing (`°BTDC`), O2 Sensor (`0.1–0.9V`), Fuel Trim (`STFT`/`LTFT`), System Battery Voltage (`V`) |
| **2. Switches & I/O Flags** | **Tables `0x17` & `0x10`** *(fallback `0xD1`)* | Side Stand Switch, Front/Rear Brake Switch, Starter Button, Idling Stop Handlebar Switch & ECM Active State, Fuel Pump Relay, ACG Starter Signal, MIL / Check Engine status |
| **3. Smartkey & ECU ID** | **Tables `0x00` & `0xD0`** | `ECM ID` (`0x00`, required for Smartkey SCU synchronization) and `ECU Part Number / Calibration ID` (`0xD0`, e.g., `38770-K2Z-...`) |
| **4. Diagnostics & DTCs** | **Tables `0x74`, `0x73` & Cmd `0x60`** | Current DTCs (`0x74` → `C:XX-YY`, e.g., `07-02` ECT, `08-01` TPS, `52-01` CKP), History/Stored DTCs (`0x73` → `H:XX-YY`), Clear Memory (`0x72 0x04 0x60 0x2A`) |

---

### 6. Automated GitHub Actions Builds & Local Flash

Every push to `main` runs [`.github/workflows/build-all.yml`](.github/workflows/build-all.yml) and publishes `motodash-android-debug.apk`, `motodash-ios-unsigned.ipa`, and `AirBlade_Dashboard_v3.0.bin` to **GitHub Releases (`v3.0-latest`)**.

```bash
arduino-cli compile --fqbn "esp32:esp32:esp32s3:FlashSize=16M,PSRAM=opi,PartitionScheme=app3M_fat9M_16MB" firmware/AirBlade_Dashboard
arduino-cli upload -p COM3 --fqbn "esp32:esp32:esp32s3:FlashSize=16M,PSRAM=opi,PartitionScheme=app3M_fat9M_16MB" firmware/AirBlade_Dashboard
```
