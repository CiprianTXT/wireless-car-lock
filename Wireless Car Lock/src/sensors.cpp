#include "sensors.h"
#include "pins.h"
#include "ble_service.h"
#include "car_lock.h"

extern void serialLog(const char* format, ...);

#include <DHT.h>

// DHT11
static DHT dht(DHT11_PIN, DHT11);
static unsigned long prevTimeDHT = 0;
static const unsigned long DHT_INTERVAL_MS = 2000;

// TTP223
static bool lastTouchState = LOW;
static unsigned long lastTouchTime = 0;
static const unsigned long TOUCH_DEBOUNCE_MS = 200;

void sensorsSetup() {
    dht.begin();
    pinMode(TTP223_PIN, INPUT);
}

void updateDHT() {
    unsigned long now = millis();
    if (now - prevTimeDHT < DHT_INTERVAL_MS) return;
    prevTimeDHT = now;

    float temp = dht.readTemperature();
    float hum  = dht.readHumidity();

    if (isnan(temp) || isnan(hum)) {
        serialLog("[DHT] Read failed\n");
        return;
    }

    updateTemperature(temp);
    updateHumidity(hum);
}

void checkTouch() {
    bool currentState = digitalRead(TTP223_PIN);

    // Detect rising edge with debounce
    if (currentState == HIGH && lastTouchState == LOW) {
        unsigned long now = millis();
        if (now - lastTouchTime >= TOUCH_DEBOUNCE_MS) {
            lastTouchTime = now;
            if (isTrustedDeviceConnected()) {
                serialLog("[TTP223] Trusted touch, toggling lock\n");
                toggleLock();
            } else {
                serialLog("[TTP223] Touch ignored, no trusted device\n");
            }
        }
    }
    lastTouchState = currentState;
}
