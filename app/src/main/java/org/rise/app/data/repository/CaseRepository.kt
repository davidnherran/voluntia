package org.rise.app.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flatMapLatest
import org.rise.app.core.Clock
import org.rise.app.core.IdGenerator
import org.rise.app.core.prefixed
import org.rise.app.data.local.CaseDao
import org.rise.app.data.local.CaseEntity
import org.rise.app.data.local.MissionDao
import org.rise.app.data.local.NeedDao
import org.rise.app.data.local.NeedEntity
import org.rise.app.data.local.RecoveryActionEntity
import org.rise.app.data.local.RecoveryDao
import org.rise.app.data.local.RecoveryDependencyEntity
import org.rise.app.data.local.RecoveryGoalEntity
import org.rise.app.data.local.RecoveryPlanEntity
import org.rise.app.domain.model.ActionStatus
import org.rise.app.domain.model.ActionView
import org.rise.app.domain.model.CaseStatus
import org.rise.app.domain.model.CaseSummary
import org.rise.app.domain.model.GoalView
import org.rise.app.domain.model.PlanView
import org.rise.app.domain.recovery.DependencyResolver
import kotlin.math.abs

/**
 * Owns cases and their recovery plans. All reads are Flows off Room, so the UI is always driven
 * by local state (offline-first). Progress and status are recomputed here — never in the UI.
 */
