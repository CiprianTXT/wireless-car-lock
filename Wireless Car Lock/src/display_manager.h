#pragma once
#include <Arduino.h>

void displaySetup();
void showPairingPIN(uint32_t pin);
void showPairingResult(bool success);
void setContactInfo(const String& name, const String& number);
void refreshContactDisplay();
void hideDisplay();
void showDisplay();
