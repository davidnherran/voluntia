package org.rise.app.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Architecture
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Cottage
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Handyman
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Roofing
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ShoppingBasket
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.ui.graphics.vector.ImageVector
import org.rise.app.domain.model.NeedCategory

/**
 * Professional, brand-consistent iconography — no emojis anywhere in the UI. One place maps every
 * domain concept (need category, recovery goal, badge) to a Material icon, so screens stay clean.
 */

fun categoryIcon(category: NeedCategory): ImageVector = when (category) {
    NeedCategory.STRUCTURAL -> Icons.Filled.Architecture
    NeedCategory.ROOFING -> Icons.Filled.Roofing
    NeedCategory.ELECTRICAL -> Icons.Filled.Bolt
    NeedCategory.WATER -> Icons.Filled.WaterDrop
    NeedCategory.SHELTER -> Icons.Filled.Cottage
    NeedCategory.MEDICAL -> Icons.Filled.LocalHospital
    NeedCategory.MENTAL_HEALTH -> Icons.Filled.Psychology
    NeedCategory.LEGAL -> Icons.Filled.Balance
    NeedCategory.FOOD -> Icons.Filled.Restaurant
    NeedCategory.MATERIALS -> Icons.Filled.Handyman
    NeedCategory.LOGISTICS -> Icons.Filled.LocalShipping
    NeedCategory.CLEANUP -> Icons.Filled.CleaningServices
    NeedCategory.OTHER -> Icons.Filled.Category
}

/** Goal icon by the key stored on the plan goal (housing/wellbeing/essentials/legal). */
fun goalIcon(key: String): ImageVector = when (key) {
    "housing" -> Icons.Filled.Home
    "wellbeing" -> Icons.Filled.Favorite
    "essentials" -> Icons.Filled.ShoppingBasket
    "legal" -> Icons.Filled.Balance
    else -> Icons.Filled.Flag
}

/** Badge icon keyed by the badge's own key. */
fun badgeIcon(key: String): ImageVector = when (key) {
    "first_mission" -> Icons.Filled.Flag
    "verified_professional" -> Icons.Filled.Verified
    "collaborator" -> Icons.Filled.VolunteerActivism
    "volunteer" -> Icons.Filled.Favorite
    "philanthropist" -> Icons.Filled.WorkspacePremium
    "ambassador" -> Icons.Filled.MilitaryTech
    "constancy" -> Icons.Filled.LocalFireDepartment
    "hours_10", "hours_50", "hours_100" -> Icons.Filled.Schedule
    "people_10" -> Icons.Filled.Groups
    "people_50" -> Icons.Filled.Public
    else -> Icons.Filled.EmojiEvents
}
