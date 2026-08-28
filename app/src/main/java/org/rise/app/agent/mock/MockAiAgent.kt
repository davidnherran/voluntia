package org.rise.app.agent.mock

import org.rise.app.agent.AgentCaseView
import org.rise.app.agent.AgentProvenance
import org.rise.app.agent.AiAgent
import org.rise.app.agent.CaseUnderstanding
import org.rise.app.agent.FollowUpQuestion
import org.rise.app.agent.NeedDraft
import org.rise.app.agent.PlanActionDraft
import org.rise.app.agent.PlanGoalDraft
import org.rise.app.agent.RecommendationDraft
import org.rise.app.agent.RecoveryPlanDraft
import org.rise.app.agent.tools.AgentToolPort
import org.rise.app.core.Clock
import org.rise.app.core.IdGenerator
import org.rise.app.core.i18n.Strings
import org.rise.app.core.i18n.goalEssentials
import org.rise.app.core.i18n.goalHousing
import org.rise.app.core.i18n.goalLegal
import org.rise.app.core.i18n.goalWellbeing
import org.rise.app.core.i18n.needDescription
import org.rise.app.core.i18n.needTitle
import org.rise.app.core.i18n.planSummary
import org.rise.app.core.i18n.qHabitable
import org.rise.app.core.i18n.qMaterialArea
import org.rise.app.core.i18n.recNoEligible
import org.rise.app.core.i18n.recRecommend
import org.rise.app.core.i18n.restatedEmpty
import org.rise.app.core.i18n.restatedFooter
import org.rise.app.core.i18n.restatedHeader
import org.rise.app.core.i18n.safetyNote
import org.rise.app.core.i18n.unlocksElectrical
import org.rise.app.core.i18n.unlocksMaterials
import org.rise.app.core.i18n.unlocksRoofing
import org.rise.app.core.i18n.unlocksStructural
import org.rise.app.core.prefixed
import org.rise.app.domain.model.NeedCategory
import org.rise.app.domain.model.Priority

/**
 * Deterministic, fully-offline stand-in for the LLM. It is NOT a throwaway stub: it performs real
 * keyword comprehension and builds a dependency-aware plan, so the golden path is demonstrable with
 * no network and no API key. All emitted text comes from the bilingual [Strings] catalogue, so the
 * Mock honours the selected language just like the real agent.
 */
