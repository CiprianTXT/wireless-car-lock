#include "display_manager.h"
#include "pins.h"

#include <Wire.h>
#include <hd44780.h>
#include <hd44780ioClass/hd44780_I2Cexp.h>

static hd44780_I2Cexp display;

static String contactName;
static String contactNumber;
static bool displayHidden = false;

void displaySetup() {
    Wire.begin(DISPLAY_SDA_PIN, DISPLAY_SCL_PIN);
    display.begin(16, 2);
    display.backlight();
    display.clear();
    display.setCursor(0, 0);
    display.print("CarLock Ready");
}

void showPairingPIN(uint32_t pin) {
    display.clear();
    display.setCursor(0, 0);
    display.print("Pairing PIN:");
    display.setCursor(0, 1);
    char pinStr[7];
    snprintf(pinStr, sizeof(pinStr), "%06u", pin);
    display.print(pinStr);
}

void showPairingResult(bool success) {
    display.clear();
    display.setCursor(0, 0);
    if (success) {
        display.print("Paired");
    } else {
        display.print("Pairing failed");
    }
}

void setContactInfo(const String& name, const String& number) {
    if (!name.equals("*")) {
        contactName = name;
    }
    if (!number.equals("*")) {
        contactNumber = number;
    }
    if (!displayHidden) {
        refreshContactDisplay();
    }
}

void refreshContactDisplay() {
    display.clear();
    display.setCursor(0, 0);
    display.print(contactName);
    display.setCursor(0, 1);
    display.print(contactNumber);
}

void hideDisplay() {
    displayHidden = true;
    display.noBacklight();
    display.clear();
}

void showDisplay() {
    displayHidden = false;
    display.backlight();
    refreshContactDisplay();
}
