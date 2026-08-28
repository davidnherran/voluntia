package org.rise.app.data.repository

import org.rise.app.core.Clock
import org.rise.app.core.IdGenerator
import org.rise.app.core.prefixed
import org.rise.app.data.local.AuditDao
import org.rise.app.data.local.AuditLogEntity

/**
 * Central audit trail for sensitive actions (assignments, AI recommendations, priority changes,
 * verification, mission closure, validations). Records who/what/when/before/after/source — but
 * NEVER PII (we log entity ids and case codes, not names or narratives).
 */
class AuditLogger(
    private val dao: AuditDao,
    private val clock: Clock,
    private val ids: IdGenerator,
) {
    suspend fun log(
        action: String,
        entityType: String,
        entityId: String,
        actorRole: String,
        actorId: String? = null,
        previousState: String? = null,
        newState: String? = null,
        source: String = "app",
        note: String? = null,
    ) {
        dao.insert(
            AuditLogEntity(
                id = ids.prefixed("aud"),
                timestamp = clock.nowMillis(),
                actorRole = actorRole,
                actorId = actorId,
                action = action,
                entityType = entityType,
                entityId = entityId,
                previousState = previousState,
                newState = newState,
                source = source,
                note = note,
            ),
        )
    }
}
