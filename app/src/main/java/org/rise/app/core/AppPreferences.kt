package org.rise.app.core

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

/** How the app resolves light vs dark. */
enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** Supported UI languages. VOLUNTIA ships in Spanish and English only. */
enum class AppLanguage(val tag: String) { SPANISH("es"), ENGLISH("en") }

/**
 * Lightweight, reactive user preferences (SharedPreferences under the hood). Exposed as StateFlows
 * so Compose recomposes when theme/language/legal-acceptance change — no restart needed.
 *
 * Language default follows the device locale (the "país de descarga" rule): English devices get
 * English, everything else gets Spanish. The user can override it in Settings.
 */
class AppPreferences(context: Context) {

    private val prefs = context.applicationContext.getSharedPreferences("voluntia_prefs", Context.MODE_PRIVATE)

    private val _themeMode = MutableStateFlow(readThemeMode())
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    private val _language = MutableStateFlow(readLanguage())
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    private val _termsAccepted = MutableStateFlow(prefs.getBoolean(KEY_TERMS, false))
    val termsAccepted: StateFlow<Boolean> = _termsAccepted.asStateFlow()

    private val _onboardingSeen = MutableStateFlow(prefs.getBoolean(KEY_ONBOARDING, false))
    val onboardingSeen: StateFlow<Boolean> = _onboardingSeen.asStateFlow()

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME, mode.name).apply()
        _themeMode.value = mode
    }

    fun setLanguage(language: AppLanguage) {
        prefs.edit().putString(KEY_LANG, language.tag).apply()
        _language.value = language
    }

    fun acceptTerms() {
        prefs.edit().putBoolean(KEY_TERMS, true).apply()
        _termsAccepted.value = true
    }

    fun markOnboardingSeen() {
        prefs.edit().putBoolean(KEY_ONBOARDING, true).apply()
        _onboardingSeen.value = true
    }

    // Defaults to LIGHT (not the system setting) until the user changes it in Settings.
    private fun readThemeMode(): ThemeMode =
        prefs.getString(KEY_THEME, null)?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.LIGHT

    private fun readLanguage(): AppLanguage {
        prefs.getString(KEY_LANG, null)?.let { tag ->
            return if (tag == AppLanguage.ENGLISH.tag) AppLanguage.ENGLISH else AppLanguage.SPANISH
        }
        // No explicit choice yet → follow the device/country default.
        val device = Locale.getDefault().language.lowercase()
        return if (device == "en") AppLanguage.ENGLISH else AppLanguage.SPANISH
    }

    companion object {
        private const val KEY_THEME = "theme_mode"
        private const val KEY_LANG = "language"
        private const val KEY_TERMS = "terms_accepted"
        private const val KEY_ONBOARDING = "onboarding_seen"
    }
}
