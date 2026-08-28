package org.rise.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import org.rise.app.AppContainer

/**
 * Bridges Compose's viewModel() to the manual DI container: each screen constructs its ViewModel
 * with an explicit lambda, so there's no reflection and no Hilt — dependencies stay visible.
 */
@Composable
inline fun <reified VM : ViewModel> riseViewModel(
    key: String? = null,
    crossinline create: () -> VM,
): VM {
    val factory = remember(key) { viewModelFactory { initializer { create() } } }
    return viewModel(modelClass = VM::class, key = key, factory = factory)
}

/** Access the app container from within a composable. */
@Composable
fun rememberContainer(container: AppContainer): AppContainer = remember { container }
