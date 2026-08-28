package org.rise.app.ui.screens

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import kotlinx.coroutines.launch
import org.rise.app.AppContainer
import org.rise.app.R
import org.rise.app.ui.components.RisePrimaryButton
import org.rise.app.ui.components.VSpace
import org.rise.app.ui.i18n.LocalStrings
import org.rise.app.ui.navigation.Routes

private data class Slide(val res: Int, val title: String, val body: String)

/** First-run onboarding: 3 disaster-recovery slides explaining what VOLUNTIA does, then into Welcome. */
@Composable
fun OnboardingScreen(nav: NavHostController, container: AppContainer, padding: PaddingValues) {
    val s = LocalStrings.current
    val slides = listOf(
        Slide(R.drawable.hero_roof_repair, s.onb1Title, s.onb1Body),
        Slide(R.drawable.hero_plan, s.onb2Title, s.onb2Body),
        Slide(R.drawable.hero_electric, s.onb3Title, s.onb3Body),
    )
    val pager = rememberPagerState(pageCount = { slides.size })
    val scope = rememberCoroutineScope()
    val last = pager.currentPage == slides.lastIndex

    fun finish() {
        container.preferences.markOnboardingSeen()
        nav.navigate(Routes.WELCOME) { popUpTo(Routes.ONBOARDING) { inclusive = true } }
    }

    Column(
        Modifier.fillMaxSize().padding(
            top = padding.calculateTopPadding(), bottom = padding.calculateBottomPadding() + 20.dp,
        ),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                painter = painterResource(R.drawable.logo_mark),
                contentDescription = "VOLUNTIA",
                modifier = Modifier.height(30.dp),
            )
            TextButton(onClick = { finish() }) { Text(s.onbSkip) }
        }

        HorizontalPager(state = pager, modifier = Modifier.weight(1f).fillMaxWidth()) { page ->
            val slide = slides[page]
            SlideContent(title = slide.title, body = slide.body) {
                Image(
                    painter = painterResource(slide.res), contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth().height(320.dp).clip(RoundedCornerShape(28.dp)),
                )
            }
        }

        // Page indicator dots
        Row(
            Modifier.fillMaxWidth().padding(vertical = 16.dp),
            horizontalArrangement = Arrangement.Center,
        ) {
            repeat(slides.size) { i ->
                val selected = i == pager.currentPage
                val width by animateDpAsState(if (selected) 22.dp else 8.dp, label = "dot")
                Box(
                    Modifier.padding(horizontal = 4.dp).height(8.dp).width(width)
                        .clip(CircleShape)
                        .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline),
                )
            }
        }

        RisePrimaryButton(
            if (last) s.onbStart else s.onbNext,
            onClick = {
                if (last) finish() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
            },
            Modifier.fillMaxWidth().padding(horizontal = 24.dp),
        )
    }
}

@Composable
private fun SlideContent(title: String, body: String, illustration: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        VSpace(8)
        illustration()
        VSpace(32)
        Text(title, style = MaterialTheme.typography.headlineMedium, textAlign = TextAlign.Center,
            fontWeight = FontWeight.Bold)
        VSpace(12)
        Text(body, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