class MockAiAgent(
    private val clock: Clock,
    private val ids: IdGenerator,
) : AiAgent {

    override val label: String = "Asistente local (offline)"
    override val isRemote: Boolean = false

    private data class Rule(
        val keywords: List<String>,
        val category: NeedCategory,
        val priority: Priority,
        val requiresHumanReview: Boolean,
        val requiresProfessional: Boolean,
        val estimatedHours: Double,
    )

    private val rules = listOf(
        Rule(listOf("estructura", "derrumb", "colaps", "grieta", "pared", "muro", "casa", "vivienda",
            "hogar", "habitación", "habitacion", "perdí mi", "perdi mi", "structural", "collaps", "crack", "wall", "house", "home", "room"),
            NeedCategory.STRUCTURAL, Priority.CRITICAL, true, true, 3.0),
        Rule(listOf("techo", "tejado", "cubierta", "roof"),
            NeedCategory.ROOFING, Priority.HIGH, false, false, 12.0),
        Rule(listOf("electric", "luz", "energía", "energia", "corriente", "cableado", "cable", "power", "electricity"),
            NeedCategory.ELECTRICAL, Priority.HIGH, true, true, 6.0),
        Rule(listOf("agua", "inund", "saneamiento", "potable", "tubería", "tuberia", "water", "flood", "sanitation"),
            NeedCategory.WATER, Priority.HIGH, false, false, 5.0),
        Rule(listOf("comida", "aliment", "hambre", "mercado", "food", "hunger", "meal"),
            NeedCategory.FOOD, Priority.HIGH, false, false, 2.0),
        Rule(listOf("herid", "enferm", "médic", "medic", "dolor", "síntoma", "sintoma", "sangr", "injur", "sick", "pain", "symptom", "bleed"),
            NeedCategory.MEDICAL, Priority.CRITICAL, true, true, 2.0),
        Rule(listOf("triste", "ansiedad", "miedo", "duelo", "psic", "trauma", "perdí a", "perdi a", "falleci",
            "anxiety", "fear", "grief", "psycholog", "lost my", "died"),
            NeedCategory.MENTAL_HEALTH, Priority.MEDIUM, true, true, 2.0),
        Rule(listOf("documento", "legal", "abogad", "escritura", "título", "titulo", "seguro", "lawyer", "deed", "insurance", "document"),
            NeedCategory.LEGAL, Priority.MEDIUM, true, true, 3.0),
        Rule(listOf("baldosa", "cemento", "ladrillo", "pintura", "material", "arena", "teja", "tile", "cement", "brick", "paint", "sand"),
            NeedCategory.MATERIALS, Priority.MEDIUM, false, false, 1.0),
        Rule(listOf("limpiar", "escombro", "remoción", "remocion", "barro", "lodo", "clean", "debris", "mud", "rubble"),
            NeedCategory.CLEANUP, Priority.MEDIUM, false, false, 4.0),
        Rule(listOf("transport", "mover", "llevar", "logíst", "logist", "move", "carry", "deliver"),
            NeedCategory.LOGISTICS, Priority.LOW, false, false, 3.0),
    )

    override suspend fun analyzeSituation(view: AgentCaseView, strings: Strings): CaseUnderstanding {
        val text = view.sanitizedNarrative.lowercase()
        val matched = rules.filter { rule -> rule.keywords.any { text.contains(it) } }
            .distinctBy { it.category }

        val needs = matched.map { rule ->
            NeedDraft(
                category = rule.category,
                title = strings.needTitle(rule.category),
                description = strings.needDescription(rule.category),
                priority = rule.priority,
                provenance = AgentProvenance.AI_INFERENCE,
                confidence = if (rule.category.regulated) 0.6f else 0.72f,
                requiresHumanReview = rule.requiresHumanReview,
            )
        }

        val restated = buildRestated(needs, strings)
        val questions = buildQuestions(matched, strings)
        val safety = matched.filter { it.requiresHumanReview }
            .map { strings.safetyNote(strings.needTitle(it.category)) }

        return CaseUnderstanding(restated, needs, questions, safety)
    }

    private fun buildRestated(needs: List<NeedDraft>, strings: Strings): String {
        if (needs.isEmpty()) return strings.restatedEmpty()
        val list = needs.joinToString("") { "\n• ${it.title}" }
        return "${strings.restatedHeader()}$list\n\n${strings.restatedFooter()}"
    }

    private fun buildQuestions(matched: List<Rule>, strings: Strings): List<FollowUpQuestion> {
        val q = mutableListOf<FollowUpQuestion>()
        if (matched.any { it.category == NeedCategory.STRUCTURAL || it.category == NeedCategory.ROOFING }) {
            q += FollowUpQuestion(ids.prefixed("q"), strings.qHabitable(), NeedCategory.SHELTER)
        }
        if (matched.any { it.category == NeedCategory.MATERIALS || it.category == NeedCategory.ROOFING }) {
            q += FollowUpQuestion(ids.prefixed("q"), strings.qMaterialArea(), NeedCategory.MATERIALS)
        }
        return q.take(2)
    }

    override suspend fun proposePlan(view: AgentCaseView, needs: List<NeedDraft>, strings: Strings): RecoveryPlanDraft {
        val housing = setOf(NeedCategory.STRUCTURAL, NeedCategory.ROOFING, NeedCategory.ELECTRICAL,
            NeedCategory.WATER, NeedCategory.SHELTER, NeedCategory.MATERIALS, NeedCategory.CLEANUP)
        val wellbeing = setOf(NeedCategory.MEDICAL, NeedCategory.MENTAL_HEALTH)
        val essentials = setOf(NeedCategory.FOOD, NeedCategory.LOGISTICS)
        val legal = setOf(NeedCategory.LEGAL)

        val goals = mutableListOf<PlanGoalDraft>()
        fun goal(id: String, title: String, icon: String) = PlanGoalDraft(id, title, icon).also { goals += it }
        // Icon field stores a stable KEY (resolved to a Material icon in the UI), never an emoji.
        val housingGoal = if (needs.any { it.category in housing }) goal("g_housing", strings.goalHousing(), "housing") else null
        val wellbeingGoal = if (needs.any { it.category in wellbeing }) goal("g_wellbeing", strings.goalWellbeing(), "wellbeing") else null
        val essentialsGoal = if (needs.any { it.category in essentials }) goal("g_essentials", strings.goalEssentials(), "essentials") else null
        val legalGoal = if (needs.any { it.category in legal }) goal("g_legal", strings.goalLegal(), "legal") else null

        val actions = mutableListOf<PlanActionDraft>()
        val byCategory = mutableMapOf<NeedCategory, String>()

        fun addAction(need: NeedDraft, goalId: String, dependsOn: List<String>, unlocks: String?) {
            val rule = rules.firstOrNull { it.category == need.category }
            val tempId = "a_${need.category.name.lowercase()}"
            byCategory[need.category] = tempId
            actions += PlanActionDraft(
                tempId = tempId,
                goalTempId = goalId,
                category = need.category,
                title = need.title,
                description = need.description,
                priority = need.priority,
                estimatedHours = rule?.estimatedHours ?: 3.0,
                requiresProfessional = rule?.requiresProfessional ?: false,
                requiresHumanReview = need.requiresHumanReview,
                dependsOn = dependsOn,
                unlocksNote = unlocks,
            )
        }

        needs.filter { it.category in housing }.forEach { need ->
            val goalId = housingGoal!!.tempId
            when (need.category) {
                NeedCategory.STRUCTURAL -> addAction(need, goalId, emptyList(), strings.unlocksStructural())
                NeedCategory.MATERIALS -> addAction(need, goalId, emptyList(), strings.unlocksMaterials())
                NeedCategory.ROOFING -> addAction(need, goalId,
                    listOfNotNull(byCategory[NeedCategory.STRUCTURAL], byCategory[NeedCategory.MATERIALS]),
                    strings.unlocksRoofing())
                NeedCategory.ELECTRICAL -> addAction(need, goalId,
                    listOfNotNull(byCategory[NeedCategory.STRUCTURAL]), strings.unlocksElectrical())
                else -> addAction(need, goalId, emptyList(), null)
            }
        }
        needs.filter { it.category in wellbeing }.forEach { addAction(it, wellbeingGoal!!.tempId, emptyList(), null) }
        needs.filter { it.category in essentials }.forEach { addAction(it, essentialsGoal!!.tempId, emptyList(), null) }
        needs.filter { it.category in legal }.forEach { addAction(it, legalGoal!!.tempId, emptyList(), null) }

        return RecoveryPlanDraft(strings.planSummary(goals.size, actions.size), goals, actions)
    }

    override suspend fun recommendForAction(
        view: AgentCaseView,
        actionRef: String,
        tools: AgentToolPort,
        strings: Strings,
    ): RecommendationDraft {
        val candidates = tools.findCandidateVolunteers(actionRef)
        val resources = tools.findCompatibleResources(actionRef)
        val topEligible = candidates.firstOrNull { it.eligible }

        val evidence = buildList {
            candidates.take(3).forEach { add("${it.roleLabel} · ${it.distanceBucket} · score ${it.matchScore}") }
            resources.take(2).forEach { add("${it.title} (${it.quantity} ${it.unit}) · ${it.distanceBucket}") }
        }

        return if (topEligible != null) {
            RecommendationDraft(
                recommendationId = ids.prefixed("rec"), type = "VOLUNTEER_MATCH",
                subjectRef = topEligible.volunteerRef,
                reason = strings.recRecommend(
                    topEligible.roleLabel, topEligible.distanceBucket,
                    resources.isNotEmpty(), resources.firstOrNull()?.title,
                ),
                confidence = (0.55f + topEligible.matchScore.coerceAtMost(80) / 200f).coerceIn(0.5f, 0.9f),
                requiresHumanReview = !topEligible.verified,
                evidence = evidence, generatedAt = clock.nowMillis(),
            )
        } else {
            RecommendationDraft(
                recommendationId = ids.prefixed("rec"), type = "VOLUNTEER_MATCH", subjectRef = null,
                reason = strings.recNoEligible(), confidence = 0.4f, requiresHumanReview = true,
                evidence = evidence, generatedAt = clock.nowMillis(),
            )
        }
    }
}
