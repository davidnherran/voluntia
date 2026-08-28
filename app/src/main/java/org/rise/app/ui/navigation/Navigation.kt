package org.rise.app.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.NavHostController
import org.rise.app.AppContainer
import org.rise.app.ui.screens.CaseScreen
import org.rise.app.ui.screens.IntakeScreen
import org.rise.app.ui.screens.MissionExecScreen
import org.rise.app.ui.screens.NeedDetailScreen
import org.rise.app.ui.screens.PlanScreen
import org.rise.app.ui.screens.ProfileScreen
import org.rise.app.ui.screens.RecoveryPassScreen
import org.rise.app.ui.screens.SeekerHomeScreen
import org.rise.app.ui.screens.SettingsScreen
import org.rise.app.ui.screens.VolunteerFeedScreen
import org.rise.app.ui.screens.WelcomeScreen

object Routes {
    const val BRAND_SPLASH = "brand_splash"
    const val ONBOARDING = "onboarding"
    const val WELCOME = "welcome"
    const val AUTH = "auth/{role}"
    const val REGISTER = "register/{role}"
    const val LOGIN = "login/{role}"
    const val LEGAL = "legal/{role}"
    const val TERMS = "terms"
    const val PRIVACY = "privacy"
    const val VERIFICATION = "verification"
    const val OFFER_RESOURCES = "offer_resources"
    const val SEEKER_HOME = "seeker_home"
    const val INTAKE = "intake"
    const val UNDERSTANDING = "understanding/{caseId}"
    const val PLAN = "plan/{caseId}"
    const val CASE = "case/{caseId}"
    const val PASS = "pass/{caseId}"
    const val VOL_FEED = "vol_feed"
    const val NEED_DETAIL = "need/{caseId}/{actionId}"
    const val MISSION = "mission/{missionId}"
    const val VOL_PROFILE = "vol_profile"
    const val SETTINGS = "settings"

    const val ROLE_SEEKER = "seeker"
    const val ROLE_VOLUNTEER = "volunteer"
    fun auth(role: String) = "auth/$role"
    fun register(role: String) = "register/$role"
    fun login(role: String) = "login/$role"
    fun legal(role: String) = "legal/$role"
    fun understanding(caseId: String) = "understanding/$caseId"
    fun plan(caseId: String) = "plan/$caseId"
    fun case(caseId: String) = "case/$caseId"
    fun pass(caseId: String) = "pass/$caseId"
    fun need(caseId: String, actionId: String) = "need/$caseId/$actionId"
    fun mission(missionId: String) = "mission/$missionId"
}

private data class BottomItem(val route: String, val icon: ImageVector)

private val volunteerTabs = listOf(
    BottomItem(Routes.VOL_FEED, Icons.Outlined.Explore),
    BottomItem(Routes.VOL_PROFILE, Icons.Outlined.VolunteerActivism),
    BottomItem(Routes.SETTINGS, Icons.Outlined.Settings),
)

@Composable
fun RiseApp(container: AppContainer) {
    val nav = rememberNavController()
    val s = org.rise.app.ui.i18n.LocalStrings.current
    val backStack by nav.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route
    val showBottomBar = currentRoute in volunteerTabs.map { it.route }
    fun tabLabel(route: String) = when (route) {
        Routes.VOL_FEED -> s.navNeeds
        Routes.VOL_PROFILE -> s.navImpact
        else -> s.navSettings
    }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 0.dp,
                ) {
                    volunteerTabs.forEach { item ->
                        val selected = currentRoute == item.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                if (currentRoute != item.route) {
                                    nav.navigate(item.route) {
                                        popUpTo(Routes.VOL_FEED) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                }
                            },
                            icon = { Icon(item.icon, contentDescription = null) },
                            label = {
                                Text(
                                    tabLabel(item.route),
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                indicatorColor = Color.Transparent,
                            ),
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = Routes.BRAND_SPLASH,
            modifier = Modifier,
        ) {
            riseGraph(nav, container, padding)
        }
    }
}

private fun NavGraphBuilder.riseGraph(
    nav: NavHostController,
    container: AppContainer,
    padding: androidx.compose.foundation.layout.PaddingValues,
) {
    composable(Routes.BRAND_SPLASH) { org.rise.app.ui.screens.BrandSplashScreen(nav, container, padding) }
    composable(Routes.ONBOARDING) { org.rise.app.ui.screens.OnboardingScreen(nav, container, padding) }
    composable(Routes.WELCOME) { WelcomeScreen(nav, container, padding) }
    composable(Routes.AUTH) { entry ->
        org.rise.app.ui.screens.AuthScreen(
            nav, container, padding, entry.arguments?.getString("role").orEmpty(),
        )
    }
    composable(Routes.REGISTER) { entry ->
        org.rise.app.ui.screens.RegisterScreen(nav, container, padding, entry.arguments?.getString("role").orEmpty())
    }
    composable(Routes.LOGIN) { entry ->
        org.rise.app.ui.screens.LoginScreen(nav, container, padding, entry.arguments?.getString("role").orEmpty())
    }
    composable(Routes.LEGAL) { entry ->
        org.rise.app.ui.screens.LegalGateScreen(
            nav, container, padding, entry.arguments?.getString("role").orEmpty(),
        )
    }
    composable(Routes.TERMS) { org.rise.app.ui.screens.TermsScreen(nav, container, padding) }
    composable(Routes.PRIVACY) { org.rise.app.ui.screens.PrivacyScreen(nav, container, padding) }
    composable(Routes.VERIFICATION) { org.rise.app.ui.screens.VerificationScreen(nav, container, padding) }
    composable(Routes.OFFER_RESOURCES) { org.rise.app.ui.screens.OfferResourcesScreen(nav, container, padding) }
    composable(Routes.SEEKER_HOME) { SeekerHomeScreen(nav, container, padding) }
    composable(Routes.INTAKE) { IntakeScreen(nav, container, padding) }
    composable(Routes.UNDERSTANDING) { entry ->
        org.rise.app.ui.screens.UnderstandingScreen(
            nav, container, padding, entry.arguments?.getString("caseId").orEmpty(),
        )
    }
    composable(Routes.PLAN) { entry ->
        PlanScreen(nav, container, padding, entry.arguments?.getString("caseId").orEmpty())
    }
    composable(Routes.CASE) { entry ->
        CaseScreen(nav, container, padding, entry.arguments?.getString("caseId").orEmpty())
    }
    composable(Routes.PASS) { entry ->
        RecoveryPassScreen(nav, container, padding, entry.arguments?.getString("caseId").orEmpty())
    }
    composable(Routes.VOL_FEED) { VolunteerFeedScreen(nav, container, padding) }
    composable(Routes.NEED_DETAIL) { entry ->
        NeedDetailScreen(
            nav, container, padding,
            entry.arguments?.getString("caseId").orEmpty(),
            entry.arguments?.getString("actionId").orEmpty(),
        )
    }
    composable(Routes.MISSION) { entry ->
        MissionExecScreen(nav, container, padding, entry.arguments?.getString("missionId").orEmpty())
    }
    composable(Routes.VOL_PROFILE) { ProfileScreen(nav, container, padding) }
    composable(Routes.SETTINGS) { SettingsScreen(nav, container, padding) }
}