class CaseRepository(
    private val caseDao: CaseDao,
    private val needDao: NeedDao,
    private val recoveryDao: RecoveryDao,
    private val missionDao: MissionDao,
    private val audit: AuditLogger,
    private val clock: Clock,
    private val ids: IdGenerator,
) {

    fun observeOpenCases(): Flow<List<CaseEntity>> = caseDao.observeOpen()
    suspend fun getOpenCasesSnapshot(): List<CaseEntity> = caseDao.getOpen()
    fun observeAllCases(): Flow<List<CaseEntity>> = caseDao.observeAll()
    fun observeCase(id: String): Flow<CaseEntity?> = caseDao.observe(id)
    suspend fun getCase(id: String): CaseEntity? = caseDao.get(id)
    suspend fun getCaseByPublicCode(code: String): CaseEntity? = caseDao.getByPublicCode(code)

    suspend fun createCase(
        situationText: String,
        seekerDisplayName: String?,
        peopleInHousehold: Int,
        hasVulnerableMembers: Boolean,
        approxLat: Double?,
        approxLng: Double?,
        approxLabel: String?,
        requestedForOther: Boolean = false,
        relationship: String? = null,
    ): String {
        val id = ids.prefixed("case")
        val now = clock.nowMillis()
        val case = CaseEntity(
            id = id,
            publicCode = generatePublicCode(),
            status = CaseStatus.DRAFT,
            title = deriveTitle(situationText),
            seekerDisplayName = seekerDisplayName,
            situationText = situationText,
            recoveryNarrative = null,
            approxLat = approxLat,
            approxLng = approxLng,
            approxLabel = approxLabel,
            peopleInHousehold = peopleInHousehold.coerceAtLeast(1),
            hasVulnerableMembers = hasVulnerableMembers,
            requestedForOther = requestedForOther,
            relationship = relationship,
            createdAt = now,
            updatedAt = now,
        )
        caseDao.upsert(case)
        audit.log("CASE_CREATED", "case", id, actorRole = "seeker", newState = case.status.name)
        return id
    }

    suspend fun updateStatus(caseId: String, status: CaseStatus) {
        val case = caseDao.get(caseId) ?: return
        caseDao.upsert(case.copy(status = status, updatedAt = clock.nowMillis()))
        audit.log("CASE_STATUS", "case", caseId, actorRole = "system",
            previousState = case.status.name, newState = status.name)
    }

    suspend fun updateSituationText(caseId: String, text: String) {
        val case = caseDao.get(caseId) ?: return
        caseDao.upsert(case.copy(situationText = text, title = deriveTitle(text), updatedAt = clock.nowMillis()))
    }

    // --- Needs ---

    fun observeNeeds(caseId: String): Flow<List<NeedEntity>> = needDao.observeForCase(caseId)
    suspend fun getNeeds(caseId: String): List<NeedEntity> = needDao.getForCase(caseId)

    suspend fun replaceNeeds(caseId: String, needs: List<NeedEntity>) {
        needDao.deleteForCase(caseId)
        needDao.upsertAll(needs)
    }

    suspend fun upsertNeed(need: NeedEntity) = needDao.upsert(need)

    suspend fun setNeedConfirmed(need: NeedEntity, confirmed: Boolean) {
        needDao.upsert(need.copy(confirmedBySeeker = confirmed))
    }

    suspend fun deleteNeed(needId: String) = needDao.deleteById(needId)

    suspend fun addManualNeed(caseId: String, category: org.rise.app.domain.model.NeedCategory, title: String) {
        needDao.upsert(
            NeedEntity(
                id = ids.prefixed("need"), caseId = caseId, category = category, title = title,
                description = "Necesidad añadida por la persona.", priority = org.rise.app.domain.model.Priority.MEDIUM,
                quantity = null, unit = null, provenance = org.rise.app.domain.model.Provenance.OBSERVED,
                confidence = 1f, requiresHumanReview = category.regulated, confirmedBySeeker = true,
                createdAt = clock.nowMillis(),
            ),
        )
    }

    // --- Recovery plan ---

    suspend fun persistPlan(
        plan: RecoveryPlanEntity,
        goals: List<RecoveryGoalEntity>,
        actions: List<RecoveryActionEntity>,
        deps: List<RecoveryDependencyEntity>,
    ) {
        recoveryDao.upsertPlan(plan)
        recoveryDao.upsertGoals(goals)
        // Resolve initial statuses from dependencies before persisting.
        val statuses = DependencyResolver.resolveStatuses(actions, deps)
        recoveryDao.upsertActions(actions.map { it.copy(status = statuses[it.id] ?: it.status) })
        recoveryDao.insertDependencies(deps)
        audit.log("PLAN_CREATED", "recovery_plan", plan.id, actorRole = "agent", newState = "actions=${actions.size}")
    }

    suspend fun getPlan(caseId: String): RecoveryPlanEntity? = recoveryDao.getPlan(caseId)

    /** Actions for a case (empty if no plan yet). Used by the agent's case-scoped tools. */
    suspend fun getActionsForCase(caseId: String): List<RecoveryActionEntity> {
        val plan = recoveryDao.getPlan(caseId) ?: return emptyList()
        return recoveryDao.getActions(plan.id)
    }

    suspend fun getAction(actionId: String): RecoveryActionEntity? = recoveryDao.getAction(actionId)

    suspend fun dependenciesFor(actionIds: List<String>): List<RecoveryDependencyEntity> =
        recoveryDao.getDependenciesFor(actionIds)

    @Suppress("OPT_IN_USAGE")
    fun observePlanView(caseId: String): Flow<PlanView?> =
        recoveryDao.observePlan(caseId).flatMapLatest { plan ->
            if (plan == null) flowOf(null)
            else combine(
                recoveryDao.observeGoals(plan.id),
                recoveryDao.observeActions(plan.id),
            ) { goals, actions -> assemblePlanView(plan, goals, actions) }
        }

    private suspend fun assemblePlanView(
        plan: RecoveryPlanEntity,
        goals: List<RecoveryGoalEntity>,
        actions: List<RecoveryActionEntity>,
    ): PlanView {
        val deps = recoveryDao.getDependenciesFor(actions.map { it.id })
        val depsByAction = deps.groupBy { it.actionId }
        val titleById = actions.associate { it.id to it.title }
        val goalViews = goals.map { goal ->
            val goalActions = actions.filter { it.goalId == goal.id }.map { action ->
                val dependsOn = depsByAction[action.id].orEmpty().map { it.dependsOnActionId }
                val blockedByTitles = dependsOn
                    .filter { depId -> actions.firstOrNull { it.id == depId }?.status != ActionStatus.DONE }
                    .mapNotNull { titleById[it] }
                ActionView(action, dependsOn, blockedByTitles)
            }
            GoalView(goal, goalActions)
        }
        return PlanView(plan, goalViews)
    }

    /** Marks an action DONE, recomputes downstream statuses and the case's overall status. */
    suspend fun markActionDone(actionId: String) {
        val action = recoveryDao.getAction(actionId) ?: return
        val plan = recoveryDao.getPlanById(action.planId) ?: return
        recoveryDao.upsertAction(action.copy(status = ActionStatus.DONE))
        audit.log("ACTION_DONE", "recovery_action", actionId, actorRole = "system",
            previousState = action.status.name, newState = ActionStatus.DONE.name)

        val actions = recoveryDao.getActions(action.planId)
        val deps = recoveryDao.getDependenciesFor(actions.map { it.id })
        val statuses = DependencyResolver.resolveStatuses(actions, deps)
        recoveryDao.upsertActions(actions.map { it.copy(status = statuses[it.id] ?: it.status) })
        recomputeCaseStatus(plan.caseId, actions.map { statuses[it.id] ?: it.status })
    }

    private suspend fun recomputeCaseStatus(caseId: String, statuses: List<ActionStatus>) {
        val case = caseDao.get(caseId) ?: return
        val done = statuses.count { it == ActionStatus.DONE }
        val newStatus = when {
            statuses.isEmpty() -> case.status
            done == statuses.size -> CaseStatus.RESOLVED
            done > 0 -> CaseStatus.PARTIALLY_RESOLVED
            else -> CaseStatus.ACTIVE
        }
        if (newStatus != case.status) {
            caseDao.upsert(case.copy(status = newStatus, updatedAt = clock.nowMillis()))
            audit.log("CASE_STATUS", "case", caseId, actorRole = "system",
                previousState = case.status.name, newState = newStatus.name)
        } else {
            caseDao.upsert(case.copy(updatedAt = clock.nowMillis()))
        }
    }

    fun observeCaseSummary(caseId: String): Flow<CaseSummary?> =
        combine(
            caseDao.observe(caseId),
            needDao.observeForCase(caseId),
            observePlanView(caseId),
            missionDao.observeForCase(caseId),
        ) { case, needs, plan, missions ->
            case?.let { CaseSummary(it, needs, plan, missions) }
        }

    private fun deriveTitle(text: String): String =
        text.trim().lineSequence().firstOrNull()?.take(60)?.ifBlank { "Mi caso" } ?: "Mi caso"

    private fun generatePublicCode(): String {
        val n = abs(ids.newId().hashCode()) % 900 + 100
        return "VOL-$n"
    }
}
