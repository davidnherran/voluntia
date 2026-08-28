package org.rise.app.agent.orchestrator

import org.rise.app.agent.AgentRun
import org.rise.app.agent.AgentProvider
import org.rise.app.agent.CaseUnderstanding
import org.rise.app.agent.NeedDraft
import org.rise.app.agent.RecommendationDraft
import org.rise.app.agent.privacy.CaseContextBuilder
import org.rise.app.agent.privacy.MinimizationReport
import org.rise.app.agent.tools.RepositoryAgentTools
import org.rise.app.core.Clock
import org.rise.app.core.IdGenerator
import org.rise.app.core.prefixed
import org.rise.app.data.local.NeedEntity
import org.rise.app.data.local.RecommendationDao
import org.rise.app.data.local.RecommendationEntity
import org.rise.app.data.local.RecoveryActionEntity
import org.rise.app.data.local.RecoveryDependencyEntity
import org.rise.app.data.local.RecoveryGoalEntity
import org.rise.app.data.local.RecoveryPlanEntity
import org.rise.app.data.repository.AuditLogger
import org.rise.app.data.repository.CaseRepository
import org.rise.app.data.repository.MissionRepository
import org.rise.app.data.repository.ResourceRepository
import org.rise.app.data.repository.VolunteerRepository
import org.rise.app.domain.model.ActionStatus
import org.rise.app.domain.model.CaseStatus
import org.rise.app.domain.model.Provenance
import org.rise.app.domain.recovery.NextBestAction
import org.rise.app.domain.recovery.NextBestActionEngine
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

/**
 * The recovery agent as a real architectural component — NOT a single analyzeCase(text) call.
 *
 * It orchestrates staged responsibilities, each with least privilege:
 *   1. Intake       — minimize + sanitize the case (privacy choke point), audit what was sent.
 *   2. Needs        — model structures needs; persisted as unconfirmed for the seeker to correct.
 *   3. Planner      — model proposes a dependency-aware recovery plan; persisted + status-resolved.
 *   4. NBA          — a deterministic engine (not the model) picks the Next Best Action.
 *   5. Recommend    — model consults least-privilege tools for REAL candidates/resources, then a
 *                     traceable recommendation + a RECOMMENDED mission are created (human accepts).
 *
 * Every model call is resilient (falls back to the offline Mock) and every sensitive step is audited.
 */
