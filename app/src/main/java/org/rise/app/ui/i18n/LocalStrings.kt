package org.rise.app.ui.i18n

import androidx.compose.runtime.staticCompositionLocalOf
import org.rise.app.core.AppLanguage
import org.rise.app.core.i18n.Strings

/** Provides the active [Strings] to the whole Compose tree; swapped when the user changes language. */
val LocalStrings = staticCompositionLocalOf { Strings(AppLanguage.SPANISH) }
