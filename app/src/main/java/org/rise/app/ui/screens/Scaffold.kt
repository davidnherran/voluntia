package org.rise.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** Consistent screen header: optional back button, title, optional subtitle and trailing slot. */
@Composable
fun RiseHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Column(modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceVariant) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                }
                Spacer(Modifier.width(8.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.headlineSmall)
                subtitle?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            trailing?.invoke()
        }
    }
}

/**
 * Form screen layout: header on top, fields scroll in the middle, and the primary action(s) are
 * pinned to the BOTTOM of the screen (thumb-friendly, uncramped) instead of crammed under the form.
 */
@Composable
fun FormScaffold(
    title: String,
    outer: PaddingValues,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    footer: @Composable ColumnScope.() -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    val focusManager = LocalFocusManager.current
    Column(
        Modifier.fillMaxSize()
            // Tap anywhere outside a field to dismiss the keyboard so the bottom action is reachable.
            .pointerInput(Unit) { detectTapGestures(onTap = { focusManager.clearFocus() }) }
            // Keep the footer action above the on-screen keyboard when it's open.
            .imePadding()
            .padding(top = outer.calculateTopPadding() + 4.dp),
    ) {
        RiseHeader(title, subtitle = subtitle, onBack = onBack)
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) { content() }
        Column(
            Modifier.fillMaxWidth()
                .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = outer.calculateBottomPadding() + 16.dp),
        ) { footer() }
    }
}

/** Padding that respects the scaffold/system-bar insets plus a comfortable screen margin. */
@Composable
fun contentPadding(outer: PaddingValues): PaddingValues = PaddingValues(
    start = 12.dp, end = 12.dp,
    top = outer.calculateTopPadding() + 8.dp,
    bottom = outer.calculateBottomPadding() + 24.dp,
)
