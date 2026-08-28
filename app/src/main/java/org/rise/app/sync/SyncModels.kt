package org.rise.app.sync

import kotlinx.serialization.Serializable
import org.rise.app.data.local.SyncQueueEntity
import org.rise.app.domain.model.MeshPriority

/**
 * The wire envelope for store-and-forward. Small, critical metadata ONLY — never photos, documents
 * or PII. Each envelope carries its own TTL (expiresAt) and hop budget (hopCount/maxHops) so a
 * message can hop device→device toward internet without looping forever.
 */
@Serializable
data class SyncEnvelope(
    val messageId: String,
    val originDeviceId: String,
    val type: String,
    val entityId: String,
    val priority: MeshPriority,
    val createdAt: Long,
    val expiresAt: Long,
    val hopCount: Int,
    val maxHops: Int,
    val payloadJson: String,
) {
    fun isExpired(now: Long): Boolean = now >= expiresAt
    fun canForward(now: Long): Boolean = !isExpired(now) && hopCount < maxHops
    fun forwarded(): SyncEnvelope = copy(hopCount = hopCount + 1)

    fun toEntity(delivered: Boolean = false, attempts: Int = 0, lastAttemptAt: Long? = null) = SyncQueueEntity(
        messageId = messageId,
        originDeviceId = originDeviceId,
        type = type,
        entityId = entityId,
        priority = priority,
        createdAt = createdAt,
        expiresAt = expiresAt,
        hopCount = hopCount,
        maxHops = maxHops,
        payloadJson = payloadJson,
        delivered = delivered,
        attempts = attempts,
        lastAttemptAt = lastAttemptAt,
    )

    companion object {
        fun fromEntity(e: SyncQueueEntity) = SyncEnvelope(
            messageId = e.messageId,
            originDeviceId = e.originDeviceId,
            type = e.type,
            entityId = e.entityId,
            priority = e.priority,
            createdAt = e.createdAt,
            expiresAt = e.expiresAt,
            hopCount = e.hopCount,
            maxHops = e.maxHops,
            payloadJson = e.payloadJson,
        )
    }
}

/** Message types carried over the mesh. Kept tiny and non-sensitive by design. */
object SyncTypes {
    const val CASE_SIGNAL = "CASE_SIGNAL"
    const val MISSION_UPDATE = "MISSION_UPDATE"
}

/**
 * A minimal, non-identifying "there is a need here" beacon — the kind of packet worth propagating
 * offline so an org/volunteer with connectivity can discover it. No name, no address, no photo.
 */
@Serializable
data class CaseSignalPayload(
    val caseRef: String,
    val topCategory: String,
    val priority: String,
    val status: String,
    val approxLocality: String?,
    val openNeeds: Int,
)
