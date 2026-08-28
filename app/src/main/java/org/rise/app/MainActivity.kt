package org.rise.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import org.rise.app.core.AppLanguage
import org.rise.app.core.ThemeMode
import org.rise.app.core.i18n.Strings
import org.rise.app.ui.i18n.LocalStrings
import org.rise.app.ui.navigation.RiseApp
import org.rise.app.ui.theme.RiseTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // Branded splash (androidx core-splashscreen). Must be installed before super.onCreate.
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as RiseApplication).container

        setContent {
            val themeMode by container.preferences.themeMode.collectAsState()
            val language by container.preferences.language.collectAsState()
            val dark = when (themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            // Keep the system bar icons legible against the resolved theme.
            val view = LocalView.current
            SideEffect {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !dark
                controller.isAppearanceLightNavigationBars = !dark
            }

            CompositionLocalProvider(LocalStrings provides Strings(language)) {
                RiseTheme(darkTheme = dark) {
                    Surface(Modifier.fillMaxSize()) {
                        RiseApp(container)
                    }
                }
            }
        }
    }
}
