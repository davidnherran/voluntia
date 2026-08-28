package org.rise.app.domain.impact

import org.rise.app.domain.model.NeedCategory

/**
 * Reference market value of a professional's time, used ONLY to make the impact of donated
 * hours visible. The professional never receives money — the UI always labels this
 * "valor estimado del tiempo donado", never "dinero".
 *
 * Values are indicative COP/hour references (Colombia). Centralised here — never computed
 * ad-hoc per screen — so the estimate is consistent and easy to update from one place.
 */
data class Profession(
    val key: String,
    val label: String,
    val ratePerHourCop: Long,
    val regulated: Boolean,
    /** Need categories this profession is qualified to address. */
    val categories: Set<NeedCategory>,
)

object ProfessionRates {
    val professions: List<Profession> = listOf(
        Profession("architect", "Arquitecto/a", 100_000, regulated = true,
            setOf(NeedCategory.STRUCTURAL, NeedCategory.ROOFING, NeedCategory.SHELTER)),
        Profession("civil_engineer", "Ingeniero/a civil", 95_000, regulated = true,
            setOf(NeedCategory.STRUCTURAL, NeedCategory.ROOFING)),
        Profession("electrician_certified", "Electricista certificado/a", 45_000, regulated = true,
            setOf(NeedCategory.ELECTRICAL)),
        Profession("doctor", "Médico/a", 150_000, regulated = true, setOf(NeedCategory.MEDICAL)),
        Profession("psychologist", "Psicólogo/a", 90_000, regulated = true, setOf(NeedCategory.MENTAL_HEALTH)),
        Profession("lawyer", "Abogado/a", 120_000, regulated = true, setOf(NeedCategory.LEGAL)),
        Profession("accountant", "Contador/a", 70_000, regulated = true, setOf(NeedCategory.LEGAL)),
        Profession("it_professional", "Profesional TI", 80_000, regulated = false, setOf(NeedCategory.LOGISTICS)),
        Profession("plumber", "Plomero/a", 40_000, regulated = false, setOf(NeedCategory.WATER)),
    )

    /** Non-regulated collaborators — no professional card required. */
    val collaborators: List<Profession> = listOf(
        Profession("master_builder", "Maestro/a de obra", 30_000, regulated = false,
            setOf(NeedCategory.ROOFING, NeedCategory.STRUCTURAL, NeedCategory.MATERIALS)),
        Profession("carpenter", "Carpintero/a", 28_000, regulated = false,
            setOf(NeedCategory.ROOFING, NeedCategory.SHELTER, NeedCategory.MATERIALS)),
        Profession("driver", "Transporte", 22_000, regulated = false, setOf(NeedCategory.LOGISTICS, NeedCategory.MATERIALS)),
        Profession("cleaner", "Limpieza y remoción", 20_000, regulated = false, setOf(NeedCategory.CLEANUP)),
        Profession("general_volunteer", "Voluntario/a general", 20_000, regulated = false,
            setOf(NeedCategory.FOOD, NeedCategory.LOGISTICS, NeedCategory.CLEANUP)),
    )

    private val byKey: Map<String, Profession> =
        (professions + collaborators).associateBy { it.key }

    fun byKey(key: String?): Profession? = key?.let { byKey[it] }

    /** Fallback rate for donated hours when no profession is known (general volunteer). */
    const val DEFAULT_RATE_COP: Long = 20_000

    fun rateFor(key: String?): Long = byKey(key)?.ratePerHourCop ?: DEFAULT_RATE_COP

    fun all(): List<Profession> = professions + collaborators
}
