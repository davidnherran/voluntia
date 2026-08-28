package org.rise.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import org.rise.app.AppContainer
import org.rise.app.R
import org.rise.app.ui.components.VSpace
import org.rise.app.ui.i18n.LocalStrings
import org.rise.app.ui.navigation.Routes

@Composable
fun WelcomeScreen(nav: NavHostController, container: AppContainer, padding: PaddingValues) {
    val s = LocalStrings.current
    val termsAccepted by container.preferences.termsAccepted.collectAsState()

    // Gate: sign in (identity) → accept terms (consent) → role home.
    fun enter(role: String, home: String) {
        when {
            !container.authRepository.isSignedIn -> nav.navigate(Routes.auth(role))
            !termsAccepted -> nav.navigate(Routes.legal(role))
            else -> nav.navigate(home)
        }
    }

    // Airbnb-style: a full-bleed reconstruction photo with the VOLUNTIA logo over it, and a white
    // rounded card that overlaps up from the bottom holding the role choices.
    BoxWithConstraints(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        val screenH = maxHeight
        val imageH = screenH * 0.58f
        val cardH = screenH * 0.66f
        val topBandH = screenH - cardH

        Image(
            painter = painterResource(R.drawable.hero_rebuild),
            contentDescription = null,
            modifier = Modifier.fillMaxWidth().height(imageH).align(Alignment.TopCenter),
            contentScale = ContentScale.Crop,
        )
        // Scrim so the logo and wordmark stay legible over the photo (darker toward the logo/text).
        Box(
            Modifier.fillMaxWidth().height(imageH).align(Alignment.TopCenter).background(
                Brush.verticalGradient(
                    0f to Color(0xFF10161C).copy(alpha = 0.45f),
                    0.5f to Color(0xFF10161C).copy(alpha = 0.62f),
                    1f to Color(0xFF10161C).copy(alpha = 0.60f),
                ),
            ),
        )
        // Logo lockup centered in the visible photo band above the card.
        Column(
            Modifier.align(Alignment.TopCenter).fillMaxWidth().height(topBandH)
                .padding(top = padding.calculateTopPadding() + 8.dp, start = 24.dp, end = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Image(
                painter = painterResource(R.drawable.logo_mark),
                contentDescription = null,
                modifier = Modifier.height(66.dp),
            )
            Spacer(Modifier.height(10.dp))
            Text("VOLUNTIA", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 32.sp, letterSpacing = 2.sp)
            Spacer(Modifier.height(4.dp))
            Text(s.welcomeTagline, color = Color.White.copy(alpha = 0.95f),
                style = MaterialTheme.typography.titleMedium)
        }
        // White overlapping card with the role choices.
        Surface(
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(cardH),
            shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 18.dp,
        ) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                    .padding(start = 20.dp, end = 20.dp, top = 24.dp,
                        bottom = padding.calculateBottomPadding() + 24.dp),
            ) {
                Text(s.welcomeSubtitle, style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                VSpace(22)
                RoleCard(
                    title = s.needHelp,
                    body = s.needHelpBody,
                    icon = Icons.Filled.Favorite,
                    container = MaterialTheme.colorScheme.primaryContainer,
                    accent = MaterialTheme.colorScheme.primary,
                    onAccent = MaterialTheme.colorScheme.onPrimary,
                    onClick = { enter(Routes.ROLE_SEEKER, Routes.SEEKER_HOME) },
                )
                VSpace(14)
                RoleCard(
                    title = s.wantHelp,
                    body = s.wantHelpBody,
                    icon = Icons.Filled.VolunteerActivism,
                    container = MaterialTheme.colorScheme.secondaryContainer,
                    accent = MaterialTheme.colorScheme.secondary,
                    onAccent = MaterialTheme.colorScheme.onSecondary,
                    onClick = { enter(Routes.ROLE_VOLUNTEER, Routes.VOL_FEED) },
                )
            }
        }
    }
}

/** A premium tinted role card: colored icon chip + title + subtitle + arrow. */
@Composable
private fun RoleCard(
    title: String,
    body: String,
    icon: ImageVector,
    container: Color,
    accent: Color,
    onAccent: Color,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = container,
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(54.dp).background(accent, CircleShape),
                contentAlignment = Alignment.Center,
            ) { Icon(icon, null, tint = onAccent, modifier = Modifier.size(26.dp)) }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface)
                Spacer(Modifier.height(3.dp))
                Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.width(8.dp))
            Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = accent)
        }
    }
}
