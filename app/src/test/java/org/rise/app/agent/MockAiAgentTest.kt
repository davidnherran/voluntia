package org.rise.app.agent

import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import org.junit.Test
import org.rise.app.agent.mock.MockAiAgent
import org.rise.app.core.AppLanguage
import org.rise.app.core.i18n.Strings
import org.rise.app.domain.model.NeedCategory
import org.rise.app.fixedClock
import org.rise.app.seqIds

class MockAiAgentTest {

    private val agent = MockAiAgent(fixedClock(), seqIds())
    private val strings = Strings(AppLanguage.SPANISH)

    private fun view(text: String) = AgentCaseView(
        caseRef = "RISE-100",
        sanitizedNarrative = text,
        coarseLocality = "Zona centro",
        peopleInHousehold = 4,
        hasVulnerableMembers = true,
        hasPhoto = false,
        hasAudioTranscript = false,
    )

    @Test
    fun `structures the example earthquake case into the expected needs`() = runTest {
        val understanding = agent.analyzeSituation(view("Durante el terremoto perdí parte de mi casa. Se cayó parte del techo, no tenemos electricidad y necesito reparar una habitación."), strings)
        val categories = understanding.needs.map { it.category }.toSet()
        assertThat(categories).containsAtLeast(
            NeedCategory.STRUCTURAL, NeedCategory.ROOFING, NeedCategory.ELECTRICAL,
        )
    }

    @Test
    fun `regulated needs are flagged for human review and never asserted as fact`() = runTest {
        val understanding = agent.analyzeSituation(view("Se cayó parte del techo y no hay electricidad."), strings)
        val electrical = understanding.needs.first { it.category == NeedCategory.ELECTRICAL }
        assertThat(electrical.requiresHumanReview).isTrue()
        // Provenance is inference, never observed-as-fact.
        assertThat(electrical.provenance).isEqualTo(AgentProvenance.AI_INFERENCE)
    }

    @Test
    fun `plan wires electrical and roofing to depend on the structural evaluation`() = runTest {
        val needs = agent.analyzeSituation(view("Daño estructural en la casa, techo caído y sin electricidad."), strings).needs
        val plan = agent.proposePlan(view("..."), needs, strings)

        val structural = plan.actions.first { it.category == NeedCategory.STRUCTURAL }
        val electrical = plan.actions.first { it.category == NeedCategory.ELECTRICAL }
        val roofing = plan.actions.first { it.category == NeedCategory.ROOFING }

        assertThat(electrical.dependsOn).contains(structural.tempId)
        assertThat(roofing.dependsOn).contains(structural.tempId)
        assertThat(plan.goals).isNotEmpty()
    }
}
