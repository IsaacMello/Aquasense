// No AquaSense com LoRa 433 MHz (NodeMCU ESP8266)
// DS18B20 no D0 com resistor 4k7
// ADS1115 no I2C (D1/D2)
// LoRa: SPI D5/D6/D7, CS=D8, DIO0=D4, RST=TX
// Bibliotecas: LoRa (Sandeep Mistry), OneWire, DallasTemperature, Adafruit ADS1X15
// Monitor serial 115200, leitura a cada 30 s

#include <Wire.h>
#include <SPI.h>
#include <LoRa.h>
#include <Adafruit_ADS1X15.h>
#include <OneWire.h>
#include <DallasTemperature.h>

#define DEVICE_ID "NODE-01"
#define SAMPLE_INTERVAL_MS 30000UL

#define PIN_I2C_SDA 4
#define PIN_I2C_SCL 5
#define PIN_DS18B20 16
#define PIN_LORA_SS 15
#define PIN_LORA_RST 1
#define PIN_LORA_DIO0 2

#define PH_SLOPE 3.50f
#define PH_OFFSET 0.00f
#define TDS_FACTOR 500.0f
#define TURB_V_CLEAR 4.0f
#define TURB_V_DIRTY 1.0f
#define TURB_NTU_MAX 100.0f
#define RAIN_DRY_V 3.0f
#define RAIN_WET_V 1.0f

Adafruit_ADS1115 ads;
OneWire oneWire(PIN_DS18B20);
DallasTemperature ds18b20(&oneWire);

bool adsOk = false;
bool dsOk = false;
bool loraOk = false;
uint32_t seq = 0;

struct Reading {
  float waterTemp, ph, tds, turbidity, rain;
  float vPh, vTds, vTurb, vRain;
};

float clampf(float v, float lo, float hi) {
  if (isnan(v)) return v;
  if (v < lo) return lo;
  if (v > hi) return hi;
  return v;
}

float adsVolts(int ch) {
  return ads.readADC_SingleEnded(ch) * 0.1875f / 1000.0f;
}

float calcPh(float v) {
  return PH_SLOPE * v + PH_OFFSET;
}

float calcTds(float v, float wt) {
  float t = isnan(wt) ? 25 : wt;
  float c = 1 + 0.02f * (t - 25);
  if (c < 0.1f) c = 0.1f;
  return clampf((v / c) * TDS_FACTOR, 0, 2000);
}

float calcTurbidity(float v) {
  float s = TURB_V_CLEAR - TURB_V_DIRTY;
  if (fabsf(s) < 0.001f) return NAN;
  return clampf((TURB_V_CLEAR - v) / s * TURB_NTU_MAX, 0, TURB_NTU_MAX * 3);
}

float calcRain(float v) {
  float s = RAIN_DRY_V - RAIN_WET_V;
  if (fabsf(s) < 0.001f) return NAN;
  return clampf((RAIN_DRY_V - v) / s, 0, 1);
}

float nanAs(float v) {
  return isnan(v) ? -999.0f : v;
}

bool refreshDs() {
  ds18b20.begin();
  ds18b20.setWaitForConversion(true);
  dsOk = ds18b20.getDeviceCount() >= 1;
  return dsOk;
}

float readWaterTemp() {
  if (!dsOk && !refreshDs()) return NAN;
  ds18b20.requestTemperatures();
  float wt = ds18b20.getTempCByIndex(0);
  if (wt == DEVICE_DISCONNECTED_C || wt <= -55 || wt >= 125 || wt == 85) return NAN;
  return wt;
}

bool initLora() {
  pinMode(PIN_LORA_SS, OUTPUT);
  digitalWrite(PIN_LORA_SS, HIGH);
  LoRa.setPins(PIN_LORA_SS, PIN_LORA_RST, PIN_LORA_DIO0);
  if (!LoRa.begin(433E6)) {
    Serial.println(F("[LoRa] FALHA"));
    return false;
  }
  LoRa.setSpreadingFactor(7);
  LoRa.setSignalBandwidth(125E3);
  LoRa.setCodingRate4(5);
  LoRa.enableCrc();
  LoRa.setSyncWord(0x12);
  Serial.println(F("[LoRa] OK @ 433 MHz"));
  return true;
}

