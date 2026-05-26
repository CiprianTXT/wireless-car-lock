#pragma once
#include <Arduino.h>

void bleSetup();
bool isTrustedDeviceConnected();
void notifyLockStatus(bool locked);
void updateTemperature(float temp);
void updateHumidity(float humidity);
float getOverheatThreshold();
