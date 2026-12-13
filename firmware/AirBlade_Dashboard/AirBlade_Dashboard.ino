#include <Arduino.h>
#if defined(ESP_ARDUINO_VERSION_MAJOR) && (ESP_ARDUINO_VERSION_MAJOR >= 4)
#define USE_ESP32_BLE_V4 1
#include <BLE.h>
#else
#define USE_ESP32_BLE_V4 0
#include <BLEDevice.h>
#include <BLEServer.h>
#include <BLEUtils.h>
#include <BLE2902.h>
#include "esp_bt.h"
#if defined(CONFIG_NIMBLE_ENABLED)
#include "services/gap/ble_svc_gap.h"
#elif defined(CONFIG_BLUEDROID_ENABLED)
#include "esp_gap_ble_api.h"
#endif
#endif
#include <Preferences.h>
#include <math.h>
#include "soc/soc.h"             // Vo hieu hoa Brownout Detector
#include "soc/rtc_cntl_reg.h"    // Thanh ghi nguon RTC
#include "driver/i2s_std.h"      // I2S DMA phan cung ESP32-S3 cho MAX98357A
#include "driver/gpio.h"
#include "esp_rom_gpio.h"
#include "soc/gpio_sig_map.h"
#include "audio_tracks_adpcm.h"  // 5 Ban Am Thanh 24kHz IMA-ADPCM 4-bit (0% Clipping, 4:1 Compression)
#include <FS.h>
#include <FFat.h>
#include <Update.h>
#include <WiFi.h>
#include <WebServer.h>
#include <DNSServer.h>

// Phien ban Firmware (30 = v3.0 DSP Pro + ADPCM + Max Telemetry + Wi-Fi Control Center)
#define FW_VERSION             30

// --- BLE UUIDs ---
#define SERVICE_UUID           "4fafc201-1fb5-459e-8fcc-c5c9c331914b"
#define CHAR_UUID_TELEMETRY    "beb5483e-36e1-4688-b7f5-ea07361b26a8"
#define CHAR_UUID_DTC          "d7e8f9a0-1b2c-4d3e-8f4a-5b6c7d8e9f0a"
#define CHAR_UUID_CONTROL      "aab1c2d3-e4f5-4a6b-8c7d-1e2f3a4b5c6d"
#define CHAR_UUID_AUDIO_DATA   "b2c3d4e5-f6a7-4b8c-9d0e-1f2a3b4c5d6e"

// --- BLE Control Commands ---
#define CMD_C4                 0x43 // 'C' -- lenh troll / coi hoi tu app
#define CMD_CLEAR_DTC          0x44 // 'D' -- xoa ma loi ECU that qua Mode 0x04 (deferred in loop)
#define CMD_SET_SOUND          0x53 // 'S' -- cai dat bat/tat am thanh (8-bit bitmask)
#define CMD_AUDIO_START        0x55 // 'U' -- bat dau upload WAV tuy chinh [0x55, size0..3, opt slot 0..2]
#define CMD_AUDIO_END          0x45 // 'E' -- ket thuc upload WAV tuy chinh
#define CMD_AUDIO_USE_DEFAULT  0x58 // 'X' -- quay ve nhac mac dinh (PROGMEM)
#define CMD_SELECT_BOOT_TRACK  0x42 // 'B' -- chon nhac khoi dong (0..2, 0xFE=custom, 0xFF=tat)
#define CMD_SELECT_WARN_TRACK  0x57 // 'W' -- chon canh bao quen tat khoa (3,4,5=beep, 0xFE=custom, 0xFF=tat)
#define CMD_PLAY_TRACK         0x50 // 'P' -- phat thu track (0..4, 5=beep, 255=-1 boot, 254=-2 warn, 253=-3 horn)
#define CMD_SET_VOLUME         0x56 // 'V' -- doi muc am luong loa I2S (0..4)
#define CMD_SET_BLE_NAME       0x4E // 'N' -- doi ten Bluetooth ESP32 (luu NVS)
#define CMD_OTA_START          0x4F // 'O' -- bat dau nhan Firmware OTA qua BLE [0x4F, size0..3]
#define CMD_OTA_END            0x5A // 'Z' -- ket thuc & ghi Flash Firmware OTA qua BLE
#define CMD_OTA_ABORT          0x41 // 'A' -- huy cap nhat BLE OTA
#define CMD_WIFI_OTA           0x59 // 'Y' -- bat/tat Wi-Fi Control Center & OTA (HONDA_AB125_OTA)
#define CMD_SET_DSP            0x46 // 'F' -- doi DSP EQ profile (0=Trunk, 1=Clear, 2=Warm, 3=Bypass)
#define CMD_SET_STEALTH        0x4D // 'M' -- bat/tat Stealth Mode (im lang dem)
#define CMD_SET_THRESHOLDS     0x54 // 'T' -- cau hinh nguong [0x54, shiftHi, shiftLo, spd, ect, vLo10, vHi10]
#define CMD_RESET_PEAKS        0x52 // 'R' -- dat lai cac gia tri dinh trong phien
#define CMD_REQ_CONFIG         0x51 // 'Q' -- yeu cau ESP32 gui JSON config qua CHAR_CONTROL
#define CMD_AUDIO_DEL_SLOT     0x4B // 'K' -- xoa slot WAV tuy chinh (0..2)

// Sound Flags Bitmask (8-bit, tuong thich nguoc 6-bit cu)
#define SOUND_FLAG_BOOT_MUSIC    0x01
#define SOUND_FLAG_CONN_SOUND    0x02
#define SOUND_FLAG_SHIFT_WARN    0x04
#define SOUND_FLAG_SPEED_WARN    0x08
#define SOUND_FLAG_ECT_WARN      0x10
#define SOUND_FLAG_IGNITION_WARN 0x20
#define SOUND_FLAG_BATT_WARN     0x40
#define SOUND_FLAG_COLD_WARN     0x80
#define SOUND_FLAG_ALL           0xFF

// Audio Priority Levels
#define PRIO_NORMAL   1
#define PRIO_HIGH     2
#define PRIO_CRITICAL 3

// Custom WAV Slots
#define CUSTOM_SLOT_BOOT  0
#define CUSTOM_SLOT_WARN  1
#define CUSTOM_SLOT_HORN  2
#define CUSTOM_SLOT_COUNT 3
const char* CUSTOM_SLOT_PATHS[CUSTOM_SLOT_COUNT] = { "/boot.wav", "/warn.wav", "/horn.wav" };
#define MAX_CUSTOM_WAV_BYTES (1024 * 1024) // Toi da 1MB moi slot tren 9MB FFat

Preferences soundPrefs;
uint8_t soundConfig = SOUND_FLAG_ALL;
String bleDeviceName = "HONDA AB125 Lor";

#if USE_ESP32_BLE_V4
BLEServer bleServer;
BLECharacteristic charTelemetry;
BLECharacteristic charDTC;
BLECharacteristic charControl;
BLECharacteristic charAudioData;
#else
BLEServer* pServer = NULL;
BLECharacteristic* pCharTelemetry = NULL;
BLECharacteristic* pCharDTC = NULL;
BLECharacteristic* pCharControl = NULL;
BLECharacteristic* pCharAudioData = NULL;
#endif
bool deviceConnected = false;

// StatusFlags (byte 10 cua goi telemetry)
#define STATUS_FLAG_ECU_CONNECTED 0x01
#define STATUS_FLAG_DTC_PRESENT   0x02
#define STATUS_FLAG_WIFI_OTA_ON   0x04

// --- Bien trang thai BLE OTA & Wi-Fi Control Center ---
#define MAX_OTA_FW_BYTES 3145728UL
uint8_t* otaPsramBuf = NULL;
volatile uint32_t otaExpectedSize = 0;
volatile uint32_t otaReceivedSize = 0;
volatile bool otaInProgress = false;
volatile bool otaCommitPending = false;
volatile bool otaStreamingMode = false;
volatile unsigned long otaLastChunkMs = 0;

WebServer* otaWebServer = NULL;
volatile bool wifiOtaTogglePending = false;
volatile int wifiOtaRequestedState = -1;
bool wifiOtaActive = false;
unsigned long wifiOtaStartedAt = 0;
const unsigned long WIFI_OTA_TIMEOUT_MS = 5UL * 60UL * 1000UL;
#define WIFI_OTA_SSID "HONDA_AB125_OTA"

// Hardware Serial cho K-Line (L9637D) - 100% du lieu doc qua duy nhat K-Line DLC 4 chan
#define RX_PIN 16
#define TX_PIN 17

// --- CAU HINH LOA I2S MAX98357A ---
#define I2S_LRC_PIN   4
#define I2S_BCLK_PIN  8
#define I2S_DIN_PIN   5
#define BTN_BOOT_PIN  0

i2s_chan_handle_t i2s_tx_handle = NULL;
bool i2sChannelEnabled = false;
volatile bool i2sStopRequested = false;
volatile bool i2sCurrentlyPlaying = false;
volatile uint8_t currentPlayingPrio = 0;

struct AudioRequest {
  int8_t trackId;   // 0..4 builtin, -1..-3 custom slot 0..2
  uint8_t priority;
};
QueueHandle_t audioQueue = NULL;
SemaphoreHandle_t wavBufMutex = NULL;

int i2sVolIdx = 0; // 0: 135%, 1: 200%, 2: 100%, 3: 50%, 4: 0%
const int32_t I2S_VOL_MULT[5] = { 345, 512, 256, 128, 0 };
const char*   I2S_VOL_NAME[5] = { "135% (Chuan To & Ro)", "200% (Sieu Xuyen Cop)", "100% (Vua phai)", "50% (Nho)", "0% (TAT HAN LOA)" };

int dspProfile = 0; // 0: Trunk Punch, 1: Crystal Clear, 2: Warm Night, 3: Raw Bypass
const char* DSP_PROFILE_NAME[4] = { "Xuyen Cop (HPF 260Hz + Voice)", "Trong Treo (HPF 200Hz + Crisp)", "Em Diu Dem (Warm 6.5kHz LPF)", "Raw Bypass" };
bool stealthMode = false;

uint8_t selectedBootTrack = TRACK_BOOT_OKAERINASAI; // 0..2
uint8_t selectedWarnTrack = TRACK_WARN_VI;          // 3, 4, 5 (beep only)
bool useCustomBootMusic = false;
bool useCustomWarnMusic = false;
uint8_t bootBtnCycleIdx = 0;

// Custom WAV PSRAM shared cache (1MB buffer + FFat backing for 3 slots)
uint8_t* customWavBuf = NULL;
volatile uint32_t customWavSize = 0;
volatile int8_t loadedWavSlot = -1;
volatile uint8_t uploadTargetSlot = CUSTOM_SLOT_BOOT;
volatile uint32_t uploadExpectedSize = 0;
volatile uint32_t uploadReceivedSize = 0;
volatile bool uploadInProgress = false;
volatile bool saveCustomWavPending = false;
volatile int8_t deleteSlotPending = -1;
bool slotHasFile[CUSTOM_SLOT_COUNT] = { false, false, false };
bool ffatMounted = false;
uint32_t currentI2sRate = 24000;

// Deferred loop flags
volatile bool clearDtcPending = false;
volatile bool configNotifyPending = false;

// --- Configurable NVS Thresholds ---
uint16_t cfgShiftRpm     = 9000; // 5000..14000
uint8_t  cfgSpeedWarnKmh = 80;   // 40..160
int8_t   cfgEctWarnC     = 105;  // 85..125
uint8_t  cfgVoltLow10    = 118;  // 11.8V (105..124)
uint8_t  cfgVoltHigh10   = 152;  // 15.2V (145..165)

struct WavInfo {
  bool valid;
  uint32_t sampleRate;
  uint16_t channels;
  uint16_t bitsPerSample;
  uint32_t dataOffset;
  uint32_t dataBytes;
};

// --- Forward Declarations ---
void initI2SAudio();
void triggerTrackAudio(int trackId, uint8_t prio = PRIO_HIGH);
void triggerBootAudio();
void triggerWarnAudio();
void triggerHornAudio();
void triggerDoMixiAudio();
void stopDoMixiAudio();
void checkBootButtonAudio();
void handleDeferredTasks();
void publishConfigJson();
void refreshCustomSlotFlags();

// --- Coi Bao HXD (GPIO 1) ---
#define BUZZER_PIN 1
#define BUZZER_TONE_HZ 2700

void buzzerTone(uint16_t freqHz);
void buzzerOn();
void buzzerOff();

// Boot Piezo Melody (tat khi dung Loa I2S)
#define BOOT_SOUND_MODE 0
#define BOOT_JINGLE_DELAY_MS 800
bool bootJinglePlayed = false;
volatile unsigned long bleConnectedAt = 0;

struct MelodyNote { float freqHz; uint16_t durationMs; };
const MelodyNote BOOT_MELODY[] = {};
const int BOOT_MELODY_LEN = 0;
int melodyIdx = -1;
unsigned long melodyNoteStart = 0;
volatile bool melodyPlaying = false;

enum PendingConnEvent { PENDING_NONE, PENDING_CONNECT, PENDING_DISCONNECT };
volatile PendingConnEvent pendingConnEvent = PENDING_NONE;
void fireConnectSound();
void fireDisconnectSound();
void firePendingConnEvent();

// --- Multi-Tone Non-Blocking Beeper ---
struct BeepStep { uint16_t freqHz; uint16_t onMs; uint16_t offMs; };
const int BEEP_QUEUE_CAP = 12;
BeepStep beepQueue[BEEP_QUEUE_CAP];
int beepQueueLen = 0;
int beepQueueIdx = 0;
unsigned long beepStepStart = 0;
bool beepOn = false;
bool beepActive = false;

const BeepStep BEEP_CONNECT[]        = {{2200, 45, 35}, {2700, 75, 0}};
const int BEEP_CONNECT_LEN = 2;
const BeepStep BEEP_DISCONNECT[]     = {{2400, 35, 30}, {1800, 50, 0}};
const int BEEP_DISCONNECT_LEN = 2;
const BeepStep BEEP_SHIFT_TICK[]     = {{3100, 35, 0}};
const int BEEP_SHIFT_TICK_LEN = 1;
const BeepStep BEEP_SPEED_WARN[]     = {{2700, 55, 50}, {2700, 55, 0}};
const int BEEP_SPEED_WARN_LEN = 2;
const BeepStep BEEP_ECT_OVERHEAT[]   = {{2700, 120, 40}, {3300, 120, 40}, {2700, 150, 0}};
const int BEEP_ECT_OVERHEAT_LEN = 3;
const BeepStep BEEP_BATT_WARN[]      = {{1800, 90, 60}, {1500, 90, 60}, {1800, 110, 0}};
const int BEEP_BATT_WARN_LEN = 3;
const BeepStep BEEP_WARMUP_READY[]   = {{2000, 45, 35}, {2600, 65, 0}};
const int BEEP_WARMUP_READY_LEN = 2;
const BeepStep BEEP_STEALTH_ON[]     = {{1600, 35, 0}};
const int BEEP_STEALTH_ON_LEN = 1;
const BeepStep BEEP_STEALTH_OFF[]    = {{2400, 35, 30}, {2900, 55, 0}};
const int BEEP_STEALTH_OFF_LEN = 2;
const BeepStep BEEP_GUNDAM_COCKPIT[] = {{2900, 35, 40}, {2900, 35, 40}, {3400, 75, 0}};
const int BEEP_GUNDAM_COCKPIT_LEN = 3;
#define TRACK_WARN_BEEP_ONLY 5
const BeepStep BEEP_SMARTKEY_POLITE[]= {{2700, 45, 75}, {2700, 45, 0}};
const int BEEP_SMARTKEY_POLITE_LEN = 2;
const BeepStep BEEP_PRE_WARN_TICK[]  = {{2500, 28, 0}};
const int BEEP_PRE_WARN_TICK_LEN = 1;
const BeepStep BEEP_IGNITION_WARN[]  = {{2700, 260, 160}, {3100, 260, 160}, {2700, 260, 0}};
const int BEEP_IGNITION_WARN_LEN = 3;
const BeepStep BEEP_OTA_SUCCESS[]    = {{2000, 60, 30}, {2500, 60, 30}, {3000, 100, 0}};
const int BEEP_OTA_SUCCESS_LEN = 3;
const BeepStep BEEP_C4[] = {
  {2700, 250, 250}, {2700, 250, 250}, {2850, 180, 180}, {2850, 180, 180},
  {3000, 130, 130}, {3100, 90, 90}, {3200, 70, 70}, {3300, 55, 55},
  {2200, 650, 0},
};
const int BEEP_C4_LEN = 9;

void queueBeeps(const BeepStep* steps, int len, bool forceCritical = false);
void updateBeeper();
void startBootMelody();
void updateMelody();
void updateBootJingle();
void updateIgnitionWarning();
int readDTCs();
String decodeDTC(uint8_t a, uint8_t b);
void clearDTCs();
void sendTelemetryPacket();

// --- K-Line (KWP2000 / Honda 0x72) ---
#define K_LINE_BAUD 10400
#define ECU_TARGET_ADDR 0x33
#define TESTER_ADDR     0xF1
HardwareSerial KLineSerial(1);

bool ecuConnected = false;
unsigned long lastConnectAttempt = 0;
const unsigned long CONNECT_RETRY_MS = 2000;

unsigned long lastFastPoll = 0;
unsigned long lastSlowPoll = 0;
const unsigned long FAST_POLL_INTERVAL_MS = 100;
const unsigned long SLOW_POLL_INTERVAL_MS = 1500;
const unsigned long DTC_POLL_INTERVAL_MS = 10000;
unsigned long lastDtcPoll = 0;
int consecutiveFastFail = 0;
const int MAX_CONSECUTIVE_FAST_FAIL = 5;

#define MAX_DTC 8
String currentDTCs[MAX_DTC];
int currentDTCCount = 0;

// --- Smart Ignition Warning ---
#define IGNITION_WARN_MS             (2UL * 60UL * 1000UL)
#define IGNITION_WARN_SIDESTAND_MS   (60UL * 1000UL)
#define IGNITION_WARN_IDLING_STOP_MS (5UL * 60UL * 1000UL)
#define IGNITION_WARN_BLE_AWAY_MS    (45UL * 1000UL)
#define IGNITION_WARN_REPEAT_MS      (60UL * 1000UL)
#define IGNITION_WARN_MAX_COUNT      2
unsigned long engineOffSince = 0;
bool engineOffTimerActive = false;
unsigned long lastIgnitionWarn = 0;
int ignitionWarnCount = 0;
bool ignitionWarnSnoozed = false;
bool everBleConnected = false;
unsigned long bleDisconnectedAt = 0;
uint8_t idleBaseTPS = 0xFF;
bool wasEngineRunning = false;
unsigned long lowRpmZeroSpeedSince = 0;
bool inferredIdlingStop = false;

// --- Core & Extended ECU Telemetry ---
uint16_t currentRPM = 0;
uint8_t  currentSpeed = 0;
int8_t   currentECT = 0;
uint8_t  currentTPS = 0;
float    currentVolt = 12.5f;
int8_t   currentIAT = 0;
float    currentO2Voltage = 0.0f;

