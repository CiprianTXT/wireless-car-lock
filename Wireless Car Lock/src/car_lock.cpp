#include "car_lock.h"
#include "pins.h"
#include "ble_service.h"

static bool locked = false;
static unsigned long prevTimeLockLED = 0;

void carLockSetup() {
    pinMode(CAR_LOCK_PIN, OUTPUT);
    digitalWrite(CAR_LOCK_PIN, HIGH);

    pinMode(BUZZER_PIN, OUTPUT);
    pinMode(LOCK_LED_PIN, OUTPUT);
    digitalWrite(LOCK_LED_PIN, LOW);
}

void toggleLock() {
    locked = !locked;

    // Audible feedback
    tone(BUZZER_PIN, 500, 500);

    // Pulse relay
    digitalWrite(CAR_LOCK_PIN, LOW);
    delay(150);
    digitalWrite(CAR_LOCK_PIN, HIGH);

    // Notify connected BLE client
    notifyLockStatus(locked);
}

bool isLocked() {
    return locked;
}

void updateLockLED() {
    unsigned long elapsed = millis() - prevTimeLockLED;
    if (locked) {
        if (elapsed >= 1000) {
            digitalWrite(LOCK_LED_PIN, HIGH);
            if (elapsed > 1100) {
                prevTimeLockLED = millis();
                digitalWrite(LOCK_LED_PIN, LOW);
            }
        }
    } else {
        digitalWrite(LOCK_LED_PIN, LOW);
    }
}
