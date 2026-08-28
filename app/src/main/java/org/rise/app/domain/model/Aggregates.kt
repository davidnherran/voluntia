package org.rise.app.domain.model

import org.rise.app.data.local.BadgeEntity
import org.rise.app.data.local.CaseEntity
import org.rise.app.data.local.MissionEntity
import org.rise.app.data.local.NeedEntity
import org.rise.app.data.local.RecoveryActionEntity
import org.rise.app.data.local.RecoveryGoalEntity
import org.rise.app.data.local.RecoveryPlanEntity
import org.rise.app.data.local.ReputationEntity
import org.rise.app.data.local.ResourceEntity
import org.rise.app.data.local.VolunteerEntity
import java.text.NumberFormat
import java.util.Locale

/** Assembled recovery plan for rendering: goals, each with its ordered actions. */
data class PlanView(
    val plan: RecoveryPlanEntity,
    val goals: List<GoalView>,
) {
    val actions: List<ActionView> get() = goals.flatMap { it.actions }
    val progress: Float
        get() = actions.takeIf { it.isNotEmpty() }
            ?.count { it.action.status == ActionStatus.DONE }
            ?.let { it.toFloat() / actions.size } ?: 0f
}

data class GoalView(
    val goal: RecoveryGoalEntity,
    val actions: List<ActionView>,
)

data class ActionView(
    val action: RecoveryActionEntity,
    val dependsOn: List<String>,
    val blockedByTitles: List<String>,
)

/** The seeker-facing snapshot of a case. */
data class CaseSummary(
    val case: CaseEntity,
    val needs: List<NeedEntity>,
    val plan: PlanView?,
    val missions: List<MissionEntity>,
)

/** Volunteer impact numbers — the "dopamine" screen's data, all derived from missions. */
data class ImpactStats(
    val hoursDonated: Double,
    val peopleImpacted: Int,
    val missionsCompleted: Int,
    val estimatedValueCop: Long,
) {
    companion object {
        val EMPTY = ImpactStats(0.0, 0, 0, 0L)
    }
}

data class VolunteerProfileView(
    val volunteer: VolunteerEntity,
    val stats: ImpactStats,
    val badges: List<BadgeEntity>,
    val reputation: ReputationEntity?,
)

/** A ranked recommendation of a volunteer for an action — a suggestion, never an assignment. */
data class MatchCandidate(
    val volunteer: VolunteerEntity,
    val score: Int,
    val distanceKm: Double?,
    val reasons: List<String>,
    val eligible: Boolean,
    val ineligibleReason: String?,
)

/** A ranked recommendation of a material resource for a need. */
data class ResourceMatch(
    val resource: ResourceEntity,
    val score: Int,
    val distanceKm: Double?,
    val reasons: List<String>,
)

/** Hours formatted as "47 h 32 min". */
fun Double.asHoursMinutes(): String {
    val totalMinutes = (this * 60).toLong()
    val h = totalMinutes / 60
    val m = totalMinutes % 60
    return if (h > 0) "$h h ${m} min" else "$m min"
}

private val copFormat: NumberFormat = NumberFormat.getInstance(Locale("es", "CO"))

/** "$4.750.000 COP" — the estimated donated-time value, never framed as money earned. */
fun Long.asCop(): String = "$" + copFormat.format(this) + " COP"
