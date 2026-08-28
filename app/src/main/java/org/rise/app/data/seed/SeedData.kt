package org.rise.app.data.seed

import org.rise.app.AppContainer
import org.rise.app.core.prefixed
import org.rise.app.domain.impact.ProfessionRates
import org.rise.app.domain.model.ActionStatus
import org.rise.app.domain.model.CaseStatus
import org.rise.app.domain.model.NeedCategory
import org.rise.app.domain.model.Priority
import org.rise.app.domain.model.Provenance
import org.rise.app.domain.model.VerificationStatus
import org.rise.app.domain.model.VolunteerKind
import org.rise.app.data.local.NeedEntity
import org.rise.app.data.local.RecoveryActionEntity
import org.rise.app.data.local.RecoveryGoalEntity
import org.rise.app.data.local.RecoveryPlanEntity
import org.rise.app.data.local.VolunteerEntity

/**
 * One-time demo seeding. Populates volunteers, donated resources, and a real demo case that is run
 * THROUGH the actual agent pipeline (analyze → confirm → plan → recommend), so the volunteer feed
 * and a live recovery plan exist on first launch. Also gives the device owner a real impact history.
 *
 * Idempotent: skips entirely if volunteers already exist.
 */
class SeedData(private val c: AppContainer) {

    // Approx city-centre reference; coordinates are coarse and only used for proximity.
    private val baseLat = 4.7110
    private val baseLng = -74.0721

    suspend fun seedIfEmpty() {
        if (c.volunteerRepository.allVolunteers().isNotEmpty()) return
        val now = c.clock.nowMillis()

        seedVolunteers(now)
        seedResources()
        seedImpactHistory(now)
        seedNeedCases(now)
    }

    private suspend fun seedVolunteers(now: Long) {
        val me = VolunteerEntity(
            id = c.currentVolunteerId, displayName = "Tú", kind = VolunteerKind.PROFESSIONAL,
            professionKey = "architect", professionLabel = "Arquitecto/a",
            verification = VerificationStatus.VERIFIED,
            skillsCsv = "STRUCTURAL,ROOFING,SHELTER", city = "Bogotá",
            approxLat = baseLat, approxLng = baseLng, active = true, autoAssign = false,
            photoRef = null, bio = "Arquitecto/a voluntario/a en RISE.", joinedAt = now - 90L * 86_400_000,
        )
        val others = listOf(
            VolunteerEntity("vol_elec", "Carlos", VolunteerKind.PROFESSIONAL, "electrician_certified",
                "Electricista certificado/a", VerificationStatus.VERIFIED, "ELECTRICAL", "Bogotá",
                baseLat + 0.004, baseLng - 0.003, true, false, null, null, now - 60L * 86_400_000),
            VolunteerEntity("vol_master", "Diego", VolunteerKind.COLLABORATOR, "master_builder",
                "Maestro/a de obra", VerificationStatus.UNVERIFIED, "ROOFING,STRUCTURAL,MATERIALS", "Bogotá",
                baseLat - 0.006, baseLng + 0.004, true, true, null, null, now - 40L * 86_400_000),
            VolunteerEntity("vol_driver", "Marta", VolunteerKind.COLLABORATOR, "driver",
                "Transporte", VerificationStatus.UNVERIFIED, "LOGISTICS,MATERIALS", "Bogotá",
                baseLat + 0.009, baseLng - 0.009, true, true, null, null, now - 30L * 86_400_000),
            VolunteerEntity("vol_psy", "Lucía", VolunteerKind.PROFESSIONAL, "psychologist",
                "Psicólogo/a", VerificationStatus.VERIFIED, "MENTAL_HEALTH", "Bogotá",
                baseLat - 0.011, baseLng - 0.012, true, false, null, null, now - 20L * 86_400_000),
        )
        (listOf(me) + others).forEach { c.volunteerRepository.upsert(it) }
    }

    private suspend fun seedResources() {
        c.resourceRepository.add("Ana", NeedCategory.MATERIALS, "Baldosa cerámica", 3.0, "m²",
            baseLat + 0.005, baseLng + 0.005, "Bogotá", "Me sobró de una remodelación.")
        c.resourceRepository.add("Jorge", NeedCategory.ELECTRICAL, "Cable eléctrico", 10.0, "m",
            baseLat - 0.003, baseLng + 0.002, "Bogotá", "Cable nuevo, calibre 12.")
        c.resourceRepository.add("Sofía", NeedCategory.MATERIALS, "Tejas de barro", 20.0, "unid",
            baseLat + 0.012, baseLng - 0.004, "Bogotá", null)
        c.resourceRepository.add("Pedro", NeedCategory.MATERIALS, "Cemento gris", 5.0, "bulto",
            baseLat - 0.008, baseLng - 0.001, "Bogotá", null)
    }

    private suspend fun seedImpactHistory(now: Long) {
        val rate = ProfessionRates.rateFor("architect")
        val day = 86_400_000L
        // Four completed interventions → real hours, people impacted, value, and several badges.
        c.missionRepository.insertHistorical(c.currentVolunteerId, "seed_hist", "seed_a1", 6.0, 4, rate, now - 20 * day)
        c.missionRepository.insertHistorical(c.currentVolunteerId, "seed_hist", "seed_a2", 8.5, 5, rate, now - 14 * day)
        c.missionRepository.insertHistorical(c.currentVolunteerId, "seed_hist", "seed_a3", 4.0, 3, rate, now - 7 * day)
        c.missionRepository.insertHistorical(c.currentVolunteerId, "seed_hist", "seed_a4", 3.0, 2, rate, now - 2 * day)
        c.volunteerRepository.recomputeDerived(c.currentVolunteerId)
    }

