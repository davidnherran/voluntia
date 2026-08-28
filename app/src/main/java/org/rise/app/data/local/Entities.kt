package org.rise.app.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import org.rise.app.domain.model.ActionStatus
import org.rise.app.domain.model.CaseStatus
import org.rise.app.domain.model.EvidenceType
import org.rise.app.domain.model.MeshPriority
import org.rise.app.domain.model.MissionStatus
import org.rise.app.domain.model.NeedCategory
import org.rise.app.domain.model.Priority
import org.rise.app.domain.model.Provenance
import org.rise.app.domain.model.ResourceStatus
import org.rise.app.domain.model.SyncState
import org.rise.app.domain.model.VerificationStatus
import org.rise.app.domain.model.VolunteerKind

/**
 * Room is RISE's single source of truth. Every screen renders from these tables, so the
 * app is fully usable offline; the sync engine reconciles with the backend opportunistically.
 *
 * PII lives ONLY in the local tables below (e.g. [CaseEntity.seekerDisplayName]). The privacy
 * layer guarantees it is never handed to the AI agent or propagated over the mesh.
 */

@Entity(tableName = "cases")
data class CaseEntity(
    @PrimaryKey val id: String,
    /** Public, shareable, non-identifying code — the only case identifier that leaves the device. */
    val publicCode: String,
    val status: CaseStatus,
    val title: String,
    /** Local-only PII. Never sent to the agent or mesh. */
    val seekerDisplayName: String?,
    /** The raw narrative the seeker typed/dictated. Sensitive; sanitized before agent use. */
    val situationText: String,
    val recoveryNarrative: String?,
    val approxLat: Double?,
    val approxLng: Double?,
    val approxLabel: String?,
    val peopleInHousehold: Int,
    val hasVulnerableMembers: Boolean,
    /** True when a third party is requesting on behalf of the affected person (removes barriers). */
    val requestedForOther: Boolean = false,
    /** Relationship of the requester to the affected person (e.g. "neighbor"); generic, non-identifying. */
    val relationship: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
    val syncState: SyncState = SyncState.LOCAL_ONLY,
)

@Entity(
    tableName = "needs",
    indices = [Index("caseId")],
)
data class NeedEntity(
    @PrimaryKey val id: String,
    val caseId: String,
    val category: NeedCategory,
    val title: String,
    val description: String,
    val priority: Priority,
    val quantity: Double?,
    val unit: String?,
    /** OBSERVED for user-reported, AI_INFERENCE for model-derived. Drives UI honesty. */
    val provenance: Provenance,
    val confidence: Float,
    val requiresHumanReview: Boolean,
    /** True once the seeker has confirmed/corrected this need. */
    val confirmedBySeeker: Boolean,
    val createdAt: Long,
)

@Entity(tableName = "recovery_plans", indices = [Index("caseId")])
data class RecoveryPlanEntity(
    @PrimaryKey val id: String,
    val caseId: String,
    val summary: String,
    val createdAt: Long,
)

@Entity(tableName = "recovery_goals", indices = [Index("planId")])
data class RecoveryGoalEntity(
    @PrimaryKey val id: String,
    val planId: String,
    val title: String,
    val icon: String,
    val orderIndex: Int,
)

@Entity(
    tableName = "recovery_actions",
    indices = [Index("planId"), Index("goalId"), Index("needId")],
)
data class RecoveryActionEntity(
    @PrimaryKey val id: String,
    val planId: String,
    val goalId: String,
    val needId: String?,
    val title: String,
    val description: String,
    val category: NeedCategory,
    val priority: Priority,
    val status: ActionStatus,
    val estimatedHours: Double,
    val requiresProfessional: Boolean,
    val requiresHumanReview: Boolean,
    /** Human-readable note of what completing this unblocks (e.g. "Vivienda, Refrigeración"). */
    val unlocksNote: String?,
    val orderIndex: Int,
)

/** action [actionId] cannot start until [dependsOnActionId] is DONE. */
@Entity(
    tableName = "recovery_dependencies",
    primaryKeys = ["actionId", "dependsOnActionId"],
    indices = [Index("actionId"), Index("dependsOnActionId")],
)
data class RecoveryDependencyEntity(
    val actionId: String,
    val dependsOnActionId: String,
)

@Entity(tableName = "volunteers")
data class VolunteerEntity(
    @PrimaryKey val id: String,
    val displayName: String,
    val kind: VolunteerKind,
    /** Key into ProfessionRates (e.g. "architect"). Null for generic collaborators. */
    val professionKey: String?,
    val professionLabel: String?,
    val verification: VerificationStatus,
    /** Comma-separated skill keys. */
    val skillsCsv: String,
    val city: String?,
    val approxLat: Double?,
    val approxLng: Double?,
    val active: Boolean,
    val autoAssign: Boolean,
    val photoRef: String?,
    val bio: String?,
    val joinedAt: Long,
)

