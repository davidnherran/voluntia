package org.rise.app.domain

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import org.rise.app.data.local.RecoveryActionEntity
import org.rise.app.data.local.ResourceEntity
import org.rise.app.data.local.VolunteerEntity
import org.rise.app.domain.matching.MatchingEngine
import org.rise.app.domain.matching.VolunteerMatchInput
import org.rise.app.domain.model.ActionStatus
import org.rise.app.domain.model.NeedCategory
import org.rise.app.domain.model.Priority
import org.rise.app.domain.model.ResourceStatus
import org.rise.app.domain.model.VerificationStatus
import org.rise.app.domain.model.VolunteerKind

class MatchingEngineTest {

    private val strings = org.rise.app.core.i18n.Strings(org.rise.app.core.AppLanguage.SPANISH)

    private fun action(category: NeedCategory, requiresProfessional: Boolean) = RecoveryActionEntity(
        id = "a", planId = "p", goalId = "g", needId = null, title = "t", description = "",
        category = category, priority = Priority.HIGH, status = ActionStatus.READY, estimatedHours = 4.0,
        requiresProfessional = requiresProfessional, requiresHumanReview = requiresProfessional,
        unlocksNote = null, orderIndex = 0,
    )

    private fun volunteer(
        id: String, kind: VolunteerKind, professionKey: String?, verification: VerificationStatus,
        skills: String,
    ) = VolunteerEntity(
        id = id, displayName = id, kind = kind, professionKey = professionKey, professionLabel = professionKey,
        verification = verification, skillsCsv = skills, city = "Bogotá", approxLat = 4.71, approxLng = -74.07,
        active = true, autoAssign = false, photoRef = null, bio = null, joinedAt = 0,
    )

    @Test
    fun `regulated work requires a verified matching professional`() {
        val electrical = action(NeedCategory.ELECTRICAL, requiresProfessional = true)
        val unverified = VolunteerMatchInput(
            volunteer("v1", VolunteerKind.PROFESSIONAL, "electrician_certified", VerificationStatus.PENDING, "ELECTRICAL"),
            activeMissionCount = 0, missionsCompleted = 3,
        )
        val verified = VolunteerMatchInput(
            volunteer("v2", VolunteerKind.PROFESSIONAL, "electrician_certified", VerificationStatus.VERIFIED, "ELECTRICAL"),
            activeMissionCount = 0, missionsCompleted = 3,
        )
        val ranked = MatchingEngine.rankVolunteers(electrical, listOf(unverified, verified), 4.71, -74.07, strings)

        val v1 = ranked.first { it.volunteer.id == "v1" }
        val v2 = ranked.first { it.volunteer.id == "v2" }
        assertThat(v1.eligible).isFalse()
        assertThat(v1.ineligibleReason).contains("verificado")
        assertThat(v2.eligible).isTrue()
        // The eligible, verified professional ranks first.
        assertThat(ranked.first().volunteer.id).isEqualTo("v2")
    }

    @Test
    fun `a volunteer at the two-active-mission cap is ineligible`() {
        val cleanup = action(NeedCategory.CLEANUP, requiresProfessional = false)
        val atCap = VolunteerMatchInput(
            volunteer("v", VolunteerKind.COLLABORATOR, "cleaner", VerificationStatus.UNVERIFIED, "CLEANUP"),
            activeMissionCount = 2, missionsCompleted = 5,
        )
        val candidate = MatchingEngine.rankVolunteers(cleanup, listOf(atCap), 4.71, -74.07, strings).single()
        assertThat(candidate.eligible).isFalse()
        assertThat(candidate.ineligibleReason).contains("2 misiones activas")
    }

    @Test
    fun `incompatible volunteers are filtered out entirely`() {
        val medical = action(NeedCategory.MEDICAL, requiresProfessional = true)
        val driver = VolunteerMatchInput(
            volunteer("v", VolunteerKind.COLLABORATOR, "driver", VerificationStatus.UNVERIFIED, "LOGISTICS"),
            activeMissionCount = 0, missionsCompleted = 0,
        )
        assertThat(MatchingEngine.rankVolunteers(medical, listOf(driver), 4.71, -74.07, strings)).isEmpty()
    }

    @Test
    fun `resources are matched by category and quantity coverage`() {
        val resources = listOf(
            ResourceEntity("r1", "Ana", NeedCategory.MATERIALS, "Baldosa", 3.0, "m²", 4.71, -74.07, "Bogotá", ResourceStatus.AVAILABLE, null, 0),
            ResourceEntity("r2", "Leo", NeedCategory.ELECTRICAL, "Cable", 10.0, "m", 4.71, -74.07, "Bogotá", ResourceStatus.AVAILABLE, null, 0),
        )
        val matches = MatchingEngine.rankResources(NeedCategory.MATERIALS, requiredQuantity = 3.0, resources, 4.71, -74.07, strings)
        assertThat(matches).hasSize(1)
        assertThat(matches.single().resource.id).isEqualTo("r1")
        assertThat(matches.single().reasons.any { it.contains("Cubre la cantidad") }).isTrue()
    }
}
