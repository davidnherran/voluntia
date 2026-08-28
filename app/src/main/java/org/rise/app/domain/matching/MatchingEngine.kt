package org.rise.app.domain.matching

import org.rise.app.core.Geo
import org.rise.app.core.i18n.Strings
import org.rise.app.data.local.RecoveryActionEntity
import org.rise.app.data.local.ResourceEntity
import org.rise.app.data.local.VolunteerEntity
import org.rise.app.domain.impact.ProfessionRates
import org.rise.app.domain.model.MatchCandidate
import org.rise.app.domain.model.NeedCategory
import org.rise.app.domain.model.ResourceMatch
import org.rise.app.domain.model.VerificationStatus
import org.rise.app.domain.model.VolunteerKind

/** Volunteer + the live counters the engine needs, assembled by the repository (keeps engine pure). */
data class VolunteerMatchInput(
    val volunteer: VolunteerEntity,
    val activeMissionCount: Int,
    val missionsCompleted: Int,
)

/**
 * Produces *ranked recommendations* of volunteers and resources for a recovery action / need.
 *
 * Two hard eligibility gates are enforced (never bypassed, even under auto-assign):
 *  1. Regulated work requires a matching, VERIFIED professional.
 *  2. No volunteer may hold more than [MAX_ACTIVE_MISSIONS] active missions.
 *
 * Everything else is soft scoring. The output is a suggestion — acceptance is always required.
 */
object MatchingEngine {

    const val MAX_ACTIVE_MISSIONS = 2
    private const val MAX_USEFUL_DISTANCE_KM = 25.0

    fun rankVolunteers(
        action: RecoveryActionEntity,
        candidates: List<VolunteerMatchInput>,
        seekerLat: Double?,
        seekerLng: Double?,
        strings: Strings,
    ): List<MatchCandidate> =
        candidates
            // evaluate() returns null for volunteers with no compatibility at all (not candidates).
            // Compatible-but-blocked cases (capacity/verification) are kept and marked ineligible.
            .mapNotNull { input -> evaluate(input, action, seekerLat, seekerLng, strings) }
            .sortedWith(compareByDescending<MatchCandidate> { it.eligible }.thenByDescending { it.score })

    /**
     * Scores a single volunteer against an action (public so the discovery feed can ask
     * "how well does THIS volunteer fit?"). Returns null when there is no compatibility at all.
     * All human-readable reasons come from the localized [strings] catalog.
     */
    fun evaluate(
        input: VolunteerMatchInput,
        action: RecoveryActionEntity,
        seekerLat: Double?,
        seekerLng: Double?,
        strings: Strings,
    ): MatchCandidate? {
        val category = action.category
        val regulated = action.requiresProfessional || category.regulated
        val v = input.volunteer
        val profession = ProfessionRates.byKey(v.professionKey)
        val skills = v.skillsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        val categoryLabel = strings.category(category)

        val categoryByProfession = profession?.categories?.contains(category) == true
        val categoryBySkill = skills.any { it.equals(category.name, ignoreCase = true) }
        val compatible = categoryByProfession || categoryBySkill
        if (!compatible) return null // not a candidate for this need at all

        val reasons = mutableListOf<String>()
        val distanceKm = Geo.distanceKmOrNull(seekerLat, seekerLng, v.approxLat, v.approxLng)

        // --- Hard gates → eligibility ---
        if (regulated) {
            val ok = v.kind == VolunteerKind.PROFESSIONAL &&
                categoryByProfession &&
                v.verification == VerificationStatus.VERIFIED
            if (!ok) {
                return MatchCandidate(
                    volunteer = v, score = 0, distanceKm = distanceKm,
                    reasons = listOf(strings.matchRegulated),
                    eligible = false,
                    ineligibleReason = strings.ineligibleNeedsVerified(categoryLabel),
                )
            }
        }
        if (input.activeMissionCount >= MAX_ACTIVE_MISSIONS) {
            return MatchCandidate(
                volunteer = v, score = 0, distanceKm = distanceKm,
                reasons = listOf(strings.ineligibleAtCap(MAX_ACTIVE_MISSIONS)),
                eligible = false,
                ineligibleReason = strings.ineligibleCapReached(MAX_ACTIVE_MISSIONS),
            )
        }

        // --- Soft scoring ---
        var score = 0
        if (categoryByProfession) { score += 40; reasons += strings.matchProfessionFor(strings.profession(v.professionKey), categoryLabel) }
        else if (categoryBySkill) { score += 28; reasons += strings.matchSkillFor(categoryLabel) }

        if (regulated && v.verification == VerificationStatus.VERIFIED) {
            score += 20; reasons += strings.matchVerifiedProfessional
        }

        if (distanceKm != null) {
            val proximity = (1 - (distanceKm / MAX_USEFUL_DISTANCE_KM)).coerceIn(0.0, 1.0)
            score += (proximity * 25).toInt()
            reasons += strings.matchDistanceKm("%.1f".format(distanceKm))
        }

        val experience = input.missionsCompleted.coerceAtMost(10)
        if (experience > 0) { score += experience; reasons += strings.matchExperience(experience) }

        if (v.active) { score += 5; reasons += strings.matchAvailableNow }
        score += (MAX_ACTIVE_MISSIONS - input.activeMissionCount) * 5 // rewards spare capacity

        return MatchCandidate(
            volunteer = v, score = score, distanceKm = distanceKm,
            reasons = reasons, eligible = true, ineligibleReason = null,
        )
    }

    /** Ranks material resources able to satisfy a need of [category], preferring nearby, sufficient stock. */
    fun rankResources(
        category: NeedCategory,
        requiredQuantity: Double?,
        resources: List<ResourceEntity>,
        seekerLat: Double?,
        seekerLng: Double?,
        strings: Strings,
    ): List<ResourceMatch> = resources
        .filter { it.category == category }
        .map { res ->
            val reasons = mutableListOf<String>()
            var score = 30
            reasons += strings.resourceQty(res.title, res.quantity.trimZeros(), res.unit)

            if (requiredQuantity != null) {
                if (res.quantity >= requiredQuantity) { score += 20; reasons += strings.resourceCoversFull }
                else { score += 8; reasons += strings.resourceCoversPartial(res.quantity.trimZeros(), requiredQuantity.trimZeros(), res.unit) }
            }
            val distanceKm = Geo.distanceKmOrNull(seekerLat, seekerLng, res.approxLat, res.approxLng)
            if (distanceKm != null) {
                score += ((1 - (distanceKm / MAX_USEFUL_DISTANCE_KM)).coerceIn(0.0, 1.0) * 25).toInt()
                reasons += strings.matchDistanceKm("%.1f".format(distanceKm))
            }
            ResourceMatch(res, score, distanceKm, reasons)
        }
        .sortedByDescending { it.score }
}

private fun Double.trimZeros(): String =
    if (this % 1.0 == 0.0) toLong().toString() else toString()
