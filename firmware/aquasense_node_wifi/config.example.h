#pragma once

// Copie este arquivo para config.h e preencha com os dados da rede e do banco.
// Não envie o config.h para o Git.

#define WIFI_SSID "sua-rede"
#define WIFI_PASSWORD "sua-senha"

#define MYSQL_HOST "seu-servidor"
#define MYSQL_PORT 3307
#define MYSQL_USER "seu-usuario"
#define MYSQL_PASS "sua-senha-mysql"
#define MYSQL_DB "aquasense"

#define DEVICE_ID "N1"
#define SAMPLE_INTERVAL_MS 3600000UL  // 30000UL para testes

#define PIN_I2C_SDA 4
#define PIN_I2C_SCL 5
#define PIN_DS18B20 16
