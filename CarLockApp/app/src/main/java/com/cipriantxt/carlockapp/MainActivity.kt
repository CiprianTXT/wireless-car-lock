package com.cipriantxt.carlockapp

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.cipriantxt.carlockapp.data.datastore.UserSettings
import com.cipriantxt.carlockapp.ui.navigation.AppNavigation
import com.cipriantxt.carlockapp.ui.theme.CarLockTheme

class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as CarLockApplication

        setContent {
            val settings by app.repository.settings.collectAsState(initial = UserSettings())
            val isSystemDark = isSystemInDarkTheme()

            CarLockTheme(darkTheme = settings.darkMode ?: isSystemDark) {
                AppNavigation(app)
            }
        }
    }
}
