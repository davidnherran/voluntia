package org.rise.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import org.rise.app.AppContainer
import org.rise.app.ui.components.RiseCard
import org.rise.app.ui.components.RisePrimaryButton
import org.rise.app.ui.components.VSpace
import org.rise.app.ui.i18n.LocalStrings
import org.rise.app.ui.navigation.Routes

/** Acceptance gate shown before entering the seeker or volunteer flow. Read or just check + continue. */
@Composable
fun LegalGateScreen(nav: NavHostController, container: AppContainer, padding: PaddingValues, role: String) {
    val s = LocalStrings.current
    var checked by remember { mutableStateOf(false) }

    FormScaffold(
        title = s.legalTitle, onBack = { nav.popBackStack() }, outer = padding,
        footer = {
            RisePrimaryButton(
                s.acceptAndContinue,
                onClick = {
                    container.preferences.acceptTerms()
                    val home = if (role == Routes.ROLE_SEEKER) Routes.SEEKER_HOME else Routes.VOL_FEED
                    nav.navigate(home) {
                        popUpTo(Routes.WELCOME) { inclusive = false }
                    }
                },
                Modifier.fillMaxWidth(), enabled = checked,
            )
            if (!checked) {
                VSpace(6)
                Text(s.mustAccept, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error)
            }
        },
    ) {
        androidx.compose.foundation.Image(
            painter = androidx.compose.ui.res.painterResource(org.rise.app.R.drawable.hero_carpenter),
            contentDescription = null,
            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
            modifier = Modifier.fillMaxWidth().height(150.dp)
                .clip(androidx.compose.foundation.shape.RoundedCornerShape(20.dp)),
        )
        VSpace(14)
        Text(s.legalIntro, style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
        VSpace(14)
        LegalLinkRow(Icons.Filled.Description, s.readTerms) { nav.navigate(Routes.TERMS) }
        VSpace(10)
        LegalLinkRow(Icons.Filled.Shield, s.readPrivacy) { nav.navigate(Routes.PRIVACY) }
        VSpace(10)
        RiseCard(Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = checked, onCheckedChange = { checked = it })
                Spacer(Modifier.width(4.dp))
                Text(s.acceptCheckbox, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun LegalLinkRow(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surface, shape = MaterialTheme.shapes.large,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        onClick = onClick, modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.secondary)
            Spacer(Modifier.width(12.dp))
            Text(label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun TermsScreen(nav: NavHostController, container: AppContainer, padding: PaddingValues) {
    val s = LocalStrings.current
    LegalTextScreen(s.termsTitle, s.termsBody, padding) { nav.popBackStack() }
}

@Composable
fun PrivacyScreen(nav: NavHostController, container: AppContainer, padding: PaddingValues) {
    val s = LocalStrings.current
    LegalTextScreen(s.privacyTitle, s.privacyBody, padding) { nav.popBackStack() }
}

@Composable
private fun LegalTextScreen(title: String, body: String, outer: PaddingValues, onBack: () -> Unit) {
    // Respect the status-bar inset so the header isn't pinned under the clock, and give the body
    // a comfortable reading measure with a bottom inset.
    Column(Modifier.fillMaxSize().padding(top = outer.calculateTopPadding() + 4.dp)) {
        RiseHeader(title, onBack = onBack)
        VSpace(4)
        Column(
            Modifier.fillMaxWidth().weight(1f).verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, top = 12.dp,
                    bottom = outer.calculateBottomPadding() + 32.dp),
        ) {
            Text(
                body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 22.sp,
            )
        }
    }
}