@Entity(tableName = "professional_verifications", indices = [Index("volunteerId")])
data class ProfessionalVerificationEntity(
    @PrimaryKey val id: String,
    val volunteerId: String,
    val professionKey: String,
    val credentialType: String,
    /** Reference to the submitted credential (local uri / opaque token). Never sent to agent. */
    val credentialRef: String?,
    val status: VerificationStatus,
    val submittedAt: Long,
    val reviewedAt: Long?,
    val reviewerNote: String?,
)

@Entity(
    tableName = "missions",
    indices = [Index("caseId"), Index("actionId"), Index("volunteerId")],
)
data class MissionEntity(
    @PrimaryKey val id: String,
    val caseId: String,
    val actionId: String,
    val volunteerId: String?,
    val status: MissionStatus,
    val recommendationId: String?,
    val offeredAt: Long?,
    val acceptedAt: Long?,
    val startedAt: Long?,
    val completedAt: Long?,
    val hoursLogged: Double,
    /** Snapshot of the profession rate at completion time, so historical value is stable. */
    val ratePerHourCopSnapshot: Long,
    val peopleImpactedSnapshot: Int,
    val note: String?,
)

@Entity(tableName = "evidence", indices = [Index("caseId"), Index("missionId")])
data class EvidenceEntity(
    @PrimaryKey val id: String,
    val caseId: String,
    val missionId: String?,
    val type: EvidenceType,
    /** Local reference (content uri / text). Media stays on-device; never mesh-propagated. */
    val ref: String,
    val caption: String?,
    val provenance: Provenance,
    val authorRole: String,
    val createdAt: Long,
)

@Entity(tableName = "resources")
data class ResourceEntity(
    @PrimaryKey val id: String,
    val ownerDisplayName: String,
    val category: NeedCategory,
    val title: String,
    val quantity: Double,
    val unit: String,
    val approxLat: Double?,
    val approxLng: Double?,
    val city: String?,
    val status: ResourceStatus,
    val note: String?,
    val createdAt: Long,
)

/**
 * Persisted, traceable agent output. One row per recommendation so every AI suggestion is
 * auditable and its acceptance is tracked. Confidence is NOT certainty.
 */
@Entity(tableName = "recommendations", indices = [Index("caseId")])
data class RecommendationEntity(
    @PrimaryKey val recommendationId: String,
    val caseId: String,
    val actionId: String?,
    /** e.g. "NEXT_BEST_ACTION", "VOLUNTEER_MATCH", "RESOURCE_MATCH". */
    val type: String,
    /** Opaque reference to the recommended subject (actionId / volunteerId / resourceId). */
    val subjectRef: String?,
    val reason: String,
    val confidence: Float,
    val requiresHumanReview: Boolean,
    /** JSON array of evidence strings the recommendation is grounded in. */
    val evidenceJson: String,
    val generatedAt: Long,
    val accepted: Boolean?,
)

@Entity(tableName = "badges", indices = [Index("volunteerId")])
data class BadgeEntity(
    @PrimaryKey val id: String,
    val volunteerId: String,
    val badgeKey: String,
    val awardedAt: Long,
)

@Entity(tableName = "reputation")
data class ReputationEntity(
    @PrimaryKey val volunteerId: String,
    val score: Int,
    val missionsAccepted: Int,
    val missionsCompleted: Int,
    val cancellations: Int,
    val avgResponseMinutes: Int,
    val rating: Float,
    val updatedAt: Long,
)

/** Optional impact validation by the seeker. May be skipped — the system keeps working. */
@Entity(tableName = "validations", indices = [Index("missionId"), Index("caseId")])
data class ValidationEntity(
    @PrimaryKey val id: String,
    val missionId: String,
    val caseId: String,
    val rating: Int?,
    val comment: String?,
    val skipped: Boolean,
    val createdAt: Long,
)

/**
 * The offline-first outbox + mesh envelope. Small critical metadata only — never media/PII.
 * TTL/hop/dedup are enforced by the sync engine.
 */
@Entity(tableName = "sync_queue", indices = [Index("messageId", unique = true), Index("delivered")])
data class SyncQueueEntity(
    @PrimaryKey val messageId: String,
    val originDeviceId: String,
    /** Logical payload type, e.g. "CASE_SIGNAL", "MISSION_UPDATE". */
    val type: String,
    val entityId: String,
    val priority: MeshPriority,
    val createdAt: Long,
    val expiresAt: Long,
    val hopCount: Int,
    val maxHops: Int,
    val payloadJson: String,
    val delivered: Boolean,
    val attempts: Int,
    val lastAttemptAt: Long?,
)

/** Dedup ledger: a message we have already seen (so a rebroadcast is dropped). */
@Entity(tableName = "delivery_receipts", primaryKeys = ["messageId", "deviceId"])
data class DeliveryReceiptEntity(
    val messageId: String,
    val deviceId: String,
    val receivedAt: Long,
)

@Entity(tableName = "audit_log")
data class AuditLogEntity(
    @PrimaryKey val id: String,
    val timestamp: Long,
    val actorRole: String,
    val actorId: String?,
    val action: String,
    val entityType: String,
    val entityId: String,
    val previousState: String?,
    val newState: String?,
    val source: String,
    val note: String?,
)