class RecoveryAgentOrchestrator(
    private val agents: AgentProvider,
    private val caseRepository: CaseRepository,
    private val volunteerRepository: VolunteerRepository,
    private val resourceRepository: ResourceRepository,
    private val missionRepository: MissionRepository,
    private val recommendationDao: RecommendationDao,
    private val audit: AuditLogger,
    private val clock: Clock,
    private val ids: IdGenerator,
    private val json: Json = Json { ignoreUnknownKeys = true },
) {

    // --- Stage 1 + 2: intake & needs analysis ---

    suspend fun analyzeCase(
        caseId: String,
        strings: org.rise.app.core.i18n.Strings,
        hasPhoto: Boolean = false,
        hasAudioTranscript: Boolean = false,
    ): AgentRun<CaseUnderstanding> {
        val case = requireNotNull(caseRepository.getCase(caseId)) { "Case not found" }
        caseRepository.updateStatus(caseId, CaseStatus.ANALYZING)

        // PRIVACY CHOKE POINT: nothing reaches the model except the minimized, sanitized view.
        val minimized = CaseContextBuilder.build(case, case.approxLabel, hasPhoto, hasAudioTranscript)
        auditMinimization(caseId, minimized.report)

        val run = agents.run { it.analyzeSituation(minimized.view, strings) }
        val understanding = run.value

        // Persist needs as AI inferences, unconfirmed — the seeker will confirm/correct.
        val needs = understanding.needs.map { draft ->
            draft.toEntity(caseId)
        }
        caseRepository.replaceNeeds(caseId, needs)
        audit.log("AI_ANALYSIS", "case", caseId, actorRole = "agent",
            newState = "needs=${needs.size}", source = run.agentLabel,
            note = if (run.usedFallback) "fallback:${run.note}" else null)
        return run
    }

    private fun NeedDraft.toEntity(caseId: String): NeedEntity = NeedEntity(
        id = ids.prefixed("need"),
        caseId = caseId,
        category = category,
        title = title,
        description = description,
        priority = priority,
        quantity = quantity,
        unit = unit,
        provenance = Provenance.AI_INFERENCE,
        confidence = confidence,
        requiresHumanReview = requiresHumanReview,
        confirmedBySeeker = false,
        createdAt = clock.nowMillis(),
    )

    // --- Stage 3: recovery plan ---

    suspend fun generatePlan(caseId: String, strings: org.rise.app.core.i18n.Strings): AgentRun<Unit> {
        val case = requireNotNull(caseRepository.getCase(caseId)) { "Case not found" }
        val needs = caseRepository.getNeeds(caseId)
        // Prefer seeker-confirmed needs; fall back to all if none confirmed yet.
        val confirmed = needs.filter { it.confirmedBySeeker }.ifEmpty { needs }
        val minimized = CaseContextBuilder.build(case, case.approxLabel, hasPhoto = false, hasAudioTranscript = false)
        val drafts = confirmed.map { it.toDraft() }

        val run = agents.run { it.proposePlan(minimized.view, drafts, strings) }
        val plan = run.value

        // Map draft tempIds → real ids for goals, actions, dependencies.
        val planId = ids.prefixed("plan")
        val goalIdByTemp = plan.goals.associate { it.tempId to ids.prefixed("goal") }
        val actionIdByTemp = plan.actions.associate { it.tempId to ids.prefixed("action") }
        val needIdByCategory = needs.associateBy { it.category }

        val goalEntities = plan.goals.map {
            RecoveryGoalEntity(
                id = goalIdByTemp.getValue(it.tempId),
                planId = planId,
                title = it.title,
                icon = it.icon,
                orderIndex = plan.goals.indexOf(it),
            )
        }
        val actionEntities = plan.actions.mapIndexed { index, a ->
            RecoveryActionEntity(
                id = actionIdByTemp.getValue(a.tempId),
                planId = planId,
                goalId = goalIdByTemp[a.goalTempId] ?: goalEntities.first().id,
                needId = needIdByCategory[a.category]?.id,
                title = a.title,
                description = a.description,
                category = a.category,
                priority = a.priority,
                status = ActionStatus.BLOCKED,
                estimatedHours = a.estimatedHours,
                requiresProfessional = a.requiresProfessional,
                requiresHumanReview = a.requiresHumanReview,
                unlocksNote = a.unlocksNote,
                orderIndex = index,
            )
        }
        val deps = plan.actions.flatMap { a ->
            a.dependsOn.mapNotNull { depTemp ->
                val from = actionIdByTemp[a.tempId]
                val to = actionIdByTemp[depTemp]
                if (from != null && to != null) RecoveryDependencyEntity(from, to) else null
            }
        }

        caseRepository.persistPlan(
            RecoveryPlanEntity(planId, caseId, plan.summary, clock.nowMillis()),
            goalEntities, actionEntities, deps,
        )
        caseRepository.updateStatus(caseId, CaseStatus.ACTIVE)
        audit.log("AI_PLAN", "case", caseId, actorRole = "agent",
            newState = "goals=${goalEntities.size};actions=${actionEntities.size}", source = run.agentLabel,
            note = if (run.usedFallback) "fallback:${run.note}" else null)
        return AgentRun(Unit, run.agentLabel, run.usedFallback, run.note)
    }

    private fun NeedEntity.toDraft() = NeedDraft(
        category = category, title = title, description = description, priority = priority,
        provenance = org.rise.app.agent.AgentProvenance.OBSERVED,
        confidence = confidence, requiresHumanReview = requiresHumanReview,
        quantity = quantity, unit = unit,
    )

    // --- Stage 4: Next Best Action (deterministic engine, not the model) ---

    suspend fun computeNextBestAction(caseId: String, strings: org.rise.app.core.i18n.Strings): NextBestAction? {
        val case = caseRepository.getCase(caseId) ?: return null
        caseRepository.getPlan(caseId) ?: return null
        val actions = caseRepository.getActionsForCase(caseId)
        val deps = actions.map { it.id }.let { caseRepository.dependenciesFor(it) }
        return NextBestActionEngine.select(actions, deps, case.peopleInHousehold, strings)
    }

    // --- Stage 5: recommend volunteer/resources for an action, using least-privilege tools ---

    suspend fun recommendForAction(caseId: String, actionId: String, strings: org.rise.app.core.i18n.Strings): AgentRun<RecommendationEntity> {
        val case = requireNotNull(caseRepository.getCase(caseId))
        val minimized = CaseContextBuilder.build(case, case.approxLabel, hasPhoto = false, hasAudioTranscript = false)
        val tools = RepositoryAgentTools(
            scopedCaseId = caseId,
            caseRef = case.publicCode,
            caseRepository = caseRepository,
            volunteerRepository = volunteerRepository,
            resourceRepository = resourceRepository,
            strings = strings,
        )
        val run = agents.run { it.recommendForAction(minimized.view, actionId, tools, strings) }
        val draft: RecommendationDraft = run.value

        val entity = RecommendationEntity(
            recommendationId = draft.recommendationId,
            caseId = caseId,
            actionId = actionId,
            type = draft.type,
            subjectRef = draft.subjectRef,
            reason = draft.reason,
            confidence = draft.confidence,
            requiresHumanReview = draft.requiresHumanReview,
            evidenceJson = json.encodeToString(ListSerializer(String.serializer()), draft.evidence),
            generatedAt = draft.generatedAt,
            accepted = null,
        )
        recommendationDao.upsert(entity)
        audit.log("AI_RECOMMENDATION", "recommendation", entity.recommendationId, actorRole = "agent",
            newState = "confidence=${draft.confidence};review=${draft.requiresHumanReview}",
            source = run.agentLabel, note = "action=$actionId")

        // Create the RECOMMENDED mission so it surfaces in the suggested volunteer's feed.
        // Nothing is assigned — acceptance still required (and gated by the 2-mission rule).
        missionRepository.createRecommendation(caseId, actionId, draft.subjectRef, entity.recommendationId)
        return AgentRun(entity, run.agentLabel, run.usedFallback, run.note)
    }

    private suspend fun auditMinimization(caseId: String, report: MinimizationReport) {
        audit.log(
            action = "AI_DATA_MINIMIZATION",
            entityType = "case",
            entityId = caseId,
            actorRole = "system",
            newState = "redacted=${report.redactions.joinToString("|")};" +
                "injectionsNeutralized=${report.injectionMarkersNeutralized};" +
                "withheld=${report.fieldsWithheld.joinToString("|")}",
            note = "PII withheld from model",
        )
    }
}
