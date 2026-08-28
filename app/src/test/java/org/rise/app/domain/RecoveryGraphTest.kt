package org.rise.app.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.rise.app.data.local.RecoveryActionEntity
import org.rise.app.data.local.RecoveryDependencyEntity
import org.rise.app.domain.model.ActionStatus
import org.rise.app.domain.model.NeedCategory
import org.rise.app.domain.model.Priority
import org.rise.app.domain.recovery.DependencyResolver
import org.rise.app.domain.recovery.NextBestActionEngine

class RecoveryGraphTest {

    private val strings = org.rise.app.core.i18n.Strings(org.rise.app.core.AppLanguage.SPANISH)

    private fun action(
        id: String,
        category: NeedCategory = NeedCategory.MATERIALS,
        priority: Priority = Priority.MEDIUM,
        status: ActionStatus = ActionStatus.BLOCKED,
    ) = RecoveryActionEntity(
        id = id, planId = "p", goalId = "g", needId = null, title = id, description = "",
        category = category, priority = priority, status = status, estimatedHours = 2.0,
        requiresProfessional = false, requiresHumanReview = false, unlocksNote = null, orderIndex = 0,
    )

    @Test
    fun `action with no dependencies is READY`() {
        val actions = listOf(action("a"))
        val statuses = DependencyResolver.resolveStatuses(actions, emptyList())
        assertThat(statuses["a"]).isEqualTo(ActionStatus.READY)
    }

    @Test
    fun `dependent action is BLOCKED until its prerequisite is DONE`() {
        val eval = action("eval", status = ActionStatus.READY)
        val elec = action("elec")
        val deps = listOf(RecoveryDependencyEntity("elec", "eval"))

        var statuses = DependencyResolver.resolveStatuses(listOf(eval, elec), deps)
        assertThat(statuses["elec"]).isEqualTo(ActionStatus.BLOCKED)

        val evalDone = eval.copy(status = ActionStatus.DONE)
        statuses = DependencyResolver.resolveStatuses(listOf(evalDone, elec), deps)
        assertThat(statuses["elec"]).isEqualTo(ActionStatus.READY)
    }

    @Test
    fun `unlockedBy reports actions freed by completing one`() {
        val eval = action("eval", status = ActionStatus.READY)
        val elec = action("elec")
        val roof = action("roof")
        val deps = listOf(
            RecoveryDependencyEntity("elec", "eval"),
            RecoveryDependencyEntity("roof", "eval"),
        )
        val unlocked = DependencyResolver.unlockedBy("eval", listOf(eval, elec, roof), deps).map { it.id }
        assertThat(unlocked).containsExactly("elec", "roof")
    }

    @Test
    fun `next best action prefers the one that unblocks the most, and is explainable`() {
        // eval (critical) unblocks 2; cleanup (medium) unblocks none.
        val eval = action("eval", NeedCategory.STRUCTURAL, Priority.CRITICAL, ActionStatus.READY)
        val cleanup = action("cleanup", NeedCategory.CLEANUP, Priority.MEDIUM, ActionStatus.READY)
        val elec = action("elec", NeedCategory.ELECTRICAL)
        val roof = action("roof", NeedCategory.ROOFING)
        val deps = listOf(
            RecoveryDependencyEntity("elec", "eval"),
            RecoveryDependencyEntity("roof", "eval"),
        )
        val nba = NextBestActionEngine.select(listOf(eval, cleanup, elec, roof), deps, peopleInHousehold = 4, strings)
        assertThat(nba).isNotNull()
        assertThat(nba!!.action.id).isEqualTo("eval")
        assertThat(nba.unlocks.map { it.id }).containsExactly("elec", "roof")
        assertThat(nba.reasons).isNotEmpty()
        assertThat(nba.confidence).isIn(com.google.common.collect.Range.closed(0.5f, 0.9f))
    }

    @Test
    fun `no ready actions yields no next best action`() {
        val blocked = action("x", status = ActionStatus.BLOCKED)
        val deps = listOf(RecoveryDependencyEntity("x", "missing"))
        assertThat(NextBestActionEngine.select(listOf(blocked), deps, 1, strings)).isNull()
    }
}