uint8_t  currentEngineLoad = 0;
uint8_t  currentMAP = 0;
int8_t   currentIgnitionTiming = 0;
uint16_t currentInjectorTi = 0;
uint16_t currentRunTime = 0;
uint8_t  currentMotorcycleSwitches = 0;

// Max OBD-II / Honda-72 Extra Telemetry (v3.0)
int8_t   currentSTFT = 0;
int8_t   currentLTFT = 0;
uint8_t  currentBaro = 101;
uint8_t  currentFuelSysStatus = 0;
uint32_t supportedPids00 = 0;
uint32_t supportedPids20 = 0;
uint32_t supportedPids40 = 0;
bool     pidDiscoveryDone = false;
String   ecuIdHex = "";
String   ecuPartNumber = "";
float    tpsVolt = 0.0f;
float    ectVolt = 0.0f;
float    iatVolt = 0.0f;
float    mapVolt = 0.0f;

// Session Peaks & Health Flags
uint16_t tripPeakRpm = 0;
uint8_t  tripMaxSpeed = 0;
int8_t   tripMaxEct = -40;
float    tripMinVolt = 99.0f;
float    tripMaxVolt = 0.0f;
uint8_t  healthFlags = 0; // b0:Stealth, b1:LowBatt, b2:ChargeFault, b3:ColdEng, b4:WarmReady, b5:Overheat, b6:Honda72, b7:PidDisc

static bool honda72Supported = false;
static uint8_t activeHonda72Table = 0x11;

bool forceResendData = true;
unsigned long forceResendUntil = 0;

// ============================================================
//  BLE SHARED EVENT HANDLERS & TRANSPORT WRAPPERS
// ============================================================
void handleBleConnect(uint32_t connCount) {
  deviceConnected = true;
  everBleConnected = true;
  bleConnectedAt = millis();
  forceResendData = true;
  forceResendUntil = millis() + 7000;
  configNotifyPending = true;
  if (engineOffTimerActive && ignitionWarnCount > 0) {
    stopDoMixiAudio();
    beepActive = false;
    buzzerOff();
  }
  Serial.printf("App da ket noi BLE! (Clients: %u)\n", connCount);
  if (melodyPlaying) {
    pendingConnEvent = PENDING_CONNECT;
  } else {
    fireConnectSound();
  }
}

void handleBleDisconnect(uint32_t connCount) {
  deviceConnected = (connCount > 0);
  if (!deviceConnected) {
    bleDisconnectedAt = millis();
  }
  Serial.printf("Thiet bi ngat ket noi BLE! (Con lai: %u)\n", connCount);
  if (melodyPlaying) {
    pendingConnEvent = PENDING_DISCONNECT;
  } else {
    fireDisconnectSound();
  }
}

void blePublishControl(const String& json) {
#if USE_ESP32_BLE_V4
  if (!charControl) return;
  charControl.setValue(json.c_str());
  if (deviceConnected) charControl.notify();
#else
  if (!pCharControl) return;
  pCharControl->setValue(json.c_str());
  if (deviceConnected) pCharControl->notify();
#endif
}

void bleSendTelemetry(const uint8_t* pkt, size_t len) {
#if USE_ESP32_BLE_V4
  if (!charTelemetry) return;
  charTelemetry.setValue(pkt, len);
  charTelemetry.notify();
#else
  if (!pCharTelemetry) return;
  pCharTelemetry->setValue((uint8_t*)pkt, len);
  pCharTelemetry->notify();
#endif
}

void bleSendDtc(const String& joined) {
#if USE_ESP32_BLE_V4
  if (!charDTC) return;
  charDTC.setValue(joined.c_str());
  charDTC.notify();
#else
  if (!pCharDTC) return;
  pCharDTC->setValue(joined.c_str());
  pCharDTC->notify();
#endif
}

#if !USE_ESP32_BLE_V4
class MyServerCallbacks: public BLEServerCallbacks {
  void onConnect(BLEServer* pSrv) {
    handleBleConnect(pSrv->getConnectedCount());
    BLEDevice::startAdvertising();
  }
  void onDisconnect(BLEServer* pSrv) {
    handleBleDisconnect(pSrv->getConnectedCount());
    BLEDevice::startAdvertising();
  }
};
#endif

// ============================================================
//  MULTI-TONE HXD BUZZER ENGINE (GPIO 1)
// ============================================================
void buzzerTone(uint16_t freqHz) {
  if (freqHz == 0) ledcWriteTone(BUZZER_PIN, 0);
  else ledcWriteTone(BUZZER_PIN, freqHz);
}
void buzzerOn()  { ledcWriteTone(BUZZER_PIN, BUZZER_TONE_HZ); }
void buzzerOff() { ledcWriteTone(BUZZER_PIN, 0); }

void queueBeeps(const BeepStep* steps, int len, bool forceCritical) {
  if (len <= 0) return;
  if (stealthMode && !forceCritical) return;
  for (int i = 0; i < len && i < BEEP_QUEUE_CAP; i++) beepQueue[i] = steps[i];
  beepQueueLen = min(len, BEEP_QUEUE_CAP);
  beepQueueIdx = 0;
  beepStepStart = millis();
  beepOn = true;
  beepActive = true;
  buzzerTone(beepQueue[0].freqHz);
}

void updateBeeper() {
  if (!beepActive) return;
  unsigned long elapsed = millis() - beepStepStart;
  const BeepStep &step = beepQueue[beepQueueIdx];
  if (beepOn) {
    if (elapsed >= step.onMs) {
      buzzerOff();
      beepOn = false;
      beepStepStart = millis();
    }
  } else if (elapsed >= step.offMs) {
    beepQueueIdx++;
    if (beepQueueIdx >= beepQueueLen) {
      beepActive = false;
      return;
    }
    beepOn = true;
    beepStepStart = millis();
    buzzerTone(beepQueue[beepQueueIdx].freqHz);
  }
}

// ============================================================
//  REAL-TIME BIQUAD DSP + IMA-ADPCM + RIFF WAV PARSER
// ============================================================
static const int8_t IMA_INDEX_TABLE[16] = {
  -1, -1, -1, -1, 2, 4, 6, 8,
  -1, -1, -1, -1, 2, 4, 6, 8
};

static const int16_t IMA_STEP_TABLE[89] = {
  7, 8, 9, 10, 11, 12, 13, 14, 16, 17,
  19, 21, 23, 25, 28, 31, 34, 37, 41, 45,
  50, 55, 60, 66, 73, 80, 88, 97, 107, 118,
  130, 143, 157, 173, 190, 209, 230, 253, 279, 307,
  337, 371, 408, 449, 494, 544, 598, 658, 724, 796,
  876, 963, 1060, 1166, 1282, 1411, 1552, 1707, 1878, 2066,
  2272, 2499, 2749, 3024, 3327, 3660, 4026, 4428, 4871, 5358,
  5894, 6484, 7132, 7845, 8630, 9493, 10442, 11487, 12635, 13899,
  15289, 16818, 18500, 20350, 22385, 24623, 27086, 29794, 32767
};

struct ImaState {
  int32_t predictor;
  int8_t stepIndex;
  void reset() { predictor = 0; stepIndex = 0; }
  inline int16_t decodeNibble(uint8_t nib) {
    int32_t step = IMA_STEP_TABLE[stepIndex];
    int32_t diff = step >> 3;
    if (nib & 4) diff += step;
    if (nib & 2) diff += step >> 1;
    if (nib & 1) diff += step >> 2;
    if (nib & 8) predictor -= diff;
    else predictor += diff;
    if (predictor > 32767) predictor = 32767;
    else if (predictor < -32768) predictor = -32768;
    stepIndex += IMA_INDEX_TABLE[nib & 0x0F];
    if (stepIndex < 0) stepIndex = 0;
    else if (stepIndex > 88) stepIndex = 88;
    return (int16_t)predictor;
  }
};

struct BiquadFilter {
  float b0 = 1.0f, b1 = 0.0f, b2 = 0.0f, a1 = 0.0f, a2 = 0.0f;
  float z1 = 0.0f, z2 = 0.0f;
  void reset() { z1 = 0.0f; z2 = 0.0f; }
  void setIdentity() { b0 = 1.0f; b1 = 0.0f; b2 = 0.0f; a1 = 0.0f; a2 = 0.0f; reset(); }
  void setHighPass(float fs, float fc, float q = 0.7071f) {
    float w0 = 2.0f * (float)M_PI * fc / fs;
    float cosw = cosf(w0), alpha = sinf(w0) / (2.0f * q);
    float a0 = 1.0f + alpha;
    b0 = ((1.0f + cosw) * 0.5f) / a0;
    b1 = (-(1.0f + cosw)) / a0;
    b2 = ((1.0f + cosw) * 0.5f) / a0;
    a1 = (-2.0f * cosw) / a0;
    a2 = (1.0f - alpha) / a0;
    reset();
  }
  void setLowPass(float fs, float fc, float q = 0.7071f) {
    float w0 = 2.0f * (float)M_PI * fc / fs;
    float cosw = cosf(w0), alpha = sinf(w0) / (2.0f * q);
    float a0 = 1.0f + alpha;
    b0 = ((1.0f - cosw) * 0.5f) / a0;
    b1 = (1.0f - cosw) / a0;
    b2 = ((1.0f - cosw) * 0.5f) / a0;
    a1 = (-2.0f * cosw) / a0;
    a2 = (1.0f - alpha) / a0;
    reset();
  }
  void setPeaking(float fs, float fc, float q, float gainDb) {
    float A = powf(10.0f, gainDb / 40.0f);
    float w0 = 2.0f * (float)M_PI * fc / fs;
    float cosw = cosf(w0), alpha = sinf(w0) / (2.0f * q);
    float a0 = 1.0f + alpha / A;
    b0 = (1.0f + alpha * A) / a0;
    b1 = (-2.0f * cosw) / a0;
    b2 = (1.0f - alpha * A) / a0;
    a1 = (-2.0f * cosw) / a0;
    a2 = (1.0f - alpha / A) / a0;
    reset();
  }
  inline float process(float x) {
    float y = b0 * x + z1;
    z1 = b1 * x - a1 * y + z2;
    z2 = b2 * x - a2 * y;
    return y;
  }
};

struct DspChain {
  BiquadFilter stage1;
  BiquadFilter stage2;
  float limEnv = 0.0f;
  bool bypassBiquad = false;
  float outScale = 1.0f;
  uint32_t lastRate = 0;
  int lastProfile = -1;

  void configure(uint32_t sr, int profile) {
    if (sr == lastRate && profile == lastProfile) {
      stage1.reset();
      stage2.reset();
      limEnv = 0.0f;
      return;
    }
    lastRate = sr;
    lastProfile = profile;
    limEnv = 0.0f;
    float fs = (float)sr;
    if (profile == 0) { // Trunk Punch
      bypassBiquad = false;
      stage1.setHighPass(fs, 260.0f);
      stage2.setPeaking(fs, 2600.0f, 1.0f, 3.5f);
      outScale = 1.0f;
    } else if (profile == 1) { // Crystal Clear
      bypassBiquad = false;
      stage1.setHighPass(fs, 200.0f);
      stage2.setPeaking(fs, 3000.0f, 1.0f, 1.5f);
      outScale = 0.96f;
    } else if (profile == 2) { // Warm Night
      bypassBiquad = false;
      stage1.setHighPass(fs, 160.0f);
      stage2.setLowPass(fs, min(6500.0f, fs * 0.42f));
      outScale = 0.78f;
    } else { // Raw Bypass
      bypassBiquad = true;
      stage1.setIdentity();
      stage2.setIdentity();
      outScale = 1.0f;
    }
  }

  inline int16_t processSample(int16_t raw, float volGain, float fadeGain) {
    float x = (float)raw;
    if (!bypassBiquad) {
      x = stage1.process(x);
      x = stage2.process(x);
    }
    x *= volGain * outScale * fadeGain;
    float ax = fabsf(x);
    if (ax > limEnv) limEnv += (ax - limEnv) * 0.25f;
    else limEnv += (ax - limEnv) * 0.0012f;
    const float ceilLevel = 30200.0f;
    if (limEnv > ceilLevel) {
      x *= (ceilLevel / limEnv);
    }
    if (x > 32500.0f) x = 32500.0f;
    else if (x < -32500.0f) x = -32500.0f;
    return (int16_t)x;
  }
};

static bool parseWavHeader(const uint8_t* buf, uint32_t len, WavInfo& info) {
  info = { false, 16000, 1, 16, 44, 0 };
  if (!buf || len < 44) return false;
  if (memcmp(buf, "RIFF", 4) != 0 || memcmp(buf + 8, "WAVE", 4) != 0) return false;

  uint32_t pos = 12;
  bool foundFmt = false;
  bool foundData = false;
  uint16_t audioFormat = 0;

  while (pos + 8 <= len) {
    uint32_t chunkSize = (uint32_t)buf[pos + 4] |
                         ((uint32_t)buf[pos + 5] << 8) |
                         ((uint32_t)buf[pos + 6] << 16) |
                         ((uint32_t)buf[pos + 7] << 24);
    if (memcmp(buf + pos, "fmt ", 4) == 0 && pos + 8 + 16 <= len) {
      const uint8_t* f = buf + pos + 8;
      audioFormat = (uint16_t)f[0] | ((uint16_t)f[1] << 8);
      info.channels = (uint16_t)f[2] | ((uint16_t)f[3] << 8);
      info.sampleRate = (uint32_t)f[4] | ((uint32_t)f[5] << 8) | ((uint32_t)f[6] << 16) | ((uint32_t)f[7] << 24);
      info.bitsPerSample = (uint16_t)f[14] | ((uint16_t)f[15] << 8);
      foundFmt = true;
    } else if (memcmp(buf + pos, "data", 4) == 0) {
      info.dataOffset = pos + 8;
      uint32_t avail = len - info.dataOffset;
      info.dataBytes = (chunkSize > 0 && chunkSize <= avail) ? chunkSize : avail;
      foundData = true;
      break;
    }
    uint32_t step = 8 + chunkSize + (chunkSize & 1);
    if (step < 8 || pos + step > len) break;
    pos += step;
  }

  if (!foundFmt || !foundData) return false;
  if (audioFormat != 1) return false; // PCM only
  if (info.channels < 1 || info.channels > 2) return false;
  if (info.bitsPerSample != 8 && info.bitsPerSample != 16) return false;
  if (info.sampleRate < 8000 || info.sampleRate > 48000) return false;
  info.valid = (info.dataBytes >= 4);
  return info.valid;
}

static void mirrorI2SDoutPin(int pin) {
  gpio_config_t io_conf = {};
  io_conf.intr_type = GPIO_INTR_DISABLE;
  io_conf.mode = GPIO_MODE_OUTPUT;
  io_conf.pin_bit_mask = (1ULL << pin);
  io_conf.pull_down_en = GPIO_PULLDOWN_DISABLE;
  io_conf.pull_up_en = GPIO_PULLUP_DISABLE;
  gpio_config(&io_conf);
  gpio_set_drive_capability((gpio_num_t)pin, GPIO_DRIVE_CAP_3);
  esp_rom_gpio_connect_out_signal(pin, I2S0O_SD_OUT_IDX, false, false);
}

static void enableI2SChannel(uint32_t rate) {
  if (!i2s_tx_handle) return;
  if (rate < 4000 || rate > 48000) rate = 24000;
  if (i2sChannelEnabled && rate == currentI2sRate) return;
  if (i2sChannelEnabled) {
    i2s_channel_disable(i2s_tx_handle);
    i2sChannelEnabled = false;
  }
  if (rate != currentI2sRate) {
    i2s_std_clk_config_t clk_cfg = I2S_STD_CLK_DEFAULT_CONFIG(rate);
    i2s_channel_reconfig_std_clock(i2s_tx_handle, &clk_cfg);
    currentI2sRate = rate;
  }
  if (i2s_channel_enable(i2s_tx_handle) == ESP_OK) {
    i2sChannelEnabled = true;
  }
}

static void disableI2SChannel() {
  if (i2s_tx_handle && i2sChannelEnabled) {
    i2s_channel_disable(i2s_tx_handle);
    i2sChannelEnabled = false;
  }
}

static bool loadCustomSlotIntoPsram(int8_t slotIdx) {
  if (slotIdx < 0 || slotIdx >= CUSTOM_SLOT_COUNT || !customWavBuf) return false;
  if (loadedWavSlot == slotIdx && customWavSize > 44) return true;
  if (!ffatMounted || !FFat.exists(CUSTOM_SLOT_PATHS[slotIdx])) return false;

  File f = FFat.open(CUSTOM_SLOT_PATHS[slotIdx], FILE_READ);
  if (!f) return false;
  size_t sz = f.size();
  if (sz > 44 && sz <= MAX_CUSTOM_WAV_BYTES) {
    customWavSize = f.read(customWavBuf, sz);
    loadedWavSlot = slotIdx;
    f.close();
    return true;
  }
  f.close();
  return false;
}

