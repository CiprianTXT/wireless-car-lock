#include "ble_service.h"
#include "pins.h"
#include "car_lock.h"
#include "display_manager.h"

extern void serialLog(const char* format, ...);

#include <NimBLEDevice.h>

// Device name defined in header for consistency across codebase
#define DEVICE_NAME              "CarLock"

// Custom UUIDs for Car Lock Service
#define CAR_LOCK_SERVICE_UUID    "e7e5e7a0-7a8e-4e9b-a980-20e5e5a3b2c0"
#define COMMAND_CHAR_UUID        "e7e5e7a1-7a8e-4e9b-a980-20e5e5a3b2c0"
#define LOCK_STATUS_CHAR_UUID    "e7e5e7a2-7a8e-4e9b-a980-20e5e5a3b2c0"
#define THRESHOLD_CHAR_UUID      "e7e5e7a3-7a8e-4e9b-a980-20e5e5a3b2c0"

// Standard BLE SIG UUIDs
#define ENV_SENSING_SERVICE_UUID "181A"
#define TEMPERATURE_CHAR_UUID    "2A6E"
#define HUMIDITY_CHAR_UUID       "2A6F"

// Module state
static bool trustedDeviceConnected = false;
static float overheatThreshold     = 50.0f;

// BLE object pointers
static NimBLEServer*         pServer          = nullptr;
static NimBLECharacteristic* pLockStatusChar  = nullptr;
static NimBLECharacteristic* pThresholdChar   = nullptr;
static NimBLECharacteristic* pTemperatureChar = nullptr;
static NimBLECharacteristic* pHumidityChar    = nullptr;

// Forward declaration
static void handleCommand(const String& command);

// Server callbacks
class ServerCallbacks : public NimBLEServerCallbacks {

    void onConnect(NimBLEServer* server, NimBLEConnInfo& connInfo) override {
        serialLog("[BLE] Device connected\n");
    }

    void onDisconnect(NimBLEServer* server, NimBLEConnInfo& connInfo, int reason) override {
        serialLog("[BLE] Device disconnected\n");
        trustedDeviceConnected = false;
        NimBLEDevice::startAdvertising();
    }

    uint32_t onPassKeyDisplay() override {
        // Single device policy (remove previous bonds)
        NimBLEDevice::deleteAllBonds();

        uint32_t passkey = esp_random() % 900000 + 100000;
        showPairingPIN(passkey);
        serialLog("[BLE] Pairing PIN: %06u\n", passkey);
        return passkey;
    }

    void onAuthenticationComplete(NimBLEConnInfo& connInfo) override {
        if (connInfo.isBonded()) {
            trustedDeviceConnected = true;
            showPairingResult(true);
            serialLog("[BLE] Authentication successful (bonded)\n");
            notifyLockStatus(isLocked());
        } else {
            trustedDeviceConnected = false;
            showPairingResult(false);
            serialLog("[BLE] Authentication failed\n");
            pServer->disconnect(connInfo.getConnHandle());
        }
    }
};

// Command characteristic callback
class CommandCallbacks : public NimBLECharacteristicCallbacks {

    void onWrite(NimBLECharacteristic* pCharacteristic, NimBLEConnInfo& connInfo) override {
        String command = String(pCharacteristic->getValue().c_str());
        command.trim();
        serialLog("[BLE] Command: %s\n", command.c_str());
        handleCommand(command);
    }
};

// Threshold characteristic callback
class ThresholdCallbacks : public NimBLECharacteristicCallbacks {

    void onWrite(NimBLECharacteristic* pCharacteristic, NimBLEConnInfo& connInfo) override {
        NimBLEAttValue val = pCharacteristic->getValue();
        if (val.length() >= 2) {
            const uint8_t* data = val.data();
            int16_t raw = (int16_t)(data[0] | (data[1] << 8));
            overheatThreshold = raw / 100.0f;
            serialLog("[BLE] Overheat threshold = %.1f C\n", overheatThreshold);
        }
    }
};

// Command handler
static void handleCommand(const String& command) {
    if (command.equals("sync")) {
        notifyLockStatus(isLocked());
    }
    else if (command.equals("lock")) {
        toggleLock();
    }
    else if (command.startsWith("hideInfo:")) {
        int colonPos = command.indexOf(':');
        bool hide = command.substring(colonPos + 1).equals("1");
        if (hide) {
            hideDisplay();
        } else {
            showDisplay();
        }
    }
    else if (command.startsWith("setInfo:")) {
        int colonPos = command.indexOf(':');
        int commaPos = command.indexOf(',');
        if (commaPos > colonPos) {
            String name   = command.substring(colonPos + 1, commaPos);
            String number = command.substring(commaPos + 1);
            setContactInfo(name, number);
        }
    }
}

