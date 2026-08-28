package org.rise.app.core.i18n

import org.rise.app.domain.model.NeedCategory
import org.rise.app.domain.model.Priority

/**
 * Bilingual text produced by the AGENT and DOMAIN ENGINES (need descriptions, plan summary, Next Best
 * Action reasons, recommendation copy). Kept here — not hardcoded in Spanish inside the agent — so the
 * generated content honours the selected language just like the UI chrome.
 */

private fun Strings.tt(es: String, en: String) = if (lang == org.rise.app.core.AppLanguage.ENGLISH) en else es

fun Strings.needTitle(category: NeedCategory): String = when (category) {
    NeedCategory.STRUCTURAL -> tt("Evaluación estructural", "Structural assessment")
    NeedCategory.ROOFING -> tt("Reparación de techo", "Roof repair")
    NeedCategory.ELECTRICAL -> tt("Restablecer electricidad", "Restore electricity")
    NeedCategory.WATER -> tt("Agua y saneamiento", "Water & sanitation")
    NeedCategory.FOOD -> tt("Alimentos", "Food")
    NeedCategory.MEDICAL -> tt("Valoración médica", "Medical assessment")
    NeedCategory.MENTAL_HEALTH -> tt("Apoyo psicológico", "Psychological support")
    NeedCategory.LEGAL -> tt("Apoyo legal", "Legal support")
    NeedCategory.MATERIALS -> tt("Conseguir materiales", "Get materials")
    NeedCategory.CLEANUP -> tt("Limpieza y remoción", "Cleanup & removal")
    NeedCategory.LOGISTICS -> tt("Logística y transporte", "Logistics & transport")
    NeedCategory.SHELTER -> tt("Alojamiento", "Shelter")
    NeedCategory.OTHER -> tt("Otra necesidad", "Other need")
}

fun Strings.needDescription(category: NeedCategory): String = when (category) {
    NeedCategory.STRUCTURAL -> tt(
        "El relato indica posibles daños estructurales. Se recomienda evaluación de un profesional.",
        "The account suggests possible structural damage. A professional assessment is recommended.",
    )
    NeedCategory.ROOFING -> tt(
        "El relato menciona daños en el techo que requieren reparación.",
        "The account mentions roof damage that needs repair.",
    )
    NeedCategory.ELECTRICAL -> tt(
        "El relato indica ausencia o falla de electricidad. Requiere un electricista certificado.",
        "The account indicates missing or failing electricity. A certified electrician is required.",
    )
    NeedCategory.MEDICAL -> tt(
        "El relato reporta síntomas/heridas que requieren valoración de salud.",
        "The account reports symptoms/injuries that require a health assessment.",
    )
    NeedCategory.MENTAL_HEALTH -> tt(
        "El relato sugiere afectación emocional; puede beneficiarse de apoyo psicológico.",
        "The account suggests emotional distress; psychological support may help.",
    )
    else -> tt(
        "Necesidad identificada a partir del relato de la persona.",
        "Need identified from the person's account.",
    )
}

fun Strings.manualNeedDescription() = tt("Necesidad añadida por la persona.", "Need added by the person.")

fun Strings.goalHousing() = tt("Recuperar vivienda", "Recover housing")
fun Strings.goalWellbeing() = tt("Bienestar y salud", "Wellbeing & health")
fun Strings.goalEssentials() = tt("Necesidades esenciales", "Essential needs")
fun Strings.goalLegal() = tt("Documentos y legal", "Documents & legal")

fun Strings.planSummary(goals: Int, actions: Int) = tt(
    "Tu recuperación está organizada en $goals meta(s) y $actions acción(es). Empezaremos por lo que desbloquea más avances y protege a las personas.",
    "Your recovery is organized into $goals goal(s) and $actions action(s). We'll start with what unblocks the most progress and protects people.",
)

fun Strings.unlocksStructural() = tt("Habilita reparación de techo y trabajos eléctricos", "Enables roof repair and electrical work")
fun Strings.unlocksMaterials() = tt("Habilita reparación de techo", "Enables roof repair")
fun Strings.unlocksRoofing() = tt("Vivienda protegida de la intemperie", "Home protected from the elements")
fun Strings.unlocksElectrical() = tt("Vivienda, refrigeración y trabajo dependen de esto", "Home, refrigeration and work depend on this")

// --- Next Best Action reasons ---
fun Strings.nbaPriority(priority: Priority) = tt("Prioridad ${priority(priority).lowercase()}", "${priority(priority)} priority")
fun Strings.nbaUnlocks(count: Int, titles: String) = tt(
    "Desbloquea $count acción(es): $titles",
    "Unlocks $count action(s): $titles",
)
fun Strings.nbaPeople(n: Int) = tt("Beneficia a $n personas", "Benefits $n people")
fun Strings.nbaRequiresProfessional() = tt("Requiere profesional cualificado", "Requires a qualified professional")
fun Strings.nbaHumanReview() = tt("Sujeta a revisión humana", "Subject to human review")

// --- Follow-up questions / safety ---
fun Strings.qHabitable() = tt(
    "¿La vivienda es habitable ahora mismo o están en otro lugar?",
    "Is the home habitable right now, or are you staying elsewhere?",
)
fun Strings.qMaterialArea() = tt(
    "¿Sabes aproximadamente cuánta área o material necesitas reparar?",
    "Do you roughly know how much area or material you need to repair?",
)
fun Strings.safetyNote(title: String) = tt(
    "Sobre \"$title\": es una observación preliminar; requiere valoración de un profesional cualificado.",
    "About \"$title\": this is a preliminary observation; it requires assessment by a qualified professional.",
)
fun Strings.restatedHeader() = tt("Esto es lo que entendimos de tu situación:", "Here's what we understood about your situation:")
fun Strings.restatedFooter() = tt("Puedes corregir o quitar lo que no sea correcto.", "You can correct or remove anything that's wrong.")
fun Strings.restatedEmpty() = tt(
    "No logramos identificar necesidades específicas todavía. ¿Puedes contarnos un poco más?",
    "We couldn't identify specific needs yet. Can you tell us a bit more?",
)

// --- Recommendation copy ---
fun Strings.recRecommend(role: String, distance: String, hasResource: Boolean, resourceTitle: String?) = tt(
    "Recomendamos a $role ($distance). " +
        (if (hasResource) "Hay $resourceTitle compatible cerca. " else "") +
        "Es una recomendación; requiere aceptación.",
    "We recommend $role ($distance). " +
        (if (hasResource) "There's compatible $resourceTitle nearby. " else "") +
        "It's a recommendation; acceptance is required.",
)
fun Strings.recNoEligible() = tt(
    "Aún no hay un voluntario elegible disponible para esta acción. La dejamos visible para que una organización o profesional verificado pueda tomarla.",
    "There's no eligible volunteer available for this action yet. We keep it visible so an organization or verified professional can take it.",
)
