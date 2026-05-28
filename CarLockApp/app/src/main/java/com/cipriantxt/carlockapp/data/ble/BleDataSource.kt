package com.cipriantxt.carlockapp.data.ble

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattConnectionSettings
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.UUID
import kotlin.coroutines.resume

private const val TAG = "BleDataSource"
private const val DEVICE_NAME = "CarLock"
private const val SCAN_TIMEOUT_MS = 10_000L
private const val CONNECT_TIMEOUT_MS = 15_000L

private val CAR_LOCK_SERVICE = UUID.fromString("e7e5e7a0-7a8e-4e9b-a980-20e5e5a3b2c0")
private val COMMAND_CHAR = UUID.fromString("e7e5e7a1-7a8e-4e9b-a980-20e5e5a3b2c0")
private val LOCK_STATUS_CHAR = UUID.fromString("e7e5e7a2-7a8e-4e9b-a980-20e5e5a3b2c0")
private val THRESHOLD_CHAR = UUID.fromString("e7e5e7a3-7a8e-4e9b-a980-20e5e5a3b2c0")

private val ENV_SENSING_SERVICE = UUID.fromString("0000181a-0000-1000-8000-00805f9b34fb")
private val TEMPERATURE_CHAR = UUID.fromString("00002a6e-0000-1000-8000-00805f9b34fb")
private val HUMIDITY_CHAR = UUID.fromString("00002a6f-0000-1000-8000-00805f9b34fb")

private val CCCD = UUID.fromString("00002902-0000-1000-8000-00805f9b34fb")

class BleDataSource(private val context: Context) {

    private val scope = CoroutineScope(Dispatchers.IO)
    private val bluetoothManager = context.getSystemService(BluetoothManager::class.java)
    private val bluetoothAdapter: BluetoothAdapter? = bluetoothManager?.adapter

    private val  bleExecutor = Dispatchers.IO.asExecutor()
    private var gatt: BluetoothGatt? = null
    private var commandChar: BluetoothGattCharacteristic? = null
    private var thresholdChar: BluetoothGattCharacteristic? = null

    private val _connectionState = MutableStateFlow(ConnectionState.DISCONNECTED)
    val connectionState: StateFlow<ConnectionState> = _connectionState.asStateFlow()

    private val _lockState = MutableStateFlow(LockState.UNKNOWN)
    val lockState: StateFlow<LockState> = _lockState.asStateFlow()

    private val _temperature = MutableStateFlow<Float?>(null)
    val temperature: StateFlow<Float?> = _temperature.asStateFlow()

    private val _humidity = MutableStateFlow<Float?>(null)
    val humidity: StateFlow<Float?> = _humidity.asStateFlow()

