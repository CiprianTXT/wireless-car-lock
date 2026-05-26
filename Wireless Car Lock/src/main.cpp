#include <Arduino.h>
#include <esp_log.h>
#include "pins.h"
#include "ble_service.h"
#include "car_lock.h"
#include "sensors.h"
#include "display_manager.h"

// Mutex for thread-safe serial output
SemaphoreHandle_t serialMutex = nullptr;

void serialLog(const char* format, ...) {
    if (serialMutex == nullptr) return;
    if (xSemaphoreTake(serialMutex, pdMS_TO_TICKS(100))) {
        va_list args;
        va_start(args, format);
        char buf[256];
        vsnprintf(buf, sizeof(buf), format, args);
        va_end(args);
        Serial.print(buf);
        xSemaphoreGive(serialMutex);
    }
}

void setup() {
    esp_log_level_set("*", ESP_LOG_NONE);

    Serial.begin(115200);
    serialMutex = xSemaphoreCreateMutex();
    displaySetup();
    carLockSetup();
    sensorsSetup();
    bleSetup();
}

void loop() {
    checkTouch();
    updateLockLED();
    updateDHT();
}
