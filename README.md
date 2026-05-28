# Wireless Car Lock and Environment Monitor

## Popescu Ciprian-Mihail, SRIC1

CarLock is a modern, end-to-end system designed to retrofit older vehicles with smart, smartphone-controlled features. It provides secure keyless entry via Bluetooth Low Energy (BLE), real-time cabin environment monitoring, and interactive displays.

---

## Repository Structure

The project is structured into two main components:

* **CarLockApp**: The Android companion application built entirely with modern Android development paradigms (Kotlin, Jetpack Compose, MVVM).
* **Wireless Car Lock**: The embedded C++ firmware for the ESP32 microcontroller, utilizing the Arduino framework on PlatformIO.

---

## System Architecture

The system operates via a secure Bluetooth Low Energy (BLE) connection between the user's smartphone and the ESP32 module installed in the vehicle. The overall architecture is designed for low latency, secure authentication, and minimal power consumption.

The ESP32 acts as a central hub, reading sensor data, driving displays, and toggling relays connected to the vehicle's central locking mechanism. The Android app acts as the user interface, subscribing to BLE notifications for real-time telemetry (temperature, humidity, lock status) and writing commands to BLE characteristics.

```mermaid
graph LR
    App[Android Companion App]
    BLE[Bluetooth Low Energy]
    ESP[ESP32 Microcontroller]
    Sensors[Environmental & Touch Sensors]
    Actuators[Relay, LCD, Audio/Visual]

    App <-->|Commands & Telemetry| BLE
    BLE <--> ESP
    Sensors -->|Data Input| ESP
    ESP -->|Control Signals| Actuators
```

---

## Hardware Component (ESP32)

The firmware is structured around a main polling and task loop that ensures non-blocking operations between BLE communication and hardware interactions.

The embedded system utilizes the NimBLE stack to minimize memory overhead while maximizing connection reliability. When a command is received over BLE, or a capacitive touch is registered internally, the system updates its internal state machine, fires the relay, and propagates status updates to the LCD and connected BLE clients simultaneously.

```mermaid
graph TD
    subgraph ESP32 Firmware
        BLE_Server[NimBLE Server]
        Main_Loop[Main Task Loop]

        subgraph Inputs
            DHT[DHT11 Sensor]
            TTP[TTP223 Touch]
        end

        subgraph Outputs
            Relay[Central Lock Relay]
            LCD[I2C LCD Display]
            Buzzer[Passive Buzzer]
            LED[Status LED]
        end

        DHT --> Main_Loop
        TTP --> Main_Loop

        Main_Loop <--> BLE_Server

        Main_Loop --> Relay
        Main_Loop --> LCD
        Main_Loop --> Buzzer
        Main_Loop --> LED
    end
```

### Key Technologies
* **PlatformIO**: Used for dependency management and build configuration.
* **NimBLE-Arduino**: A highly optimized, lightweight BLE stack. This replaces the standard ESP32 BLE library to reduce memory footprint and improve stability.
* **hd44780**: High-performance library for I2C LCD control.
* **DHT Sensor Library**: For reliable environment telemetry.

### Pinout and Wiring Diagram

| Component | ESP32 Pin | Function |
| :--- | :--- | :--- |
| **DHT11 Sensor** | `GPIO 14` | Cabin Temperature and Humidity reading |
| **TTP223 Sensor** | `GPIO 36` | Hidden capacitive touch for interior lock/unlock |
| **Relay Module (1-Ch)** | `GPIO 27` | Triggers the vehicle's Central Locking Actuator |
| **I2C LCD (SDA)** | `GPIO 21` | I2C Data line for LCD 1602 Display |
| **I2C LCD (SCL)** | `GPIO 22` | I2C Clock line for LCD 1602 Display |
| **Passive Buzzer** | `GPIO 12` | Auditory feedback (driven via 2N2222A NPN Transistor) |
| **Status LED (Red)** | `GPIO 13` | Visual arming/lock indicator |

*Note: It is recommended to use an external step-down converter or breadboard power supply to independently power the relay and buzzer to prevent brownouts on the ESP32 during actuation.*

---

## Software Component (Android App)

The Android companion application follows the official Android recommended architecture, utilizing a unidirectional data flow (UDF) pattern.

