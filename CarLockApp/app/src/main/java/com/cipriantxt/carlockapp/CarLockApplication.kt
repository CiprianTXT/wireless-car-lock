package com.cipriantxt.carlockapp

import android.app.Application
import com.cipriantxt.carlockapp.data.ble.BleDataSource
import com.cipriantxt.carlockapp.data.datastore.SettingsDataStore
import com.cipriantxt.carlockapp.data.repository.CarLockRepository
import com.cipriantxt.carlockapp.util.NotificationHelper

class CarLockApplication : Application() {

    lateinit var repository: CarLockRepository
        private set

    override fun onCreate() {
        super.onCreate()
        val bleDataSource = BleDataSource(this)
        val settingsDataStore = SettingsDataStore(this)
        val notificationHelper = NotificationHelper(this)
        repository = CarLockRepository(bleDataSource, settingsDataStore, notificationHelper)
    }
}
