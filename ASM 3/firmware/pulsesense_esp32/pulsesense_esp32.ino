/*
 * PulseSense firmware – ESP32 DevKit V1 + MAX30102 (COS30017 Assignment 3)
 *
 * Wiring (I2C):
 *   MAX30102 VIN -> 3V3     GND -> GND
 *   MAX30102 SDA -> GPIO21  SCL -> GPIO22   INT -> GPIO19 (không bắt buộc)
 *
 * Chức năng:
 *   - Đọc IR/RED ở 100 Hz, phát hiện nhịp (SparkFun heartRate.h), tính BPM trung bình 4 nhịp.
 *   - Ước lượng SpO2 bằng tỉ số (AC/DC)red / (AC/DC)ir trên cửa sổ 2 s.
 *   - Lọc sóng PPG (bỏ DC + low-pass), hạ mẫu xuống 25 Hz cho đồ thị trên app.
 *   - Phục vụ 2 kiểu truyền (để làm thí nghiệm Investigation):
 *       HTTP  : GET http://<ip>/api/live?since=<seq>   (app poll định kỳ)
 *               GET http://<ip>/api/info
 *       WebSocket: ws://<ip>:81/   (ESP32 tự đẩy gói JSON mỗi 200 ms)
 *   - WiFiManager: lần đầu chạy tạo AP "PulseSense-Setup" để chọn Wi-Fi, không hard-code mật khẩu.
 *   - mDNS: http://pulsesense.local
 *
 * Thư viện: SparkFun MAX3010x, WiFiManager (tzapu), WebSockets (Links2004), ArduinoJson 7.
 */
#include <Wire.h>
#include <WiFi.h>
#include <WebServer.h>
#include <ESPmDNS.h>
#include <WiFiManager.h>
#include <WebSocketsServer.h>
#include <ArduinoJson.h>
#include "MAX30105.h"
#include "heartRate.h"

#define FW_VERSION "1.0.0"
#define PIN_SDA 21
#define PIN_SCL 22
#define PIN_LED 2               // LED onboard: nháy theo nhịp tim
#define FINGER_THRESHOLD 50000  // IR thô thấp hơn ngưỡng này = không có ngón tay

MAX30105 sensor;
WebServer http(80);
WebSocketsServer ws(81);

// ------------------------------------------------------------------ trạng thái đo
static const uint8_t BEAT_AVG_SIZE = 4;
uint8_t beatRates[BEAT_AVG_SIZE];
uint8_t beatIndex = 0, beatCount = 0;
uint32_t lastBeatMs = 0;
float bpm = 0;          // nhịp tức thời
int bpmAvg = 0;         // trung bình 4 nhịp gần nhất
int spo2 = 0;
bool finger = false;
uint32_t lastIrRaw = 0;

// Bộ lọc sóng
float irDc = 0, redDc = 0, lp = 0;
uint8_t decim = 0;

// Thống kê SpO2 trong cửa sổ 200 mẫu (2 s @100 Hz)
float irAcSq = 0, redAcSq = 0, irDcSum = 0, redDcSum = 0;
uint16_t spo2Win = 0;

// Ring buffer sóng 25 Hz: lưu 256 mẫu (~10 s) kèm số thứ tự tăng dần
static const uint16_t WAVE_CAP = 256;
int16_t wave[WAVE_CAP];
uint32_t waveSeq = 0;  // seq của mẫu mới nhất (mẫu đầu tiên có seq = 1)

uint32_t lastWsPush = 0;
uint32_t wsLastSentSeq = 0;
uint32_t httpRequests = 0;

// ------------------------------------------------------------------ xử lý mẫu
void pushWave(int16_t v) {
  waveSeq++;
  wave[waveSeq % WAVE_CAP] = v;
}