    private fun hasBlePermissions(): Boolean {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) ==
            PackageManager.PERMISSION_GRANTED &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_SCAN) ==
            PackageManager.PERMISSION_GRANTED
    }

    @Suppress("MissingPermission")
    private val gattCallback = object : BluetoothGattCallback() {

        override fun onConnectionStateChange(g: BluetoothGatt, status: Int, newState: Int) {
            when (newState) {
                BluetoothProfile.STATE_CONNECTED -> {
                    Log.d(TAG, "Connected, discovering services")
                    _connectionState.value = ConnectionState.CONNECTING
                    g.discoverServices()
                }
                BluetoothProfile.STATE_DISCONNECTED -> {
                    Log.d(TAG, "Disconnected")
                    cleanup()
                }
            }
        }

        override fun onServicesDiscovered(g: BluetoothGatt, status: Int) {
            if (status != BluetoothGatt.GATT_SUCCESS) {
                Log.e(TAG, "Service discovery failed: $status")
                cleanup()
                return
            }

            val lockService = g.getService(CAR_LOCK_SERVICE)
            val envService = g.getService(ENV_SENSING_SERVICE)
            if (lockService == null || envService == null) {
                Log.e(TAG, "Required services not found")
                cleanup()
                return
            }

            commandChar = lockService.getCharacteristic(COMMAND_CHAR)
            thresholdChar = lockService.getCharacteristic(THRESHOLD_CHAR)
            val lockStatusChar = lockService.getCharacteristic(LOCK_STATUS_CHAR)
            val tempChar = envService.getCharacteristic(TEMPERATURE_CHAR)
            val humChar = envService.getCharacteristic(HUMIDITY_CHAR)

            _connectionState.value = if (g.device.bondState == BluetoothDevice.BOND_BONDED)
                ConnectionState.BONDED else ConnectionState.CONNECTED

            scope.launch {
                enableNotifications(g, lockStatusChar)
                delay(200)
                enableNotifications(g, tempChar)
                delay(200)
                enableNotifications(g, humChar)
            }
        }

        override fun onCharacteristicChanged(
            g: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray
        ) {
            when (characteristic.uuid) {
                LOCK_STATUS_CHAR -> {
                    val status = String(value)
                    _lockState.value = when (status) {
                        "locked" -> LockState.LOCKED
                        "unlocked" -> LockState.UNLOCKED
                        else -> LockState.UNKNOWN
                    }
                }
                TEMPERATURE_CHAR -> {
                    if (value.size >= 2) {
                        val raw = ByteBuffer.wrap(value).order(ByteOrder.LITTLE_ENDIAN).short
                        _temperature.value = raw / 100f
                    }
                }
                HUMIDITY_CHAR -> {
                    if (value.size >= 2) {
                        val raw = ByteBuffer.wrap(value).order(ByteOrder.LITTLE_ENDIAN).short
                        _humidity.value = raw / 100f
                    }
                }
            }
        }

        override fun onDescriptorWrite(
            g: BluetoothGatt,
            descriptor: BluetoothGattDescriptor,
            status: Int
        ) {
            if (status != BluetoothGatt.GATT_SUCCESS) {
                Log.e(TAG, "Failed to write CCCD for ${descriptor.characteristic.uuid}")
            }
        }
    }

    @Suppress("MissingPermission")
    suspend fun connectIfBonded(): Boolean {
        if (!hasBlePermissions()) return false
        val bonded = bluetoothAdapter?.bondedDevices?.find { it.name == DEVICE_NAME }
        if (bonded != null) {
            return connectToDevice(bonded)
        }
        return false
    }

    @Suppress("MissingPermission")
    suspend fun scanAndConnect(): Boolean {
        if (!hasBlePermissions()) return false
        val scanner = bluetoothAdapter?.bluetoothLeScanner ?: return false
        _connectionState.value = ConnectionState.SCANNING

        val device = withTimeoutOrNull(SCAN_TIMEOUT_MS) {
            suspendCancellableCoroutine { cont ->
                val callback = object : ScanCallback() {
                    override fun onScanResult(callbackType: Int, result: ScanResult) {
                        scanner.stopScan(this)
                        cont.resume(result.device)
                    }
                    override fun onScanFailed(errorCode: Int) {
                        Log.e(TAG, "Scan failed: $errorCode")
                        cont.resume(null)
                    }
                }

                val filter = ScanFilter.Builder().setDeviceName(DEVICE_NAME).build()
                val settings = ScanSettings.Builder()
                    .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
                    .build()
                scanner.startScan(listOf(filter), settings, callback)

                cont.invokeOnCancellation { scanner.stopScan(callback) }
            }
        }

        if (device == null) {
            _connectionState.value = ConnectionState.DISCONNECTED
            return false
        }

        return connectToDevice(device)
    }

    @Suppress("MissingPermission")
    private suspend fun connectToDevice(device: BluetoothDevice): Boolean {
        _connectionState.value = ConnectionState.CONNECTING

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.CINNAMON_BUN) {
            val settings = BluetoothGattConnectionSettings.Builder()
                .setAutoConnectEnabled(false)
                .setTransport(BluetoothDevice.TRANSPORT_LE)
                .build()
            gatt = device.connectGatt(settings , bleExecutor, gattCallback)
        } else {
            @Suppress("DEPRECATION")
            gatt = device.connectGatt(context, false, gattCallback, BluetoothDevice.TRANSPORT_LE)
        }

        val connected = withTimeoutOrNull(CONNECT_TIMEOUT_MS) {
            while (_connectionState.value == ConnectionState.CONNECTING ||
                   _connectionState.value == ConnectionState.SCANNING) {
                delay(100)
            }
            _connectionState.value != ConnectionState.DISCONNECTED
        }

        if (connected != true) {
            cleanup()
            return false
        }
        return true
    }

    @Suppress("MissingPermission")
    fun sendCommand(command: String) {
        if (!hasBlePermissions()) return
        val char = commandChar ?: return
        val g = gatt ?: return
        val data = command.toByteArray()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            g.writeCharacteristic(char, data, BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT)
        } else {
            @Suppress("DEPRECATION")
            char.value = data
            @Suppress("DEPRECATION")
            g.writeCharacteristic(char)
        }
    }

    @Suppress("MissingPermission")
    fun setThreshold(tempC: Float) {
        if (!hasBlePermissions()) return
        val char = thresholdChar ?: return
        val g = gatt ?: return
        val raw = (tempC * 100).toInt().toShort()
        val bytes = ByteBuffer.allocate(2).order(ByteOrder.LITTLE_ENDIAN).putShort(raw).array()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            g.writeCharacteristic(char, bytes, BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT)
        } else {
            @Suppress("DEPRECATION")
            char.value = bytes
            @Suppress("DEPRECATION")
            g.writeCharacteristic(char)
        }
    }

    @Suppress("MissingPermission")
    fun unpairDevice() {
        if (!hasBlePermissions()) return
        val device = gatt?.device ?: return
        gatt?.disconnect()
        try {
            device.javaClass.getMethod("removeBond").invoke(device)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to remove bond", e)
        }
        cleanup()
    }

    @Suppress("MissingPermission")
    fun disconnect() {
        gatt?.disconnect()
        cleanup()
    }

    @Suppress("MissingPermission")
    private fun cleanup() {
        gatt?.close()
        gatt = null
        commandChar = null
        thresholdChar = null
        _connectionState.value = ConnectionState.DISCONNECTED
        _lockState.value = LockState.UNKNOWN
        _temperature.value = null
        _humidity.value = null
    }

    @Suppress("MissingPermission")
    private fun enableNotifications(g: BluetoothGatt, char: BluetoothGattCharacteristic?) {
        if (char == null) return
        g.setCharacteristicNotification(char, true)
        val descriptor = char.getDescriptor(CCCD) ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            g.writeDescriptor(descriptor, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)
        } else {
            @Suppress("DEPRECATION")
            descriptor.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
            @Suppress("DEPRECATION")
            g.writeDescriptor(descriptor)
        }
    }
}
