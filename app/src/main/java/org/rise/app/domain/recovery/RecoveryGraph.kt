package org.rise.app.domain.recovery

import org.rise.app.core.i18n.nbaHumanReview
import org.rise.app.core.i18n.nbaPeople
import org.rise.app.core.i18n.nbaPriority
import org.rise.app.core.i18n.nbaRequiresProfessional
import org.rise.app.core.i18n.nbaUnlocks
import org.rise.app.data.local.RecoveryActionEntity
import org.rise.app.data.local.RecoveryDependencyEntity
import org.rise.app.domain.model.ActionStatus

/**
 * Pure recovery-graph logic: resolves which actions are READY vs BLOCKED from the dependency
 * edges, and picks the Next Best Action. No persistence, fully unit-tested.
 *
 * A single action can unblock several branches of the plan — that many-to-many effect is what
 * [unlockedBy] surfaces and what the Next Best Action scoring rewards.
 */
object DependencyResolver {

    /**
     * Recompute action statuses from dependencies. DONE is preserved; an action with all
     * dependencies DONE becomes READY (unless already IN_PROGRESS), otherwise BLOCKED.
     */
    fun resolveStatuses(
        actions: List<RecoveryActionEntity>,
        deps: List<RecoveryDependencyEntity>,
    ): Map<String, ActionStatus> {
        val doneIds = actions.filter { it.status == ActionStatus.DONE }.map { it.id }.toSet()
        val depsByAction = deps.groupBy { it.actionId }
        return actions.associate { action ->
            val status = when {
                action.status == ActionStatus.DONE -> ActionStatus.DONE
                action.status == ActionStatus.IN_PROGRESS -> ActionStatus.IN_PROGRESS
                else -> {
                    val prereqs = depsByAction[action.id].orEmpty().map { it.dependsOnActionId }
                    if (prereqs.all { it in doneIds }) ActionStatus.READY else ActionStatus.BLOCKED
                }
            }
            action.id to status
        }
    }

    /** Actions that become newly READY if [actionId] were completed. */
    fun unlockedBy(
        actionId: String,
        actions: List<RecoveryActionEntity>,
        deps: List<RecoveryDependencyEntity>,
    ): List<RecoveryActionEntity> {
        val doneIds = actions.filter { it.status == ActionStatus.DONE }.map { it.id }.toMutableSet()
        if (actionId in doneIds) return emptyList()
        doneIds += actionId
        val depsByAction = deps.groupBy { it.actionId }
        return actions.filter { candidate ->
            candidate.status != ActionStatus.DONE && candidate.id != actionId &&
                run {
                    val prereqs = depsByAction[candidate.id].orEmpty().map { it.dependsOnActionId }
                    prereqs.isNotEmpty() &&
                        prereqs.all { it in doneIds } &&
                        !prereqs.all { it in (doneIds - actionId) } // wasn't already ready
                }
        }
    }
}

/** The chosen Next Best Action plus a transparent, human-readable rationale. */
data class NextBestAction(
    val action: RecoveryActionEntity,
    val reasons: List<String>,
    val unlocks: List<RecoveryActionEntity>,
    val score: Int,
    /** Not certainty — a preliminary ranking confidence. */
    val confidence: Float,
)

object NextBestActionEngine {

    /**
     * Picks the most valuable READY action. Scoring is explainable and rewards actions that
     * unblock other work, are high priority, and benefit more people. Regulated actions that
     * still need professional review are still selectable but flagged in [NextBestAction.reasons].
     */
    fun select(
        actions: List<RecoveryActionEntity>,
        deps: List<RecoveryDependencyEntity>,
        peopleInHousehold: Int,
        strings: org.rise.app.core.i18n.Strings,
    ): NextBestAction? {
        val statuses = DependencyResolver.resolveStatuses(actions, deps)
        val ready = actions.filter { statuses[it.id] == ActionStatus.READY || statuses[it.id] == ActionStatus.IN_PROGRESS }
        if (ready.isEmpty()) return null

        val scored = ready.map { action ->
            val unlocks = DependencyResolver.unlockedBy(action.id, actions, deps)
            val reasons = mutableListOf<String>()

            val priorityScore = action.priority.weight * 10
            reasons += strings.nbaPriority(action.priority)

            val unlockScore = unlocks.size * 8
            if (unlocks.isNotEmpty()) {
                reasons += strings.nbaUnlocks(unlocks.size, unlocks.take(3).joinToString(", ") { it.title })
            }

            val peopleScore = peopleInHousehold.coerceAtMost(10) * 2
            if (peopleInHousehold > 1) reasons += strings.nbaPeople(peopleInHousehold)

            if (action.requiresProfessional) reasons += strings.nbaRequiresProfessional()
            if (action.requiresHumanReview) reasons += strings.nbaHumanReview()

            val score = priorityScore + unlockScore + peopleScore
            Triple(action, reasons.toList(), unlocks to score)
        }.sortedByDescending { it.third.second }

        val best = scored.first()
        val maxScore = scored.first().third.second
        val runnerUp = scored.getOrNull(1)?.third?.second ?: 0
        // Confidence rises with the margin over the runner-up; capped — never presented as certainty.
        val confidence = (0.55f + (maxScore - runnerUp).toFloat() / (maxScore + 1) * 0.4f).coerceIn(0.5f, 0.9f)

        return NextBestAction(
            action = best.first,
            reasons = best.second,
            unlocks = best.third.first,
            score = best.third.second,
            confidence = confidence,
        )
    }
}
