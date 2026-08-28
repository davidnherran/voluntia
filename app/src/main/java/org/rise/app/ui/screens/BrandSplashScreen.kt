package org.rise.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.navigation.NavHostController
import kotlinx.coroutines.delay
import org.rise.app.AppContainer
import org.rise.app.R
import org.rise.app.ui.navigation.Routes

/**
 * Brief branded launch screen showing the full VOLUNTIA logo, shown right after the OS splash and
 * before onboarding/welcome. White background always, since the wordmark is dark (brand asset).
 */
@Composable
fun BrandSplashScreen(nav: NavHostController, container: AppContainer, padding: PaddingValues) {
    LaunchedEffect(Unit) {
        delay(1200)
        val next = if (container.preferences.onboardingSeen.value) Routes.WELCOME else Routes.ONBOARDING
        nav.navigate(next) { popUpTo(Routes.BRAND_SPLASH) { inclusive = true } }
    }
    Box(
        Modifier.fillMaxSize().background(Color.White),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.logo_voluntia),
            contentDescription = "VOLUNTIA",
            modifier = Modifier.fillMaxWidth(0.66f),
        )
    }
}