    /** Four distinct community cases (four different people) so the volunteer feed is rich and varied. */
    private suspend fun seedNeedCases(now: Long) {
        val s = org.rise.app.core.i18n.Strings.of(c.preferences.language.value)

        seedNeedCase(
            now, seeker = "Rosa", people = 4, vulnerable = true,
            situation = "Durante el sismo se derrumbó un muro de carga de mi casa y hay grietas en el resto.",
            category = NeedCategory.STRUCTURAL, needTitle = "Evaluación estructural",
            actionTitle = "Inspeccionar el muro derrumbado",
            actionDesc = "Revisar el muro caído y las grietas para determinar si la vivienda es segura para habitar.",
            priority = Priority.CRITICAL, hours = 3.0, requiresProfessional = true,
            goalTitle = "Vivienda segura", goalIcon = "housing", locality = s.areaCentral, latOff = 0.002, lngOff = -0.002,
        )
        seedNeedCase(
            now, seeker = "Julián", people = 3, vulnerable = false,
            situation = "La tormenta arrancó buena parte del techo y entra agua cuando llueve.",
            category = NeedCategory.ROOFING, needTitle = "Reparación de techo",
            actionTitle = "Reparar el techo dañado por la tormenta",
            actionDesc = "Cubrir y reparar la sección del techo arrancada para frenar filtraciones antes de la próxima lluvia.",
            priority = Priority.HIGH, hours = 5.0, requiresProfessional = false,
            goalTitle = "Vivienda segura", goalIcon = "housing", locality = s.areaNorth, latOff = 0.006, lngOff = 0.004,
        )
        seedNeedCase(
            now, seeker = "Valentina", people = 5, vulnerable = true,
            situation = "La inundación dejó la planta baja con agua estancada y todo húmedo.",
            category = NeedCategory.WATER, needTitle = "Achicar agua estancada",
            actionTitle = "Achicar y secar el agua de la inundación",
            actionDesc = "Extraer el agua estancada y secar los espacios para evitar hongos y daños mayores.",
            priority = Priority.HIGH, hours = 4.0, requiresProfessional = false,
            goalTitle = "Servicios esenciales", goalIcon = "essentials", locality = s.areaCentral, latOff = -0.005, lngOff = 0.003,
        )
        seedNeedCase(
            now, seeker = "Héctor", people = 2, vulnerable = false,
            situation = "Mi perro se fracturó una pata cuando cayó un muro durante el sismo y necesita un veterinario.",
            category = NeedCategory.OTHER, needTitle = "Atención veterinaria",
            actionTitle = "Atención veterinaria: perrito con pata fracturada",
            actionDesc = "Trasladar y atender al perro con la pata fracturada; requiere valoración de un veterinario.",
            priority = Priority.HIGH, hours = 2.0, requiresProfessional = false,
            goalTitle = "Bienestar", goalIcon = "wellbeing", locality = s.areaNorth, latOff = 0.009, lngOff = -0.007,
        )
    }

    @Suppress("LongParameterList")
    private suspend fun seedNeedCase(
        now: Long, seeker: String, people: Int, vulnerable: Boolean, situation: String,
        category: NeedCategory, needTitle: String, actionTitle: String, actionDesc: String,
        priority: Priority, hours: Double, requiresProfessional: Boolean,
        goalTitle: String, goalIcon: String, locality: String, latOff: Double, lngOff: Double,
    ) {
        val caseId = c.caseRepository.createCase(
            situationText = situation, seekerDisplayName = seeker, peopleInHousehold = people,
            hasVulnerableMembers = vulnerable, approxLat = baseLat + latOff, approxLng = baseLng + lngOff,
            approxLabel = locality,
        )
        val need = NeedEntity(
            id = c.ids.prefixed("need"), caseId = caseId, category = category, title = needTitle,
            description = actionDesc, priority = priority, quantity = null, unit = null,
            provenance = Provenance.OBSERVED, confidence = 0.95f, requiresHumanReview = requiresProfessional,
            confirmedBySeeker = true, createdAt = now,
        )
        c.caseRepository.replaceNeeds(caseId, listOf(need))
        val planId = c.ids.prefixed("plan")
        val goalId = c.ids.prefixed("goal")
        val actionId = c.ids.prefixed("action")
        val plan = RecoveryPlanEntity(planId, caseId, goalTitle, now)
        val goal = RecoveryGoalEntity(goalId, planId, goalTitle, goalIcon, 0)
        val action = RecoveryActionEntity(
            id = actionId, planId = planId, goalId = goalId, needId = need.id, title = actionTitle,
            description = actionDesc, category = category, priority = priority, status = ActionStatus.BLOCKED,
            estimatedHours = hours, requiresProfessional = requiresProfessional,
            requiresHumanReview = requiresProfessional, unlocksNote = null, orderIndex = 0,
        )
        // No dependencies → the resolver promotes the action to READY, so it surfaces in the feed.
        c.caseRepository.persistPlan(plan, listOf(goal), listOf(action), emptyList())
        c.caseRepository.updateStatus(caseId, CaseStatus.ACTIVE)
        c.signalPublisher.publishCaseSignal(caseId)
    }
}
