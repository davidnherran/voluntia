package org.rise.app.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.rise.app.data.local.MissionEntity
import org.rise.app.domain.badges.BadgeContext
import org.rise.app.domain.badges.BadgeEngine
import org.rise.app.domain.impact.ImpactCalculator
import org.rise.app.domain.impact.ProfessionRates
import org.rise.app.domain.model.ImpactStats
import org.rise.app.domain.model.MissionStatus
import org.rise.app.domain.model.VerificationStatus
import org.rise.app.domain.reputation.ReputationEngine
import org.rise.app.domain.reputation.ReputationSignals

class ImpactBadgesTest {

    private fun mission(hours: Double, people: Int, rate: Long, status: MissionStatus) = MissionEntity(
        id = "m", caseId = "c", actionId = "a", volunteerId = "v", status = status, recommendationId = null,
        offeredAt = 0, acceptedAt = 0, startedAt = 0, completedAt = 0, hoursLogged = hours,
        ratePerHourCopSnapshot = rate, peopleImpactedSnapshot = people, note = null,
    )

    @Test
    fun `impact sums only completed and validated missions, using rate snapshots`() {
        val missions = listOf(
            mission(6.0, 4, 100_000, MissionStatus.COMPLETED),
            mission(4.0, 3, 100_000, MissionStatus.VALIDATED),
            mission(9.0, 9, 100_000, MissionStatus.IN_PROGRESS), // not counted
        )
        val stats = ImpactCalculator.compute(missions)
        assertThat(stats.hoursDonated).isEqualTo(10.0)
        assertThat(stats.peopleImpacted).isEqualTo(7)
        assertThat(stats.missionsCompleted).isEqualTo(2)
        assertThat(stats.estimatedValueCop).isEqualTo(1_000_000L)
    }

    @Test
    fun `estimated value uses the profession reference rate`() {
        val architectRate = ProfessionRates.rateFor("architect")
        assertThat(ImpactCalculator.estimateValueCop("architect", 10.0)).isEqualTo(architectRate * 10)
        // Unknown profession falls back to the default rate, never zero/arbitrary.
        assertThat(ImpactCalculator.estimateValueCop(null, 5.0))
            .isEqualTo(ProfessionRates.DEFAULT_RATE_COP * 5)
    }

    @Test
    fun `badges unlock at thresholds and newlyEarned excludes already-owned`() {
        val ctx = BadgeContext(
            stats = ImpactStats(hoursDonated = 12.0, peopleImpacted = 11, missionsCompleted = 5, estimatedValueCop = 1_200_000),
            verification = VerificationStatus.VERIFIED,
        )
        val earned = BadgeEngine.earnedKeys(ctx)
        assertThat(earned).containsAtLeast("first_mission", "hours_10", "people_10", "verified_professional", "volunteer")

        val newly = BadgeEngine.newlyEarned(ctx, previouslyEarned = setOf("first_mission", "hours_10")).map { it.key }
        assertThat(newly).contains("volunteer")
        assertThat(newly).doesNotContain("first_mission")
    }

    @Test
    fun `reputation reflects completion, cancellations and verification`() {
        val strong = ReputationEngine.evaluate(
            ReputationSignals(missionsAccepted = 10, missionsCompleted = 10, cancellations = 0,
                avgResponseMinutes = 10, avgRating = 4.8f, verification = VerificationStatus.VERIFIED),
        )
        val weak = ReputationEngine.evaluate(
            ReputationSignals(missionsAccepted = 10, missionsCompleted = 3, cancellations = 5,
                avgResponseMinutes = 2000, avgRating = 2.5f, verification = VerificationStatus.UNVERIFIED),
        )
        assertThat(strong.score).isGreaterThan(weak.score)
        assertThat(strong.score).isIn(com.google.common.collect.Range.closed(85, 100))
        assertThat(strong.tierLabel).isEqualTo("Muy confiable")
    }
}