static void i2sAudioTask(void* param) {
  static uint32_t dmaBuf[256];
  static DspChain dsp;
  static ImaState ima;
  size_t bytes_written = 0;
  AudioRequest req;

  while (true) {
    if (xQueueReceive(audioQueue, &req, pdMS_TO_TICKS(50)) != pdTRUE) {
      continue;
    }
    if (uploadInProgress || i2sVolIdx == 4) {
      continue;
    }

    int trackToPlay = req.trackId;
    currentPlayingPrio = req.priority;
    i2sStopRequested = false;
    i2sCurrentlyPlaying = true;

    bool played = false;
    uint32_t sampleRate = 24000;

    if (trackToPlay < 0 && trackToPlay >= -CUSTOM_SLOT_COUNT && customWavBuf != NULL) {
      int8_t slotIdx = (int8_t)(-trackToPlay - 1);
      if (wavBufMutex) xSemaphoreTake(wavBufMutex, portMAX_DELAY);
      bool okLoad = loadCustomSlotIntoPsram(slotIdx);
      WavInfo winfo;
      bool validWav = okLoad && parseWavHeader(customWavBuf, customWavSize, winfo);
      if (validWav) {
        sampleRate = winfo.sampleRate;
        uint32_t bytesPerSampleFrame = (winfo.bitsPerSample / 8) * winfo.channels;
        uint32_t totalSamples = winfo.dataBytes / bytesPerSampleFrame;
        const uint8_t* pcmBytes = customWavBuf + winfo.dataOffset;
        enableI2SChannel(sampleRate);
        dsp.configure(sampleRate, dspProfile);

        uint32_t fadeSamples = max<uint32_t>(1, (sampleRate * 12) / 1000);
        uint32_t stopFadeRemaining = 0;
        bool stopping = false;
        uint32_t idx = 0;

        Serial.printf("[I2S WAV] Slot %d (%u Hz, %uch %ubit, %u samples, DSP:%d, Vol:%s)\n",
                      slotIdx, sampleRate, winfo.channels, winfo.bitsPerSample, totalSamples, dspProfile, I2S_VOL_NAME[i2sVolIdx]);

        while (idx < totalSamples && !uploadInProgress) {
          if (i2sStopRequested && !stopping) {
            stopping = true;
            stopFadeRemaining = fadeSamples;
          }
          if (stopping && stopFadeRemaining == 0) break;

          float volGain = (float)I2S_VOL_MULT[i2sVolIdx] / 256.0f;
          uint32_t count = 0;
          while (count < 256 && idx < totalSamples) {
            if (stopping && stopFadeRemaining == 0) break;
            int16_t raw = 0;
            uint32_t byteOff = idx * bytesPerSampleFrame;
            if (winfo.bitsPerSample == 16) {
              int16_t l = (int16_t)((uint16_t)pcmBytes[byteOff] | ((uint16_t)pcmBytes[byteOff + 1] << 8));
              if (winfo.channels == 2) {
                int16_t r = (int16_t)((uint16_t)pcmBytes[byteOff + 2] | ((uint16_t)pcmBytes[byteOff + 3] << 8));
                raw = (int16_t)(((int32_t)l + (int32_t)r) >> 1);
              } else {
                raw = l;
              }
            } else {
              int16_t l = ((int16_t)pcmBytes[byteOff] - 128) << 8;
              if (winfo.channels == 2) {
                int16_t r = ((int16_t)pcmBytes[byteOff + 1] - 128) << 8;
                raw = (int16_t)(((int32_t)l + (int32_t)r) >> 1);
              } else {
                raw = l;
              }
            }

            float fade = 1.0f;
            if (idx < fadeSamples) fade = (float)idx / (float)fadeSamples;
            if (stopping) {
              fade *= (float)stopFadeRemaining / (float)fadeSamples;
              stopFadeRemaining--;
            } else if (totalSamples - idx <= fadeSamples) {
              fade *= (float)(totalSamples - idx) / (float)fadeSamples;
            }

            int16_t outSample = dsp.processSample(raw, volGain, fade);
            uint16_t u16 = (uint16_t)outSample;
            dmaBuf[count++] = ((uint32_t)u16 << 16) | u16;
            idx++;
          }
          if (count > 0) {
            i2s_channel_write(i2s_tx_handle, dmaBuf, count * sizeof(uint32_t), &bytes_written, portMAX_DELAY);
          }
        }
        played = true;
      }
      if (wavBufMutex) xSemaphoreGive(wavBufMutex);
    }

    if (!played && trackToPlay >= 0 && trackToPlay < BUILTIN_TRACK_COUNT) {
      const BuiltinAudioTrack& trk = BUILTIN_TRACKS[trackToPlay];
      sampleRate = trk.sampleRate;
      enableI2SChannel(sampleRate);
      dsp.configure(sampleRate, dspProfile);
      ima.reset();

      uint32_t fadeSamples = max<uint32_t>(1, (sampleRate * 12) / 1000);
      uint32_t stopFadeRemaining = 0;
      bool stopping = false;
      uint32_t sampleIdx = 0;
      uint32_t byteIdx = 0;

      Serial.printf("[I2S ADPCM] Phat %s (%u Hz, %u samples, DSP:%d, Vol:%s)\n",
                    trk.name, sampleRate, trk.numSamples, dspProfile, I2S_VOL_NAME[i2sVolIdx]);

      while (sampleIdx < trk.numSamples && byteIdx < trk.numBytes && !uploadInProgress) {
        if (i2sStopRequested && !stopping) {
          stopping = true;
          stopFadeRemaining = fadeSamples;
        }
        if (stopping && stopFadeRemaining == 0) break;

        float volGain = (float)I2S_VOL_MULT[i2sVolIdx] / 256.0f;
        uint32_t count = 0;
        while (count + 1 < 256 && sampleIdx < trk.numSamples && byteIdx < trk.numBytes) {
          if (stopping && stopFadeRemaining == 0) break;
          uint8_t packed = pgm_read_byte(&trk.adpcm[byteIdx++]);
          uint8_t nibs[2] = { (uint8_t)(packed & 0x0F), (uint8_t)((packed >> 4) & 0x0F) };
          for (int k = 0; k < 2 && sampleIdx < trk.numSamples; k++) {
            if (stopping && stopFadeRemaining == 0) break;
            int16_t raw = ima.decodeNibble(nibs[k]);
            float fade = 1.0f;
            if (sampleIdx < fadeSamples) fade = (float)sampleIdx / (float)fadeSamples;
            if (stopping) {
              fade *= (float)stopFadeRemaining / (float)fadeSamples;
              stopFadeRemaining--;
            } else if (trk.numSamples - sampleIdx <= fadeSamples) {
              fade *= (float)(trk.numSamples - sampleIdx) / (float)fadeSamples;
            }
            int16_t outSample = dsp.processSample(raw, volGain, fade);
            uint16_t u16 = (uint16_t)outSample;
            dmaBuf[count++] = ((uint32_t)u16 << 16) | u16;
            sampleIdx++;
          }
        }
        if (count > 0) {
          i2s_channel_write(i2s_tx_handle, dmaBuf, count * sizeof(uint32_t), &bytes_written, portMAX_DELAY);
        }
      }
      played = true;
    }

    if (i2sChannelEnabled) {
      memset(dmaBuf, 0, sizeof(dmaBuf));
      for (int i = 0; i < 4; i++) {
        i2s_channel_write(i2s_tx_handle, dmaBuf, sizeof(dmaBuf), &bytes_written, portMAX_DELAY);
      }
      if (uxQueueMessagesWaiting(audioQueue) == 0) {
        disableI2SChannel(); // Smart clock gating: tat clock I2S khi ranh de chong si loa
      }
    }

    i2sCurrentlyPlaying = false;
    currentPlayingPrio = 0;
    if (played) Serial.println("[I2S AUDIO] Da phat xong (Clock Gated).");
  }
}

void refreshCustomSlotFlags() {
  if (!ffatMounted) return;
  for (int i = 0; i < CUSTOM_SLOT_COUNT; i++) {
    slotHasFile[i] = FFat.exists(CUSTOM_SLOT_PATHS[i]);
  }
}

void initI2SAudio() {
  Serial.printf("[SYSTEM] Firmware v%d.%d | Flash: %u MB | PSRAM: %u KB (Free: %u KB)\n",
                FW_VERSION / 10, FW_VERSION % 10,
                ESP.getFlashChipSize() / (1024 * 1024),
                ESP.getPsramSize() / 1024,
                ESP.getFreePsram() / 1024);

  wavBufMutex = xSemaphoreCreateMutex();
  audioQueue = xQueueCreate(4, sizeof(AudioRequest));

  if (psramFound() && customWavBuf == NULL) {
    customWavBuf = (uint8_t*)ps_malloc(MAX_CUSTOM_WAV_BYTES);
  }
  if (FFat.begin(true)) {
    ffatMounted = true;
    refreshCustomSlotFlags();
    if (slotHasFile[CUSTOM_SLOT_BOOT] && customWavBuf != NULL) {
      if (wavBufMutex) xSemaphoreTake(wavBufMutex, portMAX_DELAY);
      loadCustomSlotIntoPsram(CUSTOM_SLOT_BOOT);
      if (wavBufMutex) xSemaphoreGive(wavBufMutex);
      Serial.printf("[FFAT] Preloaded %s (%u bytes).\n", CUSTOM_SLOT_PATHS[CUSTOM_SLOT_BOOT], customWavSize);
    }
  }

  i2s_chan_config_t chan_cfg = I2S_CHANNEL_DEFAULT_CONFIG(I2S_NUM_0, I2S_ROLE_MASTER);
  chan_cfg.dma_desc_num = 8;
  chan_cfg.dma_frame_num = 256;
  chan_cfg.auto_clear = true;
  if (i2s_new_channel(&chan_cfg, &i2s_tx_handle, NULL) != ESP_OK) return;

  i2s_std_config_t std_cfg = {
    .clk_cfg  = I2S_STD_CLK_DEFAULT_CONFIG(24000),
    .slot_cfg = I2S_STD_PHILIPS_SLOT_DEFAULT_CONFIG(I2S_DATA_BIT_WIDTH_16BIT, I2S_SLOT_MODE_STEREO),
    .gpio_cfg = {
      .mclk = I2S_GPIO_UNUSED,
      .bclk = (gpio_num_t)I2S_BCLK_PIN,
      .ws   = (gpio_num_t)I2S_LRC_PIN,
      .dout = (gpio_num_t)I2S_DIN_PIN,
      .din  = I2S_GPIO_UNUSED,
      .invert_flags = { .mclk_inv = false, .bclk_inv = false, .ws_inv = false },
    },
  };
  if (i2s_channel_init_std_mode(i2s_tx_handle, &std_cfg) != ESP_OK) return;
  // Giu I2S disabled luc ranh (Smart Clock Gating)
  i2sChannelEnabled = false;

  mirrorI2SDoutPin(I2S_DIN_PIN);
  mirrorI2SDoutPin(6);
  mirrorI2SDoutPin(7);
  mirrorI2SDoutPin(15);
  mirrorI2SDoutPin(18);

  xTaskCreatePinnedToCore(i2sAudioTask, "I2SAudioTask", 6144, NULL, 2, NULL, 0);
  Serial.println("[I2S AUDIO] Khoi tao MAX98357A ADPCM+DSP thanh cong (Smart Clock Gating).");
}

void triggerTrackAudio(int trackId, uint8_t prio) {
  if (stealthMode && prio < PRIO_CRITICAL) return;
  if (trackId == TRACK_WARN_BEEP_ONLY) {
    stopDoMixiAudio();
    queueBeeps(BEEP_SMARTKEY_POLITE, BEEP_SMARTKEY_POLITE_LEN, prio >= PRIO_CRITICAL);
    return;
  }
  if (!audioQueue) return;

  if (i2sCurrentlyPlaying) {
    if (prio < currentPlayingPrio) return; // Khong cat ngang am thanh uu tien cao hon
    i2sStopRequested = true;
    xQueueReset(audioQueue);
  }
  AudioRequest req = { (int8_t)trackId, prio };
  xQueueSend(audioQueue, &req, 0);

  if (trackId == TRACK_BOOT_GUNDAM) {
    queueBeeps(BEEP_GUNDAM_COCKPIT, BEEP_GUNDAM_COCKPIT_LEN);
  } else if (trackId == TRACK_WARN_VI || trackId == TRACK_WARN_JP) {
    queueBeeps(BEEP_IGNITION_WARN, BEEP_IGNITION_WARN_LEN, true);
  }
}

void triggerBootAudio() {
  if (stealthMode) return;
  if (useCustomBootMusic && slotHasFile[CUSTOM_SLOT_BOOT]) {
    triggerTrackAudio(-1, PRIO_NORMAL);
  } else {
    triggerTrackAudio(selectedBootTrack, PRIO_NORMAL);
  }
}

void triggerWarnAudio() {
  if (stealthMode) {
    queueBeeps(BEEP_SMARTKEY_POLITE, BEEP_SMARTKEY_POLITE_LEN, true);
    return;
  }
  if (useCustomWarnMusic && slotHasFile[CUSTOM_SLOT_WARN]) {
    triggerTrackAudio(-2, PRIO_CRITICAL);
  } else if (selectedWarnTrack == TRACK_WARN_BEEP_ONLY) {
    queueBeeps(BEEP_SMARTKEY_POLITE, BEEP_SMARTKEY_POLITE_LEN, true);
  } else {
    triggerTrackAudio(selectedWarnTrack, PRIO_CRITICAL);
  }
}

void triggerHornAudio() {
  queueBeeps(BEEP_C4, BEEP_C4_LEN, true);
  if (slotHasFile[CUSTOM_SLOT_HORN]) {
    triggerTrackAudio(-3, PRIO_HIGH);
  } else {
    triggerTrackAudio((useCustomBootMusic && slotHasFile[CUSTOM_SLOT_BOOT]) ? -1 : selectedBootTrack, PRIO_HIGH);
  }
}

void triggerDoMixiAudio() { triggerBootAudio(); }

void stopDoMixiAudio() {
  if (audioQueue) xQueueReset(audioQueue);
  i2sStopRequested = true;
}

