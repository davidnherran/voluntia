package org.rise.app.data.repository

import kotlinx.coroutines.flow.Flow
import org.rise.app.core.Clock
import org.rise.app.core.IdGenerator
import org.rise.app.core.prefixed
import org.rise.app.data.local.ResourceDao
import org.rise.app.data.local.ResourceEntity
import org.rise.app.domain.model.NeedCategory
import org.rise.app.domain.model.ResourceStatus

/** Owns donated material resources ("me sobraron 3 m² de baldosa", "cable eléctrico, 10 m"). */
class ResourceRepository(
    private val resourceDao: ResourceDao,
    private val audit: AuditLogger,
    private val clock: Clock,
    private val ids: IdGenerator,
) {
    fun observeAll(): Flow<List<ResourceEntity>> = resourceDao.observeAll()
    suspend fun available(): List<ResourceEntity> = resourceDao.allAvailable()

    suspend fun add(
        ownerDisplayName: String,
        category: NeedCategory,
        title: String,
        quantity: Double,
        unit: String,
        approxLat: Double?,
        approxLng: Double?,
        city: String?,
        note: String?,
    ): String {
        val id = ids.prefixed("res")
        resourceDao.upsert(
            ResourceEntity(
                id = id,
                ownerDisplayName = ownerDisplayName,
                category = category,
                title = title,
                quantity = quantity,
                unit = unit,
                approxLat = approxLat,
                approxLng = approxLng,
                city = city,
                status = ResourceStatus.AVAILABLE,
                note = note,
                createdAt = clock.nowMillis(),
            ),
        )
        audit.log("RESOURCE_ADDED", "resource", id, actorRole = "volunteer", note = "$title x$quantity $unit")
        return id
    }

    suspend fun reserve(resourceId: String) {
        val r = resourceDao.get(resourceId) ?: return
        resourceDao.upsert(r.copy(status = ResourceStatus.RESERVED))
        audit.log("RESOURCE_RESERVED", "resource", resourceId, actorRole = "system",
            previousState = r.status.name, newState = ResourceStatus.RESERVED.name)
    }
}
