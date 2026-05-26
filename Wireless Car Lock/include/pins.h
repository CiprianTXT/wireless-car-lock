#pragma once
#include <Arduino.h>

// Inputs
#define TTP223_PIN       GPIO_NUM_36  // input-only
#define DHT11_PIN        GPIO_NUM_14  // bidirectional

// Outputs
#define BUZZER_PIN       GPIO_NUM_12
#define LOCK_LED_PIN     GPIO_NUM_13
#define CAR_LOCK_PIN     GPIO_NUM_27

// Display
#define DISPLAY_SDA_PIN  GPIO_NUM_21
#define DISPLAY_SCL_PIN  GPIO_NUM_22
