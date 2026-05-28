# Wireless Car Lock System

CarLock is a system for keyless entry, environment monitoring, and smart vehicle integration using an ESP32 and an Android companion app.

This project enables you to add modern features like smartphone-controlled central locking and remote environmental monitoring to older vehicles that lack these systems from the factory.

## Repository Structure

This repository is divided into two main components:

1.  **`CarLockApp/`** (Android Companion App)
    *   A modern Android application built using **Kotlin** and **Jetpack Compose**.
    *   Uses **Bluetooth Low Energy (BLE)** to communicate with the ESP32.
    *   Implements **MVVM** architecture, **Coroutines/Flow** for reactive state management, and **Preferences DataStore** for persisting settings.
    *   Features include locking/unlocking the car, syncing the lock state, displaying real-time cabin temperature/humidity, configuring an overheat alert threshold with background notifications, and sending contact information to the car's LCD display.
2.  **`Wireless Car Lock/`** (Embedded Hardware System)
    *   An ESP32-based embedded C++ project using the **Arduino framework** and built with **PlatformIO**.
    *   Uses **NimBLE** for an optimized, lightweight Bluetooth LE stack.
    *   Interfaces with the car's central locking module via a relay.
    *   Reads environmental data using a DHT11 sensor.
    *   Detects user interactions from inside the vehicle using a TTP223 capacitive touch sensor.
    *   Displays information on an I2C LCD screen.

## Features

*   **Smartphone Keyless Entry**: Lock and unlock the car doors directly from the Android app.
*   **Environment Monitoring**: Read the current temperature and humidity inside the vehicle's cabin.
*   **Overheat Alerts**: The Android app monitors the cabin temperature and triggers a notification if it exceeds a user-configured threshold, alerting you if the car gets dangerously hot (e.g., to protect pets or electronics).
*   **Dynamic LCD Display**: You can push your contact information (name and phone number) from the app to the car's internal LCD, useful for displaying your phone number when parked. The app can also toggle the display on or off.
*   **Capacitive Touch Integration**: Easily lock/unlock the car from the inside using a hidden capacitive touch sensor (TTP223).
*   **Visual & Audio Feedback**: An LED acts as an arming indicator, and a buzzer provides audible confirmation of lock/unlock events.

## Hardware Components

To build the embedded system, you will need:
*   **Microcontroller**: ESP32 Development Board (e.g., DOIT ESP32 DEVKIT V1)
*   **Bluetooth**: Integrated ESP32 BLE
*   **Environment Sensor**: DHT11 Temperature and Humidity Sensor (connected to GPIO 14)
*   **Touch Sensor**: TTP223 Capacitive Touch Module (connected to GPIO 36)
*   **Actuator**: 1-Channel Relay Module (connected to GPIO 27, interfaces with the central locking module)
*   **Display**: LCD 1602 with I2C Module (SDA: GPIO 21, SCL: GPIO 22)
*   **Feedback**:
    *   Passive Buzzer (connected to GPIO 12 via a 2N2222A NPN transistor for current amplification)
    *   Red LED (connected to GPIO 13)
*   **Power Supply**: Breadboard Power Supply Module (e.g., HW-131) to independently power the high-current components like the relay and the buzzer.

## Setup & Installation

### 1. Embedded System (ESP32)

1.  Download and install [Visual Studio Code](https://code.visualstudio.com/) and the [PlatformIO IDE extension](https://platformio.org/install/ide?install=vscode).
2.  Open the `Wireless Car Lock` folder in VS Code.
3.  Connect your ESP32 board to your computer via USB.
4.  PlatformIO should automatically download the required libraries (`hd44780`, `DHT sensor library`, `NimBLE-Arduino`).
5.  Click the **Upload** button (right arrow in the bottom taskbar) to compile and flash the firmware to your ESP32.

### 2. Android App

1.  Download and install [Android Studio](https://developer.android.com/studio).
2.  Open the `CarLockApp` folder in Android Studio.
3.  Let Gradle sync and download all necessary dependencies (including Jetpack Compose, Navigation, Coroutines, etc.).
4.  Connect an Android device running Android 12 (API level 31) or newer, or start an emulator.
5.  Click the **Run** button to install the app on your device.
6.  *Note: On the first run, the app will request the necessary "Nearby devices" (Bluetooth) and Notification permissions.*

## Usage

1.  Power up the ESP32 hardware system in your car.
2.  Open the **Car Lock App** on your smartphone.
3.  On the Home screen, tap **Connect** to discover and pair with the ESP32 via BLE.
4.  Once connected, the lock state and environmental sensors will automatically synchronize.
5.  Tap the large **Lock/Unlock** button to control the car doors.
6.  Navigate to the **Settings** tab to adjust the overheat threshold, change the app theme, or unpair the device.
7.  Navigate to the **Display** tab to enter your contact info and push it to the vehicle's LCD screen.