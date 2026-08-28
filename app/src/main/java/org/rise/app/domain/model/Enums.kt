package org.rise.app.domain.model

/**
 * The shared vocabulary of RISE. Kept in one place so the data layer, domain engines,
 * the AI agent contract, and the UI all speak the same language.
 *
 * All enums are persisted by name (see Room converters) — order may change, names must not.
 */

/** Who is using the app right now. A single install can switch roles. */
enum class UserRole { SEEKER, VOLUNTEER }

/** Professionals must be verified; collaborators contribute unlicensed help. */
enum class VolunteerKind { PROFESSIONAL, COLLABORATOR }

enum class VerificationStatus { UNVERIFIED, PENDING, VERIFIED, REJECTED }

/**
 * Categories of need. Regulated categories (marked [regulated]) require a verified professional and
 * always carry requiresHumanReview downstream. Display labels are localized via the string catalog
 * ([org.rise.app.core.i18n.Strings.category]); [label] here is the Spanish canonical used only in
 * internal/audit contexts. Icons are Material icons resolved in the UI (no emoji).
 */
enum class NeedCategory(val label: String, val regulated: Boolean) {
    STRUCTURAL("Evaluación estructural", regulated = true),
    ROOFING("Reparación de techo", regulated = false),
    ELECTRICAL("Electricidad", regulated = true),
    WATER("Agua y saneamiento", regulated = false),
    SHELTER("Alojamiento", regulated = false),
    MEDICAL("Atención médica", regulated = true),
    MENTAL_HEALTH("Apoyo psicológico", regulated = true),
    LEGAL("Apoyo legal", regulated = true),
    FOOD("Alimentos", regulated = false),
    MATERIALS("Materiales", regulated = false),
    LOGISTICS("Logística y transporte", regulated = false),
    CLEANUP("Limpieza y remoción", regulated = false),
    OTHER("Otro", regulated = false);
}

enum class Priority(val label: String, val weight: Int) {
    CRITICAL("Crítica", 4),
    HIGH("Alta", 3),
    MEDIUM("Media", 2),
    LOW("Baja", 1);
}

/** Lifecycle of a recovery case. A case can settle as PARTIALLY_RESOLVED and still be discoverable. */
enum class CaseStatus(val label: String) {
    DRAFT("Borrador"),
    ANALYZING("Analizando"),
    ACTIVE("En recuperación"),
    PARTIALLY_RESOLVED("Recuperación parcial"),
    RESOLVED("Recuperado"),
    ARCHIVED("Archivado");
}

/** A recovery action moves through these states as dependencies clear and work happens. */
enum class ActionStatus(val label: String) {
    BLOCKED("Bloqueada"),
    READY("Lista"),
    IN_PROGRESS("En progreso"),
    DONE("Completada");
}

/**
 * A mission is a volunteer's commitment to an action. The 2-active-mission rule counts
 * missions in [ACCEPTED], [IN_PROGRESS] and [EVIDENCE_SUBMITTED].
 */
enum class MissionStatus(val label: String) {
    RECOMMENDED("Recomendada"),
    OFFERED("Ofrecida"),
    ACCEPTED("Aceptada"),
    IN_PROGRESS("En progreso"),
    EVIDENCE_SUBMITTED("Evidencia enviada"),
    COMPLETED("Completada"),
    VALIDATED("Validada"),
    DECLINED("Rechazada"),
    CANCELLED("Cancelada");

    val countsAsActive: Boolean
        get() = this == ACCEPTED || this == IN_PROGRESS || this == EVIDENCE_SUBMITTED
}

enum class ResourceStatus(val label: String) {
    AVAILABLE("Disponible"),
    RESERVED("Reservado"),
    DELIVERED("Entregado");
}

enum class EvidenceType { PHOTO, NOTE, AUDIO, DOCUMENT }

/** How a seeker described their situation — drives which agent input channels are used. */
enum class InputModality { TEXT, AUDIO_TRANSCRIPT, PHOTO, LOCATION }

/** Provenance of a statement — the observed / inferred / professional / human separation. */
enum class Provenance {
    OBSERVED,            // reported by the user or captured directly
    AI_INFERENCE,        // produced by the model, never authoritative
    PROFESSIONAL_INPUT,  // supplied by a verified professional
    HUMAN_DECISION;      // a coordinator/seeker decision
}

/** Local persistence + sync bookkeeping for any offline-first record. */
enum class SyncState { LOCAL_ONLY, PENDING, SYNCED, FAILED }

/** Priority band for mesh envelopes — critical metadata propagates first. */
enum class MeshPriority(val order: Int) { CRITICAL(0), HIGH(1), NORMAL(2) }
