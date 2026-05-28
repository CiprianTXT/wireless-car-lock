package com.cipriantxt.carlockapp.ui.settings

import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cipriantxt.carlockapp.data.ble.ConnectionState
import com.cipriantxt.carlockapp.data.datastore.UserSettings
import com.cipriantxt.carlockapp.data.repository.CarLockRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(private val repository: CarLockRepository) : ViewModel() {

    val connectionState: StateFlow<ConnectionState> = repository.connectionState

    val settings: StateFlow<UserSettings> = repository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSettings())

    fun setThreshold(tempC: Float) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.setOverheatThreshold(tempC)
        }
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateDarkMode(enabled)
        }
    }

    fun setLanguage(lang: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.updateLanguage(lang)
        }
        val localeList = LocaleListCompat.forLanguageTags(lang)
        AppCompatDelegate.setApplicationLocales(localeList)
    }

    fun unpairDevice() {
        repository.unpairDevice()
    }

    class Factory(private val repository: CarLockRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SettingsViewModel(repository) as T
        }
    }
}
