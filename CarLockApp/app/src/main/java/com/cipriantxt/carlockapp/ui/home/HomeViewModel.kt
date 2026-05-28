package com.cipriantxt.carlockapp.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cipriantxt.carlockapp.data.ble.ConnectionState
import com.cipriantxt.carlockapp.data.ble.LockState
import com.cipriantxt.carlockapp.data.repository.CarLockRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class HomeViewModel(private val repository: CarLockRepository) : ViewModel() {

    val connectionState: StateFlow<ConnectionState> = repository.connectionState
    val lockState: StateFlow<LockState> = repository.lockState
    val temperature: StateFlow<Float?> = repository.temperature
    val humidity: StateFlow<Float?> = repository.humidity

    fun autoConnect() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.connectIfBonded()
        }
    }

    fun connect() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.scanAndConnect()
        }
    }

    fun toggleLock() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.toggleLock()
        }
    }

    fun disconnect() {
        viewModelScope.launch(Dispatchers.IO) {
            repository.disconnect()
        }
    }

    class Factory(private val repository: CarLockRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HomeViewModel(repository) as T
        }
    }
}