void processSample(uint32_t ir, uint32_t red) {
  lastIrRaw = ir;
  finger = ir > FINGER_THRESHOLD;

  if (irDc == 0) { irDc = ir; redDc = red; }
  irDc = irDc * 0.95f + ir * 0.05f;
  redDc = redDc * 0.95f + red * 0.05f;
  float irAc = ir - irDc;
  float redAc = red - redDc;

  // Low-pass rồi đảo dấu: máu tâm thu hấp thụ IR -> IR giảm, đảo lại để đỉnh hướng lên
  lp = lp * 0.7f + (-irAc) * 0.3f;
  if (++decim >= 4) {  // 100 Hz -> 25 Hz
    decim = 0;
    float clipped = constrain(finger ? lp : 0.0f, -32000.0f, 32000.0f);
    pushWave((int16_t)clipped);
  }

  // SpO2 (ratio of ratios, RMS AC)
  irAcSq += irAc * irAc; redAcSq += redAc * redAc;
  irDcSum += irDc; redDcSum += redDc;
  if (++spo2Win >= 200) {
    if (finger && irAcSq > 0) {
      float r = (sqrtf(redAcSq / spo2Win) / (redDcSum / spo2Win)) /
                (sqrtf(irAcSq / spo2Win) / (irDcSum / spo2Win));
      int est = (int)(110.0f - 25.0f * r);
      spo2 = constrain(est, 70, 100);
    } else {
      spo2 = 0;
    }
    irAcSq = redAcSq = irDcSum = redDcSum = 0;
    spo2Win = 0;
  }

  // Phát hiện nhịp
  if (finger && checkForBeat(ir)) {
    uint32_t now = millis();
    uint32_t delta = now - lastBeatMs;
    lastBeatMs = now;
    float instant = 60000.0f / delta;
    if (instant > 30 && instant < 220) {
      bpm = instant;
      beatRates[beatIndex++ % BEAT_AVG_SIZE] = (uint8_t)instant;
      if (beatCount < BEAT_AVG_SIZE) beatCount++;
      int sum = 0;
      for (uint8_t i = 0; i < beatCount; i++) sum += beatRates[i];
      bpmAvg = sum / beatCount;
      digitalWrite(PIN_LED, HIGH);
    }
  }
  if (!finger) { bpm = 0; bpmAvg = 0; beatCount = 0; }
  if (millis() - lastBeatMs > 80) digitalWrite(PIN_LED, LOW);
}

// ------------------------------------------------------------------ JSON
void fillLive(JsonDocument &doc, uint32_t since) {
  doc["bpm"] = bpmAvg;
  doc["instantBpm"] = (int)bpm;
  doc["spo2"] = spo2;
  doc["finger"] = finger;
  doc["ir"] = lastIrRaw;
  doc["seq"] = waveSeq;
  doc["hz"] = 25;
  doc["uptimeMs"] = millis();
  // chỉ gửi những mẫu app chưa có (tối đa 100 = 4 s)
  uint32_t from = since;
  if (waveSeq - from > 100 || from > waveSeq) from = waveSeq > 100 ? waveSeq - 100 : 0;
  JsonArray arr = doc["wave"].to<JsonArray>();
  for (uint32_t s = from + 1; s <= waveSeq; s++) arr.add(wave[s % WAVE_CAP]);
}

void sendJson(int code, JsonDocument &doc) {
  String out;
  serializeJson(doc, out);
  http.sendHeader("Access-Control-Allow-Origin", "*");
  http.sendHeader("Cache-Control", "no-store");
  http.send(code, "application/json", out);
}

void handleLive() {
  httpRequests++;
  uint32_t since = http.hasArg("since") ? strtoul(http.arg("since").c_str(), nullptr, 10) : 0;
  JsonDocument doc;
  fillLive(doc, since);
  sendJson(200, doc);
}

void handleInfo() {
  JsonDocument doc;
  doc["device"] = "PulseSense-ESP32";
  doc["sensor"] = "MAX30102";
  doc["fw"] = FW_VERSION;
  doc["ip"] = WiFi.localIP().toString();
  doc["rssi"] = WiFi.RSSI();
  doc["ssid"] = WiFi.SSID();
  doc["uptimeMs"] = millis();
  doc["wsPort"] = 81;
  doc["httpRequests"] = httpRequests;
  doc["wsClients"] = ws.connectedClients();
  sendJson(200, doc);
}