The UI layer observes state exposed by ViewModels, which in turn collect data from the Repository layer. The Repository aggregates data from local preferences (DataStore) and the remote ESP32 peripheral (BLE DataSource). This clean separation ensures that UI components remain decoupled from the underlying Bluetooth implementation details.

```mermaid
graph TD
    subgraph Android Application
        UI[Jetpack Compose UI]
        VM[ViewModel]
        Repo[CarLock Repository]

        subgraph Data Sources
            BLE_Source[BLE Data Source]
            Pref[Preferences DataStore]
        end

        UI <-->|State & Events| VM
        VM <-->|Coroutines / Flow| Repo
        Repo <--> BLE_Source
        Repo <--> Pref
    end
```

### Key Technologies
* **Jetpack Compose**: Declarative UI toolkit utilizing Material Design 3 guidelines for a premium, responsive interface.
* **MVVM Architecture**: Clean separation of concerns with ViewModel managing UI state.
* **Coroutines and Kotlin Flow**: Asynchronous programming and reactive state collection across the UI and Data layers.
* **Preferences DataStore**: Replaces SharedPreferences for modern, asynchronous persistence of user settings.
* **Navigation Compose**: Type-safe routing within the single-activity architecture.
* **AppCompatDelegate**: Enables persistent, dynamic Per-App Language Switching (English and Romanian) seamlessly at runtime without affecting system locales.

---

## Core Features

* **Secure Smartphone Keyless Entry**: Lock and unlock the car doors directly from the Compose-driven Android app. Uses BLE bonding and authentication to ensure only trusted devices can trigger the relay.
* **Environment Monitoring and Overheat Alerts**: Real-time cabin temperature and humidity tracking. The Android app runs background services to monitor the temperature and triggers an Android Notification if the cabin exceeds a user-configured safety threshold, which is vital for protecting pets or electronics.
* **Dynamic Parked Mode Display**: Push temporary contact information (Name, Phone Number) from the app to the vehicle's internal I2C LCD screen. Highly useful for leaving a contact number while double-parked. The app can also command the screen to hide or clear its contents.
* **Hidden Interior Touch Control**: Utilize the TTP223 capacitive touch sensor hidden behind interior trim panels to easily lock and unlock the car from the inside without needing the app.
* **Audio-Visual Feedback**: A red LED acts as an anti-theft deterrent and arming indicator, while the buzzer provides satisfying audible chirps on lock and unlock events.
* **Bilingual Support**: Fully localized in English and Romanian.

---

## Getting Started

### 1. Embedded System (ESP32 Firmware)

1. Download and install Visual Studio Code with the PlatformIO IDE extension.
2. Open the `Wireless Car Lock` folder in VS Code.
3. Connect your ESP32 board via USB.
4. PlatformIO will automatically resolve dependencies (`hd44780`, `DHT sensor library`, `NimBLE-Arduino`).
5. Click the Upload arrow in the PlatformIO taskbar to compile and flash the firmware.

### 2. Android Companion App

1. Download and install Android Studio.
2. Open the `CarLockApp` folder.
3. Allow Gradle to sync and download all dependencies (Compose BOM, Coroutines, Navigation, etc.).
4. Connect an Android device running Android 12 (API level 31) or newer.
5. Click Run to build and install the app.
6. *Permissions:* On first launch, the app will request `BLUETOOTH_CONNECT`, `BLUETOOTH_SCAN`, and `POST_NOTIFICATIONS` permissions.

---

## Usage Guide

1. **Power Delivery**: Turn on the ESP32 hardware system inside the car. The LED will indicate it is awaiting connection.
2. **Pairing**: Open the Car Lock App. On the Home screen, tap Connect to discover the CarLock BLE peripheral.
3. **Authentication**: The ESP32 utilizes a random 6-digit passkey displayed on the LCD for secure bonding. Enter this pin on your Android device when prompted.
4. **Control**: Once connected, the app will auto-sync telemetry data. Use the large interactive Lock/Unlock button to control the car doors.
5. **Settings**: Navigate to the Settings screen to adjust the overheat threshold, change the app theme (Light, Dark, or System), toggle the language (English or Romanian), or unpair the device.
6. **LCD Dashboard**: Navigate to the Display tab to enter your contact info and push it to the vehicle's LCD screen.
