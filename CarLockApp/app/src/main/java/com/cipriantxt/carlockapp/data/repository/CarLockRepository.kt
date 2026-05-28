package com.cipriantxt.carlockapp.data.repository

import com.cipriantxt.carlockapp.data.ble.BleDataSource
import com.cipriantxt.carlockapp.data.ble.ConnectionState
import com.cipriantxt.carlockapp.data.ble.LockState
import com.cipriantxt.carlockapp.data.datastore.SettingsDataStore
import com.cipriantxt.carlockapp.data.datastore.UserSettings
import com.cipriantxt.carlockapp.util.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

class CarLockRepository(
    private val bleDataSource: BleDataSource,
    private val settingsDataStore: SettingsDataStore,
    private val notificationHelper: NotificationHelper
) {
    val connectionState: StateFlow<ConnectionState> = bleDataSource.connectionState
    val lockState: StateFlow<LockState> = bleDataSource.lockState
    val temperature: StateFlow<Float?> = bleDataSource.temperature
    val humidity: StateFlow<Float?> = bleDataSource.humidity
    val settings: Flow<UserSettings> = settingsDataStore.settings

    private var overheatNotified = false

    init {
        CoroutineScope(Dispatchers.Default).launch {
            combine(temperature, settingsDataStore.settings) { temp, settings ->
                temp to settings.overheatThreshold
            }.collect { (temp, threshold) ->
                if (temp != null && temp >= threshold && !overheatNotified) {
                    overheatNotified = true
                    notificationHelper.showOverheatAlert(temp, threshold)
                } else if (temp != null && temp < threshold) {
                    overheatNotified = false
                }
            }
        }
    }

    suspend fun connectIfBonded(): Boolean = bleDataSource.connectIfBonded()

    suspend fun scanAndConnect(): Boolean = bleDataSource.scanAndConnect()

    fun disconnect() = bleDataSource.disconnect()

    suspend fun toggleLock() = bleDataSource.sendCommand("lock")

    suspend fun syncLockState() = bleDataSource.sendCommand("sync")

    suspend fun setContactInfo(name: String, number: String) {
        bleDataSource.sendCommand("setInfo:${name.ifBlank { "*" }},${number.ifBlank { "*" }}")
        settingsDataStore.updateContact(name, number)
    }

    suspend fun setDisplayVisible(visible: Boolean) {
        bleDataSource.sendCommand(if (visible) "hideInfo:0" else "hideInfo:1")
        settingsDataStore.updateDisplayVisible(visible)
    }

    suspend fun setOverheatThreshold(tempC: Float) {
        bleDataSource.setThreshold(tempC)
        settingsDataStore.updateThreshold(tempC)
        overheatNotified = false
    }

    suspend fun updateDarkMode(enabled: Boolean) = settingsDataStore.updateDarkMode(enabled)

    suspend fun updateLanguage(lang: String) = settingsDataStore.updateLanguage(lang)

    fun unpairDevice() = bleDataSource.unpairDevice()
}