void wsEvent(uint8_t num, WStype_t type, uint8_t *payload, size_t len) {
  if (type == WStype_CONNECTED) {
    Serial.printf("[ws] client %u connected\n", num);
    wsLastSentSeq = waveSeq > 25 ? waveSeq - 25 : 0;
  } else if (type == WStype_DISCONNECTED) {
    Serial.printf("[ws] client %u disconnected\n", num);
  }
}

// ------------------------------------------------------------------ setup / loop
/** In ra mọi địa chỉ I2C trả lời – MAX30102 phải là 0x57. Giúp chẩn đoán dây lỏng. */
static void scanI2C() {
  Serial.print("[i2c] scan:");
  int n = 0;
  for (uint8_t addr = 1; addr < 127; addr++) {
    Wire.beginTransmission(addr);
    if (Wire.endTransmission() == 0) { Serial.printf(" 0x%02X", addr); n++; }
  }
  Serial.println(n ? "" : " no devices (check SDA/SCL/power)");
}

void setup() {
  Serial.begin(115200);
  pinMode(PIN_LED, OUTPUT);
  Serial.println("\nPulseSense firmware " FW_VERSION);

  Wire.begin(PIN_SDA, PIN_SCL);
  scanI2C();
  // Một số module rẻ có điện trở kéo lên yếu → 400 kHz lỗi, thử lại 100 kHz.
  bool found = sensor.begin(Wire, I2C_SPEED_FAST) || sensor.begin(Wire, I2C_SPEED_STANDARD);
  if (!found) {
    Serial.println("[sensor] MAX30102 NOT FOUND - check wiring SDA=21, SCL=22, VIN=3V3, GND");
  } else {
    // ledBrightness, sampleAverage, ledMode(2=Red+IR), sampleRate, pulseWidth, adcRange
    sensor.setup(0x1F, 4, 2, 400, 411, 4096);  // 400/4 = 100 Hz hiệu dụng
    Serial.println("[sensor] MAX30102 ready");
  }

  WiFiManager wm;
  wm.setConfigPortalTimeout(300);
  wm.setHostname("pulsesense");
  if (!wm.autoConnect("PulseSense-Setup")) {
    Serial.println("[wifi] portal timeout, restarting");
    ESP.restart();
  }
  Serial.print("[wifi] connected, IP = ");
  Serial.println(WiFi.localIP());
  WiFi.setSleep(false);  // giảm độ trễ cho dữ liệu thời gian thực

  if (MDNS.begin("pulsesense")) {
    MDNS.addService("http", "tcp", 80);
    Serial.println("[mdns] http://pulsesense.local");
  }

  http.on("/api/live", HTTP_GET, handleLive);
  http.on("/api/info", HTTP_GET, handleInfo);
  http.on("/", HTTP_GET, []() {
    http.send(200, "text/plain", "PulseSense ESP32 – try /api/info or /api/live");
  });
  http.begin();
  ws.begin();
  ws.onEvent(wsEvent);
  Serial.println("[http] :80 ready, [ws] :81 ready");
}

void loop() {
  sensor.check();
  while (sensor.available()) {
    processSample(sensor.getFIFOIR(), sensor.getFIFORed());
    sensor.nextSample();
  }

  http.handleClient();
  ws.loop();

  uint32_t now = millis();
  if (ws.connectedClients() > 0 && now - lastWsPush >= 200) {
    lastWsPush = now;
    JsonDocument doc;
    fillLive(doc, wsLastSentSeq);
    wsLastSentSeq = waveSeq;
    String out;
    serializeJson(doc, out);
    ws.broadcastTXT(out);
  }

  static uint32_t lastLog = 0;
  if (now - lastLog > 2000) {
    lastLog = now;
    Serial.printf("[live] finger=%d ir=%lu bpm=%d spo2=%d seq=%lu\n", finger, lastIrRaw, bpmAvg, spo2, waveSeq);
  }
}
