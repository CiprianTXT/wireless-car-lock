package com.cipriantxt.carlockapp

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.cipriantxt.carlockapp.data.ble.BleDataSource
import com.cipriantxt.carlockapp.data.datastore.SettingsDataStore
import com.cipriantxt.carlockapp.data.repository.CarLockRepository
import com.cipriantxt.carlockapp.util.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class CarLockApplication : Application() {

    lateinit var repository: CarLockRepository
        private set

    override fun onCreate() {
        super.onCreate()
        val bleDataSource = BleDataSource(this)
        val settingsDataStore = SettingsDataStore(this)
        val notificationHelper = NotificationHelper(this)
        repository = CarLockRepository(bleDataSource, settingsDataStore, notificationHelper)

        CoroutineScope(Dispatchers.Main).launch {
            val lang = settingsDataStore.settings.first().language
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(lang))
        }
    }
}
