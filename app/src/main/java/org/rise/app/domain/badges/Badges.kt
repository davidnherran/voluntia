package org.rise.app.domain.badges

import org.rise.app.domain.model.ImpactStats
import org.rise.app.domain.model.VerificationStatus

/**
 * Context a badge rule evaluates against. Extending the system = adding a [BadgeDef] to the
 * catalog, never touching UI or persistence. Rules are data + a predicate, nothing hardcoded
 * in screens.
 */
data class BadgeContext(
    val stats: ImpactStats,
    val verification: VerificationStatus,
)

/**
 * A badge definition. Title/description for display are resolved from the localized string catalog
 * by [key]; the icon is resolved from [key] too (see ui badgeIcon). No emoji — the UI uses Material
 * icons. [tier] lets the UI group/sort; higher tiers feel more prestigious.
 */
data class BadgeDef(
    val key: String,
    val tier: Int,
    val earned: (BadgeContext) -> Boolean,
    /** 0f..1f progress toward earning, for the "sense of progress" UI. */
    val progress: (BadgeContext) -> Float = { if (earned(it)) 1f else 0f },
)

object BadgeCatalog {

    private fun hoursBadge(key: String, tier: Int, threshold: Double) =
        BadgeDef(key = key, tier = tier,
            earned = { it.stats.hoursDonated >= threshold },
            progress = { (it.stats.hoursDonated / threshold).toFloat().coerceIn(0f, 1f) })

    private fun peopleBadge(key: String, tier: Int, threshold: Int) =
        BadgeDef(key = key, tier = tier,
            earned = { it.stats.peopleImpacted >= threshold },
            progress = { (it.stats.peopleImpacted.toFloat() / threshold).coerceIn(0f, 1f) })

    val all: List<BadgeDef> = listOf(
        BadgeDef("first_mission", 1,
            earned = { it.stats.missionsCompleted >= 1 },
            progress = { it.stats.missionsCompleted.coerceAtMost(1).toFloat() }),
        BadgeDef("verified_professional", 2, earned = { it.verification == VerificationStatus.VERIFIED }),
        BadgeDef("collaborator", 1,
            earned = { it.stats.missionsCompleted >= 3 },
            progress = { (it.stats.missionsCompleted / 3f).coerceIn(0f, 1f) }),
        BadgeDef("volunteer", 2,
            earned = { it.stats.missionsCompleted >= 5 },
            progress = { (it.stats.missionsCompleted / 5f).coerceIn(0f, 1f) }),
        BadgeDef("philanthropist", 3,
            earned = { it.stats.estimatedValueCop >= 3_000_000 },
            progress = { (it.stats.estimatedValueCop / 3_000_000f).coerceIn(0f, 1f) }),
        BadgeDef("ambassador", 3,
            earned = { it.stats.missionsCompleted >= 15 },
            progress = { (it.stats.missionsCompleted / 15f).coerceIn(0f, 1f) }),
        BadgeDef("constancy", 2,
            earned = { it.stats.missionsCompleted >= 10 },
            progress = { (it.stats.missionsCompleted / 10f).coerceIn(0f, 1f) }),
        hoursBadge("hours_10", 1, 10.0),
        hoursBadge("hours_50", 2, 50.0),
        hoursBadge("hours_100", 3, 100.0),
        peopleBadge("people_10", 2, 10),
        peopleBadge("people_50", 3, 50),
    )

    fun byKey(key: String): BadgeDef? = all.firstOrNull { it.key == key }
}

object BadgeEngine {
    /** Keys of every badge currently earned given [context]. */
    fun earnedKeys(context: BadgeContext): Set<String> =
        BadgeCatalog.all.filter { it.earned(context) }.map { it.key }.toSet()

    /** Newly earned since [previouslyEarned] — what to celebrate/award. */
    fun newlyEarned(context: BadgeContext, previouslyEarned: Set<String>): List<BadgeDef> =
        BadgeCatalog.all.filter { it.earned(context) && it.key !in previouslyEarned }

    /** Next badges the volunteer is closest to, for the "keep going" nudge. */
    fun nextUp(context: BadgeContext, limit: Int = 3): List<Pair<BadgeDef, Float>> =
        BadgeCatalog.all
            .filterNot { it.earned(context) }
            .map { it to it.progress(context) }
            .sortedByDescending { it.second }
            .take(limit)
}
