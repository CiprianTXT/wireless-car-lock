package com.cipriantxt.carlockapp.ui.display

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.cipriantxt.carlockapp.data.datastore.UserSettings
import com.cipriantxt.carlockapp.data.repository.CarLockRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DisplayViewModel(private val repository: CarLockRepository) : ViewModel() {

    val settings: StateFlow<UserSettings> = repository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSettings())

    fun saveContactInfo(name: String, number: String) {
        viewModelScope.launch(Dispatchers.IO) {
            if (name.isNotBlank() || number.isNotBlank()) {
                repository.setContactInfo(name, number)
            }
        }
    }

    fun switchDisplayVisibility(visible: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.setDisplayVisible(visible)
        }
    }

    class Factory(private val repository: CarLockRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return DisplayViewModel(repository) as T
        }
    }
}