Reading readAll() {
  Reading r;
  r.waterTemp = r.ph = r.tds = r.turbidity = r.rain = NAN;
  r.vPh = r.vTds = r.vTurb = r.vRain = NAN;
  r.waterTemp = readWaterTemp();
  if (adsOk) {
    r.vPh = adsVolts(0);
    r.vTds = adsVolts(1);
    r.vTurb = adsVolts(2);
    r.vRain = adsVolts(3);
    r.ph = calcPh(r.vPh);
    r.tds = calcTds(r.vTds, r.waterTemp);
    r.turbidity = calcTurbidity(r.vTurb);
    r.rain = calcRain(r.vRain);
  }
  return r;
}

void printCampo(float v, int d) {
  if (isnan(v)) Serial.print(F("null"));
  else Serial.print(v, d);
}

void printJson(const Reading& r, uint32_t ts) {
  Serial.print(F("{\"device_id\":\""));
  Serial.print(DEVICE_ID);
  Serial.print(F("\",\"seq\":"));
  Serial.print(seq);
  Serial.print(F(",\"ts_ms\":"));
  Serial.print(ts);
  Serial.print(F(",\"water_temp\":"));
  printCampo(r.waterTemp, 2);
  Serial.print(F(",\"ph\":"));
  printCampo(r.ph, 2);
  Serial.print(F(",\"tds\":"));
  printCampo(r.tds, 1);
  Serial.print(F(",\"turbidity\":"));
  printCampo(r.turbidity, 1);
  Serial.print(F(",\"rain\":"));
  printCampo(r.rain, 2);
  Serial.print(F(",\"v_ph\":"));
  printCampo(r.vPh, 3);
  Serial.print(F(",\"v_tds\":"));
  printCampo(r.vTds, 3);
  Serial.print(F(",\"v_turb\":"));
  printCampo(r.vTurb, 3);
  Serial.print(F(",\"v_rain\":"));
  printCampo(r.vRain, 3);
  Serial.print(F(",\"lora\":"));
  Serial.print(loraOk ? 1 : 0);
  Serial.println(F("}"));
}

void sendLora(const Reading& r) {
  if (!loraOk) return;
  char buf[128];
  snprintf(buf, sizeof(buf), "%s,%lu,%.2f,%.2f,%.0f,%.0f,%.2f",
           DEVICE_ID, (unsigned long)seq,
           nanAs(r.waterTemp), nanAs(r.ph), nanAs(r.tds), nanAs(r.turbidity), nanAs(r.rain));
  LoRa.beginPacket();
  LoRa.print(buf);
  if (!LoRa.endPacket()) {
    Serial.println(F("[LoRa] TX falhou"));
    return;
  }
  Serial.print(F("[LoRa] TX: "));
  Serial.println(buf);
}

void setup() {
  Serial.begin(115200);
  delay(500);
  Serial.println(F("\nAquaSense no LoRa 433 MHz"));

  Wire.begin(PIN_I2C_SDA, PIN_I2C_SCL);
  adsOk = ads.begin(0x48);
  if (adsOk) {
    ads.setGain(GAIN_TWOTHIRDS);
    Serial.println(F("[ADS1115] OK"));
  } else {
    Serial.println(F("[ADS1115] FALHA"));
  }

  if (refreshDs()) Serial.printf("[DS18B20] OK T=%.2f\n", readWaterTemp());
  else Serial.println(F("[DS18B20] FALHA"));

  loraOk = initLora();
  Serial.println(F("Iniciando (30s)...\n"));
}

void loop() {
  static uint32_t last = 0;
  uint32_t now = millis();
  if (now - last < SAMPLE_INTERVAL_MS) return;
  last = now;
  seq++;

  Reading r = readAll();
  printJson(r, now);
  sendLora(r);
}
