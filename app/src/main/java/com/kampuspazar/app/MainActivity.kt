package com.kampuspazar.app

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.kampuspazar.app.ui.navigation.KampusPazarRoot
import com.kampuspazar.app.ui.theme.KampusPazarTheme
import com.kampuspazar.app.util.NotificationHelper
import com.kampuspazar.app.util.ThemeMode

class MainActivity : ComponentActivity() {
    private val requestNotifications = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        NotificationHelper.ensureChannel(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        val container = (application as KampusPazarApp).container
        val session = container.sessionManager
        val themePrefs = container.themePreferences
        setContent {
            val mode by themePrefs.mode.collectAsState()
            val dark = when (mode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            KampusPazarTheme(darkTheme = dark) {
                KampusPazarRoot(session)
            }
        }
    }
}
