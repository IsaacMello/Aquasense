// No AquaSense com envio por Wi-Fi para o MySQL (NodeMCU ESP8266)
// DS18B20 no D0, ADS1115 no I2C (D1/D2)
// Copie config.example.h para config.h antes de gravar
// Bibliotecas: Adafruit ADS1X15, OneWire, DallasTemperature, MySQL Connector Arduino
// Monitor serial 115200

#include <Arduino.h>
#include <Wire.h>
#include <ESP8266WiFi.h>
#include <WiFiClient.h>
#include <time.h>
#include <Adafruit_ADS1X15.h>
#include <OneWire.h>
#include <DallasTemperature.h>
#include <MySQL_Connection.h>
#include <MySQL_Cursor.h>
#include "config.h"

#define ADS_ADDR 0x48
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

WiFiClient client;
MySQL_Connection conn((Client *)&client);

bool adsOk = false;
bool dsOk = false;

struct Reading {
  float wt, ph, tds, tu, rn;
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

// FC-37: tensao alta = seco. O banco usa rn baixo quando chove (limite 500).
float calcRn(float v) {
  float s = RAIN_DRY_V - RAIN_WET_V;
  if (fabsf(s) < 0.001f) return NAN;
  float seco = clampf((v - RAIN_WET_V) / s, 0, 1);
  return seco * 1023.0f;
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

Reading readAll() {
  Reading r;
  r.wt = r.ph = r.tds = r.tu = r.rn = NAN;
  r.wt = readWaterTemp();
  if (adsOk) {
    float vPh = adsVolts(0);
    float vTds = adsVolts(1);
    float vTurb = adsVolts(2);
    float vRain = adsVolts(3);
    r.ph = calcPh(vPh);
    r.tds = calcTds(vTds, r.wt);
    r.tu = calcTurbidity(vTurb);
    r.rn = calcRn(vRain);
  }
  return r;
}

void printCampo(float v, int d) {
  if (isnan(v)) Serial.print(F("null"));
  else Serial.print(v, d);
}

void printJson(const Reading& r, unsigned long ts) {
  Serial.print(F("{\"id\":\""));
  Serial.print(DEVICE_ID);
  Serial.print(F("\",\"ts\":"));
  Serial.print(ts);
  Serial.print(F(",\"wt\":"));
  printCampo(r.wt, 2);
  Serial.print(F(",\"ph\":"));
  printCampo(r.ph, 2);
  Serial.print(F(",\"tds\":"));
  printCampo(r.tds, 1);
  Serial.print(F(",\"tu\":"));
  printCampo(r.tu, 1);
  Serial.print(F(",\"rn\":"));
  printCampo(r.rn, 0);
  Serial.println(F("}"));
}

void sqlCampo(char *out, size_t n, float v, int casas) {
  if (isnan(v)) {
    strncpy(out, "NULL", n);
    out[n - 1] = 0;
    return;
  }
  dtostrf(v, 1, casas, out);
}

bool conectarWifi() {
  if (WiFi.status() == WL_CONNECTED) return true;

  Serial.print(F("Conectando no Wi-Fi "));
  Serial.println(WIFI_SSID);
  WiFi.mode(WIFI_STA);
  WiFi.begin(WIFI_SSID, WIFI_PASSWORD);

  unsigned long inicio = millis();
  while (WiFi.status() != WL_CONNECTED && millis() - inicio < 20000UL) {
    delay(400);
    Serial.print('.');
  }
  Serial.println();

  if (WiFi.status() != WL_CONNECTED) {
    Serial.println(F("Wi-Fi falhou"));
    return false;
  }

  Serial.print(F("Wi-Fi ok, IP "));
  Serial.println(WiFi.localIP());
  return true;
}

void sincronizarHora() {
  configTime(-3 * 3600, 0, "pool.ntp.org", "time.google.com");
  Serial.print(F("Sincronizando hora"));
  time_t agora = time(nullptr);
  unsigned long inicio = millis();
  while (agora < 100000 && millis() - inicio < 15000UL) {
    delay(400);
    Serial.print('.');
    agora = time(nullptr);
  }
  Serial.println();
  if (agora < 100000) Serial.println(F("NTP falhou, ts pode sair errado"));
  else Serial.println(F("Hora ok"));
}

bool resolverMysql(IPAddress &ip) {
  if (WiFi.hostByName(MYSQL_HOST, ip)) return true;
  // se o DNS falhar, tenta o host como IP
  if (ip.fromString(MYSQL_HOST)) return true;
  Serial.println(F("Não resolveu o host do MySQL"));
  return false;
}

bool ensureMysql() {
  if (!conectarWifi()) return false;
  if (conn.connected()) return true;

  IPAddress ip;
  if (!resolverMysql(ip)) return false;

  Serial.print(F("Conectando no MySQL "));
  Serial.print(ip);
  Serial.print(':');
  Serial.println(MYSQL_PORT);

  if (!conn.connect(ip, MYSQL_PORT, (char *)MYSQL_USER, (char *)MYSQL_PASS)) {
    Serial.println(F("MySQL falhou"));
    return false;
  }

  Serial.println(F("MySQL ok"));
  return true;
}

bool gravarLeitura(const Reading& r, unsigned long ts) {
  if (!ensureMysql()) return false;

  char wt[16], ph[16], tds[16], tu[16], rn[16];
  sqlCampo(wt, sizeof(wt), r.wt, 2);
  sqlCampo(ph, sizeof(ph), r.ph, 2);
  sqlCampo(tds, sizeof(tds), r.tds, 1);
  sqlCampo(tu, sizeof(tu), r.tu, 1);
  sqlCampo(rn, sizeof(rn), r.rn, 0);

  char query[256];
  snprintf(query, sizeof(query),
           "INSERT INTO %s.leitura (id,ts,wt,ph,tds,tu,rn) VALUES ('%s',%lu,%s,%s,%s,%s,%s)",
           MYSQL_DB, DEVICE_ID, ts, wt, ph, tds, tu, rn);

  Serial.println(query);

  MySQL_Cursor *cur = new MySQL_Cursor(&conn);
  cur->execute(query);
  delete cur;
  return true;
}

void setup() {
  Serial.begin(115200);
  delay(500);
  Serial.println(F("\nAquaSense no Wi-Fi"));

  Wire.begin(PIN_I2C_SDA, PIN_I2C_SCL);
  adsOk = ads.begin(ADS_ADDR);
  if (adsOk) {
    ads.setGain(GAIN_TWOTHIRDS);
    Serial.println(F("[ADS1115] OK"));
  } else {
    Serial.println(F("[ADS1115] FALHA"));
  }

  if (refreshDs()) Serial.printf("[DS18B20] OK T=%.2f\n", readWaterTemp());
  else Serial.println(F("[DS18B20] FALHA"));

  conectarWifi();
  sincronizarHora();
  ensureMysql();
  Serial.println(F("Iniciando...\n"));
}

void loop() {
  static unsigned long last = 0;
  unsigned long now = millis();
  if (now - last < SAMPLE_INTERVAL_MS) return;
  last = now;

  Reading r = readAll();
  unsigned long ts = (unsigned long)time(nullptr);
  printJson(r, ts);
  gravarLeitura(r, ts);
}
