package org.rise.app.domain.impact

import org.rise.app.data.local.MissionEntity
import org.rise.app.domain.model.ImpactStats
import org.rise.app.domain.model.MissionStatus
import kotlin.math.roundToLong

/**
 * Derives a volunteer's impact from their completed missions. Pure and deterministic so it
 * is fully unit-tested. The estimated value uses the per-mission rate snapshot, so a rate
 * change never rewrites history.
 */
object ImpactCalculator {

    private val COUNTED = setOf(MissionStatus.COMPLETED, MissionStatus.VALIDATED)

    fun compute(missions: List<MissionEntity>): ImpactStats {
        val done = missions.filter { it.status in COUNTED }
        val hours = done.sumOf { it.hoursLogged }
        val people = done.sumOf { it.peopleImpactedSnapshot }
        val value = done.sumOf { (it.hoursLogged * it.ratePerHourCopSnapshot).roundToLong() }
        return ImpactStats(
            hoursDonated = hours,
            peopleImpacted = people,
            missionsCompleted = done.size,
            estimatedValueCop = value,
        )
    }

    /** Estimated value of [hours] donated by a profession, for previews/what-if displays. */
    fun estimateValueCop(professionKey: String?, hours: Double): Long =
        (hours * ProfessionRates.rateFor(professionKey)).roundToLong()
}