// ============================================================
//  WI-FI CONTROL CENTER PRO & CAPTIVE PORTAL OTA (192.168.4.1)
// ============================================================
const char OTA_HTML_PAGE[] PROGMEM = R"rawliteral(
<!DOCTYPE html>
<html lang="vi">
<head>
<meta charset="UTF-8">
<meta name="viewport" content="width=device-width,initial-scale=1">
<title>HONDA AB125 // ESP32-S3 CONTROL CENTER v3.0</title>
<style>
  :root{--bg:#0b0d12;--card:#131722;--bd:#242b3d;--cyan:#00d8ff;--red:#ff3b47;--green:#22c55e;--amber:#f59e0b;--txt:#eef2f7;--dim:#8e98ad}
  *{box-sizing:border-box;margin:0;padding:0;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,sans-serif}
  body{background:var(--bg);color:var(--txt);min-height:100vh;padding:14px;display:flex;justify-content:center}
  .wrap{width:100%;max-width:520px;padding-bottom:32px}
  .hdr{display:flex;justify-content:space-between;align-items:center;margin-bottom:12px}
  .hdr h1{font-size:17px;font-weight:800;letter-spacing:.5px}
  .pill{font-size:11px;font-weight:700;padding:4px 10px;border-radius:99px;background:rgba(0,216,255,.12);color:var(--cyan);border:1px solid rgba(0,216,255,.3)}
  .tabs{display:grid;grid-template-columns:repeat(4,1fr);gap:6px;margin-bottom:14px}
  .tab{padding:9px 4px;border-radius:10px;border:1px solid var(--bd);background:var(--card);color:var(--dim);font-size:12px;font-weight:700;cursor:pointer;text-align:center}
  .tab.active{background:rgba(0,216,255,.14);color:var(--cyan);border-color:var(--cyan)}
  .pane{display:none}.pane.active{display:block}
  .card{background:var(--card);border:1px solid var(--bd);border-radius:14px;padding:14px;margin-bottom:12px}
  .ttl{font-size:12px;font-weight:700;color:var(--dim);margin-bottom:10px}
  .grid2{display:grid;grid-template-columns:1fr 1fr;gap:8px}
  .stat{background:#0d1018;border:1px solid var(--bd);border-radius:10px;padding:10px}
  .stat .k{font-size:11px;color:var(--dim)}.stat .v{font-size:18px;font-weight:800;margin-top:2px;font-variant-numeric:tabular-nums}
  .row{display:flex;align-items:center;justify-content:space-between;gap:10px;padding:8px 0;border-bottom:1px solid var(--bd)}
  .row:last-child{border-bottom:none}
  label{font-size:13px;font-weight:600}
  select,input[type=number],input[type=text]{background:#0d1018;color:var(--txt);border:1px solid var(--bd);border-radius:8px;padding:8px 10px;font-size:14px;width:100%}
  .btn{width:100%;padding:11px 14px;border:none;border-radius:10px;font-size:13px;font-weight:700;cursor:pointer;background:var(--cyan);color:#061018}
  .btn.red{background:var(--red);color:#fff}.btn.sec{background:#1c2333;color:var(--txt);border:1px solid var(--bd)}
  .btn-row{display:grid;grid-template-columns:1fr 1fr;gap:8px;margin-top:8px}
  .drop{display:block;border:2px dashed #323c54;border-radius:12px;padding:18px;text-align:center;cursor:pointer;margin-bottom:10px;background:#0d1018}
  input[type=file]{display:none}
  .bar{height:8px;background:#1c2233;border-radius:99px;overflow:hidden;margin:10px 0 6px}
  .fill{height:100%;width:0%;background:linear-gradient(90deg,var(--cyan),var(--green));transition:width .15s}
  .msg{font-size:12px;color:var(--cyan);text-align:center;min-height:18px;margin-top:6px}
</style>
</head>
<body>
<div class="wrap">
  <div class="hdr">
    <h1>AB125 // ESP32-S3 v3.0</h1>
    <span class="pill" id="ecuBadge">K-LINE: ...</span>
  </div>
  <div class="tabs">
    <button type="button" class="tab active" onclick="showTab('live',this)">Live ECU</button>
    <button type="button" class="tab" onclick="showTab('audio',this)">Âm thanh</button>
    <button type="button" class="tab" onclick="showTab('cfg',this)">Ngưỡng</button>
    <button type="button" class="tab" onclick="showTab('ota',this)">OTA</button>
  </div>

  <div id="pane-live" class="pane active">
    <div class="card">
      <div class="ttl">Thông số động cơ thời gian thực</div>
      <div class="grid2" id="liveGrid"></div>
      <div class="btn-row">
        <button type="button" class="btn sec" onclick="doAct('reset_peaks')">Reset Đỉnh Phiên</button>
        <button type="button" class="btn red" onclick="doAct('clear_dtc')">Xóa lỗi DTC (0x04)</button>
      </div>
      <div class="msg" id="liveMsg"></div>
    </div>
    <div class="card">
      <div class="ttl">Chẩn đoán &amp; Phần cứng</div>
      <div id="diagInfo" style="font-size:12px;line-height:1.6;color:var(--dim)"></div>
    </div>
  </div>

  <div id="pane-audio" class="pane">
    <div class="card">
      <div class="ttl">DSP &amp; Âm lượng Loa MAX98357A</div>
      <div class="row"><label for="selVol">Âm lượng</label><select id="selVol" style="max-width:210px"><option value="0">135% Chuẩn to rõ</option><option value="1">200% Siêu xuyên cốp</option><option value="2">100% Vừa phải</option><option value="3">50% Nhỏ</option><option value="4">0% Tắt loa</option></select></div>
      <div class="row"><label for="selDsp">Cấu hình DSP</label><select id="selDsp" style="max-width:210px"><option value="0">Xuyên cốp (HPF 260Hz + Voice)</option><option value="1">Trong trẻo (HPF 200Hz)</option><option value="2">Êm dịu đêm (Warm 6.5kHz)</option><option value="3">Raw Bypass</option></select></div>
      <div class="row"><label for="selBoot">Nhạc khởi động</label><select id="selBoot" style="max-width:210px"><option value="0">#6 Okaerinasai</option><option value="1">#7 Gundam Cockpit</option><option value="2">#12 Độ Mixi</option><option value="254">Custom (/boot.wav)</option><option value="255">Tắt nhạc chào</option></select></div>
      <div class="row"><label for="selWarn">Cảnh báo khóa</label><select id="selWarn" style="max-width:210px"><option value="3">#9 Tiếng Việt</option><option value="4">#11 Tiếng Nhật</option><option value="5">Chỉ bíp Smartkey</option><option value="254">Custom (/warn.wav)</option><option value="255">Tắt cảnh báo</option></select></div>
      <div class="row"><label for="chkStealth">Chế độ Im lặng đêm</label><input type="checkbox" id="chkStealth" style="width:20px;height:20px"></div>
      <button type="button" class="btn" style="margin-top:10px" onclick="saveAudioCfg()">Lưu cấu hình Âm thanh</button>
      <div class="btn-row">
        <button type="button" class="btn sec" onclick="doAct('play',0)">Nghe thử #6</button>
        <button type="button" class="btn sec" onclick="doAct('play',1)">Nghe thử #7</button>
        <button type="button" class="btn sec" onclick="doAct('play',2)">Nghe thử #12</button>
        <button type="button" class="btn red" onclick="doAct('stop')">Dừng phát</button>
      </div>
      <div class="msg" id="audioMsg"></div>
    </div>
    <div class="card">
      <div class="ttl">Upload WAV siêu tốc qua Wi-Fi (PCM 8/16-bit, tối đa 1MB)</div>
      <div class="row"><label for="wavSlot">Chọn Slot</label><select id="wavSlot" style="max-width:210px"><option value="0">Slot 0: Nhạc khởi động (/boot.wav)</option><option value="1">Slot 1: Cảnh báo khóa (/warn.wav)</option><option value="2">Slot 2: Còi Troll / Horn (/horn.wav)</option></select></div>
      <label class="drop"><span id="wavName">Chạm để chọn file .WAV</span><input type="file" id="wavFile" accept=".wav,audio/wav"></label>
      <button type="button" class="btn" onclick="uploadWav()">Tải lên WAV ngay</button>
      <div class="bar"><div class="fill" id="wavFill"></div></div>
      <div class="msg" id="wavMsg"></div>
    </div>
  </div>

  <div id="pane-cfg" class="pane">
    <div class="card">
      <div class="ttl">Ngưỡng cảnh báo an toàn &amp; Tên BLE</div>
      <div class="row"><label for="inShift">Shift RPM</label><input type="number" id="inShift" min="5000" max="14000" step="250" style="max-width:130px"></div>
      <div class="row"><label for="inSpd">Quá tốc (km/h)</label><input type="number" id="inSpd" min="40" max="160" style="max-width:130px"></div>
      <div class="row"><label for="inEct">Quá nhiệt (°C)</label><input type="number" id="inEct" min="85" max="125" style="max-width:130px"></div>
      <div class="row"><label for="inVlo">Bình yếu (V x10)</label><input type="number" id="inVlo" min="105" max="124" style="max-width:130px"></div>
      <div class="row"><label for="inVhi">Quá áp sạc (V x10)</label><input type="number" id="inVhi" min="145" max="165" style="max-width:130px"></div>
      <div class="row"><label for="inName">Tên Bluetooth</label><input type="text" id="inName" maxlength="24" style="max-width:190px"></div>
      <button type="button" class="btn" style="margin-top:10px" onclick="saveThresholds()">Lưu vào NVS ESP32</button>
      <div class="msg" id="cfgMsg"></div>
    </div>
  </div>

  <div id="pane-ota" class="pane">
    <div class="card">
      <div class="ttl">Cập nhật Firmware OTA (.BIN)</div>
      <label class="drop"><span id="binName">Chạm để chọn file AirBlade_Dashboard.ino.bin</span><input type="file" id="binFile" accept=".bin,application/octet-stream"></label>
      <button type="button" class="btn red" onclick="uploadOta()">Nạp Firmware ngay</button>
      <div class="bar"><div class="fill" id="otaFill"></div></div>
      <div class="msg" id="otaMsg"></div>
    </div>
  </div>
</div>
<script>
const $=id=>document.getElementById(id);
let cfgLoaded=false;
function showTab(n,b){
  document.querySelectorAll('.pane').forEach(p=>p.classList.remove('active'));
  document.querySelectorAll('.tab').forEach(t=>t.classList.remove('active'));
  $('pane-'+n).classList.add('active');b.classList.add('active');
}
async function pollStatus(){
  try{
    const r=await fetch('/api/status');const d=await r.json();
    $('ecuBadge').textContent=d.ecu?'ECU: KẾT NỐI ('+d.proto+')':'ECU: CHỜ K-LINE';
    const items=[
      ['Vòng tua',d.rpm+' rpm'],['Tốc độ',d.speed+' km/h'],
      ['Nước mát',d.ect+' °C'],['Ắc quy',d.volt.toFixed(2)+' V'],
      ['Bướm ga',d.tps+' %'],['MAP / Baro',d.map+' / '+d.baro+' kPa'],
      ['STFT / LTFT',d.stft+'% / '+d.ltft+'%'],['Phun / Đánh lửa',(d.ti/1000).toFixed(2)+'ms / '+d.ign+'°'],
      ['Đỉnh phiên',d.peakRpm+' rpm · '+d.maxSpd+' km/h'],['Max ECT / Volt',d.maxEct+' °C · '+d.minV.toFixed(1)+'-'+d.maxV.toFixed(1)+'V']
    ];
    $('liveGrid').innerHTML=items.map(x=>`<div class="stat"><div class="k">${x[0]}</div><div class="v">${x[1]}</div></div>`).join('');
    $('diagInfo').innerHTML=`FW: v${(d.fw/10).toFixed(1)} · PSRAM Free: ${d.psramFree} KB · DTC: ${d.dtc.length?d.dtc.join(', '):'0 mã lỗi'}<br>Slots WAV: Boot=${d.slots[0]?'Có':'Trống'} · Warn=${d.slots[1]?'Có':'Trống'} · Horn=${d.slots[2]?'Có':'Trống'}<br>ECM ID: ${d.ecmId||'N/A'} · PIDs: ${d.pids}`;
    if(!cfgLoaded){
      cfgLoaded=true;
      $('selVol').value=d.vol;$('selDsp').value=d.dsp;
      $('selBoot').value=d.useCustBoot?254:((d.flags&1)?d.boot:255);
      $('selWarn').value=d.useCustWarn?254:((d.flags&32)?d.warn:255);
      $('chkStealth').checked=!!d.stealth;
      $('inShift').value=d.shift;$('inSpd').value=d.spd;$('inEct').value=d.ectThr;
      $('inVlo').value=d.vLo;$('inVhi').value=d.vHi;$('inName').value=d.name;
    }
  }catch(e){}
}
async function postForm(url,obj){
  const body=Object.entries(obj).map(([k,v])=>encodeURIComponent(k)+'='+encodeURIComponent(v)).join('&');
  const r=await fetch(url,{method:'POST',headers:{'Content-Type':'application/x-www-form-urlencoded'},body});
  return r.text();
}
async function doAct(act,val){
  const msg=await postForm('/api/action',{act,val:val??0});
  $('liveMsg').textContent=msg;$('audioMsg').textContent=msg;
}
async function saveAudioCfg(){
  const res=await postForm('/api/config',{vol:$('selVol').value,dsp:$('selDsp').value,boot:$('selBoot').value,warn:$('selWarn').value,stealth:$('chkStealth').checked?1:0});
  $('audioMsg').textContent=res;
}
async function saveThresholds(){
  const res=await postForm('/api/config',{shift:$('inShift').value,spd:$('inSpd').value,ect:$('inEct').value,vLo:$('inVlo').value,vHi:$('inVhi').value,name:$('inName').value});
  $('cfgMsg').textContent=res;
}
$('wavFile').onchange=()=>{if($('wavFile').files.length)$('wavName').textContent=$('wavFile').files[0].name;};
$('binFile').onchange=()=>{if($('binFile').files.length)$('binName').textContent=$('binFile').files[0].name;};
function uploadWav(){
  const f=$('wavFile').files[0];if(!f)return;
  const fd=new FormData();fd.append('wav',f,f.name);
  const xhr=new XMLHttpRequest();xhr.open('POST','/api/upload-wav?slot='+$('wavSlot').value,true);
  xhr.upload.onprogress=e=>{if(e.lengthComputable)$('wavFill').style.width=Math.round(e.loaded*100/e.total)+'%';};
  xhr.onload=()=>{$('wavMsg').textContent=xhr.responseText;cfgLoaded=false;pollStatus();};
  xhr.send(fd);
}
function uploadOta(){
  const f=$('binFile').files[0];if(!f)return;
  const fd=new FormData();fd.append('update',f,f.name);
  const xhr=new XMLHttpRequest();xhr.open('POST','/update',true);
  xhr.upload.onprogress=e=>{if(e.lengthComputable){const p=Math.round(e.loaded*100/e.total);$('otaFill').style.width=p+'%';$('otaMsg').textContent='Đang nạp... '+p+'%';}};
  xhr.onload=()=>{$('otaMsg').textContent=xhr.status===200?'Thành công! Đang khởi động lại...':'Lỗi: '+xhr.responseText;};
  xhr.send(fd);
}
pollStatus();setInterval(pollStatus,1200);
</script>
</body>
</html>
)rawliteral";

DNSServer otaDnsServer;
const byte CAPTIVE_DNS_PORT = 53;

static String buildConfigJson() {
  String s = "{";
  s += "\"fw\":" + String(FW_VERSION);
  s += ",\"vol\":" + String(i2sVolIdx);
  s += ",\"dsp\":" + String(dspProfile);
  s += ",\"boot\":" + String(useCustomBootMusic ? 254 : ((soundConfig & SOUND_FLAG_BOOT_MUSIC) ? selectedBootTrack : 255));
  s += ",\"warn\":" + String(useCustomWarnMusic ? 254 : ((soundConfig & SOUND_FLAG_IGNITION_WARN) ? selectedWarnTrack : 255));
  s += ",\"flags\":" + String(soundConfig);
  s += ",\"stealth\":" + String(stealthMode ? 1 : 0);
  s += ",\"shift\":" + String(cfgShiftRpm);
  s += ",\"spd\":" + String(cfgSpeedWarnKmh);
  s += ",\"ect\":" + String(cfgEctWarnC);
  s += ",\"vLo\":" + String(cfgVoltLow10);
  s += ",\"vHi\":" + String(cfgVoltHigh10);
  s += ",\"slots\":[" + String(slotHasFile[0] ? 1 : 0) + "," + String(slotHasFile[1] ? 1 : 0) + "," + String(slotHasFile[2] ? 1 : 0) + "]";
  String safeName = bleDeviceName;
  safeName.replace("\"", "");
  s += ",\"name\":\"" + safeName + "\"";
  if (ecuIdHex.length() > 0) s += ",\"ecmId\":\"" + ecuIdHex + "\"";
  if (ecuPartNumber.length() > 0) s += ",\"ecuPart\":\"" + ecuPartNumber + "\"";
  s += "}";
  return s;
}

void publishConfigJson() {
  blePublishControl(buildConfigJson());
}

void applyBleDeviceName(const String& raw) {
  String trimmed = raw;
  trimmed.trim();
  if (trimmed.length() == 0) return;
  if (trimmed.length() > 24) trimmed = trimmed.substring(0, 24);
  bleDeviceName = trimmed;
  soundPrefs.putString("ble_name", bleDeviceName);
#if USE_ESP32_BLE_V4
  BLEAdvertising adv = BLE.getAdvertising();
  adv.stop();
  adv.setName(bleDeviceName);
  BLE.startAdvertising();
#else
#if defined(CONFIG_NIMBLE_ENABLED)
  ble_svc_gap_device_name_set(bleDeviceName.c_str());
  BLEDevice::getAdvertising()->setName(bleDeviceName);
#elif defined(CONFIG_BLUEDROID_ENABLED)
  esp_ble_gap_set_device_name(bleDeviceName.c_str());
#endif
  BLEDevice::stopAdvertising();
  BLEDevice::startAdvertising();
#endif
}

static File wifiWavFile;
static uint8_t wifiWavSlot = 0;
static bool wifiWavOk = false;

void startWifiOtaServer() {
  if (wifiOtaActive) {
    wifiOtaStartedAt = millis();
    return;
  }
  Serial.println("[WIFI] Dang khoi dong Control Center & OTA (http://192.168.4.1)...");
  WiFi.mode(WIFI_AP);
  IPAddress apIP(192, 168, 4, 1);
  IPAddress netMsk(255, 255, 255, 0);
  WiFi.softAPConfig(apIP, apIP, netMsk);
  WiFi.softAP(WIFI_OTA_SSID);
  delay(100);

  otaDnsServer.setErrorReplyCode(DNSReplyCode::NoError);
  otaDnsServer.start(CAPTIVE_DNS_PORT, "*", apIP);

  if (otaWebServer == NULL) {
    otaWebServer = new WebServer(80);
    auto serveCaptivePortal = []() {
      otaWebServer->sendHeader("Access-Control-Allow-Origin", "*");
      otaWebServer->sendHeader("Cache-Control", "no-store, no-cache, must-revalidate, max-age=0");
      otaWebServer->send_P(200, "text/html", OTA_HTML_PAGE);
    };
    otaWebServer->on("/", HTTP_GET, serveCaptivePortal);
    otaWebServer->on("/generate_204", HTTP_GET, serveCaptivePortal);
    otaWebServer->on("/gen_204", HTTP_GET, serveCaptivePortal);
    otaWebServer->on("/hotspot-detect.html", HTTP_GET, serveCaptivePortal);
    otaWebServer->on("/library/test/success.html", HTTP_GET, serveCaptivePortal);
    otaWebServer->on("/ncsi.txt", HTTP_GET, serveCaptivePortal);
    otaWebServer->on("/connecttest.txt", HTTP_GET, serveCaptivePortal);
    otaWebServer->on("/redirect", HTTP_GET, serveCaptivePortal);
    otaWebServer->on("/canonical.html", HTTP_GET, serveCaptivePortal);
    otaWebServer->on("/success.txt", HTTP_GET, serveCaptivePortal);
    otaWebServer->onNotFound(serveCaptivePortal);

    otaWebServer->on("/info", HTTP_GET, []() {
      otaWebServer->sendHeader("Access-Control-Allow-Origin", "*");
      String json = "{\"fwVersion\":" + String(FW_VERSION) + ",\"name\":\"" + bleDeviceName + "\",\"ssid\":\"" + String(WIFI_OTA_SSID) + "\"}";
      otaWebServer->send(200, "application/json", json);
    });

    otaWebServer->on("/api/status", HTTP_GET, []() {
      wifiOtaStartedAt = millis();
      otaWebServer->sendHeader("Access-Control-Allow-Origin", "*");
      String j = "{";
      j += "\"fw\":" + String(FW_VERSION);
      j += ",\"ecu\":" + String(ecuConnected ? "true" : "false");
      j += ",\"proto\":\"" + String(honda72Supported ? "Honda-0x72" : "KWP2000") + "\"";
      j += ",\"rpm\":" + String(currentRPM);
      j += ",\"speed\":" + String(currentSpeed);
      j += ",\"ect\":" + String(currentECT);
      j += ",\"iat\":" + String(currentIAT);
      j += ",\"tps\":" + String(currentTPS);
      j += ",\"volt\":" + String(currentVolt, 2);
      j += ",\"map\":" + String(currentMAP);
      j += ",\"baro\":" + String(currentBaro);
      j += ",\"stft\":" + String(currentSTFT);
      j += ",\"ltft\":" + String(currentLTFT);
      j += ",\"ti\":" + String(currentInjectorTi);
      j += ",\"ign\":" + String(currentIgnitionTiming);
      j += ",\"peakRpm\":" + String(tripPeakRpm);
      j += ",\"maxSpd\":" + String(tripMaxSpeed);
      j += ",\"maxEct\":" + String(tripMaxEct);
      j += ",\"minV\":" + String(tripMinVolt > 50.0f ? 0.0f : tripMinVolt, 2);
      j += ",\"maxV\":" + String(tripMaxVolt, 2);
      j += ",\"vol\":" + String(i2sVolIdx);
      j += ",\"dsp\":" + String(dspProfile);
      j += ",\"boot\":" + String(selectedBootTrack);
      j += ",\"warn\":" + String(selectedWarnTrack);
      j += ",\"useCustBoot\":" + String(useCustomBootMusic ? 1 : 0);
      j += ",\"useCustWarn\":" + String(useCustomWarnMusic ? 1 : 0);
      j += ",\"flags\":" + String(soundConfig);
      j += ",\"stealth\":" + String(stealthMode ? 1 : 0);
      j += ",\"shift\":" + String(cfgShiftRpm);
      j += ",\"spd\":" + String(cfgSpeedWarnKmh);
      j += ",\"ectThr\":" + String(cfgEctWarnC);
      j += ",\"vLo\":" + String(cfgVoltLow10);
      j += ",\"vHi\":" + String(cfgVoltHigh10);
      j += ",\"name\":\"" + bleDeviceName + "\"";
      j += ",\"ecmId\":\"" + ecuIdHex + "\"";
      j += ",\"ecuPart\":\"" + ecuPartNumber + "\"";
      j += ",\"tpsV\":" + String(tpsVolt, 2);
      j += ",\"ectV\":" + String(ectVolt, 2);
      j += ",\"iatV\":" + String(iatVolt, 2);
      j += ",\"mapV\":" + String(mapVolt, 2);
      char pidHex[32];
      snprintf(pidHex, sizeof(pidHex), "%08lX/%08lX/%08lX", (unsigned long)supportedPids00, (unsigned long)supportedPids20, (unsigned long)supportedPids40);
      j += ",\"pids\":\"" + String(pidHex) + "\"";
      j += ",\"psramFree\":" + String(ESP.getFreePsram() / 1024);
      j += ",\"slots\":[" + String(slotHasFile[0] ? 1 : 0) + "," + String(slotHasFile[1] ? 1 : 0) + "," + String(slotHasFile[2] ? 1 : 0) + "]";
      j += ",\"dtc\":[";
      for (int i = 0; i < currentDTCCount; i++) {
        if (i > 0) j += ",";
        j += "\"" + currentDTCs[i] + "\"";
      }
      j += "]}";
      otaWebServer->send(200, "application/json", j);
    });

    otaWebServer->on("/api/config", HTTP_POST, []() {
      wifiOtaStartedAt = millis();
      otaWebServer->sendHeader("Access-Control-Allow-Origin", "*");
      if (otaWebServer->hasArg("vol")) {
        i2sVolIdx = constrain(otaWebServer->arg("vol").toInt(), 0, 4);
        soundPrefs.putUChar("i2s_vol", (uint8_t)i2sVolIdx);
      }
      if (otaWebServer->hasArg("dsp")) {
        dspProfile = constrain(otaWebServer->arg("dsp").toInt(), 0, 3);
        soundPrefs.putUChar("dsp_prof", (uint8_t)dspProfile);
      }
      if (otaWebServer->hasArg("boot")) {
        int b = otaWebServer->arg("boot").toInt();
        if (b == 255) {
          soundConfig &= ~SOUND_FLAG_BOOT_MUSIC;
        } else if (b == 254) {
          useCustomBootMusic = true;
          soundConfig |= SOUND_FLAG_BOOT_MUSIC;
          soundPrefs.putUChar("use_cust", 1);
        } else if (b >= 0 && b <= TRACK_BOOT_DOMIXI) {
          selectedBootTrack = (uint8_t)b;
          useCustomBootMusic = false;
          soundConfig |= SOUND_FLAG_BOOT_MUSIC;
          soundPrefs.putUChar("boot_trk", selectedBootTrack);
          soundPrefs.putUChar("use_cust", 0);
        }
        soundPrefs.putUChar("flags", soundConfig);
      }
      if (otaWebServer->hasArg("warn")) {
        int w = otaWebServer->arg("warn").toInt();
        if (w == 255) {
          soundConfig &= ~SOUND_FLAG_IGNITION_WARN;
        } else if (w == 254) {
          useCustomWarnMusic = true;
          soundConfig |= SOUND_FLAG_IGNITION_WARN;
          soundPrefs.putUChar("use_custw", 1);
        } else if (w == TRACK_WARN_VI || w == TRACK_WARN_JP || w == TRACK_WARN_BEEP_ONLY) {
          selectedWarnTrack = (uint8_t)w;
          useCustomWarnMusic = false;
          soundConfig |= SOUND_FLAG_IGNITION_WARN;
          soundPrefs.putUChar("warn_trk", selectedWarnTrack);
          soundPrefs.putUChar("use_custw", 0);
        }
        soundPrefs.putUChar("flags", soundConfig);
      }
      if (otaWebServer->hasArg("stealth")) {
        stealthMode = (otaWebServer->arg("stealth").toInt() != 0);
        soundPrefs.putUChar("stealth", stealthMode ? 1 : 0);
      }
      if (otaWebServer->hasArg("shift")) {
        cfgShiftRpm = (uint16_t)constrain(otaWebServer->arg("shift").toInt(), 5000, 14000);
        soundPrefs.putUShort("t_shift", cfgShiftRpm);
      }
      if (otaWebServer->hasArg("spd")) {
        cfgSpeedWarnKmh = (uint8_t)constrain(otaWebServer->arg("spd").toInt(), 40, 160);
        soundPrefs.putUChar("t_spd", cfgSpeedWarnKmh);
      }
      if (otaWebServer->hasArg("ect")) {
        cfgEctWarnC = (int8_t)constrain(otaWebServer->arg("ect").toInt(), 85, 125);
        soundPrefs.putChar("t_ect", cfgEctWarnC);
      }
      if (otaWebServer->hasArg("vLo")) {
        cfgVoltLow10 = (uint8_t)constrain(otaWebServer->arg("vLo").toInt(), 105, 124);
        soundPrefs.putUChar("t_vlo", cfgVoltLow10);
      }
      if (otaWebServer->hasArg("vHi")) {
        cfgVoltHigh10 = (uint8_t)constrain(otaWebServer->arg("vHi").toInt(), 145, 165);
        soundPrefs.putUChar("t_vhi", cfgVoltHigh10);
      }
      if (otaWebServer->hasArg("name")) {
        applyBleDeviceName(otaWebServer->arg("name"));
      }
      configNotifyPending = true;
      otaWebServer->send(200, "text/plain", "Da luu cau hinh vao NVS!");
    });

    otaWebServer->on("/api/action", HTTP_POST, []() {
      wifiOtaStartedAt = millis();
      otaWebServer->sendHeader("Access-Control-Allow-Origin", "*");
      String act = otaWebServer->arg("act");
      int val = otaWebServer->arg("val").toInt();
      if (act == "play") {
        triggerTrackAudio(val, PRIO_HIGH);
        otaWebServer->send(200, "text/plain", "Dang phat track " + String(val));
      } else if (act == "stop") {
        stopDoMixiAudio();
        otaWebServer->send(200, "text/plain", "Da dung am thanh");
      } else if (act == "clear_dtc") {
        clearDtcPending = true;
        otaWebServer->send(200, "text/plain", "Da xep hang xoa ma loi DTC");
      } else if (act == "reset_peaks") {
        tripPeakRpm = 0; tripMaxSpeed = 0; tripMaxEct = currentECT;
        tripMinVolt = currentVolt; tripMaxVolt = currentVolt;
        otaWebServer->send(200, "text/plain", "Da reset dinh phien");
      } else if (act == "del_slot" && val >= 0 && val < CUSTOM_SLOT_COUNT) {
        deleteSlotPending = (int8_t)val;
        otaWebServer->send(200, "text/plain", "Da xoa slot " + String(val));
      } else {
        otaWebServer->send(400, "text/plain", "Lenh khong hop le");
      }
    });

    otaWebServer->on("/api/upload-wav", HTTP_POST, []() {
      otaWebServer->sendHeader("Access-Control-Allow-Origin", "*");
      if (wifiWavOk) {
        refreshCustomSlotFlags();
        loadedWavSlot = -1;
        if (wifiWavSlot == CUSTOM_SLOT_BOOT) {
          useCustomBootMusic = true;
          soundPrefs.putUChar("use_cust", 1);
          triggerTrackAudio(-1, PRIO_HIGH);
        } else if (wifiWavSlot == CUSTOM_SLOT_WARN) {
          useCustomWarnMusic = true;
          soundPrefs.putUChar("use_custw", 1);
          triggerTrackAudio(-2, PRIO_HIGH);
        } else {
          triggerTrackAudio(-3, PRIO_HIGH);
        }
        configNotifyPending = true;
        otaWebServer->send(200, "text/plain", "Upload WAV thanh cong!");
      } else {
        otaWebServer->send(400, "text/plain", "File WAV khong hop le hoac qua 1MB!");
      }
    }, []() {
      HTTPUpload& upload = otaWebServer->upload();
      wifiOtaStartedAt = millis();
      if (upload.status == UPLOAD_FILE_START) {
        stopDoMixiAudio();
        wifiWavOk = false;
        wifiWavSlot = (uint8_t)constrain(otaWebServer->arg("slot").toInt(), 0, CUSTOM_SLOT_COUNT - 1);
        if (ffatMounted) {
          wifiWavFile = FFat.open(CUSTOM_SLOT_PATHS[wifiWavSlot], FILE_WRITE);
        }
      } else if (upload.status == UPLOAD_FILE_WRITE) {
        if (wifiWavFile && upload.totalSize <= MAX_CUSTOM_WAV_BYTES) {
          wifiWavFile.write(upload.buf, upload.currentSize);
        }
      } else if (upload.status == UPLOAD_FILE_END) {
        if (wifiWavFile) {
          wifiWavFile.close();
          if (upload.totalSize > 44 && upload.totalSize <= MAX_CUSTOM_WAV_BYTES) {
            File chk = FFat.open(CUSTOM_SLOT_PATHS[wifiWavSlot], FILE_READ);
            uint8_t hdr[12];
            if (chk && chk.read(hdr, 12) == 12 && memcmp(hdr, "RIFF", 4) == 0 && memcmp(hdr + 8, "WAVE", 4) == 0) {
              wifiWavOk = true;
            }
            if (chk) chk.close();
            if (!wifiWavOk) FFat.remove(CUSTOM_SLOT_PATHS[wifiWavSlot]);
          } else {
            FFat.remove(CUSTOM_SLOT_PATHS[wifiWavSlot]);
          }
        }
      }
    });

    otaWebServer->on("/update", HTTP_OPTIONS, []() {
      otaWebServer->sendHeader("Access-Control-Allow-Origin", "*");
      otaWebServer->sendHeader("Access-Control-Allow-Methods", "POST, OPTIONS");
      otaWebServer->sendHeader("Access-Control-Allow-Headers", "*");
      otaWebServer->send(204);
    });
    otaWebServer->on("/update", HTTP_POST, []() {
      otaWebServer->sendHeader("Access-Control-Allow-Origin", "*");
      otaWebServer->sendHeader("Connection", "close");
      bool ok = !Update.hasError();
      otaWebServer->send(ok ? 200 : 500, "text/plain", ok ? "OK" : "FAIL");
      if (ok) {
        Serial.println("[WIFI OTA] Cap nhat thanh cong! Khoi dong lai ESP32-S3...");
        queueBeeps(BEEP_OTA_SUCCESS, BEEP_OTA_SUCCESS_LEN, true);
        delay(600);
        ESP.restart();
      }
    }, []() {
      HTTPUpload& upload = otaWebServer->upload();
      wifiOtaStartedAt = millis();
      if (upload.status == UPLOAD_FILE_START) {
        stopDoMixiAudio();
        if (!Update.begin(UPDATE_SIZE_UNKNOWN, U_FLASH)) Update.printError(Serial);
      } else if (upload.status == UPLOAD_FILE_WRITE) {
        if (Update.write(upload.buf, upload.currentSize) != upload.currentSize) Update.printError(Serial);
      } else if (upload.status == UPLOAD_FILE_END) {
        if (!Update.end(true)) Update.printError(Serial);
      }
    });
  }
  otaWebServer->begin();
  wifiOtaActive = true;
  wifiOtaStartedAt = millis();
  forceResendData = true;
  forceResendUntil = millis() + 3000;
  queueBeeps(BEEP_CONNECT, BEEP_CONNECT_LEN);
}

void stopWifiOtaServer() {
  if (!wifiOtaActive) return;
  otaDnsServer.stop();
  if (otaWebServer != NULL) otaWebServer->stop();
  WiFi.softAPdisconnect(true);
  WiFi.mode(WIFI_OFF);
  wifiOtaActive = false;
  forceResendData = true;
  forceResendUntil = millis() + 2000;
  Serial.println("[WIFI] Da tat Wi-Fi Control Center.");
}

void handleOtaTasks() {
  if (wifiOtaTogglePending) {
    wifiOtaTogglePending = false;
    int req = wifiOtaRequestedState;
    wifiOtaRequestedState = -1;
    if (req == 1) startWifiOtaServer();
    else if (req == 0) stopWifiOtaServer();
    else {
      if (wifiOtaActive) stopWifiOtaServer();
      else startWifiOtaServer();
    }
  }
  if (wifiOtaActive && otaWebServer != NULL) {
    otaDnsServer.processNextRequest();
    otaWebServer->handleClient();
    if (millis() - wifiOtaStartedAt >= WIFI_OTA_TIMEOUT_MS) {
      stopWifiOtaServer();
    }
  }
  if (otaInProgress && (millis() - otaLastChunkMs > 25000UL)) {
    otaInProgress = false;
    if (otaStreamingMode) Update.abort();
  }
  if (otaCommitPending) {
    otaCommitPending = false;
    delay(150);
    bool success = false;
    if (otaStreamingMode) {
      success = Update.end(true);
    } else if (otaPsramBuf != NULL && otaReceivedSize == otaExpectedSize && otaPsramBuf[0] == 0xE9) {
      if (Update.begin(otaExpectedSize, U_FLASH)) {
        if (Update.write(otaPsramBuf, otaExpectedSize) == otaExpectedSize && Update.end(true)) {
          success = true;
        } else {
          Update.printError(Serial);
        }
      }
    }
    if (success) {
      queueBeeps(BEEP_OTA_SUCCESS, BEEP_OTA_SUCCESS_LEN, true);
      delay(650);
      ESP.restart();
    } else if (otaPsramBuf != NULL) {
      free(otaPsramBuf);
      otaPsramBuf = NULL;
    }
  }
}

void handleDeferredTasks() {
  if (saveCustomWavPending) {
    saveCustomWavPending = false;
    uint8_t slot = uploadTargetSlot;
    if (slot < CUSTOM_SLOT_COUNT && ffatMounted && customWavBuf != NULL && customWavSize > 44) {
      if (wavBufMutex) xSemaphoreTake(wavBufMutex, portMAX_DELAY);
      WavInfo chk;
      if (parseWavHeader(customWavBuf, customWavSize, chk)) {
        File f = FFat.open(CUSTOM_SLOT_PATHS[slot], FILE_WRITE);
        if (f) {
          f.write(customWavBuf, customWavSize);
          f.close();
          loadedWavSlot = slot;
          refreshCustomSlotFlags();
          if (slot == CUSTOM_SLOT_BOOT) {
            useCustomBootMusic = true;
            soundPrefs.putUChar("use_cust", 1);
          } else if (slot == CUSTOM_SLOT_WARN) {
            useCustomWarnMusic = true;
            soundPrefs.putUChar("use_custw", 1);
          }
          Serial.printf("[FFAT] Da luu slot %u (%s, %u bytes).\n", slot, CUSTOM_SLOT_PATHS[slot], customWavSize);
          if (wavBufMutex) xSemaphoreGive(wavBufMutex);
          triggerTrackAudio(-((int)slot + 1), PRIO_HIGH);
          configNotifyPending = true;
        } else {
          if (wavBufMutex) xSemaphoreGive(wavBufMutex);
        }
      } else {
        Serial.println("[FFAT] Tu choi file WAV upload khong hop le (khong phai PCM RIFF/WAVE).");
        if (wavBufMutex) xSemaphoreGive(wavBufMutex);
      }
    }
  }

  if (deleteSlotPending >= 0) {
    int8_t slot = deleteSlotPending;
    deleteSlotPending = -1;
    if (slot < CUSTOM_SLOT_COUNT && ffatMounted) {
      if (wavBufMutex) xSemaphoreTake(wavBufMutex, portMAX_DELAY);
      if (FFat.exists(CUSTOM_SLOT_PATHS[slot])) FFat.remove(CUSTOM_SLOT_PATHS[slot]);
      if (loadedWavSlot == slot) loadedWavSlot = -1;
      refreshCustomSlotFlags();
      if (slot == CUSTOM_SLOT_BOOT) {
        useCustomBootMusic = false;
        soundPrefs.putUChar("use_cust", 0);
      } else if (slot == CUSTOM_SLOT_WARN) {
        useCustomWarnMusic = false;
        soundPrefs.putUChar("use_custw", 0);
      }
      if (wavBufMutex) xSemaphoreGive(wavBufMutex);
      configNotifyPending = true;
    }
  }

  if (clearDtcPending) {
    clearDtcPending = false;
    clearDTCs();
  }

  if (configNotifyPending) {
    configNotifyPending = false;
    publishConfigJson();
  }
}

// Non-blocking Boot Button State Machine:
// - Single click: cycle & preview next track
// - Double click (< 320ms): toggle Stealth Mode
// - Long press (>= 2500ms): toggle Wi-Fi Control Center & OTA AP
void checkBootButtonAudio() {
  static bool btnDown = false;
  static bool longFired = false;
  static unsigned long downAt = 0;
  static unsigned long lastDebounceMs = 0;
  static uint8_t clickCount = 0;
  static unsigned long lastReleaseMs = 0;

  bool rawLow = (digitalRead(BTN_BOOT_PIN) == LOW);
  unsigned long now = millis();

  if (rawLow && !btnDown && (now - lastDebounceMs > 30)) {
    btnDown = true;
    longFired = false;
    downAt = now;
    lastDebounceMs = now;
  } else if (btnDown && rawLow) {
    if (!longFired && (now - downAt >= 2500)) {
      longFired = true;
      clickCount = 0;
      wifiOtaRequestedState = -1;
      wifiOtaTogglePending = true;
    }
  } else if (!rawLow && btnDown && (now - lastDebounceMs > 30)) {
    btnDown = false;
    lastDebounceMs = now;
    if (!longFired) {
      clickCount++;
      lastReleaseMs = now;
    }
  }

  if (clickCount > 0 && !btnDown && (now - lastReleaseMs >= 320)) {
    uint8_t count = clickCount;
    clickCount = 0;
    if (count >= 2) {
      stealthMode = !stealthMode;
      soundPrefs.putUChar("stealth", stealthMode ? 1 : 0);
      if (stealthMode) {
        stopDoMixiAudio();
        queueBeeps(BEEP_STEALTH_ON, BEEP_STEALTH_ON_LEN, true);
      } else {
        queueBeeps(BEEP_STEALTH_OFF, BEEP_STEALTH_OFF_LEN, true);
      }
      configNotifyPending = true;
      Serial.printf("[STEALTH] %s\n", stealthMode ? "BAT (Im lang dem)" : "TAT");
    } else {
      uint8_t trk = bootBtnCycleIdx % BUILTIN_TRACK_COUNT;
      bootBtnCycleIdx = (bootBtnCycleIdx + 1) % BUILTIN_TRACK_COUNT;
      if (trk <= TRACK_BOOT_DOMIXI) {
        selectedBootTrack = trk;
        useCustomBootMusic = false;
        soundPrefs.putUChar("boot_trk", selectedBootTrack);
        soundPrefs.putUChar("use_cust", 0);
      } else {
        selectedWarnTrack = trk;
        useCustomWarnMusic = false;
        soundPrefs.putUChar("warn_trk", selectedWarnTrack);
        soundPrefs.putUChar("use_custw", 0);
      }
      triggerTrackAudio(trk, PRIO_HIGH);
      configNotifyPending = true;
    }
  }
}

// ============================================================
//  BLE AUDIO DATA & CONTROL CALLBACKS
// ============================================================
void handleAudioDataWrite(const uint8_t* data, size_t len) {
  if (len == 0 || data == NULL) return;
  if (otaInProgress) {
    otaLastChunkMs = millis();
    if (otaStreamingMode) {
      if (otaReceivedSize + len <= otaExpectedSize) {
        Update.write((uint8_t*)data, len);
        otaReceivedSize += len;
      }
    } else if (otaPsramBuf != NULL && otaReceivedSize + len <= otaExpectedSize) {
      memcpy(otaPsramBuf + otaReceivedSize, data, len);
      otaReceivedSize += len;
    }
    return;
  }
  if (!uploadInProgress || customWavBuf == NULL) return;
  if (uploadReceivedSize + len <= MAX_CUSTOM_WAV_BYTES) {
    memcpy(customWavBuf + uploadReceivedSize, data, len);
    uploadReceivedSize += len;
  }
}

void handleControlWrite(const uint8_t* data, size_t len) {
  if (len == 0 || data == NULL) return;
  uint8_t cmd = data[0];

  if (cmd == CMD_C4) {
    triggerHornAudio();
  } else if (cmd == CMD_CLEAR_DTC) {
    clearDtcPending = true;
  } else if (cmd == CMD_SET_SOUND && len >= 2) {
    soundConfig = data[1];
    soundPrefs.putUChar("flags", soundConfig);
    if (!(soundConfig & SOUND_FLAG_BOOT_MUSIC) || soundConfig == 0) stopDoMixiAudio();
    if (soundConfig == 0) {
      beepActive = false; melodyIdx = -1; melodyPlaying = false; buzzerOff();
    }
    configNotifyPending = true;
  } else if (cmd == CMD_SELECT_BOOT_TRACK && len >= 2) {
    uint8_t trk = data[1];
    if (trk <= TRACK_BOOT_DOMIXI) {
      selectedBootTrack = trk;
      useCustomBootMusic = false;
      soundConfig |= SOUND_FLAG_BOOT_MUSIC;
      soundPrefs.putUChar("flags", soundConfig);
      soundPrefs.putUChar("boot_trk", selectedBootTrack);
      soundPrefs.putUChar("use_cust", 0);
      triggerTrackAudio(selectedBootTrack, PRIO_HIGH);
    } else if (trk == 0xFE && slotHasFile[CUSTOM_SLOT_BOOT]) {
      useCustomBootMusic = true;
      soundConfig |= SOUND_FLAG_BOOT_MUSIC;
      soundPrefs.putUChar("flags", soundConfig);
      soundPrefs.putUChar("use_cust", 1);
      triggerTrackAudio(-1, PRIO_HIGH);
    } else if (trk == 0xFF) {
      soundConfig &= ~SOUND_FLAG_BOOT_MUSIC;
      soundPrefs.putUChar("flags", soundConfig);
      stopDoMixiAudio();
    }
    configNotifyPending = true;
  } else if (cmd == CMD_SELECT_WARN_TRACK && len >= 2) {
    uint8_t trk = data[1];
    if (trk == TRACK_WARN_VI || trk == TRACK_WARN_JP || trk == TRACK_WARN_BEEP_ONLY) {
      selectedWarnTrack = trk;
      useCustomWarnMusic = false;
      soundConfig |= SOUND_FLAG_IGNITION_WARN;
      soundPrefs.putUChar("flags", soundConfig);
      soundPrefs.putUChar("warn_trk", selectedWarnTrack);
      soundPrefs.putUChar("use_custw", 0);
      triggerWarnAudio();
    } else if (trk == 0xFE && slotHasFile[CUSTOM_SLOT_WARN]) {
      useCustomWarnMusic = true;
      soundConfig |= SOUND_FLAG_IGNITION_WARN;
      soundPrefs.putUChar("flags", soundConfig);
      soundPrefs.putUChar("use_custw", 1);
      triggerTrackAudio(-2, PRIO_HIGH);
    } else if (trk == 0xFF) {
      soundConfig &= ~SOUND_FLAG_IGNITION_WARN;
      soundPrefs.putUChar("flags", soundConfig);
      stopDoMixiAudio();
    }
    configNotifyPending = true;
  } else if (cmd == CMD_PLAY_TRACK && len >= 2) {
    uint8_t trk = data[1];
    if (trk < BUILTIN_TRACK_COUNT || trk == TRACK_WARN_BEEP_ONLY) {
      triggerTrackAudio(trk, PRIO_HIGH);
    } else if (trk == 0xFF && slotHasFile[CUSTOM_SLOT_BOOT]) {
      triggerTrackAudio(-1, PRIO_HIGH);
    } else if (trk == 0xFE && slotHasFile[CUSTOM_SLOT_WARN]) {
      triggerTrackAudio(-2, PRIO_HIGH);
    } else if (trk == 0xFD && slotHasFile[CUSTOM_SLOT_HORN]) {
      triggerTrackAudio(-3, PRIO_HIGH);
    } else if (trk == 0xFA) {
      stopDoMixiAudio();
    }
  } else if (cmd == CMD_SET_VOLUME && len >= 2) {
    i2sVolIdx = data[1] % 5;
    soundPrefs.putUChar("i2s_vol", (uint8_t)i2sVolIdx);
    if (i2sVolIdx == 4) stopDoMixiAudio();
    configNotifyPending = true;
  } else if (cmd == CMD_SET_DSP && len >= 2) {
    dspProfile = data[1] % 4;
    soundPrefs.putUChar("dsp_prof", (uint8_t)dspProfile);
    configNotifyPending = true;
  } else if (cmd == CMD_SET_STEALTH && len >= 2) {
    stealthMode = (data[1] != 0);
    soundPrefs.putUChar("stealth", stealthMode ? 1 : 0);
    if (stealthMode) {
      stopDoMixiAudio();
      queueBeeps(BEEP_STEALTH_ON, BEEP_STEALTH_ON_LEN, true);
    } else {
      queueBeeps(BEEP_STEALTH_OFF, BEEP_STEALTH_OFF_LEN, true);
    }
    configNotifyPending = true;
  } else if (cmd == CMD_SET_THRESHOLDS && len >= 7) {
    uint16_t sRpm = ((uint16_t)data[1] << 8) | data[2];
    cfgShiftRpm = constrain(sRpm, 5000, 14000);
    cfgSpeedWarnKmh = constrain(data[3], 40, 160);
    cfgEctWarnC = (int8_t)constrain((int)data[4], 85, 125);
    cfgVoltLow10 = constrain(data[5], 105, 124);
    cfgVoltHigh10 = constrain(data[6], 145, 165);
    soundPrefs.putUShort("t_shift", cfgShiftRpm);
    soundPrefs.putUChar("t_spd", cfgSpeedWarnKmh);
    soundPrefs.putChar("t_ect", cfgEctWarnC);
    soundPrefs.putUChar("t_vlo", cfgVoltLow10);
    soundPrefs.putUChar("t_vhi", cfgVoltHigh10);
    queueBeeps(BEEP_CONNECT, BEEP_CONNECT_LEN);
    configNotifyPending = true;
  } else if (cmd == CMD_RESET_PEAKS) {
    tripPeakRpm = 0; tripMaxSpeed = 0; tripMaxEct = currentECT;
    tripMinVolt = currentVolt; tripMaxVolt = currentVolt;
    queueBeeps(BEEP_PRE_WARN_TICK, BEEP_PRE_WARN_TICK_LEN);
  } else if (cmd == CMD_REQ_CONFIG) {
    configNotifyPending = true;
  } else if (cmd == CMD_AUDIO_DEL_SLOT && len >= 2) {
    if (data[1] < CUSTOM_SLOT_COUNT) deleteSlotPending = (int8_t)data[1];
  } else if (cmd == CMD_AUDIO_START && len >= 5) {
    stopDoMixiAudio();
    uploadExpectedSize = (uint32_t)data[1] |
                         ((uint32_t)data[2] << 8) |
                         ((uint32_t)data[3] << 16) |
                         ((uint32_t)data[4] << 24);
    if (uploadExpectedSize > MAX_CUSTOM_WAV_BYTES) uploadExpectedSize = MAX_CUSTOM_WAV_BYTES;
    uploadTargetSlot = (len >= 6 && data[5] < CUSTOM_SLOT_COUNT) ? data[5] : CUSTOM_SLOT_BOOT;
    uploadReceivedSize = 0;
    loadedWavSlot = -1;
    uploadInProgress = (customWavBuf != NULL && uploadExpectedSize > 44);
    Serial.printf("[BLE AUDIO] Upload WAV slot %u (%u bytes)...\n", uploadTargetSlot, uploadExpectedSize);
  } else if (cmd == CMD_AUDIO_END) {
    uploadInProgress = false;
    if (uploadReceivedSize > 44) {
      customWavSize = uploadReceivedSize;
      saveCustomWavPending = true;
    }
  } else if (cmd == CMD_AUDIO_USE_DEFAULT) {
    useCustomBootMusic = false;
    soundPrefs.putUChar("use_cust", 0);
    triggerTrackAudio(selectedBootTrack, PRIO_HIGH);
    configNotifyPending = true;
  } else if (cmd == CMD_SET_BLE_NAME && len >= 2) {
    char newName[28];
    size_t nameLen = min((size_t)(len - 1), (size_t)24);
    memcpy(newName, data + 1, nameLen);
    newName[nameLen] = '\0';
    applyBleDeviceName(String(newName));
    queueBeeps(BEEP_CONNECT, BEEP_CONNECT_LEN);
    configNotifyPending = true;
  } else if (cmd == CMD_OTA_START && len >= 5) {
    stopDoMixiAudio();
    uploadInProgress = false;
    otaExpectedSize = (uint32_t)data[1] |
                      ((uint32_t)data[2] << 8) |
                      ((uint32_t)data[3] << 16) |
                      ((uint32_t)data[4] << 24);
    otaReceivedSize = 0;
    otaCommitPending = false;
    otaLastChunkMs = millis();
    if (otaExpectedSize > 65536 && otaExpectedSize <= MAX_OTA_FW_BYTES) {
      if (psramFound()) {
        if (otaPsramBuf != NULL) { free(otaPsramBuf); otaPsramBuf = NULL; }
        otaPsramBuf = (uint8_t*)ps_malloc(otaExpectedSize);
      }
      if (otaPsramBuf != NULL) {
        otaStreamingMode = false; otaInProgress = true;
        queueBeeps(BEEP_PRE_WARN_TICK, BEEP_PRE_WARN_TICK_LEN);
      } else if (Update.begin(otaExpectedSize, U_FLASH)) {
        otaStreamingMode = true; otaInProgress = true;
        queueBeeps(BEEP_PRE_WARN_TICK, BEEP_PRE_WARN_TICK_LEN);
      } else {
        otaInProgress = false;
      }
    }
  } else if (cmd == CMD_OTA_END) {
    if (otaInProgress && otaReceivedSize == otaExpectedSize && otaExpectedSize > 65536) {
      otaInProgress = false;
      otaCommitPending = true;
    } else {
      otaInProgress = false;
      if (otaStreamingMode) Update.abort();
    }
  } else if (cmd == CMD_OTA_ABORT) {
    otaInProgress = false;
    otaCommitPending = false;
    if (otaStreamingMode) Update.abort();
  } else if (cmd == CMD_WIFI_OTA) {
    wifiOtaRequestedState = (len >= 2) ? (int)data[1] : -1;
    wifiOtaTogglePending = true;
  }
}

#if !USE_ESP32_BLE_V4
class AudioDataCallbacks: public BLECharacteristicCallbacks {
  void onWrite(BLECharacteristic* pChar) {
    handleAudioDataWrite(pChar->getData(), pChar->getLength());
  }
};

class ControlCallbacks: public BLECharacteristicCallbacks {
  void onWrite(BLECharacteristic* pChar) {
    handleControlWrite(pChar->getData(), pChar->getLength());
  }
};
#endif

// --- Boot Melody / Connection Sounds ---
void startBootMelody() {
#if (BOOT_SOUND_MODE == 0)
  return;
#endif
}
void updateMelody() {
  if (melodyIdx < 0) return;
}
void firePendingConnEvent() {
  if (pendingConnEvent == PENDING_CONNECT) { pendingConnEvent = PENDING_NONE; fireConnectSound(); }
  else if (pendingConnEvent == PENDING_DISCONNECT) { pendingConnEvent = PENDING_NONE; fireDisconnectSound(); }
}
void fireConnectSound() {
  if (soundConfig & SOUND_FLAG_CONN_SOUND) queueBeeps(BEEP_CONNECT, BEEP_CONNECT_LEN);
}
void fireDisconnectSound() {
  if (soundConfig & SOUND_FLAG_CONN_SOUND) queueBeeps(BEEP_DISCONNECT, BEEP_DISCONNECT_LEN);
}
void updateBootJingle() {
  if (bootJinglePlayed) return;
  if (millis() >= BOOT_JINGLE_DELAY_MS) {
    bootJinglePlayed = true;
    if ((soundConfig & SOUND_FLAG_BOOT_MUSIC) && !stealthMode) {
      triggerBootAudio();
    }
  }
}

void setupBLE() {
  Serial.printf("Khoi tao BLE Server (%s)...\n", bleDeviceName.c_str());
#if USE_ESP32_BLE_V4
  static const BLEUUID SVC_UUID(SERVICE_UUID);
  static const BLEUUID CHR_TELE_UUID(CHAR_UUID_TELEMETRY);
  static const BLEUUID CHR_DTC_UUID(CHAR_UUID_DTC);
  static const BLEUUID CHR_CTRL_UUID(CHAR_UUID_CONTROL);
  static const BLEUUID CHR_AUDIO_UUID(CHAR_UUID_AUDIO_DATA);

  BLE.begin(bleDeviceName.c_str());
  BLE.setMTU(517);
  BLE.setPower(3);
  bleServer = BLE.createServer();
  bleServer.onConnect([](BLEServer &s, const BLEConnInfo &conn) {
    handleBleConnect(s.getConnectedCount());
    BLE.startAdvertising();
  });
  bleServer.onDisconnect([](BLEServer &s, const BLEConnInfo &conn, uint8_t reason) {
    handleBleDisconnect(s.getConnectedCount());
    BLE.startAdvertising();
  });

  BLEService svc = bleServer.createService(SVC_UUID);
  charTelemetry = svc.createCharacteristic(CHR_TELE_UUID, BLEProperty::Read | BLEProperty::Notify, BLEPermission::ReadOpen);
  charDTC       = svc.createCharacteristic(CHR_DTC_UUID, BLEProperty::Read | BLEProperty::Notify, BLEPermission::ReadOpen);
  charControl   = svc.createCharacteristic(CHR_CTRL_UUID, BLEProperty::Read | BLEProperty::Notify | BLEProperty::Write | BLEProperty::WriteNR, BLEPermission::ReadWriteOpen);
  charControl.onWrite([](BLECharacteristic &c, const BLEConnInfo &conn) {
    size_t l = 0;
    const uint8_t* d = c.getValue(&l);
    handleControlWrite(d, l);
  });
  charAudioData = svc.createCharacteristic(CHR_AUDIO_UUID, BLEProperty::Write | BLEProperty::WriteNR, BLEPermission::WriteOpen);
  charAudioData.onWrite([](BLECharacteristic &c, const BLEConnInfo &conn) {
    size_t l = 0;
    const uint8_t* d = c.getValue(&l);
    handleAudioDataWrite(d, l);
  });
  bleServer.start();
  publishConfigJson();

  BLEAdvertising adv = BLE.getAdvertising();
  adv.addServiceUUID(SVC_UUID);
  adv.setName(bleDeviceName.c_str());
  adv.setScanResponse(true);
  BLE.startAdvertising();
#else
  BLEDevice::init(bleDeviceName.c_str());
  BLEDevice::setMTU(517);
  esp_ble_tx_power_set(ESP_BLE_PWR_TYPE_DEFAULT, ESP_PWR_LVL_P3);
  pServer = BLEDevice::createServer();
  pServer->setCallbacks(new MyServerCallbacks());

  BLEService *pService = pServer->createService(SERVICE_UUID);

  pCharTelemetry = pService->createCharacteristic(CHAR_UUID_TELEMETRY, BLECharacteristic::PROPERTY_READ | BLECharacteristic::PROPERTY_NOTIFY);
  pCharTelemetry->addDescriptor(new BLE2902());

  pCharDTC = pService->createCharacteristic(CHAR_UUID_DTC, BLECharacteristic::PROPERTY_READ | BLECharacteristic::PROPERTY_NOTIFY);
  pCharDTC->addDescriptor(new BLE2902());

  pCharControl = pService->createCharacteristic(
    CHAR_UUID_CONTROL,
    BLECharacteristic::PROPERTY_READ | BLECharacteristic::PROPERTY_NOTIFY | BLECharacteristic::PROPERTY_WRITE | BLECharacteristic::PROPERTY_WRITE_NR
  );
  pCharControl->addDescriptor(new BLE2902());
  pCharControl->setCallbacks(new ControlCallbacks());
  publishConfigJson();

  pCharAudioData = pService->createCharacteristic(CHAR_UUID_AUDIO_DATA, BLECharacteristic::PROPERTY_WRITE | BLECharacteristic::PROPERTY_WRITE_NR);
  pCharAudioData->setCallbacks(new AudioDataCallbacks());

  pService->start();

  BLEAdvertising *pAdvertising = BLEDevice::getAdvertising();
  pAdvertising->addServiceUUID(SERVICE_UUID);
  pAdvertising->setScanResponse(true);
  BLEDevice::startAdvertising();
#endif
  Serial.println("Da phat song BLE. Cho ket noi...");
}

// ============================================================
//  K-LINE (KWP2000 & HONDA KEIHIN 0x72)
// ============================================================
void printHexSerial(uint8_t *data, int len, const char* prefix) {
  Serial.print(prefix);
  for (int i = 0; i < len; i++) {
    if (data[i] < 0x10) Serial.print("0");
    Serial.print(data[i], HEX);
    Serial.print(" ");
  }
  Serial.println();
}

uint8_t calcChecksum(uint8_t *data, int len) {
  uint16_t sum = 0;
  for (int i = 0; i < len; i++) sum += data[i];
  return (uint8_t)(sum & 0xFF);
}

static unsigned long lastKLineRxEndMs = 0;
const unsigned long KWP_INTERFRAME_GUARD_MS = 22;

int sendKWPRequest(uint8_t *payload, int payloadLen) {
  unsigned long elapsed = millis() - lastKLineRxEndMs;
  if (lastKLineRxEndMs > 0 && elapsed < KWP_INTERFRAME_GUARD_MS) {
    delay(KWP_INTERFRAME_GUARD_MS - elapsed);
  }
  while (KLineSerial.available()) KLineSerial.read();

  uint8_t frame[16];
  int idx = 0;
  frame[idx++] = 0xC0 | (payloadLen & 0x3F);
  frame[idx++] = ECU_TARGET_ADDR;
  frame[idx++] = TESTER_ADDR;
  for (int i = 0; i < payloadLen; i++) frame[idx++] = payload[i];
  frame[idx] = calcChecksum(frame, idx);
  idx++;
  KLineSerial.write(frame, idx);
  return idx;
}

int readKLineBytes(uint8_t *buf, int maxLen, int sentLen, unsigned long windowMs) {
  unsigned long start = millis();
  int count = 0;
  int expectedTotal = maxLen;
  while (millis() - start < windowMs && count < maxLen) {
    if (KLineSerial.available()) {
      uint8_t b = KLineSerial.read();
      buf[count++] = b;
      if (count == sentLen + 1) {
        int payloadLen = buf[sentLen] & 0x3F;
        if (payloadLen > 0) expectedTotal = sentLen + 3 + payloadLen + 1;
      }
      if (count >= expectedTotal) break;
    }
  }
  lastKLineRxEndMs = millis();
  return count;
}

void fastInitPulse() {
  KLineSerial.end();
  pinMode(TX_PIN, OUTPUT);
  digitalWrite(TX_PIN, HIGH);
  delay(300);
  digitalWrite(TX_PIN, LOW);
  delay(25);
  digitalWrite(TX_PIN, HIGH);
  delay(25);
  KLineSerial.begin(K_LINE_BAUD, SERIAL_8N1, RX_PIN, TX_PIN);
  delay(2);
}

int requestPID(uint8_t pid, uint8_t *out, int maxOut) {
  uint8_t req[] = {0x01, pid};
  int sentLen = sendKWPRequest(req, sizeof(req));
  uint8_t resp[20];
  int n = readKLineBytes(resp, sizeof(resp), sentLen, 100);
  if (n <= sentLen) return 0;

  uint8_t *frame = resp + sentLen;
  int frameLen = n - sentLen;
  if (frameLen < 4) return 0;

  int payloadLen = frame[0] & 0x3F;
  if (frameLen < 3 + payloadLen + 1) return 0;

  uint8_t *payload = frame + 3;
  if (payloadLen < 2 || payload[0] != 0x41 || payload[1] != pid) return 0;

  int valLen = payloadLen - 2;
  if (valLen > maxOut) valLen = maxOut;
  for (int i = 0; i < valLen; i++) out[i] = payload[2 + i];
  return valLen;
}

bool isPidSupported(uint8_t pid) {
  if (!pidDiscoveryDone) return true; // Fallback an toan cho core PIDs neu ECU khong tra loi 0x00
  if (pid >= 0x01 && pid <= 0x20) return (supportedPids00 & (1UL << (32 - pid))) != 0;
  if (pid >= 0x21 && pid <= 0x40) return (supportedPids20 & (1UL << (64 - pid))) != 0;
  if (pid >= 0x41 && pid <= 0x60) return (supportedPids40 & (1UL << (96 - pid))) != 0;
  return false;
}

void discoverSupportedPids() {
  uint8_t val[4];
  supportedPids00 = 0; supportedPids20 = 0; supportedPids40 = 0;
  pidDiscoveryDone = false;

  if (requestPID(0x00, val, 4) == 4) {
    supportedPids00 = ((uint32_t)val[0] << 24) | ((uint32_t)val[1] << 16) | ((uint32_t)val[2] << 8) | val[3];
    pidDiscoveryDone = true;
    Serial.printf("[K-LINE] Supported PIDs 01-20: 0x%08lX\n", (unsigned long)supportedPids00);
    if (supportedPids00 & 0x01UL) {
      if (requestPID(0x20, val, 4) == 4) {
        supportedPids20 = ((uint32_t)val[0] << 24) | ((uint32_t)val[1] << 16) | ((uint32_t)val[2] << 8) | val[3];
        Serial.printf("[K-LINE] Supported PIDs 21-40: 0x%08lX\n", (unsigned long)supportedPids20);
        if (supportedPids20 & 0x01UL) {
          if (requestPID(0x40, val, 4) == 4) {
            supportedPids40 = ((uint32_t)val[0] << 24) | ((uint32_t)val[1] << 16) | ((uint32_t)val[2] << 8) | val[3];
            Serial.printf("[K-LINE] Supported PIDs 41-60: 0x%08lX\n", (unsigned long)supportedPids40);
          }
        }
      }
    }
  }
}

uint8_t calcHonda72Checksum(const uint8_t *data, int len) {
  uint16_t sum = 0;
  for (int i = 0; i < len; i++) sum += data[i];
  return (uint8_t)((0x100 - (sum & 0xFF)) & 0xFF);
}

int readHonda72Bytes(uint8_t *buf, int maxLen, int sentLen, unsigned long windowMs) {
  unsigned long start = millis();
  int count = 0;
  int expectedTotal = maxLen;
  while (millis() - start < windowMs && count < maxLen) {
    if (KLineSerial.available()) {
      uint8_t b = KLineSerial.read();
      buf[count++] = b;
      if (count == sentLen + 2) {
        uint8_t hdr = buf[sentLen];
        uint8_t frameLen = buf[sentLen + 1];
        if ((hdr == 0x0E || hdr == 0x02) && frameLen >= 4 && frameLen <= 40) {
          expectedTotal = sentLen + frameLen;
        }
      }
      if (count >= expectedTotal) break;
    }
  }
  return count;
}

int queryHonda72Table(uint8_t tableId, uint8_t *rxOut, int maxOut) {
  uint8_t req[5] = {0x72, 0x05, 0x71, tableId, 0};
  req[4] = calcHonda72Checksum(req, 4);
  while (KLineSerial.available()) KLineSerial.read();
  KLineSerial.write(req, 5);

  uint8_t raw[64];
  int n = readHonda72Bytes(raw, sizeof(raw), 5, 120);
  if (n <= 5) return 0;
  int rxLen = n - 5;
  if (rxLen > maxOut) rxLen = maxOut;
  memcpy(rxOut, raw + 5, rxLen);
  return rxLen;
}

bool tryHondaKeihin72() {
  Serial.println("[HONDA-72] Thu STEPS 1: Tx LOW 70ms -> HIGH 120ms -> FE 04 72 8C...");
  KLineSerial.end();
  pinMode(TX_PIN, OUTPUT);
  digitalWrite(TX_PIN, HIGH);
  delay(300);
  digitalWrite(TX_PIN, LOW);
  delay(70);
  digitalWrite(TX_PIN, HIGH);
  delay(120);
  KLineSerial.begin(K_LINE_BAUD, SERIAL_8N1, RX_PIN, TX_PIN);
  while (KLineSerial.available()) KLineSerial.read();

  uint8_t wakeCmd[4] = {0xFE, 0x04, 0x72, 0x8C};
  KLineSerial.write(wakeCmd, 4);
  uint8_t buf[48];
  int n = readHonda72Bytes(buf, sizeof(buf), 4, 90);

  delay(10);
  uint8_t initCmd[5] = {0x72, 0x05, 0x00, 0xF0, 0x99};
  while (KLineSerial.available()) KLineSerial.read();
  KLineSerial.write(initCmd, 5);
  int nInit = readHonda72Bytes(buf, sizeof(buf), 5, 100);

  if (n <= 4 && nInit <= 5) {
    return false;
  }

  uint8_t rx[48];
  delay(10);
  int len00 = queryHonda72Table(0x00, rx, sizeof(rx));
  if (len00 > 5) {
    ecuIdHex = "";
    for (int i = 4; i < len00 - 1; i++) {
      char hx[3];
      snprintf(hx, sizeof(hx), "%02X", rx[i]);
      ecuIdHex += hx;
    }
  }

  // Doc ma phu tung / Calibration ID (Bang 0xD0, vd 38770-K2Z-...)
  delay(10);
  uint8_t rxD0[48];
  int lenD0 = queryHonda72Table(0xD0, rxD0, sizeof(rxD0));
  if (lenD0 > 5) {
    String asciiPart = "";
    String hexPart = "";
    for (int i = 4; i < lenD0 - 1; i++) {
      uint8_t c = rxD0[i];
      if (c >= 0x20 && c <= 0x7E) asciiPart += (char)c;
      char hx[3];
      snprintf(hx, sizeof(hx), "%02X", c);
      hexPart += hx;
    }
    asciiPart.trim();
    ecuPartNumber = (asciiPart.length() >= 4) ? asciiPart : hexPart;
  }

  // Uu tien Bang 0x17 (Air Blade 125 2025), fallback ve 0x11
  delay(10);
  int len17 = queryHonda72Table(0x17, rx, sizeof(rx));
  if (len17 > 5 && rx[0] == 0x02) {
    activeHonda72Table = 0x17;
  } else {
    delay(10);
    int len11 = queryHonda72Table(0x11, rx, sizeof(rx));
    if (len11 > 5) {
      activeHonda72Table = 0x11;
    }
  }

  honda72Supported = true;
  return true;
}

bool tryConnectECU() {
  if (tryHondaKeihin72()) {
    Serial.println("[K-LINE] >>> CHE DO HONDA KEIHIN 0x72 FULL DATA! <<<");
    return true;
  }

  fastInitPulse();
  uint8_t startComm[] = {0x81};
  int sentLen = sendKWPRequest(startComm, sizeof(startComm));
  uint8_t resp[32];
  int n = readKLineBytes(resp, sizeof(resp), sentLen, 300);

  if (n > sentLen) {
    Serial.printf("[K-LINE] ECU PHAN HOI (%d bytes)\n", n - sentLen);
    delay(20);
    discoverSupportedPids();
    delay(15);
    readDTCs();
    return true;
  }
  return false;
}

String decodeDTC(uint8_t a, uint8_t b) {
  if (a == 0 && b == 0) return "";
  const char* sysChar[] = {"P", "C", "B", "U"};
  uint8_t sys = (a >> 6) & 0x03;
  uint8_t d1 = (a >> 4) & 0x03;
  uint8_t d2 = a & 0x0F;
  uint8_t d3 = (b >> 4) & 0x0F;
  uint8_t d4 = b & 0x0F;
  char buf[8];
  snprintf(buf, sizeof(buf), "%s%d%X%X%X", sysChar[sys], d1, d2, d3, d4);
  return String(buf);
}

static void addDtcUnique(const String& code) {
  if (code.length() == 0 || currentDTCCount >= MAX_DTC) return;
  for (int i = 0; i < currentDTCCount; i++) {
    if (currentDTCs[i] == code) return;
  }
  currentDTCs[currentDTCCount++] = code;
}

static int readDtcMode(uint8_t modeByte, uint8_t expectedRespByte) {
  uint8_t req[] = {modeByte};
  int sentLen = sendKWPRequest(req, sizeof(req));
  uint8_t resp[40];
  int n = readKLineBytes(resp, sizeof(resp), sentLen, 260);
  if (n <= sentLen) return -1;

  uint8_t *frame = resp + sentLen;
  int frameLen = n - sentLen;
  if (frameLen < 4) return -1;
  int payloadLen = frame[0] & 0x3F;
  if (frameLen < 3 + payloadLen + 1) return -1;
  uint8_t *payload = frame + 3;
  if (payloadLen < 1 || payload[0] != expectedRespByte) return -1;

  for (int i = 1; i + 1 < payloadLen; i += 2) {
    addDtcUnique(decodeDTC(payload[i], payload[i + 1]));
  }
  return currentDTCCount;
}

int readDTCs() {
  if (honda72Supported) {
    currentDTCCount = 0;
    // 1. Ma loi hien tai (Current DTCs - Bang 0x74)
    uint8_t rx74[32];
    int len74 = queryHonda72Table(0x74, rx74, sizeof(rx74));
    if (len74 > 5 && rx74[0] == 0x02 && rx74[2] == 0x71) {
      for (int i = 4; i + 1 < len74 - 1; i += 2) {
        if (rx74[i] != 0 || rx74[i + 1] != 0) {
          char buf[12];
          snprintf(buf, sizeof(buf), "C:%02X-%02X", rx74[i], rx74[i + 1]);
          addDtcUnique(String(buf));
        }
      }
    }
    // 2. Ma loi lich su (History/Stored DTCs - Bang 0x73)
    uint8_t rx73[32];
    int len73 = queryHonda72Table(0x73, rx73, sizeof(rx73));
    if (len73 > 5 && rx73[0] == 0x02 && rx73[2] == 0x71) {
      for (int i = 4; i + 1 < len73 - 1; i += 2) {
        if (rx73[i] != 0 || rx73[i + 1] != 0) {
          char buf[12];
          snprintf(buf, sizeof(buf), "H:%02X-%02X", rx73[i], rx73[i + 1]);
          addDtcUnique(String(buf));
        }
      }
    }
    return currentDTCCount;
  }

  currentDTCCount = 0;
  int r3 = readDtcMode(0x03, 0x43); // Stored DTCs
  readDtcMode(0x07, 0x47);          // Pending DTCs
  return (r3 < 0) ? -1 : currentDTCCount;
}

void clearDTCs() {
  if (honda72Supported) {
    uint8_t clrCmd[4] = {0x72, 0x04, 0x60, 0x2A};
    while (KLineSerial.available()) KLineSerial.read();
    KLineSerial.write(clrCmd, 4);
    uint8_t raw[16];
    readHonda72Bytes(raw, sizeof(raw), 4, 150);
    currentDTCCount = 0;
    Serial.println("[DTC-72] Da gui lenh reset ma loi Honda 0x72.");
    return;
  }
  uint8_t req[] = {0x04};
  int sentLen = sendKWPRequest(req, sizeof(req));
  uint8_t resp[16];
  int n = readKLineBytes(resp, sizeof(resp), sentLen, 300);
  Serial.println((n > sentLen) ? "[DTC] ECU da xac nhan xoa ma loi." : "[DTC] Da gui lenh xoa ma loi Mode 0x04.");
  currentDTCCount = 0;
}

// ============================================================
//  SMART SWITCHES + SESSION PEAKS + SAFETY ALERTS (UNIFIED)
// ============================================================
static uint8_t lastPid51Val = 0xFF;
static bool pid51ChangesWithStand = false;
static bool hasMovedOver10Kmh = false;

void updateSmartSwitchesFromKLine() {
  if (currentRPM > 600) {
    wasEngineRunning = true;
    if (currentSpeed >= 8) hasMovedOver10Kmh = true;
    inferredIdlingStop = false;
    currentMotorcycleSwitches &= ~(0x01 | 0x10);
    if (currentECT >= 55) currentMotorcycleSwitches |= 0x08;
    if (currentSpeed == 0 && currentRPM < 2200) {
      if (lowRpmZeroSpeedSince == 0) lowRpmZeroSpeedSince = millis();
    } else {
      lowRpmZeroSpeedSince = 0;
    }
  } else if (wasEngineRunning && currentRPM == 0) {
    if (hasMovedOver10Kmh && lowRpmZeroSpeedSince != 0 && (millis() - lowRpmZeroSpeedSince >= 2400) && currentECT >= 55 && currentTPS < 14) {
      inferredIdlingStop = true;
      currentMotorcycleSwitches |= (0x08 | 0x10);
      currentMotorcycleSwitches &= ~0x01;
    } else if (!inferredIdlingStop && currentIgnitionTiming <= -18) {
      currentMotorcycleSwitches |= 0x01;
      hasMovedOver10Kmh = false;
      currentMotorcycleSwitches &= ~0x10;
    } else if (inferredIdlingStop && currentTPS >= 16) {
      inferredIdlingStop = false;
      currentMotorcycleSwitches |= 0x01;
      hasMovedOver10Kmh = false;
      currentMotorcycleSwitches &= ~0x10;
    }
    lowRpmZeroSpeedSince = 0;
  }
}

void updateTripPeaks() {
  if (!ecuConnected) return;
  if (currentRPM > tripPeakRpm) tripPeakRpm = currentRPM;
  if (currentSpeed > tripMaxSpeed) tripMaxSpeed = currentSpeed;
  if (currentECT > tripMaxEct) tripMaxEct = currentECT;
  if (currentVolt > 6.0f && currentVolt < tripMinVolt) tripMinVolt = currentVolt;
  if (currentVolt > tripMaxVolt) tripMaxVolt = currentVolt;
}

void checkSafetyAlerts() {
  static unsigned long lastShiftBeep = 0;
  static unsigned long lastSpeedBeep = 0;
  static unsigned long lastEctBeep = 0;
  static unsigned long lowBattSince = 0;
  static bool lowBattAlerted = false;
  static unsigned long chargeFaultSince = 0;
  static unsigned long lastChargeBeep = 0;
  static bool sawColdEngine = false;
  static bool warmupChimeDone = false;
  static unsigned long lastColdBeep = 0;

  unsigned long now = millis();

  // 1. Shift RPM
  if (currentRPM >= cfgShiftRpm && now - lastShiftBeep >= 180) {
    lastShiftBeep = now;
    if (soundConfig & SOUND_FLAG_SHIFT_WARN) queueBeeps(BEEP_SHIFT_TICK, BEEP_SHIFT_TICK_LEN);
  }

  // 2. Speed Warning
  if (currentSpeed >= cfgSpeedWarnKmh && now - lastSpeedBeep >= 900) {
    lastSpeedBeep = now;
    if (soundConfig & SOUND_FLAG_SPEED_WARN) queueBeeps(BEEP_SPEED_WARN, BEEP_SPEED_WARN_LEN);
  }

  // 3. ECT Overheat (Critical)
  bool isOverheat = (currentECT >= cfgEctWarnC);
  if (isOverheat && now - lastEctBeep >= 3000) {
    lastEctBeep = now;
    if (soundConfig & SOUND_FLAG_ECT_WARN) queueBeeps(BEEP_ECT_OVERHEAT, BEEP_ECT_OVERHEAT_LEN, true);
  }

  // 4. Battery Low (idle) & Charging Fault (running >2500 RPM)
  uint8_t volt10 = (uint8_t)(currentVolt * 10.0f + 0.5f);
  bool isLowBatt = (currentRPM == 0 && currentVolt > 6.0f && volt10 < cfgVoltLow10);
  if (isLowBatt) {
    if (lowBattSince == 0) lowBattSince = now;
    if (!lowBattAlerted && (now - lowBattSince >= 5000)) {
      lowBattAlerted = true;
      if (soundConfig & SOUND_FLAG_BATT_WARN) queueBeeps(BEEP_BATT_WARN, BEEP_BATT_WARN_LEN, true);
    }
  } else {
    lowBattSince = 0;
    if (currentRPM > 1000) lowBattAlerted = false;
  }

  bool isChargeFault = (currentRPM > 2500 && currentVolt > 6.0f && (volt10 > cfgVoltHigh10 || currentVolt < 12.6f));
  if (isChargeFault) {
    if (chargeFaultSince == 0) chargeFaultSince = now;
    if ((now - chargeFaultSince >= 6000) && (lastChargeBeep == 0 || now - lastChargeBeep >= 20000)) {
      lastChargeBeep = now;
      if (soundConfig & SOUND_FLAG_BATT_WARN) queueBeeps(BEEP_BATT_WARN, BEEP_BATT_WARN_LEN, true);
    }
  } else {
    chargeFaultSince = 0;
  }

  // 5. Cold Engine Guard + Warmup Ready Chime
  bool isCold = (currentECT > -30 && currentECT < 45);
  if (isCold) {
    sawColdEngine = true;
    if (currentRPM >= 6500 && now - lastColdBeep >= 2000) {
      lastColdBeep = now;
      if (soundConfig & SOUND_FLAG_COLD_WARN) queueBeeps(BEEP_PRE_WARN_TICK, BEEP_PRE_WARN_TICK_LEN);
    }
  } else if (sawColdEngine && !warmupChimeDone && currentECT >= 60) {
    warmupChimeDone = true;
    if (soundConfig & SOUND_FLAG_COLD_WARN) queueBeeps(BEEP_WARMUP_READY, BEEP_WARMUP_READY_LEN);
  }

  // Update healthFlags bitmask
  uint8_t hf = 0;
  if (stealthMode) hf |= 0x01;
  if (isLowBatt) hf |= 0x02;
  if (isChargeFault) hf |= 0x04;
  if (isCold) hf |= 0x08;
  if (warmupChimeDone) hf |= 0x10;
  if (isOverheat) hf |= 0x20;
  if (honda72Supported) hf |= 0x40;
  if (pidDiscoveryDone) hf |= 0x80;
  healthFlags = hf;
}

bool pollHonda72Live() {
  uint8_t rx[48];
  int len = queryHonda72Table(activeHonda72Table, rx, sizeof(rx));
  if (len < 18 || rx[0] != 0x02 || rx[2] != 0x71) return false;

  currentRPM   = ((uint16_t)rx[4] << 8) | rx[5];
  tpsVolt      = (rx[6] * 5.0f) / 255.0f;
  currentTPS   = (rx[7] <= 100) ? rx[7] : (uint8_t)(((uint16_t)rx[7] * 100) / 255);
  ectVolt      = (rx[8] * 5.0f) / 255.0f;
  currentECT   = (int)rx[9] - 40;
  iatVolt      = (rx[10] * 5.0f) / 255.0f;
  currentIAT   = (int)rx[11] - 40;
  mapVolt      = (rx[12] * 5.0f) / 255.0f;
  if (rx[13] != 0xFF) currentMAP = rx[13];
  currentVolt  = rx[16] / 10.0f;
  currentSpeed = rx[17];
  if (len >= 21) {
    currentInjectorTi = (((uint16_t)rx[18] << 8) | rx[19]) * 4;
  }
  if (len >= 22) {
    currentIgnitionTiming = (int8_t)(((int)rx[20] / 2) - 64);
  }
  if (len >= 24) {
    currentO2Voltage = (rx[21] * 5.0f) / 255.0f;
    currentSTFT = (int8_t)(((int)rx[22] * 100) / 128 - 100);
  }
  currentEngineLoad = (uint8_t)constrain((int)(currentTPS * 0.65f + (currentMAP > 25 ? (currentMAP - 25) * 0.45f : 0)), 0, 100);

  // Doc cong tac & tin hieu dau vao/ra (Bang 0x10 / 0xD1 - hoan toan qua L9637D K-Line)
  uint8_t rxSw[24];
  int lenSw = queryHonda72Table(0x10, rxSw, sizeof(rxSw));
  if (lenSw >= 6 && rxSw[0] == 0x02 && rxSw[2] == 0x71) {
    uint8_t sw1 = rxSw[4];
    uint8_t sw2 = (lenSw >= 7) ? rxSw[5] : rxSw[lenSw - 2];
    if (sw1 & 0x01) currentMotorcycleSwitches |= 0x01; else currentMotorcycleSwitches &= ~0x01; // Side stand
    if (sw1 & 0x02) currentMotorcycleSwitches |= 0x02; else currentMotorcycleSwitches &= ~0x02; // Brake switch
    if (sw1 & 0x04) currentMotorcycleSwitches |= 0x04; else currentMotorcycleSwitches &= ~0x04; // Starter switch
    if (sw2 & 0x01) currentMotorcycleSwitches |= 0x08; else currentMotorcycleSwitches &= ~0x08; // Idling stop switch
    if (sw2 & 0x02) currentMotorcycleSwitches |= 0x10; else currentMotorcycleSwitches &= ~0x10; // Idling stop active
  } else {
    int lenD1 = queryHonda72Table(0xD1, rxSw, sizeof(rxSw));
    if (lenD1 >= 6 && rxSw[0] == 0x02 && rxSw[2] == 0x71) {
      uint8_t swByte = rxSw[lenD1 - 2];
      if (swByte & 0x01) currentMotorcycleSwitches |= 0x01;
      else currentMotorcycleSwitches &= ~0x01;
    } else {
      updateSmartSwitchesFromKLine();
    }
  }
  updateTripPeaks();
  checkSafetyAlerts();
  return true;
}

void pollFast() {
  if (honda72Supported) {
    if (pollHonda72Live()) {
      consecutiveFastFail = 0;
    } else if (++consecutiveFastFail >= MAX_CONSECUTIVE_FAST_FAIL) {
      ecuConnected = false;
      honda72Supported = false;
    }
    return;
  }

  uint8_t val[4];
  bool gotAny = false;

  if (requestPID(0x0C, val, 2) == 2) {
    currentRPM = (((uint16_t)val[0] * 256) + val[1]) / 4;
    gotAny = true;
  }
  if (requestPID(0x11, val, 1) == 1) {
    currentTPS = (uint8_t)(((uint16_t)val[0] * 100) / 255);
    gotAny = true;
  }
  if (requestPID(0x0D, val, 1) == 1) {
    currentSpeed = val[0];
    gotAny = true;
  }
  if (isPidSupported(0x0B) && requestPID(0x0B, val, 1) == 1) {
    currentMAP = val[0];
    gotAny = true;
  }

  if (gotAny) {
    consecutiveFastFail = 0;
    updateSmartSwitchesFromKLine();
    updateTripPeaks();
    checkSafetyAlerts();
  } else if (++consecutiveFastFail >= MAX_CONSECUTIVE_FAST_FAIL) {
    ecuConnected = false;
  }
}

void pollSlow() {
  if (honda72Supported) {
    static unsigned long ecuStartMs72 = 0;
    if (ecuStartMs72 == 0) ecuStartMs72 = millis();
    currentRunTime = (uint16_t)((millis() - ecuStartMs72) / 1000);
    if (millis() - lastDtcPoll >= DTC_POLL_INTERVAL_MS) {
      lastDtcPoll = millis();
      readDTCs();
    }
    return;
  }

  uint8_t testerPresent[] = {0x3E, 0x01};
  int sentLen = sendKWPRequest(testerPresent, sizeof(testerPresent));
  uint8_t tpResp[16];
  int n = readKLineBytes(tpResp, sizeof(tpResp), sentLen, 150);
  if (n <= sentLen) {
    ecuConnected = false;
    return;
  }

  uint8_t val[4];
  if (requestPID(0x05, val, 1) == 1) currentECT = (int)val[0] - 40;
  if (requestPID(0x42, val, 2) == 2) currentVolt = (((uint16_t)val[0] * 256) + val[1]) / 1000.0f;
  if (requestPID(0x0F, val, 1) == 1) currentIAT = (int)val[0] - 40;
  if (requestPID(0x14, val, 2) == 2) currentO2Voltage = val[0] / 200.0f;
  if (requestPID(0x04, val, 1) == 1) currentEngineLoad = (uint8_t)(((uint16_t)val[0] * 100) / 255);
  if (requestPID(0x0E, val, 1) == 1) currentIgnitionTiming = (int8_t)(((int)val[0] / 2) - 64);

  // Extended PIDs (queried only if discovered supported)
  if (isPidSupported(0x03) && requestPID(0x03, val, 2) >= 1) currentFuelSysStatus = val[0];
  if (isPidSupported(0x06) && requestPID(0x06, val, 1) == 1) currentSTFT = (int8_t)(((int)val[0] * 100) / 128 - 100);
  if (isPidSupported(0x07) && requestPID(0x07, val, 1) == 1) currentLTFT = (int8_t)(((int)val[0] * 100) / 128 - 100);
  if (isPidSupported(0x33) && requestPID(0x33, val, 1) == 1) currentBaro = val[0];

  bool gotRuntime = false;
  if (isPidSupported(0x1F) && requestPID(0x1F, val, 2) == 2) {
    currentRunTime = ((uint16_t)val[0] << 8) | val[1];
    gotRuntime = true;
  }
  if (!gotRuntime) {
    static unsigned long ecuStartMs = 0;
    if (ecuStartMs == 0) ecuStartMs = millis();
    currentRunTime = (uint16_t)((millis() - ecuStartMs) / 1000);
  }

  if (requestPID(0x51, val, 1) == 1) {
    if (lastPid51Val != 0xFF && val[0] != lastPid51Val) pid51ChangesWithStand = true;
    lastPid51Val = val[0];
    if (pid51ChangesWithStand) {
      if (val[0] == 0x00) currentMotorcycleSwitches &= ~0x01;
      else currentMotorcycleSwitches |= 0x01;
    }
  }

  if (currentRPM > 400) {
    float loadFactor = (currentEngineLoad > 0) ? (0.55f + (currentEngineLoad / 100.0f) * 0.65f) : 0.65f;
    float tpsFactor = 1.0f + (currentTPS / 100.0f) * 1.8f;
    currentInjectorTi = (uint16_t)(1950.0f * loadFactor * tpsFactor);
  } else {
    currentInjectorTi = 0;
  }

  if (millis() - lastDtcPoll >= DTC_POLL_INTERVAL_MS) {
    lastDtcPoll = millis();
    readDTCs();
  }
  updateTripPeaks();
  checkSafetyAlerts();
}

// ============================================================
//  SMART IGNITION WARNING
// ============================================================
static bool preWarnTickDone = false;
static float idleBaseVolt = 0.0f;

void updateIgnitionWarning() {
  if (!ecuConnected) {
    engineOffTimerActive = false;
    return;
  }
  if (currentRPM == 0 && currentSpeed == 0) {
    if (!engineOffTimerActive) {
      engineOffTimerActive = true;
      engineOffSince = millis();
      lastIgnitionWarn = 0;
      ignitionWarnCount = 0;
      ignitionWarnSnoozed = false;
      preWarnTickDone = false;
      idleBaseTPS = currentTPS;
      idleBaseVolt = currentVolt;
      return;
    }
    if (idleBaseTPS == 0xFF) idleBaseTPS = currentTPS;
    if (idleBaseVolt <= 1.0f) idleBaseVolt = currentVolt;
    int tpsDelta = abs((int)currentTPS - (int)idleBaseTPS);
    float voltDelta = fabsf(currentVolt - idleBaseVolt);

    if (voltDelta >= 0.08f) {
      idleBaseVolt = currentVolt;
      engineOffSince = millis();
      preWarnTickDone = false;
    }
    if (tpsDelta >= 3 || currentTPS >= 16) {
      engineOffSince = millis();
      preWarnTickDone = false;
      if (ignitionWarnCount > 0 || currentTPS >= 16) {
        if (!ignitionWarnSnoozed) {
          stopDoMixiAudio();
          beepActive = false;
          buzzerOff();
          ignitionWarnSnoozed = true;
        }
      }
    }
    if (ignitionWarnSnoozed || ignitionWarnCount >= IGNITION_WARN_MAX_COUNT) return;
    if (deviceConnected) {
      engineOffSince = millis();
      preWarnTickDone = false;
      return;
    }

    unsigned long waitThresholdMs = IGNITION_WARN_MS;
    unsigned long refStartMs = engineOffSince;
    if (everBleConnected && bleDisconnectedAt > 0) {
      waitThresholdMs = IGNITION_WARN_BLE_AWAY_MS;
      refStartMs = (bleDisconnectedAt > engineOffSince) ? bleDisconnectedAt : engineOffSince;
    } else if (currentMotorcycleSwitches & 0x01) {
      waitThresholdMs = IGNITION_WARN_SIDESTAND_MS;
    } else if (inferredIdlingStop) {
      waitThresholdMs = IGNITION_WARN_IDLING_STOP_MS;
    }

    unsigned long now = millis();
    unsigned long elapsedOff = now - refStartMs;

    if (!preWarnTickDone && ignitionWarnCount == 0 && waitThresholdMs > 12000UL &&
        elapsedOff >= (waitThresholdMs - 10000UL) && elapsedOff < waitThresholdMs) {
      preWarnTickDone = true;
      if (soundConfig & SOUND_FLAG_IGNITION_WARN) queueBeeps(BEEP_PRE_WARN_TICK, BEEP_PRE_WARN_TICK_LEN);
    }

    if (elapsedOff >= waitThresholdMs &&
        (lastIgnitionWarn == 0 || now - lastIgnitionWarn >= IGNITION_WARN_REPEAT_MS)) {
      lastIgnitionWarn = now;
      ignitionWarnCount++;
      if (soundConfig & SOUND_FLAG_IGNITION_WARN) triggerWarnAudio();
    }
  } else {
    engineOffTimerActive = false;
    ignitionWarnCount = 0;
    ignitionWarnSnoozed = false;
    preWarnTickDone = false;
    idleBaseTPS = 0xFF;
    idleBaseVolt = 0.0f;
  }
}

void setup() {
  Serial.begin(115200);
  delay(50);
  REG_CLR_BIT(RTC_CNTL_BROWN_OUT_REG, RTC_CNTL_BROWN_OUT_ENA);
  REG_CLR_BIT(RTC_CNTL_BROWN_OUT_REG, RTC_CNTL_BROWN_OUT_RST_ENA);

  soundPrefs.begin("snd_cfg", false);
  bleDeviceName = soundPrefs.getString("ble_name", "HONDA AB125 Lor");
  if (bleDeviceName.length() == 0 || bleDeviceName == "Honda_AB2025_Dash") {
    bleDeviceName = "HONDA AB125 Lor";
  }
  soundConfig = soundPrefs.getUChar("flags", SOUND_FLAG_ALL);
  i2sVolIdx = soundPrefs.getUChar("i2s_vol", 0) % 5;
  dspProfile = soundPrefs.getUChar("dsp_prof", 0) % 4;
  stealthMode = (soundPrefs.getUChar("stealth", 0) != 0);
  useCustomBootMusic = (soundPrefs.getUChar("use_cust", 0) != 0);
  useCustomWarnMusic = (soundPrefs.getUChar("use_custw", 0) != 0);
  selectedBootTrack = soundPrefs.getUChar("boot_trk", TRACK_BOOT_OKAERINASAI);
  if (selectedBootTrack > TRACK_BOOT_DOMIXI) selectedBootTrack = TRACK_BOOT_OKAERINASAI;
  selectedWarnTrack = soundPrefs.getUChar("warn_trk", TRACK_WARN_VI);
  if (selectedWarnTrack != TRACK_WARN_VI && selectedWarnTrack != TRACK_WARN_JP && selectedWarnTrack != TRACK_WARN_BEEP_ONLY) {
    selectedWarnTrack = TRACK_WARN_VI;
  }
  bootBtnCycleIdx = (selectedBootTrack + 1) % BUILTIN_TRACK_COUNT;

  cfgShiftRpm = soundPrefs.getUShort("t_shift", 9000);
  cfgSpeedWarnKmh = soundPrefs.getUChar("t_spd", 80);
  cfgEctWarnC = soundPrefs.getChar("t_ect", 105);
  cfgVoltLow10 = soundPrefs.getUChar("t_vlo", 118);
  cfgVoltHigh10 = soundPrefs.getUChar("t_vhi", 152);

  ledcAttach(BUZZER_PIN, BUZZER_TONE_HZ, 8);
  buzzerOff();

  pinMode(BTN_BOOT_PIN, INPUT_PULLUP);
  initI2SAudio();
  KLineSerial.begin(K_LINE_BAUD, SERIAL_8N1, RX_PIN, TX_PIN);
  setupBLE();
}

// 32-Byte Super Telemetry (100% backward-compatible with 12B, 20B, 21B parsers)
void sendTelemetryPacket() {
  uint8_t pkt[32];
  pkt[0] = (uint8_t)(currentRPM >> 8);
  pkt[1] = (uint8_t)(currentRPM & 0xFF);
  pkt[2] = currentSpeed;
  pkt[3] = (uint8_t)currentECT;
  pkt[4] = currentTPS;
  uint16_t voltScaled = (uint16_t)(currentVolt * 100.0f + 0.5f);
  pkt[5] = (uint8_t)(voltScaled >> 8);
  pkt[6] = (uint8_t)(voltScaled & 0xFF);
  pkt[7] = (uint8_t)currentIAT;
  uint16_t o2Scaled = (uint16_t)(currentO2Voltage * 100.0f + 0.5f);
  pkt[8] = (uint8_t)(o2Scaled >> 8);
  pkt[9] = (uint8_t)(o2Scaled & 0xFF);

  uint8_t flags = 0;
  if (ecuConnected) flags |= STATUS_FLAG_ECU_CONNECTED;
  if (currentDTCCount > 0) flags |= STATUS_FLAG_DTC_PRESENT;
  if (wifiOtaActive) flags |= STATUS_FLAG_WIFI_OTA_ON;
  pkt[10] = flags;

  uint8_t crc12 = 0;
  for (int i = 0; i < 11; i++) crc12 ^= pkt[i];
  pkt[11] = crc12;

  pkt[12] = (uint8_t)currentIgnitionTiming;
  pkt[13] = (uint8_t)(currentInjectorTi >> 8);
  pkt[14] = (uint8_t)(currentInjectorTi & 0xFF);
  pkt[15] = currentMotorcycleSwitches;
  pkt[16] = (uint8_t)(currentRunTime >> 8);
  pkt[17] = (uint8_t)(currentRunTime & 0xFF);
  pkt[18] = currentEngineLoad;

  uint8_t crc20 = 0;
  for (int i = 0; i < 19; i++) crc20 ^= pkt[i];
  pkt[19] = crc20;

  pkt[20] = FW_VERSION;

  // Extended v3.0 Telemetry (bytes 21..31)
  pkt[21] = currentMAP;
  pkt[22] = (uint8_t)currentSTFT;
  pkt[23] = (uint8_t)currentLTFT;
  pkt[24] = currentBaro;
  pkt[25] = currentFuelSysStatus;
  pkt[26] = healthFlags;
  pkt[27] = (uint8_t)(tripPeakRpm >> 8);
  pkt[28] = (uint8_t)(tripPeakRpm & 0xFF);
  pkt[29] = tripMaxSpeed;
  pkt[30] = (uint8_t)tripMaxEct;

  uint8_t crc32 = 0;
  for (int i = 0; i < 31; i++) crc32 ^= pkt[i];
  pkt[31] = crc32;

  bleSendTelemetry(pkt, 32);
}

void loop() {
  updateBeeper();
  updateMelody();
  updateBootJingle();
  checkBootButtonAudio();
  handleDeferredTasks();
  handleOtaTasks();

  if (!uploadInProgress && !otaInProgress && (!deviceConnected || (millis() - bleConnectedAt >= 1200))) {
    unsigned long now = millis();
    if (!wifiOtaActive) {
      if (!ecuConnected) {
        if (now - lastConnectAttempt >= CONNECT_RETRY_MS) {
          lastConnectAttempt = now;
          ecuConnected = tryConnectECU();
          if (ecuConnected) {
            lastFastPoll = 0;
            lastSlowPoll = 0;
            consecutiveFastFail = 0;
          }
        }
      } else {
        if (now - lastFastPoll >= FAST_POLL_INTERVAL_MS) {
          lastFastPoll = now;
          pollFast();
        }
        if (now - lastSlowPoll >= SLOW_POLL_INTERVAL_MS) {
          lastSlowPoll = now;
          pollSlow();
        }
      }
      updateIgnitionWarning();
    }

    static uint16_t lastRPM = 0xFFFF;
    static uint8_t lastSpeed = 0xFF;
    static int8_t lastECT = -128;
    static uint8_t lastTPS = 0xFF;
    static float lastVolt = -1;
    static int8_t lastIAT = -128;
    static float lastO2Voltage = -1;
    static uint8_t lastEngineLoad = 0xFF;
    static uint8_t lastMAP = 0xFF;
    static int8_t lastIgnitionTiming = -128;
    static uint16_t lastInjectorTi = 0xFFFF;
    static uint8_t lastMotorcycleSwitches = 0xFF;
    static int8_t lastSTFT = -128;
    static int8_t lastLTFT = -128;
    static uint8_t lastHealthFlags = 0xFF;
    static bool lastEcuConnectedSent = false;
    static bool lastWifiOtaSent = false;
    static int lastDtcCountSent = -1;
    static unsigned long lastForceResendBurst = 0;
    static unsigned long lastTelemetrySend = 0;

    if (forceResendData) {
      if (millis() < forceResendUntil) {
        if (millis() - lastForceResendBurst >= 300) {
          lastForceResendBurst = millis();
          lastRPM = 0xFFFF;
          lastEcuConnectedSent = !ecuConnected;
        }
      } else {
        forceResendData = false;
      }
    }

    bool changed = currentRPM != lastRPM || currentSpeed != lastSpeed ||
                   currentECT != lastECT || currentTPS != lastTPS ||
                   fabsf(currentVolt - lastVolt) >= 0.05f ||
                   currentIAT != lastIAT ||
                   fabsf(currentO2Voltage - lastO2Voltage) >= 0.02f ||
                   currentEngineLoad != lastEngineLoad ||
                   currentMAP != lastMAP ||
                   currentIgnitionTiming != lastIgnitionTiming ||
                   abs((int)currentInjectorTi - (int)lastInjectorTi) >= 50 ||
                   currentMotorcycleSwitches != lastMotorcycleSwitches ||
                   currentSTFT != lastSTFT || currentLTFT != lastLTFT ||
                   healthFlags != lastHealthFlags ||
                   ecuConnected != lastEcuConnectedSent ||
                   wifiOtaActive != lastWifiOtaSent;

    if (deviceConnected && ((changed && millis() - lastTelemetrySend >= 30) || (millis() - lastTelemetrySend >= 800))) {
      sendTelemetryPacket();
      lastRPM = currentRPM; lastSpeed = currentSpeed; lastECT = currentECT;
      lastTPS = currentTPS; lastVolt = currentVolt; lastIAT = currentIAT;
      lastO2Voltage = currentO2Voltage; lastEngineLoad = currentEngineLoad;
      lastMAP = currentMAP; lastIgnitionTiming = currentIgnitionTiming;
      lastInjectorTi = currentInjectorTi; lastMotorcycleSwitches = currentMotorcycleSwitches;
      lastSTFT = currentSTFT; lastLTFT = currentLTFT; lastHealthFlags = healthFlags;
      lastEcuConnectedSent = ecuConnected; lastWifiOtaSent = wifiOtaActive;
      lastTelemetrySend = millis();
    }

    if (currentDTCCount != lastDtcCountSent) {
      lastDtcCountSent = currentDTCCount;
      String joined = "";
      for (int i = 0; i < currentDTCCount; i++) {
        if (i > 0) joined += ",";
        joined += currentDTCs[i];
      }
      bleSendDtc(joined);
    }

    delay(1);
  } else {
    delay(10);
  }
}