// Public API setup
void bleSetup() {
    NimBLEDevice::init(DEVICE_NAME);
    NimBLEDevice::setSecurityAuth(true, true, true);
    NimBLEDevice::setSecurityIOCap(BLE_HS_IO_DISPLAY_ONLY);

    pServer = NimBLEDevice::createServer();
    pServer->setCallbacks(new ServerCallbacks());

    NimBLEService* pLockService = pServer->createService(CAR_LOCK_SERVICE_UUID);

    // Command characteristic setup
    NimBLECharacteristic* pCommandChar = pLockService->createCharacteristic(
        COMMAND_CHAR_UUID,
        NIMBLE_PROPERTY::WRITE | NIMBLE_PROPERTY::WRITE_ENC
    );
    pCommandChar->setCallbacks(new CommandCallbacks());

    // Lock status characteristic setup
    pLockStatusChar = pLockService->createCharacteristic(
        LOCK_STATUS_CHAR_UUID,
        NIMBLE_PROPERTY::READ | NIMBLE_PROPERTY::NOTIFY | NIMBLE_PROPERTY::READ_ENC
    );
    pLockStatusChar->setValue("unlocked");

    // Threshold characteristic setup
    pThresholdChar = pLockService->createCharacteristic(
        THRESHOLD_CHAR_UUID,
        NIMBLE_PROPERTY::READ | NIMBLE_PROPERTY::WRITE |
        NIMBLE_PROPERTY::READ_ENC | NIMBLE_PROPERTY::WRITE_ENC
    );
    pThresholdChar->setCallbacks(new ThresholdCallbacks());
    int16_t defaultThreshold = (int16_t)(overheatThreshold * 100);
    pThresholdChar->setValue(defaultThreshold);


    // Environmental Sensing service setup
    NimBLEService* pEnvService = pServer->createService(ENV_SENSING_SERVICE_UUID);

    // Temperature characteristic setup
    pTemperatureChar = pEnvService->createCharacteristic(
        TEMPERATURE_CHAR_UUID,
        NIMBLE_PROPERTY::READ | NIMBLE_PROPERTY::NOTIFY
    );
    int16_t initTemp = 0;
    pTemperatureChar->setValue(initTemp);

    // Humidity characteristic setup
    pHumidityChar = pEnvService->createCharacteristic(
        HUMIDITY_CHAR_UUID,
        NIMBLE_PROPERTY::READ | NIMBLE_PROPERTY::NOTIFY
    );
    uint16_t initHum = 0;
    pHumidityChar->setValue(initHum);


    // Advertising setup
    NimBLEAdvertising* pAdvertising = NimBLEDevice::getAdvertising();
    pAdvertising->setName(DEVICE_NAME);
    pAdvertising->addServiceUUID(CAR_LOCK_SERVICE_UUID);
    pAdvertising->addServiceUUID(ENV_SENSING_SERVICE_UUID);
    pAdvertising->enableScanResponse(true);
    pAdvertising->start();

    serialLog("[BLE] Advertising started\n");
}

bool isTrustedDeviceConnected() {
    return trustedDeviceConnected;
}

void notifyLockStatus(bool locked) {
    if (pLockStatusChar == nullptr) return;
    const char* status = locked ? "locked" : "unlocked";
    pLockStatusChar->setValue(status);
    pLockStatusChar->notify();
    serialLog("[BLE] Lock status: %s\n", status);
}

void updateTemperature(float temp) {
    if (pTemperatureChar == nullptr) return;
    int16_t raw = (int16_t)(temp * 100);
    pTemperatureChar->setValue(raw);
    pTemperatureChar->notify();
    if (temp > overheatThreshold) {
        serialLog("[BLE] OVERHEAT! %.1f C > %.1f C threshold\n", temp, overheatThreshold);
    }
}

void updateHumidity(float humidity) {
    if (pHumidityChar == nullptr) return;
    uint16_t raw = (uint16_t)(humidity * 100);
    pHumidityChar->setValue(raw);
    pHumidityChar->notify();
}

float getOverheatThreshold() {
    return overheatThreshold;
}
